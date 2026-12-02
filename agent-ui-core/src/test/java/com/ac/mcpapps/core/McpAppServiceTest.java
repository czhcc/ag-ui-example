package com.ac.mcpapps.core;

import com.ac.agui.protocol.AgUiRunInputDecoder;
import com.ac.mcpapps.web.McpAppFollowups;
import com.ac.mcp.contract.result.*;
import com.ac.richui.core.context.*;
import com.ac.richui.core.observation.AgentObservation;
import com.ac.richui.core.result.*;
import com.ac.richui.core.tool.*;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.*;
import java.util.*;
import java.util.concurrent.atomic.*;
import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;

class McpAppServiceTest {
    final ObjectMapper json = new ObjectMapper();
    final McpAppCatalog catalog = new McpAppCatalog();
    final AtomicBoolean allowed = new AtomicBoolean(true);
    final AtomicInteger calls = new AtomicInteger();
    final AtomicReference<String> html = new AtomicReference<>("<!DOCTYPE html><html><head></head><body>App</body></html>");
    final AccessSubject owner = AccessSubject.of("tenant", "user");
    final RunScope origin = new RunScope("tenant", "user", "thread", "run", "call");
    final ResultStore store = new InMemoryResultStore(Duration.ofMinutes(45), 100);
    final RichToolResultProcessor processor = (scope, tool, raw) -> {
        var envelope = McpResult.success(raw.structuredContent().get("data"), new ResultSummary(1, 1, false, "Verified summary", List.of()), null, null);
        return new ProcessedToolResult(ProcessedToolResult.Kind.RICH_RESULT, new AgentObservation("Safe summary"), store.save(scope, tool, envelope), "Safe summary");
    };
    McpAppService service;
    String id;
    Map<String, Object> result() { return Map.of("success", true, "data", Map.of("analysisId", "analysis", "entityId", "entity",
            "nodes", List.of(Map.of("id", "account")))); }
    @BeforeEach void setup() {
        catalog.register("server", "entry", "App", Map.of("type", "object"), Map.of("ui", Map.of("resourceUri", "ui://app/v1/index.html")), true);
        catalog.register("server", "query", "Query", Map.of("type", "object", "properties", Map.of(
                "analysisId", Map.of("type", "string"), "accountId", Map.of("type", "string")), "required", List.of("analysisId")),
                Map.of("ui", Map.of("visibility", List.of("app"))), true);
        catalog.register("knowledge", "kg_fund_flow_graph", "Fund Flow", Map.of("type", "object"),
                Map.of("ui", Map.of("resourceUri", "ui://app/v1/index.html")), true);
        catalog.register("knowledge", "query", "Query", Map.of("type", "object", "properties", Map.of(
                "analysisId", Map.of("type", "string"))), Map.of("ui", Map.of("visibility", List.of("app"))), true);
        var transport = new McpAppTransport() {
            public Map<String, Object> readResource(String uri) { return Map.of("contents", List.of(Map.of("uri", uri, "mimeType", "text/html;profile=mcp-app", "text", html.get()))); }
            public Map<String, Object> callTool(String name, Map<String, Object> args, AccessSubject subject) {
                assertEquals(owner, subject); calls.incrementAndGet();
                return Map.of("structuredContent", result(), "content", List.of(Map.of("type", "text", "text", "Result")));
            }
        };
        catalog.transport("server", transport);
        catalog.transport("knowledge", transport);
        var resources = new McpAppResourceService(catalog, json);
        Clock testClock = Clock.fixed(Instant.now(), ZoneOffset.UTC);
        service = new McpAppService(catalog, resources, new InMemoryMcpAppInstanceStore(testClock),
                (subject, server, tool) -> allowed.get(), store, processor, json, testClock);
        var raw = new RawToolResult(false, result(), "Result");
        var identity = new ToolIdentity("server", "entry");
        var descriptor = service.create(origin, identity, Map.of(), processor.process(origin, identity, raw), raw).orElseThrow();
        id = (String) descriptor.get("appInstanceId");
    }
    @Test void rejectsOtherUsersAndRevokedPoliciesOnEveryRead() {
        assertThrows(McpAppException.class, () -> service.resource(id, AccessSubject.of("tenant", "other")));
        assertThrows(McpAppException.class, () -> service.snapshot(id, AccessSubject.of("other", "user")));
        allowed.set(false);
        assertThrows(McpAppException.class, () -> service.initialResult(id, owner));
    }
    @Test void validatesBusinessIdsSchemaAndToolBeforeInvoking() {
        for (var args : List.of(Map.of("analysisId", "other"), Map.of("analysisId", "analysis", "accountId", "foreign"),
                Map.of("analysisId", "analysis", "unexpected", "injected")))
            assertThrows(McpAppException.class, () -> service.invoke(id, owner, "request", 1, "query", new HashMap<>(args)));
        assertThrows(McpAppException.class, () -> service.invoke(id, owner, "request", 1, "delete", Map.of()));
        assertEquals(0, calls.get());
    }
    @Test void idempotentQueryDoesNotRepeatSideEffectsAndRejectsStaleRevision() {
        var args = Map.<String, Object>of("analysisId", "analysis", "accountId", "account");
        var first = service.invoke(id, owner, "request", 1, "query", args);
        assertEquals(first, service.invoke(id, owner, "request", 1, "query", args));
        assertEquals(1, calls.get());
        assertThrows(McpAppException.class, () -> service.invoke(id, owner, "other", 1, "query", args));
        assertThrows(McpAppException.class, () -> service.invoke(id, owner, "request", 2, "query", Map.of("analysisId", "analysis")));
    }
    @Test void concurrentEquivalentReadOnlyCallsCreateOneAppPerRun() {
        var raw = new RawToolResult(false, result(), "Result");
        var identity = new ToolIdentity("server", "entry");
        var scope = new RunScope("tenant", "user", "thread", "repeat-run", null);
        long created = java.util.stream.IntStream.range(0, 4).parallel().filter(i -> {
            var callScope = scope.withToolCallId("call-" + i);
            Map<String, Object> arguments = new LinkedHashMap<>();
            if (i % 2 == 0) {
                arguments.put("entityId", "entity");
                arguments.put("startTime", "start");
            } else {
                arguments.put("startTime", "start");
                arguments.put("entityId", "entity");
            }
            return service.create(callScope, identity, arguments, processor.process(callScope, identity, raw), raw).isPresent();
        }).count();
        assertEquals(1, created);
        var differentQuery = scope.withToolCallId("different-query");
        assertTrue(service.create(differentQuery, identity, Map.of("entityId", "entity", "startTime", "later"),
                processor.process(differentQuery, identity, raw), raw).isPresent());
        var nextRun = new RunScope("tenant", "user", "thread", "next-run", "call-0");
        assertTrue(service.create(nextRun, identity, Map.of("entityId", "entity", "startTime", "start"),
                processor.process(nextRun, identity, raw), raw).isPresent());
    }
    @Test void followupsAreScopedSingleUseAndSelectionsMustExist() {
        assertThrows(McpAppException.class, () -> service.context(id, owner, Map.of("selectedEntityIds", List.of("foreign"))));
        service.context(id, owner, Map.of("selectedEntityIds", List.of("account")));
        var ticket = service.followup(id, owner, "Analyze account");
        String ref = (String) ticket.get("appFollowupRef");
        assertThrows(McpAppException.class, () -> service.consumeFollowup(ref, new RunScope("tenant", "user", "other", "new", null)));
        assertTrue(service.consumeFollowup(ref, new RunScope("tenant", "user", "thread", "new", null)).contains("Verified summary"));
        assertThrows(McpAppException.class, () -> service.consumeFollowup(ref, new RunScope("tenant", "user", "thread", "new", null)));
    }
    @Test void followupAndLaterTransactionQuestionUseTheSameAuthorizedSample() throws Exception {
        String sampleApp = createTransactionApp();
        var scope = new RunScope("tenant", "user", "thread", "new", null);
        var followups = new McpAppFollowups(service);
        String receipt = choose(sampleApp, "account");
        String ref = ticket(sampleApp, receipt);
        var first = followups.prepare(new AgUiRunInputDecoder(json).decode(json.readTree("""
                {"threadId":"thread","runId":"new","messages":[{"id":"q","role":"user","content":"Analyze selection"}],
                 "forwardedProps":{"appFollowupRef":"%s"}}
                """.formatted(ref))).input(), scope);
        assertTrue(first.facts().contains("CHF 转出：218.125"));
        assertTrue(first.facts().contains("CAD 转入：7.50"));
        assertFalse(first.facts().contains("999.00"));

        var later = new AgUiRunInputDecoder(json).decode(json.readTree("""
                {"threadId":"thread","runId":"new","messages":[{"id":"q","role":"user",
                  "content":"请解释所选账户涉及的人民币和美元交易，分别列举金额，不要直接把不同币种相加，也不要在没有汇率依据时给出折算合计。"}]}
                """)).input();
        assertTrue(followups.prepare(later, scope).needsSelection());
        var recalled = followups.prepare(withReceipt(later, receipt), scope);
        assertEquals(first.facts(), recalled.facts());
        assertTrue(recalled.input().getContext().getFirst().getValue().contains("CHF OUT: 1 transactions, 218.125"));
        assertThrows(McpAppException.class, () -> service.consumeFollowupData(ref, scope));

        var unrelated = new AgUiRunInputDecoder(json).decode(json.readTree("""
                {"threadId":"thread","runId":"new","messages":[{"id":"q","role":"user","content":"今天的天气如何？"}]}
                """)).input();
        assertEquals("", followups.prepare(unrelated, scope).facts());
        assertTrue(service.recallSelectedTransactions(new RunScope("tenant", "other", "thread", "new", null), receipt).isEmpty());
        assertTrue(service.recallSelectedTransactions(new RunScope("tenant", "user", "other", "new", null), receipt).isEmpty());

        String peer = choose(sampleApp, "peer");
        String changed = ticket(sampleApp, peer);
        service.consumeFollowupData(changed, scope);
        assertTrue(followups.prepare(withReceipt(later, peer), scope).facts().contains("CHF 转入：218.125"));
        assertFalse(followups.prepare(withReceipt(later, peer), scope).facts().contains("CHF 转出：218.125"));

        allowed.set(false);
        assertEquals("APP_NOT_ALLOWED", assertThrows(McpAppException.class,
                () -> followups.prepare(withReceipt(later, peer), scope)).code());
    }

    @Test void rememberedFactsCannotReadAReplacedGraph() {
        String sampleApp = createTransactionApp();
        var scope = new RunScope("tenant", "user", "thread", "new", null);
        String receipt = choose(sampleApp, "account");
        String ref = ticket(sampleApp, receipt);
        service.consumeFollowupData(ref, scope);
        service.invoke(sampleApp, owner, "new-graph", 1, "query", Map.of("analysisId", "analysis"));
        assertEquals("APP_FOLLOWUP_INVALID", assertThrows(McpAppException.class,
                () -> service.recallSelectedTransactions(scope, receipt)).code());
    }

    @Test void switchingBackNeverRestoresAnEarlierTicketOrRememberedSelection() {
        String graph = createTransactionApp();
        var scope = new RunScope("tenant", "user", "thread", "new", null);
        assertThrows(McpAppException.class, () -> service.followup(graph, owner, "Unsynchronized selection"));
        String first = choose(graph, "account");
        assertEquals(first, choose(graph, "account"));
        String unused = ticket(graph, first);
        service.consumeFollowupData(ticket(graph, first), scope);
        assertTrue(service.recallSelectedTransactions(scope, first).isPresent());
        Map<String, Object> stale = selectionRequest(graph, "account");
        choose(graph, "peer");
        assertThrows(McpAppException.class, () -> service.context(graph, owner, stale));
        assertThrows(McpAppException.class, () -> ticket(graph, first));
        assertThrows(McpAppException.class, () -> service.consumeFollowupData(unused, scope));
        assertThrows(McpAppException.class, () -> service.recallSelectedTransactions(scope, first));
        String again = choose(graph, "account");
        assertNotEquals(first, again);
        assertThrows(McpAppException.class, () -> service.consumeFollowupData(unused, scope));
        assertThrows(McpAppException.class, () -> service.recallSelectedTransactions(scope, first));
        assertThrows(McpAppException.class, () -> service.recallSelectedTransactions(scope, again));
        assertTrue(service.consumeFollowupData(ticket(graph, again), scope).facts().contains("CHF 转出：218.125"));
        assertTrue(service.recallSelectedTransactions(scope, again).isPresent());
        service.close(graph, owner);
        assertThrows(McpAppException.class, () -> service.recallSelectedTransactions(scope, again));
    }

    private Map<String, Object> selectionRequest(String id, String account) {
        var snapshot = service.snapshot(id, owner);
        return Map.of("selectedEntityIds", List.of(account), "expectedRevision", snapshot.get("revision"),
                "expectedSelectionRevision", snapshot.get("selectionRevision"), "expectedGraphRef", snapshot.get("resultRef"));
    }

    private String choose(String id, String account) {
        return (String) service.context(id, owner, selectionRequest(id, account)).get("selectionReceipt");
    }

    private String ticket(String id, String receipt) {
        return (String) service.followup(id, owner, "Analyze selection", receipt).get("appFollowupRef");
    }

    private io.agentscope.core.agui.model.RunAgentInput withReceipt(io.agentscope.core.agui.model.RunAgentInput input, String receipt) {
        return new io.agentscope.core.agui.model.RunAgentInput(input.getThreadId(), input.getRunId(), input.getMessages(),
                input.getTools(), input.getContext(), input.getState(), Map.of("appSelectionReceipt", receipt), input.getResume());
    }

    private String createTransactionApp() {
        var graph = Map.of("analysisId", "analysis", "entityId", "root",
                "nodes", List.of(Map.of("id", "account"), Map.of("id", "peer")),
                "transactions", List.of(
                        Map.of("id", "one", "source", "account", "target", "peer", "currency", "CHF", "amount", "218.125"),
                        Map.of("id", "two", "source", "other", "target", "account", "currency", "CAD", "amount", "7.50"),
                        Map.of("id", "unrelated", "source", "elsewhere", "target", "other", "currency", "CAD", "amount", "999.00")));
        var identity = new ToolIdentity("knowledge", "kg_fund_flow_graph");
        var raw = new RawToolResult(false, Map.of("data", graph), "Graph");
        return (String) service.create(origin, identity, Map.of("scope", "alternate"),
                processor.process(origin, identity, raw), raw).orElseThrow().get("appInstanceId");
    }

    @Test void resourceVersionCannotChangeAndClosedInstanceCannotQuery() {
        html.set("<!DOCTYPE html><html>changed</html>");
        assertEquals("APP_VERSION_MISMATCH", assertThrows(McpAppException.class, () -> service.resource(id, owner)).code());
        service.close(id, owner);
        assertEquals("CLOSED", service.snapshot(id, owner).get("status"));
        assertThrows(McpAppException.class, () -> service.invoke(id, owner, "request", 1, "query", Map.of("analysisId", "analysis")));
        assertEquals(0, calls.get());
    }
    @Test void rateLimitIsSharedAcrossInstancesAndReturnedResultsCannotMutateStoredState() {
        service.latestResult(id, owner).clear();
        assertTrue(service.latestResult(id, owner).containsKey("structuredContent"));
        var raw = new RawToolResult(false, result(), "Result");
        var identity = new ToolIdentity("server", "entry");
        var otherRun = new RunScope("tenant", "user", "thread", "other-run", "call");
        String other = (String) service.create(otherRun, identity, Map.of(),
                processor.process(otherRun, identity, raw), raw).orElseThrow().get("appInstanceId");
        for (int i = 0; i < 30; i++) service.invoke(i % 2 == 0 ? id : other, owner, "request" + i,
                1 + i / 2, "query", Map.of("analysisId", "analysis"));
        assertEquals("APP_RATE_LIMITED", assertThrows(McpAppException.class,
                () -> service.invoke(other, owner, "overflow", 16, "query", Map.of("analysisId", "analysis"))).code());
        assertEquals(30, calls.get());
    }
}
