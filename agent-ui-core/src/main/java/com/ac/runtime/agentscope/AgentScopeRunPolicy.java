package com.ac.runtime.agentscope;

import com.ac.agui.protocol.AgUiRunAgentInput;
import com.ac.richui.core.context.RunScope;
import java.util.Map;

/** Optional application policy for a run and its model-initiated MCP calls. */
@FunctionalInterface
public interface AgentScopeRunPolicy {
    Prepared prepare(AgUiRunAgentInput input, RunScope scope);

    record Prepared(AgUiRunAgentInput input, String clarification, McpGuard guard) {}

    @FunctionalInterface
    interface McpGuard {
        Map<String, Object> authorize(String server, String tool, Map<String, Object> schema,
                                      Map<String, Object> arguments);
    }

    /** The application needs more user input before this tool can execute. */
    final class ClarificationRequired extends RuntimeException {
        public ClarificationRequired(String message) { super(message); }
    }
}
