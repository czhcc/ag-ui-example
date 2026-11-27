# AI MCP Platform

AgentScope v2 Java 通过 AG-UI 连接 Vue。MCP Server 提供结构化业务结果，Agent 保存完整数据，向模型提供有界 Observation，并使用 `ui_render` 和 `ui_update` 驱动 Rich UI。MCP Apps 由 Host 在独立浏览器沙箱内加载。

## 模块

| 模块 | 职责 |
|---|---|
| `mcp-contract` | MCP Result、PresentationHint、SurfaceSpec 和 JSON Schema |
| `agent-ui-core` | AgentScope 适配、富结果和展示、AG-UI Web/SSE、MCP Apps Host |
| `agent-server` | AgentScope Spring Boot 示例，装配模型、Agent、MCP 连接及身份解析，默认 8082 |
| `mcp-server` | 独立示例 MCP 服务，默认 8081，路径 `/mcp` |
| `packages/agent-ui`、`frontend` | Vue SDK、10 类 Renderer 和演示前端 |
| `apps/fund-flow-app`、`apps/mcp-app-sandbox` | 资金流 App 资源及独立 origin 的沙箱代理 |

Maven 依赖为 `agent-server → agent-ui-core → mcp-contract` 与 `mcp-server → mcp-contract`。两个服务通过 MCP HTTP 通信。Vue 工程和 App 使用根目录的 pnpm workspace 和锁文件。

## 本地运行

使用 JDK 21、Maven 3.9+、Node 22.13+ 和 pnpm，在仓库根目录执行。

```sh
mvn clean
pnpm install --frozen-lockfile
pnpm build:apps
mvn package
```

先启动 MCP 服务并确认 `http://localhost:8081/actuator/health` 返回 `UP`。在 Agent 服务启动前，用 `AGENTSCOPE_OPENAI_BASE_URL`、`AGENTSCOPE_OPENAI_MODEL` 及按需使用的 `AGENTSCOPE_OPENAI_API_KEY` 配置可用的工具调用模型。MCP 地址可用 `AGENTSCOPE_MCP_BASE_URL` 覆盖。

```sh
# 在各自终端依次启动
java -jar mcp-server/target/mcp-server-1.0.0-SNAPSHOT.jar
java -jar agent-server/target/agent-server-1.0.0-SNAPSHOT.jar
node apps/mcp-app-sandbox/server.mjs
pnpm --filter ai-mcp-platform-frontend dev
```

打开 `http://localhost:5173`。开发代理默认转发到 `http://localhost:8082`，可用 `AGENT_BACKEND_URL` 覆盖。沙箱默认使用 `http://localhost:5174/proxy.html`。模型、端口和身份配置见 [Agent 服务](agent-server/README.md)，App 设置见 [MCP Apps 开发与验证](docs/MCP-Apps第三阶段开发与验证.md)。

## 接入

在 AgentScope 工程中声明 `com.ac:agent-ui-core:1.0.0-SNAPSHOT`，导入 [核心配置](agent-ui-core/README.md)，提供 Agent、认证主体解析和 MCP 工具装配。示例服务的 Agent 和业务提示词在 `agent-server`。Vue 应用可通过 `@ac/agent-ui` 使用事件流、结果加载、Renderer 与 MCP Apps。

- `POST /api/agent` 接收 RunAgentInput，返回 `text/event-stream`。
- `GET /api/agent/capabilities` 获取能力声明。
- `GET /api/results/{resultRef}?threadId=...&runId=...` 按归属读取结果。
- `/api/mcp-apps/instances/{id}` 提供 App 资源、查询和继续分析所需的接口。

开发环境使用 `X-Tenant-Id` 和 `X-User-Id` 请求头。生产入口必须校验身份并注入可信请求头，参见 [安全、数据分类和存储策略](docs/安全与存储策略.md)。

## 验证与部署

测试命令见 [测试与交付](docs/测试与交付.md)。Docker Compose 中的 Agent 服务为 `agent-server`，前端代理目标为 `agent-server:8082`。完整 workspace 镜像构建和容器部署验证属于 RF-04。

[模块关系](docs/模块间关系描述.md) · [Vue SDK](packages/agent-ui/README.md) · [历史重构决策](docs/adr/0001-portable-rich-ui-architecture.md)
