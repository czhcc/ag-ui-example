# RF-03 正式批准与冻结记录

用户在「正式批准 RF-03 开工并执行前端 Vue SDK 标准化」中批准本记录所列范围，第 1 轮正式实施。批准指令的核验记录时间为 2026-12-03T03:13:12.344Z（北京时间 11:13:12）。会话未提供原消息单独签发时间戳。

| 字段 | 实际值 |
| --- | --- |
| stageId / previousStageId / reviewRound | RF-03 / RF-02 / 1 |
| developmentBranch | refactor/rf-03 |
| baselineSha / previousGateSha | b4bd2f57c01e049d8666e58c3fa24093caf631a8 |
| governanceCommitSha | dc8c39b9a29130c51aeb45872c52e2679cc40deb |
| documentationCommitSha | 4c2b06d95ed16ce182493993c954b4c0c0f445a8 |
| 核验时实际 HEAD | d8365718a21ed3a3c5b2b2600f462006b2c0a889 |
| implementationStartSha | 待在用户指定开发工作区核验后登记。上行 HEAD 是预检观察值。 |
| candidateSha | 尚无 |

RF-02 第 2 轮正式门禁 PASS，原候选精确等于阶段基线，退出码 0。基线至当前 HEAD 的 24 项提交差异均为治理文档。原工程当前实际持有 refactor/rf-03，跟踪区与暂存区无变更。指令列出的开发工作区未注册且目录不存在，确认前仅执行治理及冻结。[开发预检记录](round-01/development/preflight-blocker.md)

## 审查输入

| 对象 | SHA-256 |
| --- | --- |
| preflight.md | e125764202862b55ac0c9163e84f2e0cc954b96f525b5f64299d19302c9f5f81 |
| implementation-plan.md | 2537eb6952c3872e3dc0e4da0a3cb82f8ae6bdcfc093bcf1c328faedac6e6096 |
| protocol-target.md | ef3bcd97d4dd60ccd6357115726521a81b8869b51af91fc55656e32d1468f22a |
| cumulative-regression.md | 2aad79bcfa265dd4f16ba764b01367da0a7ffc5b838650a342faf7af705afeba |
| check-manifest-draft.json | 2be6adf27051ea162485cf0f16dfcc902728ec6273b7b6dc26dfa02e56641aaf |
| design-review-03.md | c3d928b5a32a14e3e81082249cc5cfccafb1af54a92c22a004f3ad42238aa721 |

## 用户批准

- 官方 @ag-ui/client 1.0.5、@ag-ui/core 1.0.5 和方案中锁定的 Zod 3.25.76，AG-UI 1.0 固定规范提交 96caee88f5e441d4901d626b5d199a3e9de7c667。沿用 RF-02 独立 Ajv 8.17.1 和四模块。
- 前端 useAgent、官方 Client 唯一标准状态、只读 Vue 桥接，具名发送/恢复意图、可信父 Run 和 State。批准窄 fetch 适配、有界错误、帧和游标保护、资源清理、取消及截断语义，以及受审查的标准 Parser、Reducer 和协议类型精简。
- 旧 streamAgent 保留签名和原 19 类事件、游标次序、原错误及请求级停止契约，继续由官方无状态解码器解析。按现行方案保留必要公共入口兼容范围。批准指令没有给出旧入口撤回日期或删除授权。
- Rich UI、十类 Renderer、Profile 1.0/1.1、Result API 和 MCP Apps 保留原业务契约，App 与 Result 依宿主和会话隔离。后端仅批准 CUSTOM 对外单出口默认 ac.rich-ui.surface.create、ac.rich-ui.surface.update、ac.mcp-apps.create。旧线名在消费端兼容，生产不重复派发。保留 RF-02 路线 B。
- 默认内存历史，演示 opt-in 的有界脱敏摘要按批准方案。批准前端 SDK、示例、必要文档、锁文件及等价测试入口迁移的已审查范围。
- T01～T08、A01～A08 与 RF-03A/B/C。正式冻结 128 条具名检查，其中 125 必需、1 条件适用、1 非阻塞观察、1 延后。保留 RF-02 原 101/98、RF-01 原 51 与 5 组补充、原真实 SDK 8 项、资金流 3 场与 9 条独立对账、官方独立互操作及指定真实浏览器链路。三次复审增补断言逐字段保留。

## 清单差异及未批准事项

正式清单只把 status 从 DRAFT 改为 FROZEN，替换 approval 的治理说明并增加 freeze 元数据。原 checks、revision、来源和分类不动。草案和冻结清单对照见实际格式及深度比较记录。[正式清单](check-manifest.json) · [规范哈希](specification-hashes.txt)

未批准关键依赖升级、协议目标变化、旧公开能力撤回、减少强制检查和原真实模型次数、重建完整自研客户端、扩大后端 Runtime 或业务范围、编辑审批参数、RF-04 和 BUS-01。未授予 RF-03 历史格式例外，继续按 AGENTS.md v1.2 原规则。审批不代表开发自测或独立验收通过。
