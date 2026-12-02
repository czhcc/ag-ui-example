package com.ac.runtime.agentscope;

import com.ac.richui.core.context.RunScope;
import io.agentscope.core.event.CustomEvent;
import io.agentscope.core.util.JsonUtils;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;

/** Mutable, call-local bridge carried as a typed AgentScope RuntimeContext attribute. */
public final class AgentScopeRunContext {
    private final RunScope scope;
    private final Queue<CustomEvent> pendingEvents = new ConcurrentLinkedQueue<>();
    private final Consumer<CustomEvent> eventConsumer;
    private final AgentScopeRunPolicy.McpGuard mcpGuard;
    private final Map<String, Map<String, Object>> toolResults = new java.util.concurrent.ConcurrentHashMap<>();
    private final Map<String, Map<String, Object>> arguments = new java.util.concurrent.ConcurrentHashMap<>();
    private final Map<String, Consumer<Map<String, Object>>> reopenedChecks = new java.util.concurrent.ConcurrentHashMap<>();
    private final java.util.Set<String> dispatched = java.util.concurrent.ConcurrentHashMap.newKeySet();
    private final AtomicReference<String> clarification = new AtomicReference<>();

    public AgentScopeRunContext(RunScope scope) {
        this(scope, null);
    }

    public AgentScopeRunContext(RunScope scope, Consumer<CustomEvent> eventConsumer) {
        this(scope, eventConsumer, null);
    }

    AgentScopeRunContext(RunScope scope, Consumer<CustomEvent> eventConsumer, AgentScopeRunPolicy.McpGuard mcpGuard) {
        this.scope = Objects.requireNonNull(scope, "scope must not be null");
        this.eventConsumer = eventConsumer;
        this.mcpGuard = mcpGuard;
    }

    Map<String, Object> authorizeMcp(String server, String tool, Map<String, Object> schema,
                                     Map<String, Object> arguments) {
        if (mcpGuard == null) return arguments;
        try {
            return mcpGuard.authorize(server, tool, schema, arguments);
        } catch (AgentScopeRunPolicy.ClarificationRequired needed) {
            clarification.compareAndSet(null, needed.getMessage());
            throw needed;
        }
    }

    String clarification() { return clarification.get(); }

    public RunScope scope() {
        return scope;
    }

    public void emit(String name, Map<String, Object> value) {
        CustomEvent event = new CustomEvent(name, value);
        if ("ac.rich-ui.tool-result".equals(name) && value.get("toolCallId") instanceof String id) {
            toolResults.putIfAbsent(id, Map.copyOf(value));
            if (eventConsumer != null) return;
        }
        if (eventConsumer != null) {
            eventConsumer.accept(event);
        } else {
            pendingEvents.add(event);
        }
    }

    synchronized void recordArguments(List<io.agentscope.core.message.ToolUseBlock> calls) {
        if (calls.size() > AgentScopeToolEvents.IN_FLIGHT
                || dispatched.size() + calls.size() > AgentScopeToolEvents.MAX_CALLS) {
            throw new IllegalStateException("Too many tool calls in one run");
        }
        int bytes = 0;
        var batch = new java.util.HashSet<String>();
        for (var call : calls) {
            String id = call.getId();
            if (id == null || id.isBlank() || !batch.add(id) || dispatched.contains(id)) {
                throw new IllegalStateException("Tool execution ID was already dispatched");
            }
            var check = reopenedChecks.get(id);
            if (check != null) check.accept(call.getInput());
            int size = JsonUtils.resolveToolCallArgsJson(call).getBytes(StandardCharsets.UTF_8).length;
            if (size > AgentScopeToolEvents.MAX_ARGS || size > AgentScopeToolEvents.TOTAL_BYTES - bytes) {
                throw new IllegalStateException("Native tool arguments exceed the execution limit");
            }
            bytes += size;
        }
        for (var call : calls) arguments.put(call.getId(), call.getInput());
        dispatched.addAll(batch);
    }

    synchronized void checkReopenedArguments(String id, Consumer<Map<String, Object>> check) {
        if (dispatched.contains(id)) throw new IllegalStateException("A dispatched tool cannot reopen its arguments");
        reopenedChecks.put(id, check);
    }

    Map<String, Object> takeArguments(String callId) {
        reopenedChecks.remove(callId);
        return arguments.remove(callId);
    }

    Map<String, Object> takeToolResult(String callId) {
        return toolResults.remove(callId);
    }

    public List<CustomEvent> drainEvents() {
        List<CustomEvent> drained = new ArrayList<>();
        CustomEvent event;
        while ((event = pendingEvents.poll()) != null) drained.add(event);
        return List.copyOf(drained);
    }
}
