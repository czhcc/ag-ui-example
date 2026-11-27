package com.ac.mcp.server;

import com.ac.mcp.server.domain.Activity;
import com.ac.mcp.server.domain.ActivityStat;
import com.ac.mcp.server.service.ActivityService;
import com.ac.mcp.server.tool.activity.ActivityListTool;
import com.ac.mcp.server.tool.activity.ActivityStatisticsTool;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ActivityServiceTest {
    private static final String PERSON = "person-001";
    private static final String CITY = "北京";
    private final ActivityService service = new ActivityService();

    @Test
    void includesBothBoundsAndRespectsAnOmittedBound() {
        var ordered = service.list(PERSON, null, null, CITY).stream()
                .sorted(Comparator.comparing(Activity::occurredAt))
                .toList();
        var start = ordered.get(1).occurredAt();
        var end = ordered.get(3).occurredAt();

        assertEquals(ordered.subList(1, 4), service.list(PERSON, start, end, CITY).stream()
                .sorted(Comparator.comparing(Activity::occurredAt)).toList());
        assertEquals(ordered.size() - 1, service.list(PERSON, start, null, CITY).size());
        assertEquals(4, service.list(PERSON, null, end, CITY).size());
        assertEquals(1, service.list(PERSON, end, end, CITY).size());
    }

    @Test
    void activityToolsUseTheSameWindowForListAndChart() {
        var ordered = service.list(PERSON, null, null, CITY).stream()
                .map(Activity::occurredAt).sorted().toList();
        var start = ordered.get(1);
        var end = ordered.get(3);
        var timeline = new ActivityListTool(service).list(PERSON, start, end, null);
        var chart = new ActivityStatisticsTool(service).statistics(PERSON, start, end);
        var expectedActivities = service.list(PERSON, start, end);

        assertEquals(expectedActivities, timeline.get("data"));
        assertTrue(expectedActivities.stream().allMatch(row ->
                !row.occurredAt().isBefore(start) && !row.occurredAt().isAfter(end)));
        var statistics = service.statistics(PERSON, start, end);
        assertEquals(statistics, chart.get("data"));
        assertEquals("RECOMMENDED", ((Map<?, ?>) chart.get("presentation")).get("mode"));
        assertTrue(statistics.contains(new ActivityStat(CITY, 3)));
        assertEquals("活动总次数：" + expectedActivities.size() + " 次；城市分组数：" + statistics.size() + " 组",
                ((Map<?, ?>) chart.get("summary")).get("description"));
        assertEquals(expectedActivities.size(), statistics.stream().mapToInt(ActivityStat::count).sum());
    }

    @Test
    void returnsEmptyForANonOverlappingWindow() {
        var start = Instant.parse("2020-01-01T00:00:00Z");
        var end = Instant.parse("2020-01-02T00:00:00Z");
        assertTrue(service.list(PERSON, start, end).isEmpty());
        assertTrue(service.statistics(PERSON, start, end).isEmpty());

        var result = new ActivityStatisticsTool(service).statistics(PERSON, start, end);
        assertEquals(true, result.get("success"));
        assertEquals(List.of(), result.get("data"));
        assertEquals(Map.of("mode", "NONE", "views", List.of()), result.get("presentation"));
        var summary = (Map<?, ?>) result.get("summary");
        assertEquals(0, summary.get("count"));
        assertEquals("指定时间范围内没有活动记录", summary.get("description"));
    }
}
