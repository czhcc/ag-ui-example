# RF-03 协议、依赖和官方 Client 技术验证

RF-03 沿用 RF-02 在 AG-UI 1.0 的锁定目标与承诺。固定规范提交 `96caee88f5e441d4901d626b5d199a3e9de7c667`，正式离线 Schema SHA-256 `4b5c93226838a0e72d88e6c5df20633c686c49fcb75d9be2815c6cbf9e48e71a`。独立验证继续用实际 HTTP/SSE、官方 Client 与 RF-02 的 Ajv 8.17.1。核验 API 使用实际 1.0.5 包的声明、运行工件及 source map 的源文件，在线文档用于交叉理解。[官方 Client 参考](https://docs.ag-ui.com/sdk/js/client/overview) · [官方协议仓库](https://github.com/ag-ui-protocol/ag-ui) · [RF-02 冻结目标](../RF-02/protocol-target.md)

| 依赖 | 实测工件及建议锁定 |
| --- | --- |
| `@ag-ui/client`、`@ag-ui/core` | 两者均 `1.0.5`，发布包 `agui.protocolVersion=1.0`。独立测试在现有 `tests/ag-ui-interop/package-lock.json` 锁定；正式接入预计在 `@ac/agent-ui` 和 pnpm workspace 锁同版本。 |
| `@ag-ui/encoder`、`@ag-ui/proto`、`rxjs` | Client 的实际传递依赖分别 `1.0.5`、`1.0.5`、`7.8.1`。避免第二套版本或替换所选官方入口。 |
| Zod | Client/Core 声明 peer `^3.25.18 \|\| ^4.0.0`，当前独立链 `3.25.76` 实测，可统一锁这个兼容版本。Core 标记 Zod peer 为可选，实际消费时仍保持同一解析链。 |
| 工程其他根 | Java 21、4 Maven 子模块、AgentScope Java 2.0.5、Vue 3 宿主、Tailwind、ECharts、G6 和 `@modelcontextprotocol/ext-apps` 按基线。无已证实的关键版本升级必要性。 |

### 已验证的入口和限制

| 项目 | 1.0.5 实际证据 | 实施边界 |
| --- | --- | --- |
| 初始化与发送 | `new HttpAgent({url,threadId,initialState,initialMessages,headers,fetch})`，`addMessage`，`runAgent`；实际 RF-02 官方 HTTP/SSE 互操作通过 | 用被验证的 `HttpAgentConfig.fetch` 处理凭证、窄请求生命周期和响应边界，维持唯一官方解析。 |
| Vue | `subscribe` → `unsubscribe`，`onMessagesChanged`、`onStateChanged`、`onRunFinishedEvent`、`onRunFinalized`，`isRunning`。TS 5.8 严格编译通过，Node Vue `effectScope` 实测停止后回调不再触发；Edge 合成页面验证 DOM、cookie/header 和卸载剩余订阅为 0 | 不用可跨会话复用的全局可变标准 store，输出只读 projection。 |
| 标准消息、工具 | 新执行捕获两个真正 assistant 标识、alpha/beta 两个官方 `toolCalls` 与两个工具结果，原生参数分片有序，原敏感 canary 未进入官方消息。官方回调、messages 和 State 对比通过 | ToolCall authority 保持官方；run panel 显示业务允许摘要。 |
| 状态和输入 | Native `STATE_SNAPSHOT` 实际回传，非法伪造的 authority 被移除。原套件复现合法文本/媒体降级。合成 `STATE_DELTA` 在 Client 上将 `{count:1}` 改为 `{count:2}` | Candidate 服务仍只声明 Snapshot，Delta 属客户端/合成能力证明，不新增迫使后端宣告。 |
| 历史 | 同 `HttpAgent` 第二轮准备时存在上一 user/assistant 和当前 user 三条。fetch 只发当前 user，后端同线程依可信记忆回答 `same scope`，可见官方消息共四条 | 只处理出站 input 副本，Vue 保留官方消息内容，不将旧缓存塞回。必要的真实业务回归仍须独立。 |
| HITL | `pendingInterrupts` 上两个实际 interrupt；`buildResumeArray` 生成完整集合，普通批准和另一工具拒绝以实际副作用验真，恢复后待审批为 0 且没有新增 user | `RunAgentParameters` 无 `parentRunId`，裸参数实测未上送。由可信的本次操作在 fetch 请求投影补齐；旧服务能力接口返回 `approvalArgumentEditing:false`。 |
| 显式取消、Abort、断开 | `DELETE` 202 后实际接收 `RUN_FINISHED.outcome=cancelled`。仅 `abortRun` 的 Client 回调为本地 `RUN_ERROR(code=abort)`，已受验服务的同体回放可见取消。合成截断仅有 `finalized`，没有成功终态。模型异常真实 `RUN_ERROR` | 终态来源和连接断开分别处理；不以 promise 收束、HTTP 202 或本地 Abort 当作服务端判定。 |
| CUSTOM 和 App | LF/经规范化 CRLF 的夹具中，官方按接收顺序分发前置 Surface、文字、第二组件、后文和 App。实际 MCP 环境收到真实原生旧线名，App 创建一次，确认选择后新 Run 携带 `threadId`、`parentRunId`、`appFollowupRef` 和 `appSelectionReceipt`，收到所选账户范围和按 CNY/USD 的样本说明；同 Run Tree 更新保持 ID、revision 2 和换引用 | 实际用批准的 RF-02 受验 JAR 与确定性模型；属于真实后端/MCP，无真实业务或授权外模型。新线名在本轮只从合成夹具验证，待正式实现及独立验证。 |
| 传输与错误边界 | 上游 SSE 只解释 data、忽略 id，尾部缓冲约 10 Mi 字符。裸 Client 的多帧 CRLF 实测 JSON 合并错误；仅规范化换行并做长度保护后同组流通过。已送完的超大样本被限额拒绝 | 采用窄字节接收保护、旧 1,000,000 字符门槛、可选限量游标旁路和有界错误体。继续覆盖 CR、UTF-8 分割、恰好上限、完整和未完超限、正常多帧及读取取消。生产仅官方读事件 JSON/标准状态。 |

官方 Client 的 TS 声明及 `.mjs.map` 源文件与锁的校验保存在本地。隔离 TS 编译、证据快照和 browser esbuild 产物均未变更正式依赖锁。最小 demo bundle 与正式 Vite 基线单列，RF-03 实施后再用同构建配置对比实际应用产物。[锁和工件版本及哈希](local-evidence/artifact-versions.json) · [实验记录入口](preflight.md#3-隔离实验与仍需验证的事项)

### CUSTOM 兼容和接口契约

| 当前受验线名 | 拟默认输出 | 消费规则 |
| --- | --- | --- |
| `ui.surface.create` | `ac.rich-ui.surface.create` | 输入归一同一 create，Profile 1.0/1.1、对象归属、去重和引用保持。 |
| `ui.surface.update` | `ac.rich-ui.surface.update` | 归一后依作用域与 revision 接受更新，已有对象就地变更。 |
| `mcp.app.create` | `ac.mcp-apps.create` | 上游每动作只输出一种，读取合法 descriptor、线程、原 Run、toolCallId、资源 hash 后绑定。 |

消费兼容两个命名集。拟只改 `AgUiEventStream` 已验证业务 CUSTOM 出口的线名称映射。现行内部工具/账本、Result、App 安全和 `token_usage` 保持原契约。未实现的 remove、编辑审批、Servlet、持久化恢复及生产认证能力仍按原声明与门禁执行。传输升级和 backend 命名均待批准，独立检查按真实帧确保单发、不丢内容和旧名完整兼容。[原验收 RF-03 §6](../ag-ui-refactor-acceptance.md#6-rf-03前端-vue-sdk-标准化验收)
