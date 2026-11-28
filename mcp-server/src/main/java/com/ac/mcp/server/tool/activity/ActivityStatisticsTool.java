package com.ac.mcp.server.tool.activity;

import com.ac.mcp.server.service.ActivityService;
import com.ac.mcp.server.tool.McpResults;
import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpToolParam;
import org.springframework.stereotype.Component;
import java.time.Instant;
import java.util.List;
import java.util.Map;

@Component
public class ActivityStatisticsTool {
    private final ActivityService service;
    public ActivityStatisticsTool(ActivityService service) { this.service = service; }

    @McpTool(name = "kg_activity_statistics", description = "统计指定人员在时间范围内的活动情况，按城市汇总。起止时刻均必填，无默认时间窗。用户未给齐起止时先询问。")
    public Map<String, Object> statistics(
            @McpToolParam(description = "人员 ID，如 person-001") String personId,
            @McpToolParam(description = "统计窗口的开始时刻（含），使用带时区的 ISO-8601 时间") Instant startTime,
            @McpToolParam(description = "统计窗口的结束时刻（含），使用带时区的 ISO-8601 时间") Instant endTime) {
        var data = service.statistics(personId, startTime, endTime);
        boolean empty = data.isEmpty();
        var presentation = empty
                ? McpResults.presentation("NONE", List.of())
                : McpResults.recommended(McpResults.view("city-stat", "chart", "bar", "各城市活动次数", "按城市汇总",
                        Map.of("category", "city", "value", "count"), Map.of(), 10,
                        McpResults.drillDown("city", "深入分析该城市",
                                "深入分析 {personId} 在 {city} 的活动情况，展示活动明细时间线。沿用此图时间范围 {startTime} 至 {endTime}。")));
        return McpResults.success(data,
                McpResults.summary(data.size(), data.size(), false,
                        empty ? "指定时间范围内没有活动记录"
                                : "活动总次数：" + data.stream().mapToLong(it -> it.count()).sum()
                                        + " 次；城市分组数：" + data.size() + " 组",
                        data.stream().map(it -> it.city() + it.count() + "次").toList()),
                presentation,
                Map.of("personId", personId,
                        "startTime", startTime == null ? "" : startTime.toString(),
                        "endTime", endTime == null ? "" : endTime.toString()));
    }
}
