package com.ac.agui.protocol;

import com.ac.richui.core.text.SensitiveTextSanitizer;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.fasterxml.jackson.databind.node.TextNode;
import io.agentscope.core.agui.model.RunAgentInput;
import java.net.URI;
import java.util.Base64;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import org.slf4j.LoggerFactory;

/** Validates the public request and projects it into the pinned AgentScope input model. */
public final class AgUiRunInputDecoder {
    private static final int MAX_BODY_BYTES = 256_000;
    private static final int MAX_TEXT = 64_000;
    private static final int MAX_ITEMS = 64;
    private static final Set<String> MEDIA = Set.of("image", "audio", "video", "document");
    private static final Set<String> PROTECTED_STATE = Set.of("tenant", "tenantid", "userid", "subject",
            "sessionid", "runtimesessionid", "authorization", "authority", "permissions", "roles", "cookie",
            "resultstore", "surfaces", "password", "authorizationtoken", "apikey", "token", "secret");
    private final ObjectMapper mapper;
    private final SensitiveTextSanitizer sanitizer = new SensitiveTextSanitizer();

    /** Carries only fields the native model cannot hold and the empty-media disposition. */
    public record Decoded(RunAgentInput input, String parentRunId, JsonNode sharedState, boolean mediaOnly) {
    }

    public AgUiRunInputDecoder(ObjectMapper mapper) {
        this.mapper = Objects.requireNonNull(mapper);
    }

    /** Preserves the checked checkpoint state when a resume request omits it. */
    public RunAgentInput forExecution(Decoded request, JsonNode acceptedState) {
        RunAgentInput input = request.input();
        if (Objects.equals(request.sharedState(), acceptedState) || acceptedState == null || !acceptedState.isObject()) {
            return input;
        }
        Map<String, Object> state = mapper.convertValue(acceptedState,
                new com.fasterxml.jackson.core.type.TypeReference<>() { });
        return new RunAgentInput(input.getThreadId(), input.getRunId(), input.getMessages(), input.getTools(),
                input.getContext(), state, input.getForwardedProps(), input.getResume());
    }

    public Decoded decode(JsonNode root) {
        ObjectNode request = object(root, "request").deepCopy();
        if (request.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8).length > MAX_BODY_BYTES) {
            throw invalid("Request body exceeds the size limit");
        }
        require(request, "threadId", 128);
        require(request, "runId", 128);
        String version = optional(request, "protocolVersion", 24);
        if (version != null && !version.matches("1\\.[0-9]+")) {
            throw new AgUiProtocolException("UNSUPPORTED_PROTOCOL_VERSION", "Unsupported AG-UI protocol version");
        }
        String parent = optional(request, "parentRunId", 128);
        if (parent != null && parent.isBlank()) throw invalid("parentRunId must not be blank");
        ArrayNode messages = array(request, "messages", 200, true);
        boolean mediaOnly = projectMessages(messages);
        for (JsonNode item : array(request, "context", MAX_ITEMS, false)) {
            ObjectNode context = object(item, "context entry");
            require(context, "description", 512);
            require(context, "value", 8_000);
            context.retain("description", "value");
        }
        for (JsonNode item : array(request, "tools", MAX_ITEMS, false)) {
            ObjectNode tool = object(item, "tool");
            require(tool, "name", 128);
            if (optional(tool, "description", 2_000) == null) throw invalid("Tool description is required");
            if (tool.has("parameters") && !tool.get("parameters").isObject()) {
                throw invalid("Tool parameters must be a JSON Schema object");
            }
            tool.retain("name", "description", "parameters");
        }
        // Frontend execution has not been enabled. These definitions do not reach the adapter.
        request.remove("tools");
        for (JsonNode item : array(request, "resume", MAX_ITEMS, false)) {
            ObjectNode reply = object(item, "resume entry");
            require(reply, "interruptId", 512);
            if (reply.has("editedArgs")) {
                throw new AgUiProtocolException("INVALID_RESUME", "Editing approval arguments is not supported");
            }
            if (!Set.of("resolved", "cancelled").contains(require(reply, "status", 32))) {
                throw invalid("Invalid resume status");
            }
            if (reply.has("payload") && reply.get("payload").isNull()) throw invalid("Invalid resume payload");
            reply.retain("interruptId", "status", "payload");
        }

        JsonNode state = request.get("state");
        if (state != null) {
            if (state.isNull()) throw invalid("State cannot be null");
            state = sharedState(state);
            if (state.isObject()) request.set("state", state);
            else request.remove("state");
        }
        JsonNode forwarded = request.get("forwardedProps");
        if (forwarded != null) {
            if (forwarded.isNull()) throw invalid("forwardedProps cannot be null");
            ObjectNode allowed = mapper.createObjectNode();
            if (forwarded instanceof ObjectNode props) {
                for (String key : List.of("locale", "timeZone", "clientName", "appFollowupRef", "appSelectionReceipt")) {
                    JsonNode value = props.get(key);
                    if (value == null) continue;
                    String text = optional(props, key, key.startsWith("app") ? 256 : 128);
                    allowed.put(key, text);
                }
            }
            request.set("forwardedProps", allowed);
        }
        request.retain("threadId", "runId", "messages", "context", "state", "forwardedProps", "resume");
        try {
            return new Decoded(mapper.convertValue(request, RunAgentInput.class), parent, state, mediaOnly);
        } catch (IllegalArgumentException exception) {
            throw invalid("Invalid AG-UI request fields");
        }
    }

    private boolean projectMessages(ArrayNode messages) {
        boolean removedUserContent = false;
        boolean hasUser = false;
        for (Iterator<JsonNode> iterator = messages.iterator(); iterator.hasNext();) {
            ObjectNode message = object(iterator.next(), "message");
            require(message, "id", 128);
            String role = require(message, "role", 32);
            optional(message, "name", 128);
            if (!Set.of("user", "assistant", "tool").contains(role)) {
                throw invalid("Client message role is not allowed");
            }
            JsonNode content = message.get("content");
            switch (role) {
                case "user", "tool" -> {
                    if (content == null) throw invalid("Message content is required");
                    String text = content.isArray() ? textParts((ArrayNode) content) : text(content, "content", MAX_TEXT);
                    if ("tool".equals(role)) {
                        require(message, "toolCallId", 128);
                        optional(message, "error", 2_000);
                    } else if (text.isBlank() && content.isArray()) {
                        removedUserContent = true;
                        iterator.remove();
                        continue;
                    } else if (text.isBlank()) {
                        throw invalid("User message content must not be blank");
                    } else {
                        hasUser = true;
                    }
                    message.put("content", text);
                }
                case "assistant" -> {
                    if (content != null) text(content, "content", MAX_TEXT);
                    for (JsonNode entry : array(message, "toolCalls", MAX_ITEMS, false)) {
                        ObjectNode call = object(entry, "assistant tool call");
                        require(call, "id", 128);
                        if (!"function".equals(require(call, "type", 32))) throw invalid("Invalid tool call type");
                        ObjectNode function = object(call.get("function"), "tool call function");
                        require(function, "name", 128);
                        if (optional(function, "arguments", 32_000) == null) throw invalid("Tool arguments are required");
                        function.retain("name", "arguments");
                        call.retain("id", "type", "function");
                    }
                }
                default -> throw new IllegalStateException("Message role has not been validated");
            }
            message.retain("id", "role", "content", "toolCalls", "toolCallId", "error");
        }
        return removedUserContent && !hasUser;
    }

    private String textParts(ArrayNode parts) {
        if (parts.size() > MAX_ITEMS) throw invalid("Too many message parts");
        StringBuilder result = new StringBuilder();
        int skipped = 0;
        for (JsonNode part : parts) {
            ObjectNode field = object(part, "content part");
            optional(field, "id", 128);
            String kind = require(field, "type", 32);
            if ("text".equals(kind)) {
                result.append(text(field.get("text"), "text", MAX_TEXT));
            } else if (MEDIA.contains(kind)) {
                validateSource(object(field.get("source"), "media source"));
                skipped++;
            } else {
                throw invalid("Unknown content part type");
            }
        }
        if (result.length() > MAX_TEXT) throw invalid("Message text exceeds the size limit");
        if (skipped > 0) {
            LoggerFactory.getLogger(AgUiRunInputDecoder.class).debug("Skipped {} unsupported media parts", skipped);
        }
        return result.toString();
    }

    private void validateSource(ObjectNode source) {
        String type = require(source, "type", 32);
        String value = require(source, "value", "data".equals(type) ? MAX_BODY_BYTES : 8_000);
        String mime = optional(source, "mimeType", 128);
        if (mime != null && !mime.matches("[a-zA-Z0-9.+_-]+/[a-zA-Z0-9.+_-]+")) throw invalid("Invalid media MIME type");
        switch (type) {
            case "data" -> {
                if (mime == null) throw invalid("Inline media MIME type is required");
                try {
                    Base64.getDecoder().decode(value);
                } catch (IllegalArgumentException exception) {
                    throw invalid("Invalid inline media data");
                }
            }
            case "file" -> optional(source, "provider", 128); // A provider handle stays opaque.
            case "url" -> {
                URI uri;
                try {
                    uri = URI.create(value);
                } catch (IllegalArgumentException exception) {
                    throw invalid("Invalid media URL");
                }
                if (!"https".equalsIgnoreCase(uri.getScheme()) || uri.getHost() == null || uri.getUserInfo() != null) {
                    throw invalid("Media URL is not permitted");
                }
            }
            default -> throw invalid("Unknown media source type");
        }
    }

    private JsonNode sharedState(JsonNode node) {
        if (node instanceof ObjectNode object) {
            ObjectNode safe = mapper.createObjectNode();
            object.properties().forEach(field -> {
                String key = field.getKey();
                if (!PROTECTED_STATE.contains(key.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]", ""))
                        && sanitizer.sanitize(key).equals(key)) {
                    safe.set(key, sharedState(field.getValue()));
                }
            });
            return safe;
        }
        if (node instanceof ArrayNode array) {
            ArrayNode safe = mapper.createArrayNode();
            array.forEach(value -> safe.add(sharedState(value)));
            return safe;
        }
        return node.isTextual() ? TextNode.valueOf(sanitizer.sanitize(node.textValue())) : node;
    }

    private ObjectNode object(JsonNode node, String field) {
        if (node instanceof ObjectNode object) return object;
        throw invalid(field + " must be an object");
    }

    private ArrayNode array(ObjectNode node, String field, int limit, boolean required) {
        if (!node.has(field) && !required) return mapper.createArrayNode();
        if (!(node.get(field) instanceof ArrayNode array)) throw invalid(field + " must be an array");
        if (array.size() > limit) throw invalid(field + " exceeds the size limit");
        return array;
    }

    private String require(ObjectNode node, String field, int limit) {
        String value = optional(node, field, limit);
        if (value == null || value.isBlank()) throw invalid(field + " is required");
        return value;
    }

    private String optional(ObjectNode node, String field, int limit) {
        return node.has(field) ? text(node.get(field), field, limit) : null;
    }

    private String text(JsonNode node, String field, int limit) {
        if (node == null || !node.isTextual()) throw invalid(field + " must be a string");
        if (node.textValue().length() > limit) throw invalid(field + " exceeds the size limit");
        return node.textValue();
    }

    private AgUiProtocolException invalid(String message) {
        return new AgUiProtocolException("INVALID_RUN_AGENT_INPUT", message);
    }
}
