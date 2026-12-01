# RF-01 阶段收尾方案

**方案 v1.2 · 待第三次定向方案审查及用户审批。** 第二次独立方案审查结论为 REVISE。本次补齐 006 的选择授权生命周期及 007 的实际渲染校验。第六轮独立门禁继续有效；本次仅核对 Git、方案哈希、源码和历史证据。

## 1. 版本、工作区及门禁

| 字段 | 核对结果 |
|---|---|
| 阶段 / 开发分支 | RF-01 / refactor/rf-01 |
| 锁定 baselineSha | 2f0c2816d8834f36e895d6e330c3223337b95d10 |
| 第六轮实际验收候选 | ca186eb6bc7056a837c5c2cbe34f0945df2db97c |
| 当前工作区 Git HEAD | ca186eb6bc7056a837c5c2cbe34f0945df2db97c |
| 当前文档治理 HEAD / 状态 | 当前没有单独文档治理提交。Git HEAD 与实际代码候选相同；治理只在工作区文档。AGENTS.md v1.1、任务书和归档索引是原工作区已有未跟踪材料。baseline.md 已跟踪。开始时源码和暂存区无改动。 |
| 祖先检查 | 基线至候选、候选至 HEAD 的 merge-base --is-ancestor 均退出 0，候选与 HEAD 的提交差异为空。 |
| latestReviewRound / 独立门禁 | 6。 FAIL，gateExitCode=1，nextStageAllowed=false，nextStageId=null。A01～A04、A06 通过，A05 失败。 |
| 缺陷 | 001～004 已关闭。005 OPEN、006 REOPENED、007 OPEN，均为 P1。 |
| 正式交接根 | 用户原始工程工作区中的 docs/refactor/。旧绝对路径按本地迁移清单映射。 |

[锁定基线](../baseline.md) · [阶段总结](stage-summary.md) · [缺陷台账](defect-register.md) · [第六轮门禁摘要](round-06/acceptance/gate-summary.json) · [第六轮原件入口](round-06/acceptance/README.md)

## 2. 原始目标完成情况

| 原目标 | 已验证进展 | 收尾口径 |
|---|---|---|
| 移除 Spring AI Alibaba Runtime | SAA 模块、活跃入口与专用依赖已清理。独立 MCP Server 的 Spring AI MCP Starter 保留。 | 复验三个消费模块依赖树、现行入口及产物。 |
| 保留 AgentScope v2 | AgentScope Java 2.0.5 和既有 Adapter，原真实模型 SDK 8/8。 | 保持现行运行方式、AG-UI 事件名及线格式。 |
| 四个 Maven 模块 | 后端由 12 个收敛为 mcp-contract、agent-ui-core、agent-server、mcp-server。 | 保持依赖方向，具体业务由应用层负责。 |
| 保持 AG-UI、Rich UI 和 MCP Apps | 十类 Renderer、同轮 Surface 更新及常规下钻已验证。活动授权绑定、特定引用下钻与资金流继续分析仍阻塞 A05。 | 先复验三个失败原件，再跑 A05 全量。 |
| 为 RF-02 准备 | core 有可选运行政策、工具前置点和共享结果处理。 | 等 RF-01 独立通过后再决定原生协议路径。 |

[原实施任务书](../ag-ui-refactor-implementation.md) · [原独立验收任务书](../ag-ui-refactor-acceptance.md)

## 3. 六轮架构演进

| 轮次 | 开发变化 | 独立结论 |
|---|---|---|
| 01 | 删除双 Runtime，合并协议、富结果、App Host 和 AgentScope Adapter。 | FAIL，登记 001～004。 |
| 02 | 修复同轮 Surface 更新、先 Surface 后文本的覆盖、活动闭区间和现行入口引用。 | 首次 BLOCKED，同候选补测 FAIL。001～004 关闭，登记 005。 |
| 03 | 明确统计工具必填闭区间、零行结果返回 NONE。 | FAIL，模型日期来源仍不稳定，登记 006。 |
| 04 | 分开活动总次数与分组数，程序按选中账户、币种、方向计算样本。 | 005 当轮关闭，Q12 漏逐笔方向及小计。 |
| 05 | 把确定性交易事实放到用户回复前部，后接模型解读。 | 006 当轮关闭，005 在原 A 问句重现。 |
| 06 | 增加可选 per-run guard 和应用层时间窗状态，MCP 前置校验并绑定端点。 | A05 FAIL。FI-10/11 确认绑定有漏洞，006 重开，007 新登记。 |

保留结构、授权边界、Surface 修复和准确统计。活动全文分类、Host 内资金流识别及直接透传自由模型解读属于需要收敛的复杂度。[六轮开发、验收及补测索引](stage-summary.md)

## 4. RF-01-005 · 按对象与活动任务绑定时间

### 4.1 已复核的根因

FI-10 先查询旧人员，切换人员并等待时间，再请求“沿用刚才的时间范围，查询这位人员的活动明细”。ActivityTimePolicy 同时保留 pending 和旧 confirmed，samePerson 允许 null 与旧人员匹配，工具钩子只改写日期。实际 MCP 仍查询旧人员及旧时间窗，账本 id 7，HTTP 200。FI-11 将独立分句的材料归档日期用于活动查询，账本 id 8，HTTP 200。合法日期的语法并不能证明业务归属。第六轮故障注入为 8 通过、2 失败，原 A/D 澄清和其它正例通过。[原始故障注入](round-06/acceptance/local-evidence/original/fault-injection.md) · [逐 Run 记录](round-06/acceptance/local-evidence/original/deterministic/fault-injection-results.json) · [实际转发](round-06/acceptance/local-evidence/original/candidate-actual-mcp-calls.jsonl)

### 4.2 信任边界与优先级

每个活动状态绑定可信 RunScope 中的 tenantId、userId、threadId，加规范人员 ID、活动用途、该用途的注册 server/tool 集、时间起止 UTC Instant（含端点）、确定的时区来源、任务版本和有效期。人员可来自当前用户明确且唯一的业务 ID，或已经存在、由服务端核验且适用于当前任务的业务对象引用。当前纯文字 Chart 下钻没有这种引用证明，按下述新输入规则处理。无 ID、多对象未选定、仅说“这位人员”时保持未知，不能用历史人员补齐。

按以下顺序取可信时间：

1. 当前用户明确绑定给本次活动查询的区间优先。支持同一参数组的带偏移 ISO 时间、明确起止字段、完整日期和已有有限相对时间。参数组可跨行和标点，两端点必须明确属于同一活动任务。以业务动作和对象、明确的活动时间限定或成对参数组为锚。无额外任务的单一活动请求可接邻近的完整时间组。两个均有定义的任务按各自绑定，多个候选活动范围或无法区分任务时询问目标和起止。仅日期词、物理位置或解析出两个合法日期均不足以授权。
2. Pending 只接收对当前澄清问题的补充。只补整段时间或给出被询问的单个端点时，沿用已验证的待办人员和目的。先识别是否改人、改用途或声明另一时间语义，再考虑补全。输入仅有补参且原待办人员未知时，继续询问人员。多轮端点只在同一任务版本内合并。
3. 历史窗只由用户明确复用，且当前明确人员与已确认人员相等、活动用途相容、注册工具允许、上下文未过期且没有新待澄清任务或参数冲突。采用统计到同一图表范围的活动明细等已验证相容关系，禁止跨人员或跨用途借用。新明确区间与旧窗竞争时按第一条重新确认，冲突的两个当前条件要求澄清。

使用现有可信时区处理边界。显式时间偏移和明确时区按既有规则解释，日期粒度仍经时区转成含端点的 UTC 范围。拒绝时区冲突、无效日期、反向范围和 DST 歧义。没有获批的业务默认窗。客户端传来的 history、state、Context、可伪造的上次选择、query/tool 别名或模型自报来源不建立授权。

### 4.3 状态转换和实际 MCP 检查

| 事件 | 转换 | 实际执行 |
|---|---|---|
| 当前目标明确、范围完整可靠 | 以该次请求绑定替换为 Confirmed，生成该版本的 Run guard | 只执行相容活动工具；以可信元组校验参数。 |
| 当前活动目标明确但缺一端或两端 | Pending 只持有该任务明确的部分，清除旧 Confirmed | 对缺项进行澄清，实际 MCP 0、Surface 0，正常终态。 |
| 当前目标未知或日期业务归属含糊 | 清理可被误承接的旧授权，保留待明确条件 | 询问人员或日期用途；实际 MCP 0。 |
| 同一 Pending 得到有效单端或完整回复 | 核对任务版本，补齐或继续 Pending，齐全后转 Confirmed | 恢复原活动意图。仅完整绑定可转发。 |
| 明确合法历史复用 | 核对同人员、相容用途、无 Pending、版本及有效期 | 绑定同一窗口及本次用途允许的工具。 |
| 人员/用途切换、上下文过期、进入无关任务、不可解冲突 | 旧授权失效。新请求按新版本处理 | 任何旧版本 guard/回调不能再改变新任务的状态或借用旧窗口；正在执行且已送达的调用只记录，不能据此为后续 Run 授权。 |
| 明确未按日期筛选的热力图或指标 | 仅在当前对象明确且确属获准无筛选用途时授权对应工具 | 不写入时间窗。不可作为带日期任务的替代。无关 MCP 工具沿用既有路径。 |

维持现有本进程、有界、按线程的 Pending/Confirmed，不扩大持久化。本轮以当前已准备 Run 的任务版本做 compare-and-set；晚到的 onBlocked、旧 scope 回调及线程清理不能误写新任务，前置授权和实际发送之间保留版本核对。保留 AgentScopeRunPolicy、McpGuard、AgentScopeRunContext 及 AgentScopeMcpTool。业务校验仍在 ActivityTimePolicy，ActivityTimeWindow 只解析已绑定片段。删除未知人员通配、旧 Confirmed 与新 Pending 并存的回退、全文枚举归档/示例词的做法。避免新关键词表或通用时间语义解析层。

**下钻。** 现有 Chart 使用实际授权结果的 resultMeta.attributes 和选中维度拼出明确人员、城市、日期的活动明细请求。把这些内容作为完整的新用户输入独立校验，允许已确认的“该人员的活动明细”用途。按钮自报“沿用此图”不证明有旧图权限。如果请求只含引用措辞或缺关键参数，按上述历史复用规则或澄清处理。浏览器复验从源 Chart 的当前用户授权 Result API 读取数据和元信息，记录点击城市、源人员和区间，比较实际第二条 Run 和 MCP 实收字段，验证其关联、同线程新 Run 与 Timeline。现有下钻模板、SDK 和 Renderer 保留。

**实际转发。** 在 AgentScopeMcpTool 调用 invoker 前，以注册表提供的 server/tool 和实际 schema 映射具名及位置参数。校验 RunScope、任务版本、用途、人员，图表明细还比对已绑定的选中城市。对象、工具或城市不一致以及必需参数 schema 未知时拒绝；可信日期可规范写入实际参数，去除游离的日期别名。实际发出的 person/city/start/end 必须与批准元组一致，SSE 提议参数不算执行证据。保留正向对照证明账本可观察。FI-10/FI-11 的违规子 Run 必须在有真实 MCP Server 的环境呈现上游零转发、零 Surface、唯一正常澄清终态。

## 5. RF-01-006 · 有证据的资金流继续分析

| 类别 | 第六轮证据 | 责任 |
|---|---|---|
| 006A 确定性业务事实 | 七处已输出的事实区和五项投影探针正确。 | 保留所选账户、独立逐笔、IN/OUT/INTERNAL、币种和金额。继续覆盖截断、空样本、不同账户与精确小计。 |
| 006B 完整呈现 | 第四轮 Q12 漏字段，第五轮前置程序事实；第六轮事实区完整仍有超时或错误解读。 | 事实区及用户可见解释、唯一正常终态继续逐问校验。 |
| 006C 开放推理与输出 | 第三场 Q10 自动化通过，模型声称“小额多频汇入 + 大额集中汇出”。实际只有两笔入、两笔出，混合币种，缺判定阈值、足够样本与汇率。 | 这是原 A05 样本口径违约，留在 RF-01。BUS-01 仅建议增加有证据的模式、因果或用途推理。 |
| 006D 稳定性 | 第一场 Q10 超时，Q11/Q12 当场未执行。三场 App 自动化 2/1，逐问业务对账 5 通过、2 失败、2 未执行。 | 真实正常场次必须按原规则完成。诊断与有证据的针对性处理留 RF-01。 |

### 5.1 样本资格与确定性计算

入口以服务端注册的资金流 App 来源（当前 knowledge:kg_fund_flow_graph）、当前主体和 thread、有效 App 实例、服务端确认的账户及已授权的 Graph 快照为资格。Q10 消费现有一次性 appFollowupRef；Q11/Q12 只恢复同一线程上一次成功消费时建立、且仍匹配当前授权快照的样本。另一 App、普通聊天、客户端自报 App 标识或选择史、仅有 transactions 数组、固定问句匹配及模型自由声明均无授权效力。既有文本匹配只帮助判断追问意图。

沿用 SelectedTransactionSample：对快照中 source/target 与选中账户相交的交易投影，用它相对于选择标记转入、转出和选择内划转。以 BigDecimal 按币种、方向准确统计所展示样本，缺金额/币种标明并排除在相应金额小计外。显示授权快照中匹配数、实际展示笔数（上限 20）、过滤条件、时窗带时区、逐笔 ID/时间/金额/币种/方向与小计。根实体只记为来源，分页或筛选后不能当完整账目。没有实际汇率和依据不能跨币种合计或比较。事实由真实数据计算，方案及测试中的冻结示例仅用于对账。

#### 5.1.1 选择同步与跟随授权生命周期

以 **Host 在服务端原子确认选择** 为授权变更点。浏览器点击账户即通过已有 AppBridge updateModelContext 和 Host /context 同步。键盘选择走同一入口。用户可见的“当前账户”与“继续分析”以确认结果为准；待确认的本地高亮须标为待同步。首次进入、重新载入或结果替换后，在当前授权 Graph 上同步有效选择；不在新 Graph 中的账户清空。筛选提交、展开或刷新如会替换 Graph，发请求前暂停当前选择的跟随；筛选输入框的草稿只表示未应用条件。纯明细分页只读相同 Graph 的子集，既有代码会推进传输 revision，但不会替换 Graph 引用及作用域；该操作本身不撤销已授权 Graph 样本，也不能把新载入的明细页并入样本。已应用筛选或其它操作一旦替换 Graph 快照，即使账户相同也撤销旧授权。事实中的筛选、范围及时间只取授权 Graph。

| 状态或操作 | 服务端和浏览器边界 |
|---|---|
| 服务端确认 | 在现有 App 实例原子更新内核验主体、来源、活跃状态、Graph 结果的授权和有效期、当前 Graph 上的账户成员关系。复用 revision 检查请求针对的 App 快照；新增实例内不可回退的 selectionRevision 表示选择授权代次。有效选中账户变化、清空、Graph 替换均推进代次；幂等重送同一已接受请求不另推进。旧确认请求须匹配前一确认代次及请求针对的 Graph，遇到冲突返回当前状态并要求刷新确认。 |
| 建立、消费与恢复 | 在现有 /followups 下，核验请求携带的 Host 确认标记与当前选择一致后才签发一次性引用。将租户、用户、thread、App 实例、原 Run、规范账户集合、Graph 的 ResultRef 与 ResultStore 作用域、selectionRevision、期限绑定到同一份记录。Q10 在实例锁内校验并消费一次性引用，再从该快照生成样本和同线程恢复记录。Q11/Q12 核对同一授权元组及实例、快照、恢复记录的期限。跟随请求中的确认凭据仅供服务端关联和比对，不能创建或恢复授权。 |
| Pending、失败或并发 | App 等候 Host 确认才提交可操作的选择；同步失败保留明确的未确认状态，引导刷新或重选。Host 将换选和可能替换 Graph 的操作串行化并关联对应回执；提交跟随前及收到签发响应后都复核当前回执，一旦操作待确认，清除本地可用于后续请求的确认凭据，迟到回执也只能更新其仍有效的请求。示例聊天只在同线程有唯一可用的当前确认时，自动携带 Host 返回的确认标记到既有 forwardedProps；停用或缺失标记时，账户跟随回合要求重新确认，普通聊天照常。服务端再次核验标记、主体和完整快照元组；过期、缺失、冲突或旧标记均不得自动回退到上次记录。服务端无法观测未送达的本地草稿，此时界面必须将其保持为未确认，且任何已启动的旧回合只能标明自己消费时获准的账户和快照。 |
| A → B → A、关闭或过期 | Host 确认 A→B 后，第一次 A 的令牌和恢复绑定失效；再确认 B→A 是新代次，即使账户值与 Graph 引用均相同，旧记录也不会复活。新 A 重新签发一次性引用，消费后才建立新的后续恢复记录。关闭、过期、撤权或快照不再可用时，签发、消费和恢复均拒绝。服务端在同一实例边界排序状态变更与授权读取：变更先到就拒绝旧授权；已原子消费并进入旧 Run 的事实只属于当时快照，不会写入新代次的恢复记录。 |

后续问题默认使用**当前仍有效且已经消费建立跟随的授权快照**。Q11 的“刚才”在原三场仍连接同一已授权快照。若快照已失效，既有消息正文可保留为明确标注的历史分析，不能再授权读取、重新传给模型或把历史样本解释为当前账户。可见事实标明账户和对应快照的筛选范围或时点，沿用既有事实展示和 Run 生命周期。若确认标记不匹配，使用现有可理解的安全提示要求从 App 重新发起，未经授权的样本不进入模型。

前端最小改动限于 FundFlow.vue 的同步触发和待确认状态、McpAppPart.vue 现有 Bridge 回调的回执与请求排序、示例 frontend/src/App.vue 同线程聊天的确认标记透传；必要时只扩展既有 MCP Apps 回调类型。通过现有 Host 将已确认标记交给示例聊天，不改 iframe 能力、SDK reducer、Renderer、AG-UI 事件或通用消息格式。此交互和文件边界须获单独批准。[App 本地选择](../../../apps/fund-flow-app/src/FundFlow.vue#L41) · [现有 Host Bridge](../../../packages/agent-ui/src/components/McpAppPart.vue#L67) · [示例聊天](../../../frontend/src/App.vue#L80) · [服务端上下文与旧恢复](../../../agent-ui-core/src/main/java/com/ac/mcpapps/core/McpAppService.java#L150)

### 5.2 真实模型对本轮用户可见回答的贡献

**拟采用，待单独批准。** 同一个外部 AG-UI thread 内，Q10～Q12 均由真正的 AgentScope ReActAgent 和批准的真实模型理解原问法，结合本轮授权样本选择解释重点。程序保留完整事实区，同时根据模型返回的**一个有限解释选择**生成可见的“样本解读”。建议使用三种体现实际意图的选项：汇总各方向、解释取样范围、解释逐笔币种与方向。可以带同一快照中已经给出的行/小计索引供解释排序，程序校验选项与索引、行数和权限。模型不填金额、币种、方向或事实值，不获得超出样本的材料。以有上限的单条机器格式响应实现，未知选项、冲突引用、超长或附带自由断言均不给予成功解释。使用现有 AgentScope 2.0.5 的 ReActAgent、配置的 Model、Toolkit 和 InMemoryAgentStateStore，可先验证既有 Agent/Adapter 调用行为。不得将标准问句与固定选项硬绑定、以无关模型调用充数，或让程序从原问句直接生成全部最终解释后把模型当旁路。试验用同样样本、不同合法模型选择，验证用户实际看到的解读重点随之不同而金额事实一致。真实场次须观察到模型完成、合法选择经验证并实际参与生成可见解释。

每次获准样本跟随使用同一配置的真实 Model 与既有 Adapter/Run 路径，在该业务分支用一次性无工具 ReActAgent 或等效的现有 SDK 隔离执行方式。禁用元工具和自动恢复待执行工具，忽略客户端对该模式提交的工具，不能产生新 MCP 操作或 Surface。仅发送最新原问题和本轮重新授权的样本/范围，内部使用一次性内存状态，经成功、失败或取消就清理；沿用外部 RunScope、threadId、runId 和授权，不改全局记忆。外部会话的连续性由 Host 在每次实际追问中重新核对并恢复当前选择及样本来保证。未经校验的模型文字不进入普通 AgentStateStore、长期记忆、后续请求历史、用户消息、活动日志面板、SSE、工具副作用或可公开日志。后续事实只从当前授权快照及既有选择记录恢复，必要时可带经过验证的解释选项，不传递原模型正文。用恶意决策后的同线程追问、普通聊天、另一 App、换选/版本变化、引用重放和跨租户/线程验证这一约束。

### 5.3 事实发布、消息生命周期和异常

McpAppFollowups 和 AgentScopeAgUiRunHandler 把已授权事实和这条窄执行选择交给现有 AgentScopeAgUiRuntime。仅该分支在 Agent 真正启动后，用既有 RuntimeEventSink 和 AgUiEventTranslator 发送权威事实，框架帧保持已有 RUN_STARTED、正常文本消息事件和当前 messageId。待模型真实结束且有限选择校验通过，把由该选择和可信样本生成的解读追加到同一消息，先关闭文本再发布唯一 RUN_FINISHED。只映射既有允许的状态、错误和取消。未经验证的流式文本、reasoning、tool args 和调试详情应在 Runtime 发布入口拦截，不能通过浏览器活动/日志投影或 App 回调外泄。不得把 Adapter 的原始成功终态提前转发；先校验受控结果。无效选择、模型/工具失败、时限和取消仍走现有错误/取消语义，成功端始终只发布一次。事实已发布但模型失败时，保留事实与安全错误文案，回合判失败。受控模式之外的普通 Run 与其它 App 保持现有行为。

上述只修改资金流已授权跟随的窄分支和装配，复用现有生命周期、终态去重和协议，不引入通用 App 发布 SPI、语义验真框架、模型裁判或全局记忆改写。限制工具或临时 Agent 隔离若不能在现有 Adapter/模型上实现，先报告影响并暂停，不以备用的无模型方案继续测试。改变原真实进入/完成条件、减少真实模型参与或改变用户解释产品口径均须单独批准。BUS-01 可以另行提议迁出专用投影、记录和业务提示，core 保持授权、revision、沙箱、一次性引用和通用事件。任何既有阻塞仍按原契约留在 RF-01。

### 5.4 Q10 超时归因及本轮处置

从原首场 SSE 重算，RUN_STARTED 至唯一 RUN_ERROR 为 **120.015 秒**，247 个文本内容事件，末段约在 **119.987 秒**，本 Run 工具起始事件 0。此前十次直接 App 查询均 HTTP 200，页面错误为零。AgUiController 对执行完成 Mono 的总超时 PT2M 先触发，应用随后中断仍在读取的模型 HTTP 流，取消日志吻合。持续输出排除“从未收到模型文本”；证据未指向 MCP 先阻塞、SSE 先断、浏览器等待先到期或 Agent 工具重试，但服务端生成慢、网络和输出长度各自的影响尚无法区分。

本轮**不预设修改全局超时或重试**。006C 的窄机器输出预计减少无界文本，但这不是超时修复的证据。用短时限可控 fixture 区分迟到终止、停滞、持续 token 但超总预算、模拟 MCP 慢和客户端断流，核对首末 token、模型完成/取消和实际 MCP 时间、Runtime 截止、唯一终态、事实保留、恢复与下一 Run。不在日志写入模型输入、原正文或敏感信息。真实三场按原冻结次数一次执行并保留失败。只有能明确归因于现有 Runtime 或本次业务分支执行预算时，提交最小修正与兼容性影响后另批。若仍未定位且真实正常场次失败，006D 继续阻塞，暂停。原首场失败及未执行的 Q11/Q12 保持原记录。

[第六轮专项](round-06/acceptance/local-evidence/original/specialty-review.md) · [可见事实对账](round-06/acceptance/local-evidence/original/app-model-reconciliation.json) · [首场超时日志](round-06/acceptance/local-evidence/original/real-app-1.log)

## 6. RF-01-007 · Observation 的可信字段和预算

ResultStore.save 能保存原始合法 UUID，Builder 把业务文字与系统字段合并后再次脱敏，破坏了尾部分段。确定性 Chart 下钻已调用实际列表，Agent 只收到损坏值，ui_render 随后未生成 Timeline。原脱敏器 blob 和全文脱敏都存在于基线。[原失败值、探针及基线对照](round-06/acceptance/local-evidence/original/observation-reference-reconciliation.txt)

| 输出来源 | 准入与处理 |
|---|---|
| 默认 ResultStore 及内置 UUID 生成器 | 仅当前 DefaultRichToolResultProcessor 内部调用 save 得到、属于当前 Run/工具并由服务端生成的类型化 ResultReference 进入系统槽。内置 UUID 的来源由受控生成路径确立，不靠字符串长得像 UUID。校验单行、安全机器标识和当前长度限制，原样保留该合法 UUID，即使字面匹配业务手机号规则。 |
| 自定义 Store/生成器 | 只有明确在服务端装配、生成不透明标识而不读取业务内容作为标识的路径可发布。要求单行、1～200 字符、安全机器标识、实际注册的唯一结果键，默认额外校验经过敏感文本处理仍逐字一致，否则以安全配置/工具错误拒绝。不能只声明 UUID 格式来获得内置生成链的豁免。若自定义 Store 无法证明生成来源，保持关闭保护槽或安全失败。验证现有测试生成的合法短 ID。 |
| viewId | 从当前结果的 PresentationHint 读取，按 §6.1 统一校验。推荐与实际 Render/Update 仅使用同一结果内合法且唯一的原值。title、description、type/subType 的展示文本仍按业务字段处理。 |
| 其它系统字段 | 固定字段名、服务端可枚举模式、经过类型校验的布尔和数字可直接格式化。受限语法之外的摘要、视图标题、业务错误码/文案、亮点、MCP 原文及 metadata 均按不可信文字逐字段处理。 |

在现有 Builder 中按系统槽与业务段分开组装。只有内部可信参数可以构建系统槽，禁止从正文回读 resultRef/viewId。逐字段先脱敏再限长，再转义换行及分隔符并附加业务标签，不给伪造系统行留下位置。最终只校验长度，不二次全文脱敏。SensitiveTextSanitizer、BoundedText 及其它业务脱敏调用保持。

| 预算或结果 | 判定 |
|---|---|
| 默认 4,000 Java 字符、最多 3 视图 | 先预留可信引用行、必要分隔符、需要展示时至少一个完整 viewId 与原使用提示。剩余额度用于业务文案及其它完整视图，按既有顺序或已定义优先级取整项。引用只允许完整出现。 |
| NONE、失败结果 | NONE 无视图及 ui_render 命令，保存结果存在时只保留完整有效引用。业务失败沿用原失败状态/可重试语义和有界脱敏文案，无强制展示；既有有效错误引用需完整，预算不够明确按下述错误处理。 |
| 显式 maximumViews=0 | 原类型允许零，修正当前仍会写“必须选一个”的空列表。NONE 或配置明确关闭的可选推荐可转成有界摘要及完整引用，不发渲染命令。REQUIRED 不能宣称已满足，按配置冲突报告安全工具失败。原 A05 正例仍在默认启用展示配置验证，不能用此开关跳过。 |
| 本应展示但无合法视图，或预算连必要标识/提示都放不下 | 返回现有可识别的安全 MCP/结果错误，无截断引用、无相应 Surface、无成功展示命令。可选描述可以丢弃，必需标识不允许半截泄漏；极小预算连错误字样都装不下时走既有工具错误帧而非非法 Observation。 |
| 非法、过期、伪造或越权引用 | 非法生成值和无安全出处在发布前失败。UI/Result API 继续按既有 Store/Presentation 校验实际拥有者、租户、线程、Run、期限与 viewId，拒绝不存在、过期或跨主体数据，错误不回显未经验证的值。 |

技术范围集中 DefaultObservationBuilder 及直接取证/错误处理点。若 Builder 不能区分 store 来源，优先在现有 DefaultRichToolResultProcessor 持有的配置或 InMemoryResultStore 生成边界就地确认来源再传内部信息，不改公共引用协议、MCP schema 或授权键。固定原失败值的测试在内置 UUID 生成源上用测试夹具替换随机 UUID，保留生产 ResultStore、Builder、Agent、ui_render、SSE、Timeline 路径；不对原值在生产留白名单，不以宽松自定义策略代替验证。仅当需可注入的测试入口时，提议在 UuidResultReferenceGenerator 加最小包内注入点且默认生成行为不变。保留全局脱敏、授权、非法视图和预算复验，见下文固定子矩阵。

### 6.1 推荐和实际执行共用视图校验

将窄校验集中在现有 PresentationValidator，由 Builder 获取可推荐候选，由实际展示服务在授权取数后按相同规则解析目标视图。两处采用同一套视图 ID 字符、敏感性和重复检查，避免策略漂移。检查原始 viewId 为 1～120 字符（沿用 Builder 原候选上限），仅含 ASCII 字母、数字或点、下划线、连字符、冒号，且至少包含一个字母或数字。现有敏感文本处理若会改变此值，也判为非法。不得裁剪、归一化或替换后再匹配。按精确、区分大小写的原 ID 检查在**同一结果的完整视图集**中恰好出现一次。重复组的全部候选均不可选，即使顺序不同或内容一致。独立的合法唯一视图仍可用。MCP 名称、标题、提示或模型自报均不能替代匹配；拒绝非法、未知和歧义 ID，安全错误不回显未经验证的值。保留现有展示类型、字段、数据形状等校验。预算只决定可推荐合法视图的数量及文案，预算省略的合法可选视图仍可按实际执行条件使用。

- **DefaultObservationBuilder** 在字符预算和视图数限制之前过滤非法与重复候选；预算与没有合法视图的处理沿用第 6 节。业务文本继续逐字段脱敏。原引用可信来源及预算规则继续适用。
- **DefaultPresentationService.render** 在现有 ResultStore 归属及有效期检查之后，替换当前按 ID 取首项的选择。校验目标成功后才映射并注册 Surface。直接调用服务或通过 ui_render 传入未推荐的非法、未知或重复 ID 都返回安全错误，且不注册 Surface、不发 ui.surface.create。
- **DefaultPresentationService.update** 在现有 Surface 同 Run 归属检查与新结果授权检查之后，于现有原子替换回调中使用同一解析和校验；映射和兼容检查通过才提交替换。直接调用服务或通过 ui_update 提交无效 ID 时，旧 Surface、dataRef、components、revision 和有效期保留，不发 ui.surface.update 或其它成功更新信号。合法唯一视图继续沿现有链路完成替换并发布事件。

两种工具当前在 PresentationService 成功返回后才发布对应事件，保留该顺序。仅在现有错误映射不能安全呈现失败时触及工具错误分支，保留原线格式、ResultStore 授权及运行终态规则。[现有 Builder](../../../agent-ui-core/src/main/java/com/ac/richui/core/observation/DefaultObservationBuilder.java) · [共享校验点](../../../agent-ui-core/src/main/java/com/ac/richui/core/presentation/PresentationValidator.java) · [现有实际入口](../../../agent-ui-core/src/main/java/com/ac/richui/core/presentation/DefaultPresentationService.java#L46)

## 7. 架构处理清单

| 处置 | 范围 |
|---|---|
| 保留 | 四模块及 AgentScope v2、已有 AG-UI 线格式、Surface 顺序和更新、真实 MCP、十类 Renderer、授权结果及隔离沙箱、闭区间/空窗/正确统计、可选 AgentScopeRunPolicy 和 per-run 调用前置点。 |
| 精简 | ActivityTimePolicy 的全文启发式、历史回退和空对象通配；ActivityTimeWindow 只处理已明确归属的时间；Observation 分槽限长，业务字段继续脱敏。 |
| 应用层职责 | 活动对象、时间及任务绑定，资金流的样本事实、允许解释范围和选择语义。core 只运送通用授权与内容。 |
| BUS-01 草案 | 有证据门槛的开放业务推理、阈值与汇率依据、业务质量及弹性评估、资金流 Host 解耦。任何影响现有强制项的转移均须审批。 |
| RF-02 | 原生 AG-UI Adapter/Starter 决策、原生事件和标识、标准序列及互操作。 |
| RF-03 | 官方 TS Client、Vue SDK 和现行 reducer 的系统化整理。 |
| RF-04 | 持久化、断线恢复、多副本和冷 Docker 构建。 |

## 8. 实施文件和测试边界

下列只安排经批准后的实现。app 指 agent-server/src/main/java/com/ac/agentscopeclient，core 指 agent-ui-core/src/main/java/com/ac；测试使用对应模块既有 src/test/java 树。

| 归类 | 最小改动 |
|---|---|
| 005 必改生产文件 | app/mcp/ActivityTimePolicy.java、app/mcp/ActivityTimeWindow.java。复用 AgentScopeRunPolicy、McpGuard、AgentScopeMcpTool、AgentScopeRunContext 的通用入口和签名。ActivityStatisticsTool、ChartRenderer 和 ActivityService 现有模板及闭区间只复验。 |
| 006 单独审批后必改 | core/mcpapps/core/McpAppInstance.java、McpAppService.java 保存并检查授权代次与快照；core/mcpapps/web/McpAppsController.java、McpAppFollowups.java 接续现有同步回执和跟随核验。apps/fund-flow-app/src/FundFlow.vue、packages/agent-ui/src/components/McpAppPart.vue、frontend/src/App.vue 只改 §5.1.1 的同步及回执透传，必要时在 packages/agent-ui/src/mcp-apps/client.ts 或 types.ts 补既有回调类型。core/runtime/agentscope/web/AgentScopeAgUiRunHandler.java、core/runtime/agentscope/AgentScopeAgUiRuntime.java 承接窄执行和发布；复用 app/config/AgentScopeRuntimeConfiguration.java 装配实际 Model 和一次性 Agent，必要时只调整 core 现有 AgentScopeRichUiConfiguration.java 接线。SelectedTransactionSample 算法和公共 Host 权限保留，优先保持 application.yml 全局提示。没有归因及专项批准前，AgUiController.java、总时限及重试保持现状。 |
| 007 必改生产文件 | core/richui/core/observation/DefaultObservationBuilder.java、core/richui/core/presentation/PresentationValidator.java 和 DefaultPresentationService.java。按实际需要仅补同包 ObservationPolicy.java、core/richui/mcp/DefaultRichToolResultProcessor.java 或 core/richui/core/result/InMemoryResultStore.java 的直接来源确认和错误映射。固定原值若需注入点，只考虑内置 UuidResultReferenceGenerator 的包内测试入口。AgentScopeUiRenderTool、AgentScopeUiUpdateTool 优先仅补调用链验证，如有已证实的安全错误缺口，仅补现有错误分支。保护原引用格式与契约、BoundedText、全局脱敏器和授权路径。 |
| 005 必增回归 | 扩充 ActivityTimeGuardTest.java 及现有独立故障注入。保持原全组，尤其 FI-10/11、兼容输入、补参、同人复用、过期与旧回调、下钻人员/城市/区间及实际 MCP 零/正转发。 |
| 006 必增回归 | 扩充 SelectedTransactionSampleTest.java、McpAppServiceTest.java、AgentScopeContextDeliveryTest.java；在 McpAppServiceTest 中补同快照换选、ABA、直调与状态竞争对照；用独立浏览器桥接夹具核对回执 pending、失败和错序。在既有事件测试和独立实际 HTTP 夹具补决策真假、可见内容和下一轮隔离、超时及终态。原 live.spec.ts、Q10～Q12 问句/断言只读取原样执行，附加对账脚本放独立证据。 |
| 007 必增回归 | 扩充 DefaultObservationBuilderTest.java、DefaultRichToolResultProcessorTest.java、PresentationValidatorTest.java、PhaseTwoPresentationTest.java 及既有 AgentScope 富结果契约测试。用同一授权结果对照推荐、直接 Render/Update、ui_render/ui_update 与事件、注册表副作用。保留授权、脱敏和极限预算测试。独立浏览器夹具固定原值覆盖列表查询至 Timeline。 |
| 必修正文档 | docs/测试与交付.md 的 clean → App build → test/package；核对现行 README 入口，有事实错误才更正。实施和独立复验报告按实际轮次另存。 |
| 禁止修改 | 模块、依赖版本/锁文件、原协议事件名及 schema、SDK/Renderer 架构、ResultStore 归属、沙箱、历史规范/门禁和原断言；不建设通用业务规则、时间语义或资金分析框架，不新增模块或无关迁移。 |

预计文件以批准后的最小差异为限。超出时先说明已证实的直接因果与兼容影响。本次方案修订不实施表中源码、测试或使用文档变更。

## 9. 文档治理与构建

- 逐文件复核 **1,665** 个归档原件的大小和 SHA-256，全部匹配。还有清单预先记载的 **187** 条排除/缺失项，未由新证据替代。七份历史门禁原件与公开摘要的哈希、候选及关键判定一致，覆盖六轮与第二轮补测。冻结 v1.0 三项哈希一致，工作区两份任务书与冻结副本字节相同。
- docs/refactor/.gitignore 命中 local-evidence/ 和绝对路径迁移清单。已跟踪档案范围只有 baseline.md。若未来另行授权归档入 Git，逐路径审查暂存区，原件、完整模型/SSE、业务数据、认证信息和私有地址留在本地。公开摘要的边界由当前治理规范维护。治理提交单列且不成为代码候选。
- docs/测试与交付.md 当前写成先 build:apps 再 mvn clean test。实际 Vite App 产物为 apps/fund-flow-app/dist/index.html，mcp-server/pom.xml 在 Maven resources 阶段将其复制到 classpath。Maven clean 清除 Maven 生成目录，当前外部 dist 不依赖它。第六轮首次未准备 App HTML 时 FundFlowAppTest 实际失败。建议明确从干净工作区执行 **pnpm install --frozen-lockfile → mvn clean → pnpm build:apps → mvn test → mvn package**。记录分两步完成 clean test，中间构建 App，最后一次 clean 后生成资源，再核验 JAR 内的 BOOT-INF/classes/mcp-apps/fund-flow/v1/index.html 和运行时资源。不得依赖遗留缓存或跳过 App 测试。

[现行目录及公开边界](../README.md) · [迁移说明](../governance/document-storage-migration.md) · [冻结哈希](../governance/v1.0/SHA256SUMS)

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

[第六轮冻结计划及原脚本索引](round-06/acceptance/README.md) · [原故障注入脚本](round-06/acceptance/local-evidence/original/fault-injection.mjs) · [原 15.1～15.7 问句](../../测试问句.md) · [第六轮业务对账](round-06/acceptance/local-evidence/original/app-model-reconciliation.json)

### 10.3 本次审查补充子断言

以下归入既有 ID。第 10.2 节原 51 条检查的输入、次数、判定和证据原样保留。每个新增分支在其所归属的已冻结确定性输入类别内作一次对照。原始失败场、真实模型次数及原独立业务对账均保持。

| 既有 ID | 补充确定性断言 | 必须取得的证据 |
|---|---|---|
| APP-SAMPLE-BOUND · 换选及重放 | 同 Graph 先同步并授权 A，留一枚未消费引用及一份已建立的恢复记录。同步 B 后，拒绝旧 A 签发、旧引用消费和旧追问；同步回 A 后再次拒绝第一次 A 的引用及恢复记录。重新授权 A 后，新引用能消费一次，新追问使用正确账户及同一获准范围，受控正常 Run 成功结束。 | 服务端按顺序的快照标识、选择代次和脱敏的令牌签发及消费记录；旧引用及旧恢复核验拒绝、新 A 独立金额/范围对照和终态。 |
| APP-SAMPLE-BOUND · 并发、未同步及失效 | 暂停或丢弃换选回执、模拟同步失败及错序回执。新本地选中值只能显示为未确认，Host 禁止使用旧回执提交该选择，服务端拒绝缺失、失效或不匹配的确认凭据。用实际请求分别确认筛选或快照替换、关闭、快照/实例过期均阻断旧引用和后续恢复；只读分页且授权 Graph 未变时原样本与口径保持。 | DOM 的待确认/错误状态、Host 实际发起及拒绝记录、服务端版本和回执账本。拒绝场景无受保护样本进入模型、无跟随成功事实；分页保留原 Graph 引用和独立样本对账。 |
| APP-Q10 / APP-Q11 / APP-Q12 · 合法原链路 | 在原三场分别记录从已确认选择到一次性引用、同线程追问、当前授权样本及可见归属的对应关系。原问句和点击次序不变；真实模型对解释的贡献、可见完整事实、零新增查询约束、独立对账与正常唯一终态按原检查。 | 复用每场现有回执/令牌和权限记录、Agent/模型证据、SSE 及浏览器 DOM 对账，不增加真实场次。 |
| REF-007-SEC · 实际拒绝与合法对照 | 同一主体和授权结果中放入一个合法唯一 ID、一个非法 ID 及两个同 ID 的合法形态项。推荐只出现唯一合法 ID；分别把非法、未知、重复 ID 直接传给 Render/Update 服务及 ui_render/ui_update 工具，拒绝且安全错误不回显未经验证值。错误 Render 无新 Surface 和 create；错误 Update 对已存在同 Run Surface 保留旧 dataRef、组件和 revision，无 update 成功事件。随后用同一授权结果的合法唯一 ID 完成合法创建和一次正确更新。另保留过期或越权结果、既有脱敏 canary；验证预算省略可选合法 ID 与非法 ID 的差别。 | 单测及实际工具响应、注册表前后状态、SSE 成功事件计数与安全错误。合法对照核对 revision、dataRef、组件及现有权限，预算与脱敏证据按原项归档。 |
| REF-007-ORIG · 原失败引用 | 继续固定第六轮原值及原 viewId，核验经过真实 ResultStore、Observation、Agent、ui_render、SSE 和实际 Timeline 的完整链路。 | 原旧、新各一场证据已列在该行，复用原次数。 |

## 11. 实施顺序与退出条件

1. **独立复审方案。** 用户先批准具体代码范围、006 用户可见边界及原强制矩阵。核对原基线、第六轮代码候选和文档治理状态，不重锁阶段 SHA。
2. **审批后冻结并原样复现。** 在第六轮候选先跑 FI-10、FI-11 和 007 原值，保留实际转发、Observation 和事件。保留原真实 Q10 失败，另用受控夹具验证错误解释和超时。新证据另存。
3. **最小实施。** 先 007 通用 Observation，再 005 应用绑定，最后做获批的 006 窄真实跟随和诊断。复验 001～004、安全及业务隔离，对最终内容运行全部 A01～A06 开发自测。发现需越出文件边界或实际 Adapter/模型无法做受控跟随时暂停，报告兼容性影响。
4. **一次候选、一次独立复验。** 实施获批后交付一个本地候选，按精确 SHA 独立验收。任一强制失败、证据不足、未执行或 P1 开放均不能继续。仅环境缺口按原规则 BLOCKED，已知失败仍报 FAIL 及未执行项。独立复验仍失败就交回事实和选项，待用户决定是否另批路线，不自发扩展范围或循环发候选。
5. **RF-02 准入。** 新候选必须取得实际独立 PASS、gateExitCode=0、nextStageAllowed=true、nextStageId=RF-02，全部 A01～A06 满足且无开放阻塞或未执行强制项。RF-02 的 baselineSha 与 previousGateSha 取该代码候选。启动后续阶段另需用户授权。当前第六轮仍 FAIL。

## 12. BUS-01 与单独批准事项

BUS-01 仅拟承接新增的开放性资金流推理及应用层解耦。先定义授权范围、样本量与覆盖、币种、判定阈值、如需折算的汇率来源及时间，再测试资金模式、用途/因果、比较与证据不足回答。既有样本事实、局限说明、无依据结论拒绝和真实正常终态仍是 A05。006A/B、006C 的原输出契约、006D 的正常失败均留 RF-01。005、007 同样不建议延期。立项和迁移草案不关闭历史缺陷或赋予准入。

| 待单独批准 | 目前口径 |
|---|---|
| 005 与 007 最小实现及受影响用例 | 确认第 4、6、8 节。007 含同规则在实际 Render/Update 拒绝非法及重复 ID；若发现收窄现行业务的合法自定义视图能力，先逐项列兼容影响单独审批。005 继续采用第二次审查认可的方案。 |
| 006 可见解释职责与窄真实运行模式 | 单独批准第 5 节，保留三场原 Q、业务事实和终态。替代交互、跳过/降低模型参与、用固定模板冒充真实分析、改变原问句/断言均不包含在该建议中；任何改变须另批。 |
| 006 前端选择同步及服务端授权边界 | 单独批准 §5.1.1 和第 8 节所列的定向文件范围及受影响交互，包括待确认时提示和暂停账户跟随、跟随只从已确认快照恢复及 A→B→A 不复用旧授权。原三场交互的点击顺序、问句、模型和证据要求仍保持。 |
| 006D 运行调整 | 当前只建议定向诊断。实际证据支持后才另批改具体执行预算、超时/重试及兼容语义。 |
| BUS-01 立项和后续迁移 | 开放推理、业务解耦待立项。若需延期、转移既有阻塞或调整强制项适用条件，逐项记录原规则、替代要求、风险和证据责任，单独获批。 |
| 下一轮实施与正式复验 | 第三次定向方案审查后另授权。核对已有模型和数据授权，未经允许不扩大。第 10 节 51 条具名检查按所列复用与冻结执行，原八项 SDK、三场真实 App 和原活动场次数维护。任何原次数、强制口径或门禁变化单独获批并保留原版。候选封存、远端操作和进 RF-02 各按既有授权。 |

## 13. v1.1 修订记录与原件

初版方案、首次审查已按原字节配对归档。初版 SHA-256 **1a20551fda2ca3eec901c35fa13adf229a55b924f2b5d34835368461b8717aed**，首次审查 SHA-256 **7546c2e9a04427400986d6398af416a2d3b5ffa7b4b4e7fda3e014ceb5ee17cf**。第一份审查仍在原位置，历史文档相对链接按阶段原路径解释。[初版原件](local-evidence/closure-review-01/original/rf-01-closure-plan.md) · [原审查 REVISE](rf-01-closure-review.md) · [审查配对归档](local-evidence/closure-review-01/original/rf-01-closure-review.md)

| 审查意见 | 初版缺口 | 修订及技术边界 | 对应验收 | 尚待批准 |
|---|---|---|---|---|
| 1．005 任务绑定与清理 | 同分句条件粗，优先级、旧回调、多轮、下钻与实际工具校验不够具体。 | 第 4 节落实绑定元组、来源顺序和状态转换。保留合法跨行输入，澄清歧义，业务留应用层，复用 McpGuard。 | FI-10/11 原样与实际零转发、FI 原组、ACT-COMPAT、ACT-DOWN。 | 最小修复及输入兼容边界。 |
| 2．006 真实模型、输出及超时 | 未证明模型对可见解释有贡献，未明确后续记忆隔离和超时范围。 | 第 5 节以授权来源限定真实跟随，模型选择重点参与可见回答，隔离原正文与副作用。现有总时限先触发，无证据不改全局预算。 | APP-S1/S2/S3 原 Q 全量、APP-SAMPLE-BOUND、APP-DEADLINE。 | 可见职责、窄运行模式、后续有证据的运行调整与 BUS-01。 |
| 3．007 字段保护和错误边界 | 默认/自定义源、零视图、极小长度与非法字段路径不够完整。 | 第 6 节逐源、逐字段处理，先预留预算，保留脱敏和权限，紧缩到 Builder 与直接错误边界。 | REF-007-ORIG 原值穿过实际链路；REF-007-LIMIT/SEC 保留异常、长文、权限及脱敏。 | 最小实现，额外的自定义兼容影响另列。 |
| 4．A05 冻结矩阵 | 原七项 15.x 漏逐条列示，资金流场次、原用例及证据粒度不够。 | 第 10 节具名列原八项 SDK、三场 App、活动原样与 FI 全组、引用负例和历史回归。分层不改门禁。 | 原过程、脚本断言、时间/样本真值、实际转发、SSE/DOM 对账和失败记录。 | 下一轮实施/冻结/独立执行；任何原测试或强制门禁变化单独批准。 |


## 14. v1.2 定向修订记录与原件

第二版方案和第二次审查按原字节配对归档。核对 v1.1 SHA-256 为 **d32d852f716a6efc725c2c8279cb0727bea052bc7d192b07a0f361424d617d21**，第二次审查 SHA-256 为 **75bc65aaf5dad348c9f51815ea4320ead7d67bd71a7ad3126d415b18c63e826e**。第二次审查原路径继续指向原报告；报告中被审查方案以哈希与归档原件定位。[v1.1 方案原件](local-evidence/closure-review-02/original/rf-01-closure-plan.md) · [第二次审查 REVISE](rf-01-closure-review-02.md) · [第二次审查原件](local-evidence/closure-review-02/original/rf-01-closure-review-02.md)

| 第二次审查意见 | v1.1 缺口及 v1.2 响应 | 复验与审批 |
|---|---|---|
| 006 换选事件和可见归属 | 原授权只比较既有 revision、引用或账户，未覆盖本地待同步或服务端 A→B→A。§5.1.1 定义点击同步、确认前后的前端边界、服务端代次及所授权 Graph。旧授权失效后，历史事实只能保留其原消息归属。§8 列出最小前端/Host 改动。 | 在 APP-SAMPLE-BOUND 和原 Q10～Q12 细化断言。前端交互边界与 v1.1 的可见职责、窄真实模型模式均待用户批准。 |
| 007 实际展示执行边界 | v1.1 对推荐给出合法性要求，实际服务仍可能选择首个匹配项。§6.1 将合法性及唯一性前置到推荐和实际 Render/Update，拒绝路径无 Surface 状态或成功事件副作用。 | 在 REF-007-SEC 补实际服务及工具链正负对照，REF-007-ORIG 同值完整链路保留。实施及任何实际自定义兼容变化待审批。 |

本次只调整以上两处设计与相关文件清单、补充子断言及审批记录。第 4 节和第 10.2 节原矩阵完整保留，具名检查总数仍为 51，零新增顶层 ID。原始 baselineSha、第六轮 candidateSha、FAIL、nextStageAllowed=false 继续有效。
