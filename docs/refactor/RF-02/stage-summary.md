# RF-02 阶段索引

RF-02 已正式结项。独立验收通过的精确候选为 `b4bd2f57c01e049d8666e58c3fa24093caf631a8`，分支为 `refactor/rf-02`。阶段基线和 previousGateSha 均为 RF-01 受验提交 `421220c276f1a04c9307533bf5101b47977462aa`。第二轮 `PASS` 允许 RF-03，后续阶段仍须取得开工授权。[结项报告](stage-completion.md) · [缺陷台账](defect-register.md)

| 阶段记录 | 入口 |
| --- | --- |
| 开工准备及五份方案草案 | [预检](preflight.md) · [实施方案](implementation-plan.md) · [协议目标](protocol-target.md) · [RF-01 累计回归](rf-01-cumulative-regression.md) · [验收清单草案](check-manifest-draft.json) |
| 两次方案审查 | 第一次 `REVISE` 原件在本地 `RF-02/design-review.md`。公开入口为[第一次定向修订](design-revision-01.md)和[第二次独立审查 APPROVE](design-review-02.md)。 |
| 批准和冻结 | [启动批准](approval.md) · [101 条冻结清单](check-manifest.json) · [规范哈希](specification-hashes.txt)。开工记录原件在本地 `RF-02/startup-record.md`。 |
| 第一轮开发 | [自测矩阵](round-01/development/self-test-matrix.json)。实施报告及完整候选交接原件分别在本地 `round-01/development/implementation.md` 和 `round-01/development/candidate-handoff.json`。 |
| 第一次正式验收 `BLOCKED` | [独立验收索引](round-01/acceptance/README.md) · [公开门禁摘要](round-01/acceptance/gate-summary.json) |
| 第一次补充 01 验收 `FAIL` | [独立验收索引](round-01/supplement-01/README.md) · [公开门禁摘要](round-01/supplement-01/gate-summary.json) · [第一次有限例外批准](round-01/supplement-01/document-whitespace-exception-approval.md) |
| 第二轮开发 | [路线 B 决策](round-02/development/hitl-remediation-decision.md) · [专项批准](round-02/development/hitl-remediation-approval.md) · [实施报告](round-02/development/implementation.md) · [有限例外续批](round-02/development/document-whitespace-exception-approval.md) · [续批后补充记录](round-02/development/post-whitespace-approval.md) · [最终自测矩阵](round-02/development/self-test-matrix-final.json)。两版完整交接 JSON 在本地原路径。 |
| 第二次正式验收 `PASS` | [独立验收索引](round-02/acceptance/README.md) · [公开门禁摘要](round-02/acceptance/gate-summary.json) |
| 后续治理版本 | [v1.1 原件归档](../governance/v1.1/AGENTS.md) · [v1.2 变更说明](../governance/v1.2/changes.md) |

公开门禁摘要均为原结果的派生索引，包含正式原件相对路径与 SHA-256。三轮门禁原件各存于对应 `acceptance/local-evidence/` 或 `supplement-01/local-evidence/`，原文件及完整可追溯证据按原路径保留。完整模型、SSE、凭证、账本、含本机路径的交接材料和混合换行的首轮开发报告保留在本地。六份仅保存在本地的历史文档另有[字节归档清单](local-evidence/closeout-originals/SHA256SUMS)。RF-02 出具正式判定时使用 AGENTS.md v1.1，后继治理提交保存该字节原件及哈希。[结项核查原始记录](local-evidence/closeout-verification.json)
