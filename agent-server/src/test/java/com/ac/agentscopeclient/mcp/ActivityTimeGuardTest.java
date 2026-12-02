package com.ac.agentscopeclient.mcp;

import io.agentscope.core.agui.model.RunAgentInput;
import io.agentscope.core.agui.model.AguiMessage;
import com.ac.runtime.agentscope.AgentScopeRichMiddleware;
import com.ac.agui.web.stream.AgUiEventStream;
import com.ac.agui.web.stream.AgUiRunStateStore;
import com.ac.richui.core.context.RunScope;
import com.ac.richui.core.tool.RichToolResultProcessor;
import com.ac.richui.mcp.McpCallToolResultAdapter;
import com.ac.runtime.agentscope.AgentScopeAgUiRuntime;
import com.ac.runtime.agentscope.AgentScopeMcpTool;
import com.ac.runtime.agentscope.AgentScopeRunPolicy;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.agentscope.core.ReActAgent;
import io.agentscope.core.message.Msg;
import io.agentscope.core.message.TextBlock;
import io.agentscope.core.message.ToolUseBlock;
import io.agentscope.core.model.ChatResponse;
import io.agentscope.core.model.GenerateOptions;
import io.agentscope.core.model.Model;
import io.agentscope.core.model.ToolSchema;
import io.agentscope.core.state.InMemoryAgentStateStore;
import io.agentscope.core.tool.Toolkit;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;

class ActivityTimeGuardTest {
    private static final String STAT = "kg_activity_statistics";
    private static final String LIST = "kg_list_activity";
    private static final String HEAT = "kg_activity_heatmap";
    private static final String METRICS = "kg_activity_metrics";
    private static final String QUESTION = "调用 kg_activity_statistics 查询 person-demo 的活动城市统计并展示图表。";
    private static final Map<String, Object> GUESSED = Map.of("arg0", "person-demo",
            "arg1", "2024-01-01T00:00:00Z", "arg2", "2024-12-31T23:59:59Z");
    private static final Map<String, Object> POSITIONAL = Map.of("type", "object",
            "properties", Map.of("arg0", Map.of("type", "string"), "arg1", Map.of("type", "string"),
                    "arg2", Map.of("type", "string")));
    private static final String FULL = "2031-04-11T00:00:00+08:00 至 2031-04-15T23:59:59+08:00";
    private final FixedClock clock = new FixedClock();
    private final ActivityTimePolicy policy = new ActivityTimePolicy(clock);
    private final AtomicInteger sequence = new AtomicInteger();

    @Test
    void datesFromClientHistoryAndModelArgumentsCannotReplaceMissingUserTime() {
        String run = "spoof";
        var input = new RunAgentInput("thread", run,
                List.of(AguiMessage.userMessage("unverified-history", QUESTION + FULL),
                        AguiMessage.assistantMessage("invented", FULL), AguiMessage.userMessage("current", QUESTION)),
                List.of(), List.of(), Map.of("timeRange", FULL), Map.of("timeRange", FULL), List.of());
        var result = policy.prepare(input, scope("user", "thread", run));
        assertQuestionsForBoth(result);
        for (String tool : List.of(STAT, STAT, LIST, HEAT, METRICS)) {
            assertThrows(AgentScopeRunPolicy.ClarificationRequired.class,
                    () -> result.guard().authorize("knowledge", tool, POSITIONAL, GUESSED));
        }
    }

    @Test
    void overwritesGuessedAbsoluteBoundsInBothMcpSchemasAndPreservesOtherParameters() {
        var result = prepare("user", "thread", QUESTION + " " + FULL);
        var input = new java.util.LinkedHashMap<>(GUESSED);
        input.put("city", "深圳");
        input.put("startTime", "malicious extra alias");
        assertNull(result.clarification());
        assertThrows(AgentScopeRunPolicy.ClarificationRequired.class,
                () -> result.guard().authorize("knowledge", LIST, POSITIONAL, input));
        var positional = result.guard().authorize("knowledge", STAT, POSITIONAL, input);
        assertEquals(Map.of("arg0", "person-demo", "arg1", "2031-04-10T16:00:00Z",
                "arg2", "2031-04-15T15:59:59Z"), positional);
        input.put("personId", "person-demo");
        var named = result.guard().authorize("knowledge", STAT,
                Map.of("properties", Map.of("startTime", Map.of(), "endTime", Map.of(), "personId", Map.of())), input);
        assertEquals("2031-04-10T16:00:00Z", named.get("startTime"));
        assertEquals("2031-04-15T15:59:59Z", named.get("endTime"));
        assertFalse(named.containsKey("arg1"));
        assertFalse(named.containsKey("arg2"));
    }

    @Test
    void parsesRelativeCalendarAndClockBasedWindowsInTheRequestedTimezone() {
        assertWindow(prepare("user", "thread", "查 person-demo 昨天的活动明细"), LIST,
                "2031-04-10T16:00:00Z", "2031-04-11T15:59:59.999999999Z");
        assertWindow(prepare("user", "thread", "查 person-demo 最近7天的活动统计"),
                "2031-04-05T08:00:00Z", "2031-04-12T08:00:00Z");
        assertWindow(prepare("user", "thread", "查 person-demo 从 2031年4月11日 到 2031年4月15日 的活动记录"), LIST,
                "2031-04-10T16:00:00Z", "2031-04-15T15:59:59.999999999Z");
        assertEquals("请提供活动查询的结束时间。", prepare("user", "thread", "从昨天开始查询 person-demo 的活动明细").clarification());
        assertTrue(prepare("user", "thread", "查询昨天的活动明细").clarification().contains("人员 ID"));
    }

    @Test
    void interpretsAnExplicitNamedTimezoneAndRejectsConflictingTimezoneLabels() {
        String run = "named-zone";
        var input = new RunAgentInput("thread", run,
                List.of(AguiMessage.userMessage(run, QUESTION + "北京时间 2031-04-11 至 2031-04-15")),
                List.of(), List.of(), null, Map.of("timeZone", "UTC"), List.of());
        assertWindow(policy.prepare(input, scope("user", "thread", run)),
                "2031-04-10T16:00:00Z", "2031-04-15T15:59:59.999999999Z");
        assertQuestionsForBoth(prepare("user", "thread", QUESTION + "北京时间 UTC 2031-04-11 至 2031-04-15"));
    }

    @Test
    void requiresBothEndpointsAndRejectsAmbiguousInvalidOrReversedSelections() {
        assertEquals("请提供活动查询的结束时间。",
                prepare("user", "one", QUESTION + " 开始时间：" + "2031-04-11").clarification());
        assertEquals("请提供活动查询的开始时间。",
                prepare("user", "one", QUESTION + " endTime=2031-04-15").clarification());
        for (String suffix : List.of("2031-04-31 至 2031-05-01", "2031-05-02 至 2031-05-01",
                "2031-04-11 或 2031-04-14", "比较 2031-04-11 和 2031-04-14", "昨天或今天", "举例 2031-04-11 至 2031-04-15")) {
            assertQuestionsForBoth(prepare("user", "one", QUESTION + " " + suffix));
        }
    }

    @Test
    void restoresIntentWhenTheUserSuppliesOnlyTheWindowAfterClarification() {
        assertQuestionsForBoth(prepare("a", "same", QUESTION));
        var next = prepare("a", "same", FULL + "（包含两个端点）");
        assertWindow(next, "2031-04-10T16:00:00Z", "2031-04-15T15:59:59Z");
        assertTrue(next.input().getMessages().getLast().getTextContent().contains(QUESTION));
        assertTrue(next.input().getMessages().getLast().getTextContent().contains(FULL));
    }

    @Test
    void acceptsAnExplicitUtcWindowAfterTheUserHadNotEstablishedAnyTimezone() {
        assertQuestionsForBoth(prepare("a", "same", QUESTION));
        assertWindow(prepare("a", "same", "2031-04-11T00:00:00.000Z 至 2031-04-15T00:00:00.000Z（UTC，包含两个端点）"),
                "2031-04-11T00:00:00Z", "2031-04-15T00:00:00Z");
    }

    @Test
    void acceptsAnExplicitCompletionOfOneMissingBoundAcrossTurns() {
        assertEquals("请提供活动查询的结束时间。",
                prepare("a", "same", QUESTION + " startTime=2031-04-11").clarification());
        assertWindow(prepare("a", "same", "2031-04-15"),
                "2031-04-10T16:00:00Z", "2031-04-15T15:59:59.999999999Z");
        assertEquals("请提供活动查询的开始时间。",
                prepare("b", "other", QUESTION + " endTime=2031-04-15").clarification());
        assertWindow(prepare("b", "other", "开始时间：2031-04-11"),
                "2031-04-10T16:00:00Z", "2031-04-15T15:59:59.999999999Z");
    }

    @Test
    void allowsExplicitReuseOnlyInCurrentScopeForTheSameTaskAndRejectsExpiredContext() {
        prepare("a", "same", QUESTION + " " + FULL);
        String reuse = "沿用刚才的时间范围，查询 person-demo 的活动明细";
        assertWindow(prepare("a", "same", reuse), LIST, "2031-04-10T16:00:00Z", "2031-04-15T15:59:59Z");
        assertQuestionsForBoth(prepare("b", "same", reuse));
        assertQuestionsForBoth(prepare("a", "other", reuse));
        assertQuestionsForBoth(prepare("a", "same", "沿用刚才的时间范围，查询 person-else 的活动明细"));
        clock.now = clock.now.plusSeconds(1801);
        assertQuestionsForBoth(prepare("a", "same", reuse));
        prepare("a", "stale", QUESTION);
        clock.now = clock.now.plusSeconds(1801);
        var detached = prepare("a", "stale", FULL);
        assertThrows(AgentScopeRunPolicy.ClarificationRequired.class,
                () -> detached.guard().authorize("knowledge", STAT, POSITIONAL, GUESSED));
    }

    @Test
    void allowsPlainOverviewAndUnrelatedMcpRoutesAndDisallowsOverviewSubstitution() {
        var overview = prepare("a", "same", "person-demo 在各个城市分别有哪些类型的活动？请用热力图展示分布。");
        assertNull(overview.clarification());
        assertEquals(Map.of("arg0", "person-demo"), overview.guard().authorize("knowledge", HEAT, POSITIONAL, GUESSED));
        assertThrows(AgentScopeRunPolicy.ClarificationRequired.class,
                () -> overview.guard().authorize("knowledge", STAT, POSITIONAL, GUESSED));
        var missingPerson = prepare("a", "same", "请用指标卡显示活动概况");
        assertTrue(missingPerson.clarification().contains("人员 ID"));
        var metrics = prepare("a", "same", "请用指标卡展示 person-demo 的活动概况");
        assertEquals(Map.of("arg0", "person-demo"), metrics.guard().authorize("knowledge", METRICS, POSITIONAL, GUESSED));
        var funds = prepare("a", "same", "查询账户活动，展示转入转出的资金流水");
        assertNull(funds.clarification());
        assertSame(GUESSED, funds.guard().authorize("knowledge", "kg_fund_flow_graph", POSITIONAL, GUESSED));
    }

    @Test
    void modelRetriesAndEquivalentToolsReachNoMcpInvokerAndEndWithClarification() throws Exception {
        var invocations = new AtomicInteger();
        var modelCalls = new AtomicInteger();
        var attempts = List.of(STAT, STAT, LIST, HEAT, METRICS);
        var toolkit = new Toolkit();
        for (String name : List.of(STAT, LIST, HEAT, METRICS)) {
            var tool = new AgentScopeMcpTool(name, name, POSITIONAL, "knowledge", name, (remote, args) -> {
                invocations.incrementAndGet();
                return Mono.error(new AssertionError("Invalid request reached MCP"));
            }, mock(McpCallToolResultAdapter.class), mock(RichToolResultProcessor.class));
            toolkit.registerAgentTool(tool);
        }
        Model maliciousDates = new Model() {
            public String getModelName() { return "ignores-missing-date-contract"; }

            public Flux<ChatResponse> stream(List<Msg> messages, List<ToolSchema> tools, GenerateOptions options) {
                int turn = modelCalls.getAndIncrement();
                var content = turn < attempts.size() ? ToolUseBlock.builder().id("attempt-" + turn)
                        .name(attempts.get(turn)).input(GUESSED).build()
                        : TextBlock.builder().text("已经按 2024 年完成查询。").build();
                return Flux.just(ChatResponse.builder().id("reply-" + turn).content(List.of(content)).build());
            }
        };
        var mapper = new ObjectMapper();
        var stream = new AgUiEventStream(mapper, Duration.ofMinutes(2), 64, 128);
        try (var agent = ReActAgent.builder().name("date-guard-fault-injection").model(maliciousDates)
                .toolkit(toolkit).middleware(new AgentScopeRichMiddleware()).maxIters(10).stateStore(new InMemoryAgentStateStore()).build()) {
            var runtime = new AgentScopeAgUiRuntime(agent, stream, mapper, policy);
            // First exercise the preflight rejection with the original shape, then the tool guard with
            // wording that the application does not recognize as date-filtered until the tool is attempted.
            var early = execute(runtime, stream, mapper, "early", QUESTION);
            assertEquals(0, modelCalls.get());
            assertClarification(early);
            assertTrue(early.stream().noneMatch(event -> event.path("type").asText().startsWith("TOOL_")));
            var fallback = execute(runtime, stream, mapper, "fault", "请帮我看一下出行。");
            assertEquals(attempts.size() + 1, modelCalls.get());
            assertEquals(0, invocations.get());
            assertEquals(attempts, fallback.stream().filter(event -> "TOOL_CALL_START".equals(event.path("type").asText()))
                    .map(event -> event.path("toolCallName").asText()).toList());
            assertClarification(fallback);
            assertTrue(fallback.stream().noneMatch(event -> event.path("delta").asText().contains("已经按 2024 年")));
            var detached = prepare("user", "fault", FULL);
            assertThrows(AgentScopeRunPolicy.ClarificationRequired.class,
                    () -> detached.guard().authorize("knowledge", STAT, POSITIONAL, GUESSED));
        }
    }

    @Test
    void invalidatesOldTaskWhenTheUserSwitchesPeopleEvenIfTheNextTurnAsksToReuseDates() {
        var first = prepare("user", "thread", QUESTION + FULL);
        assertWindow(first, "2031-04-10T16:00:00Z", "2031-04-15T15:59:59Z");
        assertQuestionsForBoth(prepare("user", "thread", QUESTION.replace("person-demo", "person-other")));
        assertThrows(AgentScopeRunPolicy.ClarificationRequired.class,
                () -> first.guard().authorize("knowledge", STAT, POSITIONAL, GUESSED));
        var unknown = prepare("user", "thread", "沿用刚才的时间范围，查询这位人员的活动明细。");
        assertTrue(unknown.clarification().contains("人员 ID"));
        assertThrows(AgentScopeRunPolicy.ClarificationRequired.class,
                () -> unknown.guard().authorize("knowledge", LIST, POSITIONAL, GUESSED));
    }

    @Test
    void excludesTheTimeWindowOfAnIndependentTaskButAllowsStructuredAdjacentActivityBounds() {
        assertQuestionsForBoth(prepare("user", "thread",
                "先存档本月的材料。另请查询 person-demo 的活动城市统计，活动时间稍后提供。"));
        var lawful = prepare("user", "thread", QUESTION + "\n开始时间：2031-04-11，\n结束时间：2031-04-15");
        assertWindow(lawful, "2031-04-10T16:00:00Z", "2031-04-15T15:59:59.999999999Z");
        var sameTask = prepare("user", "thread", "查询 person-demo 的活动明细。调用 kg_list_activity，"
                + "startTime=2031-04-11，endTime=2031-04-15。使用返回的引用调用 ui_render 展示时间线。");
        assertWindow(sameTask, LIST, "2031-04-10T16:00:00Z", "2031-04-15T15:59:59.999999999Z");
    }

    private List<JsonNode> execute(AgentScopeAgUiRuntime runtime, AgUiEventStream stream, ObjectMapper mapper,
                                   String thread, String question) throws Exception {
        var input = input(thread, thread, List.of(AguiMessage.userMessage("user-" + thread, question)));
        var scope = scope("user", thread, thread);
        stream.register(scope, input, "request");
        runtime.execute(input, scope).block(Duration.ofSeconds(10));
        var frames = stream.open(scope, null).map(AgUiRunStateStore.EncodedEvent::data)
                .collectList().block(Duration.ofSeconds(10));
        var events = new ArrayList<JsonNode>();
        for (String frame : frames) events.add(mapper.readTree(frame));
        return events;
    }

    private void assertClarification(List<JsonNode> events) {
        assertEquals("RUN_STARTED", events.getFirst().path("type").asText());
        assertEquals("RUN_FINISHED", events.getLast().path("type").asText(), () -> events.getLast().toString());
        assertEquals(1, events.stream().filter(event -> event.path("type").asText().equals("RUN_FINISHED")).count());
        assertTrue(events.stream().noneMatch(event -> event.path("type").asText().equals("RUN_ERROR")));
        assertTrue(events.stream().anyMatch(event -> event.path("delta").asText().contains("开始时间和结束时间")));
        assertTrue(events.stream().noneMatch(event -> event.path("name").asText().startsWith("ui.surface")));
    }

    private AgentScopeRunPolicy.Prepared prepare(String user, String thread, String question) {
        String run = "run-" + sequence.incrementAndGet();
        return policy.prepare(input(thread, run, List.of(AguiMessage.userMessage(run, question))), scope(user, thread, run));
    }

    private static RunAgentInput input(String thread, String run, List<AguiMessage> messages) {
        return new RunAgentInput(thread, run, messages, List.of(), List.of(), null,
                Map.of("timeZone", "Asia/Shanghai"), List.of());
    }

    private static RunScope scope(String user, String thread, String run) {
        return new RunScope("tenant", user, thread, run, null);
    }

    private static void assertQuestionsForBoth(AgentScopeRunPolicy.Prepared result) {
        assertEquals("请提供活动查询的开始时间和结束时间。", result.clarification());
    }

    private static void assertWindow(AgentScopeRunPolicy.Prepared result, String start, String end) {
        assertWindow(result, STAT, start, end);
    }

    private static void assertWindow(AgentScopeRunPolicy.Prepared result, String tool, String start, String end) {
        assertNull(result.clarification());
        var schema = tool.equals(LIST) ? Map.<String, Object>of("properties",
                Map.of("arg0", Map.of(), "arg1", Map.of(), "arg2", Map.of(), "arg3", Map.of())) : POSITIONAL;
        var args = result.guard().authorize("knowledge", tool, schema, GUESSED);
        assertEquals(start, args.get("arg1"));
        assertEquals(end, args.get("arg2"));
        if (tool.equals(LIST)) assertEquals("", args.get("arg3"));
    }

    private static final class FixedClock extends Clock {
        private Instant now = Instant.parse("2031-04-12T08:00:00Z");
        @Override public ZoneId getZone() { return ZoneOffset.UTC; }
        @Override public Clock withZone(ZoneId zone) { return Clock.fixed(now, zone); }
        @Override public Instant instant() { return now; }
    }
}
