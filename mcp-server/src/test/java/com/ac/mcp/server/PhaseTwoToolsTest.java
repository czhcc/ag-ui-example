package com.ac.mcp.server;

import com.ac.mcp.server.service.PhaseTwoFixtureService;
import com.ac.mcp.server.tool.phase2.*;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** The question fixtures are callable without a model or remote business service. */
class PhaseTwoToolsTest {
    private final PhaseTwoFixtureService data = new PhaseTwoFixtureService();

    @Test void eachQuestionFixtureReturnsTheExpectedView() {
        check(new ActivityMetricsTool(data).query("person-001"), "activity-metrics", "metric", 2);
        check(new EntityCardsTool(data).query("person"), "entity-cards", "entity_card", 2);
        check(new RelationTreeTool(data).query("org-root", "base"), "org-tree", "tree", 2);
        check(new ActivityHeatmapTool(data).query("person-001"), "activity-heatmap", "heatmap", 9);
        check(new RelationshipPathTool(data).query("person-001", "org-root"),
                "person-org-path", "relationship_path", 2);
        check(new EvidenceChainTool(data).query("person-001"), "person-evidence", "evidence_chain", 2);
    }

    @Test void heatmapSummaryDistinguishesGroupsFromProgramComputedActivityTotal() {
        var differentCounts = new PhaseTwoFixtureService() {
            @Override public List<Map<String, Object>> heatmap(String personId) {
                return switch (personId) {
                    case "multiple" -> List.of(Map.of("count", 6), Map.of("count", 2), Map.of("count", 3));
                    case "one" -> List.of(Map.of("count", 5));
                    default -> List.of();
                };
            }
        };
        var tool = new ActivityHeatmapTool(differentCounts);
        checkActivitySummary(tool.query("multiple"), 3, 11);
        checkActivitySummary(tool.query("one"), 1, 5);
        var empty = tool.query("nobody");
        checkActivitySummary(empty, 0, 0);
        assertEquals("NONE", ((Map<?, ?>) empty.get("presentation")).get("mode"));
    }

    private void checkActivitySummary(Map<String, Object> result, int groups, int total) {
        var summary = (Map<?, ?>) result.get("summary");
        assertEquals(groups, summary.get("count"));
        assertEquals(groups, summary.get("total"));
        assertEquals(false, summary.get("truncated"));
        assertEquals("活动总次数：" + total + " 次；城市与活动类型分组数：" + groups + " 组",
                summary.get("description"));
    }

    @Test void treeBaseAndExpandedAreDistinctSnapshots() {
        var tool = new RelationTreeTool(data);
        var base = tool.query("org-root", "base");
        var expanded = tool.query("org-root", "expanded");
        assertEquals(2, rows(base).size());
        assertEquals(3, rows(expanded).size());
        assertEquals("org-data", rows(expanded).get(2).get("nodeId"));
        assertEquals(true, ((Map<?, ?>) base.get("summary")).get("truncated"));
        assertEquals(false, ((Map<?, ?>) expanded.get("summary")).get("truncated"));
    }

    @Test void knowledgeOverviewCountsMatchTheDemoRecords() {
        var result = new KnowledgeOverviewTool(data).query();
        check(result, "knowledge-overview", "metric", 3);
        var metrics = rows(result);
        assertEquals(data.cards("person").size(), metrics.get(0).get("value"));
        assertEquals(data.tree("org-root", "expanded").size(), metrics.get(1).get("value"));
        assertEquals(data.evidence("person-001").size(), metrics.get(2).get("value"));
        assertEquals(List.of("人员实体", "组织节点", "证据记录"),
                metrics.stream().map(row -> row.get("label")).toList());
    }

    @Test void unknownAndInvalidInputsStayOutOfPresentation() {
        var empty = new ActivityMetricsTool(data).query("person-999");
        assertTrue(rows(empty).isEmpty());
        assertEquals("NONE", ((Map<?, ?>) empty.get("presentation")).get("mode"));
        var failed = new RelationTreeTool(data).query("org-root", "invalid");
        assertEquals(false, failed.get("success"));
        assertNull(failed.get("data"));
    }

    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> rows(Map<String, Object> result) {
        return (List<Map<String, Object>>) result.get("data");
    }

    private void check(Map<String, Object> result, String id, String type, int count) {
        assertEquals("1.2", result.get("specVersion"));
        assertEquals(true, result.get("success"));
        assertEquals(count, rows(result).size());
        var presentation = (Map<?, ?>) result.get("presentation");
        assertEquals("RECOMMENDED", presentation.get("mode"));
        var view = (Map<?, ?>) ((List<?>) presentation.get("views")).get(0);
        assertEquals(id, view.get("id"));
        assertEquals(type, view.get("type"));
    }
}
