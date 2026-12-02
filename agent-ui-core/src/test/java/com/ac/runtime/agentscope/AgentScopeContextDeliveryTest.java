package com.ac.runtime.agentscope;

import com.ac.agui.web.stream.AgUiEventStream;
import com.ac.agui.web.stream.AgUiRunStateStore;
import com.ac.agui.protocol.AgUiRunInputDecoder;
import com.ac.richui.core.context.RunScope;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.agentscope.core.ReActAgent;
import io.agentscope.core.message.Msg;
import io.agentscope.core.message.MsgRole;
import io.agentscope.core.message.TextBlock;
import io.agentscope.core.model.ChatResponse;
import io.agentscope.core.model.GenerateOptions;
import io.agentscope.core.model.Model;
import io.agentscope.core.model.ToolSchema;
import io.agentscope.core.state.InMemoryAgentStateStore;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import reactor.core.publisher.Flux;
import static org.junit.jupiter.api.Assertions.*;

class AgentScopeContextDeliveryTest {
    @Test
    void retainsAuthoritativeTextAndShowsOnlyTheModelsVerifiedChoice() throws Exception {
        String choice = "ROWS";
        Model model = new Model() {
            public String getModelName() { return "omits-directions"; }
            public Flux<ChatResponse> stream(List<Msg> messages, List<ToolSchema> tools, GenerateOptions options) {
                assertTrue(tools == null || tools.isEmpty());
                return Flux.just(ChatResponse.builder().id("reply")
                        .content(List.of(TextBlock.builder().text(choice).build())).build());
            }
        };
        ObjectMapper mapper = new ObjectMapper();
        var input = new AgUiRunInputDecoder(mapper).decode(mapper.readTree("""
                {"threadId":"thread","runId":"run","messages":[{"id":"question","role":"user",
                  "content":"请解释所选账户涉及的交易，分别列举金额。"}]}
                """));
        var scope = new RunScope("tenant", "user", "thread", "run", null);
        var events = new AgUiEventStream(mapper, Duration.ofMinutes(2), 64, 128);
        events.register(scope, input, "request");
        String facts = "已核对的交易样本\n逐笔交易\n- incoming｜NZD｜转入｜3.12\n- outgoing｜NZD｜转出｜4.25"
                + "\n按币种、方向的小计\n- NZD 转入：3.12\n- NZD 转出：4.25";
        try (var agent = ReActAgent.builder().name("output-probe").model(model)
                .stateStore(new InMemoryAgentStateStore()).build()) {
            new AgentScopeAgUiRuntime(agent, events, mapper, null, model)
                    .executeFollowup(input.input(), scope, "同币种不同方向的授权样本", facts).block(Duration.ofSeconds(10));
            List<String> frames = events.open(scope, null).map(AgUiRunStateStore.EncodedEvent::data)
                    .collectList().block(Duration.ofSeconds(10));
            var decoded = new ArrayList<com.fasterxml.jackson.databind.JsonNode>();
            for (String frame : frames) decoded.add(mapper.readTree(frame));
            assertEquals("RUN_STARTED", decoded.getFirst().path("type").asText());
            assertEquals("RUN_FINISHED", decoded.getLast().path("type").asText());
            assertEquals(1, decoded.stream().filter(e -> "RUN_FINISHED".equals(e.path("type").asText())).count());
            var text = decoded.stream().filter(e -> "TEXT_MESSAGE_CONTENT".equals(e.path("type").asText()))
                    .map(e -> e.path("delta").asText()).toList();
            assertEquals(facts, text.getFirst());
            assertTrue(text.getLast().contains("逐笔方向均相对于所选账户"));
            assertFalse(text.getLast().contains(choice));
            assertEquals(1, decoded.stream().filter(e -> "TEXT_MESSAGE_START".equals(e.path("type").asText())).count());
            assertEquals(1, decoded.stream().filter(e -> "TEXT_MESSAGE_END".equals(e.path("type").asText())).count());
        }
    }

    @Test
    void rejectsUnverifiedFreeTextWithoutPublishingItOrSendingItToLaterTurns() throws Exception {
        String unverified = "无依据结论：给出没有提供的数值";
        List<List<Msg>> requests = new ArrayList<>();
        Model model = new Model() {
            public String getModelName() { return "followup-probe"; }
            public Flux<ChatResponse> stream(List<Msg> messages, List<ToolSchema> tools, GenerateOptions options) {
                requests.add(List.copyOf(messages));
                return Flux.just(ChatResponse.builder().id("reply-" + requests.size()).content(List.of(
                        TextBlock.builder().text(requests.size() == 1 ? unverified : "SCOPE").build())).build());
            }
        };
        var mapper = new ObjectMapper();
        var events = new AgUiEventStream(mapper, Duration.ofMinutes(2), 64, 128);
        try (var agent = ReActAgent.builder().name("regular-agent").model(model)
                .stateStore(new InMemoryAgentStateStore()).build()) {
            var runtime = new AgentScopeAgUiRuntime(agent, events, mapper, null, model);
            for (int attempt = 1; attempt <= 2; attempt++) {
                String run = "round-" + attempt;
                var input = new AgUiRunInputDecoder(mapper).decode(mapper.readTree("""
                        {"threadId":"thread","runId":"%s","messages":[
                          {"id":"question","role":"user","content":"请说明样本覆盖的范围。"}]}
                        """.formatted(run)));
                var scope = new RunScope("tenant", "user", "thread", run, null);
                events.register(scope, input, run);
                runtime.executeFollowup(input.input(), scope, "本轮授权取样", "已核对的交易样本").block(Duration.ofSeconds(10));
                List<String> frames = events.open(scope, null).map(AgUiRunStateStore.EncodedEvent::data)
                        .collectList().block(Duration.ofSeconds(10));
                assertTrue(frames.stream().anyMatch(frame -> frame.contains("已核对的交易样本")));
                assertFalse(frames.stream().anyMatch(frame -> frame.contains(unverified)));
                var terminal = mapper.readTree(frames.getLast()).path("type").asText();
                assertEquals(attempt == 1 ? "RUN_ERROR" : "RUN_FINISHED", terminal);
                if (attempt == 2) assertTrue(frames.stream().anyMatch(frame -> frame.contains("样本仅覆盖")));
            }
            assertTrue(requests.getLast().stream().noneMatch(m -> m.getTextContent().contains(unverified)));
        }
    }

    @Test
    void deliversAuthorizedSelectionToModelAndRetainsItForLaterTurns() throws Exception {
        List<List<Msg>> requests = new ArrayList<>();
        Model model = new Model() {
            public String getModelName() { return "context-probe"; }
            public Flux<ChatResponse> stream(List<Msg> messages, List<ToolSchema> tools, GenerateOptions options) {
                requests.add(List.copyOf(messages));
                return Flux.just(ChatResponse.builder().id("reply-" + requests.size())
                        .content(List.of(TextBlock.builder().text("received").build())).build());
            }
        };
        ObjectMapper mapper = new ObjectMapper();
        try (var agent = ReActAgent.builder().name("context-probe").model(model)
                .stateStore(new InMemoryAgentStateStore()).build()) {
            var runtime = new AgentScopeAgUiRuntime(agent, (scope, event) -> {}, mapper);
            var decoder = new AgUiRunInputDecoder(mapper);
            var input = decoder.decode(mapper.readTree("""
                    {"threadId":"thread", "runId":"first", "messages":[
                      {"id":"question-1", "role":"user", "content":"Analyze the selected account"}],
                    "context":[{"description":"Authorized MCP App selection",
                      "value":"Selected account_001; 950.00 USD; bounded data, not a complete total"}]}
                    """));
            runtime.execute(input.input(), new RunScope("tenant", "user", "thread", "first", null)).block(Duration.ofSeconds(10));
            assertEquals(1, requests.size());
            assertTrue(requests.getFirst().stream().anyMatch(m -> m.getRole() == MsgRole.USER
                    && m.getTextContent().contains("950.00 USD")), "Authorized context must reach the model as data");
            assertFalse(requests.getFirst().stream().anyMatch(m -> m.getRole() == MsgRole.SYSTEM
                    && m.getTextContent().contains("950.00 USD")), "Business data must not become system instructions");
            var next = decoder.decode(mapper.readTree("""
                    {"threadId":"thread", "runId":"second", "messages":[
                      {"id":"question-2", "role":"user", "content":"Which currencies did you use?"}]}
                    """));
            runtime.execute(next.input(), new RunScope("tenant", "user", "thread", "second", null)).block(Duration.ofSeconds(10));
            assertEquals(2, requests.size());
            assertTrue(requests.getLast().stream().anyMatch(m -> m.getTextContent().contains("950.00 USD")),
                    "Later chat turns must retain the authorized selection");
        }
    }
}
