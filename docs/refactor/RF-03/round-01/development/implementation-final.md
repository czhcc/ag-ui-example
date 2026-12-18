# RF-03 第一轮最终开发自测与候选交接

**READY_FOR_REVIEW**。开发自测已满足交接条件，正式门禁由独立验收确定。本记录补充 [首次开发报告](implementation.md) 和 [首次恢复报告](implementation-recovery-01.md)。两次 BLOCKED 记录、原矩阵、失败场次和脚本原件均保留。

## 版本与可复核范围

| 字段 | 实际值 |
|---|---|
| 分支及轮次 | refactor/rf-03，1 |
| baselineSha / previousGateSha | b4bd2f57c01e049d8666e58c3fa24093caf631a8 |
| implementationStartSha | d8365718a21ed3a3c5b2b2600f462006b2c0a889 |
| candidateSha / 终检 HEAD | 2110290b2c153d174b04212a56c812df367da465 |
| 自测和提交的 Git tree | b27c6773f97480322808ac984af99374510f7a50 |
| 开发目录 | [工作区补充批准](workspace-approval.md) 指定的原工程，文档与受控证据同根 |

基线至实施起点为 24 个治理及归档路径。实施起点至候选共 35 个文件，新增 1,947 行、删除 1,364 行。仅在本地提交。完整清单、工作区字节和候选 blob 哈希见 [Git 终检 files](local-evidence/recovery-02/git-post.json)。
封存前从暂存区向空目录独立导出 420 个文件，逐一与 Git 对象匹配。排除单独治理的历史文档后，所有源码、测试、依赖和配置与受测工作区按 Git 行尾规范匹配。没有创建另一开发工作树。候选树等于 [预检树](local-evidence/recovery-02/git-pre.json) 和 [干净导出](local-evidence/recovery-02/checkout.json) 中的树。构建在获准的原工程运行。

## 42 条补测如何收口

[补测前缺口和原要求](local-evidence/recovery-02/pending.json) → [封存前逐条结果](local-evidence/recovery-02/precommit-matrix.json) → [最终 128 项矩阵](self-test-matrix-final.json)。保留 83 个已有必需项通过结论，补齐 27 个具体检查及 15 个依赖汇总项。每条记录保留原检查 ID、执行次数、入口、证据和上次状态。汇总以 childResults 逐项引用，不增加场次。证据路径以本目录为基准。

| 分类 | 结果 |
|---|---|
| 必需 125 | 125 PASS，0 FAIL，0 PARTIAL，0 未执行 |
| OPTIONAL-EDIT | NOT_APPLICABLE。路线 B 不公开编辑，直接提交编辑的安全拒绝仍为必测 |
| OBS-SERVLET | NOT_RUN。未执行非阻塞 Servlet 观察，正式接入为 WebFlux |
| DEFER-LATER | DEFERRED。保持冻结后续阶段分类 |

### 浏览器、协议和安全

- [生命周期压力](local-evidence/recovery-02/life.json) 在 Edge 挂载真实 Vue，受控流覆盖断开、截断和迟到。24 轮结束时活跃数及订阅数均归零，reader 全部释放。未确认停止的 404 保留“取消尚未确认”。[实际后端](local-evidence/recovery-02/browser.json) 验证超时、重复发送抑制、停止仅一次 DELETE 和 cancelled，14 次状态通知与官方投影一致。只读嵌套写入未污染官方状态。
- [真实 Result 控制器](local-evidence/recovery-02/result4.json) 200 数据正常，403 显示无权访问，404 显示结果不存在，410 显示结果已经过期。受控迟到旧响应不覆盖 NEW，无效配置和空结果无旧数据。[双宿主](local-evidence/recovery-02/more3.json) 六次请求身份与目标对应，换宿主后两个迟到请求均被拒绝，另一宿主仍可下钻、跟随。
- [沙箱](local-evidence/recovery-02/actual-vue-deterministic.json) 错窗口和来源未转发，未许可来源 403，错误资源哈希显示 APP_VERSION_MISMATCH，白名单拒绝后 revision 不变。合法重试及关闭可用。普通交互未新增 Run。
- [实际 Edge、Agent、MCP 和确定性模型](local-evidence/recovery-02/ordered/focus.json) 证明 Surface 在前、文中、文后三种送达顺序与 DOM 相同，逐一比对官方订阅和 CUSTOM。Tree 更新保持同一 Surface 且 revision 为 2。三组 Result 归属均为本人 200、异用户及异租户各 403。授权节点未进入模型工具摘要及订阅输出。[别名与错误创建对照](local-evidence/recovery-02/mix.json) 覆盖两种线名、跨 Run、重复和旧版本。
- [分渠道核对](local-evidence/recovery-02/channels.json) 及 [原生入口](local-evidence/recovery-02/security.json) 核对 18 个嵌套保护字段、错误输入零执行、跨主体会话、参数和模型异常标记。合成参数在隔离工具计数器可追溯，未出现在公开流。[真实 MCP 错误](local-evidence/recovery-02/negative.json) 对应单次实际转发和单个安全工具结果，无错误 Surface。受控模型给出矛盾金额时产生 RUN_ERROR，正文、面板和后续上下文未采用该结论。
- [官方互操作](local-evidence/recovery-02/official/official-http-interop.json) 复验工具并行和参数完结、媒体、检查点、审批全集、过期及并发消费。五种编辑尝试前后原生恢复计数保持 9、业务副作用保持 5，同父合法对照分别增加到 10 和 6。错误 State 拒绝后合法恢复成功。仅限进程内一次消费。
- [前一批 76 流 3,384 帧](local-evidence/recovery-01/actual-trace-audit.json) 与 [补测 98 流 1,468 帧](local-evidence/recovery-02/audit4.json) 分列，均无最终结构和时序错误。两批有重复覆盖，不相加。12 种公开事件均有实际样本。后端未声明的 Step、Delta 只记录 SDK 合成消费，未对可选能力虚报支持。
- [初版审计](local-evidence/recovery-02/audit.json) 报告 3 次超时消息未闭合。锁定的 [lifecycle 原文](../../../RF-02/local-evidence/design-revision-01/official-lifecycle.mdx) 规定 RUN_ERROR 结束所有在途对象，RUN_FINISHED 仍须先闭合。修正补测检查器并用官方客户端[回放四类真实超时帧](local-evidence/recovery-02/official-error-replay.json)，均以 RUN_ERROR 结束且 running=false。保留误报及启动、路径和审计脚本调试日志，未改冻结判据或生产逻辑。

### 原冻结模型场次与补录

[真实模型首批](local-evidence/recovery-01/real/real-exits.json)、[按原计划复测](local-evidence/recovery-01/real-result-recheck/real-exits.json) 和 [三场九答账本](local-evidence/recovery-01/real/app-visible-reconciliation.json) 均保留。原 SDK B 与 15.1～15.7 共 8 项、独立 HttpAgent、活动 A/D 各 3 次、C 一次、正例 B/H/S 和 M 补参以及三场资金流均有对应最终通过证据。原三场 Q10～Q12 九答逐笔、方向、币种、样本口径及小计一致。冻结计划 SHA-256 为 ba1a00d687595bf99a941c2077cc1e135b0e21d7524b7892304d2e0d4ac773aa。

本轮先前发现同一 Surface 在文本增量期间重复请求 Result 触发 429，已稳定展示键及监听字段并按原计划复验受影响的正例和补参。首次失败保持原值。原三场资金流未走该 Surface 读取分支。此次针对剩余 42 项补测未发现需要追加修改的生产缺陷。与上次指纹相比，唯一文件变化为 tests/mcp-apps/live.spec.ts 的显式开关只读采集，未更换问句、模型、生产链路或业务断言。

用户明确批准一次首场证据补录，原三场和九答判定不变。先执行[确定性控制](local-evidence/recovery-02/control1.log)，再于 2026-12-18 13:38:34 +08:00 记录[单次启动](local-evidence/recovery-02/authorized-once-time.txt)。[补录](local-evidence/recovery-02/real-once/real-exits.json) 使用相同计划和已授权的 trs-m6 合成演示范围。仅一次，四个 Run 共 201 帧，官方订阅与原始 HTTP/SSE 事件逐帧对应，消息 ID、State、线程及 Q10 父 Run 一致。首问展示文字、App、文字，实际 1 次图查询和 10 次 App 直查。额外三答对账全符，仅作同场诊断，不计为新的冻结场次。原始流、可见节点、截图、订阅、工具记录和判据通过矩阵 RF03-AUTHORITY 及证据索引定位。

### 构建与复现

[构建命令与退出码](local-evidence/recovery-02/build.txt) 按顺序执行冻结安装、Maven 离线 clean、build:apps、离线 test 和 package、SDK test/typecheck、前端 typecheck/build、默认 Playwright、独立官方 verify 和依赖树共 12 项。首次调度器将 build:apps 单个参数错误拆分，退出 1；修正调度器后在最后一次 clean 后执行完整 App 构建，后续各命令退出 0。日志按 build-0 至 build-11 编号，首次错误另存 driver-first-failure.log。

- Maven 共 115，113 通过、2 跳过、0 失败。McpAppsLiveTest 另在本轮 [Host 专项](local-evidence/recovery-01/cumulative/launcher.log) 执行，McpServerIntegrationTest 为原有禁用空壳，未计通过。实际 MCP 由独立运行场次覆盖。
- SDK 默认 25 项中 15 通过、10 需开关，另按冻结场次取证。1083 个切分位置、三种换行、百万 UTF-16 单元、16,384 字节错误体、解码失败单次取消与解锁、旧游标和 STEP 均复验。默认浏览器 4 通过、1 真实场次需开关。观察器修改后[再次执行默认套件](local-evidence/recovery-02/browser-after-observation.log)，真实套件独立记录。
- 十类 Renderer 的 [Edge 记录](local-evidence/recovery-01/renderers/renderer-results.json) 中九类使用真实 Agent/MCP 与授权 Result，Table 使用约定合约夹具。生命周期故障流、恶意解读夹具、确定性模型、真实模型证据分别保存，不能互相代替。

## 架构成果及边界

RF-03A 锁定官方 Client/Core 1.0.5、RxJS 7.8.1 和 Zod 3.25.76。RF-03B 由 useAgent 驱动官方状态，展示层只持有只读快照及富交互顺序。移除主链自研 Parser、完整标准 Reducer 及 7 个旧状态类型、4 个归约入口。保留旧 streamAgent 的官方无状态解码兼容、窄传输保护和 useConversation 兼容。新 CUSTOM 只发布一个规范名称，接收侧识别两套名称。无 remove 能力承诺。RF-03C 见逐项矩阵与证据索引。

| Git 树源码指标，LF 口径 | RF-02 基线 | 本候选 |
|---|---:|---:|
| Maven 子模块 | 4 | 4 |
| Java 生产文件 / 行 / 字节 | 161 / 8353 / 394379 | 161 / 8362 / 394931 |
| Vue SDK 文件 / 行 / 字节 | 25 / 2345 / 96839 | 27 / 2541 / 113780 |
| 示例前端文件 / 行 / 字节 | 5 / 592 / 24165 | 6 / 501 / 21549 |
| 自研标准 Parser / 完整标准 Reducer | 1 / 1 | 0 / 0 |

[基线统计](local-evidence/architecture-source-metrics.json) 中旧 current 列由 [候选重新统计](local-evidence/recovery-02/checkout.json) 取代。原 reducer.ts 572 行移除，App.vue 从 324 行简化为 186 行，兼容入口所在 stream.ts 115 行，传输适配 transport.ts 153 行。富展示、只读性、宿主隔离及错误清理使 SDK 总体规模增加。[公开 API 差异](local-evidence/recovery-02/api-diff.json) 与包根编译及运行探针见 RF03-PUBLIC-API。前端主包 2,735.74 kB，gzip 798.34 kB，大包警告保留。

## 冻结保护和独立交接

- approval.md 为 154d22a02fdc6917c3134a4af17bdfef87f40ee0d18d43aa0bce9d1962d4f761
- check-manifest.json 为 0df6e6cb668ff8bfb24ad449b51cbdad597b8f51ae4d3d69c5c5ecd75a77188b
- specification-hashes.txt 为 c5fc7afa4da0c95b0bf11b3c92de5d96ce08811fd626803cab039f15cd0e48e1

32 份冻结输入与上次索引的 83 份证据匹配。RF-02 design-review-02.md 第 64 行与 implementation-plan.md 第 115 行两处格式例外仅适用历史授权范围，两份文件与原基线逐字节一致。RF-03 未引用例外。全量 git diff --check、实施增量检查、祖先检查及跟踪文件差异检查实际退出码均为 0，暂存区为空。未跟踪项仅为统一交接目录中的阶段材料，未将其与代码候选混合提交。

[交接 JSON](candidate-handoff.json) · [证据完整性索引](evidence-index-final.json)。独立验收须另用干净 detached HEAD 树检出本候选，冻结规范及本地原件仍从原工作区读取。未启动正式验收，未推送、合并或启动 RF-04。
