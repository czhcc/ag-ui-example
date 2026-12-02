# RF-02 后端 AG-UI 原生化实施方案草案

**待独立审查和正式开工批准。** 拟锁定代码基线及 previousGateSha 为 `421220c276f1a04c9307533bf5101b47977462aa`。四个 Maven 模块、Agent WebFlux / Spring Boot 3.5.8、独立 MCP Server Spring MVC / Spring Boot 4.0.8、AgentScope 2.0.5 和既有应用能力作为本阶段约束。目标是 AG-UI **1.0** 的本项目必需能力，官方 `@ag-ui/client@1.0.5` 独立验证。具体依赖、规范提交和实测差异见预检。[预检](preflight.md) · [验收清单草案](check-manifest-draft.json)

## 1. 接入决策与边界

推荐**路径 B：薄 WebFlux Controller + AgentScope 原生 Adapter**。A 的 Starter 已在当前 Boot 版本执行了 HTTP/SSE，且自带可用的 HITL 处理。A 的默认入口缺少工程既有 Run 注册、授权重放、显式取消及 App/Result 约束。实际还有外部 threadId 覆盖内部 sessionId、输出缺失父 ID、原始事件严格校验及输入失败体差异。上游提供 Resolver 和 AdapterFactory，仍需项目管理这些边界。优先在现有 Web 层接入，避免开放未经工程授权的第二条业务入口。[A/B 原始结果](preflight.md#隔离运行结果)

```text
WebFlux → 可信主体、限额、标准字段和兼容入口校验
        → Time/Task Policy、App followup、作用域化 Run/Resume
        → 原生 RunAgentInput → AguiAgentAdapter
        → 原生 AguiEvent + 合法的项目 CUSTOM
        → 安全投影及已知 1.0 差异处理
        → 授权运行账本与 SSE
```

1. **输入与身份。** 原生 DTO 是运行请求的应用输入。无法由 2.0.5 表示的 `protocolVersion`、`parentRunId` 以小型边界字段保留。将外部 threadId 与内部 session key 分离。服务端从可信主体派生 tenant/user/thread 组合键，使用单射编码或不可猜测映射，确保事件和 HTTP 返回仍用外部 threadId。RuntimeContext 中保留独立的业务 RunScope。用已实测的 Adapter 上下文扩展点保持内部 sessionId，避免用可信映射改写外部事件 ID。应用安全对客户端系统/开发者消息、伪造工具结果、状态、context、forwardedProps、前端工具名施加白名单或拒绝。旧端缺版本行为按锁定规范测试。
2. **事件出口。** 优先调用原生编码器；以窄的输出投影处理额外根字段、合法版本和父 Run ID，以及必要的取消 outcome。上游的 RUN_STARTED.input 可选，默认在公共出口省略，或单独用脱敏后且符合 Schema 的输入投影。严格校验每类已输出帧，内部 tenant/session、认证字段、原始工具结果和审批内部参数不进入出口。标准文字、消息 ID、toolCallId、适用父关联、时间戳、interrupt id/schema 和合法 outcome 在已验证范围内保留。错误以白名单 code/message 输出，日志采用脱敏摘要。桥接不是重新生成标准事件：透传上游已符合规范的帧，每项额外变换必须对应固定 Schema 或数据保护断言。若现有 Vue 依赖标准帧上的非标准 ID，只允许从已验证的当前订阅恢复作用域。
3. **工具结果与富事件。** 使用 native TOOL_CALL_*。按运行与 call ID 关联获授权的 Observation/Result 摘要，用安全投影替换同一个外发 TOOL_CALL_RESULT 内容，保留合法官方字段和唯一性。若上游输出早于可用摘要，验证关联缓冲或安全回退，禁止重复发送 Custom 工具结果。参数完整性和运行发布采用 §10.1 的真实源 ModelCallEndEvent 与最终工具对象校验，随后按 call ID 安全释放。Surface create/update 和 App create 使用 native CUSTOM。RF-02 先使用旧 wire 名 `ui.surface.create`、`ui.surface.update`、`mcp.app.create` 对接已有 Vue。对应目标名 `ac.rich-ui.surface.create`、`ac.rich-ui.surface.update`、`ac.mcp-apps.create` 纳入兼容记录，RF-03 再迁默认名。一次业务动作只有一个事件。未实现 remove 不宣告。
4. **运行与恢复。** 只有一套作用域注册表拥有启动、重放、取消、超时和终态。以认证租户/用户、外部 thread/runId、请求指纹、递增序号和已接受的会话父链为边界，保留现有重放窗口、拒绝冲突请求和过期/不匹配游标。采用 `RUN_FINISHED.outcome.type=cancelled`，错误时单一 RUN_ERROR，HITL 以 interrupt outcome 收尾。取消依已建立的作用域 ID 找到真正的订阅，并确认资源释放。取消、故障、超时、中断及 HTTP 客户端断开按 §10.4 各自语义和已授权重放处理。RF-04 验证独立执行、跨进程持久恢复和生产部署。
5. **HITL。** 上游 `AguiRequestProcessor` 的 resume 跟踪与注入可复用，但默认协调器直接按传入 threadId 分桶，不允许跨主体共享。默认协调器为包内类，优先采用隔离探针已经通过的 scoped pending：以原生 `AguiEvent.Interrupt` 入账，消费后通过 `AguiAgentAdapter.RUNTIME_CONTEXT_RESUME_INTERRUPTS_KEY` 注入 Adapter。批次 A 将这个能力移植到真实作用域、清理和竞争验证。外部 resume ID、已暂停 Run 的父关系、响应 Schema、主体、工具和一次性消费同时验证；审批内部信息留在服务端，错误或竞争请求不消费合法中断。隔离、原子性和业务 hook 均有证据后才能选择实现。
6. **业务直出。** 活动缺参澄清、资金流已授权事实与真实模型受控解读是应用输出，使用标准文本事件。其主动发的开始、分片、结束与 Adapter 生成事件共享同一顺序/终态约束。保留原有事实、模型选择白名单、后续记忆规则和时限，避免对同一 Run 重复宣告状态。

## 2. 当前协议类审查

| 当前类 | 当前职责与问题 | 原生替代及处理建议 | 业务、安全与生命周期验收 |
|---|---|---|---|
| `AgUiRunAgentInput` | 项目 record 带社区 SDK 字段、父 Run 和可信 props 摘取。Runtime 再重建 native DTO。 | 删除重复 record，使用 native `RunAgentInput`。保留版本/父链及服务端 `RunScope` 的窄边界数据和可信属性策略。 | 保持 App followup、活动目标和用户历史。P01～P03/P07/P10 复核多模态、旧端、父链与非可信字段。 |
| `AgUiRunInputDecoder` | 手写长度、数组与角色/type 检查，当前消息内容以字符串为主，接收部分可伪造角色。 | 精简为有界请求安全校验、规范字段映射和官方独立验证，交由原生请求反序列化。 | 保留大小/数量约束、认证和业务授权，复核 malformed 情况不创建运行账本或工具副作用。P02/P03/P10。 |
| `AgUiEventEncoder` | 手写社区 Event 到 JSON 投影，编码与协议都在维护。 | 删除全量 Encoder；复用原生 `AguiEventEncoder`。仅边界验证修复已验证的 1.0 差异以及脱敏。 | 保持 SSE 头、帧和相邻顺序，序号属于传输；P01/P04～P06/P11 与回放断言。 |
| `AgUiEventTranslator` | 从项目事件再建社区事件，单 assistant ID，自建消息/工具开闭、去重与终态、审批和状态细节。把取消组合成成功。 | 删除全量 Translator；保留终态幂等、工具及富事件发布/关联等必要逻辑，归入 native event 生命周期和业务发布边界。 | P04～P07、R05/R11/R12。多消息、取消、重复、Surface 顺序和旧端均需过。 |
| `AgentScopeAgUiEventMapper` | native→通用项目事件，丢多消息 ID、State/Reasoning、native Tool Result及中断细节；同时承担部分文本/字段裁切。 | 删除全量 Mapper，拆出窄的安全投影和合法扩展发布。上游已有标准事件直接保留合法结构。 | P04/P05/P07～P11。保留脱敏/预算，合法原生 Result/Interrupt 不因薄化丢关联。 |
| `AgentScopeAgUiRuntime` | 持有 Adapter、RunPolicy、订阅与取消；派生上下文和 MCP guard，负责缺参澄清、App 受控 followup。 | 保留业务顺序及运行编排，移除 DTO 来回转换及旧桥接；订阅取消与 Controller/Store 使用同一作用域的 Run。 | 验证 RF-01 005/006 的后端拦截、可信上下文和模型贡献。P06/P07/P10，ACT/FI/APP 累计用例。 |
| `RichRuntimeEvent` | 跨 Runtime 事件接口，也是 Surface/App 业务发布的承载类型。 | 删除协议主链中的通用接口用途。确有业务订阅调用者则只保留对应域事件，边界封装一次 native CUSTOM。 | P09、R05/R06、FW-004。保证同一 Run 有且只有一次扩展事件，重复抑制按业务 ID/revision。 |
| `StandardRuntimeEvent` | 字符串类型与 Map 的自研标准事件封套。 | 删除，业务澄清等改用 typed native 生命周期/文本构造。 | P04/P06/P07，验明标准字段和终态，澄清无多 Run 或模型额外调用。 |
| `AgUiController` | `POST /api/agent`、capabilities、DELETE；解析主体、登记运行、启动与合并 SSE、超时和取消。 | 保留并精简到 Web、身份、注册/撤销和 SSE 传输；使用原生请求和输出。capabilities 有实际测试才声明。 | P01/P02/P06/P08/P10/R12。可观察行为、兼容入口、身份和旧端需保留。 |
| `AgUiEventStream` | 按 scope 与请求指纹登记；有限 replay 窗口、序号、TTL/容量、游标、编码，委托旧 Translator。 | 保留运行投递及重放职责，存储已通过安全/协议校验的 native 帧及游标，移除旧 Transformer。 | P06/P10/REPLAY-BASELINE。鉴权、同 Run 幂等、诚实终态、无跨主体帧或重放副作用。 |

相关的 `AgUiRunHandler`、`AgentScopeRuntimeContexts`、`AgUiRunStateStore`、`RuntimeEventSink` 及 Spring 装配跟随主链接口调整。ResultStore、Presentation 和 App Host 继续保持现有领域边界。删除社区 Java artifact 前扫描全仓引用，证明该 artifact 没有其它正常调用入口。

## 3. 协议冻结原则

| 范围 | 支持要求 |
|---|---|
| 标准必需 | HTTP POST/SSE、规范请求及版本协商、Run/文本/多消息、后端工具、合法事件顺序和唯一终态、错误/取消，适用的 parentRunId/parentMessageId。已支持字段不可在转发中丢失。 |
| 项目强制 | 实际 HITL/Resume、旧端兼容、当前 State Snapshot、应用安全隔离、四模块、富 UI/MCP Apps CUSTOM 和基线重放。 |
| 可选或条件式 | State Delta、Step、Reasoning、Activity、Subagents、MESSAGES_SNAPSHOT、前端工具、协议内媒体类型、Protobuf、编辑审批参数和 remove 按原规范核实。只声明实测支持。已发事件遵守规范，固定 Schema 校验与真实客户端行为都要通过。 |
| 后续阶段 | RF-03 全面切换官方 TS Client 和默认扩展命名。RF-04 持久化、完整断线独立执行、恢复及冷 Docker 验收。当前不引入 AgentScope 或 Web 栈升级。 |

原生负责请求/事件类型、模型与工具转换、常见事件编码。项目补齐身份、跨主体会话键、应用授权、Observation 投影、有限重放和标准缺口的边界表示。对 P01～P11 一边记录固定 Schema 形状，一边验证行为规范。遇到规范与上游差异，以冻结版本的官方行为和结构为准。必须达成的语义有缺口即标阻塞。[固定版本和差异](protocol-target.md)

## 4. 三个内部实施批次

| 批次 | 实施任务与可能涉及文件 | 退出条件与失败处理 | 禁止边界 |
|---|---|---|---|
| **RF-02A** 原生能力与互操作 | 从预检 A/B 夹具扩展，固定 schema/NPM/Maven 版本。独立验证 B 路径主体隔离与真实 HITL 恢复、父链、规范投影、工具参数增量/并行与失败、State 域和显式取消。隔离验证工程、ADR、支持矩阵、独立 HttpAgent 脚本、具名清单。 | 现有栈内可重现。A/B 决策与已知补丁逐项对应证据。关键 B 路径有合法 Schema、有效恢复与无越权的正反例，清单经独立审查冻结。关键能力仍缺，保留旧类、记录阻塞和最小方案，提交给用户决定。 | 先验证后删类。保持生产代码和冻结规范，保持四模块依赖、AgentScope 与当前 Web 栈。 |
| **RF-02B** 协议层原生化 | 在已存在并复核的 `refactor/rf-02` 开发工作区 调整 `agent-ui-core` 的 `agui/protocol`、`agui/web/{api,stream,spi,config}`、`runtime/agentscope` 及 `richui/core/event` 相关调用点。迁移 App/Surface 入口发原生事件，更新必要模块 POM 和测试接入。`agent-server` 仅调整必要运行装配。 | 无旧全量链路，原生及投影的 P01～P11 自测通过，RF-01 累计确定性回归和旧 Vue 端核心交互通过。失败保留原输入原断言，定位框架/投影/业务层，修复相应变更后重跑。 | 保留生产业务规则、身份/配额/预算、RF-01 原问句与次数。禁止提前迁前端 SDK 或改变 App 协议/根架构。 |
| **RF-02C** 标准互操作与累计回归 | 锁定候选，候选外保存官方 HttpAgent 测试和脱敏证据。构建四模块与 App，执行原 R01～R12、RF-01 51 条和 5 组、原真实场次、官方 Client 独立入口及安全负例。涉及 Maven/TS 测试、验收工作树及归档，业务断言沿用。 | 开发仅在全部自测具名结果可追溯时交接候选。独立验收针对精确 SHA 判 A01～A08，全部 PASS 才可允许 RF-03。任何功能/安全/强制缺失按冻结规则 FAIL 或 BLOCKED，保留失败证据；修复继续既有 RF-02 分支。 | 独立验收 worktree 保持干净。保持场次、精确候选、原 gate 和敏感证据隔离。禁止启动 RF-03/RF-04 或擅自合并/推送。 |

## 5. RF-01 累计回归与测试迁移

| 能力和缺陷 | 可原样运行的业务断言 | 允许调整的测试接入 |
|---|---|---|
| ResultStore、Observation、合法 resultRef（007） | `InMemoryResultStoreTest`、`DefaultObservationBuilderTest`、`SensitiveTextSanitizerTest`、TTL、配额、Result API 200/403、原固定引用全链。 | `RichResultContractTest` 将测试 sink 改接 native 并并列检查 raw/投影 SSE，引用字节、预算和拒绝断言保留。 |
| `ui_render` / `ui_update`、Surface、十类 Renderer（001/004/007） | `PresentationValidatorTest`、`PhaseTwoPresentationTest`、实际浏览器 `surface-order.spec.ts`、十类 Renderer、下钻与原非法/重复视图负例。 | `AgUiGoldenTraceTest` 和 `AgUiEventSequenceTest` 改采实际 native stream，保留顺序、数量、关联。协议更正字段由固定官方测试证明，旧端行为复核。 |
| MCP Apps Host 和沙箱（006） | `McpAppServiceTest`、`McpAppsLiveTest`、`SelectedTransactionSampleTest`、`sandbox.spec.ts`、`live.spec.ts`，A→B→A、迟到/未同步、Graph/关闭/过期、分页、一次性授权、三场对账。 | Host 发布测试改用 native CUSTOM 检查唯一性。`AgentScopeContextDeliveryTest` 改订阅新事件入口，事实/模型选择与无非授权输出断言完整保留。 |
| AgentScopeRunPolicy、MCP 前置检查、活动时间/人员/任务（003/005） | `ActivityTimeGuardTest`、原 ACT 与 FI，包括 FI-10/FI-11 的实际零转发和原旧失败对照。 | 注入和记录组件可接新 RuntimeContext 与 native 事件，业务 ledger 仍独立于 SSE 建议。 |
| 正常真实模型与 SAA 清理（002） | `runtime-e2e.test.ts`、`phase-two-live.test.ts` 的原 8 个真实 SDK 用例、现行入口和问句检查、Q01/Q07～Q12 原三场与 Q10～Q12 九份对账。 | 用自动化准备冻结模型、问句、动态 UTC 真值、原次数。官方 HttpAgent 烟雾独立执行，原脚本保留。 |
| 入站协议、作用域、回放、取消和 HITL | `AgUiControllerLifecycleTest`、`AgUiEventStreamTest`、`AgentScopeIsolationContractTest` 的已有可观察行为；增补 RF-02 P02/P06/P07/P10。 | `AgUiRunInputDecoderTest` 等切到原生输入和独立 Schema。`AgentScopeAgUiEventMapperTest` 移至最小出口投影和真实 Adapter 的集成断言，覆盖原安全要求。 |

验收清单将 A01～A08、P01～P11 及 R01～R12 编为独立条目，导入 RF-01 v1.2 §10.2 原 51 条和 §10.3 五组的输入、次数、预期和证据。复用允许的真实场次，统一登记共享证据。保留旧失败、环境缺口和原受验候选 PASS 的基线证据。生产代码准备阶段无需重复跑真实模型，候选验收必须执行。[清单草案](check-manifest-draft.json) · [RF-01 冻结矩阵](../RF-01/round-07/development/frozen-acceptance-matrix.md)


## 6. 执行路径交接与终态

| 路径 | 权威输入与执行 | 事件及终态规则 | 必须取得的证据 |
|---|---|---|---|
| 普通执行 | Controller 校验请求后由 `AgentScopeAgUiRunHandler` 调度，按 `AgentScopeRunPolicy.prepare` 产生 scope 和 guard；隔离后的 runtimeSessionId 注入原生 Adapter。 | 使用真实 Adapter 事件；不合并消息。时间戳、消息/工具/父级 ID 和实际 outcome 保持原值，只有权威来源时补缺省字段。已打开的消息/工具按锁定规范关闭，处理完成、错误、审批、取消互斥。 | `PATH-NATIVE-AGENT`、P01/P04/P05/P06/P07；原生事件与安全线帧按 ID/顺序对照。 |
| 确定性澄清 | 已知缺参在调用 Adapter 前生成澄清。模型提出不合法工具参数时，`AgentScopeMcpTool` 在实际 MCP 转发前调用 guard，应用接管回答。仍允许合法多轮补参与授权下钻。 | 应用实际产生的澄清用原生文本 start/content/end 和真实正常终态发布。若 Adapter 已发 RUN_STARTED，只接管消息及终态一次；避免早泄露无依据文本。对已发工具开闭按规范收束；框架失败、外部取消不能被业务澄清改为成功。 | `PATH-CLARIFICATION`、原 A/D 和 ACT-M、FI-01～12，特别是 FI-10/11 的实际独立 MCP 零转发、没有 Surface 及后一合法 Run。 |
| 受控跟随分析 | `McpAppFollowups.prepare` 以服务端已确认的选择代次、Graph 快照、结果引用、App 实例、主体和 thread 消费或恢复授权；`SelectedTransactionSample` 提供逐笔及分币种/方向 BigDecimal 真值。维持每次受控 Agent、空工具与隔离记忆；只有当次合法采样及当前问句进入模型。 | 现有唯一事实消息只采用已验证的模型选择（DIRECTIONS/SCOPE/ROWS）解读；模型自由文本、原始工具结果与未授权样本不外发。发布确定性事实并追加经核验的模型解读；模型失败仍结清已打开消息，发布可识别错误，取消使用 cancelled outcome。后续从现行 Host 授权重新校验后恢复事实范围，不采用客户端回传历史作为事实依据。 | `PATH-CONTROLLED-FOLLOWUP`、APP-Q10～12 原 3 场九回答独立对账、选择代次与 Graph 拒绝证据、原 deadline/取消用例。 |

三条路径共享作用域账本、标准原生事件类型、出口脱敏/校验和 SSE。应用在确实产生澄清或事实时构造标准文本事件；普通路径的真实 Adapter 证据独立执行，不能用手写 trace 证明原生能力。

## 7. 类处理清单补全及调用点

| 类或机制 | 当前调用方与职责 | 拟用 API／处置 | 安全、RF-01 影响、迁移测试与前置条件 |
|---|---|---|---|
| `RuntimeEventSink` | Runtime 及 `McpAppResultPublisher` 通过 sink 发布，stream/store 接收。`DefaultPresentationService` 管校验和状态，不直接发布该 Adapter Surface 事件。 | 保留最小发布边界。通用富交互域调用可继续传领域 payload；AgentScope 接入处用 native `AguiEvent.Custom`，避免富 UI 域反向依赖 Web。 | 保留 RunScope、SSE 无重复、合法 revision。P09、FW-R05-001/FW-R06-R08。须验证实际独立域依赖。 |
| `CustomRuntimeEvent` | `AgentScopeAgUiEventMapper` 封装普通业务 CUSTOM，`McpAppResultPublisher` 直接走 sink；旧 Translator 编码。 | 移除协议封套；具名领域扩展映射到 native Custom 一次。 | 保持已知 payload 与未知扩展忽略。P09/SDK-B/APP-Q01；无业务事件复制。 |
| `SurfaceCreated` / `SurfaceUpdated` | `AgentScopeUiRenderTool`、`AgentScopeUiUpdateTool` 在 PresentationService 校验及写入成功后发内部 UI 事件，旧 Mapper 建 Surface 封套，Translator 消费。 | 可保留领域通知；删除旧标准中间接口依赖。移到边界封装 native Custom。 | ResultStore/Render/Update 校验成功后才发，保留唯一组件、surfaceId/dataRef/revision。FW-R05-001、FW-004、REF-007-SEC。 |
| `AgentScopeRunPolicy` | `AgentScopeAgUiRuntime.executePrepared` 调用；`ActivityTimePolicy` 提供 prepare 和 guard。 | 保留 SPI；置换参数为 native `RunAgentInput` 与独立可信 scope，保留不可由客户端设置的策略产物。 | FI-10/11、ACT-M/H/DOWN、原 guard 测试。不能扩大自然语言解析。 |
| `AgentScopeRunContext` | `AgentScopeRuntimeContexts` 装配，`AgentScopeAgUiRuntime`、`AgentScopeMcpTool` 使用业务 scope、guard、取消／澄清及事件回调。 | 保留 app context，使用 native `RuntimeContext` 键和 native 扩展发布。 | scoped MCP 实际账本、回调关联、运行终态竞争。P06/P10、FI；验证自定义数据不会进启动回显。 |
| `AgentScopeRuntimeContexts` | Runtime 创建并从 MCP 工具调用处读取。负责 scope、事件发布与 guard 传递。 | 精简，复用 `RuntimeContext.builder` 和受控 `buildRuntimeContext`；明确外部 thread 与内部会话组合键。 | 同 thread/runId 跨租户与跨用户；恢复也隔离。P07/P10，`AgentScopeIsolationContractTest`；需先核对 Adapter 不会再次覆盖 key。 |
| `AgentScopeMcpTool` | MCP bridge/Toolkit 注册后由 AgentScope 工具执行；检查参数/guard，处理 MCP 富结果。 | 保留前置验证、解码、结果处理，给标准 Tool Result 提供按作用域+callId 的有界安全投影。 | 真实转发账本验证正确参数和零非法调用；不暴露原始 MCP，UI 与授权 Result API 继续可用。P05/P11、FI、R02/R03。若无法正确关联不外发原始结果。 |
| `McpAppFollowups` | `AgentScopeAgUiRunHandler.execute` 调用，接 `McpAppService` 取得当前授权的事实和模型上下文。 | 保留 Host 校验和受控路径，只适配 native 输入和已验证的父链，禁止直接信任客户端 forwardedProps。 | 旧签发、旧引用、旧追问不因 A→B→A 恢复；未确认、错序、失效均拒绝，分页边界保持。APP-SAMPLE-BOUND、Q10～12；真实模型仍参与。 |
| `AgentScopeAgUiRunHandler` | Controller 通过 `AgUiRunHandler` 调用，路由常规、确定性澄清、受控跟随及取消。 | 精简桥接，接 native DTO＋scope；取消委托同一 Run 注册拥有者。 | 保留异常映射和 App 缺确认处理。三路径、P06、APP-DEADLINE。 |
| `AgUiRunStateStore` | Controller 和 Spring 装配使用；定义注册、重复控制、订阅、游标、取消和已编码帧契约。 | 保留接口；`AgUiEventStream` 与已支持共享后端仅适配安全线帧、生命周期及作用域。 | REPLAY-BASELINE、P06/P10、R12；核对共享模式的现行守卫，不扩展持久化或跨进程恢复。 |

§2 所列调用链为 Controller → decoder → handler → Runtime/Mapper → stream 内 Translator/Encoder，Presentation 与 App 发布也进入同一 stream。旧 Decoder、Encoder、Translator 和 Mapper 没有独立业务入口。先引用扫描并验证调用链，再逐个删减；残留 Java 社区 artifact 只在有实际消费者并证明不能安全替换时保留，禁止恢复完整重复模型。

## 8. RF-02-T01～T08 对照与预计变更

| 原任务 | 适用性及 RF-01 补充 | 预计变更域 / 验收 |
|---|---|---|
| T01 原生接入验证 | 完整适用；加三路径、Host/Guard、作用域化 HITL 与重放。 | 隔离实验、ADR、POM 差异；A01/ARCH-STARTER/PATH-*。 |
| T02 请求原生化 | 解析交还原生，保留限额、版本/父链、Activity 与 App 的可信业务输入。 | `agui/protocol`、Controller、RunHandler/RunPolicy、`ActivityTimePolicy` 和 `McpAppFollowups` 入参；A03/P01～P03/P10。 |
| T03 事件精简 | 删除旧标准全链；澄清及受控跟随用 native typed events、标准无需再构造。 | Mapper、Translator/Encoder、runtime、富事件边界和依赖；A02/P04/P05。 |
| T04 运行生命周期 | 加三路径开闭；已有预算分别覆盖跟随、工具和总 Run；恢复审批带精确父链。 | Runtime、RunStore/Stream、Controller、独立协议测试；A04/P04～P08/R11/R12。 |
| T05 CUSTOM 扩展 | 一条线名称保持旧 Vue；保留 Surface/APP 业务及实际数据访问。 | PresentationService/App 发布边界和必要的 SDK 关联/未知事件兼容；A06/P09、十类 Renderer。 |
| T06 安全授权 | 完整承接 ResultStore、View、活动及选择授权，输入与输出不引入新信任。 | `runtime/agentscope`、`agui/web`、Host/RunPolicy 连接处；A06/A08/P10/P11、FI/APP/REF。 |
| T07 规范和能力声明 | 锁定 AG-UI 1.0 源码、Schema、实际支持；未验证可选能力按规范说明。 | protocol-target、现有 capabilities 的可验证字段、运行/部署说明；A03/A07/P08。 |
| T08 官方客户端 | 隔离 HttpAgent 独立实际连接；真实模型烟雾与原 RF-01 冻结回归仍须执行。 | 独立 `tests/ag-ui-interop/`（若审批允许）、保留现有浏览器和 SDK 场次；A05/A08/R01～R12。 |

`agent-ui-core` 承担主要 Java 接入变更，`agent-server` 仅必要装配和策略入参适配；`mcp-contract` 及 `mcp-server` 的模型、工具业务、数据集和端点保持。Maven POM 仅拟调整确实被替换的旧协议依赖，不升级。前端只在实测有必要时修改 `packages/agent-ui` 的消息/Surface 关联、取消和线协议兼容，保留 Vue、Renderer、App Host/Bridge/沙箱，官方 Client 保持独立测试依赖。 

`SelectedTransactionSample` 与活动时间策略是业务能力，Graph 选择、一次性授权、结果保护与 scope 生命周期是公共机制，Adapter 输入和原生事件是集成能力。现轮保留业务逻辑位置，最小调整调用接口。将来可把资金流样本解释与 Activity policy 注册到业务应用层，通过现有 SPI 和 Host 的授权快照接入，另列 BUS-01 评估。开放推理、复杂意图、业务插件迁移和通用规则引擎不在本轮。

## 9. 开工确认与执行顺序

- 当前 `refactor/rf-02` 已在用户原工程。基线/上门禁是 `421220c276f1a04c9307533bf5101b47977462aa`，文档治理/当前 HEAD 是 `9a6a2d7ac09b1d634a0c8352339e70369633a83d`。结项远端归档 SHA 另见预检。正式开工时重查 HEAD 并登记真实 `implementationStartSha`；本次不新建分支或工作树。未来独立验收按规定使用隔离、精确候选，正式开发工作区沿用用户已确认安排。
- 累计构建顺序为 `pnpm install --frozen-lockfile` → `mvn clean` → `pnpm build:apps` → `mvn test` → `mvn package` → `pnpm --filter @ac/agent-ui test` → `pnpm --filter ai-mcp-platform-frontend typecheck` → `pnpm --filter ai-mcp-platform-frontend build` → `pnpm test:mcp-apps-browser`。重新 clean 必须重跑 App 构建。保存命令退出码、测试统计、版本、JAR 资源和浏览器证据。
- 当前提交独立方案审查的材料为五份草案。待用户批准生产文件范围、B 路线、兼容策略及冻结清单。任何关键依赖升级、原协议目标变动、强制回归次数/范围变化、额外前端重构、事件名迁移、大规模业务拆分、BUS-01 和超现有模型数据授权须另获批准。源码只在进入批准批次后变更。
- 若 B 的工程态恢复、已复现的参数顺序或标准必要字段无法在现有依赖上实现，先冻结失败输入、源码调用点和 raw trace，提交最小可选修复及回归影响；在批准前不进入 RF-02B。独立验收 A01～A08 必须针对实际候选，通过后仍需用户授权才可进入 RF-03。

[协议目标](protocol-target.md) · [RF-01 累计回归](rf-01-cumulative-regression.md) · [具名草案](check-manifest-draft.json)

## 10. 第一次定向修订

### 10.1 工具参数完成与对外发布（R1）

AgentScope 2.0.5 的 `ReActAgent.ModelCallBlockLifecycle.startToolCall` 切换 tool ID 时调用 `flushAllToolCalls`。因此单个原生 END 仍可能早于同 ID 后续分片。真正的模型回复完结来自 `ReActAgent`：模型 `Flux` 完成后进入尾段，刷新块再发同 `replyId` 的 `ModelCallEndEvent`。`AguiAdapterConfig.Builder.addEventEnricher` 注册公开的 `AguiEventEnricher`，Adapter 按源事件次序转换，`AgentEventConverterRegistry` 即使原生输出列表为空也将源事件交给 Enricher。它只需要观察工具及源回复完结，保留其余原生事件。隔离实验拿到 `nativeFrames=0` 的 ModelCallEnd；两工具实际分片都在其之前。该事件是**生成完结**，不携带最终参数，不作执行许可。

同一 AgentScope 执行在累加后形成 `ToolUseBlock`。已进入 acting 的最终对象可在 `MiddlewareBase.onActing(ActingInput.toolCalls())` 读取，`RequireUserConfirmEvent.getToolCalls()` 提供未执行的实际审批对象。补充证据显示两个对象的 `getInput()` 各与完整分片一致，且早于实际工具执行。请求侧 guard、权限和工具调度继续决定是否执行。沿既有链路核对最终参数和实际转发值，SSE 的安全投影不回写工具对象。不在 SSE 订阅里再次调用 Adapter、重放工具或截取副作用来模拟执行。已获审恢复的工具结果由可信父 Run 中的原 call 账本关联。

| 每个 `toolCallId`（限作用域 Run） | 来源与处理 |
|---|---|
| 开始 | 用源 `ToolCallStartEvent.replyId` 和 native START 关联 owner、名称、可证明的 parentMessageId；名称或归属矛盾、重复新代次冲突记为协议错误。原生 START 可及时发一次；同模型回复内上游因交错反复开放同 ID 的 START/END 合并到原 call。 |
| 参数收集 | 只在当前 `replyId` 追加真实源分片，按原到达顺序。原生 END 暂存其合法附加字段，重复 END 无第二次输出。合法零参数调用由最终 `ToolUseBlock` 或已核定无参工具确认。跨片组装后执行类型、大小和敏感字段处理，安全字节发布后再释放唯一 END。 |
| 参数完结 | 同回复 `ModelCallEndEvent` 是完结屏障。能得到完整结构时校验完整文本，按原顺序投影；仅有结构化工具对象、原始片为空、或需核对 LLM 参数与生效参数时，在可信 acting/审批挂点取得该 call 的完整对象再封口。先收到结果只能在界内暂存，不能拿结果或暂停替代完成信号。无可信完结时按受控错误处理，不靠等待时长猜测。 |
| 已封口及结果 | 安全的原生 RESULT 保留原 `messageId` 和 call ID；只有参数已封口且关联的安全结果就绪才发，单次生效。一致重复的内部 END/RESULT 记诊断并去重；冲突结果、无已知 START 的结果（合法可信父 Run 恢复除外）、完结后的迟到片、新一代缺可信重开均判协议失败。锁定规范允许真实重开，只有权威源证明同 ID、同 owner、同 toolName、同 parent 的真实新参数阶段且没有已发布最终结果时才允许追加，当前 ReAct 交错伪重开合并；发布层始终不触发额外执行。 |
| 收束 | 正常成功或暂停前完成已有可发布的调用，已执行的后端工具缺 RESULT 以失败处理，合法审批中的未执行调用无伪造 RESULT。干净停止时关闭已对外打开的项目，只保留可安全发布的前缀，不宣称结果；无法有序关闭时单一 `RUN_ERROR`，它同时终止未闭对象。异常、超时、缺事件、溢出和取消均释放缓冲与订阅，并清理运行态。 |

建议冻结的兼容边界预算为每 call 32 KiB UTF-8 参数、每 call 最多 1024 个分片与至多 1 个暂存结果（脱敏投影最多 16 KiB），每 Run 32 个未收束调用、最多 128 个 call ID 记录、合计 1 MiB 参数和结果预算，各限制取先触发者。按 UTF-8 计并限制记录数量，避免大量短片绕过。实际 acting 批次的并发上限为 32，由调用现有 Toolkit 前按净调用数检查，并保留 AgentScope 对安全/非安全工具的并行和串行策略及现有业务限额，兼容层不建执行队列。采用现有 2 分钟 Run deadline 及更短业务超时，超时用于终止及清理。超限若在工具获准执行前发现则阻断调度，已执行则据独立工具账本记录，失效请求不自动重试。预算用于这一接入边界的候选验证，按真实原 RF-01 业务回归核对影响。无必要变更既有工具配额。

由 Enricher 按源事件顺序协调发布。acting/审批入口只登记完整参数和校验所需的内部信息，待下一个有序的关联源事件释放所需帧。已完成安全投影的模型参数可在完结屏障发布。若现有工具策略依法变换参数，实际生效值单独在授权工具账本核对，外发值仍按安全策略。并行工具的实际完成和原生线级 RESULT 可能顺序不同，正确性按 call ID 与事实核对。

批次 A 用实际官方 HTTP 链复现原参数异常并验证修正源。正式候选每个 P05/P11 分支都须取得“真实 Adapter → 兼容处理 → HTTP/SSE → 官方 HttpAgent”线级与调用账本证据，包括不同完成序、结果先到兼容层、无参、迟到／重复／缺失事件、取消／超时／溢出、跨片 canary。样例的真实后端 parallel 启动与完成日志，以及原独立失败 trace，分别归档。受控注入用于异常对照，原获取及实际执行证据独立保留。[固定工具规范](https://github.com/ag-ui-protocol/ag-ui/blob/96caee88f5e441d4901d626b5d199a3e9de7c667/docs/spec/1.0/events/tool-calls.mdx) · [本轮实时夹具](local-evidence/design-revision-01/revision-http-results.json)

### 10.2 媒体能力与安全入口（R2）

在 HTTP 请求通过现有体积、角色、身份和输入校验后，向原生 DTO/模型映射前逐个检查 `ContentPart`。先按固定 Schema 和现有安全限制校验媒体来源（类型、字段、大小、MIME 与受信任来源策略），再按**这个 Run 的实际 Model、转换器及已验证的来源组合**判断是否支持。基线模型按既有配置选择，当前无经过验证的媒体映射时按纯文本处理。已实证支持的部件原顺序保留，合法但模型不能接收的部件跳过，记录非敏感的部件类别和降级计数，保留所有有效文字顺序。对格式合法但其他 provider 签发、无法解析或过期的 file handle 作为不适用部件处理，保持其不透明，不能转 URL；不获取未经允许的网络媒体。错误已知字段、未知闭合来源枚举、越限或被安全策略拒绝的明确输入，在开始 Run 前走传输错误，保留现有防护。未知可兼容成员按固定处理规范剥离并记录。

跳过后若某条 user 消息没有可用内容，跳过该空部件消息，保留其余有效输入和合法 resume。整次正常对话没有任何有效用户输入时，程序给出标准消息提示需要支持的输入，正常结束，不生成假用户内容或调用业务工具。若是已经授权且已关联的 tool 消息，所有内容部件均须丢弃时用规范允许的空字符串回应，保留原 call ID。正式 P03 观察真实模型入口、原始 HTTP、安全记录与结果；支持项目按实际已实证能力验证，无模型升级。[固定 Run 输入规范](https://github.com/ag-ui-protocol/ag-ui/blob/96caee88f5e441d4901d626b5d199a3e9de7c667/docs/spec/1.0/basic/run-input.mdx)

### 10.3 审批完整集合及原子领取（R3）

- 现有 Run 账本在合法原生 `RUN_FINISHED(outcome.type=interrupt)` 时捕获**全部**原生 Interrupt，按认证 tenant/user、内部 session、外部 thread 及当前暂停 parent Run 存储。完整集记录 interruptId、原 toolCallId、权威响应 Schema、内部生效参数与 checkpoint 关联，校验唯一及可归属，未登记成功不得对外宣告可恢复。线级发布合法公共字段，内部结构和授权数据不出站。服务端按此集合而非客户端历史恢复原模型状态。
- 在开始恢复 Run 前验证认证主体、会话、最近有效父 Run、请求内 parentRunId 若提供则必须一致、不同新 runId、消息/安全状态连续、TTL、**完整且无重复的相同 ID 集合**、单项 status 和 payload。协议允许 producer 对未知条目告警跳过，工程对有副作用的审批启用既有更严格的整份拒绝策略。缺项、额外、重复、错主体／父 Run／ID、坏 Schema 或无有效决策均拒绝整个请求，维持合法开放集合且零实际业务执行。批准和拒绝使用 `resolved` 与符合 Schema 的 `approved:true/false`；`cancelled` 表示明确放弃，传给 native 的是原 call 的安全否决，无业务执行和重复触发。编辑参数仅在已经批准且声明支持时验证并实际执行。
- 服务端写入 UTC `expiresAt=min(上游有效期限, 暂停后5分钟, 现有保留期限)`；无上游期限使用其余两项。时钟 `now>=expiresAt` 后不能 `resolved`，仍可按完整集合显式 `cancelled` 清理原中断；这只撤销待执行动作。保留有界过期标记及取消所需的原始 checkpoint 至现有 `ac.ag-ui.retention`（默认30m）范围。归档清理须绑定内部会话和原调用，只丢失待审批安全数据。若无法证明框架待审批状态已清除，拒绝对该旧会话的模型续跑直至授权清理，续用新线程不继承许可。
- 复用同一作用域 Run 账本的原子更新。在同一临界区基于待审批版本及生命周期，**同时**检查未被领取、父链、截止、ID 冲突、注册容量，将 `OPEN → CLAIMED(resumeRunId)` 与注册在途恢复关联一次完成。注册失败不消费。退栈后向唯一获准的 Native Adapter 注入完整 `RUNTIME_CONTEXT_RESUME_INTERRUPTS_KEY`，接入层只订阅一次。相同指纹的同 runId 可重放已有 SSE，不能执行。竞争的新 runId 和重复使用旧许可拒绝。已领取但尚未开始且能证明无订阅、无工具分派时可在原临界区回滚，其他已开始、超时、取消、异常或副作用未知时闭锁为已尝试/已消费；依据实际受信任 checkpoint 决定是否需要新的审批，自动重试不能复活原许可。
- 副作用用实际工具入口计数和独立业务账本判断，含 AgentScope 原始 toolCallId、调用 ID/结果及外部 MCP 查询账本，检查拒绝与超时是否确实未执行。业务动作已发起后不可承诺回滚，受控分支禁止危险盲重试。只对单进程、共享同一作用域账本的内存执行环境划定这条消费保证；RF-04 承接跨进程故障、持久化及分布式语义。

P07/R11 应以实际 HTTP、官方 Client 原生恢复和双工具 ASK 的真实执行为证据：完整集合成功、部分及额外/重复拒绝、绑定负例、TTL 前/到达/之后、过期放弃、两个不同 resume Run 并发、同指纹重放与无副作用取消。保留所有原场次，新增的是同具名检查的确定性分支。[固定审批恢复规范](https://github.com/ag-ui-protocol/ag-ui/blob/96caee88f5e441d4901d626b5d199a3e9de7c667/docs/spec/1.0/basic/patterns/interrupt-resume.mdx)

### 10.4 权威共享 State 与终态（R4）

**Snapshot 来源。** 基线 `AgUiEventTranslator.started` 在显式非 null 入参 state 时发布 Snapshot，Vue 请求发送 `{}`，SDK 也有可配置初态。2.0.5 `buildRuntimeContext` 将入参写入 `agui.state` 供访问，来源仍是外部。出现 `emitStateEvents` 选项和 native Converter 并未使 A/B 测试出站发 Snapshot，源码未找到当前 ReAct 输出的状态事件生产点。配置的 `InMemoryAgentStateStore` 及 ReActAgent scope 的真实作用是会话记忆和工具 checkpoint；本阶段不将内部 Agent 快照、提示词、ResultStore、Surface 数据或身份暴露在事件中。

三条路径用同一个**已接受的应用共享初态**作为权威。HTTP 边界将合法的显式 JSON state 按请求体限额和现有具体安全规则作有界深拷贝、脱敏及去除保留的权限/会话/内部数据字段，以可信作用域和 Run 注册固化，不保存客户端身份声明。下游只读同一份值，AgentScope 业务 guard 从可信服务端上下文独立取权。批准恢复继续使用相同已接受的快照及当前 checkpoint，并以同主体的安全 state 投影验证连续性。显式 `{}` 发空对象 Snapshot，字段缺省语义为空对象且保持原不发事件，JSON null 按固定 RunInput Schema 拒绝。锁定的 `State` 支持非对象 JSON。对数组/标量保留安全投影的外部值，不强转到原生 Map，也不写成内部 AgentState。对象用原生 `AguiStateConverter.createSnapshot`；非对象如 API 无法表示，只在既有线级投影输出同一标准 Snapshot 的任意 JSON `snapshot`，并做严格结构和内容对账。

在唯一 RUN_STARTED 之后、首个普通业务消息之前发一次，三条路径遵循同一规则。已通过本地 WebFlux 夹具实测 runtime context 的投影状态、线上 Snapshot 与独立 HttpAgent 的实际状态一致，权限 canary 未透出。当前无应用状态变更源，保留 `stateDelta=false`。未来声明 Delta 时必须有同一安全状态的版本基准和实际变更，逐项验证 RFC 6902 应用结果及真实值，未达条件不发布。P04 同时核对真实 timestamp、原 messageId、工具结果 messageId 和权威 parentMessageId，有依据则原样传递，合法省略也保持。

| 终止原因 | 服务器事件／行为 | 旧 Vue 最小兼容 |
|---|---|---|
| 正常完成或程序澄清 | 完成合法打开的对象后单一 `RUN_FINISHED`（success 或缺省）。 | 正常结束、保留全部已发布正文或 Surface。 |
| 显式停止成功 | 已授权 DELETE 在同一运行账本原子取得停止意图后停止订阅，能干净关闭时单一 `RUN_FINISHED.outcome={type:"cancelled"}`，无结果/中断；关闭无法完成则单一 RUN_ERROR。终态已被成功或失败抢占时返回实际已关闭状态，不能第二次结算。 | `packages/agent-ui/src/core/types.ts` 识别 cancelled outcome 和运行状态，`core/reducer.ts` 收束已有流但保留文本/Surface，`frontend/src/App.vue` 区分取消、成功、等待和失败。老 Vue 真实接收合法终态作为状态依据。 |
| 异常或现有运行超时 | 单一 `RUN_ERROR`（如 RUN_TIMEOUT），不附额外 RUN_FINISHED。工具业务错误可由实际结果体现并且 Run 按实际结局结束。 | 错误或超时通过已有错误路径，不伪装完成或取消。 |
| 人工审批中断 | 闭合当前消息/工具参数，一次 `RUN_FINISHED.outcome.type=interrupt`，等待新 Run 完整恢复。 | 保留现有人工审批反馈。 |
| SSE 断连／客户端 Abort | 客户端只知道流截断。服务端据现有单进程取消/保留策略实际停止执行时真实记账，可按现有已授权游标重放；仅丢连接无终态时保持未知。 | `core/stream.ts` 或 `App.vue` 的最小接收终态检测只在收到真实 SSE 后标记取消，没有终态的断流显示连接中断／可重连，不合成标准事件、不自动重启工具。 |

每个 Run 的最终结算、清理和脱敏帧顺序由同一账本拥有；CAS 决定显式取消与完成、审批和错误的赢家，检查所有打开对象及订阅／工具资源。协议允许晚到失败特例，本项目不发成功后再主动补发第二终态；在确认无法有序关闭时直接用标准失败。删除旧 Vue 的固定或推测性成功映射，变更限协议类型、reducer、必要的流接收检查和现有显示分支。已有 Runner 渲染逻辑、UI 架构和真实模型场次沿用。[固定运行生命周期](https://github.com/ag-ui-protocol/ag-ui/blob/96caee88f5e441d4901d626b5d199a3e9de7c667/docs/spec/1.0/events/lifecycle.mdx) · [本轮共享 State 实录](local-evidence/design-revision-01/revision-http-results.json)

[第一次独立审查](design-review.md) · [定向修订记录](design-revision-01.md)
