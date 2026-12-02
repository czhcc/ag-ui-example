# RF-02 后端 AG-UI 原生化开工准备

**READY_FOR_DESIGN_REVIEW。** RF-01 已准入；第一次独立审查为 REVISE，R1～R4 定向修订和必要隔离验证已完成，提交第二次独立审查。正式生产范围、路线和验收清单待审批。两条 HTTP 接入均有互操作证据，建议选 B。B 的隔离夹具已证明可信中断恢复可行。原生格式差异与交错参数关闭过早，需要在 RF-02A 退出前证明完整兼容策略。

## 基线与治理

| 字段 | 实查 |
|---|---|
| repository / stageId / reviewRound | `czhcc/ag-ui-example` / RF-02 / 后续独立验收第 1 轮。 |
| developmentBranch / 当前工作区 | `refactor/rf-02`。当前检出在用户原工程目录，同一分支没有另一个开发 worktree。 |
| previousGateSha / baselineSha | `421220c276f1a04c9307533bf5101b47977462aa`，commit 对象可达。原始 RF-01 起始 SHA 仍为 `2f0c2816d8834f36e895d6e330c3223337b95d10`。 |
| currentHeadSha / documentationCommitSha（RF-02 同步） | 均为 `9a6a2d7ac09b1d634a0c8352339e70369633a83d`。与上门禁之间仅 1 提交，直系父为 baseline；祖先检查退出 0。 |
| RF-01 结项文档 HEAD | `47107775475be74418ede1f666bccc6e34af720a`。与 RF-02 当前 HEAD 的 Git tree 一致。 |
| 完整阶段差异 | 基线至 HEAD 共 44 个新增的治理与归档文件，路径均为根 `.gitattributes`、`AGENTS.md`、`docs/refactor/` 下归档。没有生产文件、业务测试或构建依赖/锁变化。用精确 baseline Git blob 计量，借同一工作树源码检查调用点。 |
| Git 状态 | 启动时 tracked/暂存区无差异，无进行中的 merge、rebase、cherry-pick、revert 或 bisect。仅旧 RF-02 三份未跟踪草案及 `startup-record.md`。三份草案原字节归档在 `local-evidence/preparation-02/previous-drafts/`，开工历史记录保留。RF-01 历史验收工作树未操作。 |
| implementationStartSha / candidateSha | 均未填写。未来批准后以实际检出的精确实施起点登记。 |

RF-01 第七轮独立门禁原件验证 `stageId=RF-01`、`candidateSha=baselineSha`（指本阶段 RF-02 基线）、`status=PASS`、`gateExitCode=0`、`nextStageAllowed=true`、`nextStageId=RF-02`。A01～A06 全部通过，001～007 关闭，阻塞及未执行强制项均为零。同步提交载入了 RF-01 结项、现行治理及脱敏门禁摘要。本次保留当前工作区并复核阶段原件。[原始阶段基线](../baseline.md) · [RF-01 结项](../RF-01/stage-completion.md) · [公开门禁摘要](../RF-01/round-07/acceptance/gate-summary.json) · [本地门禁原件](../RF-01/round-07/acceptance/local-evidence/gate-result.json)

| 规范或原件 | 版本 / 实测 SHA-256 |
|---|---|
| `AGENTS.md` | v1.1 · `1ecab3275a05d645c2ab56600fb2dcfe3d3986820c61793fdf59bd974ae539b6` |
| 实施任务书 | v1.0 · `9257868dc1c722b6eed7b8b1213a179430b09afe504f468c8945fb29dcd01cec` |
| 独立验收任务书 | v1.0 · `905e98542630e376c01a354b59b1833b637135fc5eeafad7d77751d3ed6b278d` |
| RF-01 第七轮独立验收原件 | `62dd2c4d610a4a30c404284a11346567e0220df85026250e5b20189d94c50ae5` |
| RF-01 第七轮 gate-result | `23c01361319c8333c077d0857b5d309ffb795d155875bff6c208e6e8fcd56cbb` |
| RF-01 冻结矩阵 | v1.2 §10 · `ab872e28ce4fe12b3b748547d5e8729c917c06cf23e1fcab1a237e63200a34ee` |
| RF-01 收尾方案及批准 | v1.2 方案 `e5d984203df08c9e97e1ec3f16fbc072a0fcc5b47438312c4f24f4775969ddf2`；批准记录 `7f0e79e1a1e71141abfda3e215194583394ea76a0d8f0b09d8b62112d7613c5a`。 |

读取了工程规范、基线、原任务书、RF-01 结项/总结/缺陷台账/方案/批准，以及本机第七轮实施交接、专项回归、原失败复验、实际 MCP 账本、资金流对账及门禁记录。所需 RF-01 第七轮本地门禁和本次对照用的核心证据可访问；原始交易、完整模型与诊断 trace 留在受控本地目录。[治理入口](../README.md) · [开发／证据索引](../RF-01/round-07/development/README.md) · [验收／证据索引](../RF-01/round-07/acceptance/README.md) · [专项复验](../RF-01/round-07/acceptance/local-evidence/specialty-review.md)

## RF-01 成果与源码量化基准

实际 Maven reactor 为根聚合及四个后端子模块 `mcp-contract`、`agent-ui-core`、`agent-server`、`mcp-server`。基线依赖树完整解析（命令退出 0）。Agent 侧 AgentScope 2.0.5、WebFlux Boot 3.5.8 的活跃路径中没有 Spring AI Alibaba Runtime。独立 MCP Server 保留 Boot 4.0.8 上的 `spring-ai-starter-mcp-server-webmvc:2.0.1`，属正常 MCP 实现。[依赖解析](local-evidence/preparation-02/baseline-dependency-tree.log) · [协议与依赖目标](protocol-target.md)

| 模块 | Java 生产文件 / 物理行 / 非空行 | Java 测试文件 / 物理行 / 非空行 |
|---|---:|---:|
| mcp-contract | 33 / 958 / 829 | 4 / 151 / 131 |
| agent-ui-core | 95 / 5,507 / 5,006 | 23 / 1,957 / 1,785 |
| agent-server | 7 / 755 / 694 | 2 / 363 / 332 |
| mcp-server | 32 / 948 / 834 | 5 / 270 / 242 |
| 总计 | 167 / 8,168 / 7,363 | 34 / 2,741 / 2,490 |

统计为精确 baseline 的 `src/main/java` 与 `src/test/java` 已跟踪 .java，不含生成物。旧协议及事件桥按 `agui/protocol` 5 个、`richui/core/event` 6 个及 AgentScope Mapper 1 个，共 12 文件/951 物理行。互相重叠的整套模型包括项目 `AgUiRunAgentInput` 与 native `RunAgentInput`；事件中间家族为 `RichRuntimeEvent` 加 4 种实现，其中 1 个标准事件封装、3 个业务封装（CUSTOM、Surface create/update），另有 1 个 sink。SSE 之前标准事件有 **两次语义转换**（native→项目中间层→社区 Java）加 **一次 JSON 编码**；请求另有旧 DTO→native 的重建。该口径用于后续比较。

| 验收能力 | 基线调用链与迁移核查 |
|---|---|
| AgentScope、MCP、富结果、结果授权和限额 | Controller/RunHandler → Runtime/Adapter → `AgentScopeMcpTool` → 富结果处理 → `ResultStore`/Result API → 有界 `DefaultObservationBuilder`。归属、TTL、配额、引用、脱敏分别保留，测试见 `RichResultContractTest`、`InMemoryResultStoreTest`、`ResultApiServiceTest`。 |
| `ui_render`、`ui_update`、十类 Renderer、下钻及 Surface 混排 | `PresentationValidator`/`DefaultPresentationService` → 注册及发布 → SDK reducer/Renderer；真实下钻以授权窗口、城市、图表与 Timeline 账本对照。迁移覆盖早晚及交错顺序、重复/非法 ID 实际直达入口。 |
| MCP Apps Host、沙箱与直接工具 | Host/Bridge 与 `McpAppService` 校验实例、Graph 快照和授权结果、App 只完成直接工具查询。保留唯一 App、资源与跨主体隔离。 |
| 人员及活动任务时间窗、工具守卫、多轮 | 本工程 `ActivityTimePolicy`、`ActivityTimeWindow` 在 `agent-server`，公共 `AgentScopeRunPolicy`、RunContext 和工具 guard 在核心。按实际传输维护挂起的任务和查询授权，使用 FI-10/FI-11、合法补参与下钻。 |
| 选择确认、A→B→A、资金流受控事实 | `McpAppFollowups` 和 `SelectedTransactionSample` 是公共 core 内直接使用业务契约的耦合点；Runtime 内有资金流受控解释。保留实际模型选择、事实就地校验、三场九对账、授权代次及恢复边界。 |
| 异常、超时、取消和正常终态 | `AgUiController` / `AgUiRunStateStore` 与 Runtime 控制执行和取消，`AgUiEventStream` 管有界序列/重放；留现有回归并按 1.0 校验外部语义。 |

缺陷 RF-01-001～007 的具体源码、行为和测试一一对应，并附原 51 条和五组冻结断言：[RF-01 累计回归清单](rf-01-cumulative-regression.md)。

## 隔离运行结果

JDK 21、Maven 3.9.16、Node 24。临时 Java 入口编译后用 Netty 绑定本机随机端口。A 用官方 Starter 自动配置的 `POST /agui/run`，B 用临时 `POST /thin/run` 直接调用原生 Adapter，均通过 Spring Boot 3.5.8 启动。发布 POM 为可选 Web 依赖声明 Boot 4.0.3，3.5.8 的结论仅覆盖本轮 WebFlux 实验。MVC `/agui/run` 和可配 `/agui/run/{agentId}` 经 2.0.5 源码核实，MVC 运行留作可选验证。

基本、错误、字段、状态、旧请求重试及官方 Client 各按夹具运行。HITL 使用实际 ReAct 权限引擎和无副作用的 ASK 工具。原始失败保留在验证目录，最终报告以下列实际结果为准。

| 能力 | 2.0.5 的实际证据 | 对 RF-02 的约束 |
|---|---|---|
| `RunAgentInput` | 两路均接受旧字符串和结构化 text 数组。缺 runId 都返回 400，A 响应为 RAW 和 RUN_FINISHED，B 为 Spring 400。传 `protocolVersion=9.0` 两路仍执行且未在 RUN_STARTED 宣告版本。DTO 有 state/context/tools/forwardedProps/resume，无 protocolVersion、parentRunId。 | 用官方规范独立校验，再交原生 DTO。安全边界保留必要版本和父 Run 字段；正确定义结构化内容和可选媒体的接收/降级。 |
| `AguiAgentAdapter` / 事件类型和编码 | 原生 Encoder 把 native event 变为 JSON/SSE。两路 normal、tools 依次发起 Run、文字、工具和终态；已捕获 CUSTOM、文本、工具和 RUN_ERROR 中的额外 threadId/runId 未通过锁定官方 Schema。官方 Client 有相应去除字段诊断，仍完成。 | 需要范围明确的 1.0 输出投影、脱敏和序列约束。分别检验原生事件、投影后线级帧及 Client 行为。 |
| 多消息及工具 | 在同一 Run 实际产生两个不同 Assistant messageId，两次工具各有 Start/End/Result，工具失败夹具产生可关联的结果，模型抛错时有单个 RUN_ERROR。最初样例未产生参数分片。新增 Adapter 夹具按 A/B/A/B 实际发出四个 ARGS，两个工具各执行一次并返回，但后续两片均出现在各自 END 之后；工具父消息 ID 为空。 | 批次 A 必须增加真实分片、交错、父关联及失败分类探针。保留已有合法 ID，保留或补齐有真实来源的必要关联。项目携带安全的唯一标准工具结果。 |
| `RuntimeContext` / Middleware / CUSTOM | `MiddlewareBase.onReasoning` 实际读到服务端 user/tenant 附加属性、客户端 context 和 Native CUSTOM。B 原 Adapter 把提供的内部 `fixture-scope-*` sessionId 重设为外部 threadId。临时覆盖 `buildRuntimeContext` 后，Middleware 看到已隔离会话，RUN_STARTED 仍保留原外部 threadId。 | 可信主体与会话键由项目生成。Context、state、forwardedProps 和启动事件回显全部经过安全边界。项目扩展使用原生 CUSTOM，只发一次。 |
| State 和可选事件 | state 字段可解析，官方 Client 状态保留初始值。两个简单 ReAct HTTP 流均未发 Snapshot/Delta。单独运行原生 `AguiStateConverter` 和 Encoder，实际生成 Snapshot 和含 add/replace 的 Delta。两个原帧结构校验失败，移除多余根 threadId/runId 后均通过。 | 保留基线可见的 State Snapshot，实际验证来源、顺序和客户端状态运用。Delta、Reasoning、Activity、Step、Subagent、前端工具和媒体等按真实触发决定声明。[本地 State 探针](local-evidence/preparation-02/state-schema.log) |
| Interrupt / Resume | A 对实际审批生成原生 interrupt id、toolCallId 和 responseSchema，暂停前工具为 0。三个隔离线程分别批准、拒绝、取消审批，实际执行次数为 1/0/0，错 ID 与重复均被拒。三例恢复 RUN_STARTED 均缺 parentRunId。B 直连可暂停，同样三例直接恢复均失败。 | 复用原生中断元数据和真实批准机制。补充 B 探针由服务端保存原生 Interrupt，再通过公开 `RUNTIME_CONTEXT_RESUME_INTERRUPTS_KEY` 注入：两个合成主体共享外部 thread/runId，各自暂停；跨主体、错父 Run 和重复请求拒绝；合法批准执行一次，合法拒绝执行零次，两次恢复的输出带原父 Run 并通过严格 Schema。生产仍须验证实际认证、并发、TTL 与完整生命周期。 |
| 取消、异常终态、重放 | 两路慢模型在 SSE 客户端中断后都记录取消。A 与临时 B 均无所探测的显式 DELETE 取消路由；模型错误单次 RUN_ERROR。在同一 request 重发并带 Last-Event-ID 时两路都重新执行，无 SSE id 帧。原生 2.0.5 RunFinishedOutcome 有 success/interrupt，固定 1.0 Schema 还定义 cancelled。 | 保留工程现有取消入口、窗口化重放和运行账本，使用锁定 1.0 的取消语义。终态、清理、并发竞争和可重放窗口须由项目测试。 |
| 官方 `HttpAgent` | 1.0.5 对 A/B 各一次工具会话完成，收到两条可见 Assistant 消息、两个工具结果、CUSTOM 回调和 RUN_FINISHED。 | 互通证据与 Schema 结果同时保留；候选仍需验证实际 Rich UI/App、State、HITL、旧端和授权真实模型。 |

审批的 `ResumeEntry.status` 在固定规范中为 `resolved` 或 `cancelled`。批准和拒绝可用 `resolved` 携带业务 `approved:true/false`。初跑的 `rejected` 枚举被上游拒绝，属于夹具输入错误。最终三分支使用标准枚举。上游处理器在 Resume 时序有用，其作用域、输出字段、错误体及保留策略均需独立核对。直接 Adapter 还默认允许前端工具参与合并，候选应显式设置 `AGENT_ONLY` 或经审查的等价策略。

[本地运行结果](local-evidence/preparation-02/probe-results.json) · [夹具与复现](local-evidence/preparation-02/) · [实施方案](implementation-plan.md)

## 三条执行路径的补充实验和证据强度

| 路径 | 实际执行 | 仍待候选验证 |
|---|---|---|
| 普通 Adapter | A/B 测得真实 Adapter 原生工具、文本、CUSTOM 和终态，独立官方 HttpAgent 各完成一场。原始格式差异另按固定官方 Schema 保留。 | 上游父消息关联、已复现的交错分片关闭顺序、生产安全投影、State 和现行 Vue 行为。 |
| 确定性澄清 | 隔离 WebFlux 入口解析原生请求，零模型调用，构造原生 START/CONTENT/END，窄投影后全部五个线级事件经独立 Schema 及官方 HttpAgent 检查，终态一个。 | RF-01 原业务识别和 FI-10/11 的实际 MCP 零转发、无 Surface、合法补参和下钻。 |
| 受控跟随 | 使用 real ReActAgent/原生 Adapter＋确定性 Model 夹具，实际选择 `SCOPE`。固定合成样本 BigDecimal 计算 3.25，外部只有合法组合事实与选择的解释，原始选择不外发；独立 HttpAgent 收到文本与正常终态，五帧结构均通过。 | 实际 App 授权、原三场真实模型九条可见对账、拒绝/超时/取消及后续恢复。 |

同轮重编译并运行了 Maven classpath、离线 npm、A/B HTTP/SSE、原生 State Converter，均退出 0；这只说明实验完成，表中预期复现的原生差异仍属实验失败能力。补充夹具最初采用 JDK HttpServer，两次连接提前关闭，未观察到有效 SSE；保留日志，切换到项目实际使用的 WebFlux 后两条路径通过。准备阶段未发送真实模型请求、未运行生产候选的完整构建和业务回归。[隔离证据索引](local-evidence/preparation-02/README.md)

## 推荐路线、待验证风险与审批

推荐 B（薄 Controller + 原生 Adapter）。A 能工作，但默认 HTTP 入口没有工程的 RunScope/授权重放/显式取消，且默认按外部 threadId 协调中断，还需替换其安全输出。B 使用同一上游核心 API，并保留一个应用入口和现有治理位置；其裸调用不能完成 Resume；优先使用已实证的原生 RuntimeContext 注入加最小可信 pending。上游处理器的协调器为包内类型且按外部 threadId 分桶，导入 Starter 不能单独完成会话隔离。A/B 证据各自可追溯。

进入 RF-02B 前仍须证明真实工程的作用域化 HITL（包括竞争、过期和清理）、正确父关联、交错分片顺序修正及标准错误/显式取消。缺口不能补齐时记录阻塞并等待决定。关键依赖升级、协议目标变更、门禁或真实场次数变化、扩大生产修改范围、更改 CUSTOM 兼容策略、非必要前端重构、大规模业务迁移、BUS-01 和超出现有授权的模型数据都需要单独批准；本方案未提出降级或减次。三批次及各自退出条件、测试构建顺序见实施方案。

具名验收草案 **101 条**，其中 **98 条强制**（含各级聚合/证据复用），1 条条件、1 条观察、1 条延期范围记录。第一次定向修订在现有清单上细化 14 条子断言，具名分母无变化。分别核对 RF-02 A01～A08、P01～P11、R01～R12、RF-01 51 个具名检查与 5 组补充断言。不存在正式冻结的 RF-02 验收清单或正式候选。本报告只交独立方案审查。[实施方案](implementation-plan.md) · [协议目标](protocol-target.md) · [验收草案](check-manifest-draft.json)

## 第一次定向修订补充核查

基线和当前 HEAD 再次核对为 `421220c276f1a04c9307533bf5101b47977462aa` 与 `9a6a2d7ac09b1d634a0c8352339e70369633a83d`，祖先检查退出 0。原草案五个 SHA-256 与独立报告逐项一致，原字节和校验清单先归档，再改现行草案。原审查报告及已有准备证据保留。读取了原独立复跑的 A/B、原生分片、State、审批及三路径 trace，其代表性原件另存受控目录。[审查原件](design-review.md) · [原草案归档](local-evidence/design-revision-01/round-01-reviewed-drafts/SHA256SUMS) · [复跑索引](local-evidence/design-revision-01/README.md)

| 补充实验 | 实际结果 | 后续正式候选证据 |
|---|---|---|
| 工具参数与执行 | JDK 21 编译隔离 WebFlux 夹具，真实 2.0.5 Adapter → 公共 Enricher → 实际 HTTP/SSE → 官方 HttpAgent。两个原生提前 END 后仍有分片，`ModelCallEndEvent` 到达时原生帧可为零但 Enricher 可观察；它位于四片之后。acting 对象给出两个完整参数；两工具实际并行且 beta 先完成，各执行一次。安全输出的顺序/结构通过。 | 预算、缺失／冲突事件、MCP 授权和数据保护、实际工具回归及取消仍需在候选验证。离线原证据与本轮实时证据分别留存。 |
| 媒体 | 固定 Schema 下，文本夹合法图片被文本模型的前置投影跳过图片，真实 Adapter 内模型收到 `First\|Second`，单一正常终态。结构坏的媒体以及结构合法但受夹具策略拒绝的媒体 HTTP 400、未触发模型。合成 URL 从未获取。 | 候选现有模型已支持的实际组合仍须逐项确认；文件句柄、空余内容和真正安全限制走 P03。 |
| 作用域审批 | Native ASK 产生双中断，应用对完整集合做一次性原子领取。缺项、额外、重复响应拒绝且零执行。通过两个 HTTP 并发恢复，只有一个实际进入原生恢复；其中批准项实际执行 1 次，拒绝项和再次恢复均为 0。 | 实验不包含生产 Run 账本原子登记、时间保留、跨主体的生产鉴权及在途清理，因此 P07/R11 的候选验证仍强制。 |
| Shared State ／旧 Vue | 实际探针在已接受的应用共享状态上生成一次原生 Snapshot，RuntimeContext、线级和 HttpAgent 实际值一致。假权限 canary 被剥除。核实 2.0.5 默认不发此状态以及旧 Vue 把非 interrupt 的 RUN_FINISHED 当作完成。 | 候选须验证三路径、缺省和非对象 state，及真实旧 Vue 的取消/断连/异常/审批显示和清理。 |

本轮三套隔离夹具的编译与脚本均退出 0。各运行使用合成数据和本机回环。正式模型、MCP 业务、旧 Vue 及冻结回归留候选验证。固定官方工具、输入、审批、生命周期和流模式正文已重新取得，文件字节匹配 GitHub 返回的 blob。[隔离实验结果与哈希](local-evidence/design-revision-01/README.md) · [四意见响应](design-revision-01.md)
