# RF-02 正式开工批准记录

用户在本轮开始时正式批准了第二次定向独立审查确认的 RF-02 方案。工作站登记时间为 `2026-12-01T16:56:19.2007019+08:00`。该值是执行批准核查的实际时间。

| 字段 | 值 |
|---|---|
| stageId / previousStageId / reviewRound | RF-02 / RF-01 / 1 |
| developmentBranch | `refactor/rf-02` |
| previousGateSha / baselineSha | `421220c276f1a04c9307533bf5101b47977462aa` |
| documentationCommitSha / 实际 HEAD / implementationStartSha | `9a6a2d7ac09b1d634a0c8352339e70369633a83d` |
| RF-01 结项文档提交 | `47107775475be74418ede1f666bccc6e34af720a` |
| candidateSha | 待必要开发自测完成后封存 |

基线祖先检查通过，基线至实施起点共有 44 个文件的治理和归档差异，生产、业务测试、POM 和锁文件均无差异。当前分支使用既有开发工作区。暂无进行中的 Git 操作或暂存文件。RF-01 第七轮门禁原件为 PASS，六项全部 PASS，退出值 0，允许 RF-02，门禁原件 SHA-256 为 `23c01361319c8333c077d0857b5d309ffb795d155875bff6c208e6e8fcd56cbb`。

| 批准对象 | 本地验证的 SHA-256 |
|---|---|
| [preflight.md](preflight.md) | `51d5dc02a3677ae32d426002b4475d9499abdf694abc672d6bcb461b3de19803` |
| [implementation-plan.md](implementation-plan.md) | `e155f65037eb49904426c3e6e2c650c005e1c713741a2855ffbf605c56e34b13` |
| [protocol-target.md](protocol-target.md) | `2952f24ada42efed3e61287211ba239a8480b7ca1f9520ecc80f51a2090178ce` |
| [rf-01-cumulative-regression.md](rf-01-cumulative-regression.md) | `057be0a767d2aebb8df9ffa66f7094a299f97e56cb66e33350a48680992938ab` |
| [check-manifest-draft.json](check-manifest-draft.json) | `66619c32e057bbdf2fc2efa790da870e46154f6f42161ef218c7d1f5b3288698` |
| [design-review-02.md](design-review-02.md)，结论 APPROVE | `63b94d7331de62345d84021fb1f7dcfb3fee3ed63cfc5be0cce36131d410dd1c` |

批准薄 WebFlux Controller 和 AgentScope 原生 Adapter。按 T01～T08 实施，并执行 A01～A08、P01～P11 及原方案的累计回归。四模块、三执行路径和既有认证入口保留。生产改动限现有 AG-UI 请求/事件接入、Run 账本、权限、富事件出口、必要业务接口适配、经审查的最小 Vue 兼容及相关测试。现有 CUSTOM 只发布 `ui.surface.create`、`ui.surface.update`、`mcp.app.create` 各自的单一原生事件。

锁定 AG-UI 1.0 官方提交 `96caee88f5e441d4901d626b5d199a3e9de7c667` 和固定 Schema SHA-256 `4b5c93226838a0e72d88e6c5df20633c686c49fcb75d9be2815c6cbf9e48e71a`。JDK 21、AgentScope 2.0.5、Agent WebFlux Boot 3.5.8/MCP 0.17.0，独立 MCP 服务 Boot 4.0.8、Spring AI MCP 2.0.1/MCP 2.0.0。官方 HttpAgent/Core 1.0.5 与 Ajv 8.17.1 用于独立互操作。按照已批准方案落实工具完结信号和边界预算、媒体降级、作用域化 HITL 原子恢复、实际安全共享 State 和取消语义。预算按每调用 32 KiB 参数、1024 个分片及一个 16 KiB 安全待发结果，每 Run 32 个在途调用、128 个 ID 和 1 MiB 总量。审批最长 5 分钟，并与上游有效期限及保留期取最早值。

正式冻结清单为 [check-manifest.json](check-manifest.json)。相较审查版本只变更根 `status` 并增加 `freeze` 治理对象，101 行和原子断言不变。98 条强制，其余 3 项原分类。RF-01 的 51 条检查及 5 组补充、真实模型原场次与业务对账均须执行。真实测试沿用此前明确授权的模型服务及合成演示数据，认证信息按现行保护规则处理。

本次授权未包含关键依赖升级、协议改变、降低强制标准、减少真实模型场次、延期阻塞能力、扩大业务和前端范围或变更 CUSTOM 策略，也未包含扩展模型和数据授权、启动 BUS-01 或进入 RF-03/RF-04。禁止改写历史、覆盖 RF-01 或历史证据、合并到 main 或推送。
