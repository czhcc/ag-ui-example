# RF-02 第二轮定向修复开发报告

开发结论 `BLOCKED`。本轮候选已封存，全部适用功能与安全自测通过。冻结文档两处历史差异诊断仍需用户明确延续至本候选。`COMMON-SCOPE` 及其上层 `RF-02-A08` 保留待批准状态。上一轮正式门禁仍为 `FAIL`、`nextStageAllowed=false`。

| 字段 | 值 |
| --- | --- |
| stageId / reviewRound | `RF-02` / `2` |
| developmentBranch | `refactor/rf-02` |
| previousGateSha / baselineSha | `421220c276f1a04c9307533bf5101b47977462aa` |
| implementationStartSha | `9a6a2d7ac09b1d634a0c8352339e70369633a83d` |
| previousCandidateSha | `145c344191f6c830bb2040c93e5bad38d7b27570` |
| 本轮专项治理提交 | `c26d74c226a9e2196eabcfa73421bc9797832cb7` |
| candidateSha / 当前 HEAD | `b4bd2f57c01e049d8666e58c3fa24093caf631a8` |

上一阶段 PASS、基线、上一候选均为本轮候选祖先，检查退出码均为 0。既有报告继续保留在原工作区。候选跟踪区和暂存区均干净，报告与受控原始证据独立保管。312 个构建和测试相关输入的实际 SHA-256 与封存前快照逐项匹配，Git 过滤后的内容与最终提交逐项匹配。候选报告未进入代码提交。[Git 证据](local-evidence/final-git-audit.json)

## 根因、授权和修复

AgentScope 2.0.5 原生权限确认事件的 `responseSchema` 会声明 `editedArgs`。第一轮候选发布了原生声明，本工程的恢复账本却会拒绝编辑。旧候选使用补充 01 的原输入取得实际 Schema，提交该 Schema 接受的参数替换后返回 `400 INVALID_RESUME`，实际工具执行和无害副作用均为 0。对同一父 Run 普通批准，原参数工具执行一次。隔离探针进一步确认 AgentScope 恢复能替换参数，但实际替换跳过既有参数级权限规则。用户据此批准路线 B。[根因与原始证据索引](hitl-remediation-decision.md) · [原始失败复现](local-evidence/old-candidate-repro/edited-args-probe.json) · [专项批准](hitl-remediation-approval.md)

`AgUiEventStream` 以服务端原生中断原因与可信元数据识别权限确认中断。公开权限确认的闭合 Schema 将 `approved` 声明为必需布尔值，将 `reason` 声明为可选且有长度约束的说明，并禁止额外属性。账本用同一 Schema 校验恢复决定，保留原中断和原生恢复必需的服务端元数据。`editedArgs` 在审批领取前拒绝，覆盖正常恢复、放弃请求载荷和错误放置在恢复条目外层的情况。权限确认 Schema 同样拒绝未声明的参数操作。`AgUiController` 的实际能力端点返回 `approvalArgumentEditing: false`。`agent-ui-core/README.md` 补充当前使用契约。原冻结文件继续作为验收依据，专项批准补充适用能力说明。

## 定向回归结果

| 实测 | 结果 |
| --- | --- |
| 补充 01 原问题 `permission`、原父 Run 及原参数替换请求 | 实际 SSE 发布两项权限确认 Schema，二者均无 `editedArgs`。锁定官方 Schema 验证通过，官方 HttpAgent 能接收并普通恢复 |
| 直接编辑、带编辑放弃、编辑位于恢复条目外层、两种未声明参数操作 | 五次均为 `400 INVALID_RESUME`，原生恢复派发、工具执行及副作用增量均为 0 |
| 同一父 Run 随后普通批准 | 真实原生恢复派发 1 次，原始参数 `allowed` 工具和副作用 1 次，替换参数及另一个被拒绝的工具均为 0，唯一正常终态 |
| 合法拒绝与放弃 | 对应工具 0 次，旧契约规定的正常终态和授权处理通过 |
| 原子并发、重复恢复与完整审批集合 | 并发 HTTP 为一条 200 和一条 400，实际派发和授权工具副作用各 1 次。重放、错主体、错父 Run、错 interruptId、缺失、额外、重复集合及过期负例均通过 |
| 原强制失败项 | `P07`、`R11`、`RF-02-A04`、`RF-02-A07` 自测通过。`RF-02-A08` 的功能、安全和真实模型断言均执行并通过，Git 子项待用户续批 |

专项证据中的计数为实际恢复处理器入口和合成工具副作用。五条编辑请求前、拒绝后原生入口和工具副作用累计量均为 `9 / 5`，同父 Run 合法批准后为 `10 / 6`。[HTTP/SSE、能力和逐请求证据](local-evidence/official-interop/official-http-interop.json) · [恢复入口和工具记录](local-evidence/official-interop/official-http-interop-server.log)

`OPTIONAL-EDIT` 在旧候选为历史 FAIL，记录原样保留。新候选开发证据支持该条件项不适用，独立验收仍须据实际公开契约重新判断。原 101 条检查及 98 条强制项保留。

## 全量开发自测

冻结自测矩阵共 101 条，96 条强制 PASS，2 条强制待续批，0 条强制失败，0 条强制未执行。其余三条分别为 `OPTIONAL-EDIT` 适用性待独立验收、`OBS-SERVLET` 未执行（非阻塞观察）、`DEFER-LATER` 不适用（后续阶段）。原 RF-01 的 51 条具名检查及 5 组补充断言均通过。[101 条逐项矩阵](self-test-matrix.json) · [自测证据索引](local-evidence/evidence-sha256.json)

| 实际命令或执行入口 | 结果及原始记录 |
| --- | --- |
| `pnpm install --frozen-lockfile` → `mvn clean` → `pnpm build:apps` → `mvn test` → `mvn package dependency:tree` | 各退出 0。最后一次 clean 后重建 App 资源。四模块 Maven 测试 115 个，113 通过，2 个现有条件测试跳过，0 失败。独立 MCP 回归实际启动 HTTP 和 MCP 服务，未以骨架测试证明连通。[安装](local-evidence/01-pnpm-frozen.log) · [clean](local-evidence/02-mvn-clean.log) · [App 构建](local-evidence/03-app-build.log) · [Maven 测试](local-evidence/04-mvn-test-final.log) · [打包及依赖树](local-evidence/06-mvn-package-confirmed.log) |
| `pnpm --filter @ac/agent-ui test`、`pnpm --filter ai-mcp-platform-frontend typecheck`、`pnpm --filter ai-mcp-platform-frontend build`、`docker compose config --quiet` | 各退出 0。默认 SDK 12 通过、10 个需单独启动服务的用例跳过。冻结确定性 SDK 22/22，原真实 SDK 8/8，分别留证。[SDK](local-evidence/07-sdk-test.log) · [类型检查](local-evidence/08-frontend-typecheck.log) · [生产构建](local-evidence/09-frontend-build.log) · [Compose](local-evidence/10-compose-config.log) · [确定性 SDK](local-evidence/cumulative-sealed/candidate-deterministic-sdk.log) |
| `pnpm test:mcp-apps-browser` | 退出 0，浏览器沙箱 4 通过、1 条现有条件用例跳过。独立确定性 App 和三场真实 App 分别实测。[沙箱浏览器](local-evidence/11-browser-sandbox.log) · [确定性 App](local-evidence/cumulative-sealed/candidate-deterministic-app.log) |
| `node tests/ag-ui-interop/verify.mjs`，官方验证器和独立时序审计 | 官方 HttpAgent、实际 Adapter 及 HTTP/SSE 通过。审计覆盖 65 条结构与时序 trace、2,172 帧。另一项重叠审计覆盖 36 个实际 Run、1,736 帧，并验证三条执行路径的权威 State Snapshot。两组证据不重复计为执行场次。[官方互操作](local-evidence/05-official-interop-retest.log) · [结构和时序](local-evidence/independent-wire-audit.json) · [状态来源](local-evidence/22-official-schema-audit.log) |
| 累计回归的 `review-runner.mjs candidate` / `new-ref`、专项夹具和 Starter 对照 | 冻结确定性、原始 FI-10/FI-11、Timeline 原引用、预算、脱敏与越权、实际 MCP 业务失败、Surface 更新和 App CUSTOM 经真实 HTTP 通过。独立原始数据及工具执行证据可经索引定位。[累计命令退出表](local-evidence/cumulative-sealed/candidate-exits.json) · [固定引用](local-evidence/cumulative-fixed-ref-sealed/fixed-reference-original.log) · [实际 MCP 失败](local-evidence/actual-mcp-failure/actual-mcp-failure-trace.json) · [官方 CUSTOM](local-evidence/official-custom-provider/official-custom-trace.json) · [Starter 对照](local-evidence/starter-controller/probe-results.json) |
| `review-runner.mjs real`、`wire-and-business-audit.mjs … app` | 预定真实模型测试均执行。官方模型烟雾 1 次，活动 A/D 各 3 场、B/C/H/S 各 1 场、原多轮 1 场、原 SDK 8/8、资金流浏览器 3/3。Q10～Q12 的 9 条可见回答已独立逐笔核对币种、方向、金额和样本范围，9/9 通过。[冻结计划](local-evidence/real-sealed/frozen-execution-plan.json) · [真实执行退出表](local-evidence/real-sealed/real-exits.json) · [活动审计](local-evidence/real-sealed/activity-browser-results.json) · [SDK](local-evidence/real-sealed/real-sdk.log) · [资金流独立对账](local-evidence/independent-app-audit.json) |

Maven 使用本机 JDK 21、本地 Maven 缓存和离线 `-B -s … -Dmaven.repo.local=…`。完整命令、原参数、子进程退出码保存在对应原始证据。早期两份专项日志的重复计数来自同一已批准路径被测试夹具的处理器和中间件各记录一次，两种探针共用日志标签。最终探针只在实际恢复入口记录。另保留证据目录变量遗漏、Maven 参数传递和隔离夹具启动参数的失败日志及确定性重跑记录。B 的辅助文字表达匹配器未识别原响应措辞，已在同一响应上按冻结期望独立对账，未追加模型调用。时序审计初次误将能力接口的事件名称列表当成 SSE 帧，限定实际帧数据后重新审计。[B 原响应对账](local-evidence/real-sealed/B-original-sdk-reconciliation.json)

## 文件、冻结证据与交接

本轮生产及测试提交修改六个文件。

- `agent-ui-core/src/main/java/com/ac/agui/web/stream/AgUiEventStream.java`
- `agent-ui-core/src/main/java/com/ac/agui/protocol/AgUiRunInputDecoder.java`
- `agent-ui-core/src/main/java/com/ac/agui/web/api/AgUiController.java`
- `agent-ui-core/src/test/java/com/ac/agui/web/stream/AgUiInteropFixture.java`
- `tests/ag-ui-interop/verify.mjs`
- `agent-ui-core/README.md`

独立治理提交包含 `hitl-remediation-approval.md`、`hitl-remediation-decision.md`。专项批准 SHA-256 为 `cfcb2af9b67c00e8e9bffa4e3fac3fafc166532b818bcf66f083159b2d429198`。14 份冻结原文件逐一核对通过，其中 12 份 Git 文件的原始 blob 与旧候选逐字节一致，另外 2 份本地原件 SHA-256 不变。未变更依赖、构建锁、原清单或历史门禁。代码候选不含原始证据及模型记录。[冻结及 Git 核查](local-evidence/final-git-audit.json)

基线至候选的原始 `git diff --check` 退出码为 2，诊断与旧候选逐字节一致。旧候选至新候选的增量、排除两个原文件后的全阶段检查均退出 0。[候选专项续批申请](document-whitespace-exception-request.md) · [独立验收交接 JSON](candidate-handoff.json)
