# RF-02-002 路线 B 用户专项批准记录

用户在本次对话明确批准路线 B。工作站在收到批准后首次核对并登记于 `2026-12-02T11:42:33.5488714+08:00`（Asia/Shanghai）。聊天未提供可独立核验的客户端发出时间。

- 阶段 `RF-02`，分支 `refactor/rf-02`，下一次独立验收轮次 2。
- `baselineSha` 与 `previousGateSha` 均为 `421220c276f1a04c9307533bf5101b47977462aa`。
- `implementationStartSha` 为 `9a6a2d7ac09b1d634a0c8352339e70369633a83d`，本轮修复起点、旧候选及登记时 HEAD 均为 `145c344191f6c830bb2040c93e5bad38d7b27570`。
- 补充 01 正式门禁为 FAIL，`nextStageAllowed=false`。新候选的适用性和门禁由独立验收判断。

用户批准撤回实际公开权限确认 Schema 中的 `editedArgs`，在能力接口及现行说明中明确编辑不可用，在领取审批前拒绝编辑请求。普通批准、拒绝、放弃、完整中断集合、明确信任边界和并发一次消费继续执行并验证。新候选应以实际公开契约供独立验收重新判断 `OPTIONAL-EDIT`，旧候选历史 FAIL 保留。

批准范围限于 RF-02-002 所需最小生产代码、测试和现行文档。用户未批准改动 14 份冻结原件、降低授权及安全要求、删除检查、引入编辑引擎、升级关键依赖或开始后续阶段，也未批准把旧候选的两处文档例外自动延续到新候选。

| 依据 | SHA-256 |
| --- | --- |
| [RF-02-002 决策报告](hitl-remediation-decision.md) | `71f6675d32021724b0025c3cd36e9c34acbe166ad7bbf1479d067a67a71a95bd` |
| [补充 01 独立验收报告](../../round-01/supplement-01/local-evidence/acceptance.md) | `f79004d0633483326c768d7e2ea30a149c40f86b73032c80a9f880c701f75a11` |
| [旧候选原始失败复现](local-evidence/old-candidate-repro/edited-args-probe.json) | `b2f57453dbc1c9fe0abad70f635083ed067b83a2b35ad243790f40b34cab202f` |
| [原生隔离探针源码](local-evidence/NativeEditScopeProbe.java) | `9dc3725ddbf22726b5e6e31a5747cbd4a5e88d2ef72a2c7309d4a616ee7bbcef` |
| [原生隔离探针记录](local-evidence/native-edit-scope-probe.log) | `fda6774cd3d7c7175bc68112d6f64e021b01e5b0b4ff55286a8fb49e9710534d` |
| [原阶段批准记录](../../approval.md) | `e244253a4e012d6fb359e7eacbd2b241ef7a78c513931b75a6cce54e2ae53a52` |
| [冻结验收清单](../../check-manifest.json) | `82441fa98b4b8db89f86ee229a8c9e199e5dab4a8ecfba12c35e0f142bdff897` |

原清单保留 101 条检查及 98 条强制项。[实施前冻结文件及旧候选字节核对](local-evidence/freeze-audit.json)
