package com.ac.agui.web.api;

import com.ac.agui.web.spi.AgUiResponses;
import com.ac.agui.protocol.AgUiRunInputDecoder;
import com.ac.agui.web.spi.AgUiRunHandler;
import com.ac.agui.web.spi.AgUiSubjectResolver;
import com.ac.agui.web.stream.AgUiRunStateStore;
import com.ac.richui.core.context.AccessSubject;
import com.ac.richui.core.context.RunScope;
import com.fasterxml.jackson.databind.JsonNode;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.CacheControl;
import org.springframework.http.codec.ServerSentEvent;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/** 提供 AG-UI 运行、能力查询和取消接口，并将运行事件作为 SSE 返回。 */
@RestController
@RequestMapping("/api/agent")
public final class AgUiController {
    private static final Logger log = LoggerFactory.getLogger(AgUiController.class);
    private final AgUiRunInputDecoder decoder;
    private final AgUiRunStateStore events;
    private final AgUiRunHandler handler;
    private final AgUiSubjectResolver subjects;
    @Value("${ac.ag-ui.run-timeout:2m}")
    private Duration runTimeout = Duration.ofMinutes(2);

    /** 使用请求解码、事件存储、运行处理及身份解析组件创建控制器。 */
    public AgUiController(AgUiRunInputDecoder decoder, AgUiRunStateStore events,
                          AgUiRunHandler handler, AgUiSubjectResolver subjects) {
        this.decoder = decoder;
        this.events = events;
        this.handler = handler;
        this.subjects = subjects;
    }

    /** 注册或重连运行，并返回支持事件重放与心跳的 SSE 流。 */
    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public ResponseEntity<Flux<ServerSentEvent<String>>> run(
            @RequestBody JsonNode body,
            @RequestHeader(value = "Last-Event-ID", required = false) String lastEventId,
            ServerHttpRequest request) {
        AccessSubject subject = subjects.resolve(request);
        var decoded = decoder.decode(body);
        var input = decoded.input();
        RunScope scope = new RunScope(subject.tenantId(), subject.userId(),
                input.getThreadId(), input.getRunId(), null);
        AgUiRunStateStore.Registration registration = events.register(scope, decoded, fingerprint(body), lastEventId);

        Flux<ServerSentEvent<String>> frames = events.open(scope, lastEventId)
                .map(event -> ServerSentEvent.<String>builder(event.data()).id(event.id()).build());
        Flux<ServerSentEvent<String>> shared = frames.publish().autoConnect(2);
        Flux<ServerSentEvent<String>> keepAlive = Flux.interval(Duration.ofSeconds(15))
                .map(ignored -> ServerSentEvent.<String>builder().comment("keep-alive").build())
                .takeUntilOther(shared.ignoreElements());
        Flux<ServerSentEvent<String>> execution = registration.execute()
                ? Mono.defer(() -> decoded.mediaOnly() && registration.approvals().isEmpty()
                        ? Mono.fromRunnable(() -> AgUiResponses.clarify(events, scope, "请提供可处理的文字内容。"))
                        : handler.execute(decoder.forExecution(decoded, registration.sharedState()), scope,
                                registration.approvals()))
                    .takeUntilOther(events.stopped(scope))
                    .timeout(runTimeout)
                    .doOnSuccess(ignored -> events.failIfMissing(scope, "MISSING_RUN_TERMINAL"))
                    .doOnError(error -> {
                        log.warn("AG-UI run failed threadId={} runId={} errorCode={} runTimeout={}",
                                scope.threadId(), scope.runId(), error.getClass().getSimpleName(), runTimeout);
                        events.failIfMissing(scope, error instanceof java.util.concurrent.TimeoutException
                                ? "RUN_TIMEOUT" : "RUN_EXECUTION_FAILED");
                    })
                    .onErrorResume(error -> Mono.empty())
                    .thenMany(Flux.<ServerSentEvent<String>>empty())
                : Flux.<ServerSentEvent<String>>empty();
        Flux<ServerSentEvent<String>> response = Flux.merge(shared, keepAlive, execution);
        if (registration.execute()) {
            response = response.doOnCancel(() -> {
                if (events.cancel(scope)) handler.cancel(scope);
            });
        }
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noCache())
                .header(HttpHeaders.CONNECTION, "keep-alive")
                .header("X-Accel-Buffering", "no")
                .contentType(MediaType.TEXT_EVENT_STREAM)
                .body(response);
    }

    /** 返回当前服务支持的 AG-UI 事件与可选能力。 */
    @GetMapping("/capabilities")
    public Map<String, Object> capabilities() {
        return Map.of(
                "protocol", "AG-UI",
                "requestModel", "RunAgentInput",
                "events", List.of(
                        "RUN_STARTED", "RUN_FINISHED", "RUN_ERROR",
                        "TEXT_MESSAGE_START", "TEXT_MESSAGE_CONTENT", "TEXT_MESSAGE_END",
                        "TOOL_CALL_START", "TOOL_CALL_ARGS", "TOOL_CALL_END", "TOOL_CALL_RESULT",
                        "STATE_SNAPSHOT", "CUSTOM"),
                "stateSnapshot", true,
                "stateDelta", false,
                "frontendToolExecution", false,
                "approvalArgumentEditing", false,
                "reconnect", Map.of("lastEventId", true, "idempotentRunId", true));
    }

    /** 取消指定运行并补发取消终态。 */
    @DeleteMapping("/threads/{threadId}/runs/{runId}")
    public ResponseEntity<Void> cancel(@PathVariable("threadId") String threadId,
                                       @PathVariable("runId") String runId,
                                       ServerHttpRequest request) {
        AccessSubject subject = subjects.resolve(request);
        RunScope scope = new RunScope(subject.tenantId(), subject.userId(), threadId, runId, null);
        if (!events.cancel(scope)) return ResponseEntity.notFound().build();
        handler.cancel(scope);
        return ResponseEntity.accepted().build();
    }

    private String fingerprint(JsonNode body) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(body.toString().getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is unavailable", exception);
        }
    }
}
