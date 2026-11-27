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
import java.io.InputStream;
import java.time.Clock;
import java.time.Duration;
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
