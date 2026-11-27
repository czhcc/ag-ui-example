# RF-01 基线

| 字段 | 值 |
|---|---|
| baselineSha | `2f0c2816d8834f36e895d6e330c3223337b95d10` |
| 基线分支 | `main`，本地记录与 `github/main` 同步 |
| 开发分支 | `refactor/rf-01`，检出初始 HEAD 与基线相同 |
| Git 预检 | 已跟踪文件与暂存区无改动，无进行中的合并、变基或 cherry-pick |
| 上一阶段门禁 | RF-01 首阶段，无上一阶段门禁 |

用户确认了此精确提交。三份规范来自原工作区未跟踪文件，以 SHA-256 固定，随独立交接证据提供。

| 路径 | SHA-256 |
|---|---|
| `AGENTS.md` | `8bf767950de5e3e590d81a49c0c2696b53f0d351461e91d66d57f0fcf297b099` |
| `docs/refactor/ag-ui-refactor-implementation.md`，AGUI-RF-DEV v1.0 | `9257868dc1c722b6eed7b8b1213a179430b09afe504f468c8945fb29dcd01cec` |
| `docs/refactor/ag-ui-refactor-acceptance.md`，AGUI-RF-QA v1.0 | `905e98542630e376c01a354b59b1833b637135fc5eeafad7d77751d3ed6b278d` |

## 模块与依赖

基线 reactor 有 12 个子模块。`mcp-contract` 提供数据和展示契约。`rich-ui-core`、`rich-ui-mcp-adapter`、`ag-ui-protocol`、`ag-ui-spring-web`、`mcp-apps-core`、`mcp-apps-spring-web` 提供双运行时共用的框架功能。`runtime-saa-adapter`、`agent-client` 和 `runtime-agentscope-v2`、`agentscope-client` 分别实现和装配两个 Agent Runtime。`mcp-server` 是独立服务。

POM 固定 Java 21、AgentScope Java 2.0.5、社区 AG-UI Java 0.1.1、主工程 Spring Boot 3.5.8、Spring AI 1.1.2、Spring AI Alibaba 1.1.2.2、MCP SDK 0.17.0。MCP Server 使用单独的 Spring Boot 4.0.8、Spring AI 2.0.1、MCP SDK 2.0.0。根 pnpm workspace 包含 `frontend`、`packages/*`、`apps/*`，并使用根 `pnpm-lock.yaml`。`frontend/pnpm-lock.yaml` 是旧的单包锁文件，未记录 workspace SDK 依赖。

## 运行与行为

- MCP Server 8081，`/mcp`，健康检查 `/actuator/health`。SAA 8080，AgentScope 8082。Vite 5173 默认走 SAA，`dev:agentscope` 将代理设到 8082，沙箱 5174。SAA 与 AgentScope 使用各自的模型/MCP 环境变量。AgentScope 使用 `AGENTSCOPE_OPENAI_*`、`AGENTSCOPE_MCP_*`。浏览器开发身份头为 `X-Tenant-Id`、`X-User-Id`。
- `AgUiController` 提供 `POST /api/agent`、能力查询和取消。输入经 `AgUiRunInputDecoder` 验证形态、限长及可信属性，身份解析器为 RunScope 赋值。`AgUiEventStream` 隔离流、维护回放并处理取消。`AgentScopeAgUiRuntime` 调用原生 Adapter，经 `AgentScopeAgUiEventMapper`、`AgUiEventTranslator`、`AgUiEventEncoder` 输出 SSE。映射层裁剪敏感工具参数并丢弃未转发的原生类型。
- `AgentScopeRuntimeContexts` 绑定 RunScope 与 RuntimeContext，`ResultStore` 保留完整结果并按归属/TTL/配额读取，`SurfaceRegistry` 保存展示对象，`McpAppInstanceStore` 保存实例/交互状态。SDK 自有 reducer 处理文本、工具、事件及 UI/App 混排状态，完整结果经 `/api/results` 拉取。App 交互经 `/api/mcp-apps/instances` 复核主体和白名单，继续分析使用一次性授权引用。
- 源码和现有测试入口涉及文本流、MCP、`ui_render`/`ui_update`、10 类 Renderer、下钻、资金流 App、继续分析、错误、取消、授权、脱敏及 TTL。上游事件映射在基线已忽略部分原生事件，包括 `ui.surface.update`，属于后续协议阶段。状态以运行证据为准。
- 基线 README 的 workspace 描述遗漏 App，未说明完整的本地启动顺序。基线《测试与交付》仍给出双运行时变量；MCP Apps 开发与验证文档的双运行时命令和 App 输出路径需同步到候选。文档中历史模型结果属于既往记录。

## 基线运行记录

JDK 21.0.8、Maven 3.9.16、Node 24.22.1、pnpm 10.34.3。从独立开发工作树的初始基线运行，详细日志随独立证据提供。

| 命令 | 实际结果 |
|---|---|
| `mvn --batch-mode --no-transfer-progress clean test` | 沙箱首次退出 1，依赖访问被拒。重试退出 1，资金流 App HTML 被 clean 清除，`FundFlowAppTest` 一项报错 |
| `pnpm install --frozen-lockfile` | Windows 使用 pnpm.cmd 重试，退出 0 |
| `pnpm build:apps` 后 `mvn --batch-mode --no-transfer-progress package` | 均退出 0。Java 73 通过、0 失败、3 跳过 |
| `pnpm --filter @ac/agent-ui test` | 退出 0。10 通过、0 失败、9 跳过 |
| `pnpm --filter ai-mcp-platform-frontend typecheck` 及 `build` | 均退出 0 |
| 真实模型、MCP 服务与浏览器联合测试 | 基线未执行。历史验收报告未计入本次证据 |
