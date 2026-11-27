package com.ac.runtime.agentscope;

import com.ac.richui.core.event.CustomRuntimeEvent;
import com.ac.richui.core.event.SurfaceCreated;
import com.ac.richui.core.event.SurfaceUpdated;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.agentscope.core.agui.event.AguiEvent;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;

class AgentScopeAgUiEventMapperTest {
    private final AgentScopeAgUiEventMapper mapper = new AgentScopeAgUiEventMapper(new ObjectMapper());

    @Test
    void keepsValidatedRichUiProfileAcrossTheOfficialAdapterBoundary() {
        var value = Map.<String, Object>of(
                "profile", "ac.rich-ui",
                "profileVersion", "1.0",
                "surfaceId", "surface-1",
                "dataRef", "result-1",
                "components", List.of(Map.of(
                        "id", "table-1", "type", "Table", "props", Map.of())));
        var mapped = mapper.map(new AguiEvent.Custom(
                "thread", "run", "ui.surface.create", value)).orElseThrow();

        SurfaceCreated surface = assertInstanceOf(SurfaceCreated.class, mapped);
        assertEquals("ac.rich-ui", surface.surface().profile());
        assertEquals("1.0", surface.surface().profileVersion());
    }

    @Test
    void mapsToolSurfaceUpdateWithReplacementComponentsAndRevision() {
        var props = Map.<String, Object>of("title", "Expanded tree",
                "encoding", Map.of("id", "nodeId", "label", "name"));
        var value = Map.<String, Object>of(
                "profile", "ac.rich-ui", "profileVersion", "1.1",
                "surfaceId", "surface-1", "dataRef", "result-2", "revision", 2,
                "components", List.of(Map.of("id", "org-tree", "type", "Tree", "props", props)));
        var local = mapper.map(new io.agentscope.core.event.CustomEvent("ui.surface.update", value)).orElseThrow();
        var adapter = mapper.map(new AguiEvent.Custom("thread", "run", "ui.surface.update", value)).orElseThrow();

        var surface = assertInstanceOf(SurfaceUpdated.class, local).surface();
        assertEquals(surface, assertInstanceOf(SurfaceUpdated.class, adapter).surface());
        assertEquals("surface-1", surface.surfaceId());
        assertEquals("result-2", surface.dataRef());
        assertEquals(2, surface.revision());
        var component = surface.components().getFirst();
        assertEquals("org-tree", component.id());
        assertEquals("Tree", component.type());
        assertEquals(props, component.props());
    }

    @Test
    void preservesScopedSubagentCustomEvents() {
        var mapped = mapper.map(new AguiEvent.Custom(
                "thread", "run", "subagent.task.completed", Map.of("taskId", "task-1")))
                .orElseThrow();
        CustomRuntimeEvent custom = assertInstanceOf(CustomRuntimeEvent.class, mapped);
        assertEquals("subagent.task.completed", custom.name());
        assertEquals("task-1", custom.value().get("taskId"));
    }

    @Test
    void wrapsScalarCustomEventValues() {
        var mapped = mapper.map(new AguiEvent.Custom(
                "thread", "run", "token_usage", 42)).orElseThrow();

        CustomRuntimeEvent custom = assertInstanceOf(CustomRuntimeEvent.class, mapped);
        assertEquals(42, custom.value().get("value"));
    }
}
