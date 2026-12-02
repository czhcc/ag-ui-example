package com.ac.runtime.agentscope;

import com.ac.agui.protocol.AgUiWire.ToolParent;
import com.ac.richui.core.text.BoundedText;
import com.ac.richui.core.text.SensitiveTextSanitizer;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.node.ObjectNode;
import io.agentscope.core.agui.adapter.strategy.AguiEventEnricher;
import io.agentscope.core.agui.adapter.strategy.AguiStreamContext;
import io.agentscope.core.agui.event.AguiEvent;
import io.agentscope.core.agui.model.AguiResume;
import io.agentscope.core.event.AgentEvent;
import io.agentscope.core.event.ModelCallEndEvent;
import io.agentscope.core.event.RequireUserConfirmEvent;
import io.agentscope.core.event.TextBlockDeltaEvent;
import io.agentscope.core.event.ToolCallDeltaEvent;
import io.agentscope.core.event.ToolCallEndEvent;
import io.agentscope.core.event.ToolCallStartEvent;
import io.agentscope.core.event.ToolResultEndEvent;
import io.agentscope.core.message.ToolResultState;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/** Per-run repair for the 2.0.5 tool argument stream and its public result projection. */
final class AgentScopeToolEvents implements AguiEventEnricher {
    private static final org.slf4j.Logger LOG = org.slf4j.LoggerFactory.getLogger(AgentScopeToolEvents.class);
    static final int MAX_ARGS = 32 * 1024;
    private static final int MAX_PARTS = 1024;
    private static final int MAX_RESULT = 16 * 1024;
    static final int MAX_CALLS = 128;
    static final int TOTAL_BYTES = 1024 * 1024;
    static final int IN_FLIGHT = 32;

    private final ObjectMapper mapper;
    private final AgentScopeRunContext run;
    private final Set<String> resumed;
    private final Set<String> abandoned = new HashSet<>();
    private final Map<String, Call> calls = new LinkedHashMap<>();
    private final Map<String, String> parents = new LinkedHashMap<>();
    private final Map<String, ResultIdentity> resumedResults = new LinkedHashMap<>();
    private final Set<String> internalCalls = new HashSet<>();
    private final Set<String> unkeyedReplies = new HashSet<>();
    private final SensitiveTextSanitizer sanitizer = new SensitiveTextSanitizer();
    private int pendingBytes;

    AgentScopeToolEvents(ObjectMapper mapper, AgentScopeRunContext run, Map<String, AguiEvent.Interrupt> approvals,
                         List<AguiResume> decisions) {
        this.mapper = mapper;
        this.run = run;
        this.resumed = new HashSet<>();
        approvals.values().forEach(item -> resumed.add(item.toolCallId()));
        for (AguiResume decision : decisions) {
            AguiEvent.Interrupt interrupt = approvals.get(decision.getInterruptId());
            if (interrupt != null && decision.isCancelled()) abandoned.add(interrupt.toolCallId());
        }
    }

    @Override
    public List<AguiEvent> enrich(AgentEvent source, List<AguiEvent> frames, AguiStreamContext context) {
        List<AguiEvent> outbound = new ArrayList<>();
        if (source instanceof ToolCallStartEvent start) {
            begin(start, context, frames, outbound);
        }
        if (source instanceof ToolCallDeltaEvent delta) {
            String id = delta.getToolCallId();
            String name = delta.getToolCallName();
            if (calls.containsKey(id)) {
                // AgentScope's provider continuation can use an internal placeholder name for a known public call.
                buffer(delta);
            } else if (isInternal(name)) {
                if (id != null && !id.isBlank()) markInternal(id);
            } else if (!internalCalls.contains(id)) {
                // Provider fragments can have an unresolved or provisional ID. ActingInput owns this batch.
                markUnkeyed(delta.getReplyId());
            }
        }
        for (AguiEvent frame : frames) {
            switch (frame) {
                case AguiEvent.ToolCallStart ignored -> {
                    if (!(source instanceof ToolCallStartEvent)) throw invalid();
                }
                case AguiEvent.ToolCallArgs ignored -> {
                    // Raw arguments leave this boundary only after the complete document is inspected.
                }
                case AguiEvent.ToolCallEnd end -> {
                    Call call = calls.get(end.toolCallId());
                    if (call != null && call.end == null) call.end = end;
                }
                case AguiEvent.ToolCallResult result -> acceptResult(source, result, context, outbound);
                case AguiEvent.TextMessageStart text -> {
                    if (source instanceof TextBlockDeltaEvent delta && parents.size() < MAX_CALLS) {
                        parents.put(delta.getReplyId(), text.messageId());
                    }
                    outbound.add(frame);
                }
                case AguiEvent.RunFinished finished -> {
                    if (calls.values().stream().anyMatch(call -> !call.closed)) throw invalid();
                    if (!(finished.outcome() instanceof AguiEvent.RunFinishedInterruptOutcome)
                            && calls.values().stream().anyMatch(call -> call.result == null)) throw invalid();
                    outbound.add(frame);
                }
                default -> outbound.add(frame);
            }
        }
        if (source instanceof ToolCallEndEvent ended) {
            Call call = calls.get(ended.getToolCallId());
            if (call != null && call.previousArguments != null && call.reply.equals(ended.getReplyId()) && call.end == null) {
                // The native stream context retains the first closed ID and suppresses a second END.
                call.end = new AguiEvent.ToolCallEnd(context.getThreadId(), context.getRunId(), ended.getToolCallId());
            }
        }
        if (source instanceof RequireUserConfirmEvent waiting) {
            for (var proposed : waiting.getToolCalls()) {
                Call call = calls.get(proposed.getId());
                if (call != null && !call.closed) {
                    call.generationFinished = true;
                    close(context, proposed.getId(), call, proposed.getInput(), outbound);
                }
            }
        } else if (source instanceof ModelCallEndEvent end) {
            for (var entry : calls.entrySet()) {
                Call call = entry.getValue();
                if (call.generationFinished || !call.reply.equals(end.getReplyId())) continue;
                call.generationFinished = true;
                if (!call.fragments.isEmpty() && !unkeyedReplies.contains(call.reply)) {
                    call.useActingArguments = parsedArguments(String.join("", call.fragments)) == null;
                    if (!call.useActingArguments) close(context, entry.getKey(), call, null, outbound);
                }
            }
        }
        return outbound;
    }

    private void buffer(ToolCallDeltaEvent delta) {
        Call call = calls.get(delta.getToolCallId());
        if (call == null || call.generationFinished || !call.reply.equals(delta.getReplyId())) throw invalid();
        int size = size(delta.getDelta());
        if (call.fragments.size() == MAX_PARTS || call.bytes + size > MAX_ARGS) throw invalid();
        reserve(size);
        call.fragments.add(delta.getDelta());
        call.bytes += size;
    }

    private boolean isInternal(String name) {
        return name != null && name.startsWith("__");
    }

    private void markUnkeyed(String reply) {
        if (unkeyedReplies.size() >= MAX_CALLS && !unkeyedReplies.contains(reply)) throw invalid();
        unkeyedReplies.add(reply);
    }

    private void markInternal(String id) {
        if (id == null || id.isBlank() || calls.containsKey(id)) throw invalid();
        if (internalCalls.size() >= MAX_CALLS && !internalCalls.contains(id)) throw invalid();
        internalCalls.add(id);
    }

    private void begin(ToolCallStartEvent source, AguiStreamContext context, List<AguiEvent> frames,
                       List<AguiEvent> outbound) {
        String id = source.getToolCallId();
        String name = source.getToolCallName();
        if (name == null || name.isBlank()) {
            if (!calls.containsKey(id)) markUnkeyed(source.getReplyId());
            return;
        }
        if (id == null || id.isBlank()) throw invalid();
        if (isInternal(name)) {
            markInternal(id);
            return;
        }
        if (internalCalls.contains(id)) throw invalid();
        Call current = calls.get(id);
        String parent = parents.get(source.getReplyId());
        if (current != null) {
            if (!current.name.equals(name) || !Objects.equals(current.parent, parent)) throw invalid();
            if (current.reply.equals(source.getReplyId())) return; // A/B/A/B native pseudo-reopen.
            if (!current.closed || current.result != null) throw invalid();
        } else if (calls.size() >= MAX_CALLS) throw invalid();
        if (calls.values().stream().filter(call -> call.result == null).count() >= IN_FLIGHT) throw invalid();
        String previousArguments = current == null ? null : current.argumentFingerprint;
        if (previousArguments != null) {
            run.checkReopenedArguments(id, arguments -> {
                if (!previousArguments.equals(argumentFingerprint(mapper.valueToTree(arguments)))) throw invalid();
            });
        }
        calls.put(id, new Call(source.getReplyId(), name, parent, previousArguments));
        AguiEvent.ToolCallStart nativeStart = frames.stream()
                .filter(AguiEvent.ToolCallStart.class::isInstance).map(AguiEvent.ToolCallStart.class::cast)
                .findFirst().orElseGet(() -> new AguiEvent.ToolCallStart(context.getThreadId(), context.getRunId(), id, name));
        outbound.add(new AguiEvent.ToolCallStart(nativeStart.threadId(), nativeStart.runId(), id, name,
                nativeStart.timestamp(), parent == null ? null : new ToolParent(parent)));
    }

    private void close(AguiStreamContext context, String id, Call call, Map<String, Object> arguments,
                       List<AguiEvent> outbound) {
        if (!call.generationFinished) throw invalid();
        String raw = call.useActingArguments || unkeyedReplies.contains(call.reply) ? "" : String.join("", call.fragments);
        JsonNode tree = raw.isEmpty() ? mapper.valueToTree(arguments) : parsedArguments(raw);
        if (tree == null || !tree.isObject()) throw invalid();
        try {
            if (raw.isEmpty() && mapper.writeValueAsBytes(tree).length > MAX_ARGS) throw invalid();
            String safe = mapper.writeValueAsString(publicValue(tree));
            if (size(safe) > MAX_ARGS) throw invalid();
            call.argumentFingerprint = argumentFingerprint(tree);
            if (call.previousArguments != null) {
                // The original complete argument text remains in the consumer's call. Do not append a second object.
                if (!call.previousArguments.equals(call.argumentFingerprint)) throw invalid();
            } else if (!raw.isEmpty() && safe.equals(raw)) {
                for (String fragment : call.fragments) {
                    outbound.add(new AguiEvent.ToolCallArgs(context.getThreadId(), context.getRunId(), id, fragment));
                }
            } else {
                outbound.add(new AguiEvent.ToolCallArgs(context.getThreadId(), context.getRunId(), id, safe));
            }
        } catch (com.fasterxml.jackson.core.JsonProcessingException exception) {
            throw invalid();
        }
        if (call.end == null) throw invalid();
        outbound.add(call.end);
        call.closed = true;
        pendingBytes -= call.bytes;
        call.fragments.clear();
        if (call.earlyResult != null) {
            outbound.add(call.earlyResult);
            pendingBytes -= size(call.earlyResult.content());
            call.earlyResult = null;
        }
    }

    private JsonNode parsedArguments(String raw) {
        try {
            JsonNode tree = mapper.reader().with(DeserializationFeature.FAIL_ON_TRAILING_TOKENS).readTree(raw);
            return tree != null && tree.isObject() ? tree : null;
        } catch (java.io.IOException exception) {
            return null;
        }
    }

    private void acceptResult(AgentEvent source, AguiEvent.ToolCallResult raw, AguiStreamContext context,
                              List<AguiEvent> outbound) {
        String id = raw.toolCallId();
        if (!calls.containsKey(id) && !resumed.contains(id) && source instanceof ToolResultEndEvent ended
                && isInternal(ended.getToolCallName())) markInternal(id);
        if (internalCalls.contains(id)) {
            run.takeArguments(id);
            run.takeToolResult(id);
            return;
        }
        if (raw.messageId() == null || raw.messageId().isBlank()) throw invalid();
        var identity = new ResultIdentity(raw.messageId(), fingerprint(Objects.toString(raw.content(), "")));
        Call call = calls.get(id);
        if (call == null) {
            if (!resumed.contains(id)) throw invalid();
            var previous = resumedResults.putIfAbsent(id, identity);
            if (previous != null) {
                if (!previous.equals(identity)) throw invalid();
                return;
            }
        } else if (call.result != null) {
            if (!call.result.equals(identity)) throw invalid();
            return;
        }
        Map<String, Object> safe = run.takeToolResult(id);
        String content;
        if (safe == null) {
            ToolResultState status = source instanceof ToolResultEndEvent end ? end.getState() : null;
            if (abandoned.contains(id)) {
                content = "{\"kind\":\"TOOL_ERROR\",\"summary\":\"Tool approval was abandoned\"}";
            } else if (status == ToolResultState.DENIED) {
                content = "{\"kind\":\"TOOL_ERROR\",\"summary\":\"Tool approval was denied\"}";
            } else if (status == ToolResultState.ERROR) {
                content = "{\"kind\":\"TOOL_ERROR\",\"summary\":\"Tool did not complete\"}";
            } else {
                content = "{\"kind\":\"TOOL_RESULT\",\"summary\":\"Tool completed\"}";
            }
        } else {
            try {
                content = mapper.writeValueAsString(safe);
            } catch (com.fasterxml.jackson.core.JsonProcessingException exception) {
                throw invalid();
            }
        }
        if (size(content) > MAX_RESULT) throw invalid();
        var result = new AguiEvent.ToolCallResult(raw.threadId(), raw.runId(), id, content, "tool",
                raw.messageId(), raw.timestamp(), null);
        Map<String, Object> arguments = run.takeArguments(id);
        if (call == null) {
            outbound.add(result);
            return;
        }
        call.result = identity;
        if (call.closed) {
            outbound.add(result);
        } else {
            reserve(size(content));
            call.earlyResult = result;
            if (arguments != null) {
                call.generationFinished = true;
                close(context, id, call, arguments, outbound);
            }
        }
    }

    private JsonNode publicValue(JsonNode node) {
        if (node.isObject()) {
            ObjectNode safe = mapper.createObjectNode();
            node.properties().forEach(entry -> {
                String key = sanitizer.sanitize(entry.getKey());
                if (!key.equals(entry.getKey())) return;
                String normalized = key.toLowerCase(java.util.Locale.ROOT).replaceAll("[^a-z0-9]", "");
                if (Set.of("authorization", "apikey", "token", "password", "secret", "accesstoken", "cookie").contains(normalized)) {
                    safe.put(key, "[REDACTED]");
                } else {
                    safe.set(key, publicValue(entry.getValue()));
                }
            });
            return safe;
        }
        if (node.isArray()) {
            var safe = mapper.createArrayNode();
            node.forEach(value -> safe.add(publicValue(value)));
            return safe;
        }
        return node.isTextual() ? mapper.getNodeFactory().textNode(
                BoundedText.sanitizeAndLimit(node.textValue(), sanitizer, MAX_ARGS)) : node;
    }

    private int size(String text) {
        return text.getBytes(StandardCharsets.UTF_8).length;
    }

    private String fingerprint(String text) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(text.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is unavailable", exception);
        }
    }

    private String argumentFingerprint(JsonNode tree) {
        try {
            return fingerprint(mapper.writer().with(SerializationFeature.ORDER_MAP_ENTRIES_BY_KEYS)
                    .writeValueAsString(mapper.convertValue(tree, Object.class)));
        } catch (com.fasterxml.jackson.core.JsonProcessingException exception) {
            throw invalid();
        }
    }

    private void reserve(int bytes) {
        if (bytes > TOTAL_BYTES - pendingBytes) throw invalid();
        pendingBytes += bytes;
    }

    private IllegalStateException invalid() {
        var failure = new IllegalStateException("Invalid or oversized native tool lifecycle");
        LOG.debug("Rejected native tool lifecycle", failure);
        return failure;
    }

    private static final class Call {
        final String reply;
        final String name;
        final String parent;
        final String previousArguments;
        final List<String> fragments = new ArrayList<>();
        AguiEvent.ToolCallEnd end;
        AguiEvent.ToolCallResult earlyResult;
        ResultIdentity result;
        String argumentFingerprint;
        boolean generationFinished;
        boolean useActingArguments;
        boolean closed;
        int bytes;

        Call(String reply, String name, String parent, String previousArguments) {
            this.reply = reply;
            this.name = name;
            this.parent = parent;
            this.previousArguments = previousArguments;
        }
    }

    private record ResultIdentity(String messageId, String digest) { }
}
