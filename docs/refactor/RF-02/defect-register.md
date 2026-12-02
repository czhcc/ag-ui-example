# RF-02 缺陷台账

状态以第二次正式独立 PASS 门禁为准，精确候选为 `b4bd2f57c01e049d8666e58c3fa24093caf631a8`。[正式门禁摘要](round-02/acceptance/gate-summary.json)

| 缺陷 | 第一轮正式及补充记录 | 第二轮结论 |
| --- | --- | --- |
| RF-02-001 | 第一轮正式 `BLOCKED`。全量差异检查退出 2，命中冻结设计审查第 64 行 CRLF 和实施方案第 115 行尾随空格。第一次补充 01 经绑定原候选的明确批准解除治理阻塞。 | **以有限文档例外解除**。用户按新候选续批，独立验收复核文件字节、SHA-256、位置和原始诊断一致。全量退出码仍为 2，增量及其他路径为 0。此项归属治理，生产修复为 RF-02-002。 |
| RF-02-002 | 第一轮补充 01 `FAIL`。上游权限确认在实际 Schema 中公布 `editedArgs`，实际恢复 HTTP 400。独立复现编辑请求工具执行为 0，同父 Run 普通批准按原参数恰执行一次。隔离探针证明直接采用上游编辑恢复会跳过现行参数级权限复核。 | **关闭**。路线 B 限定公开权限 Schema 和能力，声明 `approvalArgumentEditing: false`，在审批领取前拒绝编辑。正式独立复验五条负例均未登记子 Run、未消费审批、未执行工具或产生副作用。同父 Run 普通批准以原参数执行一次，拒绝、放弃、过期、重放和并发保持已有约束。 |

RF-02-001 的两次授权分别绑定各自精确候选。原始格式、诊断和第一次 `BLOCKED` 保留。[第一次例外批准](round-01/supplement-01/document-whitespace-exception-approval.md) · [第二轮例外续批](round-02/development/document-whitespace-exception-approval.md) · [独立复核](round-02/acceptance/local-evidence/document-whitespace-exception-review.md)

RF-02-002 的原强制 P07、R11、A04、A07 与 A08 在第二轮全部独立通过。旧候选 `OPTIONAL-EDIT` 继续记录为 `FAIL`。新候选依实际公开契约实测后判 `NOT_APPLICABLE`，原编辑与四个负例仍计入强制审批保护检验。[路线 B 决策与原始复现入口](round-02/development/hitl-remediation-decision.md) · [用户专项批准](round-02/development/hitl-remediation-approval.md) · [独立关闭证据](round-02/acceptance/local-evidence/specialty-review.md) · [条件项适用性](round-02/acceptance/local-evidence/optional-edit-applicability.md)

RF-01-001～007 全部保持关闭，第二轮独立累计回归通过。[RF-01 缺陷台账](../RF-01/defect-register.md) · [本轮独立累计回归原件](round-02/acceptance/local-evidence/rf-01-cumulative-regression.md)
