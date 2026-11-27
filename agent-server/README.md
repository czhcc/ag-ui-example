# agent-server

AgentScope Java v2 的 Spring Boot 示例。应用装配 `ReActAgent`、模型、业务提示词、MCP Client 与 Toolkit，并导入 `agent-ui-core` 的 Rich UI、AG-UI Web 和 MCP Apps 配置。

默认监听 8082，提供 `/api/agent`、`/api/results/{resultRef}` 和 `/api/mcp-apps/instances`。真实运行和验证步骤见 [仓库 README](../README.md) 与 [测试与交付](../docs/测试与交付.md)。

| 环境变量 | 用途 |
|---|---|
| `AGENTSCOPE_SERVER_PORT` | HTTP 端口，默认 8082 |
| `AGENTSCOPE_OPENAI_BASE_URL`、`AGENTSCOPE_OPENAI_MODEL`、`AGENTSCOPE_OPENAI_API_KEY` | OpenAI 兼容模型地址、模型名和凭证 |
| `AGENTSCOPE_OPENAI_ENDPOINT`、`AGENTSCOPE_OPENAI_HTTP_VERSION` | 请求路径和 HTTP 版本，默认 `/chat/completions`、`HTTP_1_1` |
| `AGENTSCOPE_MCP_BASE_URL`、`AGENTSCOPE_MCP_ENDPOINT` | MCP 服务，默认 `http://localhost:8081/mcp` |
| `AGENTSCOPE_TENANT_HEADER`、`AGENTSCOPE_USER_HEADER` | 可信身份头名称，默认 `X-Tenant-Id` 和 `X-User-Id` |

默认使用进程内结果、Surface、App、重放和 Agent 状态存储。多副本启动检查参见 [存储策略](../docs/安全与存储策略.md)。
