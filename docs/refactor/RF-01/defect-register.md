# RF-01 缺陷台账

当前状态依据第七轮正式独立门禁。RF-01-001～007 全部关闭。历次关闭、重开和失败按原轮次记录。[第七轮验收索引](round-07/acceptance/README.md) · [门禁摘要](round-07/acceptance/gate-summary.json)

| 缺陷 | 级别 | 首次发现 | 前六轮状态演变 | 第七轮关闭依据 |
|---|---|---|---|---|
| RF-01-001 | P1 | 第 1 轮。同一 Run 缺失 `ui.surface.update`，基线同样可复现。 | 第 2 轮关闭，第 6 轮复验通过。 | **CLOSED**。同一 Surface 更新至 revision 2，Edge 核对可见节点。 |
| RF-01-002 | P2 | 第 1 轮。现行问句、说明或入口残留 SAA 路径。 | 第 2 轮关闭，第 6 轮复核通过。 | **CLOSED**。现行入口、配置和文档核对通过，原 SDK 真实场次通过。 |
| RF-01-003 | P1 | 第 1 轮。活动时间范围过滤有越界结果，基线遗留。 | 第 2 轮关闭，第 6 轮复验通过。 | **CLOSED**。实际查询核对闭区间端点、空窗及同窗列表和统计。 |
| RF-01-004 | P1 | 第 1 轮。Surface 早于首段文本时可能丢失，基线遗留。 | 第 2 轮关闭，第 6 轮复验通过。 | **CLOSED**。Edge 可见 Surface 保留一份，混合 Surface 与文本的顺序回归通过。 |
| RF-01-005 | P1 | 第 2 轮补测。模型选择未经确认的活动时间范围。 | 第 3 轮开放，第 4 轮关闭，第 5 轮原 A 问句重现后重开。第 6 轮原问句通过，旧人时间窗及资料归档日期仍会实际触发 MCP。 | **CLOSED**。原 A/D、兼容、补参和下钻通过。FI-10 旧、新实际调用分别为 1/0/1 和 1/0/0，FI-11 由 1 次降为 0。 |
| RF-01-006 | P1 | 第 3 轮。真实模型 Q10 未遵循所选账户和币种样本口径。 | 第 4 轮因 Q12 缺逐笔方向和分方向小计继续开放。第 5 轮关闭，第 6 轮因模型出现无依据结论及一次超时重开。 | **CLOSED**。旧选择授权失效且合法新授权可用，三场真实模型与九条可见回答逐项对账通过。正常终态与时限路径独立验证。 |
| RF-01-007 | P1 | 第 6 轮。脱敏改写合法引用，确定性下钻未显示 Timeline。 | 第 6 轮判定为基线遗留，当轮开放。 | **CLOSED**。原引用贯通实际下钻，Timeline 可见 8 条。非法、未知及重复视图拒绝，合法更新与同归属 200 / 异归属 403 对照通过。 |

001～004 的原始发现和关闭证据见[第 1 轮报告](round-01/acceptance/local-evidence/original/acceptance.md)及[第 2 轮报告](round-02/acceptance/local-evidence/original/acceptance.md)。005 首次登记见[第 2 轮补测](round-02/supplement-01/local-evidence/original/acceptance.md)，006 首次登记见[第 3 轮报告](round-03/acceptance/local-evidence/original/acceptance.md)。中途关闭和重开见[第 4 轮](round-04/acceptance/local-evidence/original/acceptance.md)及[第 5 轮](round-05/acceptance/local-evidence/original/acceptance.md)。

第六轮阻塞项见[专项报告](round-06/acceptance/local-evidence/original/specialty-review.md)、[故障注入](round-06/acceptance/local-evidence/original/fault-injection.md)、[业务对账](round-06/acceptance/local-evidence/original/app-model-reconciliation.json)和[结果引用复现](round-06/acceptance/local-evidence/original/observation-reference-reconciliation.txt)。[公开门禁摘要](round-06/acceptance/gate-summary.json)仍记录第六轮 **FAIL**。

第七轮关闭证据见[具名矩阵](round-07/acceptance/local-evidence/acceptance-matrix-results.md)、[专项及业务对账](round-07/acceptance/local-evidence/specialty-review.md)、[原始失败复验](round-07/acceptance/local-evidence/original-failure-retest.md)和[正式门禁](round-07/acceptance/local-evidence/gate-result.json)。原始证据链接可在统一文档根的本地工作区查阅。
