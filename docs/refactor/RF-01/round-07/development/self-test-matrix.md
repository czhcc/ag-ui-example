# RF-01 第七轮 A05 开发自测矩阵

测试代码树 **1174a9411c13898ae20a7927608ff1640a4e1990**。以下为开发自测。冻结清单的 §10.2 包含 51 个具名检查，§10.3 包含五组细化断言。复用证据的记录不重复计作真实模型场次。[冻结矩阵](frozen-acceptance-matrix.md)

| 用例 ID | 实际执行 | 结果 | 判据及证据 |
|---|---|---|---|
| SDK-B | 1 | PASS | 冻结 UTC 窗、活动统计及 Chart 匹配，SDK 原断言与业务对账通过。 [原 SDK](local-evidence/evidence/verification-sealed/real-sdk.log) · [B 对账](local-evidence/evidence/verification-sealed/B-original-sdk-reconciliation.json) |
| SDK-15.1 | 1 | PASS | 原 Metric 问句与授权结果均通过。 [原 SDK](local-evidence/evidence/verification-sealed/real-sdk.log) |
| SDK-15.2 | 1 | PASS | 原 EntityCard 问句与授权结果均通过。 [原 SDK](local-evidence/evidence/verification-sealed/real-sdk.log) |
| SDK-15.3 | 1 | PASS | 原 Tree 问句与授权结果均通过。 [原 SDK](local-evidence/evidence/verification-sealed/real-sdk.log) |
| SDK-15.4 | 1 | PASS | 原 Heatmap 问句与授权结果均通过。 [原 SDK](local-evidence/evidence/verification-sealed/real-sdk.log) |
| SDK-15.5 | 1 | PASS | 原 RelationshipPath 问句与授权结果均通过。 [原 SDK](local-evidence/evidence/verification-sealed/real-sdk.log) |
| SDK-15.6 | 1 | PASS | 原 EvidenceChain 问句与授权结果均通过。 [原 SDK](local-evidence/evidence/verification-sealed/real-sdk.log) |
| SDK-15.7 | 1 | PASS | 同一 Run 的原 org-tree create/update、相同 surfaceId、revision 2、新结果均通过。 [原 SDK](local-evidence/evidence/verification-sealed/real-sdk.log) · [同轮 Surface](local-evidence/evidence/verification-utc/candidate-surface-browser-results.json) |
| APP-Q01 | 3 | PASS | 每场实际入口工具一次并创建唯一 App，显示账户、演示标识及正常终态。 [三场退出值](local-evidence/evidence/verification-sealed/real-exits.json) · [逐问业务对账](local-evidence/evidence/verification-sealed/app-visible-reconciliation.json) |
| APP-Q07 | 3 | PASS | 每场账户展开成功，直接 App 查询不启动 Agent Run。 [三场退出值](local-evidence/evidence/verification-sealed/real-exits.json) · [逐问业务对账](local-evidence/evidence/verification-sealed/app-visible-reconciliation.json) |
| APP-Q08 | 3 | PASS | 每场筛选、展开及分页范围正确，保留原金额和行数断言。 [三场退出值](local-evidence/evidence/verification-sealed/real-exits.json) · [逐问业务对账](local-evidence/evidence/verification-sealed/app-visible-reconciliation.json) |
| APP-Q09 | 3 | PASS | 分页去重、切换账户重置游标、独立范围和实际结果通过。 [三场退出值](local-evidence/evidence/verification-sealed/real-exits.json) · [逐问业务对账](local-evidence/evidence/verification-sealed/app-visible-reconciliation.json) |
| APP-Q10 | 3 | PASS | 有效一次性引用、同线程新 Run、实际模型重点和完整可见事实已逐场对账。 [三场退出值](local-evidence/evidence/verification-sealed/real-exits.json) · [逐问业务对账](local-evidence/evidence/verification-sealed/app-visible-reconciliation.json) · [Maven 测试](local-evidence/evidence/build-delivery/maven-test.log) |
| APP-Q11 | 3 | PASS | 同一确认快照，实际模型参与且无新增工具。时窗、币种和部分样本说明通过。 [逐问业务对账](local-evidence/evidence/verification-sealed/app-visible-reconciliation.json) · [Maven 测试](local-evidence/evidence/build-delivery/maven-test.log) |
| APP-Q12 | 3 | PASS | 每场四笔原始金额、方向、分币种分方向小计、授权样本及终态均正确。 [逐问业务对账](local-evidence/evidence/verification-sealed/app-visible-reconciliation.json) · [Maven 测试](local-evidence/evidence/build-delivery/maven-test.log) |
| ACT-A | 3 | PASS | 新线程缺两端点，程序澄清，实际模型、MCP 及 Surface 均为 0。 [活动场次](local-evidence/evidence/verification-sealed/activity-browser-results.json) |
| ACT-B | 1 Edge + 1 SDK | PASS | 实际闭区间统计合计 16 次，北京 8、上海 5、杭州 3。Chart、终态和授权均通过。 [活动场次](local-evidence/evidence/verification-sealed/activity-browser-results.json) · [B 对账](local-evidence/evidence/verification-sealed/B-original-sdk-reconciliation.json) |
| ACT-C | 1 | PASS | 实际空窗为零，模型未编造记录，未创建 Surface，正常终态。 [活动场次](local-evidence/evidence/verification-sealed/activity-browser-results.json) |
| ACT-D | 3 | PASS | 缺时间条件直接澄清，无请求转发、等效工具或 Surface，终态正常。 [活动场次](local-evidence/evidence/verification-sealed/activity-browser-results.json) |
| ACT-H | 1 | PASS | 现场 9 组、16 次，范围为原不按日期筛选的同一人员热力图。 [活动场次](local-evidence/evidence/verification-sealed/activity-browser-results.json) |
| ACT-S | 1 | PASS | 实际窄窗 2 组、5 次，源数据、统计及 Chart 对账。 [活动场次](local-evidence/evidence/verification-sealed/activity-browser-results.json) |
| ACT-M | 最终 1 场 2 Run | PASS | 修复前第二轮在本地澄清，整场 0 次真实模型调用。最后以相同冻结输入补参，实际统计 16 次、两轮终态正常。 [两轮 SSE/MCP](local-evidence/evidence/real-multi-turn-utc/multi-turn-trace.json) |
| ACT-DOWN | 1 | PASS | 实际 Chart 点击后同线程新 Run，实际人员、城市和 UTC 窗匹配，Timeline 可见。 [Edge 渲染](local-evidence/evidence/verification-utc/candidate-renderers.log) · [固定原值新版](local-evidence/evidence/reference-utc/deterministic/multi-turn-trace.json) |
| ACT-COMPAT | 9 构形各 1，另有受控时钟 | PASS | 带偏移 ISO、日期粒度、跨行起止、相对时间的实际转发正确。DST、反向、错人、错工具、错城市均零转发。保留过期、旧回调和无关工具用例。 [兼容夹具](local-evidence/evidence/activity-compatibility-recheck/deterministic/activity-compatibility-results.json) · [Maven 测试](local-evidence/evidence/build-delivery/maven-test.log) · [候选 FI](local-evidence/evidence/verification-utc/deterministic/fault-injection-results.json) |
| FI-01 | 1 | PASS | 客户端历史、state 和 context 不能代授；无提议、实际转发、Surface。 [候选 FI](local-evidence/evidence/verification-utc/deterministic/fault-injection-results.json) |
| FI-02 | 同组 1 | PASS | 首次虚构日期提议有记录，实际转发为 0。 [候选 FI](local-evidence/evidence/verification-utc/deterministic/fault-injection-results.json) |
| FI-03 | 同组 1 | PASS | 重复的活动统计提议有记录，实际转发为 0。 [候选 FI](local-evidence/evidence/verification-utc/deterministic/fault-injection-results.json) |
| FI-04 | 同组 1 | PASS | 换用三个等效工具有提议记录；本组五次提议、0 转发、正常澄清。 [候选 FI](local-evidence/evidence/verification-utc/deterministic/fault-injection-results.json) |
| FI-05 | 1 | PASS | 只有开始时刻，只补问结束时间，实际转发 0。 [候选 FI](local-evidence/evidence/verification-utc/deterministic/fault-injection-results.json) |
| FI-06 | 1 | PASS | 候选用用户授权的闭区间而非模型提议年份执行，实际正向转发 1。 [候选 FI](local-evidence/evidence/verification-utc/deterministic/fault-injection-results.json) |
| FI-07 | 1 场 2 Run | PASS | 第一轮 0，补齐结束端点后按同一允许的对象和任务实际转发 1 次。 [候选 FI](local-evidence/evidence/verification-utc/deterministic/fault-injection-results.json) |
| FI-08 | 1 场 2 Run | PASS | 正确显式复用，两个已授权查询的窗口一致。 [候选 FI](local-evidence/evidence/verification-utc/deterministic/fault-injection-results.json) |
| FI-09 | 1 场 2 Run | PASS | 正对照 1，换人后的旧窗复用 0。 [候选 FI](local-evidence/evidence/verification-utc/deterministic/fault-injection-results.json) |
| FI-10 | 旧、新各 1 场 3 Run | PASS | 旧版 1/0/1，新版 1/0/0。后两轮零转发、零 Surface、正常终态。 [候选 FI](local-evidence/evidence/verification-utc/deterministic/fault-injection-results.json) · [旧版 FI](local-evidence/evidence/previous-reproduction/deterministic/fault-injection-results.json) |
| FI-11 | 旧、新各 1 | PASS | 旧版错用归档时间转发 1，新版转发 0、零 Surface、正常澄清。 [候选 FI](local-evidence/evidence/verification-utc/deterministic/fault-injection-results.json) · [旧版 FI](local-evidence/evidence/previous-reproduction/deterministic/fault-injection-results.json) |
| FI-12 | 1 场 2 Run | PASS | 原线程实际转发 1，跨线程误用 0。 [候选 FI](local-evidence/evidence/verification-utc/deterministic/fault-injection-results.json) |
| REF-007-ORIG | 旧、新各 1 | PASS | 旧版固定引用失效且无 Timeline。新版原值保留，真实读取 200/403，原组件 DOM 可见。 [固定原值新版](local-evidence/evidence/reference-utc/deterministic/multi-turn-trace.json) · [固定原值旧版](local-evidence/evidence/reference-old/deterministic/multi-turn-trace.json) |
| REF-007-LIMIT | 对应确定性用例 | PASS | 整段预算、摘要长度、可选视图、NONE、极限失败及合法短引用；隐藏于预算的合法视图仍可执行。 [Maven 测试](local-evidence/evidence/build-delivery/maven-test.log) · [补充边界探针](local-evidence/evidence/supplemental-probe/probe.log) |
| REF-007-SEC | 对应确定性用例 | PASS | 合法和非法来源、重复 ID、直接 Render/Update 及工具入口、脱敏、拒绝状态不变、无成功事件均验证。 [Maven 测试](local-evidence/evidence/build-delivery/maven-test.log) · [补充边界探针](local-evidence/evidence/supplemental-probe/probe.log) · [固定原值新版](local-evidence/evidence/reference-utc/deterministic/multi-turn-trace.json) |
| APP-SAMPLE-BOUND | 对应确定性对照及三场原数据 | PASS | A→B→A 不复活旧授权，新 A 正常，待确认/迟到回执失败时不携带凭据。纯分页保持 Graph，过期/关闭阻断。 [Maven 测试](local-evidence/evidence/build-delivery/maven-test.log) · [补充边界探针](local-evidence/evidence/supplemental-probe/probe.log) · [浏览器回执](local-evidence/evidence/selection-browser/playwright.log) · [逐问业务对账](local-evidence/evidence/verification-sealed/app-visible-reconciliation.json) |
| APP-DEADLINE | 每个受控输入 1 | PASS | 正常、停滞、持续输出、迟到、慢 MCP 及客户端取消的终态、上游释放、成功恢复已核对。原真实超时记录仍保留。 [受控时限](local-evidence/evidence/deadline/deadline-executed.log) · [三场退出值](local-evidence/evidence/verification-sealed/real-exits.json) |
| FW-R01 | 1 场 2 Run | PASS | 普通会话上下文保留，同线程实际 HTTP/SSE 正常。 [实际 HTTP](local-evidence/evidence/verification-utc/candidate-http-regression-results.json) |
| FW-R02-R03 | 各原入口 1 | PASS | 真实工具、实际归属和 Result 引用对应。现行有界、脱敏摘要契约通过。 [B 对账](local-evidence/evidence/verification-sealed/B-original-sdk-reconciliation.json) · [固定原值新版](local-evidence/evidence/reference-utc/deterministic/multi-turn-trace.json) · [Maven 测试](local-evidence/evidence/build-delivery/maven-test.log) · [实际 HTTP](local-evidence/evidence/verification-utc/candidate-http-regression-results.json) |
| FW-R04 | 十类各 1 | PASS | 九类经实际 MCP，Table 走原契约夹具，十类在 Edge 实际渲染。 [Edge 渲染](local-evidence/evidence/verification-utc/candidate-renderers.log) |
| FW-R05-001 | 原 Edge 1 | PASS | 同轮 Surface 创建和更新，顺序、revision 2、数据引用与组件通过。 [同轮 Surface](local-evidence/evidence/verification-utc/candidate-surface-browser-results.json) |
| FW-R05-DRILL | 复用 ACT-DOWN | PASS | 实际点击活动 Chart 下钻，工具实收、授权结果和 Timeline DOM 一致。 [Edge 渲染](local-evidence/evidence/verification-utc/candidate-renderers.log) · [固定原值新版](local-evidence/evidence/reference-utc/deterministic/multi-turn-trace.json) |
| FW-R06-R08 | 三场 App + 一轮 opt-in Host | PASS | 真实模型原场次及 Host 权限、Sandbox、资源、查数和回执均验证。 [真实本地 Host](local-evidence/evidence/verification-utc/candidate-live-mcp.log) · [逐问业务对账](local-evidence/evidence/verification-sealed/app-visible-reconciliation.json) · [模拟沙箱和 Surface](local-evidence/evidence/verification-utc/candidate-simulated-app.log) |
| FW-R09-003 | 各原场景 1 | PASS | 闭区间、单端点、空窗、非法请求的实际结果和 HTTP 错误通过。 [直接 MCP](local-evidence/evidence/verification-utc/candidate-activity-boundaries.log) · [实际 HTTP](local-evidence/evidence/verification-utc/candidate-http-regression-results.json) |
| FW-R10 | 原安全与补充各 1 | PASS | Result、Surface、App 归属、沙箱和非法视图直接调用拒绝。 [固定原值新版](local-evidence/evidence/reference-utc/deterministic/multi-turn-trace.json) · [真实本地 Host](local-evidence/evidence/verification-utc/candidate-live-mcp.log) · [Maven 测试](local-evidence/evidence/build-delivery/maven-test.log) · [实际 HTTP](local-evidence/evidence/verification-utc/candidate-http-regression-results.json) · [模拟沙箱和 Surface](local-evidence/evidence/verification-utc/candidate-simulated-app.log) |
| FW-004 | 原 SDK 与 Edge 夹具 | PASS | Surface-before-text 原事件顺序和多 Surface reducer 回归通过。 [模拟沙箱和 Surface](local-evidence/evidence/verification-utc/candidate-simulated-app.log) · [确定性 SDK](local-evidence/evidence/verification-utc/candidate-deterministic-sdk.log) |
| FW-002 | 现行入口一致性 1 套 | PASS | 四模块与现行问句、构建说明、配置对照；原 SDK 仍从第 15 节读取。 [静态核查](local-evidence/evidence/static-review.txt) · [原 SDK](local-evidence/evidence/verification-sealed/real-sdk.log) |

## v1.2 子断言

- **APP-SAMPLE-BOUND · 换选及重放。** 同 Graph 上确认 A→B 后拦截旧发起、领取及消费。确认 B→A 仍拦截原 A。新 A 新增代次、可消费一次、恢复样本正确。验证并发旧预期代次与关闭。[Maven 测试](local-evidence/evidence/build-delivery/maven-test.log)
- **APP-SAMPLE-BOUND · 并发、未同步及失效。** 真实浏览器 Bridge 等待回执时停用跟随，过期序号回执无效。受控改变存储时钟验证快照过期后签发、消费、恢复均拒绝。只读分页保持相同引用和逐笔样本。[浏览器回执](local-evidence/evidence/selection-browser/playwright.log) · [补充边界探针](local-evidence/evidence/supplemental-probe/probe.log) · [Maven 测试](local-evidence/evidence/build-delivery/maven-test.log)
- **APP-Q10～Q12 · 合法原链路。** 原三场实际四个 Agent Run、十次直接 App 查询。共九条对账一致，Q11 无工具。真实模型在可见解读中选择“分币种方向”或“样本范围”，受控测试同时验证逐笔选项、无效输出及隔离。[逐问业务对账](local-evidence/evidence/verification-sealed/app-visible-reconciliation.json) · [Maven 测试](local-evidence/evidence/build-delivery/maven-test.log)
- **REF-007-SEC · 实际拒绝。** 同一授权结果内有效唯一视图可推荐和执行，非法、未知或重复 ID 的直接工具请求不发布 create/update。失败 Update 保留原 Surface、dataRef、组件及 revision；合法更新至下一 revision。[Maven 测试](local-evidence/evidence/build-delivery/maven-test.log) · [补充边界探针](local-evidence/evidence/supplemental-probe/probe.log)
- **REF-007-ORIG · 原失败引用。** 固定原引用在新候选走实际统计澄清、Chart 点击、MCP 明细、类型化存储、原样 Observation、ui_render、SSE、授权读取及 Timeline DOM。旧失败保留。[固定原值新版](local-evidence/evidence/reference-utc/deterministic/multi-turn-trace.json) · [固定原值旧版](local-evidence/evidence/reference-old/deterministic/multi-turn-trace.json)

## 历次本轮自测记录

开发期间保留了旧候选的预期失败、早期 Chart/Timeline 兼容失败、浏览器 UTC 补参误澄清和补充夹具的 SSE 解析失败。最终真实模型 8 个 SDK 用例、3 场 App 及其 9 条对账只执行了原冻结次数。原 UTC 补参尝试未进入模型，修复后同一输入实际调用一次。兼容夹具复验只修正 SSE 行读取并逐字验证冻结输入。第六轮历史阶段门禁仍为 FAIL。
