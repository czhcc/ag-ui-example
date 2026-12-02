# agent-ui-core

`com.ac:agent-ui-core:1.0.0-SNAPSHOT` 是 AgentScope 富交互库。应用提供 Agent、模型、可信主体解析以及 MCP 服务和工具配置。

| 包 | 职责 |
|---|---|
| `com.ac.richui.core` | RunScope、结果归属和存储 SPI、有界观察、脱敏、展示校验、Surface 和事件 |
| `com.ac.richui.mcp` | 将 MCP SDK 的 CallToolResult 投影为 RawToolResult，解析结构化结果并驱动公共处理器 |
| `com.ac.runtime.agentscope` | 原生 Adapter 接入、可信上下文、工具安全投影、`ui_render`、`ui_update` 与 Spring 装配 |
| `com.ac.agui.protocol`、`com.ac.agui.web` | 原生请求校验、线级兼容、SSE、运行及审批账本、取消、重放、Result API 和身份 SPI |
| `com.ac.mcpapps.core`、`com.ac.mcpapps.web` | App 发现、资源校验、实例和白名单、查询、一次性继续分析 |

## Spring 装配

在 WebFlux 应用中导入 `AgentScopeRichUiConfiguration`、`AgUiWebConfiguration` 和 `AgUiProtocolExceptionHandler`，提供 `Agent`、`ObjectMapper` 和 `AgUiSubjectResolver`。需要 MCP Apps 时导入 `McpAppsConfiguration` 并配置允许的工具及传输。可提供自己的 `ResultStore`、`SurfaceRegistry`、`AgentStateStore`、`AgUiRunStateStore` 和 `ResultAccessAuditor` Bean。示例参考 [agent-server](../agent-server/README.md)。

通过 `AgentScopeMcpTool` 将 MCP 返回值传给 `McpCallToolResultAdapter` 和 `RichToolResultProcessor`。处理器优先解释结构化内容，也能读取文本 JSON。完整 Rich Result 保存在授权 ResultStore 中，模型拿到裁剪和脱敏后的 Observation 与结果引用。将展示工具加入 Agent 的 Toolkit，并安装 `AgentScopeRichMiddleware`。工具从受信任的 RuntimeContext 读取租户、用户、线程及运行范围。

`AgUiRunInputDecoder` 校验输入和大小并生成原生 `RunAgentInput`。WebFlux Controller 使用可信主体登记运行，原生 `AguiAgentAdapter` 发布事件，`AgUiWire` 使用 AgentScope 序列化能力输出 AG-UI 1.0。每次工具调用的公开事件经过参数边界检查和安全投影。SSE 的 `id` 为 `<runId>:<sequence>`，显式取消以 `cancelled` 终态结束。Result API 校验结果所有权并执行限流和审计。

默认存储策略及共享存储启动检查见 [安全、数据分类和存储策略](../docs/安全与存储策略.md)。`mcp-contract` 提供结果及展示契约。

权限确认中断的公开 `responseSchema` 描述普通批准和拒绝。使用 `resolved` 提交布尔值 `approved`，可附 `reason`。使用 `cancelled` 显式放弃，允许省略 `payload`。恢复请求必须包含同一父 Run 的完整中断集合。`GET /api/agent/capabilities` 返回 `approvalArgumentEditing: false`。编辑参数的请求在领取审批前返回 `INVALID_RESUME`，原审批仍可用于合法恢复。
