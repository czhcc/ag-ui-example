# AG-UI 重构文档

开发 Session 和独立验收 Session 共用用户原始工程工作区下的 `docs/refactor/`。启动前确认该目录的绝对路径和访问权限。从独立工作树执行开发或验收，使用目录中的完整候选 SHA 和对应门禁交接。

| 入口 | 内容 |
|---|---|
| [基线](baseline.md) | 原始代码 SHA、依赖、行为与冻结规范哈希 |
| [现行 AGENTS.md](../../AGENTS.md) · [v1.2 变更说明](governance/v1.2/changes.md) | 后续阶段的协作、冻结文件、有限例外及 Git 门禁规则 |
| [实施任务书](ag-ui-refactor-implementation.md) · [验收任务书](ag-ui-refactor-acceptance.md) | 原始 v1.0 功能范围和强制验收项 |
| [冻结规范哈希](governance/v1.0/SHA256SUMS) · [文档迁移与 Git 管理](governance/document-storage-migration.md) | 原件校验、归档位置、历史路径映射和提交边界 |
| [RF-01 结项报告](RF-01/stage-completion.md) · [阶段总结](RF-01/stage-summary.md) · [缺陷台账](RF-01/defect-register.md) | 第七次正式独立验收 **PASS**，RF-01-001～007 全部关闭 |
| [第七轮验收索引](RF-01/round-07/acceptance/README.md) · [门禁摘要](RF-01/round-07/acceptance/gate-summary.json) | A01～A06、A05 原 51 条具名检查及 5 组补充断言全部通过 |
| [RF-02 结项报告](RF-02/stage-completion.md) · [阶段索引](RF-02/stage-summary.md) · [缺陷台账](RF-02/defect-register.md) | 第二次正式独立验收 **PASS**，A01～A08 和 98 条强制检查全部通过 |
| [RF-02 历史门禁](RF-02/round-01/acceptance/gate-summary.json) · [第一次补充 01](RF-02/round-01/supplement-01/gate-summary.json) · [第二轮门禁](RF-02/round-02/acceptance/gate-summary.json) | `BLOCKED`、`FAIL`、`PASS` 依原轮次保存，公开摘要可追溯到原件和哈希 |
| [RF-03 结项报告及架构图](RF-03/stage-completion.md) · [阶段索引](RF-03/stage-summary.md) · [问题台账](RF-03/defect-register.md) | 第一次正式独立验收 **PASS**，A01～A08 及 125 条必需检查全部通过 |
| [RF-03 公开门禁摘要](RF-03/round-01/acceptance/gate-summary.json) · [归档索引](RF-03/archive-index.json) · [四版本统计](RF-03/source-metrics.mjs) | 128 项逐项状态，开发补录与正式首场分别归档。含本地路径和原始格式的历史记录按索引定位 |

```text
AGENTS.md
docs/refactor/
  .gitattributes
  .gitignore
  README.md
  baseline.md
  ag-ui-refactor-implementation.md
  ag-ui-refactor-acceptance.md
  governance/
    document-storage-migration.md
    v1.0/
      AGENTS.md
      ag-ui-refactor-implementation.md
      ag-ui-refactor-acceptance.md
      SHA256SUMS
      local-evidence/
    v1.1/  # RF-02 所用历史原件及哈希
    v1.2/  # 后续阶段治理变更及哈希
  RF-01/
    stage-completion.md
    stage-summary.md
    defect-register.md
    rf-01-closure-plan.md
    rf-01-closure-approval.md
    rf-01-closure-review*.md
    migration-manifest.json
    local-evidence/
    round-01/
      development/
      acceptance/
    round-02/
      development/
      acceptance/
      supplement-01/
    round-03/
      development/
      acceptance/
    round-04/
      development/
      acceptance/
    round-05/
      development/
      acceptance/
    round-06/
      development/
      acceptance/
    round-07/
      development/
      acceptance/
  RF-02/
  RF-03/
  RF-04/
```

每轮开发和验收各有索引和本地原件。验收及补充验证目录另有可公开的 `gate-summary.json`，记录候选 SHA、判定值、强制项状态和原始门禁哈希。各轮原始报告、门禁、模型请求、SSE、日志和对账明细，以及含本机路径的三份文档原件，保留在受 Git 忽略规则保护的本地路径。正式门禁与复现以原件为准。[本地原件位置](RF-01/stage-completion.md#11-归档和证据范围)

开发 Session 在候选封存后将交接件归档至 `development/`。验收 Session 在独立、干净的候选工作树执行，将正式报告、门禁及证据归档至 `acceptance/`。同轮补充验证单列 `supplement-NN/`。结束前核对证据位置、大小、SHA-256 和候选 SHA。

RF-03 已结项。RF-04 仅登记准入，尚未启动。previousGateSha 与 baselineSha 均为 RF-03 受验代码 2110290b2c153d174b04212a56c812df367da465，拟用 refactor/rf-04 和 AGENTS.md v1.2。[准入及限制](RF-03/stage-completion.md#6-限制与-rf-04-准入)
