package com.ac.agui.web.stream;

import com.ac.agui.protocol.AgUiRunInputDecoder;
import com.ac.agui.web.api.AgUiController;
import com.ac.agui.web.api.AgUiProtocolExceptionHandler;
import com.ac.richui.core.context.AccessSubject;
import com.ac.agui.protocol.AgUiProtocolException;
import com.ac.runtime.agentscope.AgentScopeAgUiRuntime;
import com.ac.runtime.agentscope.AgentScopeRichMiddleware;
import com.ac.runtime.agentscope.web.AgentScopeAgUiRunHandler;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.agentscope.core.ReActAgent;
import io.agentscope.core.agent.Agent;
import io.agentscope.core.agent.RuntimeContext;
import io.agentscope.core.agui.event.AguiEvent;
import io.agentscope.core.agui.model.RunAgentInput;
import com.ac.agui.web.spi.AgUiRunHandler;
import com.ac.richui.core.context.RunScope;
import io.agentscope.core.agui.adapter.AguiAgentAdapter;
import io.agentscope.core.event.AgentEvent;
import io.agentscope.core.event.AgentStartEvent;
import io.agentscope.core.event.CustomEvent;
import io.agentscope.core.middleware.AgentInput;
import io.agentscope.core.middleware.MiddlewareBase;
import io.agentscope.core.message.Msg;
import io.agentscope.core.message.MsgRole;
import io.agentscope.core.message.TextBlock;
import io.agentscope.core.message.ToolUseBlock;
import io.agentscope.core.model.ChatResponse;
import io.agentscope.core.model.GenerateOptions;
import io.agentscope.core.model.Model;
import io.agentscope.core.model.ToolSchema;
import io.agentscope.core.permission.PermissionBehavior;
import io.agentscope.core.permission.PermissionContextState;
import io.agentscope.core.permission.PermissionRule;
import io.agentscope.core.state.InMemoryAgentStateStore;
import io.agentscope.core.tool.Tool;
import io.agentscope.core.tool.ToolParam;
import io.agentscope.core.tool.Toolkit;
import java.time.Duration;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.concurrent.atomic.AtomicReference;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@Configuration(proxyBeanMethods = false)
@EnableAutoConfiguration
@Import(AgUiInteropFixture.ClockControl.class)
public class AgUiInteropFixture {
    public static void main(String[] args) { SpringApplication.run(AgUiInteropFixture.class, args); }

    @Bean(destroyMethod = "close")
    ReActAgent fixtureAgent() {
        Toolkit tools = new Toolkit();
        tools.registerTool(new FixtureTools());
        return ReActAgent.builder().name("rf02-interop").stateStore(new InMemoryAgentStateStore())
                .model(new FixtureModel()).toolkit(tools).middleware(new AgentScopeRichMiddleware())
                .middleware(new SharedStateProbe())
                .permissionContext(PermissionContextState.builder()
                        .addAskRule("probe_ask", new PermissionRule("probe_ask", null, PermissionBehavior.ASK, "fixture"))
                        .addAllowRule("probe_echo", new PermissionRule("probe_echo", null, PermissionBehavior.ALLOW, "fixture"))
                        .build()).maxIters(4).build();
    }

    @Bean
    AgUiController fixtureController(ObjectMapper mapper, ReActAgent agent, FixtureClock clock) {
        var events = new AgUiEventStream(mapper, Duration.ofMinutes(30), 512, 128, clock);
        var runtime = new AgentScopeAgUiRuntime(agent, events, mapper);
        var delegate = new AgentScopeAgUiRunHandler(runtime, null);
        var recordingHandler = new AgUiRunHandler() {
            @Override
            public Mono<Void> execute(RunAgentInput input, RunScope scope) {
                return delegate.execute(input, scope);
            }

            @Override
            public Mono<Void> execute(RunAgentInput input, RunScope scope, Map<String, AguiEvent.Interrupt> approvals) {
                if (!approvals.isEmpty()) System.out.println("INTEROP_RECOVERY " + scope.runId());
                return delegate.execute(input, scope, approvals);
            }

            @Override
            public boolean cancel(RunScope scope) {
                return delegate.cancel(scope);
            }
        };
        return new AgUiController(new AgUiRunInputDecoder(mapper), events, recordingHandler,
                req -> {
                    String subject = req.getHeaders().getFirst("X-Fixture-Subject");
                    if (subject == null) throw new AgUiProtocolException("UNAUTHENTICATED", "Fixture identity required");
                    String tenant = req.getHeaders().getFirst("X-Fixture-Tenant");
                    return AccessSubject.of(tenant == null ? "fixture-tenant" : tenant, subject);
                });
    }

    @Bean AgUiProtocolExceptionHandler fixtureAdvice() { return new AgUiProtocolExceptionHandler(); }

    @Bean FixtureClock clock() { return new FixtureClock(); }

    static final class FixtureClock extends Clock {
        private final AtomicReference<Instant> now = new AtomicReference<>(Instant.now());

        @Override public ZoneId getZone() { return ZoneOffset.UTC; }
        @Override public Clock withZone(ZoneId zone) { return Clock.fixed(now.get(), zone); }
        @Override public Instant instant() { return now.get(); }

        void advance(long seconds) {
            now.updateAndGet(value -> value.plusSeconds(seconds));
        }
    }

    @RestController
    static class ClockControl {
        private final FixtureClock clock;

        ClockControl(FixtureClock clock) { this.clock = clock; }

        @PostMapping("/fixture/clock/{seconds}")
        void advance(@PathVariable("seconds") long seconds) { clock.advance(seconds); }
    }

    static final class SharedStateProbe implements MiddlewareBase {
        @Override
        public Flux<AgentEvent> onAgent(Agent agent, RuntimeContext context, AgentInput input,
                                        Function<AgentInput, Flux<AgentEvent>> next) {
            if (context.get("agui.state") instanceof Map<?, ?> state && state.containsKey("approvalCase")) {
                System.out.println("INTEROP_STATE " + state.get("approvalCase"));
            }
            return next.apply(input).concatMap(event -> event instanceof AgentStartEvent
                    ? Flux.just(event, new CustomEvent("fixture.unknown-extension", Map.of("value", "FUTURE_CANARY")))
                    : Flux.just(event));
        }
    }

    static final class FixtureTools {
        @Tool(name = "probe_echo", description = "Synthetic echo")
        public Mono<String> echo(@ToolParam(name = "value", description = "Test value") String value) {
            return Mono.defer(() -> {
                System.out.println("INTEROP_EXEC " + value);
                if ("failure".equals(value)) {
                    return Mono.error(new IllegalArgumentException("PRIVATE_TOOL_FAILURE"));
                }
                return Mono.delay(Duration.ofMillis(value.equals("alpha") ? 200 : 5))
                        .map(ignored -> "Private fixture output: OUTBOUND_CANARY");
            });
        }

        @Tool(name = "probe_ask", description = "Synthetic approval")
        public String ask(@ToolParam(name = "value", description = "Test value") String value) {
            System.out.println("INTEROP_APPROVED " + value);
            return "Approved fixture";
        }
    }

    static final class FixtureModel implements Model {
        public String getModelName() { return "rf02-deterministic-interop"; }

        public Flux<ChatResponse> stream(List<Msg> messages, List<ToolSchema> tools, GenerateOptions options) {
            int user = -1;
            for (int i = 0; i < messages.size(); i++) if (messages.get(i).getRole() == MsgRole.USER) user = i;
            String mode = user < 0 ? "" : messages.get(user).getTextContent();
            boolean returned = messages.subList(user + 1, messages.size()).stream().anyMatch(msg -> msg.getRole() == MsgRole.TOOL);
            if (mode.equals("slow")) {
                return Flux.<ChatResponse>never().doOnCancel(() -> System.out.println("INTEROP_CANCEL observed"));
            }
            if (mode.equals("model-error")) return Flux.error(new IllegalStateException("PRIVATE_PROVIDER_ERROR"));
            if (mode.equals("long-replay")) {
                return Flux.range(0, 530).map(index -> text("fixture-long", "x"));
            }
            if (mode.equals("long-replay")) {
                return Flux.range(0, 530).map(index -> text("fixture-long", "x"));
            }
            if (!returned && mode.equals("tools")) {
                return Flux.just(text("before", "Before tools."), fragment("alpha-call", "{\"value\":\"al"),
                        fragment("beta-call", "{\"value\":\"be"), fragment("alpha-call", "pha\"}"),
                        fragment("beta-call", "ta\"}"));
            }
            if (!returned && mode.equals("tool-error")) {
                return Flux.just(ChatResponse.builder().id("failing-call").content(List.of(
                        new ToolUseBlock("failed-tool", "probe_echo", Map.of("value", "failure")))).build());
            }
            if (!returned && mode.equals("tool-overflow")) {
                return Flux.just(ChatResponse.builder().id("oversized").content(List.of(
                        new ToolUseBlock("too-long", "probe_echo", Map.of("value", "b".repeat(33 * 1024))))).build());
            }
            if (!returned && mode.equals("argument-canary")) {
                return Flux.just(fragment("only-call", "{\"value\":\"f"),
                        fragment("only-call", "ixture@example.test\"}"));
            }
            if (!returned && mode.startsWith("permission")) {
                return Flux.just(ChatResponse.builder().id("before").content(List.of(
                        new ToolUseBlock("ask-one", "probe_ask", Map.of("value", "allowed")),
                        new ToolUseBlock("ask-two", "probe_ask", Map.of("value", "refused")))).build());
            }
            if (returned && (mode.equals("permission-timeout") || mode.equals("permission-cancel"))) {
                return Flux.<ChatResponse>never().doOnCancel(() -> System.out.println("INTEROP_RESUME_CANCEL " + mode));
            }
            if (returned && mode.equals("permission-failure")) {
                return Flux.error(new IllegalStateException("PRIVATE_RESUME_FAILURE"));
            }
            if (returned) return Flux.just(text("after", "After tools."));
            if (mode.equals("check-memory")) {
                boolean remembered = messages.stream().filter(msg -> msg.getRole() == MsgRole.USER)
                        .anyMatch(msg -> msg.getTextContent().equals("scope-memory"));
                return Flux.just(text("memory", remembered ? "same scope" : "empty scope"));
            }
            System.out.println("INTEROP_MODEL " + mode);
            return Flux.just(text("reply", mode));
        }

        private ChatResponse text(String id, String value) {
            return ChatResponse.builder().id(id).content(List.of(TextBlock.builder().text(value).build())).build();
        }

        private ChatResponse fragment(String id, String delta) {
            return ChatResponse.builder().id("before")
                    .content(List.of(new ToolUseBlock(id, "probe_echo", Map.of(), delta, Map.of()))).build();
        }
    }
}
