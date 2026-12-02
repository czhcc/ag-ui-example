package com.ac.agui.protocol;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import io.agentscope.core.agui.encoder.AguiEventEncoder;
import io.agentscope.core.agui.event.AguiEvent;
import java.util.List;

/** Projects the pinned native serialization onto the few fields that differ in AG-UI 1.0. */
public final class AgUiWire {
    private final ObjectMapper mapper;
    private final AguiEventEncoder encoder = new AguiEventEncoder();

    /** Internal correlation for a real parent message, absent from native ToolCallStart in 2.0.5. */
    public record ToolParent(String messageId) {
    }

    public AgUiWire(ObjectMapper mapper) {
        this.mapper = mapper;
    }

    public String encode(AguiEvent event, String parentRunId, JsonNode sharedState, boolean cancelled) {
        try {
            ObjectNode frame = (ObjectNode) mapper.readTree(encoder.encodeToJson(event));
            frame.remove("rawEvent");
            switch (event) {
                case AguiEvent.RunStarted start -> {
                    frame.remove("input");
                    frame.put("protocolVersion", "1.0");
                    if (parentRunId != null) frame.put("parentRunId", parentRunId);
                }
                case AguiEvent.RunFinished finished -> {
                    if (cancelled) {
                        frame.remove("result");
                        frame.putObject("outcome").put("type", "cancelled");
                    }
                    frame.path("outcome").path("interrupts").forEach(item -> ((ObjectNode) item).remove("metadata"));
                }
                default -> frame.remove(List.of("threadId", "runId"));
            }
            if (event instanceof AguiEvent.ToolCallStart start && start.rawEvent() instanceof ToolParent parent) {
                frame.put("parentMessageId", parent.messageId());
            }
            if (event instanceof AguiEvent.StateSnapshot && sharedState != null) frame.set("snapshot", sharedState);
            return mapper.writeValueAsString(frame);
        } catch (java.io.IOException exception) {
            throw new IllegalStateException("Cannot serialize native AG-UI event", exception);
        }
    }
}
