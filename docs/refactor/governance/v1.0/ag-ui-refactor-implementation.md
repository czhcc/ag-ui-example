# AG-UI 富交互开发框架重构实施任务书

> 文档编号：AGUI-RF-DEV v1.0  
> 适用仓库：https://github.com/czhcc/ag-ui-example  
> 执行角色：开发 AI Session（实施方）  
> 配套文件：《AG-UI 富交互开发框架重构独立验收任务书》`ag-ui-refactor-acceptance.md`  
> 阶段编号：RF-01、RF-02、RF-03、RF-04。两份文件共同构成阶段门禁约定。

## 1. 任务目标与工作边界

将现有兼容 Spring AI Alibaba（SAA）与 AgentScope v2 的双 Runtime 工程，重构为 **基于 AgentScope v2 和标准 AG-UI 的富可视化交互开发框架**。

目标不是重写业务功能，也不是追求模块数量最少或覆盖所有协议可选能力，而是减少重复协议实现、合并过细模块、保留现有业务价值，并让一个新的 AgentScope 应用可以低成本复用该框架。

### 1.1 已明确的技术决策

| 项目 | 决策 |
|---|---|
| Agent Runtime | 仅维护 AgentScope v2 Java；移除 SAA Runtime |
| Java / 后端 | 保留仓库 JDK 21、Spring Boot 技术路线；不为重构顺带升级无关依赖 |
| AG-UI | 以官方 AG-UI 1.0 规范为目标；锁定可核验的协议与 SDK 版本 |
| 服务端 AG-UI | 优先使用 AgentScope 原生 `AguiAgentAdapter`；验证官方 Starter 是否可替代现有 Web 入口，不假设可直接替代 |
| 客户端 AG-UI | 优先采用官方 `@ag-ui/client` 和 `@ag-ui/core`，Vue3 不变 |
| 富可视化 | 保留 `McpResult`、`PresentationHint`、`ResultStore`、`Observation`、`SurfaceSpec`、`ui_render`、`ui_update`、Renderer |
| MCP Apps | 保留 Host、Bridge、沙箱、资金流示例、App 直接查询及继续分析 |
| 模块 | 目标为四个后端 Maven 模块；前端仍为 workspace SDK + 演示应用 |
| 暂不引入 | A2UI、其他 Agent Runtime、另一个自研通用前端协议、新的业务组件大类 |
| 默认部署目标 | 可复用、可运行、可重启恢复的单实例版本；生产多副本需单独完成共享状态、分布式协调与验收，禁止仅凭标记接口宣称支持 |

说明：原审查基于当时仓库源码；执行时以实际 Git 基线、锁文件和依赖解析结果为准。原仓库使用 AgentScope Java 2.0.5、Java 社区 AG-UI 0.1.1（以当前仓库核实为准），不将这些版本直接等同于 AG-UI 1.0 完整实现。允许在 RF-02 为协议兼容做必要的最小依赖升级，必须记录理由、影响、证据及回滚方式。

### 1.2 约束

- 不修改业务数据语义、资金金额及币种口径，不把演示数据描述成真实业务数据。
- 不删除 Result API、对象归属授权、限长脱敏、配额、沙箱隔离、App 工具策略等已有安全控制来换取简化。
- 不把完整 MCP 数据、工具密钥、认证头或敏感原始工具参数送入模型、标准事件或公开日志。
- 不将业务领域提示词硬编码到通用核心；资金流提示词应留在示例应用或业务 Skill/可配置策略中。
- 不通过跳过测试、放宽断言、改变测试输入来制造通过。确需修改测试时，要说明协议变化、保留原业务验收语义，并提交新旧行为对照。
- 不凭空新增 SDK 类、API 或 Maven 坐标；必须检查当前版本实际依赖、官方文档、源码或最小编译实验。
- 不在本次任务顺带实施大型通用 Result 分析引擎、其他 Agent 框架或新业务应用。可记录为后续需求；已有 MCP App 继续分析必须保留。
- 不擅自改写历史、强推、清除用户未提交修改、提交密钥或公开真实数据。Git Tag、远程 push 需符合用户授权；不能创建 Tag 时记录旧基线 SHA。

## 2. 两个 AI Session 的协作机制（强制）

开发 AI 与验收 AI 独立运行。二者不共享对话上下文，以 Git revision、配套文档和阶段报告为唯一正式交接依据。

1. 开发 AI 每次只实施一个指定阶段。RF-01 可从用户认可的基线开始；RF-02～RF-04 必须取得上一阶段独立验收 `PASS` 且 `nextStageAllowed=true`，并核对通过的 SHA。
2. 开发 AI 开始前执行 `git status --short`、`git rev-parse HEAD`、`git branch --show-current`，记录基线；建议使用独立分支或 worktree，避免并行会话互相覆盖。
3. 完成当前阶段后，开发 AI 运行自测并形成候选提交，固定 `candidateSha`。需要使用真实模型的测试应使用授权环境，记录实际执行状态，不输出密钥。
4. 开发 AI 输出交接信息和自测报告，状态只能是 `READY_FOR_REVIEW` 或 `BLOCKED`，不得自行宣称独立验收通过。
5. 验收 AI 根据配套验收任务书，在独立、干净的候选工作树中进行审查、构建和测试；不得直接修改候选生产代码。
6. 若验收 `FAIL` / `BLOCKED`，开发 AI 仅修复该阶段的缺陷并产生新候选 SHA，验收 AI 重新独立验收。新提交不能沿用旧 SHA 的 PASS。
7. 任何阶段通过前不得开始下一阶段。用户明确变更范围时，实施和验收两份任务书应同步修订，不能由任一 AI 自行免除强制项。

### 2.1 阶段与文件约定

建议在仓库维护以下非敏感交接记录（路径可由用户统一调整，但须在首次交接说明）：

```text
docs/refactor/
  baseline.md
  RF-01/implementation.md
  RF-01/acceptance.md
  RF-02/implementation.md
  RF-02/acceptance.md
  RF-03/implementation.md
  RF-03/acceptance.md
  RF-04/implementation.md
  RF-04/acceptance.md
```

候选提交包含实施代码与测试；实施报告可先提交再生成候选 SHA，最终交接中的 SHA 必须是包含全部候选代码的实际 `git rev-parse HEAD`。报告内若不能自引用自身所在 commit 的 SHA，使用 `sourceCommit` 指向代码提交，并在交接消息或外置证据清单中记录最终候选 SHA。验收报告应放在独立验收分支、外部文件或 CI artifact；如提交到仓库，仍必须清楚指向已测试候选 SHA，而非报告提交本身。大体积测试日志、截图、HAR、模型响应及原始 trace 存放在受控证据目录，不提交敏感信息。

### 2.2 开发 AI 开始前的现状盘点

RF-01 首次开始时完成以下工作，形成 `baseline.md`：

- 记录基线 commit、实际 Maven 模块、依赖版本、前端 workspace、锁文件、运行命令、端口、配置项、API 路径及各测试入口。
- 核对 README、`../测试与交付.md`、`docs/MCP-Apps第三阶段开发与验证.md` 与真实代码的差异。
- 梳理 `AgUiController`、`AgUiEventStream`、`AgUiRunInputDecoder`、`AgUiEventTranslator`、`AgUiEventEncoder`、`AgentScopeAgUiEventMapper`、`AgentScopeAgUiRuntime` 的职责、调用链与安全过滤。
- 核对 `AgentScopeRuntimeContexts` 的 session/user/tenant 绑定、ResultStore、SurfaceRegistry、AppInstanceStore 以及 SDK 自有前端状态的边界。
- 建立现有行为清单：文本流、后端 MCP 工具、`ui_render`/`ui_update`、10 类 Renderer、普通下钻、资金流 App、继续分析、错误、取消、授权、脱敏、TTL。支持状态以实际运行结果为准，不把仓库历史报告当本次执行证据。
- 在可用环境跑基线构建/测试；无法运行时记录原因和命令。对于已发现的基线缺陷，明确标识为 pre-existing，并在对应阶段修复；不得将新引入回归归为历史问题。

## 3. RF-01：删除 SAA、合并 Maven 模块（结构重构）

### 3.1 目标

删除不再维护的 SAA 技术路线，将后端从原有 11 个子模块（执行时核对）精简为四个。在本阶段尽量保持 AgentScope 运行行为、协议线格式和自定义事件名不变，避免把结构改造与协议改造混在一起。

### 3.2 目标模块结构

```text
ag-ui-example/
├── pom.xml
├── mcp-contract/           # 与 Agent 无关的业务和展示契约
├── agent-ui-core/          # 可复用的 AgentScope 富交互开发库
├── agent-server/           # Spring Boot 示例/接入应用（原 agentscope-client）
├── mcp-server/             # 独立业务 MCP 示例服务
├── packages/agent-ui/      # Vue SDK
├── frontend/               # Vue 示例应用
├── apps/fund-flow-app/
├── apps/mcp-app-sandbox/
├── tests/
└── docs/
```

依赖方向：`agent-server -> agent-ui-core -> mcp-contract`；`mcp-server -> mcp-contract`。`mcp-server` 不依赖 `agent-ui-core` 或 `agent-server`；两个可运行应用通过 MCP 网络通信，不通过彼此的 Java 实现类。`mcp-contract` 保持不依赖 AgentScope 或 Spring Web 的边界。`agent-ui-core` 是库，不应包含唯一固定的业务模型、MCP 地址、业务提示词或应用入口。

| 原模块 | 操作 |
|---|---|
| `agent-client`、`runtime-saa-adapter` | 删除 SAA 专用实现、配置、测试、模块及构建入口 |
| `agentscope-client` | 重命名为 `agent-server`；保持默认 8082，若确需改变必须同步配置和文档 |
| `rich-ui-core`、`rich-ui-mcp-adapter` | 合并进 `agent-ui-core` |
| `ag-ui-protocol`、`ag-ui-spring-web` | 合并进 `agent-ui-core`；暂保留必要现有实现，RF-02 再移除重复协议层 |
| `runtime-agentscope-v2` | 合并进 `agent-ui-core` |
| `mcp-apps-core`、`mcp-apps-spring-web` | 合并进 `agent-ui-core` |
| `mcp-contract`、`mcp-server` | 保留 |

### 3.3 实施事项

- **RF-01-T01**：保存基线 SHA，更新 root reactor、dependencyManagement、插件、源码/测试/资源路径。移除 SAA 依赖（含仅 SAA 使用的 Spring AI 模型相关依赖），但不得误删 `mcp-server` 合法依赖的 Spring AI MCP 库。
- **RF-01-T02**：完成模块迁移并保持代码、fixture、Schema、测试覆盖。优先通过移动实现完成，不要同时进行大规模类/字段重命名。迁移旧模块 README 中仍有效的接入说明。
- **RF-01-T03**：明确 core 与 server 装配边界。core 保留通用组件、SPI 和可复用默认配置；server 管理示例 Agent、业务提示词、模型/MCP 环境配置及 Spring Boot 启动。必要 Bean 按条件装配，不硬编码示例环境。
- **RF-01-T04**：清理 SAA 启动脚本、Docker/Compose 服务引用、前端开发模式、端点默认值、文档、双 Runtime 测试中残留的旧路径。Docker 完整修复在 RF-04，但本阶段不得保留指向已删除模块的当前启动配置。
- **RF-01-T05**：将双 Runtime 对比测试改为单 Runtime 的行为/公共契约测试，保留等价的隔离、富结果及事件验证覆盖。历史文档可移至归档并标注，不得混入现行接入指南。

### 3.4 阶段内不可做

不修改 AG-UI 事件线格式，不引入官方 TS Client，不替换运行生命周期，不更换业务契约或 App 事件名。必须修复的编译/迁移问题可处理，但非迁移性的行为修复须记录并避免提前扩大阶段范围。

### 3.5 开发自测及交付

在环境允许时执行：

```bash
mvn clean test
pnpm install --frozen-lockfile
pnpm --filter @ac/agent-ui test
pnpm --filter ai-mcp-platform-frontend typecheck
pnpm --filter ai-mcp-platform-frontend build
mvn -pl agent-server -am dependency:tree
mvn -pl mcp-server -am dependency:tree
```

`mvn clean` 会清理 App 生成资源；涉及真实 App 资源的 package/运行测试必须先 clean，再 `pnpm build:apps`，最后 Maven package（不得再次 clean）。按实际脚本核实。输出前后模块/依赖图、移除清单、基线与候选差异、AgentScope 正常链路和现有富 UI/MCP Apps 自测结果。对应验收项 RF-01-A01～A06。

## 4. RF-02：后端 AG-UI 原生化与标准兼容（协议重构）

### 4.1 目标

采用 AgentScope 原生 AG-UI 请求、事件与编码能力，删除为了双 Runtime 建立的重复事件类型转换体系。自有代码只负责安全、富结果处理、业务扩展以及上游确实缺失的传输/运行管理能力。

目标链路：

```text
HTTP Request -> 身份与请求校验 -> AgentScope 原生 RunAgentInput/Adapter
  -> 标准 AguiEvent -> 安全过滤 / 最小兼容补丁 / 事件生命周期校验
  -> 必要的事件存储与 SSE 输出

MCP Tool -> ResultStore + Observation -> ui_render / ui_update
         -> 原生 CUSTOM Event -> 同一条事件流
MCP App Tool -> App Host -> 原生 CUSTOM Event -> 同一条事件流
```

### 4.2 原生接入决策实验（先完成，后删除旧类）

**RF-02-T01**：在隔离的小型实验中验证两条路径：A. AgentScope AG-UI 官方 Starter；B. 保留薄 Spring Web Controller，直接接入原生 Adapter。核实 artifact、版本、API、WebFlux/Servlet 运行方式、默认端点、上下文扩展点、自定义事件、工具结果、安全过滤、运行取消和重连能力。不能根据 README 或类名推断接口可用。

决策准则：

- 若 A 可以同时实现可信身份注入、App followup、Result 授权、事件过滤、Run 生命周期及 Rich UI 扩展，选择 A。
- 若 A 不能满足必要能力，选择 B，记录缺失能力、复现及理由；B 是正式允许的实施路线，不是失败降级。
- 禁止为追求“原生”而删除授权、事件脱敏或回归能力。上游安全缺口通过窄范围插件/拦截器/兼容补丁解决；不重新构建通用事件中间协议。
- 记录 `protocol-target`：AG-UI 1.0 官方规范 URL/版本或 commit；AgentScope 版本；TS 官方 Client 计划版本；官方 Schema/Zod/验证器来源与可用性。锁定依赖。若上游与 1.0 不完全一致，建立明确兼容矩阵与最小补丁；不能虚报完整支持。

官方资料核验入口（执行时查证当前版本）：`https://docs.ag-ui.com/`、`https://github.com/ag-ui-protocol/ag-ui`、`https://github.com/agentscope-ai/agentscope-java`、官方 npm `@ag-ui/core` / `@ag-ui/client`。

### 4.3 实施事项

- **RF-02-T02**：优先移除自定义 `AgUiRunAgentInput`、`AgUiRunInputDecoder` 的重复模型职责，保留限长、认证、受信任属性白名单、客户端消息角色和前端工具策略等必要输入安全控制。标准字段（包括版本、状态、上下文、消息、多模态、resume、parentRunId 等）以锁定的官方规范为准。不能处理的可选能力按标准允许的方式降级或显式声明；禁止静默丢弃必需字段。
- **RF-02-T03**：移除全量 `AgentScopeAgUiEventMapper -> RichRuntimeEvent -> AgUiEventTranslator -> AgUiEventEncoder` 链路及重复社区 AG-UI Java 类型依赖（如确需保留，证明用途且不得恢复两套完整模型）。保留原生 messageId、toolCallId、parentMessageId、timestamp、state、outcome、interrupt ID/Schema、原生标准事件字段；不把多条消息合并为一个固定 ID。不支持的上游可选事件不得伪造。
- **RF-02-T04**：建立最小协议保护与测试：合法 Run 起止、消息开闭、多消息、多工具（含交错/并行/错误）、工具参数分片、终态唯一性、取消和失败、HITL 暂停/恢复（含正确 ID、parentRunId）、已开启序列的结束规则。按锁定官方规范实现/校验，不凭旧 SDK 枚举猜测取消 outcome。工具结果安全过滤应保留必要关联字段，不用重复 Custom 结果覆盖标准工具结果，不重复发工具事件。必须验证真实 Adapter 产生的事件，不只是手写 fixture。
- **RF-02-T05**：Rich UI 与 App 扩展使用原生 `CUSTOM`。规范命名空间：`ac.rich-ui.surface.create` / `.update` / `.remove`、`ac.mcp-apps.create`。只有已实现的操作才声明支持，不能为未实现 remove 伪造能力。RF-02 期间保持旧前端可运行：可暂用旧线名称，或以单一事件输出加前端识别别名过渡；不得同时发新旧两个 create 造成重复组件。RF-03 完成默认新命名迁移并测试兼容/弃用策略。标准已有的 state、tool、run 等语义不使用自定义替代。
- **RF-02-T06**：保留 `/api/results`、MCP Apps API、归属鉴权、TTL、配额、沙箱及一次性 followup。可信服务端注入 tenant/user/thread/run；客户端 state、context、forwardedProps 不作为身份来源。将底层 Agent session key 与外部 threadId 的映射明确化，至少修复跨租户/跨用户相同 threadId 的记忆串读风险；标准事件仍使用外部 threadId。不要通过客户端 system/developer/tool 消息越权执行或伪造已授权工具结果。对敏感信息执行字段级投影与脱敏，再输出 SSE；完整数据仍保存于授权 ResultStore。
- **RF-02-T07**：用实际能力定义 `capabilities`（若保留该自定义接口），不把“能解码”或“SDK 定义了事件”当作后端支持。明确 endpoint 及 content type。处理错误请求与未知/不兼容版本。请求/事件校验使用锁定官方 Schema 或官方 `@ag-ui/core` 导出的验证器（若无独立 JSON Schema，使用实际官方校验入口并记录来源）；不能只用自有模型互相证明兼容。
- **RF-02-T08**：新增独立于自有 Vue SDK 的官方 `HttpAgent` 互操作测试，与后端真实 HTTP/SSE 通信，固定依赖版本，断言核心协议、工具及 CUSTOM。可用确定性测试模型避免对真实 LLM 概率输出的依赖；同时执行授权真实模型烟雾测试。用真实模型生成的数据只保留脱敏证据。

### 4.4 标准覆盖范围与不做事项

| 能力 | 本轮必需 |
|---|---|
| Run/文本/后端工具/SSE | 标准字段与顺序，实际 HTTP 通过 |
| 多消息、错误、取消、HITL/Resume | 必须验证已有和目标行为，不能通过丢弃事件规避 |
| State Snapshot/Delta、Step、Reasoning、Activity、Subagent、前端工具、多模态 | 逐项核实上游和官方规范；保留原生已支持能力，满足规范必需项；非必需且尚不支持的能力标明，不另造完整 Runtime |
| CUSTOM | Rich UI 和 MCP Apps 不丢失、不重复，授权仍正确 |
| 重连/独立执行 | RF-02 不可弱化已有行为，明确现状；RF-04 完成一致的生命周期及恢复 |

不要求每一种官方可选事件都必须由本应用产生。要求发出的事件合法，客户端能够正确消费已声明的能力，且标准必需的行为不缺失。若官方 1.0 某项必需能力无法实现，报告 `BLOCKED` 并给出最小修复建议，不自行降低目标版本。

### 4.5 交付

- ADR：Starter 与薄 Controller 决策、实际编译证据、协议版本锁定及最小补丁清单。
- 新旧类处理清单，证明重复转换链不再出现在主执行路径。
- 官方规范逐项支持矩阵：字段/事件/语义，区分 REQUIRED、OPTIONAL、支持、降级、未支持、验证证据。
- 官方 Schema 或官方校验器测试、真实 Adapter 事件 trace、官方 HttpAgent 互操作测试及运行报告。
- AgentScope 真实模型烟雾、现有 Rich UI/App 回归与安全负例。旧前端在 RF-02 尚未迁移官方 SDK，仍要验证基本功能。

对应验收项 RF-02-A01～A08。

## 5. RF-03：前端 Vue SDK 标准化（客户端重构）

### 5.1 目标

将 `@ac/agent-ui` 重新定位为 **官方 AG-UI Client 的 Vue 富交互扩展 SDK**，不再独立维护完整 AG-UI 消息、事件、状态、SSE 解析和运行控制实现。

### 5.2 目标结构（允许同等精简命名）

```text
packages/agent-ui/src/
  client/                 # 官方 HttpAgent 适配、Result API
  composables/useAgent.ts # Vue 响应式桥接与公开入口
  rich-ui/                # Surface、Renderer Registry、扩展事件、混排状态
  mcp-apps/               # Host、App Bridge 与 API
  components/
  renderers/
  index.ts
```

### 5.3 实施事项

- **RF-03-T01**：锁定并接入与 RF-02 目标一致的官方 `@ag-ui/client`、`@ag-ui/core` 版本；检查 peer dependencies（例如 Zod）和实际 API，不照抄未经编译验证的接口。Vue3、Tailwind、ECharts、G6 保持原技术路线。
- **RF-03-T02**：删除主链路中自研 SSE Parser 和标准协议类型复制；使用官方 HttpAgent/Subscriber 与官方类型。Result API 和 App API 请求保留为业务扩展。上游不支持的必要 SSE 游标访问可用最薄 Transport 扩展，优先复用官方事件解析，说明原因；不得重新引入第二套标准 Client。
- **RF-03-T03**：官方 Agent/SDK 作为标准消息、运行、工具调用和 State 的唯一权威状态源；Vue Composable 做响应式适配。自定义 store 仅存富消息分段（text/UI/App 混排）、Surface/App 状态、Renderer、展示偏好及诊断。不得维护两份可独立修改的标准 message/state。明确多轮会话历史由谁提供、如何去重，防止 SDK 与 AgentScope 内存重复注入历史。
- **RF-03-T04**：统一 `useAgent` 公开接口（实际签名以实现为准），包含 send、cancel、messages、running、state、surface/app、错误状态、必要的 HITL resume/下钻。使用真实用户动作触发调用。完成组件销毁、订阅释放、请求取消、重复点击防护、错误/空结果/结果过期状态。若协议可选能力未支持，前端明确展示/声明，不伪造成功。
- **RF-03-T05**：保留 `RichMessageView`、`UiSurfacePart`、`McpAppPart`、Renderer Registry、10 类 Renderer、图表点击下钻。按照标准 messageId/toolCallId/runId 关联消息，保证多个文字段和多个组件顺序稳定。新命名默认生效，兼容旧事件名时只归一到同一业务事件，保证幂等更新及未知 Custom 的安全处理。修复 `ui_update` 传递丢失等已有缺陷；未实现 remove 不要求补齐，但不得声明支持。
- **RF-03-T06**：保留 MCP Apps 的跨 origin 双层沙箱、官方 App Bridge、资源 hash、工具白名单、revision、幂等、筛选分页、App 生命周期和授权 followup。普通 App 操作直接调用 MCP，不产生额外 Agent Run；继续分析创建新 Run，并准确携带选中实体及数据口径。不能为了使用官方 Client 放松沙箱或改为执行任意 HTML/脚本。
- **RF-03-T07**：简化 `frontend/App.vue`，通过 SDK 公开接口发起对话，不再重复实现协议 reducer。统一历史保存和恢复策略，生产默认不得把敏感正文、完整结果、认证信息写入浏览器本地存储；演示环境持久化需显式配置并限量。删除开发模式的 SAA 残余。保留可复用入口和最小接入示例。
- **RF-03-T08**：执行 SDK 单元、类型、构建、浏览器回归、真实后端端到端。使用模拟 SSE 只能证明前端回归，不能代替真实 HTTP、真实 MCP、真实模型验收；三类证据分开报告。

### 5.4 自测与交付

```bash
pnpm install --frozen-lockfile
pnpm --filter @ac/agent-ui test
pnpm --filter ai-mcp-platform-frontend typecheck
pnpm --filter ai-mcp-platform-frontend build
pnpm build:apps
pnpm test:mcp-apps-browser
pnpm test:mcp-apps-live  # 按仓库开关及授权模型环境运行
```

脚本名称以 RF-01 更新后的实际 package.json 为准，记录精确命令和开关。提供 SDK 公开 API、最小 Vue 使用示例、依赖锁文件、原自研协议类的删除/保留理由、10 类 Renderer 浏览器证据、下钻及 App Q01/Q07～Q12 真实链路证据、取消/错误/重复事件回归。对应验收项 RF-03-A01～A08。

## 6. RF-04：稳定性、可部署性、可复用性（交付重构）

### 6.1 目标与默认范围

交付一个安全、可部署、可复用的单实例 AgentScope 富交互框架。重点是状态隔离、Run 独立生命周期、断线恢复、必要持久化、Docker 和独立工程接入。多副本部署是扩展目标，不是默认承诺；本阶段要明确部署能力及限制，并在未实现共享语义时保持启动门禁。

建议默认使用 PostgreSQL 作为持久化后端（不强制引入 Redis）；Redis Streams 可在确需跨副本实时投递时引入。具体选型通过 ADR 记录。不得仅以 PostgreSQL 保存业务结果而宣称整个 Run 可恢复。

### 6.2 实施事项

- **RF-04-T01 身份与隔离**：可信认证主体由网关/JWT/服务端 Session 建立；外部请求不得伪造 tenant/user。开发默认 Header 仅限明确开发 profile/回环或受控测试环境，生产默认关闭。后端直连端口、网关 Header 清除与覆盖、MCP 传输身份与业务 ACL 同时验证。RunKey 使用 tenant/user/thread/run；内部 Agent session key 按可信归属生成，测试相同原始 threadId/runId 的跨主体隔离。同一会话并发执行须明确拒绝、排队或串行策略，不允许记忆竞争。
- **RF-04-T02 Run 生命周期**：执行生命周期与 SSE 订阅分离。建立明确 Run 状态及合法转换，覆盖注册、执行、等待输入、成功、失败、取消、超时、恢复、清理。网络断开不默认终止 Run；显式取消与断连区分，取消结果按标准表达。对执行线程/异步任务设置上限、超时和资源释放；不能承诺已提交外部副作用可以回滚。业务工具幂等/去重边界须记录。
- **RF-04-T03 重连与重放**：实现稳定游标、同 Run 幂等、请求指纹、严格事件序号；同一请求重连不重复运行，不同请求复用 Run ID 拒绝。游标太旧、非法或超过已发布序号时给出确定错误/重新同步方案，不能静默返回残缺序列。处理无游标的重放窗口缺失、注册与执行之间异常、并发容量检查、事件发布失败、清理无终态 Run。验证浏览器自动或显式重连，重放期间不重复消息/工具/App。
- **RF-04-T04 持久化与恢复**：定义存储矩阵及 TTL，至少持久化会话历史/Agent 可恢复状态（上游支持或经证明的扩展）、Run 元数据和已提交事件、Result/Surface 引用、App 实例及必要交互状态和 HITL 待办；可重算缓存可以不持久化，但必须记录重建方式。验证应用真实重启后的已结束 Run 回放、有效 Result/App 访问、会话继续、待审批恢复（若已声明支持）。中断中的 Run 应安全恢复或以可识别的终态收敛，不自动重放不可确认的外部副作用；不宣称 exactly-once，除非有端到端幂等证据。过期及清理、容量、配额、审计、加密/备份策略形成明确文档。存储迁移可重复执行并在干净数据库验证。
- **RF-04-T05 多副本边界**：未完成真实共享存储/跨副本取消、原子幂等、限流及投递前，保留 distributed 启动拒绝机制。若选择实现多副本，必须额外通过真实双实例、跨副本重连/取消、并发原子性与故障恢复，单机测试或 Shared marker 不算完成。默认单实例通过不能称多副本生产可用。
- **RF-04-T06 构建与部署**：修正 Dockerfile 的 pnpm workspace、锁文件、本地 SDK、App HTML 构建顺序。Compose 至少包含 `agent-server`、`mcp-server`、`frontend`、独立 origin 的 `mcp-app-sandbox`、默认持久化依赖（如 PostgreSQL）；设置健康检查/服务依赖、正确端口、独立沙箱 origin、SSE 不缓冲、外部认证注入、环境变量配置及密钥管理。生产沙箱 HTTPS/origin/CSP 部署说明。构建不能依赖开发机预生成 target 或未提交文件。
- **RF-04-T07 可复用性**：`agent-ui-core` 提供默认配置与清晰的可覆盖 Bean/SPI；必要时封装 Starter，但不必为 Starter 增加新的 Maven 子模块。新建一个仓库外最小 AgentScope 应用，仅依赖发布/本地安装的 `agent-ui-core`、必要依赖及明确配置，不依赖 `agent-server` 的应用实现类，即可接入 MCP 与富 UI。提供最小 Vue 示例（使用发布/打包 SDK 而非复制源码）。记录 Maven 安装/发布及 pnpm SDK 打包方式。
- **RF-04-T08 提示词与运维**：框架能力提示词、业务 Skill、可视化策略解耦；保留 REQUIRED/OPTIONAL/NONE 等明确的业务可视化策略（名称可调整，不改变已有必展示用例）。完善结构化日志和可观测指标（不含敏感内容）、超时/失败排查、存储保留、运维与升级回滚说明。必要时进行依赖安全检查及许可证梳理。

### 6.3 自测与交付

- 完整后端/SDK/前端/App 构建和测试，真实浏览器与真实模型端到端。
- 真实 HTTP 取消、断连、重连、并发同 thread、不同主体相同 ID、过期/越权/资源限额、事件顺序和唯一终态。
- 真实进程停止再启动，不仅是重新创建 Java 对象；记录已完成、运行中和等待输入的恢复结果，证明未重复执行已确认的工具副作用。
- `docker compose config`、干净构建、启动健康检查、实际通过容器访问服务，验证 App 资源及不同 origin。
- 独立工程接入演示的完整命令、依赖树和最小配置，证明 `agent-server` 不在依赖树中。
- 更新 README、架构/接入/部署/安全/测试文档和标准能力矩阵。对应验收项 RF-04-A01～A10。

## 7. 通用验证与证据要求

每阶段的自测报告至少包含：

| 字段 | 内容 |
|---|---|
| revision | 基线、代码提交、最终候选 SHA，工作树状态 |
| environment | JDK/Maven/Node/pnpm、AgentScope、AG-UI 版本，OS、测试模型标识（脱敏） |
| scope | 本阶段任务 ID、改动路径、删减的代码/依赖、行为变化及 ADR |
| tests | 精确命令、退出码、执行/通过/失败/跳过数、证据路径、运行时间 |
| liveTests | 真实模型、真实 MCP、真实浏览器分别是否执行，不用 mock 代替 |
| regressions | 基线缺陷、新缺陷、修复状态及未验证项 |
| security | 授权、租户隔离、敏感数据保护与沙箱未退化 |
| remaining | 已知风险、下一阶段才处理的事项，不得用“已实现”代替证据 |

环境不足时，记录实际失败原因（工具、网络、模型权限、数据库、Docker 等）；不得把未执行写成通过。对强制项没有证据时，状态为 `BLOCKED` 或在 READY_FOR_REVIEW 中明确未执行，交由验收 AI 处理；不得擅自开启下一阶段。

## 8. 开发 AI 每阶段交接输出（固定格式）

完成当前阶段后，以 Markdown 简述，并附机器可读 JSON，至少如下（占位符需替换）：

```json
{
  "stageId": "RF-01",
  "status": "READY_FOR_REVIEW",
  "baselineSha": "<actual-baseline-commit>",
  "candidateSha": "<actual-candidate-commit>",
  "previousGateSha": null,
  "implementationReport": "docs/refactor/RF-01/implementation.md",
  "completedTaskIds": ["RF-01-T01"],
  "testSummary": {"passed": 0, "failed": 0, "skipped": 0},
  "unverifiedMandatoryItems": [],
  "knownIssues": [],
  "evidenceLocations": [],
  "independentAcceptanceRequired": true
}
```

`testSummary` 只填写实际执行数字；可按后端/前端/浏览器拆分，未执行注明 NOT_RUN，不填假零通过。不得输出 `nextStageAllowed=true`；该字段只由独立验收方判定。

## 9. 用户可直接复制的开发 Session 启动指令

```text
你是 ag-ui-example 工程重构的开发 AI，不是独立验收 AI。
请读取《AG-UI 富交互开发框架重构实施任务书》及配套独立验收任务书。
当前只执行阶段 RF-01（后续由我替换阶段编号）。先核对 Git 基线、工作树和上一阶段门禁（RF-01 无上一阶段），完成指定阶段所有实施事项、自测、候选提交和交接报告。
不要执行后续阶段，不要擅自删除安全控制或改变业务语义，不要以历史报告代替本次测试。根据实际 SDK 版本进行编译验证。保留可复现证据，不输出密钥。
最后提供候选 commit SHA、实施报告位置、测试命令及实际结果、已知缺口和 READY_FOR_REVIEW/BLOCKED 状态。等待另一个 AI Session 的独立验收结果后，才能按其结论修复或开始下一阶段。
```

若验收失败，将验收报告和新任务发送给开发 Session：仅修复当前阶段列出的阻塞缺陷，产生新候选提交，说明每个问题的根因、修复和自测结果；禁止跳过未通过的门禁。
