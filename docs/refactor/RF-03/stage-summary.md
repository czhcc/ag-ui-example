# RF-03 阶段索引

**正式结项**。第 1 次独立验收对 `2110290b2c153d174b04212a56c812df367da465` 给出 PASS。A01～A08 和 125 项必需检查全部通过。阶段基线为 RF-02 已验收候选 `b4bd2f57c01e049d8666e58c3fa24093caf631a8`。仅登记 RF-04 准入，尚未开工。

[结项报告与六张架构图](stage-completion.md) · [问题台账](defect-register.md) · [公开门禁摘要](round-01/acceptance/gate-summary.json) · [原件索引](archive-index.json) · [四版本统计脚本](source-metrics.mjs)

| 环节 | 公开入口与本地证据 |
|---|---|
| 开工及方案 | [实施方案](implementation-plan.md) · [协议目标](protocol-target.md) · [累计回归](cumulative-regression.md) · [草案](check-manifest-draft.json) · [五份哈希](SHA256SUMS)。含本机路径的 preflight.md 原件在受控工作区 |
| 审查 1 · REVISE | [最初版本](archive/design-review-01/SHA256SUMS)。修正 Unicode 帧预算、按意图组装及审批检查点、只读快照和多宿主隔离、迁移负例和同场浏览器取证 |
| 审查 2 · REVISE | [第一次修订版本](archive/design-review-02/SHA256SUMS)。对齐未知、非法事件与游标次序。解码失败由传输所有者主动取消一次并解锁，保留原始异常 |
| 审查 3 · APPROVE | 经独立复跑认可修订。三份审查及两份修订的原件路径和摘要值见[规范登记](specification-hashes.txt)。审批权归用户 |
| 正式批准 | [批准记录](approval.md) · [冻结清单](check-manifest.json)。用户后续确认直接在原工程已检出的开发分支实施。workspace-approval.md 单独记录，原批准文件未重写 |
| 开发受阻 | [前置核查](round-01/development/preflight-blocker.md) · [初次矩阵](round-01/development/self-test-matrix.json) · [恢复矩阵](round-01/development/self-test-matrix-recovery-01.json)。两份 BLOCKED 交接原件保留 |
| 开发自测 | [实施报告](round-01/development/implementation-final.md) · [最终自测](round-01/development/self-test-matrix-final.json) · [补录授权](round-01/development/first-session-supplement.md) · [候选交接](round-01/development/candidate-handoff.json)。READY_FOR_REVIEW |
| 正式验收 | [128 项公开结果与原件校验值](round-01/acceptance/gate-summary.json)。独立工作树精确检出，正式验收仅一次，退出码 0，未执行强制项 0 |

本地路径以本目录为起点。开发原始运行证据在 `round-01/development/local-evidence/`，开发哈希索引为 `round-01/development/evidence-index-final.json`。独立原件在 `round-01/acceptance/local-evidence/`，其中 acceptance.md、specialty-review.md、acceptance-matrix-results.json、gate-result.json、evidence-index.json、evidence-sha256.txt 和 git-final.log 分别记录报告、专项、逐项结果、门禁、索引、摘要与 Git 终检。开发补录与独立验收分别保存。

[原件索引](archive-index.json) 登记受控原件和公开文件的相对路径、字节及 SHA-256。含机器路径的文档、保留原始格式的审查记录和验收 README、细粒度证据目录不直接公开。公开摘要只反映原件，不能替代原始门禁。结项 Git 回执另存于本地 `local-evidence/closeout/delivery.json`，以便按精确提交同步文档。
