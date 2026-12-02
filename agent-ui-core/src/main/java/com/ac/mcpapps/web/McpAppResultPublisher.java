package com.ac.mcpapps.web;

import com.ac.mcpapps.core.*;
import com.ac.richui.core.context.RunScope;
import com.ac.richui.core.event.RuntimeEventSink;
import io.agentscope.core.agui.event.AguiEvent;
import com.ac.richui.core.tool.*;
import java.util.Map;
import org.slf4j.LoggerFactory;

/** Optional UI creation cannot turn an otherwise successful business query into a failed tool. */
public final class McpAppResultPublisher {
    private final McpAppService apps;
    private final RuntimeEventSink events;
    public McpAppResultPublisher(McpAppService apps, RuntimeEventSink events) { this.apps = apps; this.events = events; }
    public void publish(RunScope scope, ToolIdentity tool, Map<String, Object> arguments,
                        ProcessedToolResult result, RawToolResult raw) {
        try { apps.create(scope, tool, arguments, result, raw).ifPresent(descriptor ->
                events.publish(scope, new AguiEvent.Custom(scope.threadId(), scope.runId(), "mcp.app.create", descriptor))); }
        catch (Exception e) {
            LoggerFactory.getLogger(getClass()).warn("MCP App unavailable server={} tool={} run={} code={}",
                    tool.serverCode(), tool.toolName(), scope.runId(), e instanceof McpAppException app ? app.code() : "APP_CREATE_FAILED");
        }
    }
}
