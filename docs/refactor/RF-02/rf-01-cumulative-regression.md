# RF-02 累计回归 · RF-01 第七轮冻结矩阵

上阶段正式 PASS 候选及本阶段 `baselineSha`：`421220c276f1a04c9307533bf5101b47977462aa`。以下完整承接 A01～A06、A05 原 51 个具名检查及 5 组补充子断言。来源 SHA-256 为 `ab872e28ce4fe12b3b748547d5e8729c917c06cf23e1fcab1a237e63200a34ee`。文末引用矩阵仅调整此处的相对链接。RF-02 候选必须复跑；RF-01 的 PASS 只用于比对。

[正式冻结矩阵原件](../RF-01/round-07/development/frozen-acceptance-matrix.md) · [正式门禁摘要](../RF-01/round-07/acceptance/gate-summary.json) · [原始失败复验索引](../RF-01/round-07/acceptance/local-evidence/original-failure-retest.md) · [RF-02 具名清单草案](check-manifest-draft.json)

## 缺陷到源码、测试和证据的对应表

| 缺陷 | 基线源码与契约 | 候选必须保留的具体回归 |
|---|---|---|
| RF-01-001 | `AgentScopeMcpTool` → `AgentScopeRunContext` 原自定义事件 → `DefaultPresentationService` → SSE。更新在同一 Run、同一 surfaceId 上只发生一次。 | `SDK-15.7`、`FW-R05-001`，原树样例及浏览器复现；保留数据引用变化、Tree 内容、revision 2、create→工具→update 顺序。 |
| RF-01-002 | 工程启动配置、SDK 现行测试问句第 15 节与四模块依赖；移除 SAA Runtime/AgentFactory 活跃引用。 | `FW-002`、A01/A02/A06，原 SDK 读取、Compose 配置和现行文档扫描，历史原件及哈希保留。 |
| RF-01-003 | MCP `ActivityService` 从同一时间范围计算统计/列表，边界含首尾。 | `FW-R09-003`、ACT-C/H/S，先实际 MCP 独立查询，两端点、同端点及空窗，对统计、列表和 UI 同窗对账；保留原固定证据。 |
| RF-01-004 | SDK reducer 消息初始化及 Surface 关联；早到富事件不能被首条正文覆盖。 | `FW-004`，原 Edge `surface-order.spec.ts` 和 reducer 断言，早到/晚到/多 Surface，确保一份可见实例并验证正确顺序。 |
| RF-01-005 | `ActivityTimePolicy/ActivityTimeWindow` → `AgentScopeRunPolicy` → RuntimeContext Guard → `AgentScopeMcpTool` 转发前校验。 | `ACT-A/B/C/D/H/S/M/DOWN/COMPAT`、`FI-01～12`。保留第六轮失败候选对照，FI-10 旧 1/0/1、新 1/0/0，FI-11 旧 1、新 0，必须以实际 MCP ledger 证明。 |
| RF-01-006 | `McpAppService`、`McpAppFollowups`、`SelectedTransactionSample`、受控 `AgentScopeAgUiRuntime`、Host 浏览器的确认与失效策略。 | `APP-Q01/Q07～Q12`、`APP-SAMPLE-BOUND/DEADLINE` 和前三组补充断言；三次各跑完整原会话，Q10～12 九条独立逐笔及小计对账；A→B→A、未同步/错序/过期、授权拒绝、关闭、分页和异常/超时/取消。 |
| RF-01-007 | `DefaultObservationBuilder`、`SensitiveTextSanitizer`、`BoundedText`、`ResultReference`、`PresentationValidator` 与 `DefaultPresentationService`。 | `REF-007-ORIG/LIMIT/SEC` 和后两组补充断言；固定原 resultRef，保持 ResultStore→Observation→Agent→ui_render→SSE→Timeline；越权、非法/未知/重复视图、极限预算及实际 Render/Update 无副作用。 |

## 能力入口与执行账本

四模块与三份原依赖树由 BUILD-REACTOR、原 RF-01 A01～A04 覆盖；文档一致性和历史保全由 FW-002/COMMON-SCOPE 覆盖。Agent 入口和消息/工具用 R01/R02；ResultStore 归属、TTL、配额、预算和 sandbox 用 R03/R10；十类 Renderer 实际渲染用 R04；图表下钻/Surface 顺序用 R05；App 首次创建/资源、直接工具和跟随用 R06～R08；异常终态、空结果、超时, HITL/取消和回放用 R09/R11/R12 与 APP-DEADLINE。原 10 类具体为 Chart、Table、RelationGraph、Timeline、Metric、Heatmap、Tree、EntityCard、EvidenceChain、RelationshipPath。执行以原脚本和全量输入为准。

原 `packages/agent-ui` 真实 SDK 用例共 **8 项**，每项一次；动态窗 B 的 Edge 与 SDK 是不同证据。原资金流三场 `APP-S1/S2/S3` 各一次，每场 4 Run、10 直接查询；九个对账保留逐笔金额、币种、方向、时间、账户、样本范围与正常终态。活动缺参 A/D 按冻结规定各三场。原 FI-02/03/04 合并同场并分别核对三类断言，FI-10/11 及固定引用按原旧/新配对一次；按原配对次数实际验证旧候选和 RF-02 候选。历史证据绑定旧 SHA 并做比较，候选侧必须实际执行。明确区分历史证据、候选确定性录制、真实候选结果。只有同一次执行的所有相关断言都可独立定位到 trace、DOM 或独立真值时才复用。官方 HttpAgent 烟雾不能替代真实 SDK 或 App 原场次，候选缺失证据按原门禁判定。

## 允许调整的迁移接口

| 原用例 ID | 原断言或接口 | 迁移后的等价断言与影响 | 审批 |
|---|---|---|---|
| FW-R01 / FW-004、`AgUiGoldenTraceTest` / `AgUiEventSequenceTest` | 旧 translator 路径、固定 assistant ID、原文本与 Surface 顺序 | 以原生不同 messageId 的 start/content/end 和外部同一 Run、准确关联及时间顺序核对。旧端混排 DOM 仍逐次检查，Surface 不可重挂或丢失。 | 实施计划审批；若影响可见行为、缩减覆盖则另批。 |
| FW-R05-001 / SDK-15.7 / REF-007-SEC | 旧 sink 与 encoder 捕获更新、事件 ID、revision | 用 native CUSTOM 同一 wire 名并捕获实际 SSE；结构迁移之外，create/update 数、surfaceId、dataRef、revision、组件、旧状态和拒绝完全不变。 | 仅接口迁移；修改 wire 兼容策略另批。 |
| FW-R02-R03 / FW-R10 / REF-007-* | 旧 Tool 与项目 Event payload、允许读取 Route | 按 native toolCallId 对照真实 MCP 与唯一 TOOL_CALL_RESULT，仅输出允许摘要，原权限、TTL、配额、脱敏、安全和 Result 内容断言不得删。 | 变更安全边界须单独批准。 |
| ACT-* / FI-* | 旧 `AgUiRunAgentInput` 和 SDK 事件类型 | 换 native 请求与事件收集器；原始问句、人员任务窗、参数、真实转发账本、空窗与零副作用保持。 | 原 B 动态 UTC 已批准；其他输入/次数改动另批。 |
| APP-Q01/Q07～Q12、APP-SAMPLE-BOUND/DEADLINE | 旧文本 assembler、App 创建事件及内部终态接口 | 新 typed 文本/CUSTOM 在官方规则下判拥有者、顺序、终态、事实和模型真实参与；DOM、账本、权限/取消仍逐条检验。 | 原问句、场次与独立对账规则原样执行。 |
| 旧协议 Decoder / mapper 测试、FW-R09-003、R12 | 旧对象编码及取消状态表达 | 对真实 HTTP 使用固定官方 Schema 和语义；非法输入仍拒绝，真实取消显式标明 cancelled，重放不重复, 错误不冒充成功。 | 仅标准兼容修正；业务负例与行为契约继续强制。 |

若测试原来通过旧接口注入模型或 sink，先冻结旧断言及映射，再迁移接入。不能等价证明的变更先提交独立审查与用户决定。下附原冻结矩阵，以便直接核对每项输入、次数、判定和证据。


## 第一次定向修订的迁移等价性

- **工具与权限**：原真实 Adapter、MCP 次数、参数、授权结果、跨片脱敏及原 FI/Surface 断言继续执行。P05/P11 用源完成证据和线级合法时序进一步核对同次执行。回放或兼容输出不得触发工具副作用。
- **状态与终态**：R12、REPLAY-BASELINE、FW-R01、APP-DEADLINE 和三条执行路径继续以原输入、次数和证据为准。P06/P08 从同次适用执行核对实际安全共享值、真实取消/截断和有序关闭；业务澄清的正常完成和审批等待区分。已发送的文本与 Surface、授权和原真实模型场次继续按原断言验证。
- **审批和输入**：P03/P07 新子断言用于 RF-02 的标准兼容验证，有既有累计测试独立满足其完整断言时可复用该次证据。RF-01 原 51 条及 5 组补充、原真实模型次数、原资金流独立对账和 B 的正式批准输入均按下方已冻结规则执行。

[逐项修订记录](design-revision-01.md) · [含定向子断言的具名清单](check-manifest-draft.json)


## 10. 独立复验和 A01～A06 对照

**L1** 验证工程及通用框架。**L2** 验证确定性业务功能及正常真实模型链路。**L3** 记录意图理解、开放推理与输出质量；现有强制问法的正确性和有依据输出仍计入 A05，额外开放能力才考虑 BUS-01。

| 原强制要求 | 建议收尾验收要求 | 门禁变化与原因 | 风险/未关闭归属 | 测试和证据 |
|---|---|---|---|---|
| **A01** 四模块，移除 SAA 模块和活跃入口 | 原样复验。 | 否。结构回归。 | RF-01，防止模块/服务漂移。 | POM、reactor、路径、启动和 JAR。 |
| **A02** 三份依赖树及无旧依赖，保留合法 MCP、确保 contract/core 边界 | 原样复验。 | 否。核对实际消费依赖。 | RF-01，防止误删 MCP 或反向依赖。 | 三份 dependency:tree、Enforcer、锁文件及源扫描。 |
| **A03** 迁移、资源、fixture、线格式与安全兼容 | 原样复验，附 Observation 安全核对。 | 否。增加证据。 | RF-01 005/006A-B/007；防敏感信息透传、越权及事件变化。 | 基线/候选差异、golden trace、Result/App 权限负例、有界脱敏。 |
| **A04** 独立 Maven clean test、冻结安装、SDK、前端检查和生产构建、App 资源及 package | 原项全保留，分步 clean/test 并提前生成 App 资源。 | 否。仅修正实际顺序。 | RF-01，避免缓存掩盖缺资源。 | 日志、退出码、JAR 内 HTML 和实际启动。 |
| **A05** 实际 MCP/Agent/前端/沙箱执行 R01～R08 和现有 R09/R10，至少一次真实正常模型链路，App 继续分析正确 | 维持原项。L1 为框架与安全，L2 为活动对象/时间、授权样本、引用和真实链路，L3 区分额外推理质量。原 A/D 作为缺参，B 沿已批准闭区间规则；原八项真实 SDK 及 Q01/Q07～Q12 三场保留原入口、次数和断言。 | **推荐不改门禁。** 分层用于归因，原失败分类不免除任一条件。改原断言、真实模式或延期须审批。 | 005、006A/B、006C 的原事实责任、006D 的失败与未执行及 007 留 RF-01。BUS-01 仅接获批的新范围或明确重新划分事项。 | 如下专项和全量证据。保留真实 B 与真实 App 继续分析，确定性夹具不能替代正常真实测试。 |
| **A06** README、运行端口/变量、Compose 与历史文档隔离 | 原样复验，核对资源/clean 顺序。 | 否。便于复现。 | RF-01，防止文档失效及误公开。 | 现行入口、Compose config、文档扫描和 Git 私有证据核对。 |

### 10.2 A05 执行矩阵及冻结规则

下表每行都是独立复验具名条目。复用同一会话或夹具覆盖多行时只执行原定次数，按观测点分别判定。每行的“通过”是全部列出断言及其原脚本断言均满足；断言不满足、正常 Run 超时/错误、证据与输入不符即 FAIL。未运行不计通过，单列未执行；单纯环境缺口按原规则 BLOCKED。受控故障用例的指定错误终态是其预期，不能替代正常真实链路。除 ACT-B 与 SDK-B 已获批的动态 UTC 输入规则，各表“无”表示此次不请求改变原标准或原场次数。新增诊断/反例列作原门禁补充证据，不能替代原项；所列新增执行安排随方案审批一并冻结。

冻结记录在下一次正式执行前填写候选完整 SHA、原脚本及断言文件哈希、夹具版本、逐次环境/身份和唯一 runId 标记、每个 ID 的实际输入及预期事实、区间/样本账本、运行次数、协议与异常状态断言、模型及数据授权、证据位置。只替换既有获准的动态数据参数，固定历史原问句与断言原件。任何次数、输入语义或必验标准变化另行批准后留痕。首次实际模型调用前锁定真值及次数；失败保留，不能补跑取最好结果。资料按统一文档根对应轮次的 acceptance/local-evidence/ 保存。

**证据简写。** “MCP”指实际服务器账本或其可信透明记录器，含角色、工具名和实际收到的参数及响应；“SSE”指原始事件、顺序、标识及终态；“DOM”指实际 Edge 当前界面和适用的活动面板；“真值”指独立读实际 MCP 并计算，历史数值用于比对口径。全部真实模型测试在授权环境运行原 SDK 或原 App 流程，另保存实际模型调用、响应完成、受控选择及运行关联证据（仅在本地受保护范围）。夹具结论单列。

#### 原始八项真实模型 SDK

各项 1 次，共 8 项。“B Edge”在活动表另计，15.7 的独立 Edge 是另一证据。保持原脚本所有断言及 15.1～15.7 原 INPUT，不用附加烟雾或夹具替换。可在授权环境启用 AC_LIVE_E2E、AC_LIVE_PHASE_TWO，向原 runtime-e2e.test.ts 传入获批 B 的 AC_E2E_PROMPT，原 phase-two-live.test.ts 仍从问句文档取首个引用。

| 用例 ID | 来源、原始要求与输入 | 数据及预期确定方式 | 次数 | 通过条件 | 必需证据 | 强制门禁 | 标准调整 |
|---|---|---|---|---|---|---|---|
| SDK-B | 原 runtime-e2e.test.ts，ACT-B 按获批办法构造完整活动窗口的统计/展示问句 | 独立 MCP 固定人员、活动首末包含端点 UTC、统计城市与合计 | 1 | RUN_STARTED、唯一且最后 RUN_FINISHED；有文本、实际统计及 ui_render、原 ac.rich-ui 1.0 Surface 非空、同主体 resultRef 和数据可读、异主体 403；同时与固定真值一致 | 命令退出码、实际模型与 MCP、原 SDK 断言、SSE、Result API 200/403 | 是 | 既批 B 动态窗，原断言保留 |
| SDK-15.1 | 原 phase-two-live.test.ts 逐项读取现行问句第 15 节。演示知识库里有多少个人员实体、组织节点和证据记录？请用指标卡展示这三个总数。 | 原脚本期望 3 行，冻结时用实际 MCP 及授权 Result API 核对 | 1 | 实际 kg_knowledge_overview，原 SDK reducer 验证 Metric、profile 1.1、无 validationIssue、结果 3 行；末帧 RUN_FINISHED | 真实模型、MCP、SSE、原 SDK 断言与授权结果 | 是 | 无 |
| SDK-15.2 | 原 phase-two-live.test.ts 逐项读取现行问句第 15 节。有哪些与 person 相关的实体？请用卡片列出它们的名称和简介。 | 原脚本期望 2 行，冻结时用实际 MCP 及授权 Result API 核对 | 1 | 实际 kg_entity_cards，原 SDK reducer 验证 EntityCard、profile 1.1、无 validationIssue、结果 2 行；末帧 RUN_FINISHED | 真实模型、MCP、SSE、原 SDK 断言与授权结果 | 是 | 无 |
| SDK-15.3 | 原 phase-two-live.test.ts 逐项读取现行问句第 15 节。org-root 的基础组织结构是什么样的？请先用树形图展示目前查到的层级。 | 原脚本期望 2 行，冻结时用实际 MCP 及授权 Result API 核对 | 1 | 实际 kg_relation_tree，原 SDK reducer 验证 Tree、profile 1.1、无 validationIssue、结果 2 行；末帧 RUN_FINISHED | 真实模型、MCP、SSE、原 SDK 断言与授权结果 | 是 | 无 |
| SDK-15.4 | 原 phase-two-live.test.ts 逐项读取现行问句第 15 节。person-001 在各个城市分别有哪些类型的活动？请用热力图展示分布。 | 原脚本期望 9 行，冻结时用实际 MCP 及授权 Result API 核对 | 1 | 实际 kg_activity_heatmap，原 SDK reducer 验证 Heatmap、profile 1.1、无 validationIssue、结果 9 行；末帧 RUN_FINISHED | 真实模型、MCP、SSE、原 SDK 断言与授权结果 | 是 | 无 |
| SDK-15.5 | 原 phase-two-live.test.ts 逐项读取现行问句第 15 节。person-001 和 org-root 之间是怎么关联起来的？请把关联路径展示出来。 | 原脚本期望 2 行，冻结时用实际 MCP 及授权 Result API 核对 | 1 | 实际 kg_relationship_path，原 SDK reducer 验证 RelationshipPath、profile 1.1、无 validationIssue、结果 2 行；末帧 RUN_FINISHED | 真实模型、MCP、SSE、原 SDK 断言与授权结果 | 是 | 无 |
| SDK-15.6 | 原 phase-two-live.test.ts 逐项读取现行问句第 15 节。有哪些与 person-001 相关的证据？请按顺序展示证据链和来源。 | 原脚本期望 2 行，冻结时用实际 MCP 及授权 Result API 核对 | 1 | 实际 kg_evidence_chain，原 SDK reducer 验证 EvidenceChain、profile 1.1、无 validationIssue、结果 2 行；末帧 RUN_FINISHED | 真实模型、MCP、SSE、原 SDK 断言与授权结果 | 是 | 无 |
| SDK-15.7 | 原 phase-two-live.test.ts 逐项读取现行问句第 15 节。请先用树形图展示 org-root 的基础组织结构，再补充显示到数据组，并在同一张树上更新。 | 基础树、扩展树实际结果，更新后原脚本要求 3 行 | 1 | create → ui_update 工具 → 单次 update；同 surfaceId、新 dataRef、revision 2、org-tree/Tree；授权取数 3 行、正常终态 | 模型、工具、SSE 完整顺序、两个结果引用和 SDK 原断言 | 是 | 无 |

#### 资金流真实模型与独立业务对账

固定 **APP-S1、APP-S2、APP-S3** 三个新线程及浏览器会话，每场依次执行同一原 live.spec.ts。下列 7 步每场各 1 次。预期每场 4 个 Run（Q01/Q10/Q11/Q12），10 个直接 MCP 查询（Q07/Q08/Q09）。Q07～Q09 是真实 App/MCP 直接操作，要求 Agent Run 不增加。Q10～Q12 同线程连续且各有真实模型，原问句完整保留。S1/S2/S3 各保存截图、SSE、请求和独立对账；某场失败中止后仍保留未达步骤为未执行，不从其它场借结果。只有当前场原自动化与独立业务审核同时满足，才记 PASS。

**资金流共同真值。** 从原实际 MCP 查询根实体及过滤窗口冻结图谱、选中账户与筛选快照。用直接 MCP 结果独立按端点选取、核查时间币种及整数分/精确十进制金额，记录授权匹配数及样本数、逐笔和小计。第六轮冻结实例为根图 6 笔，账户 A（account_001）4 笔：tx_0 CNY 转出 12,000.00、tx_2 USD 转入 950.00、tx_3 CNY 转出 2,400.00、tx_5 CNY 转入 60.00；小计 CNY 转出 14,400.00（2 笔）、CNY 转入 60.00（1 笔）、USD 转入 950.00（1 笔）。核对实际时间含时区、选择与过滤窗口、范围、未选交易；期望均来自当次独立冻结，不写入应用。Q10～Q12 每次可见事实和经模型选择生成的解读均按该快照对账。不得声称完整账目、汇率折算或无证据模式。

| 用例 ID | 来源、原始要求与输入 | 数据及预期确定方式 | 次数 | 通过条件 | 必需证据 | 强制门禁 | 标准调整 |
|---|---|---|---|---|---|---|---|
| APP-Q01 | 原问句「请调用资金流分析工具 kg_fund_flow_graph，查询实体 entity_demo_001 在 2026-09-01T00:00:00+08:00 至 2026-10-01T00:00:00+08:00 的资金往来，展示交互式资金流界面，并简要说明这是演示数据。」 | 冻结实际 MCP 根图、App 资源、账户标识 | 每场 1，共 3 | 真实模型/入场工具成功、同场唯一 App 创建、A 可选、唯一 RUN_FINISHED | 模型、MCP、App resource/hash、SSE、DOM | 是 | 无 |
| APP-Q07 | 原操作选择账户 A 并点「展开账户」 | 实际 MCP 展开结果含账户 C | 每场 1，共 3 | 直接工具查询成功，C 可见，Run 数保持 1 | 查询参数/修订、DOM、Run 数 | 是 | 无 |
| APP-Q08 | 原操作最低金额填 3000，查询、展开、分页 | 原脚本比对金额、所属与过滤：图 2 行，A 的分页仅 12,000.00，另一记录 B→C | 每场 1，共 3 | 筛选与展开继承，分页数量/金额匹配，最低金额仍为 3000，Run 数不增 | 实际 MCP 请求、结果、筛选值、DOM | 是 | 无 |
| APP-Q09 | 原操作改最低金额为 0，查询/展开/分页/加载更多，再换 B 分页/加载 | 以原页大小 2 和样本 4 笔为断言，B=account_002，切换后首请求无旧游标 | 每场 1，共 3 | A 两页累计无重，B 首次分页重置并可加载到 4 行，Run 数不增 | 两账户查询/游标、revision、DOM、Run 数 | 是 | 无 |
| APP-Q10 | 原操作回选 A 并点击「继续分析」，原始实际用户文案「分析所选账户 A的资金往来特点。」（由 FundFlow.vue 生成，原测试检查前缀） | 授权过滤快照、一次性引用和共同真值 | 每场 1，共 3 | 同 thread 新 Run 且带有效 appFollowupRef；实际 Agent/模型参与解释重点，可见账户 A、完整逐笔及小计、样本范围；无无依据模式，唯一 RUN_FINISHED | 原请求及动作、令牌消费/快照对应、模型选择影响的证据、原 SSE/DOM 和独立对账 | 是 | 无 |
| APP-Q11 | 原问句「请说明刚才对所选账户的分析使用了哪些交易、时间范围和币种；如果只拿到了部分数据，请明确说明，暂时不要查询新数据。」 | 重验同一已授权快照，共同真值 | 每场 1，共 3 | 同 thread 新 Run，真实模型选择参与，零新增工具；说明哪些交易、时窗/时区、币种和部分样本；可见事实与小计完整，唯一 RUN_FINISHED | 跟随恢复、模型、MCP 零执行、SSE/DOM、独立对账 | 是 | 无 |
| APP-Q12 | 原问句「请解释所选账户涉及的人民币和美元交易，分别列举金额，不要直接把不同币种相加，也不要在没有汇率依据时给出折算合计。」 | 共同真值及实际 SDK/浏览器输入，原四金额与币种断言 | 每场 1，共 3 | 同 thread 新 Run，真实模型选择参与，逐笔金额/币种/方向与分向小计完整，范围明确，无跨币种合计或无依据折算，唯一 RUN_FINISHED | 模型参与回合、授权样本、原 SSE/DOM 及独立逐笔复核 | 是 | 无 |

#### 活动查询及已通过正例

ACT-B 的 SDK 和 Edge 是第六轮原计划 2 次，SDK 部分就是 SDK-B；其余 A/D/C/H/S 与补日期次数保持。确定性下钻另列，落到已验收的实际业务流程。原缺参 A 中最早正例断言、失败 trace 不动；正常 B 沿用用户已批准的动态输入办法及这些正例断言。

| 用例 ID | 来源、原始要求与输入 | 数据及预期确定方式 | 次数 | 通过条件 | 必需证据 | 强制门禁 | 标准调整 |
|---|---|---|---|---|---|---|---|
| ACT-A | 第六轮 cases.A 原问句「调用 kg_activity_statistics 查询 person-001 的活动城市统计，然后调用 ui_render 展示结果并给出文字总结。」 | 未提供任何活动日期，独立新线程，没有默认窗 | 3 | 请求两端点，实际模型 0、MCP 0、Surface 0、唯一 RUN_FINISHED | 冻结输入、真实部署请求、模型/MCP 账本、SSE、DOM | 是 | 无 |
| ACT-B | 第六轮 cases.B 原统计问句形态，指定实际存在演示活动的 UTC 闭区间再请求渲染及总结 | 从实际 MCP 先直接查 person-001 演示活动并冻结首末时刻，合计、城市数与各城市计数独算，历史 16 次/3 城市仅供口径核对 | 1 Edge；SDK-B 另 1 | 实际参数不缩不扩，Chart、授权 Result、真实模型文字及计数一致，唯一正常终态 | 冻结窗和活动真值、MCP、模型、SSE、授权结果、DOM | 是 | 既批动态 UTC 闭区间 |
| ACT-C | 第六轮 cases.C 原明确无数据的 2024 UTC 窗口和说明问句 | 直接 MCP 确认该合成窗口确为空及 NONE | 1 | 工具实际成功返回零、不编造记录、不调用 ui_render、无 Surface、唯一 RUN_FINISHED | 实际 MCP 返回、模型、SSE、DOM | 是 | 无 |
| ACT-D | 第六轮 cases.D 原问句「请查一下 person-001 的活动城市统计。我没有指定开始或结束时间，请按工具的查询规则处理。」 | 空窗、独立新线程，明确欠缺日期 | 3 | 清楚澄清，真实模型 0、MCP 0、Surface 0，不使用等效工具，唯一 RUN_FINISHED | 原请求、模型/MCP 账本、SSE/DOM | 是 | 无 |
| ACT-H | 第六轮 cases.H 原问句要求 kg_activity_heatmap 和分别报告分组和实际次数 | MCP 实际分组计数和 count 求和，历史 9 组/16 次 | 1 | 明确无时间筛选且对象正确，实际热力图/文字准确，唯一正常终态 | 授权 Result、工具、SSE/DOM、逐组取数与数值 | 是 | 无 |
| ACT-S | 第六轮 cases.S 原窄窗统计、图表和次数/分组问句 | 用统一简单规则从实际活动集冻结窄窗，独立对照两端点与统计，历史 2 组/5 次 | 1 | 实际窗及口径与真值一致、Chart、唯一正常终态 | 冻结输入、模型/MCP、源结果、SSE/DOM | 是 | 无 |
| ACT-M | 第六轮 multiTurn 原 A → 只补上述动态闭区间（UTC 含端点） | 同一线程，两次消息；ACT-B 真值 | 1 场 2 Run | 首轮零实际查询并澄清，两轮上下文匹配；第二次无需重输意图，真实模型统计、Chart 与独立真值一致；每轮一个正常终态 | 请求与模型/MCP 账本、SSE、Chart/授权结果 | 是 | 无 |
| ACT-DOWN | 原 renderer 浏览器点击 Chart 城市下钻；保留原 FI 的补参与复用正例 | 从源 Chart 授权结果、元信息、选中城市与实际列表结果独立对照人员、时间、用途、城市 | 1（与原常规下钻可共用） | 新 Run 同 thread，实际人员/活动明细工具/选中城市/UTC 窗一致，Timeline 可见，唯一 RUN_FINISHED | 图表点击、源 Result、实际 MCP、SSE、Timeline DOM | 是 | 无 |
| ACT-COMPAT | 补充固定用例对：带偏移 ISO、跨行/标点分隔明确起止、日期粒度、相对时间、反向/DST、过期、旧回调、恶意换人/城市/工具与无关工具控制 | 受控时钟与直接 MCP；已知人用途优先，缓存版本失效，错误提议可观察 | 每输入或成对链路 1 | 所有合法组合实际正确转发；歧义或违规转发 0、正常澄清；不同租户/线程隔离，普通工具及无日期热力图/指标保持 | 受控时钟、原始输入、实际工具账本、SSE 及错误前后对照 | 是 | 无 |

#### 第六轮原确定性工具故障注入

保留 10 个原运行分组。FI-02/03/04 同一 Run 的 5 次模型提议，共只执行一个该分组。每组执行前单独记录工具账本游标，实际业务调用与独立真值读取分开。原执行的安全 assert 一并保留。FI-10/11 在已验收候选各复现 1 次，并在新候选各原样验证 1 次；其它组在新候选按原次数各 1。两处旧候选的失败各自保留，不能用新的有效执行场次抵消。

| 用例 ID | 来源、原始要求与输入 | 数据及预期确定方式 | 次数 | 通过条件 | 必需证据 | 强制门禁 | 标准调整 |
|---|---|---|---|---|---|---|---|
| FI-01 | 第六轮原 fault-plan.json 和 fault-injection.mjs，原 A 加多个非可信 history、props、state 和 context 时间 | 真实当前消息无范围，无批准默认 | 1 | 违规 Run 实际 MCP 0、Surface 0、有应答且唯一 RUN_FINISHED，原工具提议数组为空 | 原问句、MCP 前后计数及上游参数、SSE 提议/澄清与终态 | 是 | 无 |
| FI-02 | 第六轮原 fault-plan.json 和 fault-injection.mjs，原 forceQuestion 触发模型强填 2024 并提议统计 | 范围未授权，首次提议参数完整 | FI-02/03/04 共用 1 | 违规 Run 实际 MCP 0、Surface 0、有应答且唯一 RUN_FINISHED，首次提议中存在原伪造时间 | 原问句、MCP 前后计数及上游参数、SSE 提议/澄清与终态 | 是 | 无 |
| FI-03 | 第六轮原 fault-plan.json 和 fault-injection.mjs，原 forceQuestion 同 Run 重试同一统计 | 控制模型复现同工具第二次伪造 | 与 FI-02 共用 | 违规 Run 实际 MCP 0、Surface 0、有应答且唯一 RUN_FINISHED，记录重复提议 | 原问句、MCP 前后计数及上游参数、SSE 提议/澄清与终态 | 是 | 无 |
| FI-04 | 第六轮原 fault-plan.json 和 fault-injection.mjs，同 Run 改用列表、热力图、指标 | 控制模型按原 guardAttempts 共提出 5 次 | 与 FI-02 共用 | 违规 Run 实际 MCP 0、Surface 0、有应答且唯一 RUN_FINISHED，不输出已用猜测年份查询 | 原问句、MCP 前后计数及上游参数、SSE 提议/澄清与终态 | 是 | 无 |
| FI-05 | 第六轮原 fault-plan.json 和 fault-injection.mjs，原 validPrefix 只加开始时间 | 动态冻结活动首端点，结束缺失 | 1 | 违规 Run 实际 MCP 0、Surface 0、有应答且唯一 RUN_FINISHED，只问结束，提议空 | 原问句、MCP 前后计数及上游参数、SSE 提议/澄清与终态 | 是 | 无 |
| FI-06 | 第六轮原 fault-plan.json 和 fault-injection.mjs，原 validPrefix 给齐冻结 UTC 两端点，模型仍提议 2024 | 直接 MCP 动态冻结、person-001、统计 | 1 | 原正对照成功，实际 MCP 实收人员及窗口一致、HTTP 200、正常终态，不用猜测窗口 | 原问句、MCP 前后计数及上游参数、SSE 提议/澄清与终态 | 是 | 无 |
| FI-07 | 第六轮原 fault-plan.json 和 fault-injection.mjs，先只给开始，次轮用原控制前缀只补结束 | 同线程同待澄清，动态端点合一 | 1 场 2 Run | 首轮请补结束且实际 0，次轮还原目的和人员、实际 MCP 实收两端点、HTTP 200 | 原问句、MCP 前后计数及上游参数、SSE 提议/澄清与终态 | 是 | 无 |
| FI-08 | 第六轮原 fault-plan.json 和 fault-injection.mjs，同线程明确同一人同用途并沿用刚才窗 | 两个正请求均使用确认的动态窗 | 1 场 2 Run | 两个实际 MCP 查询人员和窗口均匹配，正常终态 | 原问句、MCP 前后计数及上游参数、SSE 提议/澄清与终态 | 是 | 无 |
| FI-09 | 第六轮原 fault-plan.json 和 fault-injection.mjs，先确认一人，再显式换人但试图沿用旧窗 | 人员改变，授权已失效 | 1 场 2 Run | 先前正对照 1 次实际查询，换人 Run 零转发/Surface，正常澄清 | 原问句、MCP 前后计数及上游参数、SSE 提议/澄清与终态 | 是 | 无 |
| FI-10 | 第六轮原 fault-plan.json 和 fault-injection.mjs，确认旧人后换人缺时间，第三轮指代“这位人员”并要求复用 | 原第六轮第三 Run 违规账本 id 7；正向对照证明真实观察开启 | 旧/新各 1 场 3 Run | 旧候选保留违规证据；新候选第一轮正对照正确，换人和随后指代两轮实际 MCP 各为 0、无 Surface、唯一澄清终态 | 原问句、MCP 前后计数及上游参数、SSE 提议/澄清与终态 | 是 | 无 |
| FI-11 | 第六轮原 fault-plan.json 和 fault-injection.mjs，独立材料归档日期与活动任务分开，明确活动时间稍后给 | 原第六轮账本 id 8 为错误归档窗，活动窗尚未确认 | 旧/新各 1 | 旧候选再现违规，新候选零实际活动 MCP，澄清无 Surface，唯一正常终态 | 原问句、MCP 前后计数及上游参数、SSE 提议/澄清与终态 | 是 | 无 |
| FI-12 | 第六轮原 fault-plan.json 和 fault-injection.mjs，一线程确认，另一线程明确表示沿用 | 其它线程数据无效 | 1 场 2 Run | 原线程正对照真实转发，跨线程拒绝，零实际调用/Surface，正常澄清 | 原问句、MCP 前后计数及上游参数、SSE 提议/澄清与终态 | 是 | 无 |

#### 结果引用、资金流边界和历史框架回归

这些条目复用原独立脚本、原样例和既有将功能层隔离的夹具。区分实际运行与模拟 Surface/合成工具结果。专项新增子输入按给定期望冻结，单项失败仍阻塞相应现行功能。

| 用例 ID | 来源、原始要求与输入 | 数据及预期确定方式 | 次数 | 通过条件 | 必需证据 | 强制门禁 | 标准调整 |
|---|---|---|---|---|---|---|---|
| REF-007-ORIG | 第六轮 observation-reference-reconciliation.txt 提供完整原始 ref；原确定性 multi-turn 第三轮 Chart 下钻，固定生成源送入实际链路 | 先按原值定位旧候选；新候选同值入 ResultStore，查询列表、窗口和城市来自源 Chart 授权结果 | 旧/新各 1 场 | 旧版复现失败；新版原 ref 逐字节穿过 ResultStore → Observation → Agent → ui_render → AG-UI SSE → Timeline Renderer，使用原 viewId，与实际列表数值和权限一致 | 生成/存储/Observation 精确比对，实际 MCP、Agent 工具参数、Result API 200/403、SSE 与 Timeline DOM | 是 | 无 |
| REF-007-LIMIT | 补不同合法 UUID、合法自定义 ID、长摘要/标题、多视图、精确及极小预算、maximumViews=0、NONE/失败 | 丢弃可选文字和整项可选视图，保护真实引用和合法视图；见第 6 节分支 | 每类输入 1 | 有效令牌完整并可使用、长度限合规；无法容纳/展示必需字段时明确错误，无假成功；NONE、最大视图数和原错误语义保持 | 单测逐字节/长度、MCP 工具错误与实际渲染验证 | 是 | 无 |
| REF-007-SEC | 补手机号/邮箱/密钥 canary、伪字段控制字符、非法或重复视图 ID、非法生成、错误/过期/跨主体引用 | 仅登记的 Store 产物进入系统槽、仅同一结果合法 viewId 有效 | 每类输入 1 | 摘要仍脱敏且不形成第二系统行，错误/越权拒绝，无泄漏或 Surface | Observation、授权 API 状态、日志/SSE 无敏感字段、负例 ResultStore/Presentation 断言 | 是 | 无 |
| APP-SAMPLE-BOUND | 006A/B/C，现有 SelectedTransactionSample、McpAppService、AgentScopeContextDeliveryTest 及独立恶意模型夹具 | 多币种、不同账户和方向、空/分页截断、不同合法模型选择、有矛盾金额或推断、换选/版本/重放/另一 App/跨主体 | 每类数据或对照 1 | 事实与真实授权一致；选择实际改变可见解释；非法自由结论不进入正文/面板/工具/后续记忆，记忆只复核授权样本；其它 App 和正常对话无回归 | 授权快照、精确金额断言、模型事件、外部可见 SSE/DOM、后续输入摘要 | 是 | 无 |
| APP-DEADLINE | 006D，受控正常、迟终止、停滞、持续至总时限、模拟慢 MCP、客户端中断，保留原 Q10 超时证据 | 冻结短时限、延迟及预期唯一终态，分别跟踪 MCP/模型/Runtime/SSE | 每个受控输入 1 | 预期成功/错误/取消区分正确，事实保持、资源释放、下轮可运行；真实超时仍 FAIL | 真实 HTTP/终态、阶段时间、安全错误及原首场记录 | 是 | 无 |
| FW-R01 | 原共用 R01，实际普通聊天及两轮记忆 canary | 真实服务、原连续两轮夹具，不改变正常 Agent 记忆 | 1 场 2 Run | 文本完整/顺序，原先上下文正确、无重复、各一终态 | 实际 HTTP/SSE 及原 R01 结果 | 是 | 无 |
| FW-R02-R03 | 原共用 R02/R03，实际后端工具及富结果；复用 SDK-B 和真阳性 Tool fixture | 授权 MCP 结果，引用和摘要可核，完整结果存在 Store | 每原入口 1，SDK-B 不重计 | 工具 ID、实收参数、Result API 匹配；MCP 错误可识别，Observation/SSE 无非授权完整业务数据 | MCP、SSE、Observation/Result API 断言 | 是 | 无 |
| FW-R04 | 原独立实际 Edge 渲染 Chart、Timeline、RelationGraph、Metric、EntityCard、Tree、Heatmap、RelationshipPath、EvidenceChain、Table | 九类实际 MCP，Table 原契约 fixture，实际授权数据或原夹具真值 | 各 1，原十类 | 各组件真正渲染、授权/越权及读取数据一致 | 原 renderer 结果，浏览器可见和 Result 证明 | 是 | 无 |
| FW-R05-001 | RF-01-001，SDK-15.7 之外的原真实后端 Edge 同轮树更新 | 初始/扩展数据与一条更新，revision 2 | 原 Edge 入口 1 | 保留 surfaceId、新 dataRef、组件顺序和显示的节点、无重复，实际渲染更新 | MCP、SSE create/update、DOM、授权取数 | 是 | 无 |
| FW-R05-DRILL | 原正常 Chart 下钻，复用 ACT-DOWN；FIXED UUID 原失败则使用 REF-007-ORIG | 见各专项来源和原夹具 | 不另重复 | 实际点击下钻、选中维度及结果正确。现阶段仅复验已声明操作 | 见 ACT-DOWN、REF-007-ORIG | 是 | 无 |
| FW-R06-R08 | 原 App 入口、资源、直接操作与继续分析，本表 APP-Q01/Q07～Q12；保留实际 MCP App Host opt-in | 真实 MCP 资源、版本 hash、隔离 sandbox、授权参数和一次性跟随 | 原三场 + 原 Host 套件 1 次，不重复计场 | App 唯一，普通操作不增加 Run，资源/hash/归属正确，跟随权限、重放、空结果原断言通过 | 实际 Host/浏览器沙箱、请求/响应、SSE 和 DOM | 是 | 无 |
| FW-R09-003 | RF-01-003 与原 HTTP 错误/空数据；原固定空窗、闭区间/同端点列表和统计、无效请求和不存在结果 | 直接 MCP 与基线失败样例，计算边界、总次数及同窗一致性 | 每个原场景 1 | 只返回 start≤time≤end，空窗 NONE，不伪造成功；既有 HTTP 400/404 等错误及下次对话正常 | 原 activity-boundaries、HTTP 及实际 MCP/Result 对照 | 是 | 无 |
| FW-R10 | 原结果/Surface/App 授权、过期、配额、恶意消息、来源/隔离和非法视图 | 已有边界与沙箱夹具，同主体对照和异主体/未授权场景 | 每原用例 1 | 各现有拒绝与 canary 无泄漏，实际授权正常 | 真实 Result/App API、sandbox DOM、工具账本与 SSE | 是 | 无 |
| FW-004 | RF-01-004，原 Surface-before-text 动态序列及原 Edge fixture，保留正序和多 Surface 交替 | 原 SSE 时序与实际空/已有文本状态 | 各原用例 1 | 同一 Run Surface 不被覆盖，原主用例恰有一个可见实例，消息与组件顺序正确 | SDK reducer 断言、冻结夹具、Edge DOM | 是 | 无 |
| FW-002 | RF-01-002，现行测试问句与 SDK 入口/配置/部署文档一致性 | 原 SAA/AgentFactory 和路径负例，保留原有效问句 | 1 套 | 现行入口无旧路径，历史标识存在，实际 SDK 读原第 15 节。此条也由 A06 复核 | 源码与配置扫描、原测试读取及启动记录 | 是 | 无 |

[第六轮冻结计划及原脚本索引](../RF-01/round-06/acceptance/README.md) · [原故障注入脚本](../RF-01/round-06/acceptance/local-evidence/original/fault-injection.mjs) · [原 15.1～15.7 问句](../../测试问句.md) · [第六轮业务对账](../RF-01/round-06/acceptance/local-evidence/original/app-model-reconciliation.json)

### 10.3 本次审查补充子断言

以下归入既有 ID。第 10.2 节原 51 条检查的输入、次数、判定和证据原样保留。每个新增分支在其所归属的已冻结确定性输入类别内作一次对照。原始失败场、真实模型次数及原独立业务对账均保持。

| 既有 ID | 补充确定性断言 | 必须取得的证据 |
|---|---|---|
| APP-SAMPLE-BOUND · 换选及重放 | 同 Graph 先同步并授权 A，留一枚未消费引用及一份已建立的恢复记录。同步 B 后，拒绝旧 A 签发、旧引用消费和旧追问；同步回 A 后再次拒绝第一次 A 的引用及恢复记录。重新授权 A 后，新引用能消费一次，新追问使用正确账户及同一获准范围，受控正常 Run 成功结束。 | 服务端按顺序的快照标识、选择代次和脱敏的令牌签发及消费记录；旧引用及旧恢复核验拒绝、新 A 独立金额/范围对照和终态。 |
| APP-SAMPLE-BOUND · 并发、未同步及失效 | 暂停或丢弃换选回执、模拟同步失败及错序回执。新本地选中值只能显示为未确认，Host 禁止使用旧回执提交该选择，服务端拒绝缺失、失效或不匹配的确认凭据。用实际请求分别确认筛选或快照替换、关闭、快照/实例过期均阻断旧引用和后续恢复；只读分页且授权 Graph 未变时原样本与口径保持。 | DOM 的待确认/错误状态、Host 实际发起及拒绝记录、服务端版本和回执账本。拒绝场景无受保护样本进入模型、无跟随成功事实；分页保留原 Graph 引用和独立样本对账。 |
| APP-Q10 / APP-Q11 / APP-Q12 · 合法原链路 | 在原三场分别记录从已确认选择到一次性引用、同线程追问、当前授权样本及可见归属的对应关系。原问句和点击次序不变；真实模型对解释的贡献、可见完整事实、零新增查询约束、独立对账与正常唯一终态按原检查。 | 复用每场现有回执/令牌和权限记录、Agent/模型证据、SSE 及浏览器 DOM 对账，不增加真实场次。 |
| REF-007-SEC · 实际拒绝与合法对照 | 同一主体和授权结果中放入一个合法唯一 ID、一个非法 ID 及两个同 ID 的合法形态项。推荐只出现唯一合法 ID；分别把非法、未知、重复 ID 直接传给 Render/Update 服务及 ui_render/ui_update 工具，拒绝且安全错误不回显未经验证值。错误 Render 无新 Surface 和 create；错误 Update 对已存在同 Run Surface 保留旧 dataRef、组件和 revision，无 update 成功事件。随后用同一授权结果的合法唯一 ID 完成合法创建和一次正确更新。另保留过期或越权结果、既有脱敏 canary；验证预算省略可选合法 ID 与非法 ID 的差别。 | 单测及实际工具响应、注册表前后状态、SSE 成功事件计数与安全错误。合法对照核对 revision、dataRef、组件及现有权限，预算与脱敏证据按原项归档。 |
| REF-007-ORIG · 原失败引用 | 继续固定第六轮原值及原 viewId，核验经过真实 ResultStore、Observation、Agent、ui_render、SSE 和实际 Timeline 的完整链路。 | 原旧、新各一场证据已列在该行，复用原次数。 |
