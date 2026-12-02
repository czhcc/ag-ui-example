# RF-02 第一次正式独立验收

本轮在正式预检阶段判定 **BLOCKED**。候选为 `145c344191f6c830bb2040c93e5bad38d7b27570`，冻结文件原始哈希匹配。全量 `git diff --check` 对两份冻结原件返回退出码 2，按本轮任务第 5 节暂停正式测试。

- [正式报告](local-evidence/acceptance.md) · [专项预检报告](local-evidence/specialty-review.md)
- [门禁 JSON](local-evidence/gate-result.json) · [101 条具名检查逐项结果](local-evidence/acceptance-matrix-results.json)
- [具名冻结哈希](local-evidence/specification-hashes.txt) · [冻结核验](local-evidence/frozen-verification.json) · [差异原始结果](local-evidence/preflight-diff-check.json)
- [官方互操作](local-evidence/native-protocol-interop.md) · [HITL 并发](local-evidence/hitl-concurrency.md) · [State 一致性](local-evidence/state-consistency.md)
- [RF-01 累计回归](local-evidence/rf-01-cumulative-regression.md) · [真实模型及对账](local-evidence/real-model-reconciliation.md) · [工程精简与依赖](local-evidence/architecture-dependencies.md)
- [Git 预检](local-evidence/git-preflight.json) · [Git 终检](local-evidence/final-git-verification.txt) · [证据 SHA-256](local-evidence/evidence-sha256.txt)

门禁及详细证据位于本地 `local-evidence/`。
