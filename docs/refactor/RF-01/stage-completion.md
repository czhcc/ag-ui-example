# RF-01 正式结项报告

RF-01 第七轮正式独立验收 **PASS**。A01～A06、A05 原 51 条具名检查及 5 组补充断言全部通过，RF-01-001～007 全部关闭，阻塞项与未执行的强制项均为 0。[第七轮验收索引](round-07/acceptance/README.md) · [门禁摘要](round-07/acceptance/gate-summary.json)

| 字段 | 值 |
|---|---|
| repository | [czhcc/ag-ui-example](https://github.com/czhcc/ag-ui-example) |
| developmentBranch | `refactor/rf-01` |
| stageId / reviewRound | `RF-01` / `7` |
| baselineSha | `2f0c2816d8834f36e895d6e330c3223337b95d10` |
| acceptedCandidateSha | `421220c276f1a04c9307533bf5101b47977462aa` |
| 第六轮候选 | `ca186eb6bc7056a837c5c2cbe34f0945df2db97c` |
| 门禁 | `PASS` / `gateExitCode=0` |
| 准入 | `nextStageAllowed=true` / `nextStageId=RF-02` |

## 1. 原始目标

移除已停用的 Spring AI Alibaba（SAA）运行路线，将后端收敛为四个 Maven 子模块。继续使用 AgentScope，保留现行 AG-UI 线格式、事件名、富结果与 App Host 语义，并用原强制矩阵验证工具调用、十类 Renderer、App 沙箱、授权、脱敏与配额。协议原生化、官方客户端迁移及发布稳定性分别由后续阶段承接。[实施任务书](../ag-ui-refactor-implementation.md) · [原始验收任务书](../ag-ui-refactor-acceptance.md)

## 2. 重构前后工程结构

| 基线中实际存在的 Maven 子模块 | 结项去向 |
|---|---|
| `agent-client`、`runtime-saa-adapter` | 删除 SAA 示例服务和运行时适配器 |
| `agentscope-client` | 更名为 `agent-server` |
| `rich-ui-core`、`rich-ui-mcp-adapter` | 并入 `agent-ui-core` 的富结果及 MCP 适配 |
| `ag-ui-protocol`、`ag-ui-spring-web`、`runtime-agentscope-v2` | 并入 `agent-ui-core` 的现行协议映射、Web 接入及 AgentScope 运行时 |
| `mcp-apps-core`、`mcp-apps-spring-web` | 并入 `agent-ui-core` 的 App Host |
| `mcp-contract`、`mcp-server` | 保留 |

冻结任务书把旧模块数列为待核对，基线实际为 **12 个**，独立验收确认候选为 **4 个**。项目保留 Vue 示例前端、`packages/agent-ui`、资金流 App、沙箱和跨端测试。[基线](../baseline.md) · [受验候选 POM](https://github.com/czhcc/ag-ui-example/blob/421220c276f1a04c9307533bf5101b47977462aa/pom.xml)

## 3. SAA 移除

删除两套 SAA 专用模块、依赖、配置、入口及专用测试，清理现行启动、Compose 和接入文档中的旧路径。Agent 运行路径为 AgentScope Java 2.0.5。独立 MCP 示例服务保留 Spring AI MCP 2.0.1。三份独立依赖树确认 Agent 与 core 无 SAA 运行依赖，MCP 服务仅依赖业务契约模块。[A01、A02、A06](round-07/acceptance/README.md)

## 4. 四模块架构及职责

| 模块 | 职责 |
|---|---|
| `mcp-contract` | 共享业务数据及展示契约，保持独立于 AgentScope 和 Spring Web。 |
| `agent-ui-core` | 可复用库，承载 AgentScope Run 适配、AG-UI 事件映射、工具富结果、Result/Surface 生命周期和 MCP App Host。 |
| `agent-server` | Spring Boot 示例接入应用，装配 Agent、模型与 MCP 配置、业务提示和应用层活动查询规则。 |
| `mcp-server` | 独立 MCP 示例应用，提供活动与资金流工具、演示数据和 MCP App 资源。 |

Java 依赖方向为 `agent-server → agent-ui-core → mcp-contract` 和 `mcp-server → mcp-contract`。两个可运行应用经 MCP 网络交互。[实施任务书](../ag-ui-refactor-implementation.md) · [独立结构核对](round-07/acceptance/local-evidence/static-review.txt)

## 5. 七轮实施与独立验收

| 轮次 | 实际受验候选 | 主要变更及独立结论 |
|---|---|---|
| 01 | `397c809fd5bde156e2c3b6149cc1d6e52dcc6f3a` | 模块合并及 SAA 移除。A05、A06 **FAIL**，登记 001～004。[门禁](round-01/acceptance/gate-summary.json) |
| 02 | `a7cd023b1f1c616bd5b5c7bfc214a5e28625f848` | 修复 Surface 更新和顺序、闭区间及现行接入指引。初验 **BLOCKED**，同一候选补验 **FAIL**，001～004 关闭，登记 005。[初验](round-02/acceptance/gate-summary.json) · [补验](round-02/supplement-01/gate-summary.json) |
| 03 | `e4c6a0b3e1a906425a248f655872935a61e61830` | 明确活动时间窗并抑制空图。**FAIL**，005 仍开放并登记 006。[门禁](round-03/acceptance/gate-summary.json) |
| 04 | `47033b8c3c211824f7b1257f388082079848f40b` | 区分活动次数与分组数，按账户、币种和方向计算样本并约束明细。**FAIL**，005 当轮关闭，006 仍开放。[门禁](round-04/acceptance/gate-summary.json) |
| 05 | `1071c52fa8b5413dd338090a2174a9064c1d6421` | 按授权样本发布逐笔事实和小计。**FAIL**，006 当轮关闭，005 重开。[门禁](round-05/acceptance/gate-summary.json) |
| 06 | `ca186eb6bc7056a837c5c2cbe34f0945df2db97c` | 前置校验活动时间窗和工具参数。A05 **FAIL**，005 仍开放，006 重开，新增 007。[门禁](round-06/acceptance/gate-summary.json) |
| 07 | `421220c276f1a04c9307533bf5101b47977462aa` | 按批准方案补齐任务与时间窗绑定、账户选择授权、确定性事实与受控解释、引用和视图校验。正式独立 **PASS**，七项缺陷全关。[门禁](round-07/acceptance/gate-summary.json) |

## 6. 三次收尾方案审查与批准

| 审查 | 结论及处理 |
|---|---|
| 第一次，初版 | **REVISE**。要求明确活动任务与参数失效、真实模型的可见职责、可信 Observation 字段，并逐项冻结原有真实 SDK 检查。[审查一](rf-01-closure-review.md) · [本地方案原件](local-evidence/closure-review-01/original/rf-01-closure-plan.md) |
| 第二次，v1.1 | **REVISE**。已纳入方案的 005 和具名矩阵通过复核，仍须覆盖换选引起的授权失效及实际 Render/Update 入口的非法或重复视图拒绝。[审查二](rf-01-closure-review-02.md) · [本地方案原件](local-evidence/closure-review-02/original/rf-01-closure-plan.md) |
| 第三次，v1.2 | **APPROVE**。两处缺口均落入实施范围与补充断言，原 51 条保留。方案随后由用户正式批准执行。[本地审查三](rf-01-closure-review-03.md) · [用户批准记录](rf-01-closure-approval.md) |

冻结 v1.2 的 SHA-256 为 `e5d984203df08c9e97e1ec3f16fbc072a0fcc5b47438312c4f24f4775969ddf2`。第三次审查原件 SHA-256 为 `6e413dbb92f6220863659136633ab895ed109aede70221373acbc711089a6f7f`。三次审查的结论适用于方案，第七轮独立执行决定阶段门禁。[冻结方案](rf-01-closure-plan.md) · [冻结验收矩阵](round-07/development/frozen-acceptance-matrix.md)

## 7. 缺陷处理与关闭证据

| 缺陷 | 第七轮正式关闭依据 |
|---|---|
| RF-01-001 | Edge 确认同一 Run 的同一 Surface 更新至 revision 2，实际可见节点随更新变化。 |
| RF-01-002 | 现行配置、入口、问句和文档核对通过，原 SDK 真实链路通过。 |
| RF-01-003 | 实际查询验证空窗、闭区间端点和同窗列表及统计。 |
| RF-01-004 | Surface 先于文本到达时保持一个可见实例，混合消息顺序通过。 |
| RF-01-005 | A/D 六场前置澄清，实际 MCP 调用及 Surface 均为 0。FI-10、FI-11 复现旧候选的实际误转发，新候选阻止误转发。补参、兼容与下钻通过。 |
| RF-01-006 | 换选及过期授权按归属失效，合法新授权可单次使用。原资金流三场和九条可见回答逐条对账，独立验证终态与受控时限路径。 |
| RF-01-007 | 原合法引用贯通 ResultStore、Observation、工具及实际 SSE/Result API，下钻 Timeline 显示 8 条。非法、未知和重复视图拒绝，合法更新和 HTTP 200 / 403 对照通过。 |

[缺陷台账](defect-register.md) · [原始失败复验（本地）](round-07/acceptance/local-evidence/original-failure-retest.md) · [具名矩阵（本地）](round-07/acceptance/local-evidence/acceptance-matrix-results.md)

## 8. 最终强制验收

| 强制项 | 结论及范围 |
|---|---|
| A01 | **PASS**。四模块、有效 JAR 和 MCP App HTML、SAA 旧入口移除。 |
| A02 | **PASS**。三份依赖树通过，模块边界与合法 Spring AI MCP 依赖核对一致。 |
| A03 | **PASS**。第七轮 28 个候选文件差异在批准范围内，契约、锁文件及安全回归通过。 |
| A04 | **PASS**。frozen install、Maven clean → App build → test → package、SDK 测试及前端 typecheck/build 均退出 0。Maven test 与 package 各 101 通过、0 失败、2 默认跳过，既有 Host opt-in 在实际 MCP 批次执行。 |
| A05 | **PASS**。真实服务及业务回归 R01～R10、十类 Renderer、原 51 条具名检查及 5 组补充断言。 |
| A06 | **PASS**。现行使用指南、配置及 Compose 与四模块一致，Compose 配置校验退出 0。 |

验收在独立 detached worktree 检出受验候选，初末工作树均干净，跟踪差异及基线差异检查退出 0。门禁码为正式独立判定，报告记录了各实际执行命令和退出值。[正式报告（本地）](round-07/acceptance/local-evidence/acceptance.md) · [Git 终检（本地）](round-07/acceptance/local-evidence/final-git-verification.txt)

## 9. 真实模型与业务对账

- 原真实模型 SDK **8/8**，实际活动 Edge 原场 **10/10**，另有同线程补参原场通过。授权正例 B 的实际 MCP、Chart 与正文总数一致，空窗保持空结果，热力图分别反映分组数和活动次数。
- 真实 AgentScope、实际 MCP 与授权模型使用内置合成演示数据完成资金流 Edge 原 Q01、Q07～Q12 **3/3 场**。Q01 加载唯一 App，Q07～Q09 的展开、金额筛选和分页保持原交互。Q10～Q12 共 **9/9** 条可见回答逐笔核对时间、币种、方向、金额及范围，DOM 与 SSE 一致。
- 独立验收按每场实际 MCP 返回的根图选出获授权账户的四笔，以整数分复算分币种、分方向小计。模型解释遵守样本范围，九条可见回答均有唯一正常终态。原始请求、逐笔明细和凭据指纹保留在本地专项证据中。

[专项及业务对账（本地）](round-07/acceptance/local-evidence/specialty-review.md) · [九条可见回答对账（本地）](round-07/acceptance/local-evidence/execution/real/app-visible-reconciliation.json)

## 10. 新增机制、职责边界和后续建议

| 机制 | 当前职责边界 |
|---|---|
| 活动查询前置澄清和授权 | 应用层按租户、用户、会话及任务代次绑定当前人员、用途、城市和明确时间窗。信息不足先澄清，工具调用前再次核对，获批下钻继承同一范围。 |
| App 账户选择和样本授权 | 前端处理待确认和迟到回执。Host 按确认账户、Graph 和选择代次校验一次性跟随和已授快照。换选、替换、关闭、过期使旧授权失效，只读分页延续原样本。 |
| 确定性事实和真实模型解释 | 服务器从授权交易按原币、方向生成事实与小计。受控模型选择决定可见解读重点，样本事实、授权与工具副作用由服务端控制。 |
| 引用保护和视图执行 | 可信 resultRef 保持完整，业务文字和公开投影继续脱敏。推荐与实际 Render/Update 共同校验合法且唯一的视图，拒绝路径保持已有 Surface。 |

本阶段超出单纯的模块搬迁，补齐了正式验收要求的应用层业务前置校验、授权与可见事实边界。现行 AG-UI 线格式、Vue SDK 和内存运行状态仍是当前实现。RF-02 可按任务书评估原生协议映射，RF-03 承接官方客户端，RF-04 承接恢复、持久化和冷 Docker 构建。开放性资金流推理以及进一步抽离业务策略按 `BUS-01` 草案单独审批。[方案边界](rf-01-closure-plan.md#12-bus-01-与单独批准事项) · [实施任务书](../ag-ui-refactor-implementation.md)

真实场次数仅覆盖冻结矩阵，第六轮模型流超时的远端起因仍未确认。仓库外自定义视图缺乏实际消费者验证。历史 SDK-B 辅助正则有一次措辞误报，原强制测试通过，同次捕获的独立数值对账通过。以上为独立验收记录的限制，无新增阻塞或延期项。[正式报告（本地）](round-07/acceptance/local-evidence/acceptance.md) · [复验记录（本地）](round-07/acceptance/local-evidence/original-failure-retest.md)

## 11. 归档和证据范围

现行治理规则为 `AGENTS.md` v1.1，原始 v1.0 规则、任务书及 SHA-256 清单归档于 `governance/v1.0/`。第七轮具名 SHA-256 清单 19 项、证据清单 407 项全部匹配，前两版方案及其审查文件哈希也与归档记录一致。[冻结规范](../governance/v1.0/SHA256SUMS) · [具名哈希（本地）](round-07/acceptance/local-evidence/specification-hashes.txt) · [证据哈希（本地）](round-07/acceptance/local-evidence/evidence-sha256.txt)

七轮目录保留开发与独立验收索引，第 2 轮初验与补验分开。正式通过原件位于 `round-07/acceptance/local-evidence/`，完整模型、SSE、认证相关证据、日志、样本账本和原始迁移清单由 Git 忽略规则保护。含本机路径的第三次方案审查、第七轮开发实施报告和候选交接 JSON 也保留原件并忽略。公开门禁摘要记录正式原件的 SHA-256，可用于定位和交叉核对。[原始门禁（本地）](round-07/acceptance/local-evidence/gate-result.json) · [开发报告（本地）](round-07/development/implementation.md) · [开发交接（本地）](round-07/development/candidate-handoff.json) · [归档规则](../.gitignore)

## 12. RF-02 准入及锁定基线

| 字段 | 值 |
|---|---|
| nextStageAllowed | `true` |
| nextStageId | `RF-02` |
| previousGateSha | `421220c276f1a04c9307533bf5101b47977462aa` |
| RF-02 代码 baselineSha | `421220c276f1a04c9307533bf5101b47977462aa` |
| 治理文档版本 | `AGENTS.md` v1.1，原实施、验收任务书 v1.0。RF-02 开工交接另行记录所使用的治理版本与哈希。 |

代码基线由实际受验提交锁定。结项文档 SHA 和 GitHub 分支 HEAD 在 Git 交付记录中单列。RF-02 开发分支待用户授权后从上述代码基线建立。[独立门禁摘要](round-07/acceptance/gate-summary.json) · [协作与门禁规则](../../../AGENTS.md)
