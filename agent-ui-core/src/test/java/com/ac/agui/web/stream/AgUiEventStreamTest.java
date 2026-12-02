package com.ac.agui.web.stream;

import io.agentscope.core.agui.model.RunAgentInput;
import com.ac.richui.core.context.RunScope;
import io.agentscope.core.agui.event.AguiEvent;
import io.agentscope.core.agui.model.AguiMessage;
import io.agentscope.core.agui.model.AguiResume;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Duration;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;
import reactor.test.StepVerifier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** 验证事件流的注册幂等性、序号和重放行为。 */
class AgUiEventStreamTest {
    @Test
    void expiredApprovalsRequireAbandonmentAndUnknownCheckpointsFailClosed() {
        var clock = new TestClock();
        var stream = new AgUiEventStream(new ObjectMapper(), Duration.ofMinutes(30), 32, 128, clock);
        pause(stream, "abandon");
        pause(stream, "stale");
        var approved = new AguiResume("decision", "resolved", Map.of("approved", true));
        var cancelled = new AguiResume("decision", "cancelled", null);
        clock.now = clock.now.plus(Duration.ofMinutes(5));
        assertThrows(com.ac.agui.protocol.AgUiProtocolException.class,
                () -> resume(stream, "abandon", "approved", approved));
        assertTrue(resume(stream, "abandon", "abandoned", cancelled).execute());
        assertFalse(resume(stream, "abandon", "abandoned", cancelled).execute());
        assertThrows(com.ac.agui.protocol.AgUiProtocolException.class,
                () -> resume(stream, "abandon", "concurrent", approved));
        stream.failIfMissing(new RunScope("t", "u", "abandon", "abandoned", null), "RUN_TIMEOUT");
        clock.now = clock.now.plus(Duration.ofMinutes(30));
        assertThrows(com.ac.agui.protocol.AgUiProtocolException.class,
                () -> resume(stream, "stale", "old", cancelled));
        assertThrows(com.ac.agui.protocol.AgUiProtocolException.class,
                () -> resume(stream, "abandon", "later", null));
        assertTrue(resume(stream, "different-thread", "independent", null).execute());
    }

    private static void pause(AgUiEventStream stream, String thread) {
        var scope = new RunScope("t", "u", thread, "parent", null);
        assertTrue(resume(stream, thread, "parent", null).execute());
        stream.publish(scope, new AguiEvent.RunStarted(thread, "parent"));
        var interrupt = new AguiEvent.Interrupt("decision", "tool-call", "Review", "call", null, null, null);
        stream.publish(scope, new AguiEvent.RunFinished(thread, "parent", null,
                new AguiEvent.RunFinishedInterruptOutcome(List.of(interrupt)), null, null));
    }

    private static AgUiRunStateStore.Registration resume(AgUiEventStream stream, String thread, String run, AguiResume response) {
        var input = new RunAgentInput(thread, run, List.of(), List.of(), List.of(), null, null,
                response == null ? List.of() : List.of(response));
        return stream.register(new RunScope("t", "u", thread, run, null), input, run);
    }

    private static final class TestClock extends Clock {
        Instant now = Instant.parse("2026-01-01T00:00:00Z");

        @Override public ZoneId getZone() { return ZoneOffset.UTC; }
        @Override public Clock withZone(ZoneId zone) { return Clock.fixed(now, zone); }
        @Override public Instant instant() { return now; }
    }

    @Test
    void isolatesRunsEnforcesIdempotencyAndReplaysAfterEventId() {
        AgUiEventStream stream = new AgUiEventStream(new ObjectMapper(), Duration.ofMinutes(5), 32, 128);
        RunScope scope = new RunScope("t", "u", "thread", "run", null);
        RunAgentInput input = new RunAgentInput("thread", "run", List.of(AguiMessage.userMessage("m", "hello")), List.of(), List.of(), null, null, List.of());
        assertTrue(stream.register(scope, input, "same").execute());
        assertFalse(stream.register(scope, input, "same").execute());
        stream.publish(scope, new AguiEvent.RunStarted(scope.threadId(), scope.runId()));
        stream.publish(scope, new AguiEvent.RunFinished(scope.threadId(), scope.runId(), null, null, null, null));
        stream.publish(scope, new AguiEvent.RunError(scope.threadId(), scope.runId(), "late", "LATE_ERROR", null, null));

        StepVerifier.create(stream.open(scope, "run:1"))
                .assertNext(event -> assertEquals("run:2", event.id()))
                .verifyComplete();
    }

    @Test
    void concurrentUsersThreadsAndRunsNeverShareReplayStreams() {
        AgUiEventStream stream = new AgUiEventStream(new ObjectMapper(), Duration.ofMinutes(5), 32, 256);
        List<RunScope> scopes = new ArrayList<>();
        IntStream.range(0, 40).forEach(index -> scopes.add(
                new RunScope("tenant", "same-user", "same-thread", "run-" + index, null)));
        IntStream.range(0, 40).forEach(index -> scopes.add(
                new RunScope("tenant", "user-" + index, "same-thread", "same-run", null)));
        IntStream.range(0, 40).forEach(index -> scopes.add(
                new RunScope("tenant", "same-user", "thread-" + index, "shared-run", null)));

        scopes.parallelStream().forEach(scope -> {
            RunAgentInput input = new RunAgentInput(
                    scope.threadId(), scope.runId(), List.of(), List.of(), List.of(), null, null, List.of());
            assertTrue(stream.register(scope, input, scope.toString()).execute());
            stream.publish(scope, new AguiEvent.RunStarted(scope.threadId(), scope.runId()));
            stream.publish(scope, new AguiEvent.RunFinished(scope.threadId(), scope.runId(), null, null, null, null));
        });

        scopes.parallelStream().forEach(scope -> {
            List<AgUiRunStateStore.EncodedEvent> replay = stream.open(scope, null)
                    .collectList().block(Duration.ofSeconds(2));
            assertEquals(2, replay.size());
            assertEquals(scope.runId() + ":1", replay.get(0).id());
            assertTrue(replay.get(0).data().contains("\"threadId\":\"" + scope.threadId() + "\""));
            assertTrue(replay.get(0).data().contains("\"runId\":\"" + scope.runId() + "\""));
        });
    }

    @Test
    void rejectsReplayWhenTheRequestedStartIsOlderThanTheBuffer() {
        var stream = new AgUiEventStream(new ObjectMapper(), Duration.ofMinutes(5), 16, 128);
        var scope = new RunScope("t", "u", "thread", "run", null);
        var input = new RunAgentInput("thread", "run", List.of(), List.of(), List.of(), null, null, List.of());
        stream.register(scope, input, "same");
        stream.publish(scope, new AguiEvent.RunStarted("thread", "run"));
        stream.publish(scope, new AguiEvent.TextMessageStart("thread", "run", "message", "assistant"));
        for (int i = 0; i < 17; i++) {
            stream.publish(scope, new AguiEvent.TextMessageContent("thread", "run", "message", "fixture"));
        }
        stream.publish(scope, new AguiEvent.TextMessageEnd("thread", "run", "message"));
        stream.publish(scope, new AguiEvent.RunFinished("thread", "run", null, null, null, null));
        assertThrows(com.ac.agui.protocol.AgUiProtocolException.class, () -> stream.open(scope, null));
        assertThrows(com.ac.agui.protocol.AgUiProtocolException.class, () -> stream.open(scope, "run:4"));
        var resumed = stream.open(scope, "run:5").collectList().block(Duration.ofSeconds(1));
        assertEquals(16, resumed.size());
        assertEquals("run:6", resumed.getFirst().id());
        assertEquals("run:21", resumed.getLast().id());
    }

    @Test
    void preservesTheNativeTimestampAndMessageIdWhenTheSourceSuppliesThem() throws Exception {
        var mapper = new ObjectMapper();
        var stream = new AgUiEventStream(mapper, Duration.ofMinutes(5), 16, 128);
        var scope = new RunScope("t", "u", "thread", "run", null);
        var input = new RunAgentInput("thread", "run", List.of(), List.of(), List.of(), null, null, List.of());
        stream.register(scope, input, "same");
        stream.publish(scope, new AguiEvent.RunStarted("thread", "run"));
        long supplied = Instant.parse("2026-01-01T00:00:00Z").toEpochMilli();
        stream.publish(scope, new AguiEvent.TextMessageStart("thread", "run", "native-message", "assistant", supplied, null));
        stream.publish(scope, new AguiEvent.TextMessageEnd("thread", "run", "native-message"));
        stream.publish(scope, new AguiEvent.RunFinished("thread", "run", null, null, null, null));
        var events = stream.open(scope, null).collectList().block(Duration.ofSeconds(1));
        var fromSource = mapper.readTree(events.get(1).data());
        assertEquals(supplied, fromSource.path("timestamp").asLong());
        assertEquals("native-message", fromSource.path("messageId").asText());
        assertFalse(mapper.readTree(events.get(2).data()).has("timestamp"));
    }
}
