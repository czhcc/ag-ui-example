package com.ac.agui.web.stream;

import com.ac.agui.protocol.AgUiRunInputDecoder.Decoded;
import com.ac.richui.core.context.RunScope;
import com.ac.richui.core.event.RuntimeEventSink;
import com.fasterxml.jackson.databind.JsonNode;
import io.agentscope.core.agui.event.AguiEvent;
import java.util.Map;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/** Registers a run, serializes its terminal transition and provides its scoped replay stream. */
public interface AgUiRunStateStore extends RuntimeEventSink {
    Registration register(RunScope scope, Decoded request, String fingerprint, String lastEventId);
    Flux<EncodedEvent> open(RunScope scope, String lastEventId);
    boolean cancel(RunScope scope);
    Mono<Void> stopped(RunScope scope);
    void failIfMissing(RunScope scope, String code);

    record Registration(RunScope scope, boolean execute, Map<String, AguiEvent.Interrupt> approvals,
                        JsonNode sharedState) { }
    record EncodedEvent(String id, long sequence, String data) { }
}
