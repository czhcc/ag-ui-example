package com.ac.agui.web.stream;

import com.ac.agui.protocol.AgUiProtocolException;
import com.ac.agui.protocol.AgUiRunInputDecoder.Decoded;
import com.ac.agui.protocol.AgUiWire;
import com.ac.richui.core.context.RunScope;
import com.ac.richui.core.text.BoundedText;
import com.ac.richui.core.text.SensitiveTextSanitizer;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.networknt.schema.SchemaRegistry;
import com.networknt.schema.SpecificationVersion;
import io.agentscope.core.agui.AguiInterruptConstants;
import io.agentscope.core.agui.event.AguiEvent;
import io.agentscope.core.agui.model.AguiMessage;
import io.agentscope.core.agui.model.AguiResume;
import io.agentscope.core.agui.model.RunAgentInput;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.core.publisher.Sinks;

/** In-process authority for run registration, approval consumption and scoped SSE replay. */
public final class AgUiEventStream implements AgUiRunStateStore {
    private static final Duration APPROVAL_TTL = Duration.ofMinutes(5);
    private static final int MAX_APPROVAL_REASON = 2_000;
    private static final Map<String, Object> PERMISSION_RESPONSE_SCHEMA = Map.of(
            "type", "object",
            "required", List.of("approved"),
            "additionalProperties", false,
            "properties", Map.of(
                    "approved", Map.of("type", "boolean"),
                    "reason", Map.of("type", "string", "maxLength", MAX_APPROVAL_REASON)));
    private static final int HISTORY_LIMIT = 128;
    private final Map<RunKey, RunState> runs = new HashMap<>();
    private final Map<ThreadKey, RunState> paused = new HashMap<>();
    private final Set<ThreadKey> resuming = new HashSet<>();
    private final Set<ThreadKey> unresolvedCheckpoints = new HashSet<>();
    private final ObjectMapper mapper;
    private final AgUiWire wire;
    private final Duration retention;
    private final int replayLimit;
    private final int maximumRuns;
    private final Clock clock;
    private final SensitiveTextSanitizer sanitizer = new SensitiveTextSanitizer();
    private final SchemaRegistry approvalSchemas = SchemaRegistry.withDefaultDialect(SpecificationVersion.DRAFT_2020_12);

    public AgUiEventStream(ObjectMapper mapper, Duration retention, int replayLimit, int maximumRuns) {
        this(mapper, retention, replayLimit, maximumRuns, Clock.systemUTC());
    }

    AgUiEventStream(ObjectMapper mapper, Duration retention, int replayLimit, int maximumRuns, Clock clock) {
        this.mapper = Objects.requireNonNull(mapper);
        this.wire = new AgUiWire(mapper);
        this.retention = Objects.requireNonNull(retention);
        this.replayLimit = Math.max(16, replayLimit);
        this.maximumRuns = Math.max(128, maximumRuns);
        this.clock = Objects.requireNonNull(clock);
    }

    @Override
    public synchronized Registration register(RunScope scope, Decoded request, String fingerprint, String lastEventId) {
        prune();
        RunKey key = RunKey.from(scope);
        RunState existing = runs.get(key);
        if (existing != null) {
            if (!existing.fingerprint.equals(fingerprint)) throw error("RUN_ID_CONFLICT", "Run ID already in use");
            cursor(existing, lastEventId);
            existing.updatedAt = clock.instant();
            return new Registration(scope, false, Map.of(), existing.sharedState);
        }
        if (lastEventId != null && !lastEventId.isBlank()) {
            throw error("INVALID_LAST_EVENT_ID", "A cursor cannot start a new run");
        }
        ThreadKey thread = thread(scope);
        if (unresolvedCheckpoints.contains(thread)) {
            throw error("INVALID_RESUME", "Approval checkpoint could not be cleared; start a new thread");
        }
        if (resuming.contains(thread)) throw error("INVALID_RESUME", "Approval recovery is already in progress");
        if (runs.size() + unresolvedCheckpoints.size() >= maximumRuns) {
            throw error("RUN_CAPACITY_EXCEEDED", "AG-UI run capacity exceeded");
        }
        validateHistory(scope, request.input().getMessages());
        RunState previous = paused.get(thread);
        Map<String, AguiEvent.Interrupt> approvals = verifyResume(previous, request);
        String parent = verifiedParent(scope, request.parentRunId(), previous, approvals);
        JsonNode state = request.sharedState();
        if (!approvals.isEmpty() && previous != null) {
            if (state != null && !Objects.equals(state, previous.sharedState)
                    && !(state.isObject() && state.isEmpty() && previous.sharedState == null)) {
                throw error("INVALID_RESUME", "Resume state does not match the paused run");
            }
            if (state == null) state = previous.sharedState;
        }
        RunState created = new RunState(scope, parent, state, fingerprint, clock.instant(), replayLimit, !approvals.isEmpty());
        // All checks, registration, and transfer of approval ownership share this lock.
        runs.put(key, created);
        if (previous != null) {
            resuming.add(thread);
            paused.remove(thread, previous);
            previous.approvals = Map.of();
        }
        return new Registration(scope, true, approvals, state);
    }

    public Registration register(RunScope scope, Decoded request, String fingerprint) {
        return register(scope, request, fingerprint, null);
    }

    public Registration register(RunScope scope, RunAgentInput input, String fingerprint) {
        JsonNode state = input.hasState() ? mapper.valueToTree(input.getState()) : null;
        return register(scope, new Decoded(input, null, state, false), fingerprint, null);
    }

    private Map<String, AguiEvent.Interrupt> verifyResume(RunState previous, Decoded request) {
        List<AguiResume> replies = request.input().getResume();
        if (previous == null && replies.isEmpty()) return Map.of();
        if (previous == null || (request.parentRunId() != null && !previous.scope.runId().equals(request.parentRunId()))) {
            throw error("INVALID_RESUME", "No approval set matches this run");
        }
        if (previous.approvals.size() != replies.size()) throw error("INVALID_RESUME", "An answer is required for every approval");
        Set<String> ids = new HashSet<>();
        for (AguiResume reply : replies) {
            AguiEvent.Interrupt original = previous.approvals.get(reply.getInterruptId());
            if (original == null || !ids.add(reply.getInterruptId())) {
                throw error("INVALID_RESUME", "Approval identifiers must match the paused run");
            }
            JsonNode payload = mapper.valueToTree(reply.getPayload());
            if (payload.has("editedArgs")) {
                throw error("INVALID_RESUME", "Editing approval arguments is not supported");
            }
            if (reply.isCancelled()) {
                if (isPermissionConfirmation(original) && !payload.isNull()) {
                    if (payload instanceof ObjectNode decision && !decision.has("approved")) {
                        decision.put("approved", false);
                    }
                    if (!validDecision(payload, original)) {
                        throw error("INVALID_RESUME", "Invalid approval abandonment payload");
                    }
                }
                continue;
            }
            if (!reply.isResolved() || !clock.instant().isBefore(Instant.parse(original.expiresAt()))
                    || !validDecision(payload, original)) {
                throw error("INVALID_RESUME", "Invalid or expired approval decision");
            }
        }
        return previous.approvals;
    }

    private boolean validDecision(JsonNode payload, AguiEvent.Interrupt interrupt) {
        if (!payload.isObject() || !payload.path("approved").isBoolean()) return false;
        if (!isPermissionConfirmation(interrupt) && payload.has("reason")
                && (!payload.get("reason").isTextual() || payload.get("reason").asText().length() > MAX_APPROVAL_REASON)) {
            return false;
        }
        Map<String, Object> schema = responseSchema(interrupt);
        if (schema == null) return true;
        try {
            JsonNode trusted = mapper.valueToTree(schema);
            return localSchema(trusted) && approvalSchemas.getSchema(trusted).validate(payload).isEmpty();
        } catch (RuntimeException exception) {
            return false;
        }
    }

    private static boolean isPermissionConfirmation(AguiEvent.Interrupt interrupt) {
        return AguiInterruptConstants.TOOL_CALL_INTERRUPT_REASON.equals(interrupt.reason())
                && interrupt.metadata() != null
                && AguiInterruptConstants.INTERRUPT_KIND_PERMISSION_CONFIRM.equals(
                        interrupt.metadata().get(AguiInterruptConstants.METADATA_AGENTSCOPE_INTERRUPT_KIND));
    }

    private static Map<String, Object> responseSchema(AguiEvent.Interrupt interrupt) {
        return isPermissionConfirmation(interrupt) ? PERMISSION_RESPONSE_SCHEMA : interrupt.responseSchema();
    }

    private boolean localSchema(JsonNode node) {
        if (node.isObject()) {
            for (String key : List.of("$ref", "$dynamicRef", "$recursiveRef")) {
                if (node.has(key) && !node.path(key).asText().startsWith("#")) return false;
            }
            // The default dialect is fixed and no externally named resources are resolved.
            if (node.has("$schema") || node.has("$id")) return false;
        }
        for (JsonNode child : node) if (!localSchema(child)) return false;
        return true;
    }

    private String verifiedParent(RunScope scope, String offered, RunState previous,
                                  Map<String, AguiEvent.Interrupt> approvals) {
        if (!approvals.isEmpty()) return previous.scope.runId();
        if (offered == null) return null;
        RunState parent = runs.get(RunKey.from(new RunScope(scope.tenantId(), scope.userId(), scope.threadId(), offered, null)));
        if (parent == null || !parent.terminal) throw error("INVALID_PARENT_RUN", "Parent run is not available");
        return offered;
    }

    private void validateHistory(RunScope scope, List<AguiMessage> messages) {
        for (AguiMessage message : messages) {
            if (!message.isToolMessage()) continue;
            boolean authorized = runs.values().stream()
                    .filter(run -> thread(run.scope).equals(thread(scope)) && run.terminal)
                    .map(run -> run.history.get(message.getId()))
                    .filter(Objects::nonNull)
                    .anyMatch(frame -> frame.toolCallId().equals(message.getToolCallId())
                            && frame.content().equals(message.getTextContent()));
            if (!authorized) throw error("UNAUTHORIZED_TOOL_MESSAGE", "Tool message is not present in this session");
        }
    }

    @Override
    public synchronized Flux<EncodedEvent> open(RunScope scope, String lastEventId) {
        RunState state = runs.get(RunKey.from(scope));
        if (state == null) throw error("RUN_NOT_FOUND", "Unknown run ID");
        long after = cursor(state, lastEventId);
        return state.events.asFlux().filter(event -> event.sequence() > after);
    }

    private long cursor(RunState state, String eventId) {
        if (eventId == null || eventId.isBlank()) {
            if (state.sequence > replayLimit) throw error("REPLAY_WINDOW_EXPIRED", "Run start is outside the replay window");
            return 0;
        }
        String prefix = state.scope.runId() + ":";
        if (!eventId.startsWith(prefix)) throw error("INVALID_LAST_EVENT_ID", "Cursor does not belong to this run");
        try {
            long after = Long.parseLong(eventId.substring(prefix.length()));
            if (after < 0 || after > state.sequence) throw new NumberFormatException();
            if (after < Math.max(0, state.sequence - replayLimit)) {
                throw error("REPLAY_WINDOW_EXPIRED", "Cursor is outside the replay window");
            }
            return after;
        } catch (NumberFormatException exception) {
            throw error("INVALID_LAST_EVENT_ID", "Invalid replay cursor");
        }
    }

    @Override
    public synchronized void publish(RunScope scope, AguiEvent event) {
        RunState state = runs.get(RunKey.from(scope));
        if (state == null || state.terminal) return;
        if (!scope.threadId().equals(event.getThreadId()) || !scope.runId().equals(event.getRunId())) {
            throw new IllegalStateException("Cross-run native event");
        }
        if (event instanceof AguiEvent.RunStarted start) {
            started(state, start);
            return;
        }
        if (event instanceof AguiEvent.RunError runError) {
            terminal(state, runError, false);
            return;
        }
        if (!state.started) throw new IllegalStateException("Native event preceded RUN_STARTED");
        switch (event) {
            case AguiEvent.RunFinished finish -> {
                if (!state.messages.isEmpty() || !state.calls.isEmpty()) {
                    failIfMissing(scope, "INVALID_NATIVE_EVENT_SEQUENCE");
                    return;
                }
                if (finish.outcome() instanceof AguiEvent.RunFinishedInterruptOutcome interrupt) {
                    finish = captureApprovals(state, finish, interrupt);
                    if (paused.putIfAbsent(thread(scope), state) != null) {
                        failIfMissing(scope, "APPROVAL_SET_CONFLICT");
                        return;
                    }
                }
                terminal(state, finish, false);
                return;
            }
            case AguiEvent.TextMessageStart start -> {
                if (!state.messages.add(start.messageId())) throw new IllegalStateException("Message already open");
            }
            case AguiEvent.TextMessageContent content -> {
                if (!state.messages.contains(content.messageId())) throw new IllegalStateException("Message not open");
            }
            case AguiEvent.TextMessageEnd end -> {
                if (!state.messages.remove(end.messageId())) throw new IllegalStateException("Message not open");
            }
            case AguiEvent.ToolCallStart start -> {
                if (!state.calls.add(start.toolCallId())) throw new IllegalStateException("Tool call already open");
            }
            case AguiEvent.ToolCallArgs args -> {
                if (!state.calls.contains(args.toolCallId())) throw new IllegalStateException("Tool call not open");
            }
            case AguiEvent.ToolCallEnd end -> {
                if (!state.calls.remove(end.toolCallId())) throw new IllegalStateException("Tool call not open");
            }
            case AguiEvent.ToolCallResult result -> {
                if (state.calls.contains(result.toolCallId())) throw new IllegalStateException("Tool call is still open");
                if (state.history.size() < HISTORY_LIMIT) state.history.put(result.messageId(), result);
            }
            case AguiEvent.Custom custom -> {
                if (!Set.of("ui.surface.create", "ui.surface.update", "mcp.app.create", "token_usage").contains(custom.name())
                        && !custom.name().startsWith("subagent.")) return;
                if (custom.name().startsWith("subagent.") || "token_usage".equals(custom.name())) {
                    emit(state, safeDiagnostic(custom), false);
                    return;
                }
                if ("ui.surface.create".equals(custom.name())) {
                    JsonNode value = mapper.valueToTree(custom.value());
                    JsonNode ids = value.path("components");
                    var components = new java.util.ArrayList<String>();
                    ids.forEach(item -> components.add(item.path("id").asText()));
                    String key = value.path("dataRef").asText() + "|" + components;
                    if (!state.surfaces.add(key)) return;
                }
                String wireName = switch (custom.name()) {
                    case "ui.surface.create" -> "ac.rich-ui.surface.create";
                    case "ui.surface.update" -> "ac.rich-ui.surface.update";
                    case "mcp.app.create" -> "ac.mcp-apps.create";
                    default -> custom.name();
                };
                emit(state, new AguiEvent.Custom(custom.threadId(), custom.runId(), wireName,
                        custom.value(), custom.timestamp(), custom.rawEvent()), false);
                return;
            }
            default -> { return; }
        }
        emit(state, event, false);
    }

    private AguiEvent.Custom safeDiagnostic(AguiEvent.Custom custom) {
        var value = mapper.createObjectNode();
        if (custom.value() instanceof Number number) value.set("value", mapper.valueToTree(number));
        if (custom.value() instanceof Map<?, ?> fields) {
            for (String field : List.of("taskId", "agentId", "modelCall", "delta", "cumulative")) {
                Object item = fields.get(field);
                if (item instanceof String text) value.put(field, BoundedText.sanitizeAndLimit(text, sanitizer, 128));
                else if (item instanceof Map<?, ?> counters) {
                    var safe = value.putObject(field);
                    counters.forEach((key, count) -> {
                        if (key instanceof String name && name.matches("[a-zA-Z]{1,40}") && count instanceof Number) {
                            safe.set(name, mapper.valueToTree(count));
                        }
                    });
                }
            }
        }
        return new AguiEvent.Custom(custom.threadId(), custom.runId(), custom.name(), value, custom.timestamp(), null);
    }

    private AguiEvent.RunFinished captureApprovals(RunState state, AguiEvent.RunFinished finish,
                                                   AguiEvent.RunFinishedInterruptOutcome outcome) {
        if (outcome.interrupts().isEmpty() || outcome.interrupts().size() > 32) {
            throw new IllegalStateException("Invalid native approval set");
        }
        Instant now = clock.instant();
        Instant deadline = now.plus(retention.compareTo(APPROVAL_TTL) < 0 ? retention : APPROVAL_TTL);
        Map<String, AguiEvent.Interrupt> originals = new LinkedHashMap<>();
        for (AguiEvent.Interrupt original : outcome.interrupts()) {
            if (original.expiresAt() != null) {
                Instant upstream = Instant.parse(original.expiresAt());
                if (upstream.isBefore(deadline)) deadline = upstream;
            }
        }
        for (AguiEvent.Interrupt original : outcome.interrupts()) {
            var stored = new AguiEvent.Interrupt(original.id(), original.reason(), original.message(),
                    original.toolCallId(), original.responseSchema(), deadline.toString(), original.metadata());
            if (original.id().isBlank() || original.toolCallId() == null || originals.putIfAbsent(original.id(), stored) != null) {
                throw new IllegalStateException("Invalid native approval correlation");
            }
        }
        state.approvals = Map.copyOf(originals);
        var safe = originals.values().stream().map(item -> new AguiEvent.Interrupt(item.id(), item.reason(),
                item.message() == null ? null : BoundedText.sanitizeAndLimit(item.message(), sanitizer, 1_000),
                item.toolCallId(), responseSchema(item), item.expiresAt(), null)).toList();
        return new AguiEvent.RunFinished(finish.threadId(), finish.runId(), null,
                new AguiEvent.RunFinishedInterruptOutcome(safe), finish.timestamp(), null);
    }

    private void started(RunState state, AguiEvent.RunStarted start) {
        if (state.started) throw new IllegalStateException("Run already started");
        state.started = true;
        emit(state, start, false);
        if (state.sharedState != null) {
            Map<String, Object> data = state.sharedState.isObject() ? mapper.convertValue(state.sharedState,
                    new com.fasterxml.jackson.core.type.TypeReference<>() {}) : Map.of();
            emit(state, new AguiEvent.StateSnapshot(start.threadId(), start.runId(), data, start.timestamp(), null), false);
        }
    }

    @Override
    public synchronized boolean cancel(RunScope scope) {
        RunState state = runs.get(RunKey.from(scope));
        if (state == null || state.terminal) return false;
        if (!state.started) started(state, new AguiEvent.RunStarted(scope.threadId(), scope.runId()));
        for (String id : state.calls) emit(state, new AguiEvent.ToolCallEnd(scope.threadId(), scope.runId(), id), false);
        for (String id : state.messages) emit(state, new AguiEvent.TextMessageEnd(scope.threadId(), scope.runId(), id), false);
        terminal(state, new AguiEvent.RunFinished(scope.threadId(), scope.runId(), null, null, null, null), true);
        state.stop.tryEmitEmpty();
        return true;
    }

    @Override
    public synchronized Mono<Void> stopped(RunScope scope) {
        RunState state = runs.get(RunKey.from(scope));
        return state == null ? Mono.empty() : state.stop.asMono();
    }

    @Override
    public synchronized void failIfMissing(RunScope scope, String code) {
        RunState state = runs.get(RunKey.from(scope));
        if (state == null || state.terminal) return;
        String message = "RUN_TIMEOUT".equals(code) ? "智能体运行超时，请稍后重试。" : "Agent run failed";
        terminal(state, new AguiEvent.RunError(scope.threadId(), scope.runId(), message, code, null, null), false);
    }

    private void terminal(RunState state, AguiEvent event, boolean cancelled) {
        if (state.resumed) {
            ThreadKey thread = thread(state.scope);
            resuming.remove(thread);
            if (cancelled || event instanceof AguiEvent.RunError) unresolvedCheckpoints.add(thread);
        }
        state.terminal = true;
        state.messages.clear();
        state.calls.clear();
        state.surfaces.clear();
        emit(state, event, cancelled);
        state.events.tryEmitComplete();
    }

    private void emit(RunState state, AguiEvent event, boolean cancelled) {
        String json = wire.encode(event, state.parent, state.sharedState, cancelled);
        long sequence = ++state.sequence;
        state.events.tryEmitNext(new EncodedEvent(state.scope.runId() + ":" + sequence, sequence, json));
        state.updatedAt = clock.instant();
    }

    private void prune() {
        Instant cutoff = clock.instant().minus(retention);
        runs.values().removeIf(state -> {
            if (!state.terminal || !state.updatedAt.isBefore(cutoff)) return false;
            if (paused.remove(thread(state.scope), state)) unresolvedCheckpoints.add(thread(state.scope));
            return true;
        });
    }

    private ThreadKey thread(RunScope scope) {
        return new ThreadKey(scope.tenantId(), scope.userId(), scope.threadId());
    }

    private record ThreadKey(String tenantId, String userId, String threadId) { }

    private AgUiProtocolException error(String code, String message) {
        return new AgUiProtocolException(code, message);
    }

    private static final class RunState {
        final RunScope scope;
        final String parent;
        final JsonNode sharedState;
        final String fingerprint;
        final boolean resumed;
        final Sinks.Many<EncodedEvent> events;
        final Sinks.Empty<Void> stop = Sinks.empty();
        final Set<String> messages = new java.util.LinkedHashSet<>();
        final Set<String> calls = new java.util.LinkedHashSet<>();
        final Set<String> surfaces = new HashSet<>();
        final Map<String, AguiEvent.ToolCallResult> history = new HashMap<>();
        Map<String, AguiEvent.Interrupt> approvals = Map.of();
        Instant updatedAt;
        boolean started;
        boolean terminal;
        long sequence;

        RunState(RunScope scope, String parent, JsonNode sharedState, String fingerprint, Instant now, int replayLimit,
                 boolean resumed) {
            this.scope = scope;
            this.parent = parent;
            this.sharedState = sharedState == null ? null : sharedState.deepCopy();
            this.fingerprint = fingerprint;
            this.resumed = resumed;
            this.updatedAt = now;
            this.events = Sinks.many().replay().limit(replayLimit);
        }
    }

    private record RunKey(String tenantId, String userId, String threadId, String runId) {
        static RunKey from(RunScope scope) {
            return new RunKey(scope.tenantId(), scope.userId(), scope.threadId(), scope.runId());
        }
    }
}
