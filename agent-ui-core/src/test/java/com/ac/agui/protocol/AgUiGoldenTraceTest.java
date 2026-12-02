package com.ac.agui.protocol;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import com.ac.agui.web.stream.AgUiEventStream;
import com.ac.mcp.contract.presentation.ComponentSpec;
import com.ac.mcp.contract.presentation.SurfaceSpec;
import com.ac.richui.core.context.RunScope;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.agentscope.core.agui.event.AguiEvent;
import io.agentscope.core.agui.model.RunAgentInput;
import java.io.InputStream;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class AgUiGoldenTraceTest {
    private final ObjectMapper mapper = new ObjectMapper();

    @Test
    void encodesNativeModelsAsGoldenAgUiTrace() throws Exception {
        String thread = "thread-1";
        String run = "run-1";
        String assistant = "native-reply-text";
        var scope = new RunScope("tenant-1", "user-1", thread, run, null);
        var input = RunAgentInput.builder().threadId(thread).runId(run).state(Map.of("route", "/sales")).build();
        var stream = new AgUiEventStream(mapper, Duration.ofMinutes(5), 32, 128);
        stream.register(scope, input, "fingerprint");
        List<AguiEvent> nativeEvents = List.of(
                new AguiEvent.RunStarted(thread, run, null, input, 1_000L, null),
                new AguiEvent.TextMessageStart(thread, run, assistant, "assistant", 1_000L, null),
                new AguiEvent.TextMessageContent(thread, run, assistant, "hello", 1_000L, null),
                new AguiEvent.ToolCallStart(thread, run, "tool-1", "search", 1_000L, new AgUiWire.ToolParent(assistant)),
                new AguiEvent.ToolCallArgs(thread, run, "tool-1", "{\"q\":\"sales\"}", 1_000L, null),
                new AguiEvent.ToolCallEnd(thread, run, "tool-1", 1_000L, null),
                new AguiEvent.ToolCallResult(thread, run, "tool-1",
                        "{\"kind\":\"RICH_RESULT\",\"summary\":\"1 row\",\"resultRef\":\"result://1\"}", "tool",
                        "native-tool-result", 1_000L,
                        Map.of("resultJson", "DO_NOT_EXPOSE_FULL_RESULT", "secret", "DO_NOT_EXPOSE_SECRET")),
                new AguiEvent.Custom(thread, run, "ui.surface.create",
                        new SurfaceSpec("surface-1", "result://1", List.of(new ComponentSpec("c1", "Table", Map.of()))),
                        1_000L, null),
                new AguiEvent.TextMessageEnd(thread, run, assistant, 1_000L, null),
                new AguiEvent.RunFinished(thread, run, null, new AguiEvent.RunFinishedSuccessOutcome(), 1_000L, null));
        nativeEvents.forEach(event -> stream.publish(scope, event));
        List<String> encoded = stream.open(scope, null).map(AgUiEventStream.EncodedEvent::data).collectList().block(Duration.ofSeconds(2));
        JsonNode actual = mapper.readTree("[" + String.join(",", encoded) + "]");
        assertFalse(actual.toString().contains("DO_NOT_EXPOSE_FULL_RESULT"));
        assertFalse(actual.toString().contains("DO_NOT_EXPOSE_SECRET"));
        try (InputStream expected = getClass().getResourceAsStream("/ag-ui/golden-trace.json")) {
            assertEquals(mapper.readTree(expected), actual);
        }
    }
}
