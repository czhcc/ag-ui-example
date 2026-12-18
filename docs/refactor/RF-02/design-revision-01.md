# RF-02 实施方案第一次定向修订

**结论 `READY_FOR_DESIGN_REVIEW`。** [第一次独立方案审查摘要](stage-completion.md#1-原始目标方案审查与实施批次) 为 REVISE。本轮按该报告 R1～R4 定向修订，提交第二次独立审查。RF-01 原门禁与 RF-02 基线保持原样。正式实施范围及清单待审批。

| 字段 | 复核 |
|---|---|
| `developmentBranch` | `refactor/rf-02` |
| `previousGateSha` / `baselineSha` | `421220c276f1a04c9307533bf5101b47977462aa` |
| 当前 HEAD / 文档同步提交 | `9a6a2d7ac09b1d634a0c8352339e70369633a83d`；上阶段 SHA 是祖先，差异仍为 44 个治理及归档文件 |
| 工作区 | 原始工程工作区，未暂存生产、业务测试或正式锁文件的变化。候选与实施起点待正式阶段登记 |
| 审查原件 | `design-review.md` SHA-256 `ca6a33eadca1b13857a2b8143596b7d630c384e5a1d533ccaf3767d99d88f620`，原字节留存 |
| 第一次审查对应草案 | 五份原字节、原审查和 SHA-256 在本地证据 [round-01-reviewed-drafts/SHA256SUMS](local-evidence/design-revision-01/round-01-reviewed-drafts/SHA256SUMS) |

## 审查意见及定向响应

| 审查项 | 原方案缺口及本次修订 | 实际技术依据与本轮结果 | 对应验收及范围 |
|---|---|---|---|
| R1 工具生命周期 | 原方案以结果或暂停推定封口，只在离线 trace 重排。现按每 call、同 `replyId` 的真实 `ModelCallEndEvent` 确认生成完结，再做完整参数安全投影。使用 `ActingInput.toolCalls`／原生审批对象核对最终参数；为每 call 和 Run 定义独立状态、资源预算、并发、重开、迟到、异常和清理。 | 2.0.5 Enricher 实际获知零 native 帧的完结事件。两组分片尾在完结之前，acting 观察到完整实参，工具并行且各实发一次。新隔离 HTTP/SSE 经官方 HttpAgent 与固定 Schema 验证，原失败 trace 保留。 | P05 `INTERLEAVED-ARGS`、`BUFFER-FAILURE`，P11 `CROSS-FRAGMENT-SANITIZATION`，关联 A04/A05/A06。限现有原生事件出口和接入验证，无新增 Runtime 或工具执行器。 |
| R2 合法媒体降级 | 原草案允许模型不支持部件时拒绝整次。现将安全和结构校验置于映射前，合法不可用媒体逐项跳过，保持有效文字顺序与实际模型支持能力；定义全空提示、处理公开未知材料及 provider 文件引用。 | 固定 Run Input、Tool Calls 正文。合成文本模型在真实 Adapter 接到 `First\|Second`，混合输入正常；结构错误和来源策略拒绝各 400，模型仅实际调用一次，夹具无网络读取。 | P03 `MEDIA-MIX`、`MEDIA-VALIDATION`、`MEDIA-SUPPORTED`，关联 A03/A07。仅现有输入兼容，无新模型或媒体业务框架。 |
| R3 审批集合和原子消费 | 原隔离恢复只保留第一项。现以完整原生 Interrupt、认证 scope 与父 Run 绑定，服务端验证 payload/Schema、截止/放弃、准确集合与原子注册领取，并明示异常后的回滚/消费边界。 | 固定恢复规范允许对过期项显式放弃。双原生 ASK 的隔离实验拒绝缺项/额外/重复，在两个实际 HTTP 并发中仅一个领取且批准项执行 1 次，拒绝和重放均 0 次。过期/全量授权、登记事务和执行后状态须在候选验证。 | P07 `COMPLETE-SET`、`INVALID-SET`、`EXPIRY-RACE`，关联 A04/A05/A08、R11/R12。限既有单进程 Run 账本和 AgentScope 权限机制；RF-04 承接跨进程保证。 |
| R4 State、字段和旧 Vue 终态 | 原方案缺权威 state 来源，后端发 cancelled 后旧 Vue 仍显示完成。现选择请求边界已确认的有界应用共享初态，固化于同作用域 Run。Snapshot 时点确定，Delta 仅实际变更可验证时按声明处理。保留真实 timestamp/父关联并定义正常、取消、错误/超时、审批与截断。 | 基线 Translator 确实从入参事件发布，2.0.5 含 converter、RuntimeContext 镜像但裸 Adapter 无出站。隔离实时结果已对账 RuntimeContext／SSE／官方 Client 状态且去除假权限项。当前旧 Vue reducer 与 App 分支已核实，兼容修改留实施。 | P04 `SOURCE-ATTRIBUTION`、P08 `STATE-AUTHORITY` 和条件 `STATE-DELTA`、P06 `TERMINAL-KINDS` 与 `TRUNCATED-STREAM`，关联 CLIENT-OFFICIAL、A04/A05/A07/R12。前端限现有 SDK 类型、reducer、必要流接收检查及原 App 文案/状态标识。 |

校正了被审查指出的现有发布点。Surface create/update 由 AgentScope UI 工具在校验成功后发出，旧 Mapper 封装。MCP App 通过 `McpAppResultPublisher` 发到 sink。PresentationService 始终负责校验和记录业务 Surface 状态。保留薄 WebFlux Controller 路线、原三条执行路径、原四模块和三条 CUSTOM 兼容名称。[实施方案 §10](implementation-plan.md#10-第一次定向修订) · [协议目标](protocol-target.md) · [隔离实验](local-evidence/design-revision-01/README.md)

## 分母、次数及审批

- 具名检查 **101 条，98 条强制**。在 P03/P04/P05/P06/P07/P08/P11 补齐 **14 条子断言**，10 条既有行复用适用子断言与同次证据。A01～A08、P01～P11、R01～R12 和原具名行的分类与执行次数一致。P03 的预期文字按固定规范纠正。原 51 条 RF-01 行及 5 组补充的 JSON 对象保持完整相等，累计文档的原矩阵原样保留。原已冻结真实模型、三场 App、九条独立对账次数不因新增确定性分支变化。
- 无本轮新增具名强制项，无业务扩展或标准降级。技术路线、修改文件范围、现有 CUSTOM 线名、方案及清单哈希待设计审查后由用户正式批准。兼容缓冲预算、32 个同时在途调用上限及 5 分钟审批有效期为**本方案拟冻结的技术参数**，随方案一并确认。若候选数据证明需要调整现有业务预算或授权策略，另案说明并单独批准。
- 单独批准范围包括关键依赖升级、协议目标及强制门禁/原次数变化、扩大生产或前端范围、修改 CUSTOM 兼容策略、BUS-01、模型/数据授权扩大。当前方案没有申请其中任何一项。正式候选仍须验证工程态生命周期、权限及真实模型/API/浏览器，隔离实验只作定向设计依据。

[预检](preflight.md) · [累计回归与次数](rf-01-cumulative-regression.md) · [具名清单](check-manifest-draft.json)
