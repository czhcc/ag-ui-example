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
| `mcp-apps/`、`McpAppPart`、`fund-flow-app`、`mcp-app-sandbox` | 承载官方 App Bridge、资源身份与双层 origin，直接工具、选择修订和一次性 followup | 保留协议、沙箱、业务和组件。将 busy/selection/followup 路由到当前 `useAgent` 作用域，配置按宿主实例或会话注入。 |
| `frontend/src/App.vue`、`chat/RunLogPanel.vue` | App 内另建完整 `messages` 和 reducer 状态、占位 assistant、fetch/终态、选择表和 sessionStorage；日志做展示与投影 | App 只接公开接口、用户输入和滚动/复制等视图行为。审批面板来自 `pendingInterrupts`。日志只显示有界结构化摘要，移除业务状态和重复发送逻辑。 |
| 测试与产物 | SDK Node 测试常深层导入旧 Parser/reducer；模拟浏览器、真实 MCP/模型、官方独立互操作入口各自存在 | 保留独立验收入口和原强制断言，迁移旧接口绑定。允许 TS-only 子入口或适当浏览器测试宿主，禁止为 Node 深层测试保留第二套标准 Client。 |

建议目录使用 `client/`、`composables/` 与富交互模块，保留现有组件、renderer 和 App 目录，按依赖边界移动需要修改的文件。无需为目录名称动无关代码。当前测得 36 个前端生产文件、3,131 行、133,682 字节；SDK 25 个、2,345 行、96,850 字节。关键文件 `stream.ts` 183 行、`types.ts` 247 行、`reducer.ts` 572 行、`useConversation.ts` 64 行、`registry.ts` 60 行、`App.vue` 324 行、`RunLogPanel.vue` 135 行。一个完整自研 Parser、一个完整标准 Reducer 实现，两处可能实例化该标准状态（App 与 composable），实际 App 另维护显示消息数组。基线 Vite JS 为 2,526,286 B，gzip 754,767 B，CSS 为 15,673 B，gzip 4,201 B。尺寸按同配置记录，实验 bundle 不作为正式候选产物。[基准原记录](local-evidence/preflight-audit.json)

## 2. 唯一官方状态源与公开入口

每个有效用户会话一只 `HttpAgent`。身份、线程和代次由宿主可信配置决定。同一线程一次只接受一个本地意图。Vue 用已验证的 `subscribe()` 连接 `onMessagesChanged`、`onStateChanged` 以及受官方解释的运行回调，使用浅响应式只读视图。每次回调按代次验证 agent、thread 和当前 run，旧回调无权修改现有展示。UI 的成败由当期官方终态解释和连接状态得出。Promise 成功收束但缺失终态时显示连接断开，属于传输诊断。

| 状态 | 权威及呈现 |
| --- | --- |
| Message | `agent.messages` 及官方消息通知。只读引用或浅拆分投影，用户消息用 `addMessage()` 保留唯一 ID，无占位标准 assistant。 |
| Tool Call/Result | 官方消息中的 `toolCalls`、tool role 及官方回调。面板按同 Run 的 callId 显示安全摘要、类型及引用；避免打印工具原参数/结果或再做独立标准调用状态。 |
| State | `agent.state` / `onStateChanged`，不自研应用 patch。按可信服务端共享状态展示，排除当权限依据；RF-02 生产只声明 Snapshot，合成 Delta 独立测试。 |
| Run/HITL | `agent.isRunning`、官方初始化/结束/失败回调与 `pendingInterrupts`。Vue 保存操作手柄、捕获的原 Run 名义与连接诊断，只反映当前运行。 |
| 富展示 | 由当前会话独立保存受限顺序索引、Surface/App 对象、组件数据引用、展示偏好与脱敏诊断。它不写入官方 messages/State 或驱动再次执行工具。 |

拟定 `useAgent(options)` 暴露 `send`、`cancel`、`resume`、`drillDown`、`switchThread`、`dispose` 以及只读 `messages`、`running`、`state`、`error`、`richMessages`、`surfaces`、`apps` 和审批视图。签名在 RF-03A 按实际 `HttpAgentConfig`、`AgentSubscriber`、Core `Message` 和 `ResumeEntry` 编译后锁定。保留已公开的 Registry、Renderer 和组件/Result 扩展；梳理现有 `exports` 与 `src/index.ts` 对照消费者。若 `useConversation`/`streamAgent` 有兼容期限，使用同一官方适配器委托，兼容回调不得恢复旧 Parser 或双写状态。旧 reducer/Parser 的移出与迁移指南须纳入批准。`App.vue` 只保留示例布置和已批准的开发身份选项。

## 3. 发送、历史与传输

默认官方 `prepareRunAgentInput()` 会从 `agent.messages` 生成全历史；实测官方准备的第二轮有三条，而只上送当前 user 后，AgentScope 同一线程仍从可信记忆给出 `same scope`。推荐使用单一公开 `HttpAgentConfig.fetch` 边界，保留官方构造、校验及解码。按运行意图和确切 `messageId` 从官方请求只允许一个新的 `user` 消息。正常发送、合法图表下钻及已授权跟随分析都建立新 Run，恢复发送完整 `resume` 和空消息，避免再追加 user。官方请求参数类型和实测默认体都缺少 `parentRunId`，在该边界由受控运行意图补入验证过的父标识，避免把它伪装成业务 props。后端继续验证父链、主体、状态、输入大小和 App 授权。前端拒绝重复点击和记忆 ID 稳定性；不得通过清空官方历史来缩短请求。

有条件保留原 `Last-Event-ID` 入口。官方 SSE 忽略 `id`；若还需公开 `onEventId`，仅在同 fetch 字节边界为已限长的 `id` 行读元数据，保持原指纹/当前作用域且将 id 通知绑定到同一请求。可内部继续独立直接重放验收，正式 Vue 端自动重连、重放会话持久化及跨进程保证由 RF-04 承接。禁止另解 data JSON、事件分派或终态。

官方 1.0.5 SSE 实测裸 Client 对多帧 CRLF 存在合并失败，合成试验的规范化后成功；上游尾部缓冲约 10 Mi 字符且检查时机不能替代旧 1,000,000 字符帧限制。窄传输保护按流式 UTF-8 观察 CR/LF、空行和长度，保持字符及 Unicode 边界，清理 upstream reader；可为非 SSE 响应、HTTP 错误体和累计资源设置经审批的有界策略，默认沿用既有业务安全预算。字节保护只转交有效数据给官方解析；既有最大帧、完整/未完、多个小帧、跨 UTF-8 和 CRLF/CR 分片等列为 RF-03 专项。有 `maxEnforcedEntries` 仍要独立保留帧预算。

生产默认只在内存中维持展示，离开会话解除订阅、取消发起的请求并抑制迟到结果。旧 `sessionStorage` 的 `agent-history:*` 及旧线程键在明确应用命名空间内按迁移策略清理，原内容不能当可信历史、权限或可执行 UI。演示可选显式开关，仅保存本应用无敏感的脱敏展示摘要/标记，建议至多 50 条、32 KiB、30 分钟并提供清除入口，按主体和 schema 版本限域。禁止存登录或工具认证、原始敏感正文、完整业务结果、授权引用、回执或审批载荷。读回的记录只作不可交互展示，新请求基于当前可信线程或新会话，不能回灌 `agent.messages`。范围及预算须获批。

## 4. Rich UI 与 MCP Apps

富序列使用已见官方 `onTextMessageContentEvent` 与 `onCustomEvent` 的接收顺序。针对每个消息仅记录文本段的接收序号、官方消息 ID 和范围，用官方文本投影切片，避免独立拼装完整标准文本。按 (session generation, runId, arrival sequence) 形成序列，text、Surface 更新和 App 在真实位置呈现。事件有合法 `messageId` 时使用；其次使用同 Run 的标准 toolCallId → parentMessageId；兼容没有直接 ID 的 Surface Create 时，只按当前 Run 活跃相邻 assistant 或等待同 Run 第一条的独立富节点。缺失且无安全归属时仍可作为该 Run 业务卡，不能跨 Run 拼成假标准消息。事件早于文本时保持原展示顺序，多 assistant 真实 ID 保留；处理空或乱序、交错工具及业务错误。复用 Profile 1.0/1.1、组件约束、`resultRef` 和 revision 单调检查。重复 create 根据同作用域的对象 ID 去重，合法 update 就地修改同一个卡片，旧/重复/跨作用域 update 丢弃。未知无副作用，不宣称 remove。Result 读取按作用域、当前 dataRef/revision 和 AbortController 验证，403/404/410 与空对象有单独 UI 分支。

本阶段默认线名拟为 `ac.rich-ui.surface.create`、`ac.rich-ui.surface.update`、`ac.mcp-apps.create`。消费层用单个显式别名表归一旧 `ui.surface.create`、`ui.surface.update`、`mcp.app.create`，忽略未知名称。后端最小改动候选为 `AgUiEventStream` CUSTOM 已有过滤、去重和验证以后的一处对外投影。内部发布点和原安全规则沿用，同一次业务动作只发一次，已有 `token_usage` 和诊断语义独立。仅这一后端命名兼容范围纳入专项批准；验收脚本观察 canonical 名并在前端以旧别名完整复验，不削原 payload、事件数、顺序和权限要求。独立官方 `tests/ag-ui-interop` 继续保留，不因 UI 也使用官方包而合并为同一证明。

MCP Apps 保持官方 Bridge、可信 `postMessage` source+origin、跨 origin 双层沙箱、资源 hash、revision、白名单、幂等、过滤/展开/分页/释放。`McpAppPart` 只提交服务端确认后的选择，保留 Graph 快照、选择代次、迟到响应与 A→B→A 授权失效。普通 App 工具直接受控 MCP，禁止额外 Agent Run。跟随分析用有效一次性 `appFollowupRef`、服务器返回的 `threadId`、`parentRunId` 和仍匹配的 `appSelectionReceipt`，仅在该 SDK 会话发新官方 Run；后续无一次性引用的继续对话仍按业务允许的当前回执执行。仅此客户端输入不构成可信业务授权。已用精确受验 Agent/MCP JAR 和确定性模型验证 App 创建、选择、授权 followup，以及输出账户样本和同 Run Tree 更新。最终三场真实资金流与 9 条可见回答须重新按冻结规则执行。

## 5. 取消、审批与安全

- 显式停止先向受权 `DELETE /api/agent/threads/{threadId}/runs/{runId}` 发一次请求并阻止同 Run 重复动作。HTTP 202 只表示接受；保持订阅读取实际 `outcome=cancelled` 或验收所需的线级确认。若已经自然结束按实际终态，404/断网/等待超时无成功推断。AbortController/`abortRun()` 用于释放本地流；实验中它触发 SDK 本地 `RUN_ERROR(code=abort)`，另行同体回放观察后端 `cancelled`。两种证据分开，不产生取消成功假象。SDK promise 在截断流可收束并无终态，挂接是否收到真实终态的防护，网络断开、异常、超时、审批中断、完成分别展示。
- HITL UI 读取官方 `pendingInterrupts` 和 RF-02 实际公布的 Schema/capability。普通批准、拒绝、放弃覆盖完整中断集合，保留原父 Run ID，使用官方 `buildResumeArray`（其未回答项默认语义依实际能力和明确用户动作；不可无提示消失选择）。权限 Schema `approved`/有界 `reason`，明确禁止 `editedArgs`；独立 API 继续五项安全负例。双请求竞赛、过期、错误主体、缺失/额外/重复集合、重放和副作用必须实际证明。合法拒绝/放弃只影响允许的审批，客户端不能修改服务器授权策略。
- 传输仅使用受信任同源／显式配置目的地、凭证策略及服务端认证；开发 headers 不视作生产身份。输入对不可信角色、上下文、伪造权限及工具返回保持 RF-02。展示错误映射为有界必要字段；可用 Result 仍经作用域授权请求，运行日志保留安全摘要，不转储工具参数、原结果或错误原始正文。卸载、切换身份、路由切换及时取消前端订阅、网络读取、Result/App 并清掉临时引用和选择回执。

## 6. 三个实施批次与退出条件

| 批次 | 实施范围 | 禁止事项 | 内部自测与退出条件 | 失败处理 |
| --- | --- | --- | --- | --- |
| RF-03A | 使用锁定 Client/Core，确认类型、作用域、历史、Vue、CUSTOM、取消、审批、传输配接及依赖锁变更 | 调整协议或 AgentScope 版本，降低历史场次 | 类型通过并实测 HTTP 和 Vue；已定位证据、明确旧安全预算、确定测试迁移 | 保存最小复现，若需超出窄传输/版本范围独立审批 |
| RF-03B | 官方状态唯一、迁移富展示和 App、简化示例，按批准改 CUSTOM 单处线出口 | 第二个标准 reducer/Parser、业务数据/权限调整、扩大后端或工作流 | 核对源码、真实 Client、合成顺序/负例、正常 Rich/MCP 和生命周期，各单元类型构建通过 | 分层留证；隔离回滚本批次修改，重做原断言，有范围缺口则阻塞 |
| RF-03C | 精确候选全量构建、官方互操作、浏览器及各累计验证 | 借历史 PASS、合成或减场代替真实端到端 | 草案批准冻结后，A01～A08 和全部适用原项完成，证据、哈希及实际命令可复现 | 逐项 FAIL/BLOCKED 并保留原真实结果，修复与独立验收仍按原治理 |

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

待用户批准：1. 锁定 Client/Core、Zod 及传输接入方式。2. SDK/示例/测试修改范围、旧 Parser/reducer/type/public exports 迁移及兼容期限。3. 唯一官方状态源与同线程 outbound 过滤。4. 新 CUSTOM 默认命名和 `AgUiEventStream` 最小改动，及旧名称断言的等价迁移。5. `useAgent` 公共接口、浏览器默认关闭保存及演示选项。6. 草案累计清单及原断言的入口迁移。无已证实的关键依赖升级需求和强制标准豁免请求。任何新发现超出这些边界的依赖、协议、强制要求或业务范围变化另请批准。
