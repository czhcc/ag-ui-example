package com.ac.runtime.agentscope;

import com.ac.richui.core.context.RunScope;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.agentscope.core.agui.adapter.AguiAdapterConfig;
import io.agentscope.core.agui.adapter.strategy.AguiStreamContext;
import io.agentscope.core.agui.event.AguiEvent;
import io.agentscope.core.agui.event.AguiEventType;
import io.agentscope.core.event.AgentEvent;
import io.agentscope.core.event.ModelCallEndEvent;
import io.agentscope.core.event.ToolCallDeltaEvent;
import io.agentscope.core.event.ToolCallEndEvent;
import io.agentscope.core.event.ToolCallStartEvent;
import io.agentscope.core.event.ToolResultEndEvent;
import io.agentscope.core.message.ToolUseBlock;
import io.agentscope.core.message.ToolResultState;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Injects source sequences the pinned ReAct fixture does not produce on demand. */
class AgentScopeToolEventsTest {
    private final AgentScopeRunContext run = new AgentScopeRunContext(new RunScope("tenant", "user", "t", "r", null));
    private final AguiStreamContext context = new AguiStreamContext("t", "r", AguiAdapterConfig.builder().build());
    private final AgentScopeToolEvents output = new AgentScopeToolEvents(new ObjectMapper(), run, Map.of(), List.of());

    @Test
    void opensEachCallOnceAndHoldsTheEarlyEndUntilItsSourceCompletes() {
        assertEquals(List.of(AguiEventType.TOOL_CALL_START), types(start("reply", "tool")));
        assertTrue(start("reply", "tool").isEmpty());
        assertTrue(end("reply", "tool").isEmpty());
        assertTrue(end("reply", "tool").isEmpty());
        assertTrue(args("reply", "tool", "{\"n\":").isEmpty());
        assertTrue(args("reply", "tool", "12}").isEmpty());
        assertEquals(List.of(AguiEventType.TOOL_CALL_ARGS, AguiEventType.TOOL_CALL_ARGS, AguiEventType.TOOL_CALL_END),
                types(send(new ModelCallEndEvent("reply", null))));
        assertEquals(List.of(AguiEventType.TOOL_CALL_RESULT), types(result("tool", "message")));
        assertTrue(result("tool", "message").isEmpty());
        assertThrows(IllegalStateException.class, () -> result("tool", "not-the-same-message"));
        assertThrows(IllegalStateException.class, () -> args("reply", "tool", "x"));
    }

    @Test
    void tracksAnEarlyResultAndEmitsItOnlyAfterArgumentsClose() {
        start("reply", "tool");
        end("reply", "tool");
        assertTrue(result("tool", "message").isEmpty());
        args("reply", "tool", "{}");
        assertEquals(List.of(AguiEventType.TOOL_CALL_ARGS, AguiEventType.TOOL_CALL_END, AguiEventType.TOOL_CALL_RESULT),
                types(send(new ModelCallEndEvent("reply", null))));
    }

    @Test
    void usesTheActingArgumentsWhenTheProviderFragmentHasNoCallId() {
        start("reply", "tool");
        args("reply", "tool", "{\"n\":");
        assertTrue(send(new ToolCallDeltaEvent("reply", "", null, "12}")).isEmpty());
        assertTrue(args("reply", "provisional", "discarded fragment").isEmpty());
        assertTrue(end("reply", "provisional").isEmpty());
        end("reply", "tool");
        assertTrue(send(new ModelCallEndEvent("reply", null)).isEmpty());
        run.recordArguments(List.of(new ToolUseBlock("tool", "fixture", Map.of("n", 12))));
        var frames = result("tool", "message");
        assertEquals(List.of(AguiEventType.TOOL_CALL_ARGS, AguiEventType.TOOL_CALL_END, AguiEventType.TOOL_CALL_RESULT),
                types(frames));
        assertEquals("{\"n\":12}", ((AguiEvent.ToolCallArgs) frames.getFirst()).delta());
    }

    @Test
    void ignoresAProviderContinuationStartWithoutAName() {
        start("reply", "tool");
        assertTrue(send(new ToolCallStartEvent("reply", "tool", ""),
                new AguiEvent.ToolCallStart("t", "r", "tool", "")).isEmpty());
        end("reply", "tool");
        args("reply", "tool", "{");
        assertTrue(send(new ToolCallDeltaEvent("reply", "tool", "__stream_continuation__", "}")).isEmpty());
        assertEquals(List.of(AguiEventType.TOOL_CALL_ARGS, AguiEventType.TOOL_CALL_ARGS, AguiEventType.TOOL_CALL_END),
                types(send(new ModelCallEndEvent("reply", null))));
    }

    @Test
    void rejectsMissingCorrelationAndMalformedArguments() {
        assertTrue(args("unregistered-reply", "unregistered", "{}").isEmpty());
        assertThrows(IllegalStateException.class, () -> result("unregistered", "message"));
        start("reply", "tool");
        assertThrows(IllegalStateException.class, () -> start("untrusted-reopen", "tool"));
        end("reply", "tool");
        args("reply", "tool", "{}{}");
        assertTrue(send(new ModelCallEndEvent("reply", null)).isEmpty());
        assertThrows(IllegalStateException.class, () -> send(new ModelCallEndEvent("reply", null),
                new AguiEvent.RunFinished("t", "r", null, null, null, null)));
    }

    @Test
    void enforcesUtf8FragmentAndConcurrentLimits() {
        start("reply", "tool");
        assertThrows(IllegalStateException.class, () -> args("reply", "tool", "界".repeat(11_000)));
        for (int index = 0; index < 1_024; index++) args("reply", "tool", " ");
        assertThrows(IllegalStateException.class, () -> args("reply", "tool", " "));
        for (int index = 1; index < AgentScopeToolEvents.IN_FLIGHT; index++) start("reply", "parallel-" + index);
        assertThrows(IllegalStateException.class, () -> start("reply", "beyond-parallel-limit"));
    }

    @Test
    void includesEarlyResultsInTheRunByteLimit() {
        for (int index = 0; index < AgentScopeToolEvents.IN_FLIGHT; index++) {
            var id = "parallel-" + index;
            start("reply", id);
            args("reply", id, " ".repeat(AgentScopeToolEvents.MAX_ARGS));
        }
        assertThrows(IllegalStateException.class, () -> result("parallel-0", "message"));
    }

    @Test
    void closesAnAuthorizedReopenWithoutAppendingASecondArgumentDocumentOrDispatchingTwice() {
        start("first", "tool");
        args("first", "tool", "{\"b\":2,\"a\":1}");
        end("first", "tool");
        assertEquals(List.of(AguiEventType.TOOL_CALL_ARGS, AguiEventType.TOOL_CALL_END),
                types(send(new ModelCallEndEvent("first", null))));
        assertEquals(List.of(AguiEventType.TOOL_CALL_START),
                types(send(new ToolCallStartEvent("next", "tool", "fixture"))));
        args("next", "tool", "{\"a\":1,\"b\":2}");
        assertTrue(send(new ToolCallEndEvent("next", "tool", "fixture")).isEmpty());
        assertEquals(List.of(AguiEventType.TOOL_CALL_END), types(send(new ModelCallEndEvent("next", null))));
        assertThrows(IllegalStateException.class, () ->
                run.recordArguments(List.of(new ToolUseBlock("tool", "fixture", Map.of("a", 2, "b", 2)))));
        var stable = new ToolUseBlock("tool", "fixture", Map.of("b", 2, "a", 1));
        run.recordArguments(List.of(stable));
        assertThrows(IllegalStateException.class, () -> run.recordArguments(List.of(stable)));
        assertEquals(List.of(AguiEventType.TOOL_CALL_RESULT), types(result("tool", "message")));
    }

    private List<AguiEvent> start(String reply, String id) {
        return send(new ToolCallStartEvent(reply, id, "fixture"), new AguiEvent.ToolCallStart("t", "r", id, "fixture"));
    }

    private List<AguiEvent> end(String reply, String id) {
        return send(new ToolCallEndEvent(reply, id, "fixture"), new AguiEvent.ToolCallEnd("t", "r", id));
    }

    private List<AguiEvent> args(String reply, String id, String part) {
        return send(new ToolCallDeltaEvent(reply, id, "fixture", part), new AguiEvent.ToolCallArgs("t", "r", id, part));
    }

    private List<AguiEvent> result(String id, String message) {
        return send(new ToolResultEndEvent("reply", id, "fixture", ToolResultState.SUCCESS),
                new AguiEvent.ToolCallResult("t", "r", id, "fixture result", "tool", message, null, null));
    }

    private List<AguiEvent> send(AgentEvent source, AguiEvent... events) {
        return output.enrich(source, List.of(events), context);
    }

    private List<AguiEventType> types(List<AguiEvent> events) {
        return events.stream().map(AguiEvent::getType).toList();
    }
}
