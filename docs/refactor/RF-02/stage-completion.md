# RF-02 阶段结项报告

**正式独立验收 PASS。** 唯一受验通过的代码提交为 `b4bd2f57c01e049d8666e58c3fa24093caf631a8`。第二轮独立门禁允许 RF-03，退出值为 `0`。[最终公开门禁摘要](round-02/acceptance/gate-summary.json) · [正式报告与证据索引](round-02/acceptance/README.md)

| 字段 | 值 |
| --- | --- |
| 阶段、分支、正式通过轮次 | `RF-02`，`refactor/rf-02`，`2` |
| previousGateSha、baselineSha | `421220c276f1a04c9307533bf5101b47977462aa` |
| implementationStartSha | `9a6a2d7ac09b1d634a0c8352339e70369633a83d` |
| previousCandidateSha | `145c344191f6c830bb2040c93e5bad38d7b27570` |
| acceptedCandidateSha | `b4bd2f57c01e049d8666e58c3fa24093caf631a8` |
| 门禁、下一阶段 | `PASS`，`gateExitCode=0`，`nextStageAllowed=true`，`nextStageId=RF-03` |

结项文档提交和治理提交独立于受验代码提交。远程分支若指向归档后的后继提交，RF-03 仍须以表中精确受验提交为代码基线。[Git 与交接原则](../../AGENTS.md)

## 1. 原始目标、方案审查与实施批次

目标是原生使用 AgentScope 的 AG-UI 请求、事件和编码，移除双 Runtime 遗留的完整转换链，保留薄 Web 接入、必须的兼容与安全边界、富交互和已通过的 RF-01 行为。官方 AG-UI 目标为固定的 1.0 合约，AgentScope Java 为 2.0.5。[实施任务书](../ag-ui-refactor-implementation.md) · [冻结协议目标](protocol-target.md)

第一次独立方案审查为 `REVISE`。它认可薄 WebFlux Controller 的可行性，要求补实工具参数收束信号、媒体降级、审批完整集合及原子领取、State 和终态兼容。第二次定向审查为 `APPROVE`。Starter 与薄 Controller 均完成隔离 HTTP 实验，经对照保留薄 Controller，以便继续在同一入口实施可信主体、授权重放、取消、Result 和 App 约束。正式批准冻结五份草案和 101 条清单，生产范围及关键依赖保持锁定。[预检](preflight.md) · [首次定向修订](design-revision-01.md) · [第二次独立方案审查](design-review-02.md) · [正式批准](approval.md)

| 批次 | 实际建设 |
| --- | --- |
| A | 验证 Starter 和现有 Web 入口接入原生 Adapter。以独立 HTTP/SSE、官方校验器和受控源事件确认兼容边界。 |
| B | 迁移原生请求、事件、运行身份和 SSE 出口。交付三条执行路径、工具收束、审批恢复、State、Rich UI 与旧 Vue 的兼容。 |
| C | 固定候选后按冻结矩阵执行构建、官方互操作、协议与安全场景、RF-01 累计回归及真实模型对账。第二轮针对缺陷 RF-02-002 完成批准的路线 B 并重新独立全量验证。 |

[冻结实施计划](implementation-plan.md#4-三个内部实施批次) · [冻结清单](check-manifest.json)

## 2. 已交付架构

| 能力 | 实际交付 |
| --- | --- |
| 请求及事件 | `AgUiRunInputDecoder` 校验有界请求并反序列化为原生 `RunAgentInput`。标准事件使用 `AguiEvent`，`AgUiWire` 复用原生 `AguiEventEncoder` 并投影必要字段。 |
| Web 入口 | `AgUiController` 是薄 WebFlux 接入层，通过作用域 Run 账本注册、重放、取消及发布 SSE。原生 Adapter 保持外部 AG-UI 标识，内部 session 绑定可信租户、用户和线程。 |
| 普通 Agent | 原生 `AguiAgentAdapter` 执行并产生普通文本、后端工具和原生 CUSTOM。工具结果经输出投影保留合法 ID、工具关联和安全摘要。 |
| 确定性澄清 | 活动任务缺少必要输入时由可信策略生成标准文本，正常结束当前 Run。合法补参、历史条件及下钻按原业务范围进入工具执行。 |
| 受控跟随分析 | 以授权 App 选择及快照生成确定性事实和范围。真实模型在限定输出内提供解读，通过标准文本链路呈现，保留后续上下文与异常收束。 |
| 工具时序 | `AgentScopeToolEvents` 以真实源事件和最终工具对象确定参数结束，按 call ID 关联合并分片、父消息、结束帧与结果，限制每调用和每 Run 的在途记录与 UTF-8 字节。覆盖交错、迟到、超限、失败、取消和脱敏，保持实际工具调用单次。 |
| 合法媒体降级 | 校验多模态结构及来源，跳过模型不可用的合法媒体，保持其余文本顺序。无可用文本时返回明确结果，非法媒体或输入仍拒绝。 |
| HITL | 原生 interrupt 保留必要字段和父 Run 关联。运行账本核验主体、期限及完整集合，同一进程内原子领取并拒绝重放。普通批准、拒绝及放弃按实际契约处理。 |
| State 及终态 | 从已接受的应用共享 State 生成权威快照，保留普通、澄清、跟随及恢复路径的一致性。19 个独立对照通过。显式取消保持标准 `cancelled`，错误、超时和完成有独立终态。 |
| 安全边界 | 服务器解析可信主体，拒绝伪造消息角色、跨主体重放和越权 Result/App；跨片参数、结果、事件及错误经安全投影和脱敏。完整授权数据仍通过受控 Result/App API 访问。 |
| Rich UI、MCP Apps 和旧 Vue | 继续单次发布 `ui.surface.create`、`ui.surface.update`、`mcp.app.create` 原生 CUSTOM。保留十类 Renderer、沙箱、直接查询、Surface 更新顺序、账户选择及后续授权。旧 Vue 仅适配标准终态、标识和安全摘要。 |

当前 **不支持编辑审批参数**。能力接口公布 `approvalArgumentEditing: false`，实际发布的 permissions 响应 Schema 仅允许 `approved` 和有界 `reason`。即便某次参数替换符合旧公开 Schema 或工具参数格式，直接编辑仍在登记和领取审批前拒绝，无法进入原生恢复绕过参数级权限检查。拒绝编辑后，同一父 Run 的原审批仍可合法消费。HITL 的原子领取和副作用保证限于本阶段已验证的单进程范围。[独立协议与 State 核对](round-02/acceptance/local-evidence/native-protocol-interop.md) · [审批专项](round-02/acceptance/local-evidence/specialty-review.md)

## 3. 三个精确版本的源码及架构统计

对每个 Git 树统计。Java 使用 `src/main/java` 与 `src/test/java` 的 `.java` 文件。前端使用 Vue 示例、SDK、资金流示例和沙箱的生产源码，含各自运行所需的手写 HTML 及沙箱服务入口，排除前端测试、构建配置、依赖及产物。物理行包括空行和注释，末行无 LF 时计一行，字节为 Git blob 原始字节。Maven 模块数取根 POM 的 `module`，不计聚合根。

| 指标 | 原始工程 `2f0c2816d8834f36e895d6e330c3223337b95d10` | RF-01 `421220c276f1a04c9307533bf5101b47977462aa` | RF-02 `b4bd2f57c01e049d8666e58c3fa24093caf631a8` |
| --- | ---: | ---: | ---: |
| Maven 子模块 | 12 | 4 | 4 |
| Java 生产文件 | 197 | 167 | 161 |
| Java 生产物理行 | 8,467 | 8,168 | 8,353 |
| Java 生产字节 | 384,957 | 378,565 | 394,380 |
| Java 测试文件 | 34 | 34 | 36 |
| Java 测试物理行 | 1,893 | 2,741 | 3,242 |
| Java 测试字节 | 98,774 | 152,403 | 180,033 |
| 前端源码文件 | 36 | 36 | 36 |
| 前端源码物理行 | 3,021 | 3,120 | 3,131 |
| 前端源码字节 | 128,628 | 133,034 | 133,682 |
| 自定义完整请求模型 | 1 | 1 | 0 |
| 自定义标准事件包装类 | 1 | 1 | 0 |
| 本阶段删除的旧协议类型和转换文件在树中数量 | 9 | 9 | 0 |
| 普通 Agent 主链二次协议模型转换 | 2 | 2 | 0 |
| 社区 Java AG-UI 依赖 | `0.1.1` | `0.1.1` | 移除 |

旧请求模型为 `AgUiRunAgentInput`，旧标准事件包装为 `StandardRuntimeEvent`。移除文件为上述两类以及 `AgUiEventEncoder`、`AgUiEventTranslator`、`AgentScopeAgUiEventMapper`、`RichRuntimeEvent`、`CustomRuntimeEvent`、`SurfaceCreated`、`SurfaceUpdated`。RF-01 树中这九个文件共 729 行、31,318 字节。POM 移除了 `com.ag-ui.community:java-core` 和 `ag-ui-java.version`。原生 Adapter 的一次上游事件映射和最终线编码保留。表中两次二次转换指原生标准事件经项目包装，再构造成社区标准事件。新路径是原生事件经必要字段投影后直接编码。[独立架构与依赖核对](round-02/acceptance/local-evidence/architecture-dependencies.md)

候选中明确的六个边界文件共 **1,385 行、68,599 字节**。其中 `AgUiWire` 51 行、`AgUiResponses` 23 行处理线级投影与标准回复，`AgentScopeToolEvents` 397 行处理有界工具时序，`AgUiRunInputDecoder` 281 行处理输入和安全验证，`AgUiController` 148 行负责 Web/SSE 入口，`AgUiEventStream` 485 行维护受保护的运行和审批账本。该合计包含保留并扩充的服务边界。相对 RF-01，生产文件减少 6 个，物理行增加 185 行，字节增加 15,815。精简发生在请求和事件模型及中间转换链，新增规模用于协议兼容、安全和运行管理。`McpResult`、`PresentationHint`、Result/Surface 能力、Renderer 和 App Host 保持为业务扩展。[本地 Git 树统计和核查](local-evidence/closeout-verification.json)

## 4. 正式验收和缺陷闭环

| 历史门禁 | 精确候选 | 结论及处理 |
| --- | --- | --- |
| 第一次正式验收 | `145c344191f6c830bb2040c93e5bad38d7b27570` | `BLOCKED`，退出值 2。两处冻结原件格式诊断导致治理预检阻塞。[门禁](round-01/acceptance/gate-summary.json) |
| 第一次补充 01 | `145c344191f6c830bb2040c93e5bad38d7b27570` | `FAIL`，退出值 1。RF-02-001 有限例外解除。实际公开的编辑 Schema 和恢复行为不一致，RF-02-002 阻断。[门禁](round-01/supplement-01/gate-summary.json) |
| 第二次正式验收 | `b4bd2f57c01e049d8666e58c3fa24093caf631a8` | `PASS`，退出值 0。两项缺陷均关闭，RF-01-001～007 保持关闭。[门禁](round-02/acceptance/gate-summary.json) |

RF-02-001 是治理例外解除。两处冻结字节与第一轮原件一致，新候选取得限定续批，正式全量 `git diff --check` 仍退出 **2**，增量及其他路径退出 **0**。RF-02-002 先复现旧候选编辑请求 HTTP 400 和原参数普通恢复的对照，再经专项批准校正公开能力。独立复验中五条编辑请求均被拒绝，未登记子 Run、未领取审批，工具执行和副作用均为零，随后同父 Run 原参数普通批准恰一次。`OPTIONAL-EDIT` 在旧候选的 `FAIL` 仍为历史事实，新候选按实际声明的条件判为 `NOT_APPLICABLE`。[缺陷台账](defect-register.md)

本轮 A01～A08 全部通过。101 条检查为 **98 通过、0 失败、1 未执行、2 不适用**，98 条强制检查全部通过。两项不适用为 `OPTIONAL-EDIT` 和 `DEFER-LATER`，未执行项为 Servlet 非阻塞观察 `OBS-SERVLET`。门禁退出值按验收任务书登记，验收方未执行自动 Stage Gate 脚本。[正式逐项结果](round-02/acceptance/local-evidence/acceptance-matrix-results.json)

官方 `@ag-ui/client` HttpAgent 和 Schema 实际通过。独立核对 **77 条捕获流、2,719 帧**，结构及时序错误为 0。RF-01 原 51 条具名检查及 5 组补充全部通过，历史七项缺陷保持关闭。真实模型 SDK 8/8、资金流浏览器 3/3、Q10～Q12 用户可见回答独立对账 9/9，另有一次官方真实模型烟雾通过。四模块安装、构建及打包、Maven 依赖树、前端类型与构建、Compose 和浏览器套件按独立报告完成。Maven 默认 115 个测试中 113 通过、2 跳过，默认 SDK 12 通过、10 跳过且确定性 SDK 22/22，默认浏览器 4 通过、1 跳过。需要实际环境的检查另有独立执行证据。[运行统计](round-02/acceptance/local-evidence/run-quantities.json) · [RF-01 累计报告](round-02/acceptance/local-evidence/rf-01-cumulative-regression.md) · [真实模型对账](round-02/acceptance/local-evidence/real-model-reconciliation.md)

## 5. 已知限制、归档与 RF-03 准入

审批参数编辑不可用，Servlet 观察项未执行。单进程审批恢复和副作用断言的范围如上。持久化恢复、跨进程及跨实例保证、生产级认证部署和稳定性仍按 RF-04 范围验收。独立验收保留一次确定性夹具重复 Content-Type 所致的 HTTP 415 日志，修正独立夹具后复验通过，真实模型场次按冻结次数执行。[正式报告和终检](round-02/acceptance/README.md)

三份原始门禁和分别索引的 23、534、418 份证据已重新校验。正式 PASS 原件 SHA-256 为 `95362585d6cff19b96c50c65d21dc178d233e7ac817905fb05048044c3ace944`，正式报告为 `4ae26338b2991db31e783547d9d6d3edd392a1381d7ed0ea80b2b3fdf6cdbc48`，逐项结果为 `e0cfb56981e0710117be552e085a6c468b7f028d01c4ec94e6254a7ee61a6fdb`。完整信号帧、模型记录、认证数据和业务对账明细由受控 `local-evidence/` 保存。公开摘要按原件相对路径和哈希追溯。[阶段归档索引](stage-summary.md)

| RF-03 准入字段 | 登记值 |
| --- | --- |
| nextStageId | `RF-03` |
| previousGateSha、baselineSha | `b4bd2f57c01e049d8666e58c3fa24093caf631a8` |
| 拟创建开发分支 | `refactor/rf-03` |
| 拟使用治理规范 | `AGENTS.md` v1.2 |

RF-03 须完整保留 RF-01 和 RF-02 已通过的业务功能、安全、隔离及协议契约。本次操作仅登记准入，后续开发须取得用户开工授权。[v1.2 变更说明](../governance/v1.2/changes.md)
