# AGENTS.md — AG-UI 重构协作与 Git 门禁规则

文档治理版本 v1.2，自 RF-02 结项后的后续阶段起适用。历史版本及冻结哈希见 [v1.0 规范归档](docs/refactor/governance/v1.0/SHA256SUMS) 和 [v1.1 规范归档](docs/refactor/governance/v1.1/SHA256SUMS)。本次变更见 [v1.2 治理变更说明](docs/refactor/governance/v1.2/changes.md)。

本文件放在 `ag-ui-example` 仓库根目录，是开发 AI 和独立验收 AI 共同遵守的长期操作约束。适用于 RF-01～RF-04 的实施、修复、验收和阶段交接。具体功能范围和强制验收项以配套任务书为准，本文件不替代两份任务书。

## 1. 角色和任务边界

- **开发 AI（Session A）**：只实施用户指定的当前阶段或修复轮次；负责代码修改、自测、候选提交与实施报告。只能声明 `READY_FOR_REVIEW` 或 `BLOCKED`，不能自行授予独立验收 PASS。
- **验收 AI（Session B）**：只验收用户指定的精确候选 SHA；独立阅读源码、执行强制测试、记录证据和门禁。不修改候选生产代码、候选测试断言、依赖锁文件或业务数据以使测试通过。
- 两个 Session 不依赖彼此的聊天记忆，也不得假设能访问对方未提交的文件、环境或本地分支。正式交接以 Git commit、实施报告、独立验收报告及 `gate-result.json` 为准。
- 阶段依次为 RF-01（删除 SAA、模块精简）、RF-02（后端 AG-UI 原生化）、RF-03（前端 SDK 标准化）、RF-04（稳定性与复用）。禁止提前实施下一阶段。
- 若用户未指定阶段、角色、首次基线或待验收候选，且无法从明确交接记录确定，不得猜测；报告 BLOCKED 并列明缺少的输入。
- 启动时完整阅读本文件和两份任务书：`docs/refactor/ag-ui-refactor-implementation.md`、`docs/refactor/ag-ui-refactor-acceptance.md`。如用户指定其他实际路径，记录并使用该路径。存在冲突时停止相应操作并报告，不自行降低验收标准。
- 两个 Session 启动时核对并记录用户原始工程工作区中 `docs/refactor/` 的实际绝对路径，并确认均有任务所需的访问权限。该路径是正式实施报告、验收报告、方案、门禁及证据的统一文档根目录。独立开发和验收 worktree 中的同名目录不得用作正式交接位置。目录入口见 [重构文档索引](docs/refactor/README.md)。

## 2. SHA 定义与锁定规则（强制）

所有 SHA 均使用 `git rev-parse --verify <ref>^{commit}` 解析得到的完整 commit object ID；不使用短 SHA、分支名、tag 名或 `HEAD` 作为最终交接标识。下文命令中的 `BASE`、`CANDIDATE`、`PREVIOUS`、`OLD`、`FIXED` 等均为占位符，执行前替换为实际完整 SHA（不是直接复制命令中的占位符）。

| 字段 | 含义 | 规则 |
|---|---|---|
| `baselineSha` | 当前阶段起始基线 | RF-01 由用户认可；RF-02～RF-04 必须等于上一阶段独立 PASS 的 `candidateSha`。本阶段所有修复轮次保持不变。 |
| `candidateSha` | 本轮待验收或实际验收的完整代码提交 | 包含本阶段所有候选代码、测试及锁文件。工作树未提交修改不属于候选。 |
| `previousGateSha` | 上一阶段独立 PASS 对应的候选代码 SHA | RF-01 为 null；其余阶段必须等于上一阶段 PASS 的 `candidateSha`，不是报告文件提交 SHA。 |
| `previousCandidateSha` | 当前阶段上一轮被验收的候选（可选补充字段） | 首轮可为 null；修复轮次记录前一候选，不能替代阶段基线。 |
| `reviewRound` | 当前阶段独立验收轮次 | 首次为 1；同一阶段每次重新验收递增，下一阶段重新从 1 开始。 |

### 2.1 首次实施前

1. 用户先确定要纳入重构的原始代码状态。推荐将本文件及两份任务书放到仓库中，由用户授权提交，再选择该完整提交作为 RF-01 基线；如规范文件外置，也可锁定原有代码提交并记录规范文件版本或 SHA-256。
2. 执行第 3 节预检。检查是否存在未提交用户修改、未跟踪文件或未完成的 Git 操作。不要将未知改动纳入基线或候选。
3. 将用户认可的完整 `baselineSha` 写入 `docs/refactor/baseline.md`，或者独立交接记录。记录任务书位置/版本、分支、依赖及基线测试状态。
4. 基线一经锁定，不因远端 main 更新、开发中断、修复或测试失败而自动改变。用户要求更换基线时，必须明确记录变更及影响，重新确认受影响的验收结论。
5. 可在用户授权后建立 `dual-runtime-final` 等备份 tag，但 tag 不是基线锁定的替代；没有 tag 也可凭完整 SHA 开展工作。

### 2.2 阶段开始前

RF-01 无上一阶段门禁。RF-02～RF-04 必须读取上一阶段独立验收报告及机器可读门禁，逐项核对：

- `stageId` 正确，`status=PASS`，`gateExitCode=0`，`nextStageAllowed=true`，`nextStageId` 为当前阶段。
- `candidateSha` 与实际已验收代码一致，全部上一阶段强制项均为 PASS 或有合法证据的条件性 NOT_APPLICABLE；不存在阻塞缺陷或未执行的强制项。
- 本阶段 `baselineSha = previousGateSha = 上一阶段 gate.candidateSha`。
- 从该精确提交创建开发工作树，而非从最新 main 或某个报告分支开始。若已有当前阶段开发工作树，必须证明其 HEAD 是该基线的后代且属于同一阶段。
- 任一条件不满足、门禁不可达、SHA 对不上：BLOCKED，不开始开发。

除非用户明确授权并重新完成必要的独立验收，不允许 rebase、squash 或 cherry-pick 已通过阶段的代码来替代已验收的提交链。

## 3. 每个 Session 开始时的 Git 预检

在仓库目录执行并记录实际结果：

```sh
git rev-parse --show-toplevel
git remote -v
git branch --show-current
git rev-parse HEAD
git status --short --untracked-files=all
git worktree list
git log -1 --format="%H %s"
```

`git remote -v` 的输出若包含认证信息，必须脱敏后再进入报告。还应检查 `git status` 是否提示 merge、rebase、cherry-pick 等进行中的操作。

- 如果当前工作区有用户修改，不覆盖、不自动 stash、不自动提交、不清理；使用独立 worktree/clone，若无法隔离则 BLOCKED。
- 不以当前目录名、IDE 项目名、分支名或上次会话记录替代 Git 身份校验。
- Windows 下可在 Git Bash 执行本文示例；PowerShell 可使用等效命令。不要把 Bash 的变量和退出码语法直接当 PowerShell 使用。

## 4. 工作树与分支约定

推荐保留用户原工作区不动，开发和验收分别使用独立目录。分支名示例，可按仓库现有规则调整，但不得代替 SHA 校验：

```text
refactor/RF-01
refactor/RF-02
refactor/RF-03
refactor/RF-04
```

开发 Session 从已锁定的 BASE 创建阶段分支和工作树（首次创建时）：

```sh
git cat-file -e "BASE^{commit}"
git worktree add -b refactor/RF-01 ../agui-dev-RF-01 BASE
git -C ../agui-dev-RF-01 rev-parse HEAD
git -C ../agui-dev-RF-01 status --short --untracked-files=all
```

如分支或目录已经存在，先检查其用途、HEAD、归属及工作树状态，再继续使用；禁止强制重建、覆盖或删掉其他 Session 的工作树。修复轮次使用原阶段分支或从旧候选创建新修复分支，不重新从 BASE 开发。

验收 Session 必须为每轮创建独立、干净、detached HEAD 的工作树（示例为 RF-01 第一轮）：

```sh
git cat-file -e "CANDIDATE^{commit}"
git worktree add --detach ../agui-review-RF-01-r01 CANDIDATE
git -C ../agui-review-RF-01-r01 rev-parse HEAD
git -C ../agui-review-RF-01-r01 status --short --untracked-files=all
```

输出 HEAD 必须等于 CANDIDATE，初始工作树必须干净。若两个 Session 不共享同一个 Git object database，则先通过授权远端分支或用户提供的 Git bundle 传递候选，再在验收 clone 中按完整 SHA 检出。不能用开发分支最新 HEAD 替代原候选。

## 5. 开发 Session 的提交与候选生成

### 5.1 开发与自测

- 仅修改当前阶段允许的代码、配置、文档和测试。保持已有权限、脱敏、配额、沙箱与业务验收语义。
- 定期查看 `git status`、`git diff`、`git diff --cached`；明确区分用户原有改动、当前任务改动和构建生成物。
- 不提交密钥、环境凭证、真实业务数据、未脱敏 trace、日志、截图、node_modules、target 等生成物。不得以跳过测试、删掉断言或弱化数据来取得通过。
- 使用明确路径进行 `git add`，逐项审查暂存区。不要盲目 `git add .` / `git add -A`，特别是用户工作区。
- 可以分多次本地 commit，但每轮只能交接一个最终候选 SHA。提交信息建议为 `refactor(RF-01): ...` 或 `fix(RF-01): ...`。

### 5.2 候选封存

完成当前阶段修改后，提交全部应验收文件，执行：

```sh
git status --short --untracked-files=all
git diff --check BASE HEAD
git merge-base --is-ancestor BASE HEAD
git diff --stat BASE HEAD
git log --oneline BASE..HEAD
git rev-parse HEAD
```

必须核对 `merge-base --is-ancestor` 的实际退出码为 0；RF-02～RF-04 同时检查 PREVIOUS 为 HEAD 的祖先。`git diff --check` 发现问题须处理或按任务书明确记录，不得忽略。工作树不应存在影响候选的未提交修改或不明文件；若存在则不能交接为 READY。

自测必须针对最终候选内容执行并记录实际命令、退出码、测试统计、环境及证据位置。若先测试再提交，须证明测试内容与最终候选一致；提交后若改动了代码、依赖、测试或构建配置，重新执行受影响测试并更新候选。推荐最终提交后在干净工作树执行必要自测。

候选 SHA 是最终实际 `git rev-parse HEAD`，不允许填写假定值、尚未生成的 commit 或远端分支名。候选封存后如有新 commit，应按新候选交接，不得沿用旧候选自测或验收结论。

### 5.3 报告与候选提交分离

先封存候选代码，再将实施报告和交接 JSON 归档至统一文档根目录对应阶段、轮次的 `development/`。报告使用已解析的 `candidateSha`。确需提交可公开的报告时，使用独立文档提交并明确区分 `reportCommitSha`（如有）与 `candidateSha`。不得为了归档或写入报告自身 SHA 改变已验收候选、已锁定基线或历史门禁。

## 6. 独立验收 Session 的 Git 操作

1. 接收开发交接报告、BASE、CANDIDATE、上一阶段门禁（如适用）与复验轮次；检查可达性并按第 4 节建立独立工作树。
2. 验收开始前运行：

```sh
git rev-parse HEAD
git status --short --untracked-files=all
git merge-base --is-ancestor BASE CANDIDATE
git diff --stat BASE CANDIDATE
git diff --name-status BASE CANDIDATE
git diff BASE CANDIDATE
git log --oneline BASE..CANDIDATE
```

3. 核对 HEAD 精确等于 CANDIDATE；核对 BASE/PREVIOUS 的祖先关系和上阶段门禁，检查阶段差异是否超范围。候选不可达、检出不匹配、工作树污染或强制证据缺失时，不得判 PASS。
4. 独立构建、运行强制测试及负例。验收工作树与证据存储分离，记录脚本、夹具和证据的路径与 SHA-256。如必须在候选工作树中生成临时文件，应可识别、可追溯且不改变候选跟踪文件和生产行为。`D:/temp/` 等临时执行目录不得作为正式交接的唯一存储位置。
5. 不修改候选，不提交修复到候选分支，不替开发 AI 修复失败项。允许在独立目录调试和编写验收工具，但不能用修改后的候选取得原 SHA 的 PASS。
6. 验收结束重新核对 `git rev-parse HEAD`、`git status --short --untracked-files=all`、`git diff --exit-code HEAD --`，记录实际退出码。若跟踪文件被测试改变，应隔离并恢复到精确候选后重跑受影响验证；不能证明结果对应原 SHA 时 BLOCKED（已证实失败时仍按 FAIL 规则）。不自动清理用户文件。
7. 结束前将验收报告、门禁和必要证据归档到统一文档根目录对应轮次的 `acceptance/` 或独立的 `supplement-NN/`，复核原件哈希、归档路径与候选 SHA，再输出结论并停止，等待用户将结论转交开发 Session。

## 7. FAIL / BLOCKED 后的修复轮次

- 开发 AI 收到独立报告后核对 `stageId`、`baselineSha`、失败 `candidateSha`、问题编号与原始复现证据。
- 以失败候选为修复起点（或已有同阶段后代），保持当前阶段 BASE 不变，仅修复当前问题及必要回归；不提前实施下一阶段。
- 优先新增或保留能够复现原问题的回归测试；不要改变原始独立验收标准。
- 修复产生新的 commit SHA，记录 `previousCandidateSha=OLD`，新的 `candidateSha=FIXED`，并核对：

```sh
git merge-base --is-ancestor BASE FIXED
git merge-base --is-ancestor OLD FIXED
git diff --stat OLD FIXED
git diff OLD FIXED
```

- 验收 AI 使用新独立工作树，先以原始失败用例复验（必要时在旧候选复现失败、新候选证明通过），再执行当前阶段全部强制回归。旧候选 PASS 不自动迁移到新 SHA。
- 仅环境阻塞、候选代码未变时，可以用同一 SHA 重新验收，递增 `reviewRound`；不要为了轮次编号制造无意义提交。
- 如果修改影响已通过阶段的安全、协议或业务行为，必须执行对应跨阶段回归，必要时重新验收受影响阶段；祖先关系本身不能证明行为没有回归。

## 8. 门禁与下一阶段准入

| 验收状态 | gateExitCode | nextStageAllowed | 后续动作 |
|---|---:|---|---|
| PASS | 0 | true | 只允许用户指定的下一阶段；RF-04 PASS 为最终交付门禁 |
| FAIL | 1 | false | 开发 Session 修复，生成新候选并复验 |
| BLOCKED | 2 | false | 解决环境、权限、SHA 或证据缺口，再复验 |

- PASS 必须满足验收任务书中本阶段全部强制项、无阻塞缺陷、无未执行强制项。开发自测成功、存在测试代码、历史 PASS、跳过真实测试均不能代替独立验收。
- 同时存在已确认失败和环境阻塞时，结论为 FAIL，并列出尚未验证的项目。
- `gateExitCode` 是约定的判定值；若实际执行 Stage Gate 脚本，必须记录真实命令、真实退出码及输出文件，不能虚构脚本执行记录。
- 下一阶段从独立 PASS 的候选 SHA 开始。合并到 main 不是阶段通过的必要条件；报告提交或 merge commit 不会自动成为已验收 SHA。
- 验收通过不等于授权自动开始下一阶段，也不等于授权 push/merge/tag；收到用户明确的下一阶段任务后再执行。

## 9. 交接记录与目录

两个 Session 使用用户原始工作区内的 `docs/refactor/`。先查看 `README.md` 及阶段索引，再按实际 `stageId`、验收轮次和完整候选 SHA 归档。阶段方案和缺陷台账位于阶段目录，实施与验收分别进入对应轮次的角色目录。

```text
AGENTS.md
docs/refactor/
  README.md
  baseline.md
  ag-ui-refactor-implementation.md
  ag-ui-refactor-acceptance.md
  governance/
    v1.0/
    document-storage-migration.md
  RF-01/
    stage-summary.md
    defect-register.md
    migration-manifest.json
    rf-01-closure-plan.md      # 经授权实际形成方案后才创建
    round-01/
      development/
      acceptance/
    round-02/
      development/
      acceptance/
      supplement-01/
    round-03/ ... round-06/
  RF-02/ ...
  RF-03/ ...
  RF-04/ ...
```

每个阶段、每轮验收、每次补充验证独立存放。同一轮的补充验证使用独立的 `supplement-NN/`，不覆盖首份报告、门禁或失败证据。历史原件保持字节不变。旧绝对路径通过迁移清单和索引映射，缺失材料在索引中标记。正式原件、门禁和敏感证据归档在相应目录的 `local-evidence/` 下。可公开的派生摘要与原始门禁明确区分。迁移采用先复制、再校验的顺序。清理原件须另获用户授权。

开发交接 JSON 至少包含（以下仅是模板，不是实际结果）：

```json
{
  "stageId": "RF-01",
  "status": "READY_FOR_REVIEW",
  "baselineSha": "<actual baseline>",
  "candidateSha": "<actual candidate>",
  "previousGateSha": null,
  "previousCandidateSha": null,
  "implementationReport": "docs/refactor/RF-01/round-01/development/local-evidence/implementation.md",
  "completedTaskIds": [],
  "testSummary": {},
  "unverifiedMandatoryItems": [],
  "knownIssues": [],
  "evidenceLocations": [],
  "independentAcceptanceRequired": true
}
```

验收门禁 JSON 沿用验收任务书的固定格式（以下仅为字段模板；实际必须填写所有本阶段 A 编号及真实证据）：

```json
{
  "stageId": "RF-01",
  "reviewRound": 1,
  "baselineSha": "<actual baseline>",
  "candidateSha": "<actually tested candidate>",
  "previousGateSha": null,
  "status": "BLOCKED",
  "gateExitCode": 2,
  "nextStageAllowed": false,
  "nextStageId": null,
  "acceptanceReport": "docs/refactor/RF-01/round-01/acceptance/local-evidence/acceptance.md",
  "mandatoryChecks": [],
  "blockingIssues": [],
  "closedIssues": [],
  "notRunMandatoryChecks": [],
  "knownLimitations": [],
  "evidenceLocations": []
}
```

不要将模板中的空数组、状态或占位 SHA 当作执行结果。RF-04 PASS 时 `nextStageAllowed=true`、`nextStageId=null`，只表示四阶段重构门禁完成。

### 9.1 冻结文件与有限文档格式例外

1. **冻结前检查。** 在新阶段方案批准、验收清单冻结或锁定文件哈希前，检查待冻结文件的换行符、尾随空格和生效的 Git 属性（包括 `text`、`eol` 与 `whitespace`），执行适用的 `git diff --check`。先解决可以安全修正的格式问题，再核实最终文件内容、Git 中的对应字节和 SHA-256，随后执行批准和冻结。
2. **冻结后保护。** 批准及哈希冻结后保持原件字节级完整性。不得为消除格式诊断重新格式化历史原件、自行重新冻结或改变历史候选和门禁。确需调整冻结内容时，按既有规则取得用户明确批准，另记变化和影响，保留原版本。
3. **例外登记。** 仅当格式问题在冻结前已经存在、文件与批准原件字节及 SHA-256 一致、完整原始诊断可核实且未获例外的差异检查通过时，用户方可明确批准有限文档例外。例外仅限纯文档格式，生产代码、测试、构建依赖及验收语义仍按原规则执行。记录 `stageId`、仓库相对文件路径、准确位置、差异类型、文件 SHA-256、原始 Git 诊断、批准时间、适用候选的完整 SHA 或明确候选范围，以及例外失效条件。
4. **候选范围与延续。** 用户可明确授权某项例外适用本阶段后续候选。每轮开发和独立验收都须重新核对当前候选属于批准范围，同时验证文件字节、SHA-256、差异位置及原始诊断完全一致，并验证其他未获例外路径。在上述条件与授权期限内，可引用原批准。任一条件变化、超出候选范围或批准被撤回时，原例外失效，需重新申请。不得自动扩大至其他位置、文件、格式问题或阶段。
5. **结果记录。** 保留全量 `git diff --check` 的实际退出码和原始输出。报告分列全量原始结果、已批准例外及其适用范围、未获豁免差异检查的实际结果和综合治理判定。经批准接受的非零退出码仍按实记录。

本节从后续阶段起使用。RF-01、RF-02 继续以各自冻结规范、历史批准及正式门禁为准。本节不改变功能、安全、协议、独立验收或 Git 阶段准入要求。

## 10. Git 操作权限与禁止事项

在用户授权当前实施任务、并且环境允许写入的前提下，开发 AI 可以创建自己的本地分支/worktree、暂存任务相关文件、生成本地候选 commit；验收 AI 可以创建独立验收 worktree、执行只读 Git 查询和保存独立验收证据。

- **远程 push、创建或移动 tag、合并到 main、删除分支/工作树、修改远端配置**须有用户明确授权；不得自行将候选合并或发布。已获授权 push 时使用正常非强制 push，并核对远端实际 commit SHA 与候选一致；远端拒绝时报告，不能改用 force。
- 禁止擅自使用 `git reset --hard`、`git clean -fd` / `-fdx`、`git checkout -- .`、`git restore .`、`git stash`、`git branch -D`、`git worktree remove --force`、`git push --force` / `--force-with-lease` 等可能丢失数据、覆盖状态或改写历史的操作。
- 禁止擅自修改已封存或已通过验收的提交（包括 amend、rebase、squash），禁止用新的 SHA 冒充旧门禁候选。需要改动时创建普通后续提交并重新验收。
- Git fetch 是在授权仓库访问范围内获取对象的操作，不等于切换/合并当前分支。不要使用 `git pull` 自动改变工作树基线；先获取、检查，再按精确 SHA 工作。
- 如两个 Session 处于不同机器，候选无法共享时先报告可达性问题，由用户授权 push 到临时分支或通过 bundle 交接；不得把无法检出的代码标为已验收。
- 不为使工作树看起来干净而删除不明文件。不能安全完成 Git 操作时，停止相应操作、保留现场并报告 BLOCKED。
- 完整模型请求、SSE trace、认证信息、内网地址、未脱敏日志、业务数据及其原始证据不得提交至公开仓库。原件存入 `local-evidence/`，并用 Git 忽略规则保护。含本地绝对路径的迁移清单同样仅保存在本地。提交前按明确路径核查可公开的规范、索引、报告和门禁摘要。
- 文档治理提交与候选提交分离。治理文档不改变历史候选、阶段基线或独立门禁。任何验收标准调整须单独获得用户明确批准。

## 11. 会话结束检查

开发 AI：确认当前阶段、基线及最终候选 SHA、实际自测状态、工作树状态和未解决事项。确认实施报告、交接 JSON 及必要证据已归档到统一文档根目录，路径可访问，摘要与原件可以对应。只输出 READY_FOR_REVIEW 或 BLOCKED；不得提前进入下一阶段。

验收 AI：确认实际测试 SHA 与收到候选一致、测试证据完整、所有强制项状态已记录、退出码与门禁一致、没有修改候选生产代码。结束前检查归档目录、原件哈希、补充验证位置以及开发 Session 所用的绝对文档根路径。输出 PASS / FAIL / BLOCKED 后停止。

**唯一阶段准入依据是针对精确候选 SHA 的独立 PASS 门禁。分支名、最新 HEAD、开发者声明以及测试报告文件自身的 commit 均不是替代依据。**
