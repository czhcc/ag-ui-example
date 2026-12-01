# RF-01 阶段总结

原始基线为 `2f0c2816d8834f36e895d6e330c3223337b95d10`。第七轮正式独立验收针对 `421220c276f1a04c9307533bf5101b47977462aa` 得出 **PASS**，`gateExitCode=0`、`nextStageAllowed=true`、`nextStageId=RF-02`。RF-01-001～007 全部关闭。[门禁摘要](round-07/acceptance/gate-summary.json) · [正式结项报告](stage-completion.md) · [GitHub 开发分支](https://github.com/czhcc/ag-ui-example/tree/refactor/rf-01)

| 轮次 | 实施和修订 | 独立验收 |
|---|---|---|
| 01 | 移除 SAA，后端从 12 个子模块收敛为四个，多模块框架能力合并到 `agent-ui-core`。 | **FAIL**。A05、A06 失败，登记 001～004。[开发](round-01/development/README.md) · [验收](round-01/acceptance/README.md) |
| 02 | 补齐同轮 Surface 更新、先于文本到达的 Surface 保留、活动闭区间和现行文档。 | **BLOCKED**，同一候选补测后 **FAIL**。001～004 关闭，登记 005。[开发](round-02/development/README.md) · [初始验收](round-02/acceptance/README.md) · [补充验收](round-02/supplement-01/README.md) |
| 03 | 明确活动统计时间范围，并抑制空结果的图表推荐。 | **FAIL**。005 仍开放，登记资金流模型事实口径问题 006。[开发](round-03/development/README.md) · [验收](round-03/acceptance/README.md) |
| 04 | 区分活动次数与热力图分组数，按所选账户、币种和方向汇总样本，收紧模型提示及明细输出要求。 | **FAIL**。005 当轮关闭，006 因 Q12 缺逐笔方向和分方向小计仍开放。[开发](round-04/development/README.md) · [验收](round-04/acceptance/README.md) |
| 05 | 将授权交易逐笔事实和分方向小计在模型解读前直接输出。 | **FAIL**。006 当轮关闭，005 在原问句中重现后重开。[开发](round-05/development/README.md) · [验收](round-05/acceptance/README.md) |
| 06 | 将活动时间窗校验和澄清前置到服务端，限制无时间窗时的工具调用，为获准调用写入明确边界。 | **FAIL**。A01～A04、A06 通过，A05 失败。005 开放，006 重开，007 新登记。[开发](round-06/development/README.md) · [验收](round-06/acceptance/README.md) |
| 07 | 按批准的 v1.2 绑定活动任务，校验账户选择和授权快照，保护合法结果引用，统一推荐及实际展示的视图校验。 | **PASS**。A01～A06、A05 原 51 条具名检查及 5 组补充断言全部通过。005～007 关闭，001～004 回归通过。[开发](round-07/development/README.md) · [验收](round-07/acceptance/README.md) |

结构成果为 `mcp-contract`（业务与展示契约）、`agent-ui-core`（AgentScope、AG-UI、富结果和 App Host）、`agent-server`（示例 Agent 服务）及 `mcp-server`（独立示例 MCP 服务）。SAA 移除，MCP Server 保留其 Spring AI MCP Starter。为关闭独立验收发现的缺陷，阶段还补齐了活动查询的前置澄清和授权校验、确定性资金流输出、账户选择同步及结果引用保护。

第七轮独立 Maven test 与 package 各记 101 通过、2 项默认跳过。真实模型 SDK 8/8，真实资金流 3/3 场，Q10～Q12 可见回答对账 9/9。测试统计按批次计算。第六轮 FAIL 及当轮失败记录继续保留在历史归档。[第七轮验收索引](round-07/acceptance/README.md) · [第六轮门禁摘要](round-06/acceptance/gate-summary.json) · [缺陷台账](defect-register.md)

当前版本保留原 AG-UI 请求和事件映射以及自有 Vue SDK。后端协议原生化、官方前端客户端迁移、恢复和完整容器验证归入后续阶段。RF-02 已取得准入，以第七轮受验代码为基线，等待用户授权启动。[准入记录](stage-completion.md#12-rf-02-准入及锁定基线)
