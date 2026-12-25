# 清理重构状态

- 状态记录时间：2026-12-25（Asia/Shanghai）
- 持久化前当前 HEAD：`2bb41eb refactor: extract reminder notifier`
- 当前 S5 已提交；S6 codec 第一阶段已实现但未提交。本文件由单独的 `chore: persist refactor state` 提交持久化。

## 目标与禁止事项

### 目标

- 在行为、公开 API、异常类型与消息、固定执行顺序及既有测试不变的前提下，按解耦分析报告逐项做低风险重构：原样移动已独立的部分、提取同包协作者、消除反向依赖。
- 每完成一个提取后运行 `:app:assembleDebug :app:testDebugUnitTest`；失败立即用 git 回滚该步并标记“需人工审查”，不尝试修复。
- 只改已授权候选涉及的、对应包内的相关文件；完成后记录检查点与验证结果。

### 禁止事项

- 不改 public 方法签名、类名、行为、异常类型/异常消息、固定顺序或任何测试。
- 不顺手改命名、格式、注释或任何 bug；不跨包修改。
- 不做未授权候选，不擅自推进到“第二阶段/后续阶段”。
- 不能碰的边界：X1 到 X6；S1、S2 是中风险；S7、U5、U6、U7、U9 需人工确认。
- 状态持久化步骤只写 `.refactor/`，不改业务代码。

## 已完成步骤与 commit

验证命令（所有步骤）：`JAVA_HOME='/Applications/Android Studio.app/Contents/jbr/Contents/Home' ./gradlew :app:assembleDebug :app:testDebugUnitTest --console=plain`

| 步骤 | commit | 改动概要 | 验证结果 | 回滚 |
|---|---|---|---|---|
| U4：拆分 `EditorTextArea.kt` 已独立成类的部分 | `cff1dc1 refactor: split EditorTextArea classes into same-package files` | 新增 `EditorTextState.kt`、`DiaryEditText.kt`、`EditorCardAccessibilityHelper.kt`；`EditorTextArea.kt` 只保留宿主及宿主私有 helper；4 个代码段与检查点逐字节一致，未改逻辑/测试 | 3/3 次 `assembleDebug` + `testDebugUnitTest` **BUILD SUCCESSFUL**（30s / 17s / 16s）；最终 83 suites / 720 tests，0 failures / 0 errors / 0 skipped | 无 |
| S4 第一阶段：UpdateManifest 协作者外移 | `471cad7 refactor: extract update manifest collaborators` | 新增 `UpdateRelease.kt`、`UpdateUrlPolicy.kt`、`UpdateDownloadRetry.kt`；修改 `UpdateManifest.kt`、`GitHubReleaseUpdater.kt`；保留 `GitHubReleaseUpdater.Release` typealias、URL 委托入口与既有常量 | 6/6 次 `assembleDebug` + `testDebugUnitTest` **BUILD SUCCESSFUL**（19s / 17s / 15s / 15s / 15s / 15s）；最终 83 suites / 720 tests，0 failures / 0 errors / 0 skipped | 无 |
| S3 第一阶段：Backup manifest / 图片导入协作者外移 | `7345594 refactor: extract backup manifest and image helpers` | 新增 `BackupManifestReader.kt`、`BackupImageImporter.kt`；修改 `BackupService.kt`；保持原入口、顺序、异常文案与设置/凭证归属 | 2/2 次 `assembleDebug` + `testDebugUnitTest` **BUILD SUCCESSFUL**（19s / 16s）；最终 83 suites / 720 tests，0 failures / 0 errors / 0 skipped | 无 |
| S5：Reminder 通知适配器 | `2bb41eb refactor: extract reminder notifier` | 新增 `ReminderNotifier.kt`；修改 `ReminderScheduler.kt`；保留 `ReminderScheduler` 兼容委托、`CHANNEL_ID` 别名与顶层 `buildReminderNotification` 入口；`ReminderSchedule` 未改 | 3/3 次 `assembleDebug` + `testDebugUnitTest` **BUILD SUCCESSFUL**（16s / 16s / 14s）；最终 83 suites / 720 tests，0 failures / 0 errors / 0 skipped；`ReminderNotificationRobolectricTest` 3 tests 与 `ReminderScheduleTest` 11 tests 通过 | 无 |
| S6 codec 第一阶段：ReleaseDownloadWorker Data 编解码外移 | **未提交** | 新增 `ReleaseWorkData.kt`；修改 `ReleaseDownloadWorker.kt`；保留 `KEY_*` 常量别名与 `input` / `releaseFrom` 委托入口 | 2/2 次 `assembleDebug` + `testDebugUnitTest` **BUILD SUCCESSFUL**（17s / 15s）；最终 83 suites / 720 tests，0 failures / 0 errors / 0 skipped；`ReleaseDownloadWorkerDataTest` 2 tests 通过 | 无 |

### 检查点与更早历史

- `8e6f3c6 chore: checkpoint before decoupling U4`：U4 前把上一轮遗留的 3 个文档修改单独提交为检查点，建立干净基线；未单独记录该检查点的构建/测试。
- `6a77acf chore: remove dead code`：git log 中可见的更早清理提交（14 files changed，220 deletions）。当前上下文没有保留其对应报告原文、验证或回滚记录，不能确认其属于哪一步候选。

## 当前未提交的改动（S6 第一阶段）

```text
 M app/src/main/java/com/cov/justdiary/service/ReleaseDownloadWorker.kt
?? app/src/main/java/com/cov/justdiary/service/ReleaseWorkData.kt
```

- S6 codec 第一阶段已完成并验证，但尚未提交。
- `ReleaseDownloadWorker.kt`：codec 实现改调 `ReleaseWorkData`，保留 `KEY_*` 常量别名及 `input` / `releaseFrom` 委托入口；通知、WorkManager 调度等未改。
- `ReleaseWorkData.kt`：新增同包 `internal object`，承接 WorkManager Data 编解码、输入输出 key 常量和进度编解码。
- `.refactor/STATE.md` 及相关 `.refactor` 文件由 `chore: persist refactor state` 单独提交，不包含任何业务代码。

## 解耦分析报告候选状态

> 原解耦分析报告正文已丢失（见 `decoupling-report.md`），无法确认完整候选清单及原文描述。以下只列当前上下文实际出现过的候选/边界，状态以本轮可见执行记录为准，不补写报告原文。

| 候选 / 范围 | 当前上下文可确认的内容 | 状态 |
|---|---|---|
| U4 | `EditorTextArea` 已独立成类的部分原样拆分 | **已做** — `cff1dc1` |
| S4 第一阶段 | UpdateManifest 的 Release DTO、URL 信任策略、`firstSuccessfulSource` 重试 helper 外移 | **已做** — `471cad7` |
| S4 第二阶段 | 本轮未获授权 | **未做**（本轮明确不继续） |
| S3 第一阶段 | `BackupManifestReader`、`BackupImageImporter` 提取 | **已做** — `7345594` |
| S3 后续：导出打包 `BackupPackageWriter` 拆分 | 本轮明确不做 | **不做**（本轮范围外） |
| S5 | `ReminderNotifier` 通知适配器拆分；X1（Worker 依赖注入拆分）保持原样 | **已做** — `2bb41eb` |
| S6 codec 第一阶段 | `ReleaseWorkData` Data 编解码外移 | **已做（未提交）** |
| S6 后续：`ReleaseDownloadNotification` 拆分 | 本轮明确不做 | **不做**（本轮范围外） |
| X1–X6 | 不能碰的边界；其中 X1 为 Worker 依赖注入拆分 | **不做** |
| S1、S2 | 中风险 | **未做**（未获授权） |
| S7、U5、U6、U7、U9 | 需人工确认 | **未做**（待人工确认） |
| U1–U3、U8、S8 等 | 仅在范围/禁止提示中出现过编号，报告正文已丢失，无法确认具体内容 | **未做**（状态以重新生成的报告为准） |

## 下一步准备做的候选

- 当前没有已获授权的自动下一步候选。
- S6 第一阶段尚未提交；继续之前应先由用户确认该检查点。
- 原解耦分析报告已丢失，无法确认原计划的下一候选；重新生成报告或用户明确指定前，不启动任何新候选。
- 边界仍有效：X1–X6 不能碰；S1、S2 中风险；S7、U5、U6、U7、U9 需人工确认。

## 不能碰的边界

- **X1 到 X6**：不能碰（X1 为 Worker 依赖注入拆分）。
- **S1、S2**：中风险。
- **S7、U5、U6、U7、U9**：需人工确认。

## 报告持久化状态

- `.refactor/diagnosis.md`：只读清理诊断报告原文在当前上下文中已丢失，标注“上下文已丢失，需重新生成”。
- `.refactor/decoupling-report.md`：解耦分析报告原文在当前上下文中已丢失，标注“上下文已丢失，需重新生成”。
