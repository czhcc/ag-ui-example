package com.ac.runtime.agentscope;

import com.ac.mcp.contract.presentation.ComponentSpec;
import com.ac.mcp.contract.presentation.TableColumn;
import com.ac.mcp.contract.presentation.TableMapping;
import com.ac.richui.core.context.AccessSubject;
import com.ac.richui.core.context.RunScope;
import com.ac.richui.core.observation.DefaultObservationBuilder;
import com.ac.richui.core.presentation.DefaultPresentationService;
import com.ac.richui.core.result.InMemoryResultStore;
import com.ac.richui.core.result.ResultAccessDeniedException;
import com.ac.richui.core.result.ResultReference;
import com.ac.richui.core.tool.ProcessedToolResult;
import com.ac.richui.core.tool.RawToolResult;
import com.ac.richui.core.tool.ToolIdentity;
import com.ac.richui.mcp.DefaultMcpResultDecoder;
import com.ac.richui.mcp.DefaultRichToolResultProcessor;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.agentscope.core.message.ToolUseBlock;
import io.agentscope.core.tool.ToolCallParam;
import java.io.InputStream;
import java.time.Clock;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RichResultContractTest {
    private final ObjectMapper mapper = new ObjectMapper();

    @Test
    void directToolsNeverPublishSuccessForAnInvalidOrRepeatedView() throws Exception {
        Map<String, Object> fixture;
        try (InputStream input = getClass().getResourceAsStream("/contracts/rich-table.json")) {
            fixture = mapper.readValue(input, new TypeReference<>() {});
        }
        var payload = mapper.valueToTree(fixture);
        var views = (com.fasterxml.jackson.databind.node.ArrayNode) payload.path("presentation").path("views");
        var view = (com.fasterxml.jackson.databind.node.ObjectNode) views.get(0);
        views.add(view.deepCopy().put("id", "duplicate"));
        views.add(view.deepCopy().put("id", "duplicate").put("title", "Different representation"));
        views.add(view.deepCopy().put("id", "illegal id"));
        Map<String, Object> extended = mapper.convertValue(payload, new TypeReference<>() {});
        var scope = new RunScope("tenant", "user", "thread", "run", "call");
        var store = new InMemoryResultStore(Duration.ofMinutes(5), 10);
        var processor = new DefaultRichToolResultProcessor(
                new DefaultMcpResultDecoder(mapper), store, new DefaultObservationBuilder());
        var processed = processor.process(scope, new ToolIdentity("knowledge", "city_stats"),
                new RawToolResult(false, extended, "ignored"));
        assertTrue(processed.observation().content().contains("viewId=city-table"));
        assertFalse(processed.observation().content().contains("viewId=duplicate"));
        var service = new DefaultPresentationService(store);
        var render = new AgentScopeUiRenderTool(service);
        var update = new AgentScopeUiUpdateTool(service);
        var published = new ArrayList<io.agentscope.core.event.CustomEvent>();
        var runtime = AgentScopeRuntimeContexts.create(scope, published::add);

        for (String rejected : List.of("duplicate", "illegal id")) {
            var parameters = Map.<String, Object>of("resultRef", processed.resultReference().value(), "viewId", rejected);
            assertThrows(IllegalArgumentException.class, () -> render.callAsync(
                    ToolCallParam.builder().toolUseBlock(ToolUseBlock.builder().id("render").name("ui_render").build())
                            .input(parameters).runtimeContext(runtime).build()).block());
        }
        assertTrue(published.isEmpty());
        var valid = Map.<String, Object>of("resultRef", processed.resultReference().value(), "viewId", "city-table");
        render.callAsync(ToolCallParam.builder().toolUseBlock(ToolUseBlock.builder().id("render").name("ui_render").build())
                .input(valid).runtimeContext(runtime).build()).block();
        var first = mapper.valueToTree(published.getFirst().getValue());
        String surface = first.path("surfaceId").asText();
        for (String rejected : List.of("duplicate", "illegal id")) {
            var parameters = Map.<String, Object>of("surfaceId", surface,
                    "resultRef", processed.resultReference().value(), "viewId", rejected);
            assertThrows(IllegalArgumentException.class, () -> update.callAsync(
                    ToolCallParam.builder().toolUseBlock(ToolUseBlock.builder().id("update").name("ui_update").build())
                            .input(parameters).runtimeContext(runtime).build()).block());
        }
        assertEquals(List.of("ui.surface.create"), published.stream().map(e -> e.getName()).toList());
        var updateParams = new java.util.LinkedHashMap<>(valid);
        updateParams.put("surfaceId", surface);
        update.callAsync(ToolCallParam.builder().toolUseBlock(ToolUseBlock.builder().id("update").name("ui_update").build())
                .input(updateParams).runtimeContext(runtime).build()).block();
        assertEquals(List.of("ui.surface.create", "ui.surface.update"), published.stream().map(e -> e.getName()).toList());
    }

    @Test
    void resultFixtureYieldsSafeObservationAuthorizedDataAndVersionedTable() throws Exception {
        Map<String, Object> fixture;
        try (InputStream input = getClass().getResourceAsStream("/contracts/rich-table.json")) {
            fixture = mapper.readValue(input, new TypeReference<>() { });
        }

        var reference = new ResultReference("contract-ref");
        var store = new InMemoryResultStore(Duration.ofMinutes(5), 10, () -> reference, Clock.systemUTC());
        var processor = new DefaultRichToolResultProcessor(
                new DefaultMcpResultDecoder(mapper), store, new DefaultObservationBuilder());
        var scope = new RunScope("tenant", "user", "thread", "run", "call");
        var subject = AccessSubject.of("tenant", "user");
        var processed = processor.process(scope, new ToolIdentity("knowledge", "city_stats"),
                new RawToolResult(false, fixture, "ignored native text"));

        assertEquals(ProcessedToolResult.Kind.RICH_RESULT, processed.kind());
        assertEquals(reference, processed.resultReference());
        String observation = processed.observation().content();
        assertTrue(observation.contains("Found one city"));
        assertTrue(observation.contains("resultRef: contract-ref"));
        assertTrue(observation.contains("viewId=city-table"));
        assertFalse(observation.contains("Beijing"));
        assertFalse(observation.contains("ignored native text"));
        assertEquals(fixture.get("data"), store.get(reference, scope, subject).result().data());
        assertThrows(ResultAccessDeniedException.class,
                () -> store.get(reference, scope, AccessSubject.of("tenant", "other")));

        var surface = new DefaultPresentationService(store).render(scope, subject, reference, "city-table");
        assertEquals("ac.rich-ui", surface.profile());
        assertEquals("1.0", surface.profileVersion());
        assertEquals(reference.value(), surface.dataRef());
        assertEquals(List.of(new ComponentSpec("city-table", "Table", Map.of(
                "subType", "standard", "title", "Cities",
                "encoding", new TableMapping(List.of(new TableColumn("city", "City"),
                        new TableColumn("count", "Count"))),
                "options", Map.of("limit", 100)))), surface.components());
    }
}
