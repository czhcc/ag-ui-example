package com.ac.richui.core.event;

import com.ac.richui.core.context.RunScope;
import io.agentscope.core.agui.event.AguiEvent;

/** Publishes native events within an already authorized run. */
@FunctionalInterface
public interface RuntimeEventSink {
    void publish(RunScope scope, AguiEvent event);
}
