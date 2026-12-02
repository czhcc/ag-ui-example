# RF-02 第二轮 HITL 编辑审批修复决策

**BLOCKED，等待用户专项批准路线 B。** 本轮完成旧候选复现、原生能力验证和冻结范围核对，生产修复尚未实施。

| 字段 | 值 |
| --- | --- |
| stageId / reviewRound | RF-02 / 2 |
| developmentBranch | `refactor/rf-02` |
| baselineSha / previousGateSha | `421220c276f1a04c9307533bf5101b47977462aa` |
| implementationStartSha | `9a6a2d7ac09b1d634a0c8352339e70369633a83d` |
| previousCandidateSha / 当前 HEAD | `145c344191f6c830bb2040c93e5bad38d7b27570` |
| candidateSha | 尚未产生 |
| 正式门禁 | 补充 01 FAIL，`nextStageAllowed=false` |

当前分支和三条祖先检查均正确，跟踪文件及暂存区均干净。此前的未跟踪文件是已核对的报告、索引和批准记录。第一次正式 BLOCKED 和补充 01 FAIL 分开保留。14 个冻结文件 SHA-256 全部匹配，其中 12 个跟踪文件与旧候选 Git blob 逐字节一致。[初次归档](../../round-01/acceptance/README.md) · [补充 01 正式门禁](../../round-01/supplement-01/local-evidence/gate-result.json) · [本轮冻结与 Git 复核](local-evidence/freeze-audit.json)

## 旧候选复现

在字节精确的旧候选独立工作树，用原独立验收脚本、原问句、原编辑值和原判定复跑。脚本 SHA-256 为 `61126aa292e60dc46f72289389571112312a7adac4ad12171426f4bfa6ed17aa`。每次使用当场实际返回的两个中断 ID。

| 步骤 | 实际结果 |
| --- | --- |
| 发起父 Run | HTTP 200，末帧为两个真实 interrupt。两份公开 `responseSchema` 都声明对象型 `editedArgs`。工具执行 0 次。 |
| 提交完整编辑恢复 | 批准一项，提交 `{"value":"edited-safe-value"}`，拒绝另一项。HTTP 400 `INVALID_RESUME`。没有 SSE 帧，编辑工具执行和无害副作用均为 0。 |
| 同一父 Run 用普通批准恢复 | HTTP 200。批准项按原参数 `allowed` 执行恰好一次，拒绝项执行 0 次。恢复 Run 唯一终态为 `RUN_FINISHED`，证明编辑拒绝未消费父审批。 |

原脚本退出 1，按其判定复现缺陷。另用旧候选实际类路径运行原官方客户端互操作脚本，普通批准/拒绝、集合完整性、过期、并发领取、重复恢复及副作用计数对照退出 0。[复现输入、HTTP、SSE 与工具计数](local-evidence/old-candidate-repro/edited-args-probe.json) · [复现退出码](local-evidence/old-candidate-repro/reproduction.log) · [普通恢复对照](local-evidence/old-candidate-standard-interop.log)

## 根因

1. AgentScope Java 2.0.5 的 `PermissionConfirmEventConverter.CONFIRM_RESPONSE_SCHEMA` 声明 `editedArgs` 为完整替换对象。原生中断同时携带工具调用 ID、原始工具名和原参数等受信任元数据。
2. 本工程的 `AgUiEventStream.captureApprovals` 在登记中断时保留原生 Schema，在发布公开中断时脱敏消息并去掉内部门禁元数据，Schema 仍原样传出。能力端点和 README 没有另外声明该能力。上一轮开发自测只据 capability/说明判断条件项适用性，漏查了 SSE 里的机器可读声明。
3. 同一账本的 `validDecision` 对 `resolved` 的 `editedArgs` 无条件拒绝，且在原子领取前执行。原生 Adapter 从未收到此编辑。公开 Schema 与入口校验各自表达了不同的支持范围。
4. 原生确有替换能力。适配器的 `AguiMessageConverter.toConfirmResultMsg` 以编辑对象重建 `ToolUseBlock`。核心 `ReActAgent.applyConfirmResults` 将已确认调用置为 `ALLOWED`，`evaluateOne` 对该状态直接放行，跳过通用参数级权限决策。本工程的 `AgentScopeMcpTool` 仍有下游业务 Guard，但它在账本领取后运行，无法通用地证明编辑与原审批授权范围等价，也无法为无效编辑保留尚未消费的批准。应用的现有 Guard 继续适用，不能用它替代通用的编辑授权。

锁定版本的原生隔离探针用合成标签和内存计数验证两条实际分支。原始参数判定为 ASK。合法替换被实际工具收到一次；第二组替换在独立调用原生参数级权限引擎时明确判定为 DENY，使用原生恢复仍被实际工具收到一次。后一项只发生在隔离探针，旧候选公开接口对编辑仍返回 400 且执行为零。[候选账本源码](../../../../../agent-ui-core/src/main/java/com/ac/agui/web/stream/AgUiEventStream.java) · [原生探针源码](local-evidence/NativeEditScopeProbe.java) · [原生探针记录](local-evidence/native-edit-scope-probe.log)

## 五条强制失败与编辑条件项

| 检查 | 独立记录中的具体关联 |
| --- | --- |
| P07 | 原中断 Schema 明示编辑，真实恢复拒绝满足该 Schema 的编辑对象。普通批准、拒绝、过期及并发一次消费通过。 |
| R11 | 复用 P07 的实际工具与副作用证据。已声明的编辑未正确恢复；批准和拒绝的基本行为通过。 |
| RF-02-A04 | 标准结构和常规生命周期有通过证据。中断线上契约与实际恢复行为不一致使该聚合项失败。 |
| RF-02-A07 | State 和取消语义通过，公开 Schema 声明的编辑能力缺少实际支持，能力声明检查失败。 |
| RF-02-A08 | 构建、安全隔离和 RF-01 累计回归通过，强制 P07/R11 的缺口导致聚合项失败。 |
| OPTIONAL-EDIT | 旧候选的公开 Schema 已触发条件，结论是适用且实测失败。前端或 README 未另行宣传，不改变这项历史判定。 |

独立清单记录 93 通过、6 失败（其中 5 条强制）、1 未执行、1 不适用。逐项对照未发现另外五项存在独立于 RF-02-002 的失败原因。[独立逐项矩阵](../../round-01/supplement-01/local-evidence/acceptance-matrix-results.json)

## 路线比较

| 路线 | 可行性与影响 |
| --- | --- |
| A，实施已声明的编辑 | 固定规范将 `responseSchema` 用作响应契约，并未要求 `editedArgs`。原方案及强制项仅要求已批准、已声明的编辑可用。原生能替换参数，但隔离证据证明直接接入不会重新执行参数级授权。安全实施需要逐工具定义可编辑字段和原审批范围的等价约束，校验完整工具 Schema、可信归属、当前权限及业务 Guard；还须和账本领取建立一致性，让无效编辑保留整个审批集合。现有通用审批层不具备这套范围约束，仅删除拒绝分支或将校验移到工具执行阶段均不满足本轮授权。若要求保留编辑能力，需先批准独立的授权设计与工具范围。 |
| B，发布并验证实际支持的审批契约 | 建议。仅针对已知 AgentScope 权限确认型中断，从同一规则生成公开 Schema 并在领取前验证；明确允许普通批准、拒绝及现有显式放弃。公开 Schema 关闭未声明成员，能力接口显式标注编辑不可用，按现有业务限额处理原因文本。保留内部原中断及元数据给原生 Adapter。对提交编辑字段的恢复显式拒绝，包括试图附在取消条目上的编辑；验证失败时保持父审批完整，计数为零。只需调整审批边界、capability、回归和非冻结说明。 |

原实施任务与固定规范要求正确恢复和声明一致。路线 B 不增加生产功能，不改变普通审批能力，也不修改任何冻结任务书或 101 条清单。但它会撤回旧候选公开 Schema 的编辑承诺，因此涉及公开能力范围变化。只有专项批准、实现与验证后，才能由独立验收依据新候选的实际公开 Schema 和 capability 重新判断 `OPTIONAL-EDIT` 适用性。其旧候选 FAIL 及证据原样保留，P07 和 R11 继续强制。[锁定官方中断恢复规范](https://github.com/ag-ui-protocol/ag-ui/blob/96caee88f5e441d4901d626b5d199a3e9de7c667/docs/spec/1.0/basic/patterns/interrupt-resume.mdx) · [冻结实施方案](../../implementation-plan.md) · [冻结验收清单](../../check-manifest.json)

## 专项批准及后续验证

**请专项批准路线 B**，范围限于撤回权限确认 Schema 中的 `editedArgs` 声明，保持编辑请求的安全拒绝，并让 capability 明示不可编辑。冻结清单判据保持原样。待独立验收按新候选实际证据重新判断编辑条件项。

获批后保留原失败脚本与历史输出，另做公开 Schema 和实际请求的对照。验证合法普通批准、拒绝、放弃，全量集合，错主体、父 Run、中断 ID，过期，非法及未声明编辑、拒绝后能重新提交普通批准，原子竞争、同请求重放及实际调用和无害副作用计数。专项通过后才对新快照执行冻结的 101 条检查和 98 条强制项，包括原真实 SDK 八项、资金流三场及九条业务对账。截至本报告，仅执行了旧候选复现、旧候选普通互操作对照和原生隔离探针。修复后专项及全量开发回归尚未执行；没有生成新候选，生产代码、正式测试及冻结文件均未修改。

## RF-02-001 两处有限例外

| 原诊断 | 冻结文件 SHA-256 | 本轮复核 |
| --- | --- | --- |
| `design-review-02.md:64` CRLF，`0D 0A` | `63b94d7331de62345d84021fb1f7dcfb3fee3ed63cfc5be0cce36131d410dd1c` | 与旧候选逐字节相同。 |
| `implementation-plan.md:115` 尾空格，`20 0A` | `e155f65037eb49904426c3e6e2c650c005e1c713741a2855ffbf605c56e34b13` | 与旧候选逐字节相同。 |

基线至旧候选原始差异检查退出 2，仍只有上述两条诊断；旧候选至当前 HEAD 退出 0。旧例外只绑定第一次候选。第二轮候选产生时应重新核对完整 SHA、冻结字节和原始诊断，在交接中按候选 SHA 另列两处延续批准。[原例外批准](../../round-01/supplement-01/document-whitespace-exception-approval.md) · [原始诊断及字节对照](local-evidence/freeze-audit.json)

| 冻结文件 | SHA-256 |
| --- | --- |
| approval.md | `e244253a4e012d6fb359e7eacbd2b241ef7a78c513931b75a6cce54e2ae53a52` |
| check-manifest.json | `82441fa98b4b8db89f86ee229a8c9e199e5dab4a8ecfba12c35e0f142bdff897` |
