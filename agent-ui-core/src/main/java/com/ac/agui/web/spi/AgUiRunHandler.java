package com.ac.agui.web.spi;

import com.ac.richui.core.context.RunScope;
import io.agentscope.core.agui.event.AguiEvent;
import io.agentscope.core.agui.model.RunAgentInput;
import java.util.Map;
import reactor.core.publisher.Mono;

/** Runs the native AgentScope input in a trusted application scope. */
public interface AgUiRunHandler {
    Mono<Void> execute(RunAgentInput input, RunScope scope);

    default Mono<Void> execute(RunAgentInput input, RunScope scope, Map<String, AguiEvent.Interrupt> approvals) {
        if (!approvals.isEmpty()) return Mono.error(new IllegalStateException("Approval recovery is not available"));
        return execute(input, scope);
    }

    boolean cancel(RunScope scope);
}
