# RF-03 结项报告 · Vue 富交互 SDK 标准化

**已结项。** 第一次正式独立验收对代码候选 `2110290b2c153d174b04212a56c812df367da465` 给出 **PASS**。A01～A08 和 125 项必需检查全部通过，阻断缺陷与未执行必需项均为 0。[门禁摘要](round-01/acceptance/gate-summary.json) · [阶段索引](stage-summary.md) · [问题台账](defect-register.md) · [原件定位与哈希](archive-index.json)

| 字段 | 精确值 |
|---|---|
| 仓库与开发分支 | [czhcc/ag-ui-example](https://github.com/czhcc/ag-ui-example/tree/refactor/rf-03) · `refactor/rf-03` |
| baselineSha / previousGateSha | `b4bd2f57c01e049d8666e58c3fa24093caf631a8` |
| implementationStartSha | `d8365718a21ed3a3c5b2b2600f462006b2c0a889` |
| acceptedCandidateSha | `2110290b2c153d174b04212a56c812df367da465` |
| 受验 tree | `b27c6773f97480322808ac984af99374510f7a50` |
| 正式门禁 | RF-03 / 1 · PASS · exit 0 · nextStageAllowed=true · RF-04 |

基线至实施起点为 24 个治理及归档路径，之后 35 个实施路径。后端生产变化限于 AgUiEventStream 的三种 CUSTOM 线名。结项提交单独保存文档，不计入受验代码。结项时核查原始验收记录、Git 树和证据哈希，没有重跑模型或重判门禁。

## 1. 目标、决策和交付

[原任务书](../ag-ui-refactor-implementation.md)要求把标准客户端职责交给官方 SDK，同时保留业务展示、受控工具交互和安全边界。三次方案审查依次为 REVISE、REVISE、APPROVE。首轮修订确定 UTF-16 限额、按意图投影、深层只读和宿主隔离、完整浏览器对照。第二轮修订收紧旧回调与失败清理。第三轮认可后由用户[批准](approval.md)并[冻结 128 项](check-manifest.json)。三个批次共用一次正式验收。

| 批次 | 落地内容 | 实际检查 |
|---|---|---|
| RF-03A | T01～T03。锁版本，实测请求投影、订阅、游标、解码失败及状态归属 | A01、A02、A03 |
| RF-03B | T02～T07。移除重复客户端，迁移 Vue 示例、Rich UI、Result、Apps、HITL 和取消 | A01～A07 |
| RF-03C | T08。默认套件、真实 Edge 和模型、协议、业务对账、历史负例及构建 | A08 汇总并关联 A01～A07 |

开发中先解决工作树指定错误，再分两次记录开发自测 BLOCKED。首次恢复后 83 项通过、42 项部分验证。补测 27 个具体项及 15 个关联汇总项后，开发交接为 READY_FOR_REVIEW。开发者发现的 Result 重读 429 已修复，独立验收另行复核。详见[问题台账](defect-register.md)。正式阶段门禁取自独立工作树上的唯一一轮正式验收。

## 2. 总体架构演进

### 2.1 原始工程

下图的两个客户端服务是并列运行入口。标准事件的两次额外转换按普通 AgentScope 路径计数。原始树中 Vue 示例直接调用 streamAgent 和 reduceAgentUiEvent。

```mermaid
flowchart LR
  Vue["项目 App.vue"] --> Client["自研 streamAgent / SSE Parser / Reducer"]
  Client --> Web["项目 ag-ui-spring-web 和 ag-ui-protocol"]
  Web --> Saa["agent-client / SAA 适配"]
  Web --> AS["agentscope-client / AgentScope v2 适配"]
  Saa --> S["Spring AI Alibaba Runtime"]
  AS --> N["AgentScope 原生 Adapter"]
  N --> M["项目 AgentScopeAgUiEventMapper"]
  M --> R["项目 RichRuntimeEvent"]
  Saa --> R
  R --> T["项目 Translator / 社区 Java 事件 / Encoder"]
  T -->|SSE| Client
  AS --> X["项目 Rich UI / MCP 适配 / MCP Apps"]
  Saa --> X
  X --> MCP["独立 MCP Server"]
  Client --> View["项目 Renderer / App Host"]
```

### 2.2 RF-03 候选

RF-01 删除 SAA 执行器和重复服务入口，保留 mcp-contract、agent-ui-core、agent-server、mcp-server。RF-02 将原生 RunAgentInput、AguiEvent 与 AguiAgentAdapter 接入薄 WebFlux Controller。RF-03 完成官方客户端接入。图中“官方”表示依赖提供的能力，其余框为本工程代码或部署单元。

```mermaid
flowchart LR
  V["Vue 示例"] --> U["useAgent 和只读快照"]
  U --> H["官方 HttpAgent / Core"]
  H --> F["请求投影和传输保护"]
  F --> W["agent-server / 薄 WebFlux Controller"]
  W --> L["agent-ui-core 运行账本与安全校验"]
  L --> R["RunHandler / Policy / 执行分流"]
  R --> A["官方 AgentScope Adapter 和 ReActAgent"]
  R --> C["确定性澄清"]
  R --> B["授权样本和受控解读"]
  B --> A
  A --> G["MCP Guard / 工具结果处理"]
  G --> M["mcp-server"]
  M --- K["mcp-contract"]
  G --- K
  G --> S["ResultStore / Presentation"]
  A --> E["受控事件发布与线编码"]
  C --> E
  B --> E
  S --> E
  E -->|SSE| F
  F -->|受限响应流| H
  H -->|官方订阅| U
  U --> P["富展示分段 / Renderer / App Host"]
  P -->|Result API| S
  P -->|受控 App API| X["McpAppService"]
  X --> M
```

### 2.3 用户对话与标准状态

```mermaid
sequenceDiagram
  actor User as 用户
  participant V as Vue / useAgent
  participant H as 官方 HttpAgent
  participant F as 项目 fetch 适配
  participant W as WebFlux / 运行账本
  participant R as RunHandler / Policy
  participant A as 官方 AgentScope Adapter
  User->>V: 提交问题
  V->>H: 追加本轮消息并 runAgent
  H->>F: 准备输入、订阅和请求信号
  F->>W: POST /api/agent，按意图投影
  W->>W: 解析主体、核查输入、登记 Run
  W->>R: 原生输入与可信上下文
  alt 缺少必要活动条件
    R-->>W: 标准澄清消息，不转发业务查询
  else 普通执行
    R->>A: 内部会话键、工具和 Guard
    A-->>R: 原生事件和关联标识
    R-->>W: 必要时序处理与安全投影
  end
  W-->>F: SSE、快照及唯一终态
  F-->>H: 有界流
  H-->>V: 官方消息、工具、State 和生命周期通知
  V-->>User: 只读投影与按序展示
```

[useAgent.ts](../../../packages/agent-ui/src/core/useAgent.ts) 按本轮用户消息 ID 投影普通问题、继续对话和下钻，服务端按受信主体恢复记忆。不会统一裁取最后一条，也不重发浏览器历史。下钻验证来源 Run 和 revision。切换会话撤销旧请求与订阅。官方状态只向 Vue 提供独立、递归冻结的快照。Run 展示诊断区分显式取消、本地中止、错误、超时、等待审批和断流。仅收到 Promise 完成不足以证明成功。

### 2.4 MCP 查询与 Rich UI

```mermaid
sequenceDiagram
  participant A as AgentScope Agent
  participant G as AgentScopeMcpTool / Guard
  participant M as MCP Server
  participant S as 结果处理与 ResultStore
  participant P as ui_render / ui_update
  participant E as 事件账本和 SSE
  participant V as 官方 Client 和 Vue
  A->>G: 工具名、参数及调用 ID
  G->>G: 核查对象、任务、时间窗及授权
  alt 条件不可信
    G-->>A: 拒绝并澄清，不执行 MCP
  else 允许
    G->>M: 实际工具查询
    M-->>G: MCP 富结果
    G->>S: 写入有归属、限额和期限的结果
    S-->>A: 脱敏且有界的 Observation 与引用
    A->>P: 引用、视图和可选现有 Surface
    P->>S: 复核归属与唯一合法视图
    P-->>E: 单一创建或更新事件
    E-->>V: CUSTOM 与标准文本
    V->>S: 按作用域请求 Result API
    S-->>V: 授权数据或拒绝、失效提示
    V->>V: 核查 revision，丢弃迟到响应
  end
```

工具事件按 toolCallId 隔离。AgentScopeToolEvents 结合模型结束、工具确认或实际执行参数校核，限制缓存并避免提前 END 截断参数。结果按调用关联和去重。完整结果留在授权访问边界内。服务端只发送 `ac.rich-ui.surface.create`、`ac.rich-ui.surface.update`、`ac.mcp-apps.create` 中对应的一种。消费端兼容旧名称。富展示按 Run、消息和工具关联保留先到组件、文字分段和多组件顺序。Registry 保留十类 Renderer，未宣称支持 remove。

### 2.5 App 直查与继续分析

```mermaid
sequenceDiagram
  actor U as 用户
  participant App as 双层隔离沙箱内 App
  participant Host as Vue Host / 官方 AppBridge
  participant Api as McpAppsController / Service
  participant M as MCP Server
  participant H as useAgent / 官方 HttpAgent
  participant R as Followups / AgentScope
  Host->>Api: 加载实例资源
  Api-->>Host: HTML 与资源哈希
  Host->>App: 校验后初始化隔离页面
  U->>App: 筛选、展开或翻页
  App->>Host: Bridge 工具请求
  Host->>Api: tool-calls，携带 revision 和幂等信息
  Api->>M: 白名单工具，不新增 Agent Run
  M-->>Api: 查询结果
  Api-->>Host: 受控结果和 revision
  Host-->>App: Bridge 响应
  U->>App: 选择账户
  App->>Host: 上下文更新
  Host->>Api: context 同步
  Api-->>Host: 选择回执，绑定 Graph 与代次
  U->>App: 继续分析
  App->>Host: 向宿主提交跟随问题
  Host->>Api: followups，问题和有效回执
  Api-->>Host: 一次性引用和父 Run
  Host->>H: 以当前线程新建 Run
  H->>R: 经传输与服务端入口传递引用和回执
  R->>Api: 校验归属、快照和选择代次
  R->>R: 按账户计算样本事实，调用模型选择受控解读
  R-->>H: 标准消息与终态
  H-->>U: 逐笔方向、分币种小计和样本解读
```

切换 A→B→A 不复活第一次授权。浏览器回执只能定位服务端确认的选择。后续提问不能混用其他实例和会话。程序计算事实，模型参与选择解释重点，不能凭空合计币种。关闭实例与页面销毁释放相关资源。

### 2.6 HITL 中断及恢复

```mermaid
sequenceDiagram
  actor U as 用户
  participant V as Vue / useAgent
  participant H as 官方 HttpAgent
  participant L as Controller / AgUiEventStream
  participant A as AgentScope Adapter
  participant T as 经授权工具
  A-->>L: 权限确认和完整中断集合
  L->>L: 保存服务端原件及受控检查点
  L-->>H: RUN_FINISHED，interrupt outcome
  H-->>V: 公开 Schema、ID、State
  U->>V: 逐项批准、拒绝或放弃
  V->>H: buildResumeArray，新 Run
  H->>L: 投影父 Run、完整 resume、检查点、空消息
  L->>L: 校验主体、父子关系、全集、决定和状态
  alt 编辑、错误、越权、过期批准或重复消费
    L-->>H: 拒绝恢复，无新增工具副作用
    H-->>V: 显示错误
  else 合法恢复
    L->>L: 在同一同步区登记子 Run 并领取一次授权
    L->>A: 传递服务端原始中断及决定
    opt 批准且工具授权通过
      A->>T: 使用原参数执行
      T-->>A: 单次结果
    end
    A-->>L: 标准事件
    L-->>H: 恢复 Run 终态
    H-->>V: 更新展示
  end
```

沿用 RF-02 路线 B。编辑参数不在公开 Schema 内，直接编辑请求在消费前拒绝。拒绝与放弃不会执行对应工具。一次消费保证限于当前单进程账本。服务端保留同请求受限重放和显式取消，客户端 Abort 不代表服务端确认取消。

## 3. 四个精确 Git 树的统计

在仓库根目录运行 `node docs/refactor/RF-03/source-metrics.mjs`。[统计脚本](source-metrics.mjs) 按固定提交调用 git ls-tree 与 git cat-file --batch，校对对象 ID，输出含模块、版本、分类和核心文件细项的 JSON。没有读取工作区源码。使用下表的代码 SHA，不以各阶段文档 HEAD 替换。

| 版本 | Git commit |
|---|---|
| [原始基线](../baseline.md) | `2f0c2816d8834f36e895d6e330c3223337b95d10` |
| [RF-01](../RF-01/stage-completion.md) | `421220c276f1a04c9307533bf5101b47977462aa` |
| [RF-02](../RF-02/stage-completion.md) | `b4bd2f57c01e049d8666e58c3fa24093caf631a8` |
| RF-03 | `2110290b2c153d174b04212a56c812df367da465` |

规模按 **文件数 / 物理行 / Git blob 字节** 排列。物理行含注释及空行，末行无 LF 也计一行。直接计字节，保留原行尾，故可能与开发工作区按 LF 归一化的数字略有差异。

| 指标 | 原始 | RF-01 | RF-02 | RF-03 |
|---|---:|---:|---:|---:|
| Maven 子模块 | 12 | 4 | 4 | 4 |
| Java 生产 | 197 / 8,467 / 384,957 | 167 / 8,168 / 378,565 | 161 / 8,353 / 394,380 | 161 / 8,362 / 394,931 |
| Java 测试 | 34 / 1,893 / 98,774 | 34 / 2,741 / 152,403 | 36 / 3,242 / 180,033 | 36 / 3,242 / 180,033 |
| 前端生产合计 | 36 / 3,021 / 128,628 | 36 / 3,120 / 133,034 | 36 / 3,131 / 133,682 | 39 / 3,236 / 147,994 |
| Vue 单文件组件 | 17 / 1,568 / 71,965 | 17 / 1,665 / 76,160 | 17 / 1,676 / 76,711 | 17 / 1,549 / 72,230 |
| TypeScript 生产 | 14 / 1,290 / 51,181 | 14 / 1,292 / 51,392 | 14 / 1,292 / 51,489 | 17 / 1,524 / 70,282 |
| 前端 SDK | 25 / 2,282 / 93,854 | 25 / 2,345 / 96,753 | 25 / 2,345 / 96,850 | 27 / 2,541 / 113,780 |
| SDK 和浏览器测试 | 7 / 513 / 30,350 | 10 / 699 / 40,867 | 10 / 762 / 44,165 | 12 / 1,072 / 60,976 |
| 独立协议脚本 | 0 / 0 / 0 | 0 / 0 / 0 | 2 / 421 / 25,658 | 2 / 422 / 25,765 |
| frontend/src/App.vue | 1 / 305 / 14,704 | 1 / 313 / 15,303 | 1 / 324 / 15,854 | 1 / 186 / 11,002 |
| 自研完整请求模型 | 1 | 1 | 0 | 0 |
| 自研标准事件包装类 | 1 | 1 | 0 | 0 |
| 自研完整 SSE Parser | 1 | 1 | 1 | 0 |
| 自研完整标准 Reducer | 1 | 1 | 1 | 0 |
| 普通 AgentScope 链二次模型转换 | 2 | 2 | 0 | 0 |
| 官方 Client/Core（生产 SDK） | 无 | 无 | 无 | 均为 1.0.5 |
| 官方 Client/Core（独立互操作） | 无 | 无 | 均为 1.0.5 | 均为 1.0.5 |

**统计边界。** 根 POM 的 module 不含聚合根。Java 仅取 src/main/java 与 src/test/java。前端合计沿用 RF-02 脚本，覆盖 frontend、packages/agent-ui、资金流 App 与沙箱的 src，另计手写 HTML 和沙箱服务入口。Vue、TS 和 SDK 是相交子集，不能累加。TS 计独立 .ts、.tsx 和项目声明文件，Vue 内脚本归 Vue。SDK 取 packages/agent-ui/src。前端测试取 packages/agent-ui/test 和 tests/mcp-apps 的测试及手写支持代码，去掉配置。tests/ag-ui-interop 的 .mjs 单列。未纳入依赖目录、产物、第三方生成代码、Schema、证据、日志或无关文档。

**架构计数。** 以实际定义和调用关系核对四棵树。请求和包装分别计 AgUiRunAgentInput、StandardRuntimeEvent。客户端分别计 AgUiSseParser 和 reduceAgentUiEvent。两次二次转换为 AgentScopeAgUiEventMapper 把原生事件转成项目包装，再由 AgUiEventTranslator 构造社区协议事件。上游 Adapter 原生映射、字段安全投影、线编码和 Vue 展示分段不计二次标准模型转换。该判据只用于这四个已核实的树。

**依赖变化。** Java 21、Agent 侧 Spring Boot 3.5.8、AgentScope Java 2.0.5 保持。RF-01 移除 SAA 1.1.2.2 与 Agent 侧 Spring AI 路线，独立 MCP Server 仍用其局部 Spring AI 2.0.1 WebMVC Starter。RF-02 移除 com.ag-ui.community:java-core 0.1.1，使用 agentscope-core 和 agentscope-extensions-agui。RF-03 在生产 SDK 锁定 Client/Core 1.0.5、RxJS 7.8.1 和 Zod 3.25.76，保留 Vue 3、Tailwind、ECharts、G6 与 MCP Apps Bridge，保留独立互操作入口。协议目标仍为 AG-UI 1.0，固定规范提交见[规范登记](specification-hashes.txt)。

## 4. 哪些复杂度消失，哪些仍然存在

- 后端删除旧 DTO、Encoder、Translator、Mapper、RichRuntimeEvent、StandardRuntimeEvent、CustomRuntimeEvent、SurfaceCreated 和 SurfaceUpdated。原生事件成为标准传递单位。AgUiRunInputDecoder、AgUiWire 和 AgUiEventStream 仍承担校验、投影、重放和原子审批。RF-03 仅为生产 CUSTOM 名称补充 9 行 Java。
- 前端删除 572 行的完整 reducer.ts。标准事件解析、Message、工具与 State 归约交给官方 Client。旧 streamAgent 仍用官方无状态解码，保留未知事件忽略、非法对象拒绝、游标先于回调和解码错误清理。主链保留 STEP 等官方事件。transport.ts 的 153 行负责三类换行、百万 UTF-16 单元帧、16,384 字节错误体和读取释放。
- 示例 App.vue 较 RF-02 减少 138 行，SDK 同期增加 196 行。useAgent.ts 共 559 行，包含运行意图、订阅、宿主绑定和生命周期，presentation.ts 共 208 行，维护组件关联和校验。官方状态与不可变显示快照会占用两份内存，后者不能独立归约或写回。保留兼容入口也意味着两条消费路径仍需做差分验证。
- 后续可先测量快照分配与打包成本，再评估复用稳定分段、收敛宿主释放逻辑和按需加载重型 Renderer。旧入口应依据调用方实际迁移情况再决定去留。资金流控制和活动策略仍有领域耦合，未在本次迁移中扩张或另设框架。

## 5. 正式独立验收与证据

| 编号 | 独立结果与实际边界 |
|---|---|
| A01 | PASS。官方接入、调用链、Parser 和标准 Reducer 移除 |
| A02 | PASS。唯一状态源、只读投影、多轮去重、隔离、State 与媒体 |
| A03 | PASS。限额、回调、异常清理、审批恢复、取消和断开 |
| A04 | PASS。十类 Renderer、混排和 Result 200 / 403 / 404 / 410、迟到响应 |
| A05 | PASS。三种新线名、旧别名、revision、固定引用 Timeline 和下钻 |
| A06 | PASS。真实 App、沙箱来源与哈希、授权快照、真实模型对账 |
| A07 | PASS。公开 API、兼容入口、存储和 Vue 接入 |
| A08 | PASS。构建、Git、冻结输入、RF-02 和 RF-01 累计回归 |

128 项中 125 项必需全部 PASS。OPTIONAL-EDIT 不适用，OBS-SERVLET 为未执行的非阻塞观察，DEFER-LATER 按原分类延后。RF-02 的 101 项及 RF-01 的 51 项和 5 组补充断言通过冻结映射复验，不机械叠加。开发与验收矩阵逐 ID 比对冻结执行量，逐项证据可定位。

- 独立协议审计覆盖 68 条 SSE、2,082 帧，按父 Run 关联审批后无结构或时序错误。独立旧入口差分覆盖三种换行共 1,138 个切分位置、6 种非法帧及并发清理。开发 SDK 的 1,083 个切分位置为另一套夹具。
- 原真实 SDK 8/8，官方 HttpAgent 真实烟雾 1/1，真实资金流 Edge 3/3，Q10～Q12 共 9 条回答由独立整数分账本对齐。A、D 各三场，B、C、H、S 各一场，另有两轮补参一场。正式首场按 Run 过滤欢迎节点后在同次捕获上核对。开发补录与独立首场分开，见[授权及场次表](round-01/development/first-session-supplement.md)。
- 安装、Maven clean、App 资源重建、Maven test/package、依赖树、类型检查和生产构建的正式命令均退出 0。默认 Maven 113 通过、2 跳过，SDK 15 通过、10 按开关跳过，Edge 4 通过、1 按开关跳过。Host 另行联调通过，原禁用空壳未计通过。真实测试另计。Table 在真实 Edge 使用约定合约夹具，其余九类使用实际 Agent/MCP。
- 32 份冻结输入逐字节一致。开发索引 870 个本地证据文件和 10 份文档、正式验收索引 557 个文件及索引自身共 558 个校验条目均匹配。以前各阶段门禁和台账未修改。RF-02 格式例外未沿用。正式原件需在受控工作区查看，公开摘要仅用于定位。

## 6. 限制与 RF-04 准入

保留生产默认内存历史。演示模式须显式启用，仅保存受限时间与状态摘要，最长 30 分钟、50 项、32 KiB，可清理。客户端缓存不会变为服务端授权。未提供编辑审批、完整断线恢复、跨进程一次消费或分布式持久化。正式构建主包 2,735.74 kB，gzip 798.35 kB，大包警告保留。后续阶段应保护本次验收的权限、计量和生命周期边界。

仅登记 RF-04。previousGateSha 和 baselineSha 同为 `2110290b2c153d174b04212a56c812df367da465`，拟用分支 `refactor/rf-04`。治理版本仍为 AGENTS.md v1.2。文档同步点用 `git log -1 --format=%H --diff-filter=A -- docs/refactor/RF-03/stage-completion.md` 获取，实际值另记于本地交付回执。未创建下一阶段分支或启动准备和开发。
