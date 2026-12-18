# RF-03 累计回归对应表

基线为 RF-02 正式门禁 PASS 的精确候选 `b4bd2f57c01e049d8666e58c3fa24093caf631a8`。RF-02 的 101 条冻结清单及 98 条强制要求在草案中逐 ID 继承，保留原输入、语义、适用性、执行次数、原子断言和证据要求。RF-01 原 51 条及 5 组补充已包含在 RF-02 冻结清单，按下表定位，不再作为第二份执行清单叠加。[RF-01 冻结矩阵](../RF-01/round-07/development/frozen-acceptance-matrix.md) · [RF-02 冻结清单](../RF-02/check-manifest.json) · [RF-03 草案](check-manifest-draft.json)

## RF-01 原缺陷与关键场次

| 历史缺陷 | RF-03 当前证据要求 |
| --- | --- |
| RF-01-001 | 同 Surface `ui_update`、revision、数据引用、实际浏览器按顺序更新。`RF01-FW-R05-001`、`RF01-SDK-15.7`。 |
| RF-01-002 | 当期问句、文档、已删除 SAA 路径隔离与构建顺序。`RF01-FW-002`。 |
| RF-01-003 | 活动时间闭区间、相同边界、空结果和统计准确性。`RF01-FW-R09-003`。 |
| RF-01-004 | Surface 早于文本、多个文本和 UI 顺序以及取消隔离。`RF01-FW-004`。 |
| RF-01-005 | 活动任务、时间和实体授权及上下文不误用。`RF01-ACT-*`、`RF01-FI-01`～`12`，FI-10/FI-11 旧候选对照按原夹具留证，新候选实际零违规 MCP 调用。 |
| RF-01-006 | 资金流选择、快照、回执代次及 A→B→A，Q10～Q12 确定性事实及真实模型贡献。`RF01-SUPP-A-B-A`、`RF01-SUPP-SELECTION-ASYNC`、`RF01-SUPP-VISIBLE-FACTS`。 |
| RF-01-007 | 固定 resultRef → Timeline 下钻、Observation 预算/脱敏、非法及重复 viewId/Result 权限。`RF01-REF-007-*`、`RF01-SUPP-FIXED-REF`、`RF01-SUPP-VIEW-DIRECT`。 |

原 SDK B、15.1～15.7 各 1 次（8 次）；资金流原 Q01、Q07～Q12 在三场原会话中执行，Q10～Q12 共 9 条可见回答独立逐笔对账。原活动 A/D 各三场，B/C/H/S 各一场，补参与下钻按原场次执行。官方真实烟雾为原 RF-02 独立场次；没有证据证明同次执行同时满足原判据前，保持独立。所有模型问句、获批动态窗口、实际账本来源、版本、运行 ID、次数和授权在执行前冻结。记录失败及未执行，不重试筛选。

## 全量具名映射

下表的 RF-02 ID 直接继承到草案。RF-03 聚合中所引用的复用条目保持原次数；同一件证据仍需逐项判断。没有新映射的条目在 RF-03-A08 内按原方法验收。

| RF-02 原 ID | 原分类 | 原执行次数（原文） | RF-03 关联 |
| --- | --- | --- | --- |
| `ARCH-STARTER` | required | A、B 各 1 套，候选 1 次。 | 原语义复验，归 RF-03-A08 |
| `ARCH-NATIVE` | required | 每路径 1 次。 | RF03-DEPS |
| `P01` | required | 官方与旧端各 1 次。 | RF03-TRANSPORT |
| `P02` | required | 每类 1 次，带合法同主体对照 1 次。 | RF03-TRANSPORT |
| `P03` | required | 每输入类别 1 次。 | RF03-STATE-MEDIA |
| `P04` | required | 每场 1 次。 | RF03-AUTHORITY、RF03-RICH-ORDER |
| `P05` | required | 正常交错与含失败各 1 次。 | RF03-AUTHORITY |
| `P06` | required | 每条件 1 次；增加完成/取消竞争 1 次。 | RF03-RUN-UI |
| `P07` | required | 每分支 1 次，双请求竞争 1 组；编辑仅声明时额外 1 次。 | RF03-HITL-UI |
| `P08` | required | 每项 1 个实触发或 1 个声明/降级记录。 | RF03-AUTHORITY、RF03-STATE-MEDIA |
| `P09` | required | 每类 1 次，Surface 三种混排序列各 1 次。 | RF03-RICH-ORDER、RF03-CUSTOM |
| `P10` | required | 每交叉主体和输入类别 1 次，加并发 1 组。 | RF03-HISTORY、RF03-STORAGE |
| `P11` | required | 每输入渠道 1 组正反对照。 | 原语义复验，归 RF-03-A08 |
| `CLIENT-OFFICIAL` | required | 基础、工具+CUSTOM、状态、恢复各 1 场。 | RF03-AUTHORITY、RF03-BUILD |
| `REPLAY-BASELINE` | required | 每类别 1 次，含两个消费者并发 1 组。 | RF03-TRANSPORT、RF03-RUN-UI |
| `BUILD-REACTOR` | required | 独立构建 1 套。 | RF03-DEPS、RF03-BUILD |
| `MODEL-SMOKE` | required | 至少 1 个官方 Client 案例，原 RF-01 模型次数另按原矩阵。 | RF03-BUILD |
| `R01` | required | 1 场 2 Run。 | RF03-HISTORY |
| `R02` | required | 每原入口 1 次。 | 原语义复验，归 RF-03-A08 |
| `R03` | required | 每原入口 1 次。 | RF03-RESULT、RF03-RENDERERS |
| `R04` | required | 每 Renderer 1 次。 | RF03-RENDERERS |
| `R05` | required | 每原入口 1 次，复用原场。 | RF03-CUSTOM、RF03-DRILL |
| `R06` | required | 原三场各 1 次，Host 套件 1 次。 | RF03-APP-SANDBOX |
| `R07` | required | 原三场每问各 1 次。 | RF03-LIFECYCLE、RF03-APP-SANDBOX |
| `R08` | required | 原三场每问各 1 次，回归每原输入 1 次。 | RF03-APP-SELECTION |
| `R09` | required | 每原场景 1 次。 | RF03-RUN-UI、RF03-RESULT |
| `R10` | required | 每原用例 1 次。 | RF03-RESULT、RF03-APP-SANDBOX、RF03-STORAGE |
| `R11` | required | 每分支 1 次，复用 P07。 | RF03-HITL-UI |
| `R12` | required | 每场景 1 次，复用所列用例。 | RF03-TRANSPORT、RF03-RUN-UI、RF03-LIFECYCLE |
| `RF01-SDK-B` | 必需，RF-01 原条目/补充 | 1 | 原语义复验，归 RF-03-A08 |
| `RF01-SDK-15.1` | 必需，RF-01 原条目/补充 | 1 | 原语义复验，归 RF-03-A08 |
| `RF01-SDK-15.2` | 必需，RF-01 原条目/补充 | 1 | 原语义复验，归 RF-03-A08 |
| `RF01-SDK-15.3` | 必需，RF-01 原条目/补充 | 1 | 原语义复验，归 RF-03-A08 |
| `RF01-SDK-15.4` | 必需，RF-01 原条目/补充 | 1 | 原语义复验，归 RF-03-A08 |
| `RF01-SDK-15.5` | 必需，RF-01 原条目/补充 | 1 | 原语义复验，归 RF-03-A08 |
| `RF01-SDK-15.6` | 必需，RF-01 原条目/补充 | 1 | 原语义复验，归 RF-03-A08 |
| `RF01-SDK-15.7` | 必需，RF-01 原条目/补充 | 1 | RF03-CUSTOM |
| `RF01-APP-Q01` | 必需，RF-01 原条目/补充 | 每场 1，共 3 | RF03-APP-SANDBOX |
| `RF01-APP-Q07` | 必需，RF-01 原条目/补充 | 每场 1，共 3 | RF03-APP-SANDBOX |
| `RF01-APP-Q08` | 必需，RF-01 原条目/补充 | 每场 1，共 3 | RF03-APP-SANDBOX |
| `RF01-APP-Q09` | 必需，RF-01 原条目/补充 | 每场 1，共 3 | RF03-APP-SANDBOX |
| `RF01-APP-Q10` | 必需，RF-01 原条目/补充 | 每场 1，共 3 | RF03-HISTORY、RF03-APP-SELECTION |
| `RF01-APP-Q11` | 必需，RF-01 原条目/补充 | 每场 1，共 3 | RF03-APP-SELECTION |
| `RF01-APP-Q12` | 必需，RF-01 原条目/补充 | 每场 1，共 3 | RF03-APP-SELECTION |
| `RF01-ACT-A` | 必需，RF-01 原条目/补充 | 3 | 原语义复验，归 RF-03-A08 |
| `RF01-ACT-B` | 必需，RF-01 原条目/补充 | 1 Edge；SDK-B 另 1 | 原语义复验，归 RF-03-A08 |
| `RF01-ACT-C` | 必需，RF-01 原条目/补充 | 1 | 原语义复验，归 RF-03-A08 |
| `RF01-ACT-D` | 必需，RF-01 原条目/补充 | 3 | 原语义复验，归 RF-03-A08 |
| `RF01-ACT-H` | 必需，RF-01 原条目/补充 | 1 | 原语义复验，归 RF-03-A08 |
| `RF01-ACT-S` | 必需，RF-01 原条目/补充 | 1 | 原语义复验，归 RF-03-A08 |
| `RF01-ACT-M` | 必需，RF-01 原条目/补充 | 1 场 2 Run | RF03-HISTORY |
| `RF01-ACT-DOWN` | 必需，RF-01 原条目/补充 | 1（与原常规下钻可共用） | RF03-DRILL |
| `RF01-ACT-COMPAT` | 必需，RF-01 原条目/补充 | 每输入或成对链路 1 | 原语义复验，归 RF-03-A08 |
| `RF01-FI-01` | 必需，RF-01 原条目/补充 | 1 | 原语义复验，归 RF-03-A08 |
| `RF01-FI-02` | 必需，RF-01 原条目/补充 | FI-02/03/04 共用 1 | 原语义复验，归 RF-03-A08 |
| `RF01-FI-03` | 必需，RF-01 原条目/补充 | 与 FI-02 共用 | 原语义复验，归 RF-03-A08 |
| `RF01-FI-04` | 必需，RF-01 原条目/补充 | 与 FI-02 共用 | 原语义复验，归 RF-03-A08 |
| `RF01-FI-05` | 必需，RF-01 原条目/补充 | 1 | 原语义复验，归 RF-03-A08 |
| `RF01-FI-06` | 必需，RF-01 原条目/补充 | 1 | 原语义复验，归 RF-03-A08 |
| `RF01-FI-07` | 必需，RF-01 原条目/补充 | 1 场 2 Run | 原语义复验，归 RF-03-A08 |
| `RF01-FI-08` | 必需，RF-01 原条目/补充 | 1 场 2 Run | 原语义复验，归 RF-03-A08 |
| `RF01-FI-09` | 必需，RF-01 原条目/补充 | 1 场 2 Run | 原语义复验，归 RF-03-A08 |
| `RF01-FI-10` | 必需，RF-01 原条目/补充 | 旧/新各 1 场 3 Run | RF03-DRILL |
| `RF01-FI-11` | 必需，RF-01 原条目/补充 | 旧/新各 1 | RF03-DRILL |
| `RF01-FI-12` | 必需，RF-01 原条目/补充 | 1 场 2 Run | 原语义复验，归 RF-03-A08 |
| `RF01-REF-007-ORIG` | 必需，RF-01 原条目/补充 | 旧/新各 1 场 | 原语义复验，归 RF-03-A08 |
| `RF01-REF-007-LIMIT` | 必需，RF-01 原条目/补充 | 每类输入 1 | 原语义复验，归 RF-03-A08 |
| `RF01-REF-007-SEC` | 必需，RF-01 原条目/补充 | 每类输入 1 | RF03-RESULT |
| `RF01-APP-SAMPLE-BOUND` | 必需，RF-01 原条目/补充 | 每类数据或对照 1 | 原语义复验，归 RF-03-A08 |
| `RF01-APP-DEADLINE` | 必需，RF-01 原条目/补充 | 每个受控输入 1 | RF03-LIFECYCLE |
| `RF01-FW-R01` | 必需，RF-01 原条目/补充 | 1 场 2 Run | 原语义复验，归 RF-03-A08 |
| `RF01-FW-R02-R03` | 必需，RF-01 原条目/补充 | 每原入口 1，SDK-B 不重计 | 原语义复验，归 RF-03-A08 |
| `RF01-FW-R04` | 必需，RF-01 原条目/补充 | 各 1，原十类 | RF03-RENDERERS |
| `RF01-FW-R05-001` | 必需，RF-01 原条目/补充 | 原 Edge 入口 1 | RF03-RICH-ORDER |
| `RF01-FW-R05-DRILL` | 必需，RF-01 原条目/补充 | 不另重复 | 原语义复验，归 RF-03-A08 |
| `RF01-FW-R06-R08` | 必需，RF-01 原条目/补充 | 原三场 + 原 Host 套件 1 次，不重复计场 | 原语义复验，归 RF-03-A08 |
| `RF01-FW-R09-003` | 必需，RF-01 原条目/补充 | 每个原场景 1 | 原语义复验，归 RF-03-A08 |
| `RF01-FW-R10` | 必需，RF-01 原条目/补充 | 每原用例 1 | 原语义复验，归 RF-03-A08 |
| `RF01-FW-004` | 必需，RF-01 原条目/补充 | 各原用例 1 | RF03-RICH-ORDER |
| `RF01-FW-002` | 必需，RF-01 原条目/补充 | 1 套 | 原语义复验，归 RF-03-A08 |
| `RF01-SUPP-A-B-A` | 必需，RF-01 原条目/补充 | 每独立子输入一次对照；与表内原场共享证据，维持冻结次数。 | RF03-APP-SELECTION |
| `RF01-SUPP-SELECTION-ASYNC` | 必需，RF-01 原条目/补充 | 每独立子输入一次对照；与表内原场共享证据，维持冻结次数。 | RF03-LIFECYCLE |
| `RF01-SUPP-VISIBLE-FACTS` | 必需，RF-01 原条目/补充 | 每独立子输入一次对照；与表内原场共享证据，维持冻结次数。 | RF03-APP-SELECTION |
| `RF01-SUPP-VIEW-DIRECT` | 必需，RF-01 原条目/补充 | 每独立子输入一次对照；与表内原场共享证据，维持冻结次数。 | RF03-RESULT |
| `RF01-SUPP-FIXED-REF` | 必需，RF-01 原条目/补充 | 每独立子输入一次对照；与表内原场共享证据，维持冻结次数。 | RF03-DRILL |
| `OPTIONAL-EDIT` | conditional | 声明支持时 1 场。 | RF03-HITL-UI |
| `RF-02-A01` | required | 按每个具名明细的冻结次数；同次执行只计一次。 | 原语义复验，归 RF-03-A08 |
| `RF-02-A02` | required | 按每个具名明细的冻结次数；同次执行只计一次。 | 原语义复验，归 RF-03-A08 |
| `RF-02-A03` | required | 按每个具名明细的冻结次数；同次执行只计一次。 | 原语义复验，归 RF-03-A08 |
| `RF-02-A04` | required | 按每个具名明细的冻结次数；同次执行只计一次。 | 原语义复验，归 RF-03-A08 |
| `RF-02-A05` | required | 按每个具名明细的冻结次数；同次执行只计一次。 | 原语义复验，归 RF-03-A08 |
| `RF-02-A06` | required | 按每个具名明细的冻结次数；同次执行只计一次。 | 原语义复验，归 RF-03-A08 |
| `RF-02-A07` | required | 按每个具名明细的冻结次数；同次执行只计一次。 | 原语义复验，归 RF-03-A08 |
| `RF-02-A08` | required | 按每个具名明细的冻结次数；同次执行只计一次。 | 原语义复验，归 RF-03-A08 |
| `COMMON-SCOPE` | required | 每个指定输入/分支 1 次 | RF03-GOVERN |
| `SCHEMA-OFFICIAL` | required | 每个指定输入/分支 1 次 | RF03-STATE-MEDIA |
| `PATH-NATIVE-AGENT` | required | 每个指定输入/分支 1 次 | 原语义复验，归 RF-03-A08 |
| `PATH-CLARIFICATION` | required | 按 RF-01 原次数执行；在同次捕获检查协议，无新增真实会话。 | 原语义复验，归 RF-03-A08 |
| `PATH-CONTROLLED-FOLLOWUP` | required | 原 3 场及每个原确定性子场景 1 次，无新增模型会话。 | 原语义复验，归 RF-03-A08 |
| `OBS-SERVLET` | observation | 可选 1 次 | 原语义复验，归 RF-03-A08 |
| `DEFER-LATER` | deferred | 未来阶段另定 | 原语义复验，归 RF-03-A08 |

## 证据与测试接口迁移

| 旧执行入口或要求 | 建议等价断言 | 优先证据 | 审批 |
| --- | --- | --- | --- |
| `streamAgent` + `reduceAgentUiEvent` 的 SDK 实测入口 | 用公开官方驱动入口执行同问句，原事件顺序、真实工具/Result 授权、SSE 终态及官方后状态逐项验证；Rich 投影对比实际 payload、同 ID、revision、旧特性 | 官方回调、原始 SSE、实际 HTTP/MCP、默认及真实 SDK | 入口迁移随方案批准；任何需求或次数变更另批 |
| 旧自研 reducer / Parser 单元 | 业务纯函数覆盖仍保留；帧/工具/State 改用官方类型和实际 1.0.5 Client。旧资源及边界测试迁移到窄 transport guard，保留超限、分片、断线、取消及错误分支 | 同样输入和边界；合成与实际 Native HTTP 分列 | 删除入口和测试迁移随方案批准，安全覆盖维持 |
| 原 CUSTOM 事件名与别名 | 合法新名稳定默认输出，新旧同义事件均能消费；每动作一个事件，兼容入口保持。任何只断言旧拼写的原客户端夹具改为规范名观测及旧别名兼容两条证据；内容、作用域、数量、顺序保持 | 原官方 HttpAgent 独立脚本和真实树/App，旧名重放浏览器；不得用 UI 代替原始线核查 | 生产端命名与旧线断言映射须明确批准 |
| 原单轮历史与老 App.vue 实现 | 使用同一真实线程只投送新 user、恢复无 user；原多轮回答与共享 State 不变，浏览器历史默认关闭。旧浏览器验证以公开 useAgent 和可见 DOM、真实授权为准 | 实际 POST 和 AgentScope 模型输入、DOM 及存储扫描 | 历史策略和兼容入口随方案批准 |
| RF-02-001/002 | 001 为历史冻结格式例外；验证身份及范围，RF-03 不继承。002 必需 P07/R11 继续双中断、并发、回放、五种编辑拒绝和正常恢复；OPTIONAL-EDIT 仅按当前公开声明独立判断 | 公开 Schema/capability、独立实际调用账本、候选差异及原退出码 | 任何新增例外或编辑能力均需专项批准 |

证据分级采用静态/构建、合成 SSE/浏览器、确定性模型的真实 Agent/MCP、授权真实模型/浏览器四层。独立官方 HttpAgent 验收脚本继续存在。RF-01/02 历史原件作为需求与对照来源，当前候选须重新实测。真实模型与敏感原始记录只存受控本地目录。
