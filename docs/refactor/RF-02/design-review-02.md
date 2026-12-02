# RF-02 实施方案第二次定向独立审查

**结论 APPROVE，建议批准定向修订后的实施方案。** 首次审查 R1～R4 的方案缺口均已落实。关键源事件、原生权限恢复和实际 HTTP/SSE 互操作已获得隔离实证。正式工程中的预算、权限、状态、旧 Vue 和业务行为继续由候选强制验收判定。此结论适用于方案，正式开工须由用户批准。[第一次独立审查](design-review.md) · [定向修订记录](design-revision-01.md)

## 基线、工作区和审查版本

| 核查 | 实际结果 |
|---|---|
| 阶段基线 | RF-01 第七轮正式门禁为 PASS，`gateExitCode=0`、`nextStageAllowed=true`、`nextStageId=RF-02`。正式门禁 SHA-256 为 `23c01361319c8333c077d0857b5d309ffb795d155875bff6c208e6e8fcd56cbb`。RF-02 的 `baselineSha=previousGateSha=421220c276f1a04c9307533bf5101b47977462aa`。 |
| 当前检出 | `refactor/rf-02` 的实际 HEAD 为 `9a6a2d7ac09b1d634a0c8352339e70369633a83d`，基线祖先检查退出 0。与 RF-01 结项文档提交 `47107775475be74418ede1f666bccc6e34af720a` 的 Git tree 均为 `18dadf760df4859e6528e8f4fddc028a6d71b5ec`。 |
| 改动及归档 | 基线至 HEAD 的 44 项均为治理或归档文件。进入审查时，共有 8 项未跟踪的 RF-02 文档及草案，跟踪区和暂存区干净。原审查和五份原草案共 6 项归档哈希全部相符，新增隔离证据清单 51 项全部匹配。原审查 SHA-256 为 `ca6a33eadca1b13857a2b8143596b7d630c384e5a1d533ccaf3767d99d88f620`。 |

[AGENTS](../../../AGENTS.md) · [原实施任务书](../ag-ui-refactor-implementation.md) · [原验收任务书](../ag-ui-refactor-acceptance.md) · [RF-01 正式门禁](../RF-01/round-07/acceptance/local-evidence/gate-result.json) · [第一轮原档校验清单](local-evidence/design-revision-01/round-01-reviewed-drafts/SHA256SUMS) · [本轮证据校验清单](local-evidence/design-revision-01/artifact-sha256.txt)

| 草案 | 修订前归档 SHA-256 | 本次受审 SHA-256 |
|---|---|---|
| [preflight.md](preflight.md) | `cdb13df591c5d500e5b88c3a48525503d9abdb9d2553ae79310ad4e1a468797a` | `51d5dc02a3677ae32d426002b4475d9499abdf694abc672d6bcb461b3de19803` |
| [implementation-plan.md](implementation-plan.md) | `d7807b0f0add9a543a091afcca908d77b361107418daf38fce7c2ec90825d1a5` | `e155f65037eb49904426c3e6e2c650c005e1c713741a2855ffbf605c56e34b13` |
| [protocol-target.md](protocol-target.md) | `30730ee0b819225b7ce2428b0d6857c734015025153240017ae11a513d16f2fa` | `2952f24ada42efed3e61287211ba239a8480b7ca1f9520ecc80f51a2090178ce` |
| [rf-01-cumulative-regression.md](rf-01-cumulative-regression.md) | `b383f0d63f04770f27774602e03ea3908572d885546767e84062fc42c9704be7` | `057be0a767d2aebb8df9ffa66f7094a299f97e56cb66e33350a48680992938ab` |
| [check-manifest-draft.json](check-manifest-draft.json) | `2e387a3002a617736787730d7d713bc5aea971d50eea8691db37a97241f26058` | `66619c32e057bbdf2fc2efa790da870e46154f6f42161ef218c7d1f5b3288698` |

## 四项意见的处理结果

在独立系统临时目录，以 JDK 21 和原 Maven classpath 重编译三套定向夹具，按相同 npm lock 执行 `npm ci --offline --ignore-scripts --no-audit --no-fund`，安装 19 个包。随后执行 `node revision-http.mjs`、`node approval-set.mjs` 和 `node media-probe.mjs`，各退出 0。原证据目录保持原字节。Java 挂点的本地源码与正式 AgentScope 2.0.5 提交的 `ModelCallEndEvent`、`ActingInput`、`RequireUserConfirmEvent` 和 `AgentEventConverterRegistry` Git blob 一致。固定 Schema 和五份行为正文的本地 Git blob 也与已核对的官方提交一致。[隔离源码、命令和证据](local-evidence/design-revision-01/README.md) · [AG-UI 固定提交](https://github.com/ag-ui-protocol/ag-ui/commit/96caee88f5e441d4901d626b5d199a3e9de7c667) · [AgentScope 固定提交](https://github.com/agentscope-ai/agentscope-java/tree/5df96ea7262e9d2e50953cdb1ac01061ff6e6002)

### R1 工具参数生命周期 · 已落实

§10.1 以同一个 Run、`toolCallId` 与 `replyId` 关联源事件。公开 Enricher 即使遇到零原生输出帧，也能观察源 `ModelCallEndEvent`。该事件确认模型已结束本次生成；完整、权威的生效参数可由 `ActingInput.toolCalls()` 或真实审批对象取得。复跑观察到两次提前 END，四片均早于 model-end，acting 随后取得 alpha、beta 完整参数；两工具各实际执行一次，beta 先完成。收到的 HTTP/SSE 经过固定 Schema，每个 call 独立关闭、仅一个 RESULT；官方 HttpAgent 所见帧与线帧完全一致。原始异常分片及离线重放单独保留。[本轮启动及工具实录](local-evidence/design-revision-01/revision-http-server.log) · [HTTP 与官方 Client](local-evidence/design-revision-01/revision-http-results.json) · [原异常](local-evidence/preparation-02/fragment-order-result.json) · [公开事件扩展点](https://github.com/agentscope-ai/agentscope-java/blob/5df96ea7262e9d2e50953cdb1ac01061ff6e6002/agentscope-extensions/agentscope-extensions-protocol/agentscope-extensions-agui/src/main/java/io/agentscope/core/agui/adapter/strategy/AgentEventConverterRegistry.java)

方案按调用缓冲完整片段并做安全投影，再释放真实 END，区分合法无参、提前 RESULT、迟到片、重复或冲突帧和合法重开。预算明确到单调用和整 Run，包括总字节、在途调用、记录数及清理条件。触发取消、超时、缺失、溢出或异常时，终态和清理由同一账本管理。工具调度、Guard 和权限留在既有执行链，兼容出口不重放工具。P05/P11 强制候选用真实 Adapter → 兼容处理 → HTTP/SSE → 官方 Client，对照跨片脱敏和实际调用账本。原生类型、Encoder 和合法事件仍透传，窄出口未恢复旧全量协议框架。[实施方案 §10.1](implementation-plan.md#101-工具参数完成与对外发布r1) · [固定工具规范](https://github.com/ag-ui-protocol/ag-ui/blob/96caee88f5e441d4901d626b5d199a3e9de7c667/docs/spec/1.0/events/tool-calls.mdx)

### R2 多模态输入 · 已落实

§10.2 区分模型能力、结构校验和真实安全策略。合法但本次模型无法使用的部件被跳过，有效文字保留原顺序。未获准的来源不会外取，外部 provider 的文件句柄保持不透明。已授权工具消息在部件全部丢弃时按标准保留原关联并使用空文本。隔离实际 Adapter 内模型收到一次 `First|Second`，混合图像请求 200 且唯一正常结束；结构非法和来源策略拒绝分别为 400，均未启动 Run。P03 继续验证空余输入、支持组合、兼容未知成员及实际读取计数。[实施方案 §10.2](implementation-plan.md#102-媒体能力与安全入口r2) · [原 HTTP 证据](local-evidence/design-revision-01/media-probe-results.json) · [模型入口记录](local-evidence/design-revision-01/media-probe-server.log) · [固定输入规范](https://github.com/ag-ui-protocol/ag-ui/blob/96caee88f5e441d4901d626b5d199a3e9de7c667/docs/spec/1.0/basic/run-input.mdx)

### R3 HITL 审批恢复 · 已落实

§10.3 在可信主体、内部会话、外部 thread 和正确父 Run 下保存完整原生 Interrupt 集合，逐项校验 ID、状态、响应 Schema、权限和有效期。Run 注册和领取在同一原子更新中完成。注册失败保留许可；工具已开始或副作用未知时许可保持消费状态，同指纹重放只读取已录 SSE。过期禁止 resolved，并保留受限的显式放弃路径。单进程账本内的消费保证与 RF-04 的持久和跨进程语义有清晰边界。[实施方案 §10.3](implementation-plan.md#103-审批完整集合及原子领取r3) · [固定审批恢复规范](https://github.com/ag-ui-protocol/ag-ui/blob/96caee88f5e441d4901d626b5d199a3e9de7c667/docs/spec/1.0/basic/patterns/interrupt-resume.mdx)

隔离复跑实测两个原生 ASK，缺项、重复和额外条目均拒绝且零执行；两个不同 resume Run 同时竞争仅一条进入恢复，获准项副作用一次，拒绝项和后续重放零次。夹具采用固定合成主体和本地原子 Map。正式 P07/R11/R12 仍强制使用实际认证、真实父链、响应校验、过期前/等于/之后、原子登记、取消/故障前后及官方 Client 恢复，独立核对真实工具和业务账本。[双审批原始 SSE](local-evidence/design-revision-01/approval-set-results.json) · [实际副作用记录](local-evidence/design-revision-01/approval-set-server.log) · [清单](check-manifest-draft.json)

### R4 State Snapshot 和取消终态 · 已落实

§10.4 以请求入口审核后、由作用域 Run 注册固化的应用共享初态为权威。RUN_STARTED 后首个普通业务帧之前发布一次标准 Snapshot，区分显式空、缺省、非对象和非法 null。共享初态不授予权限或外发 Agent 内部状态。实际夹具的 RuntimeContext、SSE Snapshot 和官方 HttpAgent 最终 state 均为同一经确认值，权限 canary 被剥除。三路径正式验证仍为强制，Delta 仅在存在实际发布源且声明支持时验证。[实施方案 §10.4](implementation-plan.md#104-权威共享-state-与终态r4) · [实际 Snapshot](local-evidence/design-revision-01/revision-http-results.json) · [现有 State 发布](../../../agent-ui-core/src/main/java/com/ac/agui/protocol/AgUiEventTranslator.java#L133)

当前旧 reducer 把非 interrupt 的 RUN_FINISHED 统一标作 finished。方案已定位最小迁移点，限 SDK 类型、reducer、必要的流读取和旧 App 显示分支。P06/R12 要求实际连接候选并区分成功、服务端 cancelled、错误或超时、审批和无终态断流，核对部分内容保留、资源释放及零重复副作用。这里的设计依据是固定生命周期规则和实际旧 Vue 源码，正式端到端显示仍须取证。完整官方 Client 前端迁移继续留 RF-03。[旧 reducer](../../../packages/agent-ui/src/core/reducer.ts#L51) · [固定生命周期规范](https://github.com/ag-ui-protocol/ag-ui/blob/96caee88f5e441d4901d626b5d199a3e9de7c667/docs/spec/1.0/events/lifecycle.mdx) · [终态子断言](check-manifest-draft.json)

## 保持检查和推荐冻结范围

- **实施边界。** 保持薄 WebFlux Controller 加 AgentScope 2.0.5 原生 Adapter，四个 Maven 模块与三条执行路径保持。按原 T01～T08、A01～A08、P01～P11 和 R01～R12 组织批次 A/B/C，先验证接入与风险分支，再移除旧 DTO 和全量事件链，最后对精确候选运行独立互操作与业务回归。生产改动限既有接入、权限/运行账本、富事件出口和最小 Vue 兼容。原 Surface 发布点已按工具与 App publisher 校正。CUSTOM 保留 `ui.surface.create`、`ui.surface.update`、`mcp.app.create` 单次原生输出。无关业务重构、正式前端迁移和持久恢复仍按独立阶段安排。[实施方案及批次退出条件](implementation-plan.md)
- **协议和依赖。** 建议锁定 AG-UI 1.0 提交 `96caee88f5e441d4901d626b5d199a3e9de7c667`、Schema SHA-256 `4b5c93226838a0e72d88e6c5df20633c686c49fcb75d9be2815c6cbf9e48e71a`，AgentScope 2.0.5 及 Agent WebFlux Boot 3.5.8。候选保留 Agent 侧 MCP 0.17.0、独立 MCP Server Boot 4.0.8 / Spring AI MCP 2.0.1 及其 MCP 2.0.0。隔离解析的 MCP 0.17.2 用于合成试验。官方 `@ag-ui/client`/`@ag-ui/core` 1.0.5、Ajv 8.17.1 和同一 npm lock 只服务独立互操作。社区 Java 协议依赖以实际调用清理为准。无关键依赖升级请求。[协议版本和工件](protocol-target.md)
- **必验清单。** 独立解析 101 个唯一 ID，98 条强制，另 1 条条件 `OPTIONAL-EDIT`、1 条观察 `OBS-SERVLET`、1 条后续范围记录 `DEFER-LATER`。全部旧行分类、强制标记、归属和原执行次数相同。P03/P04/P05/P06/P07/P08/P11 新增 14 个子断言，其余 10 个受影响的原行引用这些判据和同次证据。增量只处理 R1～R4，既有强制检查均保留。[具名清单](check-manifest-draft.json)
- **RF-01 累计回归。** 51 个原具名检查和 5 组补充的 JSON 对象逐个完全相等，累计文档中的原冻结矩阵保持原样。八项真实 SDK、三场资金流浏览器会话和 Q10～Q12 九条可见回答独立对账的次数不变。保留原活动、FI-10/11、A→B→A、固定引用下钻、非法/重复视图直达拒绝、预算、超时取消及授权恢复，同次证据按各自断言记账。[累计回归](rf-01-cumulative-regression.md) · [RF-01 原冻结矩阵](../RF-01/round-07/development/frozen-acceptance-matrix.md)

协议信息表的工具行为行仍留有“并行完成尚未取证”的旧夹具口径。本轮真实并行证据已由 §10.1、新预检和原始日志覆盖，后续定稿可明确该描述只针对原夹具。正式候选仍须实证权威非空父消息关联。此项不影响方案批准。[当前协议信息表](protocol-target.md) · [本轮并行执行记录](local-evidence/design-revision-01/revision-http-server.log)

## 待用户批准

- 批准薄 Controller 正式实施、生产和最小 Vue 修改边界、既有 CUSTOM 单一路线，以及上表绑定的协议、依赖和 101/98 清单。
- 随方案批准兼容参数预算。每 call 32 KiB 参数、至多 1024 片和一项 16 KiB 安全暂存结果；每 Run 32 个在途、128 个 call ID 和 1 MiB 总量。批准审批服务端最多 5 分钟，由上游期限及既有保留期共同取最早值，仍使用基线总运行时限。
- 关键依赖或协议目标变更、扩大前端/业务修改、变更 CUSTOM、降低强制项或调整真实场次、扩大模型及数据授权、额外阶段或 BUS-01 均单独审批。当前没有原强制能力延期请求。

Git 终检仍指向同一 HEAD，受跟踪区和暂存区保持干净。仅归档本次审查报告。正式实施和正式独立验收等待用户授权。
