package com.ac.runtime.agentscope;

import com.ac.agui.web.stream.AgUiEventStream;
import com.ac.richui.core.context.RunScope;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.agentscope.core.agui.model.RunAgentInput;
import java.time.Duration;
import io.agentscope.core.agui.event.AguiEvent;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;


class AgentScopeNativeCustomTest {
    private final ObjectMapper mapper = new ObjectMapper();

    private JsonNode nativeFrame(AguiEvent.Custom event) throws Exception {
        var stream = new AgUiEventStream(mapper, Duration.ofMinutes(5), 32, 128);
        var scope = new RunScope("tenant", "user", "thread", "run", null);
        stream.register(scope, RunAgentInput.builder().threadId("thread").runId("run").build(), "fingerprint");
        stream.publish(scope, new AguiEvent.RunStarted("thread", "run"));
        stream.publish(scope, event);
        stream.publish(scope, new AguiEvent.RunFinished("thread", "run", null, null, null, null));
        return mapper.readTree(stream.open(scope, "run:1").blockFirst(Duration.ofSeconds(2)).data());
    }

    @Test
    void keepsValidatedRichUiProfileAcrossTheOfficialAdapterBoundary() throws Exception {
        var value = Map.<String, Object>of(
                "profile", "ac.rich-ui",
                "profileVersion", "1.0",
                "surfaceId", "surface-1",
                "dataRef", "result-1",
                "components", List.of(Map.of(
                        "id", "table-1", "type", "Table", "props", Map.of())));
        var surface = nativeFrame(new AguiEvent.Custom("thread", "run", "ui.surface.create", value)).path("value");
        assertEquals("ac.rich-ui", surface.path("profile").asText());
        assertEquals("1.0", surface.path("profileVersion").asText());
    }

    @Test
    void mapsToolSurfaceUpdateWithReplacementComponentsAndRevision() throws Exception {
        var props = Map.<String, Object>of("title", "Expanded tree",
                "encoding", Map.of("id", "nodeId", "label", "name"));
        var value = Map.<String, Object>of(
                "profile", "ac.rich-ui", "profileVersion", "1.1",
                "surfaceId", "surface-1", "dataRef", "result-2", "revision", 2,
                "components", List.of(Map.of("id", "org-tree", "type", "Tree", "props", props)));
        var surface = nativeFrame(new AguiEvent.Custom("thread", "run", "ui.surface.update", value)).path("value");
        assertEquals("surface-1", surface.path("surfaceId").asText());
        assertEquals("result-2", surface.path("dataRef").asText());
        assertEquals(2, surface.path("revision").asInt());
        var component = surface.path("components").get(0);
        assertEquals("org-tree", component.path("id").asText());
        assertEquals("Tree", component.path("type").asText());
        assertEquals(mapper.valueToTree(props), component.path("props"));
    }

    @Test
    void preservesScopedSubagentCustomEvents() throws Exception {
        var custom = nativeFrame(new AguiEvent.Custom("thread", "run", "subagent.task.completed", Map.of("taskId", "task-1")));
        assertEquals("subagent.task.completed", custom.path("name").asText());
        assertEquals("task-1", custom.path("value").path("taskId").asText());
    }

    @Test
    void wrapsScalarCustomEventValues() throws Exception {
        var custom = nativeFrame(new AguiEvent.Custom("thread", "run", "token_usage", 42));
        assertEquals(42, custom.path("value").path("value").asInt());
    }
}
