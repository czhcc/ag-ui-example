# RF-02 协议目标与版本锁定草案

本阶段保留原任务书的 **AG-UI 1.0**。实际准备证据来自固定官方 Schema、真实 2.0.5 源码和 Maven artifact、WebFlux HTTP/SSE 与独立官方 HttpAgent。版本和清单待独立审查及正式批准后冻结。

| 对象 | 建议锁定值与可追溯来源 |
|---|---|
| AG-UI 规范 | `release/2026-11-27`，完整上游提交 `96caee88f5e441d4901d626b5d199a3e9de7c667`。结构以该提交的 `spec/1.0/schema.json` 为准，行为以同提交的 1.0 规范正文为准。现行网页用于交叉核对。 |
| 官方 Schema | SHA-256 `4b5c93226838a0e72d88e6c5df20633c686c49fcb75d9be2815c6cbf9e48e71a`。官方 release ref、Schema 与 npm 元数据保存在隔离证据目录。本次可读取已有固定工件并以原锁离线重装。 |
| AgentScope Java | `io.agentscope:agentscope-core`、`agentscope-extensions-agui`、`agentscope-extensions-model-openai` 均 2.0.5，官方 tag 提交 `5df96ea7262e9d2e50953cdb1ac01061ff6e6002`。AG-UI sources JAR SHA-256 `56b8e13d5303f56a15207c51592d0c45e58684b7900f11b1d85ca655e41c5e58`。 |
| 官方 Starter 实验 | `io.agentscope:agentscope-agui-spring-boot-starter:2.0.5` 及基础 Starter 2.0.5。A 在 Boot 3.5.8 WebFlux 已启动，发布 POM 的可选 Web 依赖为 Boot 4.0.3。MVC Handler 实际存在，Servlet 启动尚未实验，生产路线沿用 WebFlux。 |
| Agent/Web 与独立 MCP | JDK 21；Agent Spring Boot 3.5.8；独立 MCP Server Spring Boot 4.0.8，合法 `spring-ai-starter-mcp-server-webmvc:2.0.1`。已解析的 MCP SDK `mcp-core` 在 Agent 侧为 0.17.0、MCP Server 侧为 2.0.0。 |
| 现有 Java 社区库 | 基线实际解析 `com.ag-ui.community:java-core:0.1.1`。验证全部用途可替换后从 Agent 主链移除。 |
| 独立官方 TS | `@ag-ui/core@1.0.5`、`@ag-ui/client@1.0.5`。隔离 lock 固定 `zod@3.25.76` 及其他依赖；RF-02 用于互操作测试。 |
| 独立结构校验器 | `Ajv@8.17.1` JSON Schema Draft 2020-12，实测请求 `#RunAgentInput`、事件根 Schema。固定 Schema 由官方提供，Ajv 是校验执行器；测试环境另锁 HTTP/序列/业务断言。 |

[官方 1.0 行为规范](https://docs.ag-ui.com/spec/1.0) · [AG-UI 仓库](https://github.com/ag-ui-protocol/ag-ui) · [固定 Schema](https://raw.githubusercontent.com/ag-ui-protocol/ag-ui/96caee88f5e441d4901d626b5d199a3e9de7c667/spec/1.0/schema.json) · [AgentScope 2.0.5 发布](https://github.com/agentscope-ai/agentscope-java/releases/tag/v2.0.5) · [固定 AgentScope Java 源码](https://github.com/agentscope-ai/agentscope-java/tree/5df96ea7262e9d2e50953cdb1ac01061ff6e6002) · [官方 Core 包](https://registry.npmjs.org/@ag-ui%2fcore/1.0.5) · [官方 Client 包](https://registry.npmjs.org/@ag-ui%2fclient/1.0.5)

## 能力矩阵

| 能力 | 规范或工程义务 | 2.0.5 实证／缺口 | 计划处理及候选验收 |
|---|---|---|---|
| `RunAgentInput` 和版本 | 标准字段合法；生产者宣告自己的版本，兼容缺版本旧端 | 两路解析标准 text array 和旧字符串；缺 runId 400；未知 9.0 执行、`RUN_STARTED` 未宣告版本；DTO 无协议版本和父 Run 字段 | 原生 DTO＋有界版本/父 Run 元数据；拒绝未知主版本且无副作用，旧端用有效输入对照。P01～P03。 |
| `AguiEvent`、Adapter 与编码 | 标准帧结构与行为必需 | A/B native event 和 encoder 实际运行，多个类型额外 ID 未通过官方 Schema；HttpAgent 1.0.5 仍能读取 | 保留原生对象和序列化，窄出口去多余字段、去启动回显并验证；程序路径样例投影通过。P01/P04～P11。 |
| Run、错误、取消、超时 | 各消息和工具开闭；唯一终态，错误/取消真实可辨 | 普通结束、模型错误及断连取消实测；取消 outcome 无对应 native 类型，两个临时路径无显式取消端点 | 保留 scoped DELETE。干净显式停止闭合所有已开项后以 cancelled 结算，异常或执行超时用 RUN_ERROR；断流在旧 Vue 是截断，前端从真实线级终态更新。P06/R12。 |
| 多 Assistant 消息、父关联、timestamp | 标准消息身份、生命周期；保留已提供字段 | 两个原生文本 messageId 可追溯，工具父 ID 为空，样例不证明能产生所有 timestamp | 保留已有 ID/时间；权威父级关系缺失时以实际运行关联证明，不用固定 assistant ID 或猜测时间。P04。 |
| 多工具、交错/并行和参数分片 | 已声明工具顺序符合规范，T04/P05 要求真实多片交错测试 | 基本夹具有两个 Start/End/Result。新增确定性模型生成真实 A/B/A/B 分片，Adapter 实际发四片、各执行一次并关联结果；后半片出现在各自 END 后。两工具并行完成及非空父消息关联尚未取证 | 通过公开 AguiEventEnricher 观察同 replyId 的 ModelCallEndEvent。结合完整 ToolUseBlock 安全投影，封口后发布唯一结果；同次检验实际 HTTP/Client 与副作用。P05/P11。 |
| 工具结果关联及失败 | 每实际工具结果唯一且保留 ID，不泄露完整 MCP 数据 | 两路试验各有 2 个原生结果并包含故障工具；这些是合成直接结果，未验证工程 MCP 投影 | 同一 native result 的 content 使用已授权有界摘要，按 callId 独立核对执行、错误、ResultStore。P05/P11/R02/R03。 |
| State Snapshot / Delta、Messages Snapshot | 保留已有 State Snapshot；增量/其他快照按适用及声明验证 | 请求能解析 state；两条普通 HTTP 流均未输出 State。实际 native converter 生成 Snapshot/Delta，raw 校验失败，去根 IDs 后通过；Messages Snapshot 尚无运行取证 | 本轮权威是该 Run 已接受的安全应用共享 state，启动后、业务首帧前生成并核对官方 Client 应用；现有 AgentStateStore 仅作内部记忆与 checkpoint。Delta 仍为有真实变更源才可声明。P08/A05/A07。 |
| Interrupt / Resume | 本工程强制；官方已定义暂停、恢复及 Schema | A 实际 ASK 批准/拒绝/取消 1/0/0，错 ID、重放拒绝；B 直连恢复失败；裸实验缺恢复后父链且 raw 输入回显可含非标准字段；补充 B 通过可信 native Interrupt 注入完成批准/拒绝，复用外部 thread/runId 的两个合成主体互相隔离，错误父 ID 和重复拒绝，合法帧经严格 Schema | 原生暂停的完整 Interrupt 集合绑定认证主体、内部会话、父 Run、Schema、TTL；合法新 Run 注册与一次性领取原子完成。过期拒绝回答、允许明确放弃；复用原生执行和副作用对照。P07/R11。 |
| Reasoning、Step、Activity、Subagent | 官方能力按适用及声明触发 | 2.0.5 有 Reasoning/Step/Activity 记录类型，源码枚举不等同 HTTP 行为；Subagent 无本次运行证据 | 不宣布未实证的能力，禁止伪造；支持 Reasoning 时明确可公开内容和脱敏。P08。 |
| 前端工具执行 | 官方条件能力；项目输入信任边界强制 | Native Adapter 有外部工具选项，原生默认工具合并不能直接承担本工程权限 | 工程默认 `AGENT_ONLY` 或经核验等价的安全策略。声明支持时独立测试白名单、调用和结果归属。P02/P08/P10。 |
| 结构化文本和多模态 | 支持标准必要请求内容；可选媒体按规范处理 | 两路 text array 正常返回；未核实图像/音频/文档的模型端投影 | 先做结构与安全校验；合法但实际模型不可用的媒体逐项跳过，继续有序文本，支持组合原样进入模型；非法、不安全由 HTTP 拒绝。不得从不透明文件句柄提取 URL。P03。 |
| CUSTOM | 原生扩展，保留应用契约 | 原生 middleware 自定义事件实际到达 HttpAgent callback，raw 额外 ID 结构失败 | 保留旧单一 Rich UI/APP 线名，native Custom；未知安全忽略；未声明 Surface remove。P09/R05～R08。 |
| Replay / Transport | 遵守现有工程窗口与授权，生产级跨实例恢复留 RF-04 | A/B 重发申请均再次运行，无 SSE id；框架不替代当前项目账本 | 仅使用授权 RunStore/Stream，SSE id 和光标校验、保持附着与重放副作用为零、适用时证明释放。R12/REPLAY-BASELINE。 |

HTTP 维持已存在端点契约，候选验证 Content-Type 为 `text/event-stream`，增量 UTF-8 帧、重放 ID 与授权游标、请求体限额以及连接关闭。结构校验通过后独立核对唯一真正终态、ID 关联、事件顺序、已验证的状态和副作用，最后用官方 Client 重新判断可见消息及状态。对意图缺参等贴合实际业务的应用输出可以直接构造原生文本事件；测试实际 Adapter 标准事件仍单列。

官方 1.0 对生产者将 Run 生命周期作为基础必需能力；其余事件族按实际参与特性适用。项目已依赖文本、后端工具、审批、State 和 CUSTOM，因此继续强制验收其相应契约。澄清文本正常结束当前对话回复，用户补参走下一个正常 Run；真正暂停等待外部许可的既有审批则使用 interrupt 和 resume。工具参数流必须在 END 前完成。已捕获的真实分片原流有两片越过 END；离线有界投影证明可保持两次实际调用且恢复顺序，仍须验证真实 HTTP、官方 Client、暂停和取消时的边界。[官方事件族](https://docs.ag-ui.com/spec/1.0/events) · [官方事件模式](https://docs.ag-ui.com/spec/1.0/basic/patterns) · [分片证据](local-evidence/preparation-02/fragment-order-result.json)

允许的最小兼容处理包括：补真实来源的版本与父 Run 元数据；每类型只移除 schema 不允许或安全出口禁止的字段；对不能直接原生表示的取消结果按官方结构投影；工具参数/结果脱敏与安全关联；自主作用域隔离、有限重放及审批授权。上游已符合的合法内容、ID、状态、工具和标准语义透传。默认避免回显原始请求、审批内部字段或 raw MCP 结果。任何额外的协议例外均要有固定源码、负例和准入决定。

[预检及实验](preflight.md#隔离运行结果) · [实施方案](implementation-plan.md) · [具名验收草案](check-manifest-draft.json)

## 第一次定向修订的冻结依据与判据

| 点 | 对应的固定 1.0 行为 | 当前实现边界与证据 |
|---|---|---|
| 工具参数 | 只有已开的 call 可追加片段；END 表示传输参数文本结束。合法重新打开须保留同名、同父消息与同 owner。 | 同 `replyId` 的源完结事件做屏障；合法执行对象与实际参数检查由 AgentScope 和 Guard 提供。隔离实时 HTTP/Client 已取得，正式候选仍补齐负例、预算与实际 MCP。 |
| 可选媒体 | 合法部件但实际模型无法使用时跳过该部件，继续处理剩余可用输入。已知字段非法、来源枚举错误与安全拒绝在 Run 前走 HTTP；开放的未知兼容材料按规范处理。 | 图片、音频、视频和文档是否可用由具体模型与来源映射的实际证据决定；无依据时保留可用文字，且不外取未知 URL。其他 provider 的 file handle 按不可用处理。 |
| 中断与恢复 | 恢复集合覆盖最近中断 Run 的全部项，已弃项必须显式取消。已过期的项不能作 resolved；允许放弃以继续线程。 | 项目为 side-effectful 审批将未识别条目也按安全契约拒绝整份。按认证 scope、父链、schema 与截止时间一次提交并防竞争。保留已拒绝工具的实际零副作用证据。 |
| State 与取消 | State 可为任意 JSON，Snapshot 替换原值，Delta 针对正确版本应用；只允许真实共享状态。正常完成、stop、失败、中断和消费者截断分开。 | 显式被接受的应用状态由 Run 注册返回，非对象值用窄的结构投影，未提供时不伪造帧。显式停止闭合后使用 cancelled outcome；不能干净关闭时用 RUN_ERROR。旧 Vue 以实际收到的终态判定。 |

固定文件从 GitHub 的精确提交重新读取并按 Git blob 校验，工具 `62e550f96bcc7699edf62cbb9bd4fc194c49044e`、输入 `96dabc92854f8bffa423450edff54f83585c4cbf`、恢复 `43907a25c837d93fa04bf6f9413f73a67f21e084`、运行生命周期 `20c1adf5b98da77349c10f5218b1c80be91448e5`、流模式 `f0c2c4c2a30b473c446cfc3ddd91945dfe171a3d`。[工具](https://github.com/ag-ui-protocol/ag-ui/blob/96caee88f5e441d4901d626b5d199a3e9de7c667/docs/spec/1.0/events/tool-calls.mdx) · [输入](https://github.com/ag-ui-protocol/ag-ui/blob/96caee88f5e441d4901d626b5d199a3e9de7c667/docs/spec/1.0/basic/run-input.mdx) · [恢复](https://github.com/ag-ui-protocol/ag-ui/blob/96caee88f5e441d4901d626b5d199a3e9de7c667/docs/spec/1.0/basic/patterns/interrupt-resume.mdx) · [生命周期](https://github.com/ag-ui-protocol/ag-ui/blob/96caee88f5e441d4901d626b5d199a3e9de7c667/docs/spec/1.0/events/lifecycle.mdx) · [本地绑定清单](local-evidence/design-revision-01/README.md)
