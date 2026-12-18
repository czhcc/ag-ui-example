# RF-03 累计回归对应表

基线为 RF-02 正式门禁 PASS 的精确候选 `b4bd2f57c01e049d8666e58c3fa24093caf631a8`。RF-02 的 101 条冻结清单及 98 条强制要求在草案中逐 ID 继承，保留原输入、语义、适用性、执行次数、原子断言和证据要求。RF-01 原 51 条及 5 组补充已包含在 RF-02 冻结清单，按下表定位，不再作为第二份执行清单叠加。[RF-01 冻结矩阵](../RF-01/round-07/development/frozen-acceptance-matrix.md) · [RF-02 冻结清单](../RF-02/check-manifest.json) · [RF-03 草案](check-manifest-draft.json)

## RF-01 原缺陷与关键场次

| 历史缺陷 | RF-03 当前证据要求 |
| --- | --- |
| RF-01-001 | 同 Surface `ui_update`、revision、数据引用、实际浏览器按顺序更新。`RF01-FW-R05-001`、`RF01-SDK-15.7`。 |
| RF-01-002 | 当期问句、文档、已删除 SAA 路径隔离与构建顺序。`RF01-FW-002`。 |
| RF-01-003 | 活动时间闭区间、相同边界、空结果和统计准确性。`RF01-FW-R09-003`。 |
| RF-01-004 | Surface 早于文本、多个文本和 UI 顺序以及取消隔离。`RF01-FW-004`。 |
| RF-01-005 | 活动任务、时间和实体授权及上下文不误用。`RF01-ACT-*`、`RF01-FI-01`～`12`，FI-10/FI-11 旧候选对照按原夹具留证，新候选实际零违规 MCP 调用。 |
| RF-01-006 | 资金流选择、快照、回执代次及 A→B→A，Q10～Q12 确定性事实及真实模型贡献。`RF01-SUPP-A-B-A`、`RF01-SUPP-SELECTION-ASYNC`、`RF01-SUPP-VISIBLE-FACTS`。 |
| RF-01-007 | 固定 resultRef → Timeline 下钻、Observation 预算/脱敏、非法及重复 viewId/Result 权限。`RF01-REF-007-*`、`RF01-SUPP-FIXED-REF`、`RF01-SUPP-VIEW-DIRECT`。 |

原 SDK B、15.1～15.7 各 1 次（8 次）；资金流原 Q01、Q07～Q12 在三场原会话中执行，Q10～Q12 共 9 条可见回答独立逐笔对账。原活动 A/D 各三场，B/C/H/S 各一场，补参与下钻按原场次执行。官方真实烟雾为原 RF-02 独立场次；没有证据证明同次执行同时满足原判据前，保持独立。所有模型问句、获批动态窗口、实际账本来源、版本、运行 ID、次数和授权在执行前冻结。记录失败及未执行，不重试筛选。

## 全量具名映射

下表的 RF-02 ID 直接继承到草案。RF-03 聚合中所引用的复用条目保持原次数；同一件证据仍需逐项判断。没有新映射的条目在 RF-03-A08 内按原方法验收。

| RF-02 原 ID | 原分类 | 原执行次数（原文） | RF-03 关联 |
| --- | --- | --- | --- |
| `ARCH-STARTER` | required | A、B 各 1 套，候选 1 次。 | 原语义复验，归 RF-03-A08 |
| `ARCH-NATIVE` | required | 每路径 1 次。 | RF03-DEPS |
| `P01` | required | 官方与旧端各 1 次。 | RF03-TRANSPORT |
| `P02` | required | 每类 1 次，带合法同主体对照 1 次。 | RF03-TRANSPORT |
| `P03` | required | 每输入类别 1 次。 | RF03-STATE-MEDIA |
| `P04` | required | 每场 1 次。 | RF03-AUTHORITY、RF03-RICH-ORDER |
| `P05` | required | 正常交错与含失败各 1 次。 | RF03-AUTHORITY |
| `P06` | required | 每条件 1 次；增加完成/取消竞争 1 次。 | RF03-RUN-UI |
| `P07` | required | 每分支 1 次，双请求竞争 1 组；编辑仅声明时额外 1 次。 | RF03-HITL-UI |
| `P08` | required | 每项 1 个实触发或 1 个声明/降级记录。 | RF03-AUTHORITY、RF03-STATE-MEDIA |
| `P09` | required | 每类 1 次，Surface 三种混排序列各 1 次。 | RF03-RICH-ORDER、RF03-CUSTOM |
| `P10` | required | 每交叉主体和输入类别 1 次，加并发 1 组。 | RF03-HISTORY、RF03-STORAGE |
| `P11` | required | 每输入渠道 1 组正反对照。 | 原语义复验，归 RF-03-A08 |
| `CLIENT-OFFICIAL` | required | 基础、工具+CUSTOM、状态、恢复各 1 场。 | RF03-AUTHORITY、RF03-BUILD |
| `REPLAY-BASELINE` | required | 每类别 1 次，含两个消费者并发 1 组。 | RF03-TRANSPORT、RF03-RUN-UI |
| `BUILD-REACTOR` | required | 独立构建 1 套。 | RF03-DEPS、RF03-BUILD |
| `MODEL-SMOKE` | required | 至少 1 个官方 Client 案例，原 RF-01 模型次数另按原矩阵。 | RF03-BUILD |
| `R01` | required | 1 场 2 Run。 | RF03-HISTORY |
| `R02` | required | 每原入口 1 次。 | 原语义复验，归 RF-03-A08 |
| `R03` | required | 每原入口 1 次。 | RF03-RESULT、RF03-RENDERERS |
| `R04` | required | 每 Renderer 1 次。 | RF03-RENDERERS |
| `R05` | required | 每原入口 1 次，复用原场。 | RF03-CUSTOM、RF03-DRILL |
| `R06` | required | 原三场各 1 次，Host 套件 1 次。 | RF03-APP-SANDBOX |
| `R07` | required | 原三场每问各 1 次。 | RF03-LIFECYCLE、RF03-APP-SANDBOX |
| `R08` | required | 原三场每问各 1 次，回归每原输入 1 次。 | RF03-APP-SELECTION |
| `R09` | required | 每原场景 1 次。 | RF03-RUN-UI、RF03-RESULT |
| `R10` | required | 每原用例 1 次。 | RF03-RESULT、RF03-APP-SANDBOX、RF03-STORAGE |
| `R11` | required | 每分支 1 次，复用 P07。 | RF03-HITL-UI |
| `R12` | required | 每场景 1 次，复用所列用例。 | RF03-TRANSPORT、RF03-RUN-UI、RF03-LIFECYCLE |
| `RF01-SDK-B` | 必需，RF-01 原条目/补充 | 1 | 原语义复验，归 RF-03-A08 |
| `RF01-SDK-15.1` | 必需，RF-01 原条目/补充 | 1 | 原语义复验，归 RF-03-A08 |
| `RF01-SDK-15.2` | 必需，RF-01 原条目/补充 | 1 | 原语义复验，归 RF-03-A08 |
| `RF01-SDK-15.3` | 必需，RF-01 原条目/补充 | 1 | 原语义复验，归 RF-03-A08 |
| `RF01-SDK-15.4` | 必需，RF-01 原条目/补充 | 1 | 原语义复验，归 RF-03-A08 |
| `RF01-SDK-15.5` | 必需，RF-01 原条目/补充 | 1 | 原语义复验，归 RF-03-A08 |
| `RF01-SDK-15.6` | 必需，RF-01 原条目/补充 | 1 | 原语义复验，归 RF-03-A08 |
| `RF01-SDK-15.7` | 必需，RF-01 原条目/补充 | 1 | RF03-CUSTOM |
| `RF01-APP-Q01` | 必需，RF-01 原条目/补充 | 每场 1，共 3 | RF03-APP-SANDBOX |
| `RF01-APP-Q07` | 必需，RF-01 原条目/补充 | 每场 1，共 3 | RF03-APP-SANDBOX |
| `RF01-APP-Q08` | 必需，RF-01 原条目/补充 | 每场 1，共 3 | RF03-APP-SANDBOX |
| `RF01-APP-Q09` | 必需，RF-01 原条目/补充 | 每场 1，共 3 | RF03-APP-SANDBOX |
| `RF01-APP-Q10` | 必需，RF-01 原条目/补充 | 每场 1，共 3 | RF03-HISTORY、RF03-APP-SELECTION |
| `RF01-APP-Q11` | 必需，RF-01 原条目/补充 | 每场 1，共 3 | RF03-APP-SELECTION |
| `RF01-APP-Q12` | 必需，RF-01 原条目/补充 | 每场 1，共 3 | RF03-APP-SELECTION |
| `RF01-ACT-A` | 必需，RF-01 原条目/补充 | 3 | 原语义复验，归 RF-03-A08 |
| `RF01-ACT-B` | 必需，RF-01 原条目/补充 | 1 Edge；SDK-B 另 1 | 原语义复验，归 RF-03-A08 |
| `RF01-ACT-C` | 必需，RF-01 原条目/补充 | 1 | 原语义复验，归 RF-03-A08 |
| `RF01-ACT-D` | 必需，RF-01 原条目/补充 | 3 | 原语义复验，归 RF-03-A08 |
| `RF01-ACT-H` | 必需，RF-01 原条目/补充 | 1 | 原语义复验，归 RF-03-A08 |
| `RF01-ACT-S` | 必需，RF-01 原条目/补充 | 1 | 原语义复验，归 RF-03-A08 |
| `RF01-ACT-M` | 必需，RF-01 原条目/补充 | 1 场 2 Run | RF03-HISTORY |
| `RF01-ACT-DOWN` | 必需，RF-01 原条目/补充 | 1（与原常规下钻可共用） | RF03-DRILL |
| `RF01-ACT-COMPAT` | 必需，RF-01 原条目/补充 | 每输入或成对链路 1 | 原语义复验，归 RF-03-A08 |
| `RF01-FI-01` | 必需，RF-01 原条目/补充 | 1 | 原语义复验，归 RF-03-A08 |
| `RF01-FI-02` | 必需，RF-01 原条目/补充 | FI-02/03/04 共用 1 | 原语义复验，归 RF-03-A08 |
| `RF01-FI-03` | 必需，RF-01 原条目/补充 | 与 FI-02 共用 | 原语义复验，归 RF-03-A08 |
| `RF01-FI-04` | 必需，RF-01 原条目/补充 | 与 FI-02 共用 | 原语义复验，归 RF-03-A08 |
| `RF01-FI-05` | 必需，RF-01 原条目/补充 | 1 | 原语义复验，归 RF-03-A08 |
| `RF01-FI-06` | 必需，RF-01 原条目/补充 | 1 | 原语义复验，归 RF-03-A08 |
| `RF01-FI-07` | 必需，RF-01 原条目/补充 | 1 场 2 Run | 原语义复验，归 RF-03-A08 |
| `RF01-FI-08` | 必需，RF-01 原条目/补充 | 1 场 2 Run | 原语义复验，归 RF-03-A08 |
| `RF01-FI-09` | 必需，RF-01 原条目/补充 | 1 场 2 Run | 原语义复验，归 RF-03-A08 |
| `RF01-FI-10` | 必需，RF-01 原条目/补充 | 旧/新各 1 场 3 Run | RF03-DRILL |
| `RF01-FI-11` | 必需，RF-01 原条目/补充 | 旧/新各 1 | RF03-DRILL |
| `RF01-FI-12` | 必需，RF-01 原条目/补充 | 1 场 2 Run | 原语义复验，归 RF-03-A08 |
| `RF01-REF-007-ORIG` | 必需，RF-01 原条目/补充 | 旧/新各 1 场 | 原语义复验，归 RF-03-A08 |
| `RF01-REF-007-LIMIT` | 必需，RF-01 原条目/补充 | 每类输入 1 | 原语义复验，归 RF-03-A08 |
| `RF01-REF-007-SEC` | 必需，RF-01 原条目/补充 | 每类输入 1 | RF03-RESULT |
| `RF01-APP-SAMPLE-BOUND` | 必需，RF-01 原条目/补充 | 每类数据或对照 1 | 原语义复验，归 RF-03-A08 |
| `RF01-APP-DEADLINE` | 必需，RF-01 原条目/补充 | 每个受控输入 1 | RF03-LIFECYCLE |
| `RF01-FW-R01` | 必需，RF-01 原条目/补充 | 1 场 2 Run | 原语义复验，归 RF-03-A08 |
| `RF01-FW-R02-R03` | 必需，RF-01 原条目/补充 | 每原入口 1，SDK-B 不重计 | 原语义复验，归 RF-03-A08 |
| `RF01-FW-R04` | 必需，RF-01 原条目/补充 | 各 1，原十类 | RF03-RENDERERS |
| `RF01-FW-R05-001` | 必需，RF-01 原条目/补充 | 原 Edge 入口 1 | RF03-RICH-ORDER |
| `RF01-FW-R05-DRILL` | 必需，RF-01 原条目/补充 | 不另重复 | 原语义复验，归 RF-03-A08 |
| `RF01-FW-R06-R08` | 必需，RF-01 原条目/补充 | 原三场 + 原 Host 套件 1 次，不重复计场 | 原语义复验，归 RF-03-A08 |
| `RF01-FW-R09-003` | 必需，RF-01 原条目/补充 | 每个原场景 1 | 原语义复验，归 RF-03-A08 |
| `RF01-FW-R10` | 必需，RF-01 原条目/补充 | 每原用例 1 | 原语义复验，归 RF-03-A08 |
| `RF01-FW-004` | 必需，RF-01 原条目/补充 | 各原用例 1 | RF03-RICH-ORDER |
| `RF01-FW-002` | 必需，RF-01 原条目/补充 | 1 套 | 原语义复验，归 RF-03-A08 |
| `RF01-SUPP-A-B-A` | 必需，RF-01 原条目/补充 | 每独立子输入一次对照；与表内原场共享证据，维持冻结次数。 | RF03-APP-SELECTION |
| `RF01-SUPP-SELECTION-ASYNC` | 必需，RF-01 原条目/补充 | 每独立子输入一次对照；与表内原场共享证据，维持冻结次数。 | RF03-LIFECYCLE |
| `RF01-SUPP-VISIBLE-FACTS` | 必需，RF-01 原条目/补充 | 每独立子输入一次对照；与表内原场共享证据，维持冻结次数。 | RF03-APP-SELECTION |
| `RF01-SUPP-VIEW-DIRECT` | 必需，RF-01 原条目/补充 | 每独立子输入一次对照；与表内原场共享证据，维持冻结次数。 | RF03-RESULT |
| `RF01-SUPP-FIXED-REF` | 必需，RF-01 原条目/补充 | 每独立子输入一次对照；与表内原场共享证据，维持冻结次数。 | RF03-DRILL |
| `OPTIONAL-EDIT` | conditional | 声明支持时 1 场。 | RF03-HITL-UI |
| `RF-02-A01` | required | 按每个具名明细的冻结次数；同次执行只计一次。 | 原语义复验，归 RF-03-A08 |
| `RF-02-A02` | required | 按每个具名明细的冻结次数；同次执行只计一次。 | 原语义复验，归 RF-03-A08 |
| `RF-02-A03` | required | 按每个具名明细的冻结次数；同次执行只计一次。 | 原语义复验，归 RF-03-A08 |
| `RF-02-A04` | required | 按每个具名明细的冻结次数；同次执行只计一次。 | 原语义复验，归 RF-03-A08 |
| `RF-02-A05` | required | 按每个具名明细的冻结次数；同次执行只计一次。 | 原语义复验，归 RF-03-A08 |
| `RF-02-A06` | required | 按每个具名明细的冻结次数；同次执行只计一次。 | 原语义复验，归 RF-03-A08 |
| `RF-02-A07` | required | 按每个具名明细的冻结次数；同次执行只计一次。 | 原语义复验，归 RF-03-A08 |
| `RF-02-A08` | required | 按每个具名明细的冻结次数；同次执行只计一次。 | 原语义复验，归 RF-03-A08 |
| `COMMON-SCOPE` | required | 每个指定输入/分支 1 次 | RF03-GOVERN |
| `SCHEMA-OFFICIAL` | required | 每个指定输入/分支 1 次 | RF03-STATE-MEDIA |
| `PATH-NATIVE-AGENT` | required | 每个指定输入/分支 1 次 | 原语义复验，归 RF-03-A08 |
| `PATH-CLARIFICATION` | required | 按 RF-01 原次数执行；在同次捕获检查协议，无新增真实会话。 | 原语义复验，归 RF-03-A08 |
| `PATH-CONTROLLED-FOLLOWUP` | required | 原 3 场及每个原确定性子场景 1 次，无新增模型会话。 | 原语义复验，归 RF-03-A08 |
| `OBS-SERVLET` | observation | 可选 1 次 | 原语义复验，归 RF-03-A08 |
| `DEFER-LATER` | deferred | 未来阶段另定 | 原语义复验，归 RF-03-A08 |

## 证据与测试接口迁移

表中标注“计划”的是实施候选入口，当前只登记设计。P01～P11、R01～R12、RF-01 场次及原判定条件取自冻结矩阵。只允许在同一次实际执行覆盖两项完整断言时复用证据。SDK 原八问、官方独立烟雾及原三场资金流的次数从各自条目读取，不能以共享提问替代要求独立采集的 POST、SSE、DOM 或对账。任何旧测试入口迁移、新默认线名及新资源保护须随实施方案批准；下表没有强制项豁免。

| 原 checkId 与原测试入口 | 原断言 | 计划入口、等价断言及正负对照 | 执行次数与实际证据 | 用户批准 |
| --- | --- | --- | --- | --- |
| P01、REPLAY-BASELINE、RF03-TRANSPORT。packages/agent-ui/test/stream.test.ts 的跨块、CRLF、注释、多行及 id；tests/ag-ui-interop/verify.mjs 的同体、并发和过期重放 | 合法事件完整有序，游标传递，旧限额拒绝异常 | 迁移同 stream.test.ts 至官方解码 + 窄传输；兼容 streamAgent 的同体、原游标及解码后旧回调顺序见表中新增行。追加 ASCII/补充平面恰好与超一、原超限反例、跨块 UTF-8/CRLF、尾部未结束、错误 MIME、失败体及 reader 清理。verify.mjs 继续独立验证原同体后缀、跨主体、过期和并发 | 原 P01 官方与旧端各 1 次；原重放每类 1 次及并发 1 组；传输新参数各 1 次。保存请求指纹、headers、原始响应字节、id/官方事件顺序、reader cancel、锁释放及 429/错误码 | 是 |
| P01、P08、RF03-TRANSPORT。stream.test.ts 的未知类型与非法 JSON 负例 | 原未知标准类型不影响界面，畸形 JSON 被拒 | 同 stream.test.ts 以官方 decoder/validator 的批准能力策略观察实际输入，合法标准事件与未知 CUSTOM 无业务副作用；主 HttpAgent 仍用官方识别处理未知标准类型；兼容 streamAgent 只在解码后检查基本形状与旧 19 类。未知与非法帧 id 保留，畸形 JSON 不产生成功终态且主动清理 | 每原输入 1 次；保存未改写线字节、官方诊断/状态和 DOM 无污染 | 是 |
| P04、P05、P08、RF03-AUTHORITY、RF03-STATE-MEDIA。旧 core reducer 主链的文本、工具、State、终态逻辑及 verify.mjs 原原生断言 | 真消息/工具 ID、工具分片关联、安全摘要、Snapshot、合法 Delta 的标准状态 | 计划 packages/agent-ui/test/use-agent.test.ts，保留实际多 assistant、交错工具及 Snapshot；同样输入由官方状态更新，尝试写嵌套消息、工具和 State 无污染。非法角色、不支持媒体降级继续由原 verify.mjs 及其服务器验证；Delta 保持合成和实际能力声明分别取证 | 原 P04/P05/P08 次数严格沿用；另外同一次运行完成四类写入及合法更新。保存官方回调、只读 Vue 快照及实际 SSE | 是 |
| RF-03-A07/RF03-PUBLIC-API，旧包 src/index.ts、core/useConversation.ts 和 tests 对 streamAgent 的引用 | 公共导出可接入；独立 SDK 脱离示例 App；已有 Result/错误导出及游标能力 | 计划 packages/agent-ui/test/public-api.test.ts 编译真实包公共出口并运行最小 Vue 宿主；兼容 streamAgent 仍传入原信号、凭证、id；旧 useConversation 若留仅原官方宿主委托。单例配置不得重新绑定已挂载实例；禁用从 App.vue 深导入内部 reducer | 每公共入口 1 次；包 exports diff、tsc、真实 Vue mount 与兼容调用结果 | 是，兼容期限单列 |
| R01、RF01-FW-R01、RF03-HISTORY。独立 verify.mjs 同安全域/跨域记忆，旧 App 会话 | 一场两 Run，历史记忆只计一次，不串越权主体 | verify.mjs 和计划 use-agent.test.ts/真实浏览器业务采集；POST 仅本轮 user，后端模型观察每段标识恰一次，跨主体同 ID 与换代旧回调拒绝；同时验证一次性 App、下钻、无 user 的恢复字段 | R01 两 Run 一场，跨主体对照原次数；实际 POST、模型入参计数、官方状态和 DOM | 是 |
| R02、R03、RF01-SDK-B、RF01-FW-R02-R03、MODEL-SMOKE。packages/agent-ui/test/runtime-e2e.test.ts 和 tests/ag-ui-interop/smoke.mjs | 真统计、ui_render、真实授权 Chart/Result、Profile 1.0、跨主体 Result 403；独立 Client 真实模型场 | 原入口迁移至独立官方公共 API；默认生产线仅新 create，原旧名为零，Chart/Result 数据和工具/终态不动；消费者旧别名兼容用独立参数化夹具；适配层产物与原 Schema 一致 | B 一次；原业务入口和 RF-02 官方烟雾照冻结独立执行/证据复用规则；保留实际模型/MCP、HTTP、Schema、线次序、Result 403 | 是 |
| RF01-SDK-15.1～15.6、R03/R04、RF01-FW-R04。packages/agent-ui/test/phase-two-live.test.ts | 六个现行问句的工具、Profile 1.1、各 Renderer/数据数量、已注册业务视图与无校验错误 | 同问句同数量，原 onEvent/reducer 替为官方 HttpAgent/富投影；默认新线名及匹配的原实际授权数据，旧别名只在兼容夹具。十类 Renderer 继续独立真实 DOM，空结果、403/404/410、非法 view 也仍验证 | 六问各 1 次；十类各 1 次；上传原始线、实际 Result、DOM 或真实浏览器截图，不以组件存在代替运行 | 是 |
| RF01-SDK-15.7、RF01-FW-R05-001、R05、P09。phase-two-live.test.ts、原 candidate-surface-browser Edge 入口 | create→ui_update→独一 update，原 Surface ID、新引用、revision 2、实际 Tree 数据/节点 | 原 SDK 与 Edge 入口迁移；线仅新 create/update 各一次、旧名为零，原顺序、相同 ID、新引用、revision 和实际节点。业务视图保持单卡，旧/重复/越 Run update 不改本卡 | 原 SDK 1 次、原 Edge 1 次；P09 每类及三种顺序各 1 次，保存 raw SSE、Result、官方消息/工具及 DOM 序列 | 是 |
| RF01-ACT-A/D/H/S/M/COMPAT、RF01-FI-01～12、PATH-CLARIFICATION。activity-clarification-live.test.ts、原 fault-injection-results 同入口及原活动 Edge 场 | 要求明确日期，澄清没有工具和 Surface；旧 FI-10/11 复现，新候选违规实际转发为零；补参/授权合法继续 | 原入口加双线名零 create，并对归一业务 create、适用真实 DOM/组件状态及 MCP 转发分别断言零，保留原无工具、澄清文本/因果和终态判定。注入两种错误创建各一次、单独模拟违规转发/DOM 展示证明断言会失败；合法补参后实际工具、Surface 及适用 DOM 正向通过 | A/D 各原 3 场及 H/S/COMPAT 原输入次数、多轮 M 一场两 Run；FI 按原矩阵，FI-10 旧/新各 1 场三 Run，FI-11 旧/新各 1，FI-02/03/04 原同场；负对照只用合成。保存按 scope/run 归属的 MCP 账本、raw SSE、归一日志和适用 DOM | 是 |
| RF01-ACT-B/C/DOWN、RF01-FW-R05-DRILL、RF01-SUPP-FIXED-REF、RF01-REF-007-ORIG、R05/R09。原 Edge 下钻、固定引用 Timeline 及空/异常夹具 | 真实统计及原固定引用，合法下钻，空条件及权限界限 | 同实际场保持端点、固定引用、图表点击进入一个新同线程运行、实际 State/官方消息和合法的新 create；旧权限、失效引用、跨 Run 事件均无非法转发和展示。不得跳过旧坏候选对比 | B 1 Edge 且 SDK-B 另 1；C 1；DOWN 1 与 R05 可共用；固定引用走原次数与旧/新记录；实际 POST、MCP、ResultStore、SSE、Timeline DOM | 是 |
| RF01-FW-004、RF01-FW-R05-001、P09、RF03-RICH-ORDER/CUSTOM。packages/agent-ui/test/phase-two.test.ts 与 tests/mcp-apps/surface-order.spec.ts | 旧 Surface 前置/后置均保留，合法更新校验引用，空/非法/跨 Run 不改状态，取消不误报成功 | 迁移现有顺序及验证夹具经官方回调、实际 Vue，覆盖两 assistant、有/无可证关联 ID，文字→Surface→文字→第二 Surface→App。缺失归属用同 Run 独立业务节点，跨 Run/线程拒绝；双别名和重复/过期按同业务键去重，取消照旧真实终态 | 原正反每输入 1 次，原 P09 和浏览器次数保持；保留线到达下标、关联 ID、单卡 DOM、Result revision 以及官方快照 | 是 |
| RF01-APP-Q01/Q07～Q12、RF01-FW-R06-R08、R06～R08、R10、PATH-CONTROLLED-FOLLOWUP。tests/mcp-apps/{live,sandbox}.spec.ts、packages/agent-ui/test/mcp-apps.test.ts、原账本/回执夹具 | App 仅创建一次，普通筛选、展开、分页为直接 MCP，继续时有一个新 Run，A→B→A/迟到/过期及 Q10～Q12 事实对账 | live.spec.ts 断言新 create 一次且旧名零条，App descriptor/资源 hash/白名单/DOM 保持；合成兼容和伪造拒绝用原 sandbox/unit；Q10～Q12 原样保留九条可见回复、实际模型贡献、币种/账号/样本/无越权。官方主链由下一节具名场覆盖 | 原三场每问 1 次、九条对账、Host 原 1 套。保留网络、官方诊断、原生/SSE、MCP 调用及独立业务账本 | 是 |
| RF01-SUPP-A-B-A、RF01-SUPP-SELECTION-ASYNC、R08、RF03-APP-SELECTION/RESULT/LIFECYCLE。原 selection-browser 与 supplemental probes | 旧回执 invalid、重选有效、乱序隔离，Result 延迟不写回，普通请求不增 Run | 原入口复用实际授权夹具，新增一个双宿主并发参数化子断言。相同 threadId，不同身份，A 后 B，两端实际 Result/App 请求；撤 A，B 正常，A 迟到事件/回执/结果不跨宿主，同名 App 回执不能串用 | 原每独立输入一次，双宿主一组，无新增真实模型。请求头、credentials、请求归属/DOM 与回执代次 | 是 |
| P06、P07、R11、R12、RF03-HITL-UI/RUN-UI。verify.mjs、原路线 B 编辑拒绝与取消实际 HTTP，旧 surface-order.spec.ts | 严格服务端终态，双审批完整集合、一次消费、五种编辑拒绝与零副作用 | 原独立接口继续；浏览器走公开 useAgent，不得自行补未选择审批。测试正确 Snapshot、省略继承、错误非空 State 和同父再恢复；取消必须关联真实线终态，截断不显示成功。重复停止、卸载、迟到清理保留 | P06/P07/R11/R12 原各分支、竞赛原次数；新增恢复检查点子参数一次，无新增真实模型。保存 HTTP、原生副作用计数、Schema、官方终态和 DOM | 是 |
| COMMON-SCOPE、SCHEMA-OFFICIAL、CLIENT-OFFICIAL、RF-03-A08；原门禁、tests/ag-ui-interop/verify.mjs、原冻结报告 | 不弱化正式冻结字段和独立官方互操作；治理例外仅限原候选 | 原独立官方 Client、Ajv 与实际后端路径继续；保留 RF-02 两处字节例外适用范围和 RF-02-002 五项拒绝，OPTIONAL-EDIT 沿条件判断。正式浏览器走下一节并独立归档，不能替代官方场 | 原各实际次数；原协议、哈希、差异退出码及每次测试来源 | 是，任何例外须另批 |
| P09／RF-02-A06、R05、PATH-NATIVE-AGENT。RF-02 验收原 verify-custom-http.mjs、independent-wire-and-business-audit.mjs | 原 HTTP 分类解析 Tree create/update、revision、App 单创建并且不误发普通 Surface | 原件保留，候选运行副本只替换检查的线名和归一入口。新名精确计数且旧名为零，App 路径的两个 Surface create 名都须零、原 view 和实际 Graph 事实不变；真实通道仍用官方 schema/HTTP | 原 P09 每类 1 次，原场按原规则复用，记录原副本/迁移版 SHA、原始 HTTP/SSE 与业务校验 | 是 |
| RF01-ACT-A/B/C/D/H/S/M/COMPAT、RF01-FI-01～12、RF01-REF-007-ORIG、RF01-APP-Q01、RF01-FW-R04/R05-001。RF-02 验收 deterministic/{fault-injection,activity-browser,activity-compatibility,audit-activity-sdk,capture-real-sse,multi-turn,browser-renderers,surface-update-browser,replay-browser-fixtures}.mjs 及相同归档入口的候选运行副本 | 旧前缀或等值线名用于断言零非法 Rich、实际模型/工具次数、固定引用、更新及浏览器状态 | 候选副本对现行 raw canonical 和旧别名成对验证，旧坏 SHA 用原副本。无业务展示的断言对两个命名集都覆盖原禁止的 create／update，不只统计创建。原捕获脚本记录未改写 SSE，业务计数使用归一；Renderer/历史回放夹具分别记录数据和 DOM，不归一原始证据 | 逐项沿用前述原次数，分开归档旧坏 SHA 与当前候选 raw、MCP 账本、实际 DOM 和独立对照。路径无变的脚本保留原入口 | 是 |
| P01、P08、REPLAY-BASELINE、RF03-TRANSPORT／PUBLIC-API。RF-02 streamAgent、AgUiSseParser 与第二次审查原夹具 | 旧入口每帧先报第一个可用 id；FUTURE_EVENT 保留游标但无事件，null 拒绝，畸形 JSON 抛原错误。原后端可回放缺 RUN_STARTED 的同体后缀 | 候选用官方无状态 decoder，后置检查限原 19 类，STEP_STARTED 仍由主官方路径正常消费。旧新逐帧对照未知、结构非法、畸形及空 data 的游标。原打开坏流无额外 Abort，保留原 SyntaxError、停止后续读取、取消恰一次、锁释放且不成功；另查 cancel 拒绝、重复清理和并发独立读取 | 原场次与每参数一次规则不变。保留旧新原请求及 Header、原始帧、回调时间序列、首错对象、pull/cancel/locked 及真实 REPLAY-BASELINE 证据 | 是 |

### 正式真实浏览器贯通场

现有检查 **RF03-APP-SANDBOX / RF03-RICH-ORDER / RF03-CUSTOM** 的共同正式入口指定为 **RF01-APP-Q01 → RF01-APP-Q10**（原 tests/mcp-apps/live.spec.ts 在第一场冻结资金流中的同次执行，三场总数与其他问题均保持）。Q01 由正式候选首页真实 Vue 打开 App，Q10 由同页面真实沙箱触发继续分析。Playwright 只监听、不 route/fulfill、不替换 Agent fetch、SSE 或 DOM；代理仅旁路保存实际请求和 SSE 字节。保留原 Q01/Q07～Q12 对账，绑定每个真实 POST 的 trace/runId、服务端 HTTP/SSE、候选源码/构建产物中的官方入口、正式 Vue 显示与官方订阅的同 Run 消息/State/终态只读观测；测试诊断只读，不能影响权威状态。收集 App canonical create 恰一次且旧名为零、授权跟随 POST 四个字段、实际 MCP 调用次数和 Vue 富节点相对文本的原始序号，用同 Run 截图与可查询 DOM 作证。若该次原流只含 App 及文本，第二组件、Surface 前置和同 Surface 更新仍由既有 RF01-FW-R05-001 正式确定性 Edge/真实后端场与 RF03-RICH-ORDER 原序列覆盖，不要求真实模型改变原回答或加场。两个 assistant 与无归属 ID 的故障对照仍由原 P09 和顺序夹具提供。

证据分层沿用静态/构建、合成 SSE/浏览器、确定性真实 Agent/MCP 和授权真实模型/浏览器；本轮隔离结果用于验证修订设计，正式候选按原清单重新实际执行。完整模型、请求和业务账本仅存受控本地目录。
