package com.ac.runtime.agentscope.web;

import io.agentscope.core.agui.model.RunAgentInput;
import io.agentscope.core.agui.event.AguiEvent;
import java.util.Map;
import com.ac.agui.web.spi.AgUiRunHandler;
import com.ac.mcpapps.web.McpAppFollowups;
import com.ac.richui.core.context.RunScope;
import com.ac.runtime.agentscope.AgentScopeAgUiRuntime;
import reactor.core.publisher.Mono;

public final class AgentScopeAgUiRunHandler implements AgUiRunHandler {
    private final AgentScopeAgUiRuntime runtime;
    private final McpAppFollowups followups;

    public AgentScopeAgUiRunHandler(AgentScopeAgUiRuntime runtime, McpAppFollowups followups) {
        this.runtime = runtime;
        this.followups = followups;
    }

    @Override
    public Mono<Void> execute(RunAgentInput input, RunScope scope) {
        return execute(input, scope, Map.of());
    }

    @Override
    public Mono<Void> execute(RunAgentInput input, RunScope scope, Map<String, AguiEvent.Interrupt> approvals) {
        if (followups == null || !approvals.isEmpty()) return runtime.execute(input, scope, approvals);
        var prepared = followups.prepare(input, scope);
        if (prepared.needsSelection()) {
            return runtime.clarify(scope, "请在应用中确认当前账户，再从「继续分析」发起请求。");
        }
        if (!prepared.facts().isEmpty()) {
            return runtime.executeFollowup(prepared.input(), scope, prepared.modelContext(), prepared.facts());
        }
        return runtime.execute(prepared.input(), scope);
    }

    @Override
    public boolean cancel(RunScope scope) {
        return runtime.cancel(scope);
    }
}
