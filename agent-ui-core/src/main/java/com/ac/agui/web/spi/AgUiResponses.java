package com.ac.agui.web.spi;

import com.ac.richui.core.context.RunScope;
import com.ac.richui.core.event.RuntimeEventSink;
import io.agentscope.core.agui.event.AguiEvent;

/** Publishes real program-generated clarification as native text events. */
public final class AgUiResponses {
    private AgUiResponses() { }

    public static void clarify(RuntimeEventSink sink, RunScope scope, String text) {
        sink.publish(scope, new AguiEvent.RunStarted(scope.threadId(), scope.runId()));
        clarificationText(sink, scope, text);
        sink.publish(scope, new AguiEvent.RunFinished(scope.threadId(), scope.runId(), null, null, null, null));
    }

    public static void clarificationText(RuntimeEventSink sink, RunScope scope, String text) {
        String messageId = scope.runId() + ":clarification";
        sink.publish(scope, new AguiEvent.TextMessageStart(scope.threadId(), scope.runId(), messageId, "assistant"));
        sink.publish(scope, new AguiEvent.TextMessageContent(scope.threadId(), scope.runId(), messageId, text));
        sink.publish(scope, new AguiEvent.TextMessageEnd(scope.threadId(), scope.runId(), messageId));
    }
}
