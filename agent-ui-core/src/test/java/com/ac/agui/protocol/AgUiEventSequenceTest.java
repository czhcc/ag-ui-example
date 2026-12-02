package com.ac.agui.protocol;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.ac.agui.web.stream.AgUiEventStream;
import com.ac.mcp.contract.presentation.ComponentSpec;
import com.ac.mcp.contract.presentation.SurfaceSpec;
import com.ac.richui.core.context.RunScope;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.agentscope.core.agui.event.AguiEvent;
import io.agentscope.core.agui.model.RunAgentInput;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class AgUiEventSequenceTest {
    private final ObjectMapper mapper = new ObjectMapper();
    private final RunScope scope = new RunScope("tenant", "user", "thread", "run", null);

    @Test
    void emitsOneCanonicalSequenceAndExactlyOneTerminalEvent() throws Exception {
        var stream = register();
        stream.publish(scope, new AguiEvent.RunStarted("thread", "run"));
        stream.publish(scope, new AguiEvent.TextMessageStart("thread", "run", "answer", "assistant"));
        stream.publish(scope, new AguiEvent.TextMessageContent("thread", "run", "answer", "answer"));
        stream.publish(scope, new AguiEvent.ToolCallStart("thread", "run", "call-1", "search"));
        stream.publish(scope, new AguiEvent.ToolCallEnd("thread", "run", "call-1"));
        stream.publish(scope, new AguiEvent.ToolCallResult("thread", "run", "call-1",
                "{\"kind\":\"RICH_RESULT\",\"summary\":\"one row\",\"resultRef\":\"result-1\"}", "tool", "result-message"));
        stream.publish(scope, surface("surface-1", "table-1", "Table"));
        stream.publish(scope, new AguiEvent.TextMessageEnd("thread", "run", "answer"));
        stream.publish(scope, new AguiEvent.RunFinished("thread", "run", null, null, null, null));
        stream.failIfMissing(scope, "LATE");

        List<JsonNode> events = frames(stream);
        assertEquals(List.of("RUN_STARTED", "STATE_SNAPSHOT", "TEXT_MESSAGE_START", "TEXT_MESSAGE_CONTENT",
                "TOOL_CALL_START", "TOOL_CALL_END", "TOOL_CALL_RESULT", "CUSTOM", "TEXT_MESSAGE_END", "RUN_FINISHED"),
                events.stream().map(event -> event.path("type").asText()).toList());
        assertEquals(1, events.stream().filter(event ->
                event.path("type").asText().matches("RUN_FINISHED|RUN_ERROR")).count());
        assertEquals("result-message", events.get(6).path("messageId").asText());
    }

    @Test
    void repeatedRenderOfTheSameResultViewEmitsOneSurface() throws Exception {
        var stream = register();
        stream.publish(scope, new AguiEvent.RunStarted("thread", "run"));
        stream.publish(scope, surface("surface-1", "city-stat", "Chart"));
        stream.publish(scope, surface("surface-2", "city-stat", "Chart"));
        stream.publish(scope, surface("surface-3", "activity-timeline", "Timeline"));
        stream.publish(scope, new AguiEvent.RunFinished("thread", "run", null, null, null, null));
        assertEquals(List.of("surface-1", "surface-3"), frames(stream).stream()
                .filter(event -> "CUSTOM".equals(event.path("type").asText()))
                .map(event -> event.path("value").path("surfaceId").asText()).toList());
    }

    private AgUiEventStream register() {
        var stream = new AgUiEventStream(mapper, Duration.ofMinutes(5), 32, 128);
        stream.register(scope, RunAgentInput.builder().threadId("thread").runId("run").state(Map.of("page", 1)).build(), "fingerprint");
        return stream;
    }

    private AguiEvent.Custom surface(String id, String component, String type) {
        return new AguiEvent.Custom("thread", "run", "ui.surface.create",
                new SurfaceSpec(id, "result-1", List.of(new ComponentSpec(component, type, Map.of()))));
    }

    private List<JsonNode> frames(AgUiEventStream stream) throws Exception {
        return mapper.readerForListOf(JsonNode.class).readValue("[" + String.join(",",
                stream.open(scope, null).map(AgUiEventStream.EncodedEvent::data).collectList().block(Duration.ofSeconds(2))) + "]");
    }
}
