# RF-03 前端 Vue SDK 标准化实施方案草案

代码基线及 `previousGateSha` 为 `b4bd2f57c01e049d8666e58c3fa24093caf631a8`。RF-03 准备工作仅验证设计，正式范围、依赖及具名清单待审查和批准。[预检](preflight.md) · [冻结前清单草案](check-manifest-draft.json) · [累计要求](cumulative-regression.md)

## 1. 现状与迁移范围

| 位置 | 当前责任 | 方案 |
| --- | --- | --- |
| `core/stream.ts` | `AgUiSseParser` 处理分片、换行、JSON/白名单、1,000,000 字符帧保护及 SSE id；`streamAgent` 组包、fetch 与回调；`fetchResult` 读取业务对象 | 移除主链自研 Parser/Client，保留业务 Result 请求、错误及授权上下文。窄 fetch 边界处理必要的输入投影、凭证和响应限额。 |
| `core/types.ts` | 10 个本地导出声明复制标准请求、消息、事件、State patch 或审批字段，另有混合运行/展示模型 | 标准类型直接取 Core/Client，保留 UI 组件、Profile、Result、诊断和 App 业务类型。需兼容的名称重导出官方类型，避免另定义协议 union。 |
| `core/reducer.ts` | 自研标准消息、工具、运行、State Delta 与诊断同 `reduceCustom`、Surface 校验共处 | 移除完整标准 reducer 和自研 patch；提取现有 Surface 校验、revision、业务匹配及诊断投影，保留纯业务测试。 |
| `core/useConversation.ts` | 单独发送、标准 reducer、活动 Run 和会话状态，暂无统一清理及官方订阅 | 新 `useAgent`；旧 API 如确有调用者，迁移为无独立状态的薄委托，标记弃用。旧 parser/reducer 不再作为运行入口。 |
| `core/registry.ts`、`src/index.ts` | Renderer 注册、Result 配置、目前整套导出 | 维持 Registry/扩展和业务出口；集中暴露 composable、只读 view 与公开类型，记录兼容清单。 |
| `RichMessageView`、`UiSurfacePart`、`RunActivityPanel`、`renderers/` | 按 `MessagePart` 渲染、Profile 限制、授权加载/取消、日志和十类 Renderer | 保留公开 UI 与样式行为，消费新的只读轻量投影。Result 只接受当前有效作用域与数据引用，晚到不覆盖。 |
| `mcp-apps/`、`McpAppPart`、`fund-flow-app`、`mcp-app-sandbox` | 承载官方 App Bridge、资源身份与双层 origin，直接工具、选择修订和一次性 followup | 保留协议、沙箱、业务和组件。将 busy/selection/followup 路由到当前 `useAgent` 作用域，配置和业务请求按宿主、当前身份及线程代次注入。 |
| `frontend/src/App.vue`、`chat/RunLogPanel.vue` | App 内另建完整 `messages` 和 reducer 状态、占位 assistant、fetch/终态、选择表和 sessionStorage；日志做展示与投影 | App 只接公开接口、用户输入和滚动/复制等视图行为。审批面板来自 `pendingInterrupts`。日志只显示有界结构化摘要，移除业务状态和重复发送逻辑。 |
| 测试与产物 | SDK Node 测试常深层导入旧 Parser/reducer；模拟浏览器、真实 MCP/模型、官方独立互操作入口各自存在 | 保留独立验收入口和原强制断言，迁移旧接口绑定。允许 TS-only 子入口或适当浏览器测试宿主，禁止为 Node 深层测试保留第二套标准 Client。 |

建议目录使用 `client/`、`composables/` 与富交互模块，保留现有组件、renderer 和 App 目录，按依赖边界移动需要修改的文件。无需为目录名称动无关代码。当前测得 36 个前端生产文件、3,131 行、133,682 字节；SDK 25 个、2,345 行、96,850 字节。关键文件 `stream.ts` 183 行、`types.ts` 247 行、`reducer.ts` 572 行、`useConversation.ts` 64 行、`registry.ts` 60 行、`App.vue` 324 行、`RunLogPanel.vue` 135 行。一个完整自研 Parser、一个完整标准 Reducer 实现，两处可能实例化该标准状态（App 与 composable），实际 App 另维护显示消息数组。基线 Vite JS 为 2,526,286 B，gzip 754,767 B，CSS 为 15,673 B，gzip 4,201 B。尺寸按同配置记录，实验 bundle 不作为正式候选产物。[基准原记录](local-evidence/preflight-audit.json)

## 2. 唯一官方状态源与公开入口

每个 useAgent 宿主、当前身份和会话代次拥有私有 HttpAgent。一条运行意图绑定该宿主、线程、代次及 runId。官方 Client 唯一维护标准 Message、tool call/result、State、审批集合和 Run 生命周期。Vue 连接官方订阅和终态回调；同代次的回调才可更新视图。终态须来自相同 Run 的服务端事件，无终态的 EOF 或本地中止是连接诊断，Promise 收束和 HTTP 202 都不等于成功。

| 状态 | 只读公开投影 |
| --- | --- |
| Message | 从官方 messages 选取 JSON 可序列化的显示字段，复制嵌套对象和数组，再递归冻结；根由 shallowRef 每次替换，经只读 computed 输出。调用 addMessage() 只由私有意图接口执行，无空白标准 assistant 占位。 |
| Tool Call/Result | 从官方 toolCalls、工具消息和回调取同 Run 的 callId、类型和允许的安全摘要。递归冻结且不共享参数或结果对象。标准工具状态由官方 Client 更新。 |
| State | 已授权共享 State 从官方事件获得，深复制及深冻结后发布。服务端 Snapshot 是现行业务依据，合成 Delta 由官方 Client 处理，前端 State 不作授权。 |
| Run/HITL | 由官方 isRunning、真实终态回调、pendingInterrupts 和实际 Schema 派生只读视图；本地只保存动作锁、连接诊断及检查点。 |
| 富展示 | 保存事件到达顺序、展示偏移、经校验的 Surface/App、结果引用及有界诊断。仅用官方文本快照按偏移切片，不回写或回灌官方消息、工具或 State。 |

不向使用者暴露 agent、可 set 的 ref、raw 回调对象或共享可变子对象。投影只留一份当前不可变显示读数，可以按官方通知批量更新。正式复测尝试写消息嵌套对象、工具字段、State 数组及数组元素，须被拒绝或对官方值无影响；同一次测试再验证后续合法 SSE 更新能替换投影。证据绑定 RF03-AUTHORITY。

现有 useAgent 计划入口保留 send、cancel、resume、drillDown、switchThread、dispose 和 messages/running/state/error/richMessages/surfaces/apps、审批视图；确切声明在 RF-03A 编译验证。useConversation 若需兼容只委托同一官方宿主。旧 streamAgent 的公开游标与回调按 §3.2 用官方线事件读取兼容入口实现；不再有旧版标准 reducer。

## 3. 发送、历史与传输

### 3.1 运行意图与出站规则

官方 HttpAgent 负责标准请求准备、当前线程和运行以及订阅。宿主先用受控动作选择意图，再将同一新 user 通过 addMessage() 登记一次，fetch 以意图的 messageId 和 user 角色从官方出站消息中选择恰好一条；父 ID 由 fetch 从已登记且同代次的意图补入，官方 1.0.5 默认请求不会携带传入的 parentRunId。缺失、重复、作用域不符时在网络前失败。正常动作把 tools、context 和 resume 设为数组空值，固定客户端元数据由宿主枚举，仅允许 locale、timeZone、clientName 等安全元数据。活动下钻和 App 的授权数据由可信后端解析，前端不上传事实账本、模型上下文或权限断言。普通请求沿用原页面 state={}，无浏览器展示缓存、旧 Run State、旧授权或任意 context 继承。

| 具名意图 | messages、ID 与作用域 | parentRunId、State、context、forwardedProps、resume | 授权及失败 / 取消 |
| --- | --- | --- | --- |
| SEND 普通首问 | 当前表单生成一个 user messageId，宿主生成唯一 runId，使用当前 threadId | 不带父 Run；state={}；context=[]；仅宿主非授权元数据；resume=[] | 身份由服务端认证；失效或不唯一的当前消息不发 POST。发出后不自动重试，不回灌展示历史。 |
| CONTINUE 连续多轮 | 同线程新 runId，只发送现次真实 user；保留此前官方显示消息，不将其再发送 | 不带父 Run；state={}；context=[]；同上；当前线程恰好一个候选 App 选择、无其他待确认或歧义，且回执已确认并仍匹配当前 App/选择代次时，可附 appSelectionReceipt；无一次性引用；resume=[] | 后端记忆按主体、线程装载，服务端重新验证回执及数据范围。回执无效时不自动尝试旧回执，保持既有澄清路径。 |
| DRILL 图表下钻 | 当期有效 Surface/Result 的下钻控件产生一个 user messageId，当前线程新 runId | 沿用 RF-02 普通请求形状，不设置协议父 Run；state={}；context=[]；普通宿主元数据，不借用 App 回执；resume=[] | 本地核验组件来源 Run、同代次、当前 revision、Result 和所选点。后端沿用原下钻及活动守卫。失效数据不发请求；原 MCP 次数和合法下钻语义保留。 |
| APP_FOLLOWUP App 继续分析 | 同代次已确认 App 的用户提问生成一个 user messageId，使用服务端授予的且与当前宿主相符的 threadId，新建 runId | parentRunId 必须取授权回复且与 App 来源匹配；state={}；context=[]；携带该回复 appFollowupRef，以及同实例、同确认选择的当前 appSelectionReceipt（存在时）；resume=[] | 服务端验证身份、App/Graph 范围、选择代次和一次性引用后注入事实。未同步、错代次、重复使用不发或由服务端拒绝。已发而结果不明时不自动重放一次性引用，重新由明确操作取新授权。 |
| RESUME 审批恢复 | messages=[]，不生成用户消息 ID；同线程新 runId | parentRunId 取当期官方中断事件所属 Run；state 发送当时同 Run 不可变的可信服务端 Snapshot，缺席则省略字段由 RF-02 继承原检查点；context=[]；仅普通宿主元数据；完整 resume 集合 | 依据实际 capabilities/responseSchema 构造 approved/拒绝/明确放弃。遗漏、重复、错父链、错作用域、非法决策和 editedArgs 均应被拒绝。服务端保有原审批账本，错误 State/权限检查在消费与工具执行前失败。处理中断或结果不明时不自动重复消费。 |
| SWITCH 新会话／换会话 | 换代次及私有 HttpAgent，初始化本地展示；切换动作不发 Run，所以无 messages/messageId/runId | 当前显式选择的合法 threadId 或新 ID，其他 Run 字段均不发。后续按 SEND 或 CONTINUE 建立新意图 | 清理旧订阅和操作句柄，取消局部请求，丢弃旧 Result、App 回执及未发意图。已提交的旧 Run 终态不写入当前宿主。 |

当前下钻和 App 来源 Run 的跟踪不是信任客户端授权。服务器继续校验可信主体、threadId/runId 和父链，按相同事实来源校验 App 及审批。选择更改、续发失败、授权过期或会话更换不得自动修复成旧意图。显式停止只发一次既有受权 DELETE，不向新线程转移；维持服务端终态确认和 §5 的本地取消区分。同一请求一旦可能已发出，就不重新计算一次性输入自动重试。

命名意图对应证据见累计映射。两轮保留实际 POST messageId、AgentScope 模型入参每段仅一次、可见消息及状态；下钻和 App 采集实际原生工具/业务转发次数。审批用官方 buildResumeArray 的默认完整性检查，部分决定提示缺项且 POST 为零，放弃须独立明确操作并生成完整 cancelled 集合。实际错误 State 对照须 HTTP 400 INVALID_RESUME、审批未消费、无工具和业务副作用，随后同父正确恢复一次。其他 HTTP 失败也区分本地校验和服务端已处理，应提供安全提示及原运行归属。

### 3.2 SSE 帧、错误体和兼容游标

使用同一窄传输边界，主路径由 HttpAgent 及官方 Client 做标准 JSON 解码、验证和归约。边界不解析成功帧的 data、不构造标准事件、不改写或过滤未知事件。原 AgUiSseParser 按规范化后 JS .length 计数，继承每帧 1,000,000 UTF-16 代码单元。A 字符为 1 UTF-8 字节、1 码点、1 代码单元；😀 为 4 UTF-8 字节、1 码点、2 代码单元，码点数和字节数均不能替代限额。使用流式 TextDecoder 保留跨块 UTF-8 待解字节，LF 原样、CRLF 及孤立 CR 统一 LF，跨块只吞与前一 CR 配对的 LF。归一后的两 LF 帧分隔符不计入帧，帧内单 LF、注释、id 和 data 均计入；尚不能确认的末尾单 LF 额外保留最多 1 代码单元，跨块 CR 仅保留配对状态。该规则把恰好长度的结果与网络分片解耦。禁止缓冲未结束的超限帧，EOF 只交付完整双换行帧，未成帧尾段丢弃，实际 Run 无终态显示截断。每个流只保留一个有界帧及当前读取片段，不 tee 或复制流；按下游需求读取。上游 1.0.5 裸 EOF 会尝试解析尾段，本边界防止半帧被当作完成事件。

失败 HTTP 响应体限额明确为 **16,384 字节**，以 Fetch 实际交付的响应体字节计量，包含分块和解压后交付的数据。该预算足够 RF-02 小型错误包且避免官方 response.text() 全量保留；第一个超限块即取消，不累计、不透传原文。保留 HTTP 状态码，给官方仅本地安全错误码与有限的公开服务端代码（如 INVALID_RESUME、INVALID_LAST_EVENT_ID、RUN_ID_CONFLICT；其他降级为 HTTP_STATUS），禁止透传任意 message、HTML 和完整响应。超限只显示状态及简明安全提示（例如 HTTP 429，错误详情超出显示上限），读取失败同样显示固定分类。成功响应校验 text/event-stream（允许参数）及 body，无效 MIME 主动取消。AbortSignal 全程传至原 fetch 和 reader；保留 Headers、Accept/Content-Type、可信目的地、Cookie 浏览器行为及 credentials。超限、读错、abort 和消费端取消走相同幂等清理，尽可能 cancel 上游且 releaseLock，已结束的 reader 无需取消仍须释放；停止移除监听。限额拒绝本身不能合成服务端终态。

#### 3.2.1 旧 streamAgent 回调与资源归属

主 Vue 路径继续由官方 HttpAgent 处理事件生命周期、完整可识别事件集合及状态。兼容 streamAgent 保留原调用签名、Last-Event-ID 和 onEventId，以官方 runHttpRequest + parseSSEStream 解码同主体、同线程、同 Run、同原不可变请求和服务器指纹的回放后缀，可从没有 RUN_STARTED 的后续帧开始。后置检查只在这个公开入口生效。它无私有标准状态、无标准 Reducer，不合成事件。游标、作用域和过期仍由原服务核验，继续独立执行原重放用例。

| RF-02 旧入口可观察行为 | 修订后保持的规则 |
| --- | --- |
| 有效已知事件 | 官方解码后验证非 null、非数组的对象且 type 为字符串。调用官方 isRecognizedEvent，并将公开回调限定在原 KNOWN_EVENTS 精确 19 个字符串（官方 1.0.5 全部识别），只传原解码值、不校验额外业务字段；例如仅有 type 的 CUSTOM 仍调用。 |
| 未知、空字符串或仅官方新增类型 | 结构合法、未列于原 19 种时忽略事件；例如 FUTURE_EVENT 和官方识别的 STEP_STARTED 都不触发旧入口事件回调。可用游标已经按下条规则通知，后续帧可继续。主 HttpAgent 不应用这张表，保留 STEP 等官方原能力。 |
| 帧游标 | 帧完整且未超限后，取首条 id: 的 trim 结果，只在非空时通知，首条为空时不尝试第二条。每帧游标先于该帧 data 解码、已知事件回调和可能的错误。未知、拒绝、id-only／注释帧保留已通知游标；失败帧之后的游标不报告。尾段未成帧及超限帧不报告。 |
| 空 data 与多行边界 | 先校验原规范化帧限额；仅在旧入口的线适配按旧规则 trimStart 各 data: 值，单条去空后无内容视为无事件，仍保留 id。多条 data: 继续由官方拼接和解码，含多条空行构成的 JSON 失败。兼容规则只处理字段空白，不判断成功帧 JSON，不修改主链字节。 |
| null、数组、基本值、缺 type 或 type 非字符串 | 解码完成后拒绝，返回旧错误 AG-UI event must be a JSON object with a type。此前已报告该帧 id，不发该事件，不读后续；不能以类型过滤静默处理结构错误。 |
| 畸形 JSON | 官方解码原 SyntaxError 原样向调用方传播；已报告该帧 id，后续游标和事件均不报告，Promise 拒绝。 |

兼容入口对每次请求私有持有传输句柄。外部 AbortSignal 原样传给 fetch，传输保护层管理原响应的 reader、取消、释放和其本次监听。官方 HTTP reader 只读取受保护的响应包装，parseSSEStream 负责 JSON 解码并向兼容订阅报告错误；锁定工件内部先建立源订阅，不能指望其输出订阅解绑传播到上游。保护层按背压逐个交付完整帧，无预取下一帧，同一原始 HTTP 块剩余帧也不得在失败后继续交付。兼容观察者从官方 error、后置校验或用户回调异常同步锁存首个错误，立即调用本次传输停止函数，使包装流错误结束并阻止继续 pull，再等待清理完成、以同一错误拒绝公开 Promise。调用方无须补发 Abort。回调异常经可传播的操作符传递或由保护层捕获。

本次停止函数同步标记停止、共享单个清理 Promise，取消路径只调用一次原上游 reader.cancel()；正常 EOF 仅解锁。无论 cancel 成功还是失败，finally 释放原 reader 锁、移除监听、解除本次引用。只有一个原始错误和终结结果；清理次级异常仅作有界诊断，不覆盖解码 SyntaxError 或结构错误，不发成功回调或成功终态。外部 Abort、网络错误、超限、下游停止和重复清理共享本次停止状态。新的 Run、宿主和主 HttpAgent 不受该兼容策略影响。仍用同一窄层和原 1,000,000／16,384 预算，RF-04 自动重连与持久重放边界不变。

原失败夹具为 data:{"type": 后接完整空行、连接继续打开。候选验收要求不触发外部 Abort，原 SyntaxError 同实例返回，上游取消恰一次、释放锁、无后续读取或回调、Promise 不成功。另测取消拒绝保留原错误、重复停止仍一次取消、同批正常流和另一 Run 不受影响。记录原始字节、游标／事件／错误顺序、pull 和 cancel 次数、locked、终态。对应 RF03-TRANSPORT、RF03-PUBLIC-API，并同 P01/P08 和 REPLAY-BASELINE 保持原次数。

## 4. Rich UI 与 MCP Apps

富序列使用已见官方 `onTextMessageContentEvent` 与 `onCustomEvent` 的接收顺序。针对每个消息仅记录文本段的接收序号、官方消息 ID 和范围，用官方文本投影切片，避免独立拼装完整标准文本。按 (session generation, runId, arrival sequence) 形成序列，text、Surface 更新和 App 在真实位置呈现。事件有合法 `messageId` 时使用；其次使用同 Run 的标准 toolCallId → parentMessageId；兼容没有直接 ID 的 Surface Create 时，只按同 Run 唯一无歧义的活跃 assistant；否则使用该 Run 的独立富节点并保持到达序号。缺失且无安全归属时仍可作为该 Run 业务卡，不能跨 Run 拼成假标准消息。事件早于文本时保持原展示顺序，多 assistant 真实 ID 保留；处理空或乱序、交错工具及业务错误。复用 Profile 1.0/1.1、组件约束、`resultRef` 和 revision 单调检查。重复 create 根据同作用域的对象 ID 去重，合法 update 就地修改同一个卡片，旧/重复/跨作用域 update 丢弃。未知无副作用，不宣称 remove。Result 读取按作用域、当前 dataRef/revision 和 AbortController 验证，403/404/410 与空对象有单独 UI 分支。

本阶段默认线名拟为 `ac.rich-ui.surface.create`、`ac.rich-ui.surface.update`、`ac.mcp-apps.create`。消费层用单个显式别名表归一旧 `ui.surface.create`、`ui.surface.update`、`mcp.app.create`，忽略未知名称。后端最小改动候选为 `AgUiEventStream` CUSTOM 已有过滤、去重和验证以后的一处对外投影。内部发布点和原安全规则沿用，同一次业务动作只发一次，已有 `token_usage` 和诊断语义独立。仅这一后端命名兼容范围纳入专项批准；验收脚本观察 canonical 名并在前端以旧别名完整复验，不削原 payload、事件数、顺序和权限要求。独立官方 `tests/ag-ui-interop` 继续保留，不因 UI 也使用官方包而合并为同一证明。

MCP Apps 保持官方 Bridge、可信 `postMessage` source+origin、跨 origin 双层沙箱、资源 hash、revision、白名单、幂等、过滤/展开/分页/释放。`McpAppPart` 只提交服务端确认后的选择，保留 Graph 快照、选择代次、迟到响应与 A→B→A 授权失效。普通 App 工具直接受控 MCP，禁止额外 Agent Run。跟随分析用有效一次性 `appFollowupRef`、服务器返回的 `threadId`、`parentRunId` 和仍匹配的 `appSelectionReceipt`，仅在该 SDK 会话发新官方 Run；后续无一次性引用的继续对话仍按业务允许的当前回执执行。仅此客户端输入不构成可信业务授权。已用精确受验 Agent/MCP JAR 和确定性模型验证 App 创建、选择、授权 followup，以及输出账户样本和同 Run Tree 更新。最终三场真实资金流与 9 条可见回答须重新按冻结规则执行。

### 4.1 宿主级请求与回执隔离

useAgent 初始化时以只读配置闭包绑定私有 HttpAgent、可信身份 Header 来源、credentials、Result URL/fetch、App URL/fetch 和沙箱 URL/origin。绑定对象经 Vue provide/inject 或组件显式参数下传，各请求发出时取该宿主身份快照及当前代次。禁止后创建的宿主覆盖已挂载实例。McpAppPart 的资源读取、Bridge 工具调用、选择确认、跟随、关闭和 UiSurfacePart 的 Result 加载共用该宿主绑定，单次请求的响应归属不因配置更新而改变。全局 Renderer 注册可只管 Renderer；若必须兼容 configureMcpApps/configure 旧入口，只作为显式单宿主的初始化工厂，挂载即固化实例配置，现有组件不再逐次读取模块级配置。

按宿主、身份、threadId、会话代次、App 实例和服务端 selectionRevision 维护回执、Graph 快照及一次性引用；按当前 Surface、dataRef/revision 和 Run 维护 Result。A→B→A 换选仍要新的服务端确认，撤销旧代次的引用。普通 App 操作只走 App HTTP/MCP。关闭、身份或线程变化、卸载会撤回旧订阅、取消相应请求、清空局部回执或引用；异步返回从闭包核对代次与对象，即使网络不能取消也不得写到新宿主。服务端认证、审批和资产授权仍是最终边界。双宿主用相同外部 threadId、不同 Header 与 App/Result 端点交错，验证请求实际归属，旧宿主销毁后另一宿主可继续工作，且无回执、事件或额外 Run 串用。

## 5. 取消、审批与安全

- 显式停止先向受权 `DELETE /api/agent/threads/{threadId}/runs/{runId}` 发一次请求并阻止同 Run 重复动作。HTTP 202 只表示接受；保持订阅读取实际 `outcome=cancelled` 或验收所需的线级确认。若已经自然结束按实际终态，404/断网/等待超时无成功推断。AbortController/`abortRun()` 用于释放本地流；实验中它触发 SDK 本地 `RUN_ERROR(code=abort)`，另行同体回放观察后端 `cancelled`。两种证据分开，不产生取消成功假象。SDK promise 在截断流可收束并无终态，挂接是否收到真实终态的防护，网络断开、异常、超时、审批中断、完成分别展示。
- HITL UI 读取官方 `pendingInterrupts` 和 RF-02 实际公布的 Schema/capability。普通批准、拒绝、放弃覆盖完整中断集合，保留原父 Run ID，使用官方 `buildResumeArray`（未回答项默认拒绝构造；必须显式选择放弃才构造完整 cancelled 集合）。权限 Schema `approved`/有界 `reason`，明确禁止 `editedArgs`；独立 API 继续五项安全负例。双请求竞赛、过期、错误主体、缺失/额外/重复集合、重放和副作用必须实际证明。合法拒绝/放弃只影响允许的审批，客户端不能修改服务器授权策略。
- 传输仅使用受信任同源／显式配置目的地、凭证策略及服务端认证；开发 headers 不视作生产身份。输入对不可信角色、上下文、伪造权限及工具返回保持 RF-02。展示错误映射为有界必要字段；可用 Result 仍经作用域授权请求，运行日志保留安全摘要，不转储工具参数、原结果或错误原始正文。卸载、切换身份、路由切换及时取消前端订阅、网络读取、Result/App 并清掉临时引用和选择回执。

## 6. 三个实施批次与退出条件

| 批次 | 实施范围 | 禁止事项 | 内部自测与退出条件 | 失败处理 |
| --- | --- | --- | --- | --- |
| RF-03A | 使用锁定 Client/Core，确认类型、作用域、历史、Vue、CUSTOM、取消、审批、传输配接及依赖锁变更 | 调整协议或 AgentScope 版本，降低历史场次 | 类型通过并实测 HTTP 和 Vue；已定位证据、明确旧安全预算、确定测试迁移 | 保存最小复现，若需超出窄传输/版本范围独立审批 |
| RF-03B | 官方状态唯一、迁移富展示和 App、简化示例，按批准改 CUSTOM 单处线出口 | 第二个标准 reducer/Parser、业务数据/权限调整、扩大后端或工作流 | 核对源码、真实 Client、合成顺序/负例、正常 Rich/MCP 和生命周期，各单元类型构建通过 | 分层留证；隔离回滚本批次修改，重做原断言，有范围缺口则阻塞 |
| RF-03C | 精确候选全量构建、官方互操作、浏览器及各累计验证 | 借历史 PASS、合成或减场代替真实端到端 | 草案批准冻结后，A01～A08 和全部适用原项完成，RF01-APP-Q01→Q10 等指定正式浏览器主链取实证，证据、哈希及实际命令可复现 | 逐项 FAIL/BLOCKED 并保留原真实结果，修复与独立验收仍按原治理 |

构建顺序为 `pnpm install --frozen-lockfile`、`mvn clean`、`pnpm build:apps`、`mvn test`、`mvn package`，再执行 SDK unit、前端 typecheck/build、默认及真实 Playwright、独立官方协议和真实模型。最后一次 Maven clean 后重建 App 资源。保留 Java 21、四模块和已锁 AgentScope，Vue3、Tailwind、ECharts、G6、App 沙箱及真实 MCP。

## 7. 原任务逐项承接及审批

| 原任务 / 门禁 | 当前实施入口 |
| --- | --- |
| T01 / A01 | `package.json`/pnpm、官方 1.0.5、peer 及调用链验证。`RF03-DEPS`。 |
| T02 / A01 | `core/stream.ts` 标准链移除、官方类型、保留业务请求和窄传输预算。`RF03-TRANSPORT`。 |
| T03 / A02 | `useConversation`、`reducer` 和 `App.vue` 历史/状态去重、只读 Vue。`RF03-AUTHORITY`、`RF03-HISTORY`。 |
| T04 / A03 | `useAgent`、真实取消、审批、异常/超时、订阅/会话资源。`RF03-RUN-UI`、`RF03-HITL-UI`、`RF03-LIFECYCLE`。 |
| T05 / A04、A05 | Rich 组件十类、Profile、Result、顺序及默认新 CUSTOM。`RF03-RICH-ORDER`、`RF03-RESULT`、`RF03-RENDERERS`、`RF03-CUSTOM`、`RF03-DRILL`。 |
| T06 / A06 | 保留 App Host/Bridge、沙箱、选择授权和跟随业务。`RF03-APP-SANDBOX`、`RF03-APP-SELECTION`。 |
| T07 / A07 | App 示例与公开 exports、开发配置、存储清理及 opt-in。`RF03-PUBLIC-API`、`RF03-STORAGE`。 |
| T08 / A08 | 包、跨端、真实累计和 Git 审批。`RF03-BUILD`、`RF03-GOVERN`、原 101 项。 |

待用户批准事项见定向修订记录，包括 16,384 字节错误体预算、旧游标原签名兼容、具名意图和宿主级绑定、公开接口与弃用期限、默认 CUSTOM 新线名、测试入口及拟冻结清单。无关键依赖升级、强制标准豁免或场次减少请求。[第一次定向修订](design-revision-01.md)
