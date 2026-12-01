# RF-01 收尾方案第二次独立审查

**结论 REVISE。** v1.1 已补齐 RF-01-005 的授权状态设计和 A05 的具名矩阵。RF-01-006 的模型参与、事实输出和会话隔离方案可以保留，但须明确何时使旧账户授权失效。RF-01-007 已说明可信引用和预算规则，但须补齐非法视图在实际 Render/Update 路径的拒绝位置。两处补齐后，才建议批准整份收尾方案。[被审查方案](rf-01-closure-plan.md) · [第一次独立审查](rf-01-closure-review.md)

| 核对项 | 实际值 |
|---|---|
| 方案 | `docs/refactor/RF-01/rf-01-closure-plan.md` v1.1 |
| 方案 SHA-256 | `d32d852f716a6efc725c2c8279cb0727bea052bc7d192b07a0f361424d617d21` |
| 基线 | `2f0c2816d8834f36e895d6e330c3223337b95d10` |
| 审查源码 | `ca186eb6bc7056a837c5c2cbe34f0945df2db97c` |
| 第六轮阶段门禁 | **FAIL**，A05 失败，`gateExitCode=1`、`nextStageAllowed=false` |

在原工程工作区的统一 `docs/refactor/` 根核对了 AGENTS.md v1.1、两份冻结任务书、第六轮报告、专项原始证据、初版方案和首次审查。开发方对四项意见的逐项响应见修订方案第 13 节。初版方案和首次审查原件 SHA-256 与归档值一致，第六轮验收归档 166 个文件逐项哈希匹配。基线祖先检查和候选到工作区的跟踪文件差异均退出 0。本次为方案和源码核对，未实际执行下一候选的模型、MCP 或浏览器验收。[AGENTS.md](../../../AGENTS.md) · [实施任务书](../ag-ui-refactor-implementation.md) · [独立验收任务书](../ag-ui-refactor-acceptance.md) · [初版原件](local-evidence/closure-review-01/original/rf-01-closure-plan.md) · [开发响应与修订记录](rf-01-closure-plan.md#13-v11-修订记录与原件) · [第六轮验收报告](round-06/acceptance/local-evidence/original/acceptance.md) · [第六轮原始门禁](round-06/acceptance/local-evidence/original/gate-result.json)

## 四项原审查意见的落实情况

| 意见 | 复核结果 | 判断依据 |
|---|---|---|
| RF-01-005 任务、人员、时间窗及失效 | **已落实** | §4 将可信主体、线程、唯一人员、用途、注册工具、UTC 闭区间、版本和有效期绑定。新 Pending、换人、换用途或过期阻断旧窗口。用合法补参、明确同人复用和真实 Chart 点击下钻保留正向行为。删除全文归档词扫描和空人员通配，解析范围限于已绑定参数。FI-10/11 有逐 Run 的真实 MCP 零转发断言和正向账本对照。 |
| RF-01-006 真实模型、可见事实与延续 | **部分落实** | §5 规定真实 AgentScope 和真实模型读取获授权样本，输出有限解释选择并影响用户看到的解读，由程序根据实际样本计算、验证及发布完整事实。原 Q 问句、唯一真实成功终态、一次性引用、同线程追问、事实规则和超时失败均保留。失效触发点与实际 UI/Host 路径尚未对齐。 |
| RF-01-007 可信引用、预算及安全降级 | **部分落实** | §6 区分内置和自定义生成链、候选视图、业务文本及预算，列出 NONE、失败、零视图和极小预算，保留脱敏和归属。原失败引用的完整链路已列为强制项。实际渲染路径未明确使用同一非法视图判定。 |
| A05 具名复验矩阵 | **已落实** | §10 实有 51 个唯一 ID。原 B 与 15.1～15.7、三场 App、原活动场次及 FI、原 REF 和历史回归均可定位。次数、预期终态、原断言、实际 MCP/SSE/DOM 证据及失败保留口径明确。证据分层没有改变阶段门禁。 |

### RF-01-005 通过方案复核

第六轮原证据中，FI-10 第三 Run 用旧人员和旧窗口转发，FI-11 用无关归档窗口转发，两者实收账本各有一次 HTTP 200。修订方案以明确绑定和失效取代历史回退，能说明这两个旧执行应在哪里被阻断。建议把 §4 已写明的时序要求落实为同一受控对照：旧任务尚未实际发送时发生换人，随后放行旧回调，账本为零；已经按旧任务授权送达的调用只归入原 Run。只核对 SSE 中模型建议参数或最终澄清文案都不足以证明转发为零。合法跨行起止、相对时间、同 Pending 补全和历史复用已列入矩阵，范围可冻结，无需加一般自然语言解析层。[原 FI 结果](round-06/acceptance/local-evidence/original/deterministic/fault-injection-results.json) · [实际 MCP 账本](round-06/acceptance/local-evidence/original/candidate-actual-mcp-calls.jsonl) · [现有活动授权路径](../../../agent-server/src/main/java/com/ac/agentscopeclient/mcp/ActivityTimePolicy.java:71) · [现有下钻模板](../../../mcp-server/src/main/java/com/ac/mcp/server/tool/activity/ActivityStatisticsTool.java:26)

## 尚未解决的方案问题

### RF-01-006 · 明确换选失效的事件与可见归属

§5.1 承诺“换选”会使旧跟随失效，§8 的修改只涉及 Host 和 Runtime 等源码。候选的 App 点击账户时只改变浏览器本地 `selected`，直到点击“继续分析”才调用 `updateModelContext`。服务端 `context()` 保存新的 context 也不递增 `app.revision`，旧的一次性令牌和已记住的选择分别检查现有 revision 和结果引用。因此只比较原 `revision`、`resultRef` 或当前账户值，无法覆盖未送达的换选，也无法保证已通知的 A→B→A 过程中旧授权一直失效。[App 换选及上报](../../../apps/fund-flow-app/src/FundFlow.vue:41) · [本地选中事件](../../../apps/fund-flow-app/src/FundFlow.vue:79) · [Host 上下文与令牌](../../../agent-ui-core/src/main/java/com/ac/mcpapps/core/McpAppService.java:150) · [追问恢复](../../../agent-ui-core/src/main/java/com/ac/mcpapps/core/McpAppService.java:208)

修订稿须选定并说明一种与原交互兼容的边界，并给出可执行断言。

- 若以 **Host 收到并验证的选择变更** 为失效点，沿用现有上下文通道和实例原子更新，显式撤销旧令牌及追问绑定，或检查随授权变动而更新的选择版本。本地高亮变化而尚未同步时，Q11/Q12 若继续使用上一轮获授权的样本，可见回答须明确是上一轮账户及快照。避免把上一轮样本当成当前浏览器选中账户。
- 若要求 **浏览器点击换选立即使旧跟随失效**，方案需列出复用现有 `updateModelContext` 的最小变更、服务端接收时点和送达失败行为，并把这一项受影响的 App 文件和交互纳入批准。仍沿用现有 Host/Bridge。
- 在既有 `APP-SAMPLE-BOUND` 的换选负例中分别证明，单纯本地换选的可见归属符合所选规则，Host 已接收 A→B→A 时旧令牌/追问授权不会恢复，重新授权的正例仍使用正确账户、范围并成功结束。仅分页而 Graph 授权快照不变时，写清它是否属于失效事件，避免用传输 revision 误判业务范围。

受控真实模型方案可以保留。它明确要求合法选择对最终可见解释有可观察影响、按同一快照独立对账，并用两种合法选择作对照。隔离方式只能用于已授权跟随分支。实施前须确认现有 Adapter 能满足实际模型参与、无新工具、瞬态状态清理和原终态；接不通就按方案停止。原 Q10 第三场的无依据模式仍是语义失败，首场 Q10 超时和未执行的同场 Q11/Q12 仍按原记录。凡限于新增开放推理的 BUS-01 事项可另议，这些既有 A05 责任继续留在 RF-01。[受控模式与终态](rf-01-closure-plan.md#52-真实模型对本轮用户可见回答的贡献) · [现有 Runtime 发布与会话输入](../../../agent-ui-core/src/main/java/com/ac/runtime/agentscope/AgentScopeAgUiRuntime.java:89) · [第六轮对账](round-06/acceptance/local-evidence/original/app-model-reconciliation.json)

### RF-01-007 · 使非法视图判定覆盖实际展示入口

§6 的可信引用原样保留、逐业务字段脱敏、完整字段预算和安全错误分支可以保留。§8 目前将变化放在 Builder、来源和错误映射附近，§10 的 `REF-007-SEC` 又要求非法或重复 `viewId` 不产生 Surface。候选源码在建 Observation 前将原始 `McpResult` 保存，`PresentationHint` 只约束模式和是否有视图。当前 `DefaultPresentationService.render/update` 在授权取数后按 ID 取第一个匹配项。若只从 Observation 里去掉违规 ID，直接提交存储结果中的该 ID 仍会进入当前视图选择，包括重复项选中第一个的情况。业务脱敏有进展，但原负例的实际渲染拒绝仍缺执行边界。[先存储后构建 Observation](../../../agent-ui-core/src/main/java/com/ac/richui/mcp/DefaultRichToolResultProcessor.java:76) · [展示契约构造器](../../../mcp-contract/src/main/java/com/ac/mcp/contract/presentation/PresentationHint.java:10) · [实际 Render/Update 选择](../../../agent-ui-core/src/main/java/com/ac/richui/core/presentation/DefaultPresentationService.java:58)

修订稿须明确，选择在接收合法候选视图时确定安全视图集，或在现有展示解析点共享同一项窄校验。两条入口都应拒绝非法或有歧义的 ID，保持安全错误且不回显未验证值。允许的合法 viewId、Render 和 Update 行为继续走原授权链；区分业务 ID 不合法与预算原因造成的合法可选项未展示。若需要修改 `DefaultPresentationService` 或接收校验所在的现有类，把这一处直接因果改动列入实施边界即可。原 `REF-007-SEC` 应包含同一已授权结果的合法正向对照，以及直接走 Render/Update 对非法或重复 ID 的拒绝，无新增或更新 Surface。无需改全局脱敏、ResultStore 键或线协议。

第六轮原引用须沿内置可信生成路径固定注入，使用同一值完成真实列表、存储、Observation、Agent 工具参数、授权 Result API、SSE 和 Edge Timeline。矩阵现已完整列入，也覆盖业务 canary、伪字段、极小预算、NONE/失败、零视图和自定义来源，建议原样保留。[原引用复现](round-06/acceptance/local-evidence/original/observation-reference-reconciliation.txt) · [内置结果存储与归属检查](../../../agent-ui-core/src/main/java/com/ac/richui/core/result/InMemoryResultStore.java:64)

## 建议冻结的实施范围与验收矩阵

实施范围保留四模块和现有依赖、AG-UI 协议及 SDK。005 只收敛应用层活动任务绑定并复用已有逐 Run MCP 钩子。006 保留现有样本计算、Host 授权及公共 Runtime 生命周期，仅修订获批的窄真实跟随、选择失效和发布边界。007 限于 Observation 可信字段及实际展示所需的直接校验点。构建文档仅修正 App 生成顺序。修订版没有纳入 RF-02 原生协议、RF-03 官方客户端，也没有约定新模块、通用业务规则、发布框架或全局记忆/重试重构。[实施文件边界](rf-01-closure-plan.md#8-实施文件和测试边界)

| 必须冻结的项目 | 次数及证据口径 |
|---|---|
| A01～A04、A06 | 原项独立验收，保留四模块、依赖、线格式和安全，先生成 App 再测试与打包，核对 JAR 和实际入口。 |
| A05 原 SDK | B 和 15.1～15.7 各 1，共 8，原断言与真实模型/MCP/SSE。B 的 Edge 另 1，不重复计 SDK-B。 |
| A05 活动与故障注入 | A/D 各 3，C/H/S 各 1，补日期两 Run 1 场，原下钻及兼容正负例。沿用第六轮 10 个 FI 运行分组，FI-02/03/04 同 Run，FI-10/11 旧/新各 1；记录实际工具账本与原终态。 |
| A05 原资金流 | Q01、Q07～Q12 三场，按原操作和问法。自动化、真实模型实际贡献、用户所见逐笔及授权范围独立对账均须满足。原失败保留，未达问法记未执行。另保留受控错误及正常对照，作为原场诊断和边界证据。 |
| A05 原引用和历史回归 | REF-007-ORIG 固定同值旧/新各 1，加 LIMIT/SEC 和真实展示拒绝。R01～R08、原 R09/R10、RF-01-001～004 的 SDK/Edge/HTTP/Host 回归保持。 |

以上按方案 §10 的 51 个 ID 记录共同场次及各断言，复用证据避免重复执行。正式执行前冻结候选及脚本哈希、原输入、实际真值、次数和通过条件。只有 A01～A06 全通过，且没有开放的阻塞或未执行的强制项，方可对该新候选出具独立阶段 PASS。原 FAIL、环境缺口和失败场次按原规则保留。[具名矩阵](rf-01-closure-plan.md#102-a05-执行矩阵及冻结规则) · [原验收规则](../ag-ui-refactor-acceptance.md#42-验收项)

## 需要用户单独批准的事项

1. 收口后的 005、006、007 及相应测试、构建文档，以及实施和下一次正式验收。若 006 必须调整前端现有上报行为，将这一项及兼容影响列入范围。
2. 006 的有限模型决策和程序样本解释对用户可见职责的调整，及隔离真实跟随模式。若要收窄原来合法的问法、减少真实模型参与、改变原正常终态或调整真实场次和断言，另列影响后专项审批。
3. 有实证支持时才审批 006D 对具体时限或重试语义的变动。模型端点、传输或数据范围变更亦须批准。BUS-01 立项、现有阻塞责任延期或迁移、任何强制门禁变更均单独审批。
4. RF-02 准入需另获精确新候选独立 PASS，实际启动仍须用户授权。

**最终方案审查结论 REVISE。** 本轮新增第二次审查报告，首次审查、方案原文、验收规范和历史门禁均按原件保留。第六轮阶段门禁继续有效。

