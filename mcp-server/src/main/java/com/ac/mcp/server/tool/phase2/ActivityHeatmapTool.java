package com.ac.mcp.server.tool.phase2;

import com.ac.mcp.server.service.PhaseTwoFixtureService;
import com.ac.mcp.server.tool.McpResults;
import com.ac.mcp.server.tool.PhaseTwoResults;
import java.util.Map;
import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;

@Component
public class ActivityHeatmapTool {
    private final PhaseTwoFixtureService service;
    public ActivityHeatmapTool(PhaseTwoFixtureService service) { this.service = service; }

    @McpTool(name = "kg_activity_heatmap", description = "查询城市与活动类型的演示样本分组。此工具不按时间筛选，不能替代带时间范围的活动城市统计。")
    public Map<String, Object> query(@ToolParam(description = "人员ID") String personId) {
        if (PhaseTwoResults.invalid(personId)) return McpResults.failureV12("INVALID_ARGUMENT", "Required parameter is missing or too long");

        var data = service.heatmap(personId);
        var view = McpResults.view("activity-heatmap", "heatmap", "matrix", "城市与活动类型", null,
                Map.of("x", "city", "y", "eventType", "value", "count"), Map.of("limit", 1000, "showLabels", true), 10);
        long activities = data.stream().mapToLong(row -> ((Number) row.get("count")).longValue()).sum();
        String summary = "活动总次数：" + activities + " 次；城市与活动类型分组数：" + data.size() + " 组";
        return PhaseTwoResults.result(data, summary, data.size(), view, Map.of("personId", personId));
    }
}
