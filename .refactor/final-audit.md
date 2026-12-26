# JustGDiary 收尾一致性审计（只读）

- 审计时间：2026-12-26（Asia/Shanghai）
- 仓库：`/Users/cov/JustGDiary`（分支 `main`）
- 审计时 HEAD：`3950372ba43db09faac17afde2ef75af2dfc0777` `docs: record B1 optimization result`
- 对比基线：`6a77acf^` = `5222bba` `docs: record successful 2.0.9 automated publish`
- 审计方式：只读检查（源码、文档、Git 对象、构建与测试命令），**未修改生产代码、测试、配置和依赖**。本轮只新增本文件，然后更新 `.refactor/STATE.md`；两者分别以 `docs: add final refactor audit` 与 `chore: update refactor state` 提交。
- 说明：下文所有 Git 状态、提交计数与指标以审计开始时的 HEAD `3950372` 为准（不含本轮新增的两个文档提交）。四份子审计的完整细节与原始日志在 `/tmp/jdfinalaudit/`（临时目录，不入库）；本文件是最终结论汇总。

## 0. 结论摘要

1. **构建与测试通过**：指定命令 `./gradlew :app:assembleDebug :app:testDebugUnitTest --console=plain` 首次运行为 **BUILD SUCCESSFUL**（49 tasks 全部 up-to-date，501ms，未实际执行测试）；为确认真实结果追加 `--rerun-tasks` 全量重跑 **BUILD SUCCESSFUL in 37s**，**87 suites / 754 tests，0 failures / 0 errors / 0 skipped**。启动本机既有 AVD `Pixel_10_Pro`（API 37）后重跑 `:app:connectedDebugAndroidTest` 也 **BUILD SUCCESSFUL**：**7 tests / 0 failures / 0 errors / 0 skipped**（4 个测试类）。
2. **Git 干净、无提交遗漏**：审计开始和结束时 `git status --porcelain=v1 --untracked-files=all` 均为空，`git diff --check` exit 0。`6a77acf^..HEAD` 共 **54** 个提交（含清理首提交 `6a77acf`；`6a77acf..HEAD` 为 53 个），其中 refactor 19 / test 4 / perf 2 / fix 1 / docs 5 / chore 23。STATE 引用的 31 个唯一短 hash 全部可解析且在范围内；19+4+2+1 个代码/测试/优化提交全部有记录，未发现代码/测试/优化提交遗漏。
3. **维护文档一致性：范围内 0 个过时引用**。README、AGENTS、docs/**（20 个文件）的 42 条本地链接、18 个类型名、6 个 Gradle task、7 个工具、配置键均与当前代码一致；`python3 tools/verify_docs.py` PASS。`CLAUDE.md` 与 `.claude/skills/*/SKILL.md` **不存在**，也未被引用（无历史）。范围外补充：**11 处生产代码注释引用了已移除的设计文档**（`docs/design-system.md` 等，见 §3.5），未修改。
4. **遗留物：无整文件未使用、无 TODO/FIXME**。测试专用钩子 7 项、仅测试/零引用兼容委托 8 个、旧常量别名 19 个（7 保留 / 12 可选清理）、零引用声明 23 个；均已分类为“保留”或“可选清理”，本轮**未删除任何东西**。没有发现生产代码误用测试钩子。另有 2 个旧遗留/潜在缺陷被单独标出：`flushEditorDraft` 无调用方、`Lunar.clearCache` 无调用方（见 §4.7、§6.5）。
5. **清理前后对比（生产 Kotlin = `app/src/main/**/*.kt`）**：**129 → 157 个文件（+28）**；**34,216 → 34,721 行（+505，+1.48%，`wc -l` 含空行/注释）**；新增 28 个文件、删除 0 个。原最大文件 `EditorTextArea.kt` 1,676 → 371（#1 → #30），当前最大文件为 `EditorSpans.kt` 1,106；无新增文件进入 Top 10。
6. **STATE 中仍未处理的主要项**：`ensureChannel` 异常传播与 `snapshotDatabaseTo` 的 `VACUUM INTO` 异常未包装是 STATE 明写的两个“待人工确认”行为差异（**最优先需要人工决定**）；X1–X6 是既定不碰边界（只有 X1 有定义，X2–X5 定义已丢）；S7/U5/U6/U7/U9 待人工确认（无范围描述）；S4 第二阶段未获授权；E1 方案 B 与 22 个性能候选未实施/暂停；另有 10 类未测项、2 份丢失报告、FTS 表缺失 repair 的已知例外等。**“低优先候选”在仓库与全部 git 历史中查无字面来源，无法确认所指**（见 §6.4）。
7. **没有自行修复任何问题**：本轮只记录；所有“可选清理”和“待人工决定”都保留原状。若要求“无任何待确认行为差异”才算收尾，需先答复 §6.1 的 D1、D2 两项；构建、测试、Git、文档层面没有阻塞项。

---

## 1. 构建与测试

### 1.1 指定命令与确认性重跑

使用项目约定的 `JAVA_HOME`（`/Applications/Android Studio.app/Contents/jbr/Contents/Home`）执行：

| # | 命令 | 结果 |
|---|---|---|
| 1 | `JAVA_HOME=... ./gradlew :app:assembleDebug :app:testDebugUnitTest --console=plain` | **BUILD SUCCESSFUL in 501ms**；`49 actionable tasks: 49 up-to-date`。上游缓存已是最新，因此这一次**没有实际执行测试**，仅确认任务成功。 |
| 2 | 同命令追加 `--rerun-tasks`（用于取得真实最终结果） | **BUILD SUCCESSFUL in 37s**；`49 actionable tasks: 49 executed`。测试结果 XML：**87 suites / 754 tests / 0 failures / 0 errors / 0 skipped**。debug APK 重生成：`app/build/outputs/apk/debug/app-debug.apk`，38,038,258 字节。 |

- 统计方法：解析 `app/build/test-results/testDebugUnitTest/*.xml` 的 `tests/failures/errors/skipped` 求和；`87` 个 suite 文件，`754` 个用例，与 STATE 最近一次记录（87 suites / 754 tests）一致。
- 构建只有非阻断 warning：生产侧 `EditorCardAccessibilityHelper.kt` 的 `setBoundsInParent` deprecated 等警告、`EditorScreen.kt:655` 的 “when 表达式永远不等于 null” 警告；测试侧多个 `createComposeRule` deprecated 警告。**没有 error**；本轮未处理 warning。
- 证据：`/tmp/jdfinalaudit/gradle-main.log`、`gradle-rerun.log`。

### 1.2 connectedDebugAndroidTest（已重跑）

- 开始时 `adb devices` 为空（**没有正在运行的设备/模拟器**）。本机存在既有 AVD `Pixel_10_Pro`，因此启动该 AVD（无窗口、SwiftShader）后再跑；设备属性：**Android 17 / API 37**，`sdk_gphone64_arm64`，1280×2856。
- 命令：`./gradlew :app:connectedDebugAndroidTest --console=plain` → **BUILD SUCCESSFUL in 7s**（72 actionable tasks: 2 executed, 70 up-to-date；`compileDebugAndroidTestKotlin` 与 `connectedDebugAndroidTest` 实际执行）。
- 结果（`app/build/outputs/androidTest-results/connected/debug/TEST-Pixel_10_Pro(AVD) - 17.xml`）：**7 tests / 0 failures / 0 errors / 0 skipped**，来自 4 个类：
  - `LaunchIntentInstrumentedTest`（3）：notification editor link asks for today；search shortcut link asks for the search tab；editor with day key opens that day
  - `MainActivityInstrumentedTest`（1）：app launches to the journal home
  - `DiaryRepositoryInstrumentedTest`（2）：deleting a day removes its blocks；a block round trips and is searchable
  - `EditorDraftStoreInstrumentedTest`（1）：draft survives process-like save and load
- 审计结束后已关闭该模拟器（审计开始时并无运行中的模拟器）。证据：`/tmp/jdfinalaudit/gradle-connected.log`、`emulator.log`。

---

## 2. Git 状态与提交完整性

### 2.1 工作区

| 检查 | 结果 |
|---|---|
| `git rev-parse HEAD` / 分支 | `3950372ba43db09faac17afde2ef75af2dfc0777` / `main` |
| `git status --porcelain=v1 --untracked-files=all`（开始、构建后） | 空（干净） |
| `git diff --check` | 无输出，exit 0 |
| `git diff --cached --check` / `git diff HEAD` | 空 / exit 0 |
| 未跟踪临时文件 | **无**（审计结束再查仍为空） |

- “无未跟踪临时文件”指非 ignored 的仓库内文件。`--rerun-tasks` 编译期间曾短暂出现未跟踪的 `.kotlin/sessions/kotlin-compiler-*.salive`，编译会话结束后自动消失，最终 `git status` 为空；这不是遗留物。
- ignored 文件是常规本机构建/IDE 产物（`build/`、`app/build/`、`.gradle/`、`.idea/`、`.kotlin/errors`、`local.properties`、`.env`、`keystore.properties`、`signing/`、`tools/__pycache__` 等），不属于本轮清理范围；未发现散落的 `*.orig` / `*.rej` / `*.bak` / `*.tmp` 等临时文件。

### 2.2 提交数量（从清理开始）

- 口径：**清理首提交为 `6a77acf chore: remove dead code`**（14 files changed，−220 行）；比较基线 `6a77acf^` = `5222bba`。
- `git rev-list --count 6a77acf^..HEAD` = **54**（含 `6a77acf`）；`git rev-list --count 6a77acf..HEAD` = **53**。
- 54 个提交全部线性（0 merge）、0 空提交、全部带 type 前缀；按 type：**refactor 19 / test 4 / perf 2 / fix 1 / docs 5 / chore 23**（`6a77acf..HEAD` 仅 chore 少 1）。日期：2026-12-25 23 条、2026-12-26 31 条。
- `main` 领先 `origin/main` **54** 个提交（`origin/main` 仍为基线 `5222bba`，未推送；只读审计未 push）。另有一条 2026-09-27 的旧 stash，与本次清理无关。

### 2.3 是否有遗漏

- **无代码/测试/优化提交遗漏**。STATE 中 31 个唯一短 hash（101 处出现）全部唯一解析成功、均为 HEAD 祖先且位于 `6a77acf^..HEAD`；无悬空或歧义 hash。19 个 refactor、4 个 test、2 个 perf、1 个 fix 都有 hash 记载；第一张“已完成步骤与 commit”表 21 行 = 19 refactor + 2 个测试准备，与 Git 历史一致。
- 未被 STATE 按 hash 提及的 23 个提交 = **20 个 chore 状态提交 + 3 个 docs 报告提交**（`b7b4927`、`4ffd487`、`3950372`），都属于“提交本身修改 STATE/报告、无法把自身 hash 写入自身”的自引用提交；其中无代码或测试提交，**不是工作遗漏**。
- 工作区无未提交/未推送工作以外的遗留；`.refactor/final-audit.md` 是本轮唯一新增文件。

### 2.4 发现的小瑕疵（不阻断，未修复）

1. **STATE 的“单独 chore 持久化”约定最后三步未严格执行**：`b7b4927 docs: record E1 optimization result`、`4ffd487 docs: record B1 import index preparation`、`3950372 docs: record B1 optimization result` 三个 docs 提交都同时修改了 `.refactor/STATE.md` 与 `performance-baseline.md`；`f814b75 chore: update refactor state` 也同时追加了报告 §10.6。与 STATE 第 5 行“本文件由单独的 `chore: update refactor state` 提交持久化”不完全一致。**本轮按用户要求把 final-audit 与 STATE 更新分成两个提交。**
2. **STATE“报告持久化状态”的 hash 清单不完整**：列了 `b7477fe`、`2c0b736`、`8626b25`、`daf0ae6`、`5b900f2`、`0f9a672`，但实际修改过 `performance-baseline.md` 的提交是 `b7477fe`、`2c0b736`、`b7b4927`、`f814b75`、`4ffd487`、`3950372`（漏 4 个、混列 4 个只改代码/测试的提交）。属于可追溯性小瑕疵（该清单也可能本意是“相关提交”）。
3. **范围级空白检查有 1 处尾随空白**：`git diff --check 5222bba..HEAD` 报 `.refactor/performance-baseline.md:505`（`b7b4927` 引入，行尾两个空格）；**当前工作区 `git diff --check` 是干净的**，生产 `app/src/main` 无尾随空白。可选清理，本轮不改。
4. **历史 STATE 文本自相矛盾**：`STATE:162,170,181,189,197` 仍写“索引版本在 merge 事务提交前写入/原子性缺口未修”，但 `STATE:301-304`（`5b900f2`）与当前代码表明已修（`DiaryBackupMerger.kt:119-135`），历史阶段记录未加“已修”指针。可读性/留档问题，不影响实际状态。
5. `6a77acf` 缺少对应报告、验证与回滚记录；`8e6f3c6` 检查点未单独记录构建/测试（`STATE:53-54` 已说明），无法追溯，不是回归。

---

## 3. 文档一致性审计

### 3.1 范围与方法

- 范围（20 文件 / 685 行）：`README.md`、`AGENTS.md`、`docs/README.md`、`docs/architecture.md`、`docs/app-current-state.md`、`docs/screens/{home,diary,footprint,search,settings}.md`、`docs/landscape-and-foldables.md`、`docs/release.md`、`docs/update-source-mirror.md`、`docs/release-notes/2.0.9.md`、`docs/ui-audit/2.0.4..2.0.9/release-verification.txt`（6 个纯文本）。
- 方法：通读全部文件；抽取 45 条 markdown 链接、270 处行内代码（151 个唯一 token），对路径、类/符号、命令、Gradle task、脚本参数、配置键（gradle property、BuildConfig、SharedPreferences、manifest「权限/入口、intent extra、备份/更新 manifest 字段、版本/格式常量等）逐项在代码、资源、构建脚本、脚本 argparse 中反查；对历史记录类文档与 tag、构建产物、证书指纹做抽查；运行只读的 `python3 tools/verify_docs.py`（运行前已确认脚本无写操作）→ `Documentation/configuration checks passed`，exit 0。
- 也单独确认 `CLAUDE.md` 与 `.claude/skills/*/SKILL.md`：**不存在**；`git log --all` 无历史；仓库文本与文档中无引用（`AGENTS.md` 是唯一代理指南）。无需按“缺失文档”处理。

### 3.2 过时引用结果：**0 项**

在要求范围内未发现不存在的本地路径/链接、被改名类或符号、失效命令/参数、失效配置键、与当前版本/格式常量不符的现行声明。已核对的具体类别：

- 42 条本地 markdown 链接全部存在（与 `verify_docs.py` 一致）；3 条外部链接中 issue #31 已联网确认标题匹配，2 条阿里云参考链接只确认存在、未读正文。
- 18 个被文档点名的 Kotlin 类型/单例全部存在：`HomeViewModel`、`DiaryRepository`、`ContentDocument`、`ContentPart`、`WritingStatsAggregator`、`FootprintLayoutStore`、`PageHeader`、`SettingsViewModel`、`SettingsStore`、`JustDiaryMigrations`、`JustDiarySchema`、`AdaptiveLayout`、`OssV4Signer`、`OssCredentialStore`、`UpdateManifest`、`UpdateSource`、`GitHubReleaseUpdater`、`ReleaseDownloadWorker`。
- 6 个 Gradle task 与 7 个当前工具脚本均存在：`:app:assembleDebug`、`:app:testDebugUnitTest`、`:app:connectedDebugAndroidTest`、`:app:assembleRelease`、`:app:bundleRelease`、根 `publishRelease`；`tools/verify_docs.py`、`verify_release_apk.py`、`verify_sqlite_schema.py`、`verify_backup_contract.sh`、`publish_release.py`、`make_update_manifest.py`、`test_publish_release.py`。
- 配置/常量一致：`version.properties` = 2.0.9 / 23；`applicationId com.cov.justdiary`、minSdk 33 / targetSdk 36 / compileSdk 37、JDK 17；SQLite schema v6、正文 `ContentDocument.CURRENT_VERSION = 3`、备份 `formatVersion 2` / `encryptedMirrorCredentials` / PBKDF2 210,000 + AES-256-GCM；`justdiary.updateManifestUrl` 与 `JUSTDIARY_UPDATE_MANIFEST_URL` 的 local 优先规则；签名/发布环境变量、`.env` 发布凭据说明、`publishRelease -PnotesFile` 的依赖与 `--skip-tests --skip-build` 行为；CI workflow 的步骤与设备测试描述等均与当前实现一致。
- 历史记录抽查：2.0.4–2.0.9 各 tag 的 `@Test` 数（660/676/704/711/712/720）与 ui-audit 记录一致；2.0.9 APK/AAB 的大小与 SHA-256、当前签名证书指纹与 ui-audit 记录一致；`v2.0.9` 本地/远端 tag 一致（`46fffe0`）。

### 3.3 不判为“过时”的边界项（避免误改）

| 文件:行 | 内容 | 说明 |
|---|---|---|
| `docs/ui-audit/2.0.4/release-verification.txt:13` | `verify_backup_interop.sh` | 历史记录里的旧名（原文有 “then named …” 注记）；现名 `tools/verify_backup_contract.sh`。不要改旧记录。 |
| `docs/release-notes/2.0.9.md:19`、`docs/ui-audit/2.0.9/release-verification.txt:11` | 720 tests | 2.0.9 tag 时点值（实测 tag v2.0.9 为 720 个 `@Test`）；HEAD 已 754。历史快照，不是错误。 |
| `docs/update-source-mirror.md` 中的 2.0.6/2.0.5 与示例 bucket | 示例数据 | 正文写明“示例”；当前实际配置在 `local.properties`。 |
| `docs/update-source-mirror.md:167-169` | 3 个未勾选的手动待办 | 与 ui-audit “Manual pass: pending” 自洽，属外部/手动验证，无法从仓库核实。 |
| `docs/release.md:24,30` | 以 `docs/release-notes/2.0.9.md` 为示例命令 | 该文件存在，对当前版本有效。 |

### 3.4 无法核实项（静态/外部，不等于错误）

- 外部环境：阿里云 OSS 行为、RAM 用户 `JustDiaryPublisher` 与策略、费用、GitHub Release 线上资产 digest、`gh` 登录、CI 实际运行、历史 APK/AAB 文件重算；2.0.9 手机端升级与加密备份口令恢复（ui-audit 记为 pending）。
- 运行时行为：`docs/screens/*` 的手势、读屏、动画、窗口状态保持、SAF/Photo Picker、网络回退等只做了静态代码对照，未逐项在设备上验收。
- 历史测试“0 failures/errors”未按 tag 重跑（本轮仅重跑 HEAD 的 JVM 与 connected 测试）。
- `verify_docs.py` 只覆盖本地链接存在性与少量发布/更新器配置标记，**PASS 不能代表符号、命令参数、行为描述全部正确**；本报告另外做了 §3.1 的反查。

### 3.5 范围外补充：生产注释仍引用已移除的设计文档（未修改）

要求范围之外，生产源码/resource 注释中有 **11 处、7 个目标**引用当前 `docs/` 下不存在的设计文档；这些文档曾位于 `docs/android-design/` 等历史目录（Git 历史可见），现在仓库已不跟踪，`docs/README.md` 说明历史设计草案不作为当前实现说明。若清理，宜改注释或指向当前文档；本轮只列出：

| 位置 | 引用的缺失文档 |
|---|---|
| `ui/root/AppTab.kt:15`、`ui/diary/BlockGeometry.kt:24` | `01-design-system.md` |
| `ui/components/Components.kt:131` | `03-home.md` |
| `ui/diary/EditorFormatActions.kt:16` | `04-diary.md` |
| `ui/components/Components.kt:251`、`ui/settings/SettingsFormat.kt:46` | `05-search-footprint-settings.md` |
| `ui/home/CalendarLayout.kt:357` | `docs/adaptive-layout-plan.md` |
| `ui/theme/Theme.kt:24` | `docs/animation-and-accessibility.md` |
| `ui/components/Components.kt:321`、`service/DateFormats.kt:20`、`res/values/date_formats.xml:4` | `docs/design-system.md` |

（路径前缀为 `app/src/main/java/com/cov/justdiary/` 或 `app/src/main/`。）归类：**可选清理（注释文档卫生）**。

---

## 4. 遗留物审计（生产代码）

### 4.0 范围与方法

- 范围：`app/src/main/**/*.kt`（157 个文件，529 个顶层声明）为主；调用方核对覆盖 `app/src/test/**`、`app/src/androidTest/**`、`AndroidManifest.xml`、`res/**`、`app/build.gradle.kts`；也回看本轮 19 个 refactor 提交以区分“本轮特意保留”与既有门面。
- 方法：只读静态引用分析（先剥注释再按标识符边界计数，低引用候选逐个人工复核；原始 JSON 在 /tmp）；未编译/未运行测试（构建由本审计主流程另行完成）。
- 限制：无法证明反射、`Class.forName`、外部消费者等；所有“可选清理”都需人工确认，**不得直接删除**，尤其测试依赖项。
- 分类口径：**保留** = 生产仍依赖 / 公开契约 / 测试依赖但有意保留 / 历史兼容 / 未授权清理；**可选清理** = 仅测试钩子、仅测试或零引用的旧入口/别名/声明、过时注释。

### 4.1 分类计数

| 主题 | 保留 | 可选清理 | 说明 |
|---|---:|---:|---|
| 测试专用钩子 / 仅测试支撑 API | 0 | 7 | 另 9 项正常 DI/可测性 seam 属正常注入，保留（见 §4.2 末） |
| 兼容委托 / 旧入口 | 41 | 8 | 共 49 个入口 |
| `typealias` | 2 | 0 | 1 个兼容 shim + 1 个普通内部别名 |
| 旧常量别名 | 7 | 12 | 共 19 个；6 个零引用、6 个仅测试 |
| 未使用文件 | 0 | 0 | 157 个文件都有 main/Manifest 引用（1 个 Manifest-only） |
| 零引用声明（去重） | 0 | 23 | 4 顶层 + 10 其他常量 + 9 成员函数 |
| TODO/FIXME/XXX/HACK | 0 | 0 | 无；另 `@Deprecated` 1、`@Suppress` 7、`@OptIn` 9 均保留 |
| 过时/误导性注释 | 0 | 6 | 见 §4.7，多数与零引用声明重叠 |

### 4.2 测试专用钩子（7 项，均“可选清理”，未删）

| ID | 位置 | 内容 / 证据 | 分类与说明 |
|---|---|---|---|
| TH-01 | `data/DiaryRepository.kt:53-56`（`internal var afterRebuildBeforeCommitForTest`）、`:317` 透传；`data/DiaryBackupMerger.kt:28,126` | merge 事务内、索引重建后、commit 前执行测试回调。**main 无 setter**；测试 20 处赋值、10 个用例（`DiaryBackupMergeContractTest.kt` 4 个 + `DiaryImportSearchIndexContractTest.kt` 6 个），用于注入回滚、断言提交前 `searchIndexReady=false`、统计/断言 rebuild 调用 | **可选清理（仅测试钩子）**。为 `5b900f2` 原子性验证特意加；删需替换故障注入方案。**当前测试强依赖，不可直接删。** |
| TH-02 | `ui/diary/EditorTextState.kt:517-520` `setComposingForTest` | 测试直接设置 composing；main 仅声明；测试 4 处（`EditorStateTest.kt:331,335`、`EditorSelectionStateLinesEquivalenceTest.kt:367,377`） | 可选清理，风险低但涉及 2 个测试文件 |
| TH-03 | `ui/home/HomeViewModel.kt:30-32,164-172` `injectedDayLoader` | 测试注入日记加载；生产 factory 不传，默认 null；测试 1 处（`HomeViewModelTest.kt:94`） | 可选清理（仅测试分支） |
| TH-04 | `ui/theme/DesignTokens.kt:148-149` `TypeSize.editorLadder` | 往返不变量测试用；测试 1 处（`DynamicTypeMetricsTest.kt:172`） | 可选清理，纯数据别名 |
| TH-05 | `ui/theme/Type.kt:78-82` `JustDiaryTypography` | KDoc 称预览与测试用默认排版；测试 17 处（`DynamicTypeMetricsTest.kt:210-231` 附近） | 可选清理（仅测试/预览） |
| TH-06 | `ui/diary/EditorSpans.kt:988-989` `textWidthPx` | 测试用地址列宽度；测试 1 处（`LocationCardGeometryTest.kt:90`） | 可选清理，测试 getter |
| TH-07 | `service/DateFormats.kt:117-138` `dayStartLabel` | 旧“新一天开始时间”轮盘文案，仅旧文案格式测试保留，设置页已不用；测试 16 处（`DateFormatsTest.kt:89-98,137-142`） | 可选清理（旧 API）；如清需连带评估 6 个 `KEY_*` 与 2 份 `strings.xml` 的 `time_label_*` 资源 |

- **未发现生产误用测试钩子**：TH-01/02/03 的 main 调用均为默认值/生产路径，无 setter；`VisibleForTesting` / `TestOnly` / `TestSeam` / `testHook` 均 0 命中；`afterRebuildBeforeCommitForTest` 是本轮唯一新增的 hook。
- 另有 9 项**正常 DI/可测性 seam**（不是遗留钩子，保留）：`HomeViewModel.now`、`Lunar.LunarCalendarProvider`、`EditorDraftStore(root=…)`、`JustDiaryOpenHelper` 的 internal ctor、`StorageUsage.measureFiles`、`MediaStore.importImageSource`、`MonthFlowCanvas.visibleRows` 默认值、`SpannableEncoder.toSpannable` 的可选 style 参数、`DateFormats(locale, uses24Hour, template)` 构造。
- 本轮**没有**发现 `@VisibleForTesting`、`@RestrictTo` 等标注。

### 4.3 兼容委托 / 旧入口（49 个：41 保留 / 8 可选清理）

**保留（41 个）**（均为生产在用或公开契约入口；仅列名称与所属）：

- `AppSettingsApplier`（6）：`bootstrap`(:34)、`applyInitialNightMode`(:39)、`onForeground`(:44)、`commit`(:50)、`applyImported`(:58)、`appVersion`(:63) → 委托 AppBootstrap / PlatformAppearance / SettingsEffectExecutor / AppInfo；main 全部在用。
- `SettingsViewModel`（10）：`onForeground`、`refreshStatus`、`onLocationPermissionResult`、`onNotificationPermissionResult`、`exportTo`、`stageImport`、`cancelImportPrompt`、`onImportModeChosen`、`submitImportCredentialPassphrase`、`consumeAlert`（`:173–291`）→ applier / SettingsStatusProbe / SettingsBackupCoordinator；UI 与测试在用。
- `DiaryPageViewModel`（14）：`onEditorDraftChanged`、`onCleared`、`setSearchVisible`、`onSearchTextChange`、`stepHit`、`consumeScrollTarget`、`captureLocationCard`、`openSharePanel`、`dismissSharePanel`、`notifyNoShareApp`、`notifyTextCopied`、`shareDiary`、`saveShareToGallery`、`consumeMessage`（`:132–561`）→ draft/search/location/share 协作者；公开 VM API，UI 在用。
- `DiaryRepository`（6）：`searchIndexReady`(:76)、`ensureSearchIndex`(:78)、`rebuildSearchIndex`(:230)、`snapshotDatabaseTo`(:290)、`rawBlocksForBackup`(:294)、`mergeBackupDatabase`(:301) → DiarySearchIndex / DiaryBackupSnapshot / DiaryBackupMerger；公开入口（`rebuildSearchIndex` 仅测试，但属既有公开维护入口、含锁包装，故保留）。
- `ReminderScheduler`（2）：`ensureChannel`(:41)、`canPostNotifications`(:46)；生产在用。
- `ReleaseDownloadWorker`（2）：`input`(:53)、`releaseFrom`(:55)；SettingsUpdateController 与测试在用。
- `BackupService.exportBackup`（1，`:72-80`）：保留入口并含 `ensureSearchIndex` 前置与 `withContext(IO)`，按公开 API 保留。

**可选清理（8 个）**：

| ID | 位置 | 转发/调用方证据 | 分类与风险 |
|---|---|---|---|
| C-O01 | `ui/settings/SettingsViewModel.kt:287` `runImport` | → `SettingsBackupCoordinator.runImport`；仅测试 `SettingsImportRobolectricTest.kt:124` | 可选清理（仅测试的旧公开入口）；需同步改测试 |
| C-O02 | `ui/diary/DiaryPageViewModel.kt:137` `flushEditorDraft` → `DiaryDraftController.kt:82` | **全仓零调用**；KDoc 却称“Activity 进入后台前”调用；`STATE:112` 也记“仍未新增调用点” | **可选清理 + 潜在缺陷**：保留会误导；是否接线或删除需人工决定（见 §4.7） |
| C-O03 | `service/ReminderScheduler.kt:144-146` 顶层 `buildReminderNotification` | 仅测试 `ReminderNotificationRobolectricTest.kt:26,39,56`；main 用 `ReminderNotifier` | 可选清理（STATE 特意保留的 Robolectric 兼容入口）；删需改测试 |
| C-O04 | `service/UpdateManifest.kt:64-65` `allowedDownloadHosts` | 仅测试 `UpdateManifestTest.kt:108` | 可选清理（纯转发，仅测试） |
| C-O05 | `service/UpdateManifest.kt:67-69` `requireTrustedDownloadUrl` | **全仓零引用**；`UpdateManifest.parse` 已直接走 `UpdateUrlPolicy` | 可选清理（最明确的无用入口） |
| C-O06 | `service/UpdateManifest.kt:71-73` `requireTrustedGitHubDownloadUrl` | 仅测试 `UpdateManifestTest.kt:134,136,139` | 可选清理（纯转发，仅测试） |
| C-O07 | `service/UpdateManifest.kt:75` `sourceFor` | 仅测试 `UpdateManifestTest.kt:145,146,149` | 可选清理（纯转发，仅测试） |
| C-O08 | `ui/home/CalendarLayout.kt:575` `fullMonthGridRect(width,height)` 旧重载 | 仅测试 `CalendarLayoutTest.kt:317`；新重载在 `:389` 带 `headerH`，main 全用新签名 | 可选清理（旧签名兼容重载；非本轮解耦引入） |

**其他兼容面（未计入 49）**：

- `model/AppSettings.kt:56-57` 等处的 `dayStartHour` 字段/序列化/参数仍存在，但 `DateUtil.dayKeyForUtc` 已忽略它（固定本地零点）；调用点多、涉及旧备份 JSON，归 **保留（历史兼容，专项迁移需人工决定）**。
- `ui/home/HomeScreen.kt:110-116` 的 `onWrite` 默认值仅兼容旧调用点（唯一 main 调用已显式传）→ **可选清理（低优先）**。
- 既有门面（`SpannableBridge`、`EditorModel` 到 `EditorParagraphOps/EditorInlineOps/EditorLineOps/EditorPartsCodec` 的转发，`DiaryPageViewModel.importImage` 等）在本轮之前就存在且 main/tests 直接使用，不计为“本轮兼容委托”。
- 有意保留的旧数据/旧格式兼容（**不是清理候选**）：`SettingsStore.cleanupLegacyKeys()`（1.x 设置键）、`JustDiaryOpenHelper` 的 1.x 删表重建 clean break、`BackupManifestReader` 的旧 `jdiary_export/` 前缀兼容。

### 4.4 typealias（2 个，均保留）

| ID | 位置 | 内容 | 证据 / 判定 |
|---|---|---|---|
| T-01 | `service/GitHubReleaseUpdater.kt:31` | `typealias Release = com.cov.justdiary.service.Release` | S4 拆出顶层 `UpdateRelease.Release` 后的兼容 shim；仍被 SettingsUpdateController / ReleaseWorkData / ReleaseDownloadWorker / 测试大量使用；**保留**（`STATE:30` 明确保留；迁移是可选未来工作） |
| T-02 | `data/db/JustDiaryMigrations.kt:9` | `internal typealias JustDiaryMigrationStep = (SQLiteDatabase) -> Unit` | 普通内部类型别名，`JustDiaryMigrations` 与 `JustDiaryOpenHelper` 使用；**保留** |

### 4.5 旧常量别名（19 个：7 保留 / 12 可选清理）

**保留（7）**：

- `service/BackupService.kt:181` `MANIFEST_NAME`（`BackupPackageWriter.kt:58` 用）、`:183` `LEGACY_PREFIX`（`BackupService.kt:116` 用）。
- `service/ReleaseDownloadWorker.kt`：`KEY_SIZE`(:47)、`KEY_SOURCE`(:43)、`KEY_FILE`(:49)、`KEY_ERROR`(:50)、`KEY_DOWNLOADED`(:51) — `SettingsUpdateController` main 在用。

**可选清理（12）**：

- **零引用（6）**：`ReleaseDownloadWorker` 的 `CHANNEL_ID`(:38)、`NOTIFICATION_ID`(:39)、`KEY_VERSION_CODE`(:42)、`KEY_URLS`(:46)；`BackupService` 的 `DEFAULT_IMAGE_EXT`(:184)、`IMAGE_EXTENSIONS`(:185)。
- **仅测试（6）**：`ReminderScheduler.CHANNEL_ID`(:92)；`ReleaseDownloadWorker.KEY_TAG`(:40)、`KEY_VERSION`(:41)、`KEY_NOTES`(:44)、`KEY_URL`(:45)、`KEY_SHA256`(:48)。
- 这些均被 STATE 记为重构时特意保留的兼容面；删需同步改测试/公开 companion API，**人工决定，不立即删**。

另有 **12 个非别名的零引用常量**（可选清理）：`JustDiarySchema.SELECT_DAY_KEY_OF_DIARY`(:130)、`AppSettingsJson.BUSINESS_KEYS`(:60)、`DateUtil.ISO_DATE`(:149)、`ImageShareRenderer.BRAND_NAME`(:382)、`CalendarLayout` 的 `MINIMUM_ROW_HEIGHT`(:126) / `PORTRAIT_CELL_H`(:154) / `DAY_FONT_MAX`(:300) / `LUNAR_FONT_MAX`(:301)、`BackupService.BACKUP_EXTENSION`(:187) / `BACKUP_MIME`(:188)、`CalendarDayGrid.LUNAR_PROBE_TEXT`(:290)、`YearMonthMorph.FLOW_LUNAR_FONT_REF`(:736)。其中后两个与 §4.6 的顶层零引用声明重叠。设计常量（`CalendarLayout` 那批）文档详尽，建议先确认再动。

### 4.6 未使用文件 / 零引用声明 / TODO 标记

- **整文件未使用：0 个**。157 个 main `.kt` 中 156 个至少有一个顶层声明被另一 main 文件引用；`service/ReminderTimeChangeReceiver.kt` 由 `AndroidManifest.xml:76` 的 receiver 入口引用（Manifest-only，合法）。其余 128 个文件外部引用 ≥2，28 个新协作者/UI 壳仅 1 个引用（低引用属正常结构，不是未使用）。
- **高置信零引用声明 23 个**（全为“可选清理”）：
  - 顶层 4 个：`ui/diary/DiaryImagePreview.kt:92` 的旧单图 `DiaryImagePreview` Composable（同文件 `DiaryImageGalleryPreview` 仍有用）、`ui/theme/Color.kt:12` `BrandSeed`、`ui/home/CalendarDayGrid.kt:290` `LUNAR_PROBE_TEXT`（private）、`ui/home/YearMonthMorph.kt:736` `FLOW_LUNAR_FONT_REF`（private）。最显著的是 `DiaryImagePreview` 整个旧 Composable 自 gallery 改造后已无调用方。
  - 成员函数 9 个：`ShareLayout.headerFooterOnlyHeight`(:888-890)、`DateUtil.dayOfWeekAt`(:141)、`DiaryCards.fromPart`(`model/DiaryCard.kt:52`)、`DateFormats.blockStartLine`(:175)、`DateFormats.dateOnlyFor`(:307)、`Lunar.clearCache`(:145)、`CalendarLayout.circleCenterY`(:620)、`DiaryPageViewModel.flushEditorDraft`(:137)、`DiaryDraftController.flushEditorDraft`(:82)。其中 `flushEditorDraft` 另见 §4.7。
  - 其他零引用常量 10 个：见 §4.5 末（12 个非别名零引用常量中扣除已在顶层 4 个里计过的 2 个）。
- **TODO / FIXME / XXX / HACK：0 处**（30 个大小写不敏感 `todo` 命中全部是业务词，如待办样式/`MARKER_TODO_*`/`is Xxx`）。`@Deprecated` 1 处（`EditorSpans.kt:499`，平台 `Drawable.getOpacity` override，保留）；`@Suppress("DEPRECATION")` 7 处（平台兼容，保留）；`@OptIn(...)` 9 处（实验 API 正常使用，保留）。

### 4.7 需人工确认的旧遗留/潜在缺陷与过时注释（本轮发现，未修）

1. **`flushEditorDraft` 未接线（高置信）**：`DiaryPageViewModel.kt:130-138` / `DiaryDraftController.kt:64-66,82` 有声明与 KDoc 承诺“Activity 进入后台前同步落盘”，但全仓无调用方。`onEditorDraftChanged` 有 250ms 去抖写盘（`DiaryDraftController.kt:74-80`），`onCleared` 会兜底（`:132-138`）；若进后台/进程被杀发生在去抖窗口且没有 `onCleared`，存在极端丢稿窗口。**既有缺口（本轮未引入）**；需人工决定“接线”还是“删除方法+修正注释”，不能只删 VM 方法留下 controller 死代码。`STATE:112` 已记录未新增调用点。
2. **`Lunar.clearCache` 无调用方（中低置信）**：`Lunar.kt:130-132,144-145` 注释称“换时区时调用”，但 `ReminderTimeChangeReceiver.kt:20-26` 在 `TIMEZONE_CHANGED/TIME_CHANGED` 只 `rearm`，全仓无 `clearCache` 调用；`dayLabelCache` key 为 `toEpochDay()`，换时区后同一本地日期可能取到旧时区农历文案，直到淘汰/进程重启。需确认补调用还是删方法及注释。
3. **过时/误导性注释（可选清理）**：`Theme.kt:54-57` + `Color.kt:8-12` 的 `[BrandSeed]` 回落色板说法与实际 `BrandLightPrimary/BrandDarkPrimary` 不符；`EditorModel.kt:66-67` 的 `imageSrc` “仅供旧的单图显示路径”而生产已无该路径（仅 16 处测试引用）；`DiaryPageViewModel.kt:130-138` / `DiaryDraftController.kt:64-66,82` 的 `flushEditorDraft` KDoc；`Lunar.kt:130-132,144-145` 的 `clearCache` KDoc；`ShareLayout.kt:888-890` 的 `headerFooterOnlyHeight` KDoc。另 `DateFormats.dayStartLabel` 注释是准确的旧 API 说明（随 TH-07）。
4. **没有生产误用 `ForTest`/测试钩子**（已确认，非缺陷）；`AppBootstrap.ensureChannel` 与 `VACUUM INTO` 已在 §6.1 单独裁断，不再重复。
5. 范围外代码注释引用已移除设计文档：见 §3.5。

---

## 5. 清理前后对比（生产 Kotlin）

### 5.1 口径与方法

- 对比对象：**`app/src/main/**/*.kt`**（所有生产 Kotlin 文件；157 个全部在 `app/src/main/java/com/cov/justdiary/`）。基线 `6a77acf^` = `5222bba`；当前 `3950372`（= 审计时 HEAD，工作区与 HEAD 一致）。
- **只统计 git 跟踪的生产 Kotlin**：`git ls-tree -r --name-only <ref> -- app/src/main` 过滤 `.kt`；排除 `app/src/test`、`app/src/androidTest`、`app/build`、`.refactor/`、`tools/` 及非 Kotlin 文件。
- **行数主口径**：逐个文件 `git show <ref>:<path> | wc -l` 后求和，即 `wc -l` 物理行数，**含空行和注释/KDoc**，不是“有效代码行”。已确认 129 个基线与 157 个 HEAD 文件全部以换行结尾，`wc -l` 无末行少计误差。
- 辅助口径：非空行 = `line.strip()` 非空；排序按 `wc -l` 降序、平局按路径升序（基线 #6/#7 同为 891，`data/ShareLayout.kt` 在前）；名次变化 = 基线名次 − HEAD 名次（正=上升）；净变化 = HEAD − 基线。表内路径省略公共前缀 `app/src/main/java/com/cov/justdiary/`。
- 复现命令：

```bash
git ls-tree -r --name-only 6a77acf^ -- app/src/main | grep '\.kt$' | wc -l     # 129
git ls-tree -r --name-only HEAD -- app/src/main | grep '\.kt$' | wc -l         # 157
git ls-tree -r --name-only 6a77acf^ -- app/src/main | grep '\.kt$' | \
  while IFS= read -r p; do git show "6a77acf^:$p" | wc -l; done | awk '{s+=$1} END {print s}'  # 34216
git ls-tree -r --name-only HEAD -- app/src/main | grep '\.kt$' | \
  while IFS= read -r p; do git show "HEAD:$p" | wc -l; done | awk '{s+=$1} END {print s}'      # 34721
find app/src/main -name '*.kt' | wc -l                                          # 157（工作区对照）
find app/src/main -name '*.kt' -print0 | xargs -0 wc -l | tail -1               # 34721 total
```

### 5.2 总体结果

| 指标 | 基线 `6a77acf^` | HEAD `3950372` | 变化 |
|---|---:|---:|---:|
| 生产 `.kt` 文件数 | 129 | 157 | **+28（+21.7%）** |
| `wc -l` 总行数（含空行、注释） | 34,216 | 34,721 | **+505（+1.48%）** |
| 非空行 | 31,647 | 32,061 | +414（+1.31%） |
| UTF-8 字节数 | 1,525,060 | 1,537,431 | +12,371（+0.81%） |
| 新增 / 修改 / 删除文件 | — | — | **新增 28 / 修改 22 / 删除 0** |
| 最大单文件 | 1,676 | 1,106 | −570 |
| Top 10 行数合计 / 占比 | 9,780 / 28.6% | 8,554 / 24.6% | −1,226 / −3.9pp |

- 新增 28 个文件合计 3,117 行；129 个共同文件从 34,216 行降到 31,604 行（−2,612，107 个行数不变、22 个减少、0 个增加）；净 +505。`git diff --numstat --no-renames` 合计 +3,332 / −2,827，与行数净变化一致。
- 此净变化包含 `6a77acf chore: remove dead code` 删除的 14 个文件片段（−220 行，无整文件删除）。
- HEAD 的 157 与要求一致；**无任何文件被删除**，所有拆分为“新增/缩减”而不删旧文件。

### 5.3 基线（`6a77acf^`）最大的 10 个文件

| 基线# | 文件 | 基线行数 | HEAD# | HEAD 行数 | 名次变化 | 净变化 |
|---:|---|---:|---:|---:|---:|---:|
| 1 | `ui/diary/EditorTextArea.kt` | 1,676 | 30 | 371 | −29 | **−1,305** |
| 2 | `ui/diary/EditorSpans.kt` | 1,106 | 1 | 1,106 | +1 | 0 |
| 3 | `ui/home/HomeScreen.kt` | 1,097 | 2 | 1,097 | +1 | 0 |
| 4 | `ui/diary/EditorScreen.kt` | 1,011 | 3 | 1,011 | +1 | 0 |
| 5 | `ui/diary/DiaryReadScreen.kt` | 895 | 4 | 895 | +1 | 0 |
| 6 | `data/ShareLayout.kt` | 891 | 5 | 891 | +1 | 0 |
| 7 | `ui/home/CalendarLayout.kt` | 891 | 6 | 832 | +1 | −59 |
| 8 | `ui/home/YearMonthMorph.kt` | 757 | 7 | 757 | +1 | 0 |
| 9 | `ui/diary/DiaryPageScreen.kt` | 732 | 12 | 611 | −3 | −121 |
| 10 | `ui/settings/SettingsScreen.kt` | 724 | 9 | 646 | +1 | −78 |

### 5.4 HEAD（`3950372`）最大的 10 个文件

| HEAD# | 文件 | HEAD 行数 | 基线# | 基线行数 | 名次变化 | 净变化 |
|---:|---|---:|---:|---:|---:|---:|
| 1 | `ui/diary/EditorSpans.kt` | 1,106 | 2 | 1,106 | +1 | 0 |
| 2 | `ui/home/HomeScreen.kt` | 1,097 | 3 | 1,097 | +1 | 0 |
| 3 | `ui/diary/EditorScreen.kt` | 1,011 | 4 | 1,011 | +1 | 0 |
| 4 | `ui/diary/DiaryReadScreen.kt` | 895 | 5 | 895 | +1 | 0 |
| 5 | `data/ShareLayout.kt` | 891 | 6 | 891 | +1 | 0 |
| 6 | `ui/home/CalendarLayout.kt` | 832 | 7 | 891 | +1 | −59 |
| 7 | `ui/home/YearMonthMorph.kt` | 757 | 8 | 757 | +1 | 0 |
| 8 | `ui/footprint/FootprintScreen.kt` | 703 | 12 | 703 | +4 | 0 |
| 9 | `ui/settings/SettingsScreen.kt` | 646 | 10 | 724 | +1 | −78 |
| 10 | `ui/diary/DiaryImagePreview.kt` | 616 | 13 | 616 | +3 | 0 |

- Top 10 进出：`EditorTextArea.kt`（#1→#30）与 `DiaryPageScreen.kt`（#9→#12）跌出；`FootprintScreen.kt`（#12→#8）与 `DiaryImagePreview.kt`（#13→#10）进入（两者行数未变，因其他文件缩小而上升）。**无新增文件进入 Top 10**：最大的新增文件是 `ui/diary/DiaryEditText.kt` 567 行（总 #15）、`ui/diary/EditorTextState.kt` 556 行（总 #16），其余新增文件 ≤189 行。
- Top 10 门槛从 724 降到 616（−108），头部集中度由 28.6% 降到 24.6%；拆分后单文件最大从 1,676 降到 1,106。

---

## 6. STATE 中仍未处理的事项

> 来源：`.refactor/STATE.md`（314 行）、`.refactor/performance-baseline.md`（725 行）、两份占位报告与当前代码。测试数等运行结果本轮已独立复跑（§1），其他历史测量值仍为 STATE/报告记录。**编号提醒**：解耦阶段的 U1/U2/U3/S1/S2/S4 与性能阶段的同名编号含义不同；下文说“性能 U1”等均指 `performance-baseline.md §5.1`，不要与已完成的解耦步骤混淆。

### 6.1 最优先：STATE 明写“待人工确认”的 2 项（需要人工决定）

| 编号 | 事项 | 当前代码事实（HEAD 直接核对） | 影响与测试 | 需要决定 |
|---|---|---|---|---|
| **D1** | S8 遗留：`ensureChannel()` 异常传播 | `app/AppBootstrap.kt:32` 为裸调用 `reminderScheduler.ensureChannel()`，无 try/catch；`AppSettingsApplier.kt:34-36` 只委托；重构前 `dd2e7dd^` 同样裸调用。调用链 `MainActivity:85/124 → SettingsViewModel.kt:157-170 → AppSettingsApplier → AppBootstrap → ReminderScheduler.kt:41-43 → ReminderNotifier.kt:24-35`。异常会被 `SettingsViewModel.kt:158` 的 `runCatching { applier.bootstrap() }` 接住 → `startupError` → `StartupErrorScreen`，并**跳过** `AppBootstrap.kt:33` 的 `rearm()` 与 `SettingsViewModel.kt:167-169` 的 `refreshSettings/refreshStatus`；**不是崩溃**。`ensureChannel` 无任何测试；`StartupErrorRobolectricTest` 只覆盖 `repository.prepare()` 失败。 | `STATE:77,215`。现状 = “把启动流程判失败并显示启动错误页”。 | **是否保持现状，还是给 `ensureChannel` 加局部 `runCatching` + 日志 + 补测试**；改动涉及启动错误策略，需人工确认，不顺手改。**若要宣称无待确认行为差异，需先答复此项。** |
| **D2** | S1 遗留：`snapshotDatabaseTo` 的 `VACUUM INTO` 失败未包装 | `DiaryBackupSnapshot.kt:14-20`：仅 `:16-18` 旧目标删除失败抛 `BackupException.Database("无法删除旧的快照文件：…")`；`:19` `db.execSQL(JustDiarySchema.vacuumInto(target.absolutePath))` 无 try/catch。调用链 `BackupService.kt:72-78 → BackupPackageWriter.kt:29-30 → DiaryRepository.kt:290-292 → DiaryBackupSnapshot.kt:19`；出口 `SettingsBackupCoordinator.kt:32-46` 用 `runCatching` 统一置 `ExportFailed`（不检查类型）。`STATE:180` 记录实测 VACUUM 失败抛 `SQLiteCantOpenDatabaseException`（如目标父路径是普通文件）。测试：`DiaryBackupMergeContractTest.kt:440-464`（成功替换旧目标）、`:466-479`（仅旧目标删除失败 → `BackupException.Database`）；**无 VACUUM 失败测试**。 | `STATE:180,189,195,197`。 | **是否接受现状并记录异常类型契约，还是包装为 `BackupException.Database` 并补“VACUUM 失败”测试。** 与 D1 同为 STATE 明写“待人工确认”的仅两项。 |

### 6.2 解耦阶段的未做 / 边界 / 丢失

| 事项 | 状态与来源 | 说明 |
|---|---|---|
| **X1–X6** | **既定不做边界**，`STATE:20,211,229,243`；X1 = Worker 依赖注入拆分；X6 仅有“未统一 `GitHubReleaseUpdater` / `BackupService` 的访问”间接线索（`STATE:42,136`）；**X2–X5 在仓库与全部 git 历史中无定义**。`decoupling-report.md` 已丢原文。 | 保持不动；若要核验/补全边界，需先重新生成报告。 |
| **S7、U5、U6、U7、U9** | **未做，待人工确认**（`STATE:20,230,246`）；无任何范围描述 | 需先补范围/风险再由人工逐项解锁。 |
| **S4 第二阶段** | **未获授权**（`STATE:19,208`）；S4 第一阶段已完成（`471cad7`） | 等用户明确授权并给范围；不自动推进。 |
| **其他候选编号** | 仅在范围/禁止提示出现过编号，报告正文丢失（`STATE:231`） | 无法确认具体内容，状态以重生成报告为准。 |
| **2 份报告丢失** | `.refactor/diagnosis.md`、`.refactor/decoupling-report.md` 只剩 5 行占位（`STATE:202,238,250-251`） | 需重新生成；完成前不启动新候选（`STATE:238`）。 |

### 6.3 性能优化大阶段：未实施 / 未测

- **已完成**（勿误列为开放项）：E1 确认性 profiling（`2c0b736`）、E1 方案 A（`8626b25`）、B1 准备（`daf0ae6`）、merge 原子性修复（`5b900f2`）、B1 实施（`0f9a672`）。merge 原子性缺口**已修**（`DiaryBackupMerger.kt:119-135`、`DiaryBackupMergeContractTest.kt:534-592`）；STATE 旧行里的“未修”是历史阶段记录。
- **E1 方案 B 未实施**（把 `currentDraft()` 的 `linesToParts` + `serializeContent` 移出主线程/降频；预计移走约 51ms 主线程工作 W1 的 9.7%，不解决连续输入主成本；风险是草稿最新内容/双 debounce 顺序；`STATE:236,287`、`baseline:427-433`）。**等待人工指示。**
- **`performance-baseline.md §5.1` 的其余 22 个候选全部未实施/暂停**（原文说“其它性能候选（U1、H1、SH1、B3 等）暂停，不自动推进”，`STATE:236-237`；不要把“等”缩小成只含点名的 4 项）。完整列表（均为未做/暂停，**不要标已完成/已验证**；括号为原文预期收益）：
  - U1（高）、H1（中–高）、SH1（高，未证明）、B3（中）、E2（中）、Q1（中–高）、Q2（中）、S1（中–高）、S2（中）、S3（中）、H2（高，若复现）、SH2（中）、SH3（中）、E3（中）、B2（中）、B4（中）、U2（中）、H3（低–中）、H4（**待归因**，不预设收益）、S4（中，长期启动优化）、U3（低）、H5（低–中）。
  - `baseline:261` 特别说明：这些是代码路径/结构判断，不是实测收益；“没有基线证据的候选不能直接当作已验证瓶颈”。授权前请按 `baseline §4/§5` 的测量与等价验证要求逐项确认。
- **§4 的 10 类未测项（未测/无法建立基线，需设备或工具）**：FTS5 搜索路径；应用内更新下载（下载/校验/WorkManager 进度/通知）；真机/硬件 GPU 的启动、帧率、动画；Macrobenchmark 冷/暖启动与 Baseline Profile 效果；`ImageShareRenderer` 分段耗时与峰值内存；中文真实 IME 组合输入；真实照片/大图 + PBKDF2 镜像凭证导出导入 + FTS 可用时导入重建；Release/R8 构建的启动与动画；首次进入年历的单帧耗时；真实数据分布/更大规模（1 万天等）。另有 §4 文末补充未测（分享“Save to Photos”/系统 chooser/长文分享、更新检查耗时归因、E1 带样式行尾/跨行选区/真实 IME、E1 后未重测 120 字符端到端、B1 后未重测 D1/overwrite、FTS5 设备端到端等）；`baseline §6` 的 5 条后续测量建议未执行。
- **已知测试覆盖缺口**：`diary_fts` 直接字段重写 / FTS 分支依赖 FTS5，本地 Robolectric `ftsSupported=false`；`singleThread` 与读写调度边界属私有实现，只以可观察串行/事务隔离用例固定（`STATE:161,179`）；B1 后本环境 FTS=false，`isIndexUsable` 的 FTS 表缺失分支仅单元 fake 覆盖（`STATE:313`；`baseline:725`）。

### 6.4 “低优先候选”专项结论：无法确认，不应杜撰

- 工作树、全部 git blob（2,301 个，含 unreachable/stash）、全部 296 个 commit 历史中，`低优先` / `低优先级` / `较低优先` / `low priority` / `low-priority` / `lower priority` / `低收益` / `低预期` **均 0 命中**。`STATE.md` 与 `performance-baseline.md` 也没有这个分类。
- 可能映射（都只能算推测，不能当原文）：(a) 按“预期收益低”硬套 `baseline §5.1`：**U3（低）、H3（低–中）、H5（低–中）**（H4 是“待归因”不能算低）；但原文从未叫它们“低优先候选”。(b) 若指“暂停的其它性能候选”，则包含 U1/H1/SH1/B3 等 **22 项**（含高收益/未证明项），与 (a) **不等价**。
- 建议：请提出方给出原文出处；不要在任何正式文档里把 U3/H3/H5 或 22 项暂停候选称为“低优先候选”。若需要可核对口径，用“未实施的 22 个性能候选（§5.1 除 E1/B1 外）”并另注“预期收益标为低/低–中的是 U3、H3、H5”。

### 6.5 其他仍开放/应记录的已知限制与追溯事项

- **FTS 表缺失 repair 的失败原子性例外（D7，未见 STATE 后续处理）**：`baseline:574-575` 指出，独立 rebuild 的 FTS 循环/`RECOMPUTE` 未包在单一事务，一般失败 version 保持旧可重试；**例外**是“版本已 current、仅 FTS 表缺失”触发 repair 时，失败中途 version 仍 current 可能留下部分 FTS；`5b900f2` 只修 merge 版本时点，没有处理该 repair 开始前是否置 readiness 不可信。无 FTS5 环境可测；是否接受为已知限制或列后续候选，需人工决定。
- **旧“未改/未扩大”记录（不是待办，不要自动认领）**：U2 的 `update`/`writeMutex` 未保护 `applyImported`/`locationPermissionDenied`（`STATE:93,103`）；U3 `flushEditorDraft` 未接线（`STATE:112`，见 §4.7）、`setDefaultLocationPrecision` 行为未改（`STATE:119`）；U8 `permissionDeniedPermanently` 仍是 `remember`（`STATE:152`）；U1 `pendingInstallerFile` 仍是 `remember`（`STATE:127`）；X6 未统一 `GitHubReleaseUpdater`/`BackupService` 对 `OssCredentialStore` 的访问（`STATE:136`）；`BackupPackageWriter` 的 snapshot、manifest 计数与图片收集仍不在同一读事务（`STATE:196`）。
- **历史记录缺失**：`6a77acf` 无对应报告原文/验证/回滚记录、`8e6f3c6` 检查点未记录构建/测试（`STATE:53-54`）；无法追溯。`0d96a27` 首次失败尝试与 `ec69bd6` 首轮严格 gate 停止均已人工确认后解决（`STATE:86,279`），**不是开放项**。
- **本轮遗留物审计新发现、需人工决定**：`flushEditorDraft` 接线或删除（§4.7-1）、`Lunar.clearCache` 是否补调用（§4.7-2）、`dayStartHour` 历史兼容字段的专项清理（可保留）、`DiaryImagePreview` 旧 Composable / `BrandSeed` 等零引用声明、`UpdateManifest` 纯转发入口、可选清理清单等——都只是候选，**未删除**。

### 6.6 需要人工决定的汇总

| 优先级 | 事项 | 需要决定什么 | 是否阻塞“无遗留收尾” |
|---|---|---|---|
| **高** | D1 `ensureChannel` 异常传播 | 保持现状（记录）还是加局部 catch + 日志 + 测试 | **是**（STATE 明写待人工确认） |
| **高** | D2 `VACUUM INTO` 未包装 | 接受原异常类型，还是包装 `BackupException.Database` + 补测试 | **是**（同上） |
| 中 | `flushEditorDraft` / `Lunar.clearCache` | 接线还是删除（并修正 KDoc）；见 §4.7 | 否（本轮新发现的既有缺口/潜在缺陷） |
| 中 | S7、U5、U6、U7、U9；S4 第二阶段 | 解锁/授权（目前无范围描述）；先恢复定义 | 否（当前明确未做/未授权） |
| 中 | 2 份丢失报告 + X2–X6 定义 | 是否重新生成诊断/解耦报告以恢复完整候选与边界定义 | 否（阻塞后续规划） |
| 中 | 性能候选（22 项 + E1 方案 B） | 是否授权任何一项；按 §4 测量与 §5 风险逐项决定 | 否（暂停等待指示） |
| 中 | FTS 表缺失 repair 例外 | 接受为已知限制，还是列后续候选（并等 FTS5 设备验证） | 否（已知限制） |
| 低 | “低优先候选” | 给出原文/来源，或改用可核对表述 | 否（表述澄清） |
| 低 | 可选清理：7 测试钩子、8 委托、12 别名、23 零引用声明、6 过时注释、11 处缺失设计文档引用 | 是否授权后续清理（需同步测试/文档；本轮未删） | 否 |
| 低 | 文档卫生：尾随空白（`performance-baseline.md:505`）、STATE hash 清单/“单独 chore”表述、历史“未修”矛盾、`6a77acf`/`8e6f3c6` 记录 | 是否修补历史记录/加指针 | 否 |

**阻塞判断**：构建、测试、connected、Git 干净度、文档一致性范围均无阻塞。STATE 明写“待人工确认”的只有 D1、D2 两项；如果“收尾”要求没有未确认行为差异，应先答复 D1、D2。其余是授权/规划/文档卫生类，可留待人工决定。**本轮没有修复任何一项。**

---

## 7. 审计限制与临时证据

- 本审计以 HEAD `3950372`、基线 `6a77acf^` 为准；子审计记录的时间略早于本轮两次文档提交，但代码与测试运行时未发生任何生产变更。
- 未修改生产代码、测试、配置、依赖；未运行 `verify_sqlite_schema.py`、`verify_backup_contract.sh`、发布器 Python 单测（可能产生临时文件且不属本轮要求）；已运行 `tools/verify_docs.py`（只读）与 `tools/verify_release_apk.py`（docs 子审计，只读）。
- 未做真机/网络/外部云服务验证；未重新做性能测量；文档 screens 的行为描述只作静态核对。
- 临时证据（不入库）：`/tmp/jdfinalaudit/` 下 `docs-audit.md`、`legacy-audit.md`、`metrics-history.md`、`state-open-items.md`、`gradle-main.log`、`gradle-rerun.log`、`gradle-connected.log`、`emulator.log` 等；关键命令已写在各节，可直接复现。
