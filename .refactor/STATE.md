# 清理重构状态

- 状态记录时间：2026-12-27（Asia/Shanghai）
- 本次状态更新前 HEAD：`5a95afd docs: record successful 3.0.1 automated publish`
- S3 第一阶段（`7345594`）、S3 第二阶段（`202ceec`）、S5、S6 两个阶段（`8ebafde` / `9c6581d`）、S8（`dd2e7dd`）、U2 两个阶段（`7ba39fa` / `94a884c`）、U3 两个阶段（`e5118cb` / `1e595c4`）、U1 两个阶段（`400dfd0` / `ec741c7`）、U8 两个阶段（`509ab82` / `705acfe`）、S2（测试准备 `e240766` / 拆分 `ed5a8fc`）与 S1（测试准备 `00a5f80` / 第一阶段 `3cb087c` / 第二阶段 `d9f0ca6`）均已完成并提交；解耦阶段已结束。随后完成的性能优化大阶段只读基线见“性能优化大阶段 — 性能基线（只读，已完成）”，E1 确认性 profiling 见“性能优化大阶段 — E1 确认性 profiling（已完成）”，E1 方案 A 的实施见“性能优化大阶段 — E1 方案 A（已实施）”，B1 准备见“性能优化大阶段 — B1 准备（已完成，未实施）”，B1 原子性修复见“性能优化大阶段 — B1 原子性修复（已完成）”，B1 实施见“性能优化大阶段 — B1 实施（已完成）”，收尾一致性审计见“收尾一致性审计（只读，已完成）”，收尾决定与最终注释清理见“收尾决定与最终注释清理（已完成）”。本文件通常由单独的 `chore: update refactor state` 提交持久化；`b7b4927`、`4ffd487`、`3950372` 三个 docs 报告提交也同期更新了本文件。3.0 准备第一阶段的 A1 见“3.0 准备第一阶段 — A1（已完成）”（`8bf6150`），A2（2.0.10 发布）见“3.0 准备第二阶段 — A2（已完成）”（`d95ef62` / `9d63063`），路线图见 `.refactor/ROADMAP-3.0.md`；后续 GitHub Actions 文档链接修复见“GitHub Actions 文档链接修复（已完成）”（`75ecc9f`）；3.0 设计地基的 B1 设计系统审计见“3.0 设计地基 — B1 设计系统审计（已完成）”（`8bdd88b`）；3.0 设计地基的 B2 试点见“3.0 设计地基 — B2 试点：Compose Preview Screenshot Testing（试点完成，扩展待做）”（`d0e4b11`）；3.0 设计地基的 B2 扩展见“3.0 设计地基 — B2 扩展：静态截图基线（静态基线完成，CI 接入暂缓）”（`781c597`）；3.0 设计地基的 B3 见“3.0 设计地基 — B3：Material3 1.5.0 升级（已完成）”（`83e6f39`；docs `440089d`）；3.0 设计地基的 B4 第一批见“3.0 设计地基 — B4 第一批：主题 token 基础层（第一批完成，第二批迁移待做）”（`d93283d`）；3.0 设计地基的 B4 第二批见“3.0 设计地基 — B4 第二批：共享组件 / Settings / Search 等值采用 token（B4 已完成）”（`0da4e10`）；3.0 设计地基的 B5 第一批见“3.0 设计地基 — B5 第一批：D2 共享组件归位（进行中，B5 未勾选）”（`c4b947b`）；3.0 设计地基的 B5 第二批见“3.0 设计地基 — B5 第二批：统一 reduce-motion、motion token 与 bottom sheet API（B5 已完成）”（`d3ef250`）；3.0 设计地基的 B6 第一批见“3.0 设计地基 — B6 第一批：无障碍语义与触控目标修复（B6 进行中，第一批完成）”（`d5045d6`）；3.0 设计地基的 B6 第二批见“3.0 设计地基 — B6 第二批：大字号与高对比（B6 进行中，第二批完成）”（`08ef4b7`）；3.0 设计地基的 B6 第三批 / B 阶段最终验收见“3.0 设计地基 — B6 第三批：性能复测与 B 阶段最终验收（B6 完成；B 阶段完成）”（`05f12a2`）；B6 完成并已勾选，B 阶段完成（B1–B6 全部完成）；C 阶段的 C1 见“3.0 设计实施 — C1：3.0 设计方向与页面迁移计划（方案待确认）”（`7644dcb docs: add 3.0 design direction`，已确认）；C2 见“3.0 设计实施 — C2：主题入口 + Settings 试点（已完成）”（`b7c036e` / `5950e10`）；C2 已完成；C3 见“3.0 设计实施 — C3：Search 搜索页试点（已完成）”（`11d24ff` / `fdb80b7`）；C3 已完成；C4 见“3.0 设计实施 — C4：Home 重组修复 + 主 CTA 按压形态试点 + 截图基线（已完成）”（`bf6a651` / `1e4e425` / `4da28ed`）；C4 已完成；C5 见“3.0 设计实施 — C5：Footprint 迁移（已完成）”（`cdd75a9` / `17954c7`）；C5 已完成；C6 见“3.0 设计实施 — C6：Diary / Editor 迁移（已完成）”（`c67ae92` / `c975e88`）；C6 已完成；C6.5 见“3.0 设计实施 — C6.5：Settings 文案精简与高级内容收起（已完成）”（`d402760`）；C6.5 已完成；C6.6 见“3.0 设计实施 — C6.6：QuickWriteFab + 首页 one-shot 直接写（已完成）”（`79b724d` / `7aa3874`）；C6.6 已完成（`79b724d` / `7aa3874` / `3aa1d26`）；C7 见“3.0 设计实施 — C7：全量验收与 3.0 设计阶段收尾（已完成）”（`ee96bef`）；C7 已完成，C 阶段（C1–C7）完成；C8 见“C8：3.0 发布（已完成）”（`772895b chore(release): 3.0.0`、`35ac9f7 docs: record successful 3.0.0 automated publish`）；**C8 已完成：3.0.0 已发布；后续 QuickWriteFab、设置页纠正与本轮组件 / 无障碍重构已作为 3.0.1 发布（发布提交 `f0964ed` / 发布记录 `5a95afd`）；3.0.1 与 3.0.0 的 Manual pass 均仍 pending，不写成通过。**

## 长期约定 — 真机测试（2026-12-26 用户确认）

- 真机测试由用户在方便时主动提供结果；**未提供时不阻塞进度，也不视为失败**。自动流程不等待真机反馈，不把真机验证当作门槛。
- 在用户明确报告通过之前，`release-verification.txt` 的 `Manual pass` 保持 **pending**，不得写成已通过。
- 后续所有阶段（B2–B6、发布验证与后续 release）均按此规则处理。

## 长期约定 — 设置页不折叠、不藏项（2026-12-27 用户确认）

- **设置页的设置项不使用折叠、展开或二级菜单。** 所有设置项直接显示在一级列表里；用户不需要展开“高级”或进入下一层才能看到。
- **不需要给用户看的内容应当实际删除，而不是藏起来。** 更新源诊断、存储分类明细等不进入界面、`contentDescription` 或语义树；与实际设置/诊断有关的内部逻辑可以保留，但不得作为隐藏 UI 挂回设置页。
- C6.5 的 `Advanced` 折叠区与“更新镜像凭证”二级入口属于错误方向，已在 3.0.0 后设置页纠正中移除；之后设置页新增/调整不得重新引入折叠、二级入口或“先藏起来”的结构。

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

> 阅读提示：以下早期阶段小节中的“原子性缺口未修”“B1 未实施”等是当时的阶段记录；该原子性缺口已由 `5b900f2` 修复（见 §10.6），B1 已由 `0f9a672` 实施（见“B1 实施（已完成）”）。`VACUUM INTO` 未包装与 `ensureChannel` 异常传播已按收尾决定接受现状（见文末“收尾决定与最终注释清理（已完成）”）。最新状态以文末“收尾一致性审计（只读，已完成）”与“收尾决定与最终注释清理（已完成）”为准。

验证命令（所有步骤）：`JAVA_HOME='/Applications/Android Studio.app/Contents/jbr/Contents/Home' ./gradlew :app:assembleDebug :app:testDebugUnitTest --console=plain`

| 步骤 | commit | 改动概要 | 验证结果 | 回滚 |
|---|---|---|---|---|
| U4：拆分 `EditorTextArea.kt` 已独立成类的部分 | `cff1dc1 refactor: split EditorTextArea classes into same-package files` | 新增 `EditorTextState.kt`、`DiaryEditText.kt`、`EditorCardAccessibilityHelper.kt`；`EditorTextArea.kt` 只保留宿主及宿主私有 helper；4 个代码段与检查点逐字节一致，未改逻辑/测试 | 3/3 次 `assembleDebug` + `testDebugUnitTest` **BUILD SUCCESSFUL**（30s / 17s / 16s）；最终 83 suites / 720 tests，0 failures / 0 errors / 0 skipped | 无 |
| S4 第一阶段：UpdateManifest 协作者外移 | `471cad7 refactor: extract update manifest collaborators` | 新增 `UpdateRelease.kt`、`UpdateUrlPolicy.kt`、`UpdateDownloadRetry.kt`；修改 `UpdateManifest.kt`、`GitHubReleaseUpdater.kt`；保留 `GitHubReleaseUpdater.Release` typealias、URL 委托入口与既有常量 | 6/6 次 `assembleDebug` + `testDebugUnitTest` **BUILD SUCCESSFUL**（19s / 17s / 15s / 15s / 15s / 15s）；最终 83 suites / 720 tests，0 failures / 0 errors / 0 skipped | 无 |
| S3 第一阶段：Backup manifest / 图片导入协作者外移 | `7345594 refactor: extract backup manifest and image helpers` | 新增 `BackupManifestReader.kt`、`BackupImageImporter.kt`；修改 `BackupService.kt`；保持原入口、顺序、异常文案与设置/凭证归属 | 2/2 次 `assembleDebug` + `testDebugUnitTest` **BUILD SUCCESSFUL**（19s / 16s）；最终 83 suites / 720 tests，0 failures / 0 errors / 0 skipped | 无 |
| S5：Reminder 通知适配器 | `2bb41eb refactor: extract reminder notifier` | 新增 `ReminderNotifier.kt`；修改 `ReminderScheduler.kt`；保留 `ReminderScheduler` 兼容委托、`CHANNEL_ID` 别名与顶层 `buildReminderNotification` 入口；`ReminderSchedule` 未改 | 3/3 次 `assembleDebug` + `testDebugUnitTest` **BUILD SUCCESSFUL**（16s / 16s / 14s）；最终 83 suites / 720 tests，0 failures / 0 errors / 0 skipped；`ReminderNotificationRobolectricTest` 3 tests 与 `ReminderScheduleTest` 11 tests 通过 | 无 |
| S6 codec 第一阶段：ReleaseDownloadWorker Data 编解码外移 | `8ebafde refactor: extract release download work data codec` | 新增 `ReleaseWorkData.kt`；修改 `ReleaseDownloadWorker.kt`；保留 `KEY_*` 常量别名与 `input` / `releaseFrom` 委托入口 | 2/2 次 `assembleDebug` + `testDebugUnitTest` **BUILD SUCCESSFUL**（17s / 15s）；提交前追加 `--rerun-tasks` 复验 **BUILD SUCCESSFUL**（31s）；最终 83 suites / 720 tests，0 failures / 0 errors / 0 skipped；`ReleaseDownloadWorkerDataTest` 2 tests 通过 | 无 |
| S6 第二阶段：ReleaseDownloadWorker 通知适配外移 | `9c6581d refactor: extract release download notification` | 新增 `ReleaseDownloadNotification.kt`；修改 `ReleaseDownloadWorker.kt`；通知渠道、前台通知构建、`PendingIntent`、通知 id、资源文案与字节格式化移入 notifier；保留 `CHANNEL_ID` / `NOTIFICATION_ID` 别名与执行流程 | 1/1 次 `assembleDebug` + `testDebugUnitTest` **BUILD SUCCESSFUL**（18s）；83 suites / 720 tests，0 failures / 0 errors / 0 skipped；`ReleaseDownloadWorkerDataTest` 2 tests 通过 | 无 |
| S8：AppSettingsApplier 协作者拆分 | `dd2e7dd refactor: split AppSettingsApplier collaborators` | 新增 `AppBootstrap.kt`、`PlatformAppearance.kt`、`SettingsEffectExecutor.kt`、`AppInfo.kt`；修改 `AppSettingsApplier.kt`；保留全部公开入口并委托；bootstrap 顺序/错误策略、commit / applyImported 语义、`SettingsEffects` 纯规则未改；未改 `SettingsViewModel`、`SettingsStore`、`RootScreen`、`AppContainer` 装配与测试 | 1/1 次 `assembleDebug` + `testDebugUnitTest` **BUILD SUCCESSFUL**（16s）；83 suites / 720 tests，0 failures / 0 errors / 0 skipped；`StartupErrorRobolectricTest` 2 tests、`SettingsImportRobolectricTest` 3 tests、`SettingsEffectsTest` 12 tests 通过 | 无 |
| S3 第二阶段：导出打包 `BackupPackageWriter` 拆分 | `202ceec refactor: extract backup package writer` | 新增 `BackupPackageWriter.kt`；修改 `BackupService.kt`；导出时的临时目录创建与清理、快照数据库调用、图片收集、manifest 生成、ZIP 写入与时间戳文件名移入 writer；`exportBackup` 保留原入口、先 `ensureSearchIndex` 并委托；导入路径未改 | 1/1 次 `assembleDebug` + `testDebugUnitTest` **BUILD SUCCESSFUL**（19s）；83 suites / 720 tests，0 failures / 0 errors / 0 skipped；`BackupServiceRobolectricTest` 8 tests、`BackupSecurityRobolectricTest` 3 tests、`MirrorCredentialBackupServiceTest` 2 tests 通过 | 无 |
| U2 第一阶段：SettingsViewModel 备份协调器拆分 | `7ba39fa refactor: extract settings backup coordinator` | 新增 `SettingsBackupCoordinator.kt`；修改 `SettingsViewModel.kt`；导出、stageImport、runImport、导入提示状态、临时候选文件、passphrase / mode 保存、导入后清理、applyImported 或 rearm 移入 coordinator；公开方法、状态/事件流、busy 规则、writeMutex / update、权限探测与测试未改 | 1/1 次 `assembleDebug` + `testDebugUnitTest` **BUILD SUCCESSFUL**（16s）；83 suites / 720 tests，0 failures / 0 errors / 0 skipped；`SettingsImportRobolectricTest` 3 tests、`SettingsEffectsTest` 12 tests、`StartupErrorRobolectricTest` 2 tests 通过 | 无 |
| U2 第二阶段：SettingsViewModel 状态探测拆分 | `94a884c refactor: extract settings status probe` | 新增 `SettingsStatusProbe.kt`；修改 `SettingsViewModel.kt`；定位权限、通知权限、storage 探测、locationDeniedOnce 与权限回调移入 probe；公开方法、状态/事件流、refresh 时机、storage 统计项、update / writeMutex、设置写入路径与测试未改 | 1/1 次 `assembleDebug` + `testDebugUnitTest` **BUILD SUCCESSFUL**（16s）；83 suites / 720 tests，0 failures / 0 errors / 0 skipped；`SettingsImportRobolectricTest` 3 tests、`SettingsEffectsTest` 12 tests、`StartupErrorRobolectricTest` 2 tests 通过 | 无 |
| U3 第一阶段：DiaryPageViewModel 草稿 / 搜索控制器拆分 | `e5118cb refactor: extract diary draft and search controllers` | 新增 `DiaryDraftController.kt`、`DiarySearchController.kt`；修改 `DiaryPageViewModel.kt`；草稿状态 / job / draftKey / loadDraftFor / clear / 250ms 去抖与清理移入 draft controller，搜索 job / 150ms 去抖 / hit 状态 / 旧结果丢弃移入 search controller；沿用 state / update 注入；公开方法、DiaryPageState 字段与测试未改 | 2/2 次 `assembleDebug` + `testDebugUnitTest` **BUILD SUCCESSFUL**（20s / 16s，先拆 draft 后拆 search 各一次）；83 suites / 720 tests，0 failures / 0 errors / 0 skipped；`DiaryPageStateTest` 22 tests 通过 | 无 |
| U3 第二阶段：DiaryPageViewModel 地点捕获协调器拆分 | `1e595c4 refactor: extract diary location capture coordinator` | 新增 `DiaryLocationCaptureCoordinator.kt`；修改 `DiaryPageViewModel.kt`；地点捕获的 locationService 调用、PlacemarkText 到地点卡构造、14 秒 withTimeoutOrNull 外包络与 LocationCaptureResult 生成移入 coordinator；公开方法、DiaryPageState 字段、LocationService 内部与测试未改 | 1/1 次 `assembleDebug` + `testDebugUnitTest` **BUILD SUCCESSFUL**（20s）；83 suites / 720 tests，0 failures / 0 errors / 0 skipped；`DiaryPageStateTest` 22 tests、`LocationCardRulesTest` 13 tests 通过 | 无 |
| U1 第一阶段：SettingsScreen 更新控制器拆分 | `400dfd0 refactor: extract settings update controller` | 新增 `SettingsUpdateController.kt`；修改 `SettingsScreen.kt`；更新器状态机（`UpdaterUiState`）、updater 实例、WorkManager 观察与入队、terminalWorkId、dismissed_work_id prefs 移入 controller；安装 launcher 与 pendingInstallerFile 留在 Screen；公开签名、UI 文案与测试未改 | 1/1 次 `assembleDebug` + `testDebugUnitTest` **BUILD SUCCESSFUL**（17s）；83 suites / 720 tests，0 failures / 0 errors / 0 skipped | 无 |
| U1 第二阶段：SettingsScreen 镜像凭证控制器拆分 | `ec741c7 refactor: extract mirror credentials controller` | 新增 `MirrorCredentialsController.kt`；修改 `SettingsScreen.kt`；OssCredentialStore 的 load / save / clear 与 mirrorAuthConfigured 状态移入 controller；界面保留镜像对话框与 Compose UI，仍只在 state.alert 变化时刷新 configured；OssCredentialStore 未改、X6 未动、测试未改 | 1/1 次 `assembleDebug` + `testDebugUnitTest` **BUILD SUCCESSFUL**（14s）；83 suites / 720 tests，0 failures / 0 errors / 0 skipped | 无 |
| U8 第一阶段：DiaryPageScreen 分享 UI 适配器拆分 | `509ab82 refactor: extract diary share ui adapter` | 新增 `DiaryShareUiAdapter.kt`；修改 `DiaryPageScreen.kt`；分享文本拼装、DiaryText 格式化、剪贴板、分享 Intent 与 Snackbar 消息映射移入 adapter；Screen 保留 Compose UI 与回调接线；shareNow 顺序、纯函数线程安全、dayKey 差异与关闭时序未改 | 1/1 次 `assembleDebug` + `testDebugUnitTest` **BUILD SUCCESSFUL**（17s）；83 suites / 720 tests，0 failures / 0 errors / 0 skipped；`DiaryTextTest` 4 tests、`DiaryPageStateTest` 22 tests 通过 | 无 |
| U8 第二阶段：DiaryPageScreen 定位权限门拆分 | `705acfe refactor: extract location permission gate` | 新增 `LocationPermissionGate.kt`；修改 `DiaryPageScreen.kt`；定位权限检查、permissionDeniedPermanently 判断、ActivityResultLauncher / suspend continuation、取消清理与系统设置 Intent 移入 rememberLocationPermissionGate；Screen 保留 Compose UI 与回调接线；onCheckLocationAccess 语义、captureLocation、关闭时序与测试未改 | 1/1 次 `assembleDebug` + `testDebugUnitTest` **BUILD SUCCESSFUL**（15s）；83 suites / 720 tests，0 failures / 0 errors / 0 skipped | 无 |
| S2 测试准备：DiaryRepository 搜索索引 characterization 测试 | `e240766 test: characterize diary search index contracts` | 仅新增 `DiarySearchIndexContractTest.kt`（9 tests）；不改生产代码、不提取 DiarySearchIndex；固定 search 分页 / LIKE 降级、searchIndexReady 同步读、ensureSearchIndex 与 rebuildSearchIndex 的字段 / 版本写入、merge 事务内重建、写锁等待与取消重抛 | 1/1 次 `assembleDebug` + `testDebugUnitTest` **BUILD SUCCESSFUL**（13s）；84 suites / 729 tests，0 failures / 0 errors / 0 skipped；新 suite 9 tests 通过，`--rerun-tasks` 复验 2 次通过（12s / 11s） | 无 |
| S2：DiaryRepository 搜索索引生命周期拆分 | `ed5a8fc refactor: extract diary search index` | 新增 `DiarySearchIndex.kt`；修改 `DiaryRepository.kt`；searchIndexReady / ensureSearchIndex / rebuildSearchIndex / upsertFtsEntry 的数据库工作移入各自方法，仓库保留公开入口、writeMutex / singleThread 与 merge 事务内传 db；search 查询 / 分页 / snippet / 高亮未改；原子性缺口未修、测试未改 | 1/1 次 `assembleDebug` + `testDebugUnitTest` **BUILD SUCCESSFUL**（16s）；84 suites / 729 tests，0 failures / 0 errors / 0 skipped；`DiarySearchIndexContractTest` 9 tests 通过 | 无 |
| S1 测试准备：DiaryRepository 备份快照与导入合并 characterization 测试 | `00a5f80 test: characterize diary backup merge contracts` | 仅新增 `DiaryBackupMergeContractTest.kt`（10 tests）；不改生产代码、不提取合并器；固定 SKIP / OVERWRITE 整天合并与时间戳、统计、事务隔离与旧图清理、失败回滚、copyImage 时机 / 非法 schema 拒绝、写边界、snapshotDatabaseTo 成功与旧目标删除失败映射 | 1/1 次 `assembleDebug` + `testDebugUnitTest` **BUILD SUCCESSFUL**（14s）；85 suites / 739 tests，0 failures / 0 errors / 0 skipped；新 suite 10 tests 通过，`--rerun-tasks` 复验 2 次通过（11s / 11s） | 无 |
| S1 第一阶段：DiaryBackupMerger 整天合并拆分 | `3cb087c refactor: extract diary backup merger` | 新增 `DiaryBackupMerger.kt`；修改 `DiaryRepository.kt`；mergeBackupDatabase 的 schema / 图片路径校验、整天 SKIP / OVERWRITE 合并、copyImage、FTS upsert、重建索引与事务移入 merger；Repository 保留 writeMutex / singleThread、打开关闭 backupDb、异常传播、事务后旧图清理与公开入口；snapshotDatabaseTo / rawBlocksForBackup 未动、测试未改 | 1/1 次 `assembleDebug` + `testDebugUnitTest` **BUILD SUCCESSFUL**（18s）；85 suites / 739 tests，0 failures / 0 errors / 0 skipped；`DiaryBackupMergeContractTest` 10 tests、`DiarySearchIndexContractTest` 9 tests 通过 | 无 |
| S1 第二阶段：DiaryBackupSnapshot 快照读写拆分 | `d9f0ca6 refactor: extract diary backup snapshot` | 新增 `DiaryBackupSnapshot.kt`；修改 `DiaryRepository.kt`；snapshotDatabaseTo（先删目标再 VACUUM INTO，仅删除失败映射 BackupException.Database）与 rawBlocksForBackup 查询移入 snapshot；Repository 保留公开入口与 withContext(singleThread)、继续传 db / 目标路径；未新增事务 / 锁，异常行为与测试未改 | 1/1 次 `assembleDebug` + `testDebugUnitTest` **BUILD SUCCESSFUL**（18s）；85 suites / 739 tests，0 failures / 0 errors / 0 skipped；`DiaryBackupMergeContractTest` 10 tests、`DiarySearchIndexContractTest` 9 tests 通过 | 无 |

### 检查点与更早历史

- `8e6f3c6 chore: checkpoint before decoupling U4`：U4 前把上一轮遗留的 3 个文档修改单独提交为检查点，建立干净基线；未单独记录该检查点的构建/测试。
- `6a77acf chore: remove dead code`：git log 中可见的更早清理提交（14 files changed，220 deletions）。当前上下文没有保留其对应报告原文、验证或回滚记录，不能确认其属于哪一步候选。

## S6 完成情况（两个阶段）

- S6 codec 第一阶段：`8ebafde refactor: extract release download work data codec` 已提交。
  - `ReleaseWorkData.kt`：新增同包 `internal object`，承接 WorkManager Data 编解码、输入输出 key 常量和进度编解码。
  - `ReleaseDownloadWorker.kt`：codec 实现改调 `ReleaseWorkData`，保留 `KEY_*` 常量别名及 `input` / `releaseFrom` 委托入口。
- S6 第二阶段：`9c6581d refactor: extract release download notification` 已提交。
  - `ReleaseDownloadNotification.kt`：新增同包 `internal object`，承接通知渠道创建、前台通知 / `ForegroundInfo` 构建、`PendingIntent`、通知 id、资源文案与字节格式化。
  - `ReleaseDownloadWorker.kt`：只保留解码、调用 updater、写 output 与 `setForeground` 的执行流程；保留 `CHANNEL_ID` / `NOTIFICATION_ID` 常量别名。
  - 通知渠道 id、通知 id、标题正文、图标、`PendingIntent` 与 `EXTRA_OPEN_SETTINGS` 深链、进度通知字段、`FOREGROUND_SERVICE_TYPE_DATA_SYNC`、`setForeground` 位置与 `runCatching` 范围、`KEY_*`、`UNIQUE_WORK`、`ExistingWorkPolicy.KEEP` 均未改；测试未改。
- S6 两个阶段均已完成并提交。
- `.refactor/STATE.md` 的完成记录由 `chore: update refactor state` 单独提交，不包含任何业务代码。

## S8 完成情况

- `dd2e7dd refactor: split AppSettingsApplier collaborators` 已提交。
  - `AppBootstrap.kt`：同包 `internal class`，承接 bootstrap 启动顺序与错误策略。
  - `PlatformAppearance.kt`：同包 `internal class`，承接 AppCompat night mode 与 locale 适配。
  - `SettingsEffectExecutor.kt`：同包 `internal class`，承接 commit 与 applyImported 的副作用执行；两者差异保持，不调用 `effectsOf` 合并。
  - `AppInfo.kt`：同包 `internal class`，承接 appVersion 的 PackageManager 读取。
  - `AppSettingsApplier.kt`：保留原有公开入口并委托给上述协作者；bootstrap 顺序、commit / applyImported 语义、语言与 night mode 顺序、rearm 失败处理与 appVersion 空串回退未改。
  - 未改 `SettingsViewModel`、`SettingsStore`、`RootScreen`、`AppContainer` 装配与测试。
  - **待人工确认**：S8 的 `AppSettingsApplier.bootstrap` 里，`reminderScheduler.ensureChannel()` 的异常在重构前就向外抛；本轮保持原样，没有加 catch。
- S8 已完成并提交。

## S3 第二阶段完成情况

- `202ceec refactor: extract backup package writer` 已提交。
  - `BackupPackageWriter.kt`：新增同包 `internal class`，承接导出时的临时目录创建与清理、`snapshotDatabaseTo` 调用、图片收集、manifest 生成、ZIP 写入、`appVersionName` 与时间戳文件名。
  - `BackupService.kt`：`exportBackup` 保留原入口；`withContext(Dispatchers.IO)` 内先 `repository.ensureSearchIndex()`，再委托 `packageWriter.write(includeSettings, credentialPassphrase)`；`importBackup`、`hasEncryptedMirrorCredentials`、图片导入、manifest 读取、凭证解密与 `mirrorCredentials.save` 未改。
  - 返回文件仍为 `cacheDir/JustDiary_<时间戳>.jdiary`；临时目录 `jdiary_export_<stamp>` 在 `finally` 清理；单张图片失败仍只记日志；`includeSettings` 与 `credentialPassphrase` 语义、manifest 与 ZIP 结构未改。
- 历史：首次尝试因 `BackupPackageWriter.kt` 块体缺少 `return` 在 `:app:compileDebugKotlin` 失败并已回滚，`0d96a27` 标记“需人工审查”；人工确认后本轮按授权重试一次，`return try { … } finally { … }` 修复后通过。
- S3 第二阶段已完成。

## U2 第一阶段完成情况

- `7ba39fa refactor: extract settings backup coordinator` 已提交。
  - `SettingsBackupCoordinator.kt`：同包 `internal class`，承接 `exportTo`、`stageImport`、`runImport`、`cancelImportPrompt`、`onImportModeChosen`、`submitImportCredentialPassphrase`、`consumeAlert`，以及导入提示状态、临时候选文件、passphrase / mode 保存、导入后清理、`applyImported` 与提醒重排。
  - `SettingsViewModel.kt`：公开方法签名、`SettingsUiState` 字段与 `events` 流保持不变并委托给 coordinator；`update` 与 `writeMutex` 留在 ViewModel 核心，未用于保护 `applyImported` 或 `locationPermissionDenied`。
  - busy 语义保持：export 设置 `BusyKind.EXPORT`；stageImport 只检查 busy；runImport 先清 pending 再检查 busy；导入后无论成败都删除缓存文件，再清理孤儿图并按 `restoredSettings` 选择 `applyImported` 或 `rearm`，失败产生 `ImportFailed`。
  - 未改权限/存储探测或设置写入路径；测试未改。
- U2 第一阶段已完成。

## U2 第二阶段完成情况

- `94a884c refactor: extract settings status probe` 已提交。
  - `SettingsStatusProbe.kt`：同包 `internal class`，承接 `refreshStatus`、定位权限 / 通知权限 / storage 探测、`locationDeniedOnce`、`onLocationPermissionResult` 与 `onNotificationPermissionResult`。
  - `SettingsViewModel.kt`：公开方法签名、状态流与事件流保持不变；`refreshStatus` 与权限回调委托给 probe；`bootstrap` / `onForeground` 的调用时机、`SettingsUiState` 字段与 storage 统计项未变。
  - `update` 与 `writeMutex` 仍在 ViewModel 核心，未扩大保护范围；`SettingsBackupCoordinator`、设置写入路径与测试未改。
- U2 第二阶段已完成。

## U3 第一阶段完成情况

- `e5118cb refactor: extract diary draft and search controllers` 已提交。
  - `DiaryDraftController.kt`：同包 `internal class`，承接 `pendingDraft` / 草稿 job、`draftKey` / `draftKeyFor`、`loadDraftFor`、`clearEditorDraft`、250ms 去抖、`flushEditorDraft`、退出保留与 `onCleared` 清理；沿用 `state` / `update` 注入。
  - `DiarySearchController.kt`：同包 `internal class`，承接搜索 job、150ms 去抖、`setSearchVisible` / `onSearchTextChange` / `stepHit` / `consumeScrollTarget`、`recomputeHits` 与旧结果丢弃；沿用 `state` / `update` 注入。
  - `DiaryPageViewModel.kt`：公开方法签名、状态流与 `DiaryPageState` 字段未改，草稿与搜索入口委托给两个 controller；`clearEditorDraft` 仍在 `editingIndex` 清零前调用；保存 / 编辑 / 多选 / 跨日确认状态机以及 `pendingSave`、`editingIndex`、`reload`、`open(startInWrite)` 的职责未改。
  - 未改 `DiaryPageShareController`、图片导入和分享逻辑；`flushEditorDraft` 仍未新增调用点，`setDefaultLocationPrecision` 的现有行为未改；测试未改。
- U3 第一阶段已完成。

## U3 第二阶段完成情况

- `1e595c4 refactor: extract diary location capture coordinator` 已提交。
  - `DiaryLocationCaptureCoordinator.kt`：同包 `internal class`，承接 `captureLocationCard` 的 locationService 调用（权限 / 定位开关 / currentLocation / reverseGeocode / isPrecise）、PlacemarkText 到地点卡构造、14 秒 `withTimeoutOrNull` 外包络与 `LocationCaptureResult` 生成。
  - `DiaryPageViewModel.kt`：`captureLocationCard` 公开签名与 `DiaryPageState` 字段未变，委托给 coordinator；`setDefaultLocationPrecision` 仍直接 `settings.save`，`importImage` 与分享入口未改；未改 `DiaryDraftController` / `DiarySearchController`、保存 / 编辑 / 多选 / 跨日确认状态机与测试。
  - `LocationService` 内部（先查缓存、currentLocation、反向地理编码重试 / 超时 / 返回 null）未改；`LocationCaptureResult` 接口未改。
- U3 第二阶段已完成。

## U1 第一阶段完成情况

- `400dfd0 refactor: extract settings update controller` 已提交。
  - `SettingsUpdateController.kt`：同包 `internal class`，承接 `UpdaterUiState` 状态机、`GitHubReleaseUpdater` 实例、`checkForUpdate` / `download`、WorkManager 观察与入队、`terminalWorkId`、`release_download` / `dismissed_work_id` 读写。
  - `SettingsScreen.kt`：保留 Compose UI 与 `ActivityResult` launcher；通过 controller 的状态与回调交互；`pendingInstallerFile` 仍是 `remember`，ACTION_VIEW / installerUri / FLAG_GRANT_READ_URI_PERMISSION / ACTION_MANAGE_UNKNOWN_APP_SOURCES 回调保持原样；UI 文案与状态展示未改。
  - WorkManager 契约（UNIQUE_WORK、ExistingWorkPolicy.KEEP、KEY_SIZE / KEY_DOWNLOADED / KEY_SOURCE / KEY_FILE / KEY_ERROR、`releaseFrom`）、dismissed 语义与全部测试未改；镜像凭证逻辑由 U1 第二阶段拆分，未改 `SettingsViewModel` / `SettingsBackupCoordinator` / `SettingsStatusProbe`。
- U1 第一阶段已完成。

## U1 第二阶段完成情况

- `ec741c7 refactor: extract mirror credentials controller` 已提交。
  - `MirrorCredentialsController.kt`：同包 `internal class`，封装 `OssCredentialStore` 的 `load` / `save` / `clear` 与 `mirrorAuthConfigured` 状态；`refresh()` 仅在 `state.alert` 的 `LaunchedEffect` 中调用。
  - `SettingsScreen.kt`：保留镜像设置对话框与相关 Compose UI；`initial` 走 controller.load，保存 / 清除走 controller 的对应方法；`mirrorAuthConfigured` 仍只在 state.alert 变化时重读（首次由 controller 初始状态读取）。
  - `OssCredentialStore` 未改；未统一 `GitHubReleaseUpdater` / `BackupService` 的访问（X6 未动）；`SettingsUpdateController`、`SettingsViewModel`、`SettingsBackupCoordinator`、`SettingsStatusProbe` 未改；测试未改。
- U1 第二阶段已完成。

## U8 第一阶段完成情况

- `509ab82 refactor: extract diary share ui adapter` 已提交。
  - `DiaryShareUiAdapter.kt`：同包 `internal class`，承接 `shareTextsFor` 分享文案拼装、`timeLabel`、`DiaryText.format` 的 `plainText`（`diaryPlainText`）、剪贴板 `copyText`、`ShareIntents` 图片 / 文本分享与 Snackbar 消息映射。
  - `DiaryPageScreen.kt`：保留 Compose UI、`ShareSheet`、`SnackbarHost`、`SnackbarHostState` 与回调接线；`shareNow` 仍先 `openSharePanel()` 再 `shareDiary`；`shareTextsFor` / `timeLabel` 仍为纯函数；Snackbar 仍等待 `showSnackbar` 返回后 `consumeMessage`；图片用 `actualDayKey`、纯文本用 `state.dayKey` 的差异与关闭时序未改。
  - 未拆定位权限门 / `ActivityResultLauncher`（U8 第二阶段），未改 `EditorActions`、`DiaryPageViewModel`、`DiaryPageShareController` 与测试。
- U8 第一阶段已完成。

## U8 第二阶段完成情况

- `705acfe refactor: extract location permission gate` 已提交。
  - `LocationPermissionGate.kt`：同包 `@Composable rememberLocationPermissionGate` + `LocationPermissionGate`，承接定位权限检查、`permissionDeniedPermanently` 的 `shouldShowRequestPermissionRationale` 判断、`ActivityResultLauncher` 注册 / 权限结果回调、`suspendCancellableCoroutine` 与取消清理、`openAppSettings` / `openLocationSettings` 系统设置 Intent。
  - `DiaryPageScreen.kt`：保留 Compose UI 与回调接线；`onCheckLocationAccess` 的 null / 终态语义、`captureLocation = viewModel.captureLocationCard()`、launcher launch 时机、权限结果回调与关闭时序未改。
  - `permissionDeniedPermanently` 仍是 `remember`（非 saveable）；未改 `DiaryShareUiAdapter`、`DiaryPageViewModel`、`DiaryPageShareController`、`EditorActions` 与测试。
- 本轮到此停止，不执行其他候选。

## S2 测试准备完成情况

- `e240766 test: characterize diary search index contracts` 已提交。
  - 仅新增 `app/src/test/java/com/cov/justdiary/data/DiarySearchIndexContractTest.kt`（9 tests）；未改生产代码，未提取 `DiarySearchIndex`。
  - 既有覆盖：`SearchSqlTest` 固定 WHERE / count / LIMIT+1 / offset 夹紧 / `ftsEnabled=false` 的 SQL；`SearchFiltersTest` 固定 UI 分页；`DiaryRepositoryRobolectricTest` 只覆盖一次关键词命中并顺带调用 `rebuildSearchIndex`；`BackupServiceRobolectricTest` 通过导入间接走 merge → rebuild → search（失败回滚发生在 rebuild 之前）；`JustDiaryMigrationTest` 的 FTS 断言只在 `ftsSupported=true` 时执行。
  - 新增固定：`search` 的 `total` / `hasMore` / offset / `SEARCH_LIMIT` 边界（201 条 → 200 + 1）；`ftsSupported=false` 的 LIKE 降级与 fallback 高亮；`searchIndexReady()` 同步读取持久化版本；`ensureSearchIndex()` 在版本过期时重建、当前时不重建；`rebuildSearchIndex()` 重写 `edit_block.content_json` / `search_text`、`diary.summary` / `search_text`，写入 `search_index_version`；merge 导入路径在写锁内完成重建并写版本（10s `withTimeout`）；`rebuildSearchIndex()` 等待写锁时的取消会重新抛出。
  - 未覆盖 / 无法可靠补测：`diary_fts` 的直接字段重写需要 FTS5；本环境 Robolectric 的 `repository.ftsSupported=false`，没有可靠本地方式触发该分支（既有迁移测试的 FTS 分支同样只在支持 FTS5 时执行），本轮未硬写；`singleThread` 与读 / 写调度边界是私有实现，缺少可靠黑盒断言，未加反射 / 时序硬测，S2 须保持。写锁方面已有上面 merge / cancellation 两条用例，既有 backup import 测试也间接保护 merge 内不重拿写锁。
  - 已知原子性缺口（本轮不修，仅记录）：`mergeBackupDatabase` 在 `mainDb` 未提交的事务内调用 `rebuildSearchIndex(mainDb)`，后者先写 `settings.searchIndexVersion`，之后才 `setTransactionSuccessful()` / `endTransaction()`；若提交失败，索引版本可能已前进而数据回滚。本轮未改，也未编写不可靠的失败注入测试。
- S2 测试准备已完成；拆分见下一节。

## S2 完成情况

- `ed5a8fc refactor: extract diary search index` 已提交。
  - `DiarySearchIndex.kt`：同包 `internal class`，构造函数接收 `SettingsStore`、`ftsSupported: () -> Boolean`、`isFtsTablePresent: (SQLiteDatabase) -> Boolean`；承接 `searchIndexReady()`、`ensureSearchIndex(db)` 的按需判断、`rebuildSearchIndex(db)` 的 `edit_block` / `diary` / `diary_fts` 重写与 `search_index_version` 写入、`upsertFtsEntry(db, ...)`。数据库与事务由调用方传入，不打开 / 关闭数据库，不持有 `writeMutex` / `singleThread` 或获取锁。
  - `DiaryRepository.kt`：保留公开 `searchIndexReady()`、`ensureSearchIndex()`、`rebuildSearchIndex()` 与 `ftsSupported` 入口；写入口仍由 `writeMutex.withLock` + `withContext(singleThread)` 包裹后委托；`prepare()` 调用 `searchIndex.ensureSearchIndex(db)`；merge 在已有 `mainDb` 事务内调用 `searchIndex.rebuildSearchIndex(mainDb)` 与 `searchIndex.upsertFtsEntry(...)`；`touchDiary` 的 FTS upsert 也委托。`search` 查询、`SearchSql`、`SearchUtil`、snippet / 高亮未改。
  - 约束未改：`DiarySearchIndex` 不另开数据库、不重拿写锁，`search` 仍不等待 `writeMutex`，取消仍重新抛出；字段与索引版本写入不变，`SettingsStore.invalidate` 联动保持（同一 `SettingsStore` 实例）；已知原子性缺口未修（版本仍写入 merge 事务提交前）。测试未改，`DiarySearchIndexContractTest` 9 tests 通过。
- 本轮到此停止，不执行其他候选。

## S1 测试准备完成情况

- `00a5f80 test: characterize diary backup merge contracts` 已提交。
  - 仅新增 `app/src/test/java/com/cov/justdiary/data/DiaryBackupMergeContractTest.kt`（10 tests）；未改生产代码，未提取合并器。
  - 既有覆盖：`BackupServiceRobolectricTest` 的 `skip mode keeps the existing day and overwrite replaces it` 覆盖 SKIP / OVERWRITE 的整天内容与三个统计字段；`images referenced by a block are packed and restored` 覆盖 `importedImages` 由 BackupService 计数为 1；showcase 导入覆盖多天 / 多片段统计；`generated package days are searchable after import` 覆盖导入后可搜；`a failure on the second day rolls back the whole import and its images` 覆盖空库失败回滚与新导入图片清理（失败发生在 rebuild 之前）；`BackupRejectionRobolectricTest` 覆盖 `InvalidVersion`，`BackupSecurityRobolectricTest` 覆盖非法图片路径在写入前抛 `InvalidManifest`；`DiarySearchIndexContractTest` 覆盖 merge 路径重建索引并写版本；`DiaryRepositoryRobolectricTest` 的旧图清理只覆盖 `updateBlockContent`，不是 merge。
  - 新增固定：SKIP 保留原 diary / block 身份与时间戳并只导入缺失日期；OVERWRITE 删除旧 block / diary 行（旧 id 不再可读）并按备份 day_key、diary / block created_utc 与 updated_utc 写入；备份 diary 缺少时间列时回退当前时间窗；merge 暂停在 copyImage 时独立连接仍读旧数据、旧图仍存在，提交后才删旧图且立即可搜；copyImage 抛错时旧 data / 旧图完整保留；copyImage 只对实际导入的日期调用，merge 返回 `importedImages=0` 而服务层计数由既有测试覆盖；非法 `edit_block` schema 抛 `InvalidManifest` 且不写行、不调用 copyImage；`snapshotDatabaseTo` 覆盖已有目标文件生成有效快照；旧目标删除失败映射为 `BackupException.Database`；merge 进行中并发写被串行挡住。未使用 sleep 或反射。
  - 未覆盖 / 无法可靠补测：Robolectric 的 `ftsSupported=false`，OVERWRITE 时删除旧 `diary_fts` 行及重建 FTS 无法在本地执行（既有迁移测试的 FTS 分支同样只在支持 FTS5 时执行），未硬写；`writeMutex` 与 `singleThread` 的私有边界无法从公开 API 分开断言，新增 gate 用例固定两者共同保证的可观察串行 / 事务隔离行为；“rebuild 同一事务内失败回滚”没有可靠故障注入点，只由代码顺序与现有搜索 / 回滚用例间接保护。
  - 现状差异（未改，需人工确认）：`snapshotDatabaseTo` 只在旧目标删除失败时映射为 `BackupException.Database`；`VACUUM INTO` 自身失败未包装（实测抛 `SQLiteCantOpenDatabaseException`，例如目标父路径是普通文件），未写会把缺失映射当预期的测试。
- 已知原子性缺口（本轮不修，仅记录）：`mergeBackupDatabase` 在 `mainDb` 提交前由 `searchIndex.rebuildSearchIndex(mainDb)` 写入 `settings.searchIndexVersion`；若事务提交失败，版本可能已前进而数据回滚。
- S1 测试准备已完成；第一阶段见下一节。

## S1 第一阶段完成情况

- `3cb087c refactor: extract diary backup merger` 已提交。
  - `DiaryBackupMerger.kt`：同包 `internal class`，接收 `DiarySearchIndex`；`merge(mainDb, backupDb, mode, copyImage, ftsSupported)` 承接 `requireBackupSchema` / `validateBackupImageSources` 校验、SKIP / OVERWRITE 整天合并、旧 blocks / diary / FTS 删除、`copyImage` 重写、FTS upsert、`searchIndex.rebuildSearchIndex(mainDb)`、单个 `beginTransactionNonExclusive` 事务与统计计数，返回 `MergeResult(stats, removedImageSrcs)`。不打开 / 关闭数据库、不获取写锁，`mainDb` / `backupDb` / `mode` / `copyImage` / FTS 标志均由仓库传入。
  - `DiaryRepository.kt`：保留公开 `mergeBackupDatabase()`；继续持有 `writeMutex` / `singleThread`、打开主库与备份库、`backupDb.close()`、异常传播、事务返回后的 `deleteImagesIfUnreferenced(mainDb, imagesDir, merged.removedImageSrcs)` 旧图清理与 `BackupStats` 返回。`snapshotDatabaseTo`、`rawBlocksForBackup` 未迁出；未改测试。
- 行为未改：单事务与同事务重建索引、成功后立即可搜、提交后清旧图、失败回滚旧数据 / 旧图、SKIP / OVERWRITE 与时间戳回退、`BackupStats`（`importedImages` 仍由 BackupService 补入）、`copyImage` 时机、非法 schema / 路径在写入前抛 `BackupException`。两个已知缺口原样保留：索引版本仍写在 merge 事务提交前；`snapshotDatabaseTo` 的 `VACUUM INTO` 失败未包装为 `BackupException.Database`（本阶段未动 snapshot）。
- S1 第一阶段已完成；第二阶段见下一节。

## S1 第二阶段完成情况

- `d9f0ca6 refactor: extract diary backup snapshot` 已提交。
  - `DiaryBackupSnapshot.kt`：同包 `internal class`，`snapshotDatabaseTo(db, target)` 原样执行先删旧目标（失败抛 `BackupException.Database`）、再 `VACUUM INTO`（自身失败仍不包装）；`rawBlocksForBackup(db)` 原样查询 `SELECT_BLOCKS_FOR_INDEX` 返回 `List<Pair<Long, String>>`。不打开 / 关闭数据库、不获取锁、不新增事务。
  - `DiaryRepository.kt`：保留公开 `snapshotDatabaseTo()` / `rawBlocksForBackup()` 与 `withContext(singleThread)` 调度，传入 `helper.writableDatabase` 与目标路径并委托；`writeMutex` 仍由仓库持有；`BackupPackageWriter` 的调用、manifest 计数与图片收集未改（三者仍不在同一读事务）。
  - 约束未改：`snapshotDatabaseTo` 先删后 VACUUM 的顺序、只有旧目标删除失败包装、VACUUM 失败未包装；`rawBlocksForBackup` 查询与返回不变；未新增 catch / 事务 / 锁；索引版本在 merge 事务提交前写入的缺口未修；未改测试。
- 本轮到此停止；S1 两个阶段均已完成，按当前上下文记录的解耦阶段到此结束。

## 解耦分析报告候选状态

> 原解耦分析报告正文已丢失（见 `decoupling-report.md`），无法确认完整候选清单及原文描述。以下只列当前上下文实际出现过的候选/边界，状态以本轮可见执行记录为准，不补写报告原文。

| 候选 / 范围 | 当前上下文可确认的内容 | 状态 |
|---|---|---|
| U4 | `EditorTextArea` 已独立成类的部分原样拆分 | **已做** — `cff1dc1` |
| S4 第一阶段 | UpdateManifest 的 Release DTO、URL 信任策略、`firstSuccessfulSource` 重试 helper 外移 | **已做** — `471cad7` |
| S4 第二阶段 | 本轮未获授权 | **未做**（本轮明确不继续） |
| S3 第一阶段 | `BackupManifestReader`、`BackupImageImporter` 提取 | **已做** — `7345594` |
| S3 第二阶段：导出打包 `BackupPackageWriter` 拆分 | 导出打包外移至 `BackupPackageWriter`；`exportBackup` 保留入口并先 `ensureSearchIndex` | **已做** — `202ceec` |
| S5 | `ReminderNotifier` 通知适配器拆分；X1（Worker 依赖注入拆分）保持原样 | **已做** — `2bb41eb` |
| S6 codec 第一阶段 | `ReleaseWorkData` Data 编解码外移 | **已做** — `8ebafde` |
| S6 第二阶段：`ReleaseDownloadNotification` 拆分 | 通知适配外移 | **已做** — `9c6581d` |
| S8 | 拆 `AppSettingsApplier`：AppBootstrap / PlatformAppearance / SettingsEffectExecutor / AppInfo | **已做** — `dd2e7dd` |
| S8 遗留：`ensureChannel` 异常传播 | `AppSettingsApplier.bootstrap` 中 `reminderScheduler.ensureChannel()` 的异常在重构前即向外抛，本轮保持原样、未加 catch | **待人工确认** |
| U2 第一阶段 | 从 `SettingsViewModel` 拆出同包 `SettingsBackupCoordinator`，承接导出 / 导入会话 | **已做** — `7ba39fa` |
| U2 第二阶段 | 从 `SettingsViewModel` 拆出同包 `SettingsStatusProbe`，承接权限 / 存储探测 | **已做** — `94a884c` |
| U3 第一阶段 | 从 `DiaryPageViewModel` 拆出同包 `DiaryDraftController` 与 `DiarySearchController` | **已做** — `e5118cb` |
| U3 第二阶段 | 从 `DiaryPageViewModel` 拆出同包 `DiaryLocationCaptureCoordinator`，承接地点捕获 | **已做** — `1e595c4` |
| U1 第一阶段 | 从 `SettingsScreen` 拆出同包 `SettingsUpdateController`，承接更新状态机与 WorkManager 观察 | **已做** — `400dfd0` |
| U1 第二阶段 | 从 `SettingsScreen` 拆出同包 `MirrorCredentialsController`，封装 OssCredentialStore 读写与 mirrorAuthConfigured 状态 | **已做** — `ec741c7` |
| U8 第一阶段 | 从 `DiaryPageScreen` 拆出同包 `DiaryShareUiAdapter`，承接分享文案 / 剪贴板 / 分享 Intent / Snackbar 映射 | **已做** — `509ab82` |
| U8 第二阶段 | 从 `DiaryPageScreen` 拆出同包 `rememberLocationPermissionGate`，承接定位权限门 | **已做** — `705acfe` |
| S2 测试准备 | 为 `DiaryRepository` 搜索索引生命周期补 characterization 测试，不改生产代码 | **已做** — `e240766` |
| S2 拆分 | 将 `DiaryRepository` 搜索索引生命周期拆成同包 `DiarySearchIndex` | **已做** — `ed5a8fc` |
| S1 测试准备 | 为 `DiaryRepository` 备份快照与导入合并补 characterization 测试，不改生产代码 | **已做** — `00a5f80` |
| S1 第一阶段：DiaryBackupMerger 拆分 | 从 `DiaryRepository` 拆出同包 `DiaryBackupMerger`，承接 `mergeBackupDatabase` 的整天合并实现 | **已做** — `3cb087c` |
| S1 第二阶段：DiaryBackupSnapshot 拆分 | 从 `DiaryRepository` 拆出同包 `DiaryBackupSnapshot`，承接 `snapshotDatabaseTo` / `rawBlocksForBackup` | **已做** — `d9f0ca6` |
| X1–X6 | 不能碰的边界；其中 X1 为 Worker 依赖注入拆分 | **不做** |
| S7、U5、U6、U7、U9 | 需人工确认 | **未做**（待人工确认） |
| 其他 | 仅在范围/禁止提示中出现过编号，报告正文已丢失，无法确认具体内容 | **未做**（状态以重新生成的报告为准） |

## 下一步准备做的候选

- 性能基线阶段（只读）已完成（`b7477fe`）；E1 确认性 profiling 已完成（报告 §8，`2c0b736`）。
- **E1 方案 A 已实施**（`8626b25 perf: reuse decoded lines for editor selection`）：两处选区换算复用同一时刻 `state.lines`，不再重复整篇 `fromSpannable`；收窄后的等价性 gate、测试、测量见报告 §9 与下节。**未实施方案 B**；其它候选（U1、H1、SH1、B3 等）暂停，等待人工指示。
- **B1 已实施**（`0f9a672 perf: skip search index rebuild when import changes nothing`，报告 §11）：全 SKIP / 空备份且 `indexUsable` 时跳过 rebuild；其余仍重建，原子性修复保持。**B1 准备与原子性修复仍见报告 §10 / §10.6**；其它性能候选（U1、H1、SH1、B3 等）暂停，不自动推进；FTS5 搜索路径、应用内更新下载、真机/硬件 GPU、Macrobenchmark/Baseline Profile 等未测项见报告 §4。
- 原解耦分析报告已丢失，无法确认原计划的下一候选；重新生成报告或用户明确指定前，不启动任何新候选。
- 边界记录仍有效：X1–X6 未改；S1、S2 已完成；S7、U5、U6、U7、U9 需人工确认。
- 收尾一致性审计（只读）已完成（`.refactor/final-audit.md`，`78160fa`）；本轮未启动任何候选、未修复任何问题；未处理项与需人工决定事项见该报告 §6，等待人工决定。
- 3.0 设计地基 B1（只读审计）已完成（报告 `.refactor/design-system-audit.md`，`8bdd88b`）；B2 静态截图基线也已完成（见下）；B3 也已完成（见下）；B4 已完成（见下）；B5 已完成（见下）；B6 第三批 / B 阶段最终验收已完成（见下；B6 已完成并勾选，B 阶段完成）；C1 已确认（“3.0 设计实施 — C1：3.0 设计方向与页面迁移计划（方案待确认）”）；C2 已完成（“3.0 设计实施 — C2：主题入口 + Settings 试点（已完成）”）；C3 已完成（“3.0 设计实施 — C3：Search 搜索页试点（已完成）”）；C4 已完成（“3.0 设计实施 — C4：Home 重组修复 + 主 CTA 按压形态试点 + 截图基线（已完成）”）；C5 已完成（“3.0 设计实施 — C5：Footprint 迁移（已完成）”）；C6 已完成（“3.0 设计实施 — C6：Diary / Editor 迁移（已完成）”）；C6.5 已完成（“3.0 设计实施 — C6.5：Settings 文案精简与高级内容收起（已完成）”）；C6.6 已完成（“3.0 设计实施 — C6.6：QuickWriteFab + 首页 one-shot 直接写（已完成）”）；C7 已完成（“3.0 设计实施 — C7：全量验收与 3.0 设计阶段收尾（已完成）”）；C 阶段（C1–C7）完成；C8 3.0.0 已发布（“C8：3.0 发布（已完成）”，待真机验证）；无进一步自动发布。
- 3.0 设计地基 B2 静态截图基线已完成（12 张 reference PNG）：试点 2 张 smoke + 扩展 10 张（4 类真实区块、light/dark、fontScale=1.5、840×420 宽屏）；12 个 screenshot tests 通过，88/762 单测全绿；**CI 接入暂缓**；B3 已完成（见下）。
- 3.0 设计地基 B3 已完成：material3 1.4.0→1.5.0（BOM 2026.09.00 / Compose 1.12.1 未变）；18 张 screenshot baseline 通过（2 张差异已人工接受，属 1.5.0 默认样式）；88/762 单测全绿；2 条 `rememberModalBottomSheetState` 弃用 warning 留 B4/B5；B4 已完成（见下）。
- 3.0 设计地基 B4 第一批已完成：主题 token 基础层（零视觉变化，未做调用点迁移）；18 张截图零差异，90 suites / 771 tests 全绿（+9 token 单测）；B4 第二批已完成（见下）；B4 已完成，B5–B6 未开始。
- 3.0 设计地基 B4 第二批已完成（B4 完成）：共享组件 + Settings/Search 等值采用 70 处 token 引用；18 张截图零差异，90 suites / 773 tests 全绿（+2 等值/回退单测）；未迁移的其它调用点交给 B5；B5 已完成（见下）。
- 3.0 设计地基 B5 第一批已完成（D2 共享组件归位；B5 进行中、仍未勾选）：`DiaryImageCard` / `LocationCard` / `MarkerRow` 迁入 `ui/components`，共享 helper / geometry 随迁；18 张截图零差异，90 suites / 773 tests 全绿；D1、D3–D8 转入 3.0 设计实施阶段评估；B5 第二批已完成（见下）；B5 已完成，B6 未开始。
- 3.0 设计地基 B5 第二批已完成（B5 完成）：统一 `rememberReduceMotion()`、9 处审计缺口补 reduce 分支（snap / 终值）、motion token 等值采用、两处 bottom sheet 迁移到 `rememberBottomSheetState`；18 张截图零差异，93 suites / 781 tests 全绿（+3 suites / +8 tests）；D1、D3–D8 延后，直接跟手手势与 M3 默认动效未覆盖；B6 已开始（第一批见下）。
- 3.0 设计地基 B6 第二批已完成（大字号与高对比；B6 进行中、仍未勾选）：新增 9 张 preview（fontScale=2.0 ×7 + 高对比 ×2）→ 27 张 screenshot baseline；Footprint 大字号自适应卡高（380/540dp）与两列/上下布局、DateRangeSheet FlowRow + 日期上下排列、compact 月标题槽 34→57dp、Editor 角标走 DynamicTypeMetrics、高对比边界扩展（Divider / 卡片 / OutlinedTextField / AssistPill）；普通 18 张 reference 零字节变化；99 suites / 794 tests 全绿（+2 suites / +4 tests）；CalendarDayGrid 日号 / 正常字号 Footprint 五列大数值等延后，B6 第三批（性能测量、最终验收）待做。
- 3.0 设计地基 B6 第三批 / B 阶段最终验收已完成（B6 完成并已勾选；B 阶段完成；C 未开始）：最终 99 suites / 794 tests、27/27 screenshot、29 既有 warning；E1 9 轮 W1 中位 468.2ms（fromSpannable 1/键；同机旧版对照 458.8ms，无代码回归）、B1 中位 41ms、D2 冷启动 1150ms、morph / 滚动持平或略好；`HomeScreen` 组合期 `weekProgress.value` 确认仍在（未修，交 C）；D1/D3–D8、CalendarDayGrid 大字号、1.0× Footprint 五列既有裁切、Baseline Profile/Macrobenchmark 未做、真机验证 pending（非阻塞）等延后；见 `.refactor/b-stage-final-report.md`；C1 设计方向与页面迁移计划见 `.refactor/c-design-direction.md`（已确认，见下）；C2 已完成（见下）。

## 不能碰的边界

- **X1 到 X6**：不能碰（X1 为 Worker 依赖注入拆分）。
- **S1**：中风险（测试准备、第一阶段与第二阶段均已完成）。
- **S2**：中风险（已完成：测试准备 `e240766` + 拆分 `ed5a8fc`）。
- **S7、U5、U6、U7、U9**：需人工确认。

## 报告持久化状态

- `.refactor/diagnosis.md`：只读清理诊断报告原文在当前上下文中已丢失，标注“上下文已丢失，需重新生成”。
- `.refactor/decoupling-report.md`：解耦分析报告原文在当前上下文中已丢失，标注“上下文已丢失，需重新生成”。
- `.refactor/final-audit.md`：收尾一致性审计报告（`78160fa docs: add final refactor audit`）。
- `.refactor/ROADMAP-3.0.md`：3.0 三阶段路线图（A. 2.0 收尾 / B. 3.0 设计地基 / C. 3.0 设计实施）；A1、A2 已完成，B1–B6 全部完成、B 阶段完成（B2 静态基线完成、CI 接入暂缓；真机验证 pending 非阻塞；B6 第三批 `05f12a2`）（A1 `8bf6150`；A2 2.0.10 发布 `d95ef62` / `9d63063`；B1 设计系统审计 `8bdd88b`；B2 试点 `d0e4b11`；B2 扩展 `781c597`；B3 预防性预览 `01db4c6`；B3 升级 `83e6f39`；B3 文档 `440089d`；B4 第一批 `d93283d`；B4 第二批 `0da4e10`；B5 第一批 `c4b947b`；B5 第二批 `d3ef250`；B6 第一批 `d5045d6`；B6 第二批 `08ef4b7`；B6 第三批 `05f12a2`）；C1 已确认、C2 已完成（theme `b7c036e`、settings `5950e10`）、C3 已完成（`11d24ff` / `fdb80b7`）、C4 已完成（`bf6a651` / `1e4e425` / `4da28ed`）、C5 已完成（`cdd75a9` / `17954c7`）、C6 已完成（`c67ae92` / `c975e88`）、C6.5 已完成（`d402760`）、C6.6 已完成（`79b724d` / `7aa3874` / `3aa1d26`）、C7 已完成（`ee96bef`）、C8 已完成（`772895b` / `35ac9f7`）；C 阶段（C1–C7）完成，3.0.0 已发布、待真机验证；C2 结果见 `c2-theme-settings-diff-report.md`，C3 见 `c3-search-diff-report.md`，C4 见 `c4-home-report.md`，C5 见 `c5-footprint-diff-report.md`，C6 见 `c6-diary-report.md`，C6.5 见 `c6-5-settings-copy-report.md`，C6.6 见 `c6-6-quick-write-fab-report.md`，C7 见 `c7-final-validation.md`，C8 见 `../docs/ui-audit/3.0.0/release-verification.txt` 与 `../docs/release-notes/3.0.0.md`。
- `.refactor/design-system-audit.md`：B1 3.0 设计系统审计（`8bdd88b docs: add design system audit`）+ §13 B2 试点结果（`d0e4b11 test: add Compose screenshot testing pilot`）+ §14 B2 扩展结果（`781c597 test: expand Compose screenshot baseline`）+ §15 B3 material3 1.5.0 升级结果（`83e6f39 build: upgrade Compose Material3 to 1.5.0`；`440089d docs: record Material3 1.5 upgrade result`）+ §16 B4 第一批主题 token 基础层结果（`d93283d feat(theme): add design token foundation`）+ §17 B4 第二批共享组件 / Settings / Search 等值采用结果（`0da4e10 refactor(theme): adopt design tokens in shared and pilot controls`）+ §18 B5 第一批 D2 共享组件归位结果（`c4b947b refactor(ui): move shared cards to components`）+ §19 B5 第二批统一 reduce-motion / motion token / bottom sheet API 结果（`d3ef250 refactor(motion): unify reduce-motion handling`）+ §20 B6 第一批无障碍语义与触控目标修复结果（`d5045d6 fix(a11y): improve touch targets and semantics`）+ §21 B6 第二批大字号与高对比修复结果（`08ef4b7 fix(a11y): improve large-text and high-contrast support`）+ §22 B6 第三批性能复测与 B 阶段最终验收结果（`05f12a2 docs: record B6 performance validation and close design foundation`）；覆盖主题、硬编码、动效、组件、自适应、页面地图、无障碍、测试与预览、token 建议、material3 升级评估；B2 推荐见报告 §8/§11，B2–B6 结果见 §13–§22；B6 第一批截图差异报告见 `.refactor/b6-batch1-touch-target-diff-report.md`；B6 第二批截图差异报告见 `.refactor/b6-batch2-accessibility-diff-report.md`。
- `.refactor/b3-upgrade-diff-report.md`：B3 1.5.0 截图差异报告（已人工接受）；含 1.4/1.5 对照与 diff 图（`.refactor/b3-upgrade-diff/`）；初始 18 tests / 2 failed，接受后仅 2 张 reference 更新、其余 16 张不变；`83e6f39` 入库。
- `.refactor/performance-baseline.md`：性能基线报告（只读测量、环境、已测项与未测项、候选瓶颈清单）+ §8 E1 确认性 profiling + §9 E1 方案 A + §10 B1 准备、§10.6 原子性修复 + §11 B1 实施结果与 D2 实测 + §12 B6 第三批复测（2026-12-27，2.0.10/24；E1/B1/冷启动/morph/滚动）；修改过本报告的提交：`b7477fe`、`2c0b736`、`b7b4927`、`4ffd487`、`f814b75`、`3950372`、`e8144f1`、`05f12a2`；相关代码/测试提交（未改本报告）：`8626b25`、`daf0ae6`、`5b900f2`、`0f9a672`。
- `.refactor/b-stage-final-report.md`：B 阶段最终报告（B6 第三批性能复测、最终回归门禁、weekProgress 确认、B1–B6 完成情况与 D1/D3–D8 等延后清单；2026-12-27，`05f12a2`）。
- `.refactor/b6-third-perf-evidence.json`：B6 第三批逐轮性能复测数据（E1 9 轮 + 旧版对照 3 轮、B1、D2 冷启动、morph、滚动；`05f12a2`）。
- `.refactor/c-design-direction.md`：C1 3.0 设计方向与页面迁移计划（2026-12-27；C1 已确认、C2 已完成、C3 已完成、C4 已完成、C5 已完成、C6 已完成、C6.5 已完成、C6.6 已完成；`7644dcb docs: add 3.0 design direction`；C2 更新随 `5950e10`，C3 更新随 `fdb80b7`，C4 更新随 `4da28ed`，C5 更新随 `17954c7`，C6 更新随 `c975e88`，C6.5 更新随 `d402760`，C6.6 更新随 `7aa3874`，C7 更新随 `ee96bef`，C8 发布记录 §17）；含产品气质与不可牺牲原则、推荐方向与三个支柱/三个不做、material3 1.5.0 采用矩阵、具体设计决策、迁移顺序与逐屏范围/验收、Home `weekProgress.value` 修复与测量、验证/性能门槛/回滚、C2–C7 实施与验证记录（§9–§16）、C8 3.0.0 发布记录（§17）；C1–C8 见 `.refactor/ROADMAP-3.0.md`。
- `.refactor/c2-theme-settings-diff-report.md`：C2 主题入口 + Settings 试点实施与截图差异报告（2026-12-27；开工 `c60af9f`；theme `b7c036e` / settings `5950e10`）；含 theme wiring 证据、fallback 颜色与对比度、Settings 预览、31 张截图实际差异/归因、测试结果与既有 Settings 大字号观察。
- `.refactor/c2-theme-settings-diff/`：C2 截图证据（before / after / diff 各 16 张 + before/after 全部 31 张；`diff-stats.json`、`preview-hashes.txt`、`SHA256SUMS.txt`）。
- `.refactor/c3-search-diff-report.md`：C3 Search 筛选 chip shape morph 试点与截图差异报告（2026-12-27；开工 `7cd91a0`；feat `11d24ff` / test `fdb80b7`）；含 helper 规则、reduce 门控、DateRangeSheet 语义记录、`MotionScheme.expressive()` 局部评估与回退、34 张截图实际差异/归因、测试结果与裁切审查。
- `.refactor/c3-search-diff/`：C3 截图证据（before / after 各 34 张、diff 6 张；`diff-stats.json`、`preview-hashes.txt`、`SHA256SUMS.txt`、`expressive-trial.txt`）。
- `.refactor/c4-home-report.md`：C4 Home weekProgress derivedStateOf 重组修复 + 主 CTA 按压形态试点 + 6 张 Home 截图基线报告（2026-12-27；开工 `b10dc74`；`bf6a651` / `1e4e425` / `4da28ed`）；含 baseline→after 5 循环重组/fps/墙钟、slow-morph 端点/顶栏证据、CTA 规则、旧 34 张零 diff、既有 2.0× 裁切记录。
- `.refactor/c4-home-recomposition-evidence.json`：C4 原始测量 rows（baseline/after 20×2）、host load、门槛、补充复核、测量作用域说明。
- `.refactor/c4-home-diff/`：C4 截图证据（6 张新基线副本、40 张哈希、diff-stats.json、live 2.0 复现图、SHA256SUMS）。
- `.refactor/c4-home-slow-morph/`：C4 slow-morph 录屏证据（170 帧接触表、analysis.json：顶栏 50.8%/49.9% 单次切换、端点无空帧/重叠）。
- `.refactor/c5-footprint-diff-report.md`：C5 Footprint 迁移与截图差异报告（2026-12-27；开工 `36ed885`；`cdd75a9` / `17954c7`）；含 1.0× 长数字 TextLayoutResult 复现/量化、fit 方案、主数字 Emphasized、4 张实际 diff 与 38 张不变、测试结果与范围收口。
- `.refactor/c5-footprint-diff/`：C5 证据（before/after 各 42 张、diff 4 张、`diff-stats.json`、`preview-hashes.txt`、`SHA256SUMS.txt`、`overflow-measurement.json`）。
- `.refactor/c6-diary-report.md`：C6 Diary / Editor 迁移报告（2026-12-27；开工 `0056dcb`；`c67ae92` / `c975e88`）；含阅读页 CTA helper 复用、7 张新基线、Editor 预览 wrapper/dark Context 说明、E1 9 轮、49/49 截图与测试结果。
- `.refactor/c6-diary-e1-evidence.json`：C6 E1 单键 trace 原始数字（9 轮 W1 / fromSpannable_n / 文本长度 / host load）。
- `.refactor/c6-diary-diff/`：C6 截图证据（before 42 / after 49 / new 7；`preview-hashes.txt`、`diff-stats.json`、`SHA256SUMS.txt`）。
- `.refactor/c6-5-settings-copy-report.md`：C6.5 Settings 文案精简与高级内容收起报告（2026-12-27；开工 `8f7bd19`；`d402760`）；含 122 个文案 before → after → 理由审计表、安全提示保留清单、before 49 / after 51 截图 evidence、2.0× 审查、104 suites / 817 tests。
- `.refactor/c6-5-settings-copy-diff/`：C6.5 截图证据（before 49 / after 51 / diff 5；`preview-hashes.txt`、`diff-stats.json`、`before-sha256.txt`、`after-sha256.txt`、`SHA256SUMS.txt`）。
- `.refactor/c6-6-quick-write-fab-report.md`：C6.6 QuickWriteFab + one-shot 直接写报告（2026-12-27；开工 `a7cf012`；`79b724d` / `7aa3874`）；含显示矩阵、one-shot 说明、底部让位、before 51 / after 52 截图清单、测试与 review 记录。
- `.refactor/c6-6-quick-write-fab-diff/`：C6.6 截图证据（before 51 / after 52 / diff 11；`preview-hashes.txt`、`diff-stats.json`、`before-sha256.txt`、`after-sha256.txt`、`SHA256SUMS.txt`）。
- `.refactor/c7-final-validation.md`：C7 全量验收与 3.0 设计阶段收尾报告（2026-12-27；开工 `bb89c5e`；`ee96bef`）；含最终门禁、B6 性能复测全套、C4 重组回归、C6.6 矩阵/a11y、52 张截图摘要、延期项与滚动 pre-reboot 环境注记。
- `.refactor/c7-final-validation-evidence.json`：C7 证据 JSON（门禁、E1/B1/cold/morph/scroll 各组、C7 重组计数、C6.6 测试矩阵、截图 manifest、host load 时间线）。
- `docs/release-notes/3.0.0.md`：3.0.0 中文发布说明（设计与体验、性能、兼容性 schema v6 / formatVersion 2 / ContentDocument v3 不变、验证与 Manual pending）。
- `docs/ui-audit/3.0.0/release-verification.txt`：3.0.0 发布验证记录（APK/AAB 大小与 SHA-256、签名、测试/截图、脚本、mirror/GitHub/update.json、首次 preflight 与合法重试、Manual pass pending）。

## 性能优化大阶段

### 性能基线（只读，已完成）

- 2026-12-26：只读性能基线测量与候选瓶颈识别完成；完整报告 `.refactor/performance-baseline.md`，commit `b7477fe docs: record performance baseline`。
- 未修改任何生产代码、配置、依赖或测试；测量脚本、UIAutomator 临时 jar 与原始日志在 `/tmp/jdperf/`（不入库）。
- 已测：`WritingStatsPerformanceTest`（5 次中位 87ms / P95 89ms）、冷启动、首页 morph 帧与月度滚动、编辑器大文本输入（55,830 字符）、搜索（D2 3,088 天，LIKE 路径）、备份导出/导入、分享渲染、更新检查；均为 debug + Pixel 10 Pro AVD（API 37，60Hz，SwiftShader），不代表真机。
- 未测（需设备或工具）：FTS5 搜索路径、应用内更新下载、真机/硬件 GPU、Macrobenchmark/Baseline Profile 效果、ImageShareRenderer 分段耗时、中文真实 IME、release/R8 启动、真实照片与 PBKDF2 凭证导入导出等；详见报告 §4。
- 候选瓶颈：E1（编辑器每键全篇 Spannable 解码/全量修补）、B1（导入无条件全库重建索引）、U1（下载每 8KiB 进度回调）、H1（周 morph 组合期读 `weekProgress.value`）、SH1（分享长图渲染）、B3（导出 70 个图片 entry 仅 6 个唯一源图）等；完整表（预期收益/风险/行为等价验证/确认所需测量）见报告 §5。
- 本轮止于基线报告；没有实施任何优化，没有提出代码补丁。

### E1 确认性 profiling（已完成，未实施优化）

- 2026-12-26：按用户指示只做 E1（编辑器大文本输入时每键整篇 Spannable 解码 + 全量修补）的确认性 profiling；**未改生产代码、依赖、配置、测试**，只用 `/tmp/jdperf/` 的临时测量装置与现有数据。追加证据与方案到 `.refactor/performance-baseline.md` §8，commit `2c0b736 docs: add E1 editor input profiling`。
- 方法：一次 `input keyevent 29`（文本 56,424 字符 / 251 行；55,830 字符种子经开列表拆行）+ ART streaming method trace 拿 exact 调用次数（262MB、19,569,993 records；其 wall 时间被放大约 12×，不用于时间）+ `am profile start --sampling 1000` 1ms 采样 3 次拿时间（W1 中位 501.2ms：busy 265.0ms、idle 236.2ms）。
- 调用次数确认：每键 `SpannableBridge.fromSpannable` **3 次**（不是 2 次）；`parseLine`/`extractRuns` 各 **753**（3×251 行）；`currentSelection` 2（afterTextChanged 显式 1 + `DiaryEditText.onSelectionChanged` listener 1）、`locate` 6；`onUserText` 内 `needsWholeLineRewrite` / `needsBlockMetricsRewrite` / `hasLeakedParagraphSpan` 各 1，三个 `EditorParagraphOps` 修补各 1；`hasChanges` 2、`linesToParts` 5、`currentDraft` 1、`serializeContent` 1、`EditorDraftStore.save` 1（后台）。
- 时间归因（第一次完整 trace，W1=531.3ms）：3 次 `fromSpannable` 96.6ms（18.2%；3 次中位 82.1ms）、Android 文本替换/布局约 106.6ms（20.1%）、`serializeContent` 51.4ms（9.7%）、EditorTextState 重建/修补约 11.4ms、选区映射本身约 1.3ms（成本主要是重复解码）、`linesToParts` 约 6.3ms、main idle 234.4ms（44.3%）；`SpannableBuilder.isWatcher`（EmojiCompat）self 45.5ms。250ms 去抖等待 + 27.3ms 后台 save；commitText→草稿落盘完成 804.8ms。
- 长度缩放：`fromSpannable` 三次合计中位 30.2ms（60 行/20,024 字）→56.8ms（120 行/41,081 字）→82.1ms（251 行/55,830 字）；`onUserText` 14.8→33.0→53.8ms；`serializeContent` 20.1→35.9→47.9ms。120 字符对照：big 编辑器 10.07s vs small 编辑器 2.41s（4.2×）vs search 输入框 3.42s；同一设备/同一注入，差异可归于长度相关的编辑器处理（82.1ms×91–105 已落地字符≈7.5–8.6s，与 10.07s 同量级）；绝对秒数受 emulator/SwiftShader 放大，不能外推真机。
- 两个候选（详见报告 §8.5）：**A（推荐）**选区换算复用 `state.lines`，fromSpannable 3→1，预期单键约 −48–49ms（W1 约 −9%），风险是 IME/早退/span 变化下选区等价，先补全 offset 等价 characterization；**B（次选）**把 `currentDraft()` 的 linesToParts+serializeContent 移出主线程，预期移走约 51ms 主线程工作（W1 9.7%），不解决 120 字符连续输入主成本，风险是草稿最新内容/双 debounce 顺序。
- 本轮到此停止：只报告 profiling 结论与推荐方案 A，**不实施任何优化**。

### E1 方案 A（已实施，2026-12-26）

- 2026-12-26：按用户收窄后的 gate 完成 E1 方案 A；**只做方案 A**，未做方案 B 或其它优化。报告 §9。
- 收窄 gate（通过）：非 blocked-newline 路径要求 raw `currentSelection` 结果完全一致；blocked-newline（居中空行输入法直接提交换行、规则 4 早退）允许 raw 不同，但 afterTextChanged 与 onSelectionChangedListener 两条路径在调用 `state.onSelectionChanged` 后的 `state.selection`、`pendingFlags`、`currentLine`、active/selection flags、`currentFormat`、`lineRange`、`centerEnabled`、`composing`、`revision`、`lines` 全部一致。全仓搜索确认 `currentSelection` 只有两处消费者（均直接传给 `state.onSelectionChanged`）。
- 测试：`EditorSelectionStateLinesEquivalenceTest` 更新并保留（4 个测试通过）——16 个非 blocked 路径 raw 一致、IME 组合中一致、混合文档所有 `0≤start≤end≤len` 选区对一致、blocked-newline 保留 raw 差异记录并断言收窄后的派生状态等价。首轮严格 gate 停在 `ec69bd6`，收窄后通过。
- 代码：仅 `EditorTextArea.kt` 两处调用点改传 `state.lines`；`currentSelection` 签名由 `Spanned` 改为 `List<EditorLine>` 并删掉内部 `fromSpannable`。未改 `onUserText` 内部解码/修补/早退，未增状态字段，未改回调顺序/次数、`updateComposition`/`consumeInsertedRange` 位置或跨行选区语义。生产改动+测试提交 `8626b25 perf: reuse decoded lines for editor selection`。
- 测试/构建：`./gradlew :app:assembleDebug :app:testDebugUnitTest --console=plain` BUILD SUCCESSFUL；86 suites / **743 tests**，0 失败/0 跳过；新测试 4/4 通过。
- 测量（同套单键装置；Pixel_10_Pro AVD API37、SwiftShader、debug 2.0.9(23)，`2023-06-15` 251 行，1ms sampling，每组 3 次中位）：
  - exact streaming：`fromSpannable` **3→1**；`parseLine`/`extractRuns` **753→251**；`currentSelection` 2→2、`locate` 6→6、`onUserText` 1→1。
  - **W1 501.2→395.9ms（−105.3ms，−21.0%）**；busy 265.0→156.3ms；idle 236.2→239.6ms。
  - `fromSpannable` 总耗时中位 **82.1→19.0ms**（−76.9%）；`onUserText` 53.8→26.0ms；`currentSelection` 36.5→≤2.5ms。
  - 条件：post 主 3 轮在重开进程后采集（56,429–56,431 字 vs 基线 56,424–56,428，均 251 行、同一行首、同一单键）；stream 前 56,424 字 post 轮 W1=373.5ms。stream 后未重开进程直接采的 2 条 post 轨迹 W1=649.4/594.5ms（整体阶段放大）不纳入主对比。绝对秒数受 emulator/SwiftShader 放大，不外推真机；未重测 120 字符端到端。
- 本轮止于 E1 方案 A；方案 B 及其它候选未实施，等待人工指示。

### B1 准备（已完成，未实施）

- 2026-12-26：按用户指示只做 B1（导入后无条件全库 rebuildSearchIndex，包括全 SKIP）的准备；**未改生产代码、未实施条件跳过**；报告 §10，新增测试提交 `daf0ae6 test: characterize B1 import search index rebuild`。
- 判断确认：全 SKIP 时 `DiaryBackupMerger.merge` 的删改不发生在 SKIP 分支（`skippedDays++` 后 `continue`，不读 blocks、不 copyImage、不写）；唯一主库 SQLite 写是 `:117` 的无条件 `rebuildSearchIndex`（3,642 block 的 normalize/flatten update + 3,088 diary RECOMPUTE + 可选 FTS 全重建 + `settings.searchIndexVersion`）；该 rebuild 及 FTS 在 merge 外层事务内，version 走 SharedPreferences。merge 后 `deleteImagesIfUnreferenced` 空列表直接 return；BackupService 的 settings 只解析进 stats、mirror credential 写 SharedPreferences；Coordinator 的 cleanupOrphanImages 只读库删文件、applyImported 写 SharedPreferences 业务设置（不写 search_index_version）——**merge 之后无其它主库 DB 写**。全 SKIP 仍可能有 prefs/凭证/孤儿图片文件/提醒副作用。
- 最小安全跳过条件（方案）：`importedDays==0 && overwrittenDays==0 && searchIndexReady() && (!ftsSupported || isFtsTablePresent(mainDb))`，且必须先修原子性缺口。必须保留 rebuild：有新增或覆盖；searchIndexReady false / 版本过期；FTS 表缺失；空备份但索引未就绪；原子性缺口未修。空备份且索引可用可跳过。
- 原子性缺口：merge 中 `DiarySearchIndex.kt:60` 在 DB 事务提交（`DiaryBackupMerger.kt:118-120`）前写 `searchIndexVersion`，SharedPreferences 不回滚；若 merge 前索引不 ready 且提交失败/进程在写入后死掉，会留 ready=true 的旧索引。建议前置修复：transaction 成功后再写 version。本轮未改生产。
- 新增测试：`app/src/test/java/com/cov/justdiary/data/DiaryImportSearchIndexContractTest.kt`（6 cases，全绿）：全 SKIP 搜索结果/行不变+版本/ready；全 SKIP 过期索引仍重建并可搜；新增 1 天仍全量重建（修复未受影响陈旧日）；覆盖仍全量重建；空备份 ready 无改动；空备份过期索引仍重建。全量 `:app:testDebugUnitTest` 87 suites / **749 tests** 通过（基线 743）。
- 成功标准（下一轮）：同 §3.5.2 的 UIAutomator `ImportPerfTest -e runs 3 -e mode skip` + logcat T0→`导入完成`；D2 基线 349/396/377ms（中位 377）；最低通过线中位 **≤283ms（−25%）且 3 次<377ms**，目标 **≤200ms**；全 SKIP/ready 不得再出现 `搜索索引重建完成`；`:app:testDebugUnitTest` 749+、全部正确性断言（全 SKIP 结果/行不变、过期索引重建、新增/覆盖全量重建且即搜、空备份、FTS 分支、原子性）必须保持。
- 本轮止于 B1 准备报告与测试；未实施跳过，等待人工指示。

### B1 原子性修复（已完成，未实施 B1 跳过）

- 2026-12-26：只修复 §10.2.1 的原子性缺口（`search_index_version` 在 merge 事务提交前写入）；**未实施 B1 条件跳过**，不改版本常量/schema/公开方法签名/FTS 行为/rebuild 查询与合并逻辑。报告 §10.6，commit `5b900f2 fix: commit search index version after merge transaction`。
- 实现：`DiarySearchIndex` 拆出 `internal rebuildSearchIndexData(db): Int`（原全部 rebuild 查询/FTS，不写 version/不打印完成日志）与 `internal markSearchIndexReady(blockCount)`（写 version + 原日志）；原 `fun rebuildSearchIndex(db)` 仍 = data 后立刻 mark，保证 `ensureSearchIndex` / `DiaryRepository.rebuildSearchIndex` 成功后的可观察结果不变。`DiaryBackupMerger.merge` 事务内只 `rebuildSearchIndexData`，等 `endTransaction()` 正常返回后才 `markSearchIndexReady(checkNotNull(rebuiltBlockCount))`；事务回滚或提交抛异常时走不到 mark，version 不前进、ready 不会变 true。添加 internal seam `DiaryRepository.afterRebuildBeforeCommitForTest`（仅测试钩子，默认 null）注入回滚。
- 失败注入：在 `DiaryBackupMergeContractTest` 新增 2 个测试——`merge marks the index ready only after the transaction commits`（钩子中 ready 必须 false，merge 后 true/version4/可搜）与 `a rollback after rebuilding the index does not advance its version and retry recovers`（重建后抛 `IllegalStateException` 令事务回滚：version 仍为 3、ready=false、新日未落库；重试成功 ready/version/search 恢复）。实现前（旧代码）全量 751 中这两个测试均按预期失败 `expected:<false> but was:<true>`；修复后全绿。现有 characterization 测试未依赖旧顺序，无需改预期。
- 验证：`./gradlew :app:assembleDebug :app:testDebugUnitTest --console=plain` → BUILD SUCCESSFUL；87 suites / **751 tests**（749 + 2），0 失败/0 错误/0 跳过。改动：`DiarySearchIndex.kt`、`DiaryBackupMerger.kt`、`DiaryRepository.kt`、`DiaryBackupMergeContractTest.kt`。
- 本轮止于原子性修复；B1 条件跳过仍未实施，等待人工指示。

### B1 实施（已完成）

- 2026-12-26：在 §10.6 原子性修复基础上实施 B1 条件跳过；**只做 B1**；commit `0f9a672 perf: skip search index rebuild when import changes nothing`，报告 §11。未改其它优化或公开 API。
- 实现：`DiarySearchIndex.isIndexUsable(db)`（internal）= `searchIndexReady() && (!ftsSupported() || isFtsTablePresent(db))`；`ensureSearchIndex` 复用同一判据（与原早退等价）。`DiaryBackupMerger.merge` 在循环后按严格条件 `hasDataChange = importedDays>0 || overwrittenDays>0`、`indexUsable`：仅 `!hasDataChange && indexUsable` 跳过 `rebuildSearchIndexData`/`markSearchIndexReady`（无 version、无完成日志）；其余仍事务内 `rebuildSearchIndexData`，`endTransaction()` 成功后才 `markSearchIndexReady`（5b900f2 的原子性保持）。未改 stats/数据/copyImage/SKIP/OVERWRITE/FTS/schema/版本常量；空备份同一条件。
- 测试：更新 `DiaryImportSearchIndexContractTest` 6 个用例（全 SKIP 可用时探针确认不重建+无 log、未就绪/新增/覆盖/空备份的 rebuild 计数与结果）并新增 `isIndexUsable` FTS/版本判定测试；`DiaryBackupMergeContractTest` 新增 importedDays-only / overwrittenDays-only（均 0 blocks）仍 rebuild 的 2 个边界用例。`./gradlew :app:assembleDebug :app:testDebugUnitTest --console=plain`：87 suites / **754 tests**，0 失败/0 跳过（751 + 3）。
- D2 全 SKIP 实测（同 §10 口径；删除 E1 临时 3 天恢复 D2 3,088 天/3,642 block；`JustDiary_test.jdiary` 88 天包；T0 点 `Skip existing` 前设备 epoch→logcat `导入完成` epoch）：基线 349/396/377ms（中位 377、P95 396），B1 后 **41/46/41ms（中位 41、P95 46）**，**−336ms（−89.1%）**；3 次 stats 均 +0/88 skip/0/0 block/0 图；3 次 logcat 均无 `搜索索引重建完成`；测量后 DB 仍 3,088 天/3,642 block、`search_index_version=4`。验收门槛（中位≤283ms、3 次<377、目标≤200、无 rebuild log）全部通过。
- 限制：本环境 FTS=false，FTS 表缺失分支仅 `isIndexUsable` 单元测试，未在 FTS5 设备端到端；绝对毫秒为模拟器 T0→日志值，不外推真机。证据 `/tmp/jdperf/b1/run{1,2,3}.json` 等。
- 本轮止于 B1 实施与实测；未开始其它优化。

## 收尾一致性审计（只读，已完成）

- 2026-12-26：按用户要求完成只读收尾一致性审计；**未改生产代码、测试、配置和依赖**，未删除任何内容、未修复任何问题。报告 `.refactor/final-audit.md`（`78160fa docs: add final refactor audit`）；本 STATE 更新单独提交 `chore: update refactor state`。审计时 HEAD 为 `3950372 docs: record B1 optimization result`，对比基线 `6a77acf^` = `5222bba`。
- 构建 / 测试：`./gradlew :app:assembleDebug :app:testDebugUnitTest --console=plain` → BUILD SUCCESSFUL（首次 49 tasks up-to-date / 501ms；追加 `--rerun-tasks` 全量重跑 37s）；**87 suites / 754 tests，0 failures / 0 errors / 0 skipped**。启动既有 AVD `Pixel_10_Pro`（API 37）后执行 `:app:connectedDebugAndroidTest` → BUILD SUCCESSFUL，**7 tests / 0 failures / 0 errors / 0 skipped**（4 个类）；随后关闭模拟器。
- Git：审计开始与结束 `git status` 干净、`git diff --check` exit 0、无未跟踪临时文件；`6a77acf^..HEAD` 共 54 个提交（含 `6a77acf`；`6a77acf..HEAD` 53），refactor 19 / test 4 / perf 2 / fix 1 / docs 5 / chore 23；审计时 STATE 的 31 个 hash 全部可解析且范围内；无代码/测试/优化提交遗漏；`main` 领先 `origin/main` 54（未推送）。
- 文档：README/AGENTS/docs/**（20 文件）0 个过时引用，`verify_docs.py` PASS；`CLAUDE.md` 与 `.claude/skills/*/SKILL.md` 不存在也未被引用。范围外补充：11 处生产注释仍引用已移除设计文档（报告 §3.5，未修改）。
- 遗留物：0 个未使用整文件、0 个 TODO/FIXME；7 个仅测试钩子、49 个兼容委托（41 保留 / 8 可选清理）、2 个 typealias（均保留）、19 个旧常量别名（7 保留 / 12 可选清理）、23 个零引用声明，分类与证据见报告 §4（均未删除）。新发现 `flushEditorDraft` 无调用方、`Lunar.clearCache` 无调用方（待人工决定，报告 §4.7 / §6.5）。
- 前后对比（`app/src/main/**/*.kt`，`wc -l` 含空行/注释）：129 → 157 文件（+28，+21.7%）；34,216 → 34,721 行（+505，+1.48%）；新增 28 / 修改 22 / 删除 0；最大文件 `EditorTextArea.kt` 1,676 → 371（#1→#30），当前最大 `EditorSpans.kt` 1,106；无新增文件进入 Top 10；方法见报告 §5.1。
- 仍未处理 / 待人工决定（详见报告 §6）：`ensureChannel` 异常传播（`AppBootstrap.kt:32` 仍无 catch）与 `snapshotDatabaseTo` 的 `VACUUM INTO` 异常未包装（`DiaryBackupSnapshot.kt:19`）为 STATE 明写的两个“待人工确认”；X1–X6 不碰边界（仅 X1 有定义，X2–X5 已丢）；S7、U5、U6、U7、U9 待确认；S4 第二阶段未授权；E1 方案 B 与 22 个性能候选未实施/暂停；10 类未测；2 份报告丢失；“低优先候选”查无字面来源、无法确认。**本轮不修复任何问题，等待人工决定。**
- 审计发现的非阻断小瑕疵（均未修）：`b7b4927` / `4ffd487` / `3950372` 同时改了 STATE 与报告（与“单独 chore”表述不一致）；STATE 的报告 hash 清单漏 4 个改报告的提交；`performance-baseline.md:505` 有尾随空白（范围级 diff check，工作区 diff 干净）；旧 STATE 章节“原子性未修”与已修复现状并存；`6a77acf` / `8e6f3c6` 缺验证记录。

## 收尾决定与最终注释清理（已完成）

- 2026-12-26：用户确认收尾决定；本轮只做注释/文档清理，**未改业务逻辑、测试、依赖或配置**，未扩大范围。下列“收尾一致性审计”节中的“未修改 / 待人工决定”是审计时点记录，对应项已按本节决定处理。
- 收尾决定（均接受现状）：
  - `ensureChannel` 原有异常传播：**接受**，不新增 catch；现状仍由 `SettingsViewModel.bootstrap` 的 `runCatching` 转为 `startupError` 并进入启动错误页。
  - `snapshotDatabaseTo` 的 `VACUUM INTO`：**接受原有异常类型**，不包装为 `BackupException.Database`。
  - `flushEditorDraft` 与 `Lunar.clearCache`：**继续保留，不接线、不删除**，只作为已知问题记录；KDoc 已改为如实写明“当前没有调用方”。
  - 测试专用钩子、兼容委托、旧常量别名、零引用声明：**均不删除**；final-audit §4 的“可选清理”均不执行。
  - S4 第二阶段、S7、U5、U6、U7、U9、X1–X6：**不碰**。
- 本轮改动（只改注释/文档）：
  - 按 final-audit §3.5 修复 **11 处** 引用已删除设计文档的生产注释（9 个文件：`AppTab.kt`、`BlockGeometry.kt`、`Components.kt` ×3、`EditorFormatActions.kt`、`SettingsFormat.kt`、`CalendarLayout.kt`、`Theme.kt`、`DateFormats.kt`、`date_formats.xml`）；删除过时的文档路径引用，保留原有技术含义。
  - 按 final-audit §4.7 修复事实明显错误的注释（7 个文件）：`Color.kt` / `Theme.kt` 的 `BrandSeed` 回落色板说明、`EditorModel.kt` 的 `imageSrc` 说明、`DiaryPageViewModel.kt` 与 `DiaryDraftController.kt` 的 `flushEditorDraft` KDoc、`Lunar.kt` 的 `clearCache` KDoc、`ShareLayout.kt` 的 `headerFooterOnlyHeight` KDoc。`DateFormats.dayStartLabel` 等准确的注释未改。
  - 删除 `.refactor/performance-baseline.md:505` 的行尾空白（仅空白）。
- 验证（全部通过）：
  - `./gradlew :app:assembleDebug :app:testDebugUnitTest --console=plain` → **BUILD SUCCESSFUL in 18s**（49 actionable tasks: 12 executed, 37 up-to-date）；**87 suites / 754 tests，0 failures / 0 errors / 0 skipped**。
  - `python3 tools/verify_docs.py` → `Documentation/configuration checks passed`（exit 0）；`git diff --check` exit 0。
  - `git diff` 只涉及 16 个文件：14 个 Kotlin 文件仅注释、1 个 XML 文件仅注释、1 个 Markdown 文件仅行尾空白；无测试、配置、依赖或生产逻辑改动。逐个剥离 Kotlin/XML 注释后与 `edc5c67` 内容一致（仅注释/空白变化），已做静态比对确认。
- 提交：`e8144f1 docs: clean stale comments and close-out notes`；随后 `chore: update refactor state` 单独提交本文件。
- 仍为已知问题（不修）：`ensureChannel` 异常传播、`VACUUM INTO` 异常类型、`flushEditorDraft` 无调用方（已由 3.0 准备 A1 `8bf6150` 接线修复，见文末）、`Lunar.clearCache` 无调用方；FTS 表缺失 repair 的失败原子性例外（final-audit D7）；E1 方案 B、22 个性能候选与 10 类未测项保持暂停；2 份丢失报告、`6a77acf` / `8e6f3c6` 缺验证记录；“低优先候选”仍无法确认。其余授权/规划项（S7、U5、U6、U7、U9、S4 第二阶段、性能候选、报告重生成等）仍待人工另行决定。
- 本轮顺带修正的失真记录（未改任何历史 hash）：更正“报告持久化状态”的 hash 清单（实际改过 `performance-baseline.md` 的是 `b7477fe`、`2c0b736`、`b7b4927`、`4ffd487`、`f814b75`、`3950372`、`e8144f1`；原清单混列代码/测试提交且漏 4 个报告提交）；将“本文件由单独的 chore 提交持久化”改为“通常单独提交，3 个 docs 报告提交也同期更新”；在“已完成步骤与 commit”前增加历史阅读提示（“原子性未修”等为当时记录，已由 `5b900f2` 修复）。

## 3.0 准备第一阶段 — A1（已完成）

- 2026-12-26：按用户指示先建 `.refactor/ROADMAP-3.0.md`（A. 2.0 收尾 / B. 3.0 设计地基 / C. 3.0 设计实施），本轮只做 **A1：审计并修复 `flushEditorDraft` 数据丢失窗口**；未进入 B/C，未做其它候选。
- 审计（只读核对实际代码后确认，未照搬 final-audit §4.7 结论）：
  - 原 `DiaryPageScreen` 的 ON_STOP observer 只调 `editorActions.flushDraft()`；`EditorScreen` 把 `EditorActions.onFlushDraft` 接到 `latestOnDraftChanged(currentDraft())` → `DiaryPageViewModel.onEditorDraftChanged` → `DiaryDraftController.onEditorDraftChanged`：同步设置 `pendingDraft` / `pendingDraftKey`，但只 `scope.launch(Dispatchers.IO) { delay(250); drafts.save(...) }`。`DiaryDraftController.flushEditorDraft()` 与 `DiaryPageViewModel.flushEditorDraft()` 全仓确实没有调用方（grep 确认）；`EditorScreen` 的 `snapshotFlow(...).debounce(250)` 还让输入后进入 pending 前有一层 250ms 去抖。
  - 真实窗口：ON_STOP 之后、延迟保存执行之前进程被回收（Android 此时不保证 `onDestroy` / `onCleared`）会丢掉去抖窗口内最新内容；`onCleared` 只是兜底，且只保存 `pendingDraft`。
  - 其它路径核对：预测性返回（`PredictiveBackHandler`）与顶栏返回同样只调 `editorActions.flushDraft()`（只更新 pending 并重启去抖）；随后 ExitConfirm 的「保留草稿」走 `savePendingDraft()`（同步写）、「放弃」/空内容/保存成功走 `clearEditorDraft()`（清空语义不变）。`onCleared` 在 `pageOwner.viewModelStore.clear()` / 页面销毁时同步保存 pending，保留为兜底；没有在 onCleared 兜底的关闭路径上重复写。依赖 onCleared 兜底的页面切换日（launch intent）等路径本轮未改（不属于 flushEditorDraft 接线；按“不顺手改其他 bug”）。
- 最小修复：
  - `DiaryPageScreen.kt`：新增页面级 `flushEditorDraftNow = { editorActions.flushDraft(); viewModel.flushEditorDraft() }` —— 先由前者同步更新 controller 的 `pendingDraft`，再由后者取消 250ms 去抖并同步 `drafts.save`；用于 ON_STOP、预测性返回、顶栏返回三处（原来都只调 `editorActions.flushDraft()`）；ON_STOP 的 `DisposableEffect` key 增加 `viewModel`。
  - 正常输入仍走原 250ms 去抖（未动 `onEditorDraftChanged` / `DRAFT_SAVE_DEBOUNCE_MS`）；`save` / `exitKeepDraft` / `exitDiscardDraft` / `clearEditorDraft` / `onCleared` 的实现未改。
  - KDoc：`DiaryDraftController.flushEditorDraft`、`DiaryPageViewModel.flushEditorDraft` 去掉“当前没有调用方（未接线）”并写明调用顺序；`EditorScreen.EditorActions.flushDraft` 改写为“只同步上报并重启去抖，不直接写盘，调用方还需调用 flushEditorDraft()”。
  - 未改其它 bug（`Lunar.clearCache`、`ensureChannel` 异常传播、`VACUUM INTO` 等保持原状）。
- 回归测试（新增 **8** 个）：
  - `DiaryPageStateTest.kt` +6：去抖窗口内 `flushEditorDraft()` 立即写入最新草稿（覆盖已落盘的旧草稿）；排队中的旧内容去抖保存被取消、不覆盖已 flush 草稿；flush 之后继续输入仍经过 250ms 去抖；返回 → ExitConfirm → 保留草稿同步写入；返回 → 放弃仍清掉已 flush 草稿；`ViewModelStore.clear()`（onCleared 兜底）仍保存 pending 草稿。
  - 新增 `DiaryDraftLifecycleTest.kt` +2（Robolectric Compose 真驱动 `DiaryPageScreen`）：Activity `moveToState(CREATED)` 触发 ON_STOP 后无需等待即可读到编辑器最新草稿；顶栏返回在弹 ExitConfirm 前同步写入最新草稿、选「保留草稿」后仍在。
  - 临时把 ON_STOP 改回旧接线验证：`DiaryDraftLifecycleTest` 的 ON_STOP 用例按预期失败（草稿为 null）；恢复后通过（旧接线未提交）。
- 验证：`JAVA_HOME='/Applications/Android Studio.app/Contents/jbr/Contents/Home' ./gradlew :app:assembleDebug :app:testDebugUnitTest --console=plain` → **BUILD SUCCESSFUL in 18s**；追加 `--rerun-tasks` 全量重跑 **BUILD SUCCESSFUL in 25s**（49 tasks executed）；**88 suites / 762 tests，0 failures / 0 errors / 0 skipped**（原 754 + 新增 8）。`git diff --check` exit 0。
- 提交：`8bf6150 fix: flush editor draft before app goes to background`（改动 7 文件：`DiaryPageScreen.kt`、`DiaryDraftController.kt`、`DiaryPageViewModel.kt`、`EditorScreen.kt`、`DiaryPageStateTest.kt`、`DiaryDraftLifecycleTest.kt`、`.refactor/ROADMAP-3.0.md`）；随后 `chore: update refactor state` 单独提交本文件与 `.refactor/ROADMAP-3.0.md` 的完成状态。
- 本轮到此停止：A1 完成；B/C 未开始，等待后续指示。

## 3.0 准备第二阶段 — A2（已完成）

- 2026-12-26：按用户指示把 **2.0.10 正式发布到阿里云对象存储镜像和 GitHub，供真机下载测试**；本轮只做 A2，未进入 B/C。
- 发布前检查（全部通过；未打印任何密钥、token 或 `.env` 内容）：`gh auth status` 已登录 `SeanCSLegion`；根 `.env` 存在（mode 600）且 `JUSTDIARY_OSS_PUBLISHER_ACCESS_KEY_ID` / `JUSTDIARY_OSS_PUBLISHER_ACCESS_KEY_SECRET` 均非空；`keystore.properties` 的 `storeFile` / `storePassword` / `keyAlias` / `keyPassword` 均已设置且 `signing/justdiary-release.jks` 存在；`local.properties` 的 `justdiary.updateManifestUrl` 指向 `https://justdiary-updates-android.oss-cn-hangzhou.aliyuncs.com/justdiary/update.json`；`origin` 可访问（推送前 `origin/main` = `5222bba`）。
- 基线验证：HEAD `928b2f1`（A1 完成）时 `./gradlew :app:assembleDebug :app:testDebugUnitTest --console=plain` 通过；追加 `--rerun-tasks` 重跑 26s：**88 suites / 762 tests，0 failures / 0 errors / 0 skipped**。
- 版本与文档：`version.properties` → `VERSION_CODE=24` / `VERSION_NAME=2.0.10`；新建 `docs/release-notes/2.0.10.md`（草稿后台 / 返回同步保存、编辑器大文本输入性能、全 SKIP 导入跳过全库索引重建、测试 762；明确未真机验证，schema v6 / formatVersion 2 / ContentDocument v3 未变）；更新 `README.md` 与 `docs/release.md` 的当前版本（及示例）；`python3 tools/verify_docs.py` PASS。提交 `d95ef62 chore(release): 2.0.10`（4 文件，+28/−6）。
- tag 与推送：在 `d95ef62` 创建 tag `v2.0.10`；`git push origin main`（`5222bba..d95ef62`）与 `git push origin v2.0.10` 成功；`git ls-remote` 确认 `refs/heads/main` 与 `refs/tags/v2.0.10` 都指向 `d95ef62a5c6d262b5a956bee0bb5e0572836630c`（= HEAD）。
- 发布（保留原始失败记录；均在任何上传之前停下）：
  - 第 1 次 `./gradlew publishRelease -PnotesFile=docs/release-notes/2.0.10.md`：`:app:testDebugUnitTest` / `:app:assembleRelease` / `:app:bundleRelease` 均通过，随后 `:publishRelease FAILED`，原始错误 `publish failed: Working tree is not clean. Commit the release before publishing.`（构建刚结束的短暂未跟踪 `.kotlin/sessions` 文件导致；随后 `git status` 已干净）。此刻未上传：公开清单仍 2.0.9/23，`gh release view v2.0.10` 为 “release not found”。
  - 第 2 次：直接 `python3 tools/publish_release.py --notes-file docs/release-notes/2.0.10.md --skip-tests --skip-build`（未设 `JAVA_HOME`），在 `verify_release_apk.py` 失败，原始错误 `The operation couldn’t be completed. Unable to locate a Java Runtime.`（仍未上传）。
  - 第 3 次：设置本机项目 `JAVA_HOME` 后，用已通过测试 / 构建与校验的同一产物按文档允许的重试路径（`--skip-tests --skip-build`）成功：V4 签名 GET 校验 APK → 创建 GitHub Release → 最后上传 update.json 并公开校验。未手工上传、未修改 update.json、未绕过校验。
- 发布结果：APK `app/build/outputs/apk/release/app-release.apk` **4,472,878 bytes**，sha256 `b454298a76a5c502b9355773e43f952cac4f895d0f565499e453a7775289bc2a`；AAB 6,559,616 bytes，sha256 `70afb1012436f542343a166ee265fa2a2fa7e3603a2ed31f37a66f12094f19af`；签名证书与 2.0.9 相同（Signer #1 SHA-256 `885ef7ddaba8f4c17680ca92263a63bd8440b3de96667b75e91c9ab8d3b9dcb9`）。
  - GitHub Release：https://github.com/SeanCSLegion/JustGDiary/releases/tag/v2.0.10（asset `JustGDiary-2.0.10.apk` 4,472,878 bytes，digest 匹配）。
  - 镜像 APK：https://justdiary-updates-android.oss-cn-hangzhou.aliyuncs.com/justdiary/apk/JustGDiary-2.0.10.apk
  - update.json：https://justdiary-updates-android.oss-cn-hangzhou.aliyuncs.com/justdiary/update.json（version 2.0.10 / 24；公开 manifest sha256 `60f35f9bf565fdb28fa6356f8caf9b5bd3fcacfe9306cd93f59784063628c333`；响应 `Cache-Control: no-cache`）。
  - 发布后验证：重跑 `:app:assembleDebug :app:testDebugUnitTest` → **88 suites / 762 tests，0 failures / 0 errors / 0 skipped**；`python3 -m unittest discover -s tools -p 'test_*.py'` → 4 tests OK；`verify_sqlite_schema.py` / `verify_backup_contract.sh` / `verify_docs.py` 均 PASS。
- 发布后记录：`docs/ui-audit/2.0.10/release-verification.txt`（真实版本 / 大小 / SHA-256 / 762 tests / 脚本结果 / 失败与重试说明）；`docs/update-source-mirror.md` 当前状态改为“**2.0.10 已发布，待真机验证**”，待办保持未勾选（2.0.9 → 2.0.10 升级与草稿 / 输入验证；2.0.9 加密镜像凭证恢复）。提交 `9d63063 docs: record successful 2.0.10 automated publish`（2 文件，+54/−2），已 `git push origin main`。
- 仍待真机验证（未声称已完成）：从 2.0.9 检查更新到 2.0.10 并确认更新源显示对象存储镜像；升级安装；切后台 / 返回后的草稿保存；大文本输入体验；2.0.9 起的加密镜像凭证备份 / 恢复；以及文档中既有的镜像回退、校验拒绝、费用告警等手动项。B/C 尚未开始。

## GitHub Actions 文档链接修复（已完成）

- 2026-12-26：`main` 上 `d95ef62` / `9d63063` / `9fd1c9a` 三次 Android CI 均在 `Build + JVM tests → Docs / release config verifier` 失败：`Documentation/configuration checks failed:` 后列出 `.refactor/performance-baseline.md links to missing path: /Users/cov/JustGDiary/...`（76 个链接 / 28 行）；unit 的其它步骤与 instrumented 步骤通过。
- 根因：`.refactor/performance-baseline.md` 的 Markdown 链接写成本机绝对路径 `/Users/cov/JustGDiary/...`；本地 `verify_docs.py` 因该路径恰好存在而通过，GitHub runner 上不存在。
- 修复：76 个链接统一改为相对仓库根（`../app/...`、`../.github/...` 等）；`tools/verify_docs.py` 增加对绝对本地路径链接的校验（`links to a machine-specific absolute path`），让同类问题能在本地被发现。未改生产代码、测试、依赖或发布产物。
- 验证：`python3 tools/verify_docs.py` PASS；临时构造绝对路径链接时按预期失败；在不含 `.env` 的临时副本（不同路径）跑 `verify_docs.py` PASS；`python3 -m unittest discover -s tools -p 'test_*.py'` 4 tests OK。提交 `75ecc9f fix(ci): make performance baseline links repo-relative` 已推送；GitHub Actions run `51953088920`：**success**（Build + JVM tests 42s；Instrumented tests API 35 2m55s）。
- 约定已写入维护文档，避免再犯：`AGENTS.md` 的 Change rules 第 7 条与 `docs/README.md` 的“文档约定”。随后 `chore: update refactor state` 提交本记录并推送；CI run `51953519435`：**success**。

## 3.0 设计地基 — B1 设计系统审计（已完成）

- 2026-12-26：按用户指示只做 **B1：3.0 设计系统审计**；只读调查，**未修改业务代码、依赖、资源或测试**。只新增 `.refactor/design-system-audit.md`，并更新 `.refactor/ROADMAP-3.0.md`（B 阶段拆为 B1–B6，标 B1 完成）与本文件（`chore: update refactor state`）。报告提交 `8bdd88b docs: add design system audit`（2 文件：审计报告 + ROADMAP）；本次 STATE 更新是随后单独的 `chore: update refactor state`。
- 基线：审计开始时 HEAD `9fd1c9a`、工作区干净（已确认 `git log -3` / `git status`）。审计期间外部新增 `75ecc9f` / `c996492` / `b1f56c0`（只改 `.refactor/`、`AGENTS.md`、`docs/README.md`、`tools/verify_docs.py`；`git diff 9fd1c9a..b1f56c0 -- app/src` 为空；写报告时 HEAD `b1f56c0`）。源码行号/计数对两个 HEAD 相同。
- 报告 `.refactor/design-system-audit.md` 覆盖用户要求的 10 项：主题现状；硬编码风格（含 Top20）；动效；组件清单；自适应布局；页面地图；无障碍现状；测试/预览现状 + B2 两套截图方案；token 建议；material3 1.4.0 → 1.5.0 升级评估。另给出 B2 推荐与 B1–B6 拆分。
- 关键数字：硬编码口径 547 命中 / 41 文件（Top20 446 / 81.5%）；`.dp` 415（325 数字字面量）；`RoundedCornerShape` 24（14 Radius + 2 命名 + 8 数字）；`tween` 24 + `spring` 1；`@Preview` 0；`contentDescription` 92 token / 88 行 / 24 文件；跨页 Composable 5 个（2 in components + 3 in diary）；`LocalReduceMotion` 5 个读取点；`MaterialTheme.shapes` 2 次；`motionScheme`/`MaterialExpressiveTheme` 0；现有 88 suites / 762 tests（缓存全绿）+ 4 类 / 7 connected；无任何截图基线。
- 关键结论：主题入口已有，但只接 `colorScheme` + `typography`（未传 shapes / motionScheme）；`material3 1.4.0` 的 `MotionScheme` / `MaterialExpressiveTheme` 为 `internal`，B3 升 1.5.0 才公开；token 层已有雏形（Radius/Spacing/TypeSize/DynamicTypeMetrics/EditorTypography/Local*），颜色与排版采用度高，间距/形状来源/elevation/动效偏弱；`@Preview=0`、无截图基线；B2 推荐 **方案 A：官方 Compose Preview Screenshot Testing（AGP 9.5 test suites + engine 0.0.1-alpha18）**，备选 Roborazzi 1.84.0（未验证；sdk35）；B3 最小升级为 `gradle/libs.versions.toml:9` 一行 1.4.0→1.5.0（BOM 2026.09.00 不动；BOM 2026.12.00 另步评估）；B4–B6 依次主题 token、动效与共享组件、无障碍与性能测量。本轮**未实施** B2–B6，未改代码/依赖/资源/测试。
- 路线图：`.refactor/ROADMAP-3.0.md` 的 B 阶段已补为 B1–B6，B1 已勾选完成，B2–B6 未开始；C 未开始。
- 验证：`python3 tools/verify_docs.py` PASS（含新规则：Markdown 链接只用仓库相对路径）；`python3 -m unittest discover -s tools -p 'test_*.py'` 4 tests OK；`git diff --check` exit 0。本轮**未运行 Gradle / 单测 / 模拟器**；报告中的测试数字是源码计数 + 本机已有缓存（不是本轮重跑），运行时判断均标注未验证。
- 本轮到此停止：B1 完成；等待用户对 B2 方案与后续步骤的指示，不自动进入 B2–B6。

## 3.0 设计地基 — B2 试点：Compose Preview Screenshot Testing（试点完成，扩展待做）

- 2026-12-26：按用户指示执行 **B2 试点**（建立官方 Compose Preview Screenshot Testing 的静态视觉基线）；**未开始 B3**，未升级 material3 / Compose BOM / Compose（仍 1.4.0 / 2026.09.00）。提交 `d0e4b11 test: add Compose screenshot testing pilot`（构建配置 + preview + 2 张 reference PNG + `.refactor/design-system-audit.md` §13 与 ROADMAP B2 状态）；随后单独的 `chore: update refactor state` 提交本文件。
- 前置：开工确认 HEAD `1252e67`、工作区干净；按要求先在本文件写入“长期约定 — 真机测试”（真机由用户方便时主动提供，未提供不阻塞、不视为失败；未明确报告通过前 `release-verification.txt` 的 Manual pass 保持 pending）。
- 构建配置：`gradle.properties:11-13` 启用 `android.experimental.enableScreenshotTest=true` / `android.experimental.testSuiteSupport=true`；`gradle/libs.versions.toml:20` `screenshotValidation = "0.0.1-alpha18"`、`:59` 新增 `screenshot-validation-api`；`app/build.gradle.kts:115-125` 增加 `testOptions.screenshotTests.create("screenshotTest")`（engine `0.0.1-alpha18`，`targetVariants.add("debug")`，依赖 ui-tooling + screenshot-validation-api）。未加 Gradle 插件 id / 第三方截图库，未改 CI。
- 预览：新增 `app/src/screenshotTest/kotlin/com/cov/justdiary/ui/screenshot/DesignSystemSmokePreview.kt`（113 行）；2 个 `@PreviewTest`：`DesignSystemSmokeLightPreview` / `DesignSystemSmokeDarkPreview`，统一 `widthDp=360, heightDp=640, locale="en-rUS", fontScale=1f, dynamicColor=false, showBackground=true`，`uiMode` NO/YES；真实 `JustDiaryTheme` + `PageHeader`/`CountBadge`/`DiaryCard`/`SectionTitle`/`EmptyState`/Button；无 ViewModel/DB/网络/权限；未改生产 composable。
- 实际任务与结果（`JAVA_HOME='/Applications/Android Studio.app/Contents/jbr/Contents/Home'`）：
  - `./gradlew tasks --all --console=plain` → 找到 `:app:updateDebugScreenshotTestDefaultTestSuite` / `:app:testDebugScreenshotTestDefaultTestSuite`（BUILD SUCCESSFUL in 6s）。
  - `./gradlew :app:updateDebugScreenshotTestDefaultTestSuite --console=plain` → **BUILD SUCCESSFUL in 6m 9s**（32 tasks: 30 executed, 2 from cache）；生成 2 张 reference PNG（990×1760 RGBA）。
  - `./gradlew :app:testDebugScreenshotTestDefaultTestSuite --console=plain` → **BUILD SUCCESSFUL in 4s**（32 tasks: 1 executed, 31 up-to-date）；XML 2 tests / 0 failures / 0 errors / 0 skipped。
  - 同 validate 任务追加 `--rerun-tasks` → **BUILD SUCCESSFUL in 10s**（32 tasks: 32 executed）；2 tests 全过；reference PNG SHA-256 与运行前一致（light `8eb8f3…`、dark `8cb026…`）。
  - `./gradlew :app:assembleDebug :app:testDebugUnitTest --console=plain` → **BUILD SUCCESSFUL in 45s**；**88 suites / 762 tests / 0 failures / 0 errors / 0 skipped**（XML 汇总）。
  - `./gradlew :app:dependencies --configuration debugRuntimeClasspath` → material3 **1.4.0**、compose-bom **2026.09.00**（未变）。
- Reference PNG（入库）：`app/src/screenshotTestDefaultDebug/reference/com/cov/justdiary/ui/screenshot/DesignSystemSmokePreviewKt/DesignSystemSmokeLightPreview_design_system_smoke_light_a1028d05_0.png`（116,506 B，sha256 `8eb8f3127b5597cd72f14a67d29fdf7a22c7b5e6057cae41e72355adbd90ec28`）与 `.../DesignSystemSmokeDarkPreview_design_system_smoke_dark_92470e5d_0.png`（116,995 B，sha256 `8cb026c1a115906491be12b50f49ef0cebf3db93ae4279d013147fb87c7ffdd1`）。
- 观察到的 warning（未阻断）：AGP experimental flag warning；update/validate 时 `DesignSystemSmokeDarkPreview` 的 layoutlib `NoSuchFieldException: mCallbacksByType` 警告（连续三次均出现但不影响通过/稳定性）；既有编译 warning 未变，无新增 error。
- 状态：**B2 试点完成，扩展待做**（未标 B2 全部完成）：未扩到 6–10 个 preview、未覆盖 fontScale/宽度矩阵/更多屏，**CI 未改**（`.github/workflows/**` 无 diff）；高对比/reduce motion/真机等留 B6。B3 未开始。详见 `.refactor/design-system-audit.md` §13 与 `.refactor/ROADMAP-3.0.md` B2。
- 本轮未改生产业务代码/资源/测试断言；改动文件：`gradle.properties`、`gradle/libs.versions.toml`、`app/build.gradle.kts`、新增 preview 源集与 2 张 ref PNG、`.refactor/design-system-audit.md`、`.refactor/ROADMAP-3.0.md`、`.refactor/STATE.md`。
- 验证：`python3 tools/verify_docs.py` PASS；`git diff --check` exit 0；工作区在提交后干净。CI 未动。

## 3.0 设计地基 — B2 扩展：静态截图基线（静态基线完成，CI 接入暂缓）

- 2026-12-26：按用户指示执行 **B2 扩展**；开工确认 HEAD `3dac531`、工作区干净；**未开始 B3**，未升级 material3（1.4.0）/ Compose BOM（2026.09.00）/ Compose，未改 CI。提交 `781c597 test: expand Compose screenshot baseline`（新增 `B2ExpandedPreviews.kt` + 10 张 reference PNG + `.refactor/design-system-audit.md` §14 与 ROADMAP B2 状态）；随后单独 `chore: update refactor state` 提交本文件。
- 新增预览：`app/src/screenshotTest/kotlin/com/cov/justdiary/ui/screenshot/B2ExpandedPreviews.kt`（454 行），10 个 `@PreviewTest`，全部 `dynamicColor=false`、`locale="en-rUS"`、固定 width/height/fontScale、`LocalAdaptiveLayout = AdaptiveLayout(width,height)`；无 ViewModel/DB/网络/权限/Activity：
  - DiaryRead light/dark（真实 `DiaryReadScreen`，2 个 ReadBlock：title/heading/body/quote/list/todo；360×800）。
  - DiaryFormatBar light/dark（真实 `DiaryFormatBar`，Body + bold/italic + isList；412×160）。
  - HomeDayPanel light/dark + fontScale=1.5（真实 `DayPanel`，2 个 EditBlock 长文本 + quote + list；360×720；长文本/大字号）。
  - SearchScreen light/dark + 840×420 宽屏（真实 `SearchScreen`，SearchUiState 2 结果 + 2 filter，ThisMonth；`splitsMasterDetail` 分栏生效）。
  - 原有 `DesignSystemSmokePreview` 2 张不变；合计 **12 张 reference PNG**（7 light / 5 dark），4 类真实界面区块 + 共享组件 smoke。
- 任务与验证（`JAVA_HOME='/Applications/Android Studio.app/Contents/jbr/Contents/Home'`）：
  - `./gradlew :app:updateDebugScreenshotTestDefaultTestSuite --console=plain` → **BUILD SUCCESSFUL in 8s**（32 tasks: 2 executed, 30 up-to-date）；12 张（10 新 + 2 旧）。
  - `./gradlew :app:testDebugScreenshotTestDefaultTestSuite --console=plain` → **BUILD SUCCESSFUL in 6s**（1 executed, 31 up-to-date）；12 tests / 0 fail / 0 error / 0 skip。
  - 同 validate 追加 `--rerun-tasks` → **BUILD SUCCESSFUL in 13s**（32 executed）；12 tests 全过；全部 reference SHA-256 与运行前一致（含原有 2 张）。
  - `./gradlew :app:assembleDebug :app:testDebugUnitTest --console=plain` → BUILD SUCCESSFUL（843ms，49 tasks up-to-date）；再追加 `--rerun-tasks` → **BUILD SUCCESSFUL in 30s**（49 executed）；**88 suites / 762 tests / 0 failures / 0 errors / 0 skipped**。
  - `:app:dependencies --configuration debugRuntimeClasspath` → material3 **1.4.0**、compose-bom **2026.09.00**（未变）；`gradle.properties` / `libs.versions.toml` / `app/build.gradle.kts` / `.github/**` 无 diff。
  - warnings：AGP experimental flag + layoutlib `NoSuchFieldException: mCallbacksByType`（本次在 `DiaryReadLightPreview`，每次运行 1 次，未阻断）；无新增 error。
- 预览观察（只记录，未修）：未发现可确认的新 UI 缺陷；360dp 搜索时间筛选行右缘 chip 半截是 `horizontalScroll` 预期，840dp 全见；1.5× 长文无横向裁切、底部继续滚动；阅读页长标题正常换行；格式栏 412dp 9 个按钮全见。静态 Layoutlib 不能替代真机/对比度测量。
- 状态：**B2 静态基线完成，CI 接入暂缓**（本轮未改 CI；未标 B2 全部完成）；B3 未开始。原始细节见 `.refactor/design-system-audit.md` §14；ROADMAP B2 已按该状态更新。
- 本轮只改 screenshotTest 源集、reference PNG 与 `.refactor/` 文档；未改生产业务代码/资源/测试断言。验证：`python3 tools/verify_docs.py` PASS；`git diff --check` exit 0；提交后工作区干净。

## 3.0 设计地基 — B3：Material3 1.5.0 升级（已完成）

- 2026-12-26：按用户指示执行 **B3**；开工确认 HEAD `01db4c6`（`test: add material3 upgrade regression previews`），当时未提交改动只有 `gradle/libs.versions.toml` 的 1.5.0 版本行与 B3 差异材料。仅改 `gradle/libs.versions.toml:9` 一行 `material3 = "1.4.0"` → `"1.5.0"`；BOM `2026.09.00`、Compose 1.12.1、Kotlin 2.4.20、AGP 9.5.3、compileSdk 37 未变；未改生产业务代码/资源/测试断言/CI；未引入 `MotionScheme`/`MaterialExpressiveTheme`，未补 Typography Emphasized。`debugRuntimeClasspath` 解析到 `material3:1.5.0`、BOM `2026.09.00`。
- 升级前预防性预览（`01db4c6`）：新增 `Material3UpgradePreviews.kt` 的 6 个 `@PreviewTest`（NavigationBar、DatePicker、DateRangeSheet/ModalBottomSheet、ReminderTimeDialog/TimePicker、PassphraseDialog/OutlinedTextField、Chips），在 1.4.0 上生成并验证 18 张 reference。无法可靠静态验证的高对比 NavigationBar 与 SettingsRows ripple 已在差异报告 §5 记录原因。
- 初次 1.5.0 validate：18 tests / 2 failed（16 passed）：
  - `UpgradeReminderTimeDialogPreview` 1.68%：仅 TimePicker 时间行的冒号与 AM/PM 选择器；1.5.0 的 AM/PM 变成两个独立胶囊按钮。
  - `UpgradePassphraseDialogPreview` 7.91%：AlertDialog 高度 1188→1155（−33 px）、顶部内容下移 16 px、动作行上移 17 px、动作区间距收紧；无裁切/重叠。
  - **人工审查（2026-12-26）接受这两个差异**，原因均为 Material3 1.5.0 默认样式变化；其余 16 张必须不变。差异报告与 1.4/1.5/ diff 图见 `.refactor/b3-upgrade-diff-report.md`、`.refactor/b3-upgrade-diff/`。
- 接受后实际执行：
  - `:app:updateDebugScreenshotTestDefaultTestSuite` → **BUILD SUCCESSFUL in 8s**；18 张中仅上述 2 张 SHA-256 变化（reminder `c07f8192…`→`b97acc4e…`；passphrase `4e9a4ce6…`→`95db0676…`），**其余 16 张与 1.4.0 完全一致**。
  - `:app:testDebugScreenshotTestDefaultTestSuite` → **BUILD SUCCESSFUL in 7s**，18 tests / 0 failures / 0 errors / 0 skipped；`--rerun-tasks` → **BUILD SUCCESSFUL in 14s**，18 tests 全过；18 张 reference SHA 与 update 后一致。
  - `:app:assembleDebug :app:testDebugUnitTest --console=plain` → 直接运行 737ms（49 up-to-date）；`--rerun-tasks` → **BUILD SUCCESSFUL in 28s**，49 executed，**88 suites / 762 tests / 0 failures / 0 errors / 0 skipped**（升级后首次完整构建 47s，结果相同）。
- 编译 warning：新增 **2 条 `rememberModalBottomSheetState` deprecation**（`DateRangeSheet.kt:65`、`ShareSheet.kt:89`：Use `rememberBottomSheetState` with Hidden initial value）；**未修/未迁移，列为 B4 或 B5 的后续项**。既有 `EditorScreen.kt:655` when 警告与 6 条测试 `createComposeRule` 警告仍在；总 9 条 warning，无 error；无需 import/@OptIn 修复。
- 提交：`01db4c6`（预防性预览）、`83e6f39 build: upgrade Compose Material3 to 1.5.0`（版本行 + 2 张更新 reference + 差异报告/差异图）、`440089d docs: record Material3 1.5 upgrade result`（audit §15、ROADMAP B2/B3 状态）、随后本 `chore: update refactor state`。
- 文档：`design-system-audit.md` §15 记录 B3 结果与警告；`ROADMAP-3.0.md` 的 B2 已勾选（静态基线完成，CI 接入暂缓）、B3 已勾选完成、B4 未开始。
- 状态：**B3 已完成；B4 未开始**。未改 CI（B2 CI 接入暂缓仍成立）。`python3 tools/verify_docs.py` PASS；`git diff --check` exit 0；提交后工作区干净。

## 3.0 设计地基 — B4 第一批：主题 token 基础层（第一批完成，第二批迁移待做）

- 2026-12-26：按用户指示执行 **B4 第一批**（零视觉变化，**不做调用点迁移**）；开工确认 HEAD `e0ab580`、工作区干净。只改 `ui/theme` 的 token 定义 / 主题接线与对应单测，加文档；未改共享组件样式、首页、编辑器、业务屏幕、资源或 CI；未处理 `rememberModalBottomSheetState` 弃用；未引入 `MotionScheme` / `MaterialExpressiveTheme` / `MaterialShapes` / `largeIncreased` 等；**未运行 screenshot update**。
- 生产改动（仅 `ui/theme`）：
  - `DesignTokens.kt`：补 `Radius.small = 8.dp`；新增 `JustDiaryShapes`（4/8/12/16/28，由 Radius 对应值组成）并在 `MaterialTheme(shapes = ...)` 传入；`Spacing` 新增 `xxs=2/xs=4/sm=8/md=12/lg=16/xl=24/xxl=32/xxxl=48`，旧名 `card=12/rowIcon=12/hitTarget=48/page=16` 原值保留；`JustDiaryElevation`（flat 0/raised 1/floating 2/modal 6/draggingShadow 8/draggingTonal 4 + borderWidth 1/borderWidthStrong 1.5）；`JustDiaryMotion`（FastMs 120/DefaultMs 220/SlowMs 350/MorphMs 600/ReducedMorphMs 180）与 `JustDiaryEasing`（Standard/Exit/Morph(0.2,0.75,0.3,1.0)/Linear）。只定义，未替换任何使用点/动画。
  - `JustDiaryColors.kt`（新）：`JustDiaryColors` 10 字段 + `LocalJustDiaryColors`；`imageScrim=scrim`、`onImage=Color.White`（§9.1 唯一固定白例外）、`imageSurface=surface.copy(.82)`、`scrimBusy=scrim.copy(.32)`、`chartFill=primary`、`chartFillTrack=surfaceContainerHighest`、`chartFillMuted=primaryContainer`、`contentBorder=if(increasedContrast) onSurfaceVariant else outlineVariant`、`contentBorderStrong=onSurfaceVariant`、`overlayContentDisabled=onSurface.copy(.38)`；未写新 hex，未改 fallback/dynamic 方案。
  - `Theme.kt`：计算 `increasedContrast` 一次并 `LocalIncreasedContrast` 下发；`CompositionLocalProvider` 新增 `LocalJustDiaryColors`；`MaterialTheme` 显式 `shapes = JustDiaryShapes`。
  - `Type.kt`：给 `justDiaryTypography` 的 15 个 `*Emphasized` 全部套 `scaledRole()`；现有 15 个普通角色未改。
- 单测（**+9 tests / +2 suites；合计 90 suites / 771 tests**）：`DesignTokensTest` +5（shapes↔Radius、Spacing 8 档与旧别名、Elevation、Motion、Easing）；`DynamicTypeMetricsTest` +1（15 个 emphasized 在 fontScale 1/1.3/2/3 的 scaledRole 与封顶）；新 `JustDiaryColorsTest` 2（light/dark 派生与 contrast）；新 `ThemeTokenWiringTest` 1（Robolectric：`JustDiaryTheme` 实际提供 shapes、colors、typography；用 `junit4.v2.createComposeRule` 避免新增旧 API 弃用）。
- 验证：`./gradlew :app:testDebugScreenshotTestDefaultTestSuite --console=plain` → **BUILD SUCCESSFUL in 8s**（2 executed, 30 up-to-date），**18 tests / 0 fail / 0 error / 0 skip**；`--rerun-tasks` → **BUILD SUCCESSFUL in 13s**（32 executed），18 tests 全过；18 张 reference SHA-256 改动前后逐一相同（**无视觉变化**，未 update）。`./gradlew :app:assembleDebug :app:testDebugUnitTest --console=plain` → **BUILD SUCCESSFUL in 17s**（4 executed, 45 up-to-date），**90 suites / 771 tests / 0 failures / 0 errors / 0 skipped**；`--rerun-tasks` → **BUILD SUCCESSFUL in 26s**（49 executed），同样 90/771/0/0/0（原 88/762 全部保留）。全量重编译 31 条既有 warning（含 2 条 `rememberModalBottomSheetState` 等），B4 新改/新增文件 0 warning，无新 error；无需回滚或兼容修改。
- 提交：`d93283d feat(theme): add design token foundation`（token、测试、audit §16、ROADMAP B4 状态）；随后本 `chore: update refactor state`。
- 文档：`design-system-audit.md` §16 记录 B4 第一批结果；ROADMAP 的 **B4 保持未勾选**，注明“**第一批完成，第二批迁移待做**”；B5–B6 未开始。B4 第二批（调用点迁移、共享组件样式）未做；`rememberModalBottomSheetState` 迁移仍未做。
- 验证：`python3 tools/verify_docs.py` PASS；`git diff --check` exit 0；提交后工作区干净。

## 3.0 设计地基 — B4 第二批：共享组件 / Settings / Search 等值采用 token（B4 已完成）

- 2026-12-26：按用户指示执行 **B4 第二批**（B4 完成）；开工确认 HEAD `f4b6000`、工作区干净。仅改 `ui/components`（AnchoredMenu / Components / DateRangeSheet）、SettingsScreen / SettingsRows / SettingsDialogs、SearchScreen 共 **7 个生产文件**，以及对应单测与 `.refactor/` 文档；**未改 HomeScreen / 编辑器 / 其它页面、未改 CI、未处理 `rememberModalBottomSheetState` 弃用、未接入 `MotionScheme` / `MaterialExpressiveTheme`**；**未运行 screenshot update**。
- 等值采用（共 **70 处生产代码 token 引用**，净增：Spacing 55、`MaterialTheme.shapes` 5、`JustDiaryElevation` 7、`LocalJustDiaryColors` 3）：
  - 形状 5：DiaryCard→`MaterialTheme.shapes.large`、BusyOverlay→`extraLarge`、DateRangeSheet 的 OutlinedCard→`medium`、SearchScreen 的 OutlinedTextField→`medium`、AnchoredMenu 的 Surface→`extraSmall`；`CircleShape` / 7dp skeleton clip 等自绘形状保持。
  - 间距 55：`Spacing.sm/md/lg/xl/xs/xxs` 等值替换 layout padding / `PaddingValues` / `spacedBy` / `PageHeader.verticalPadding`；SettingsRows 图标↔文字 12dp 用旧名 `rowIcon`；3 处 48dp 最小触控高度用旧名 `hitTarget`。6/10/14/20/36dp 等半档/局部值、Search 宽度、`rowMinHeight` 与 `MenuDefaults` 几何未动。
  - 高度 / 边界 7：DiaryCard borderWidth→`borderWidth`/`borderWidthStrong`；AssistPill `borderWidth=1.dp`→`borderWidth`、`elevation=1.dp`→`raised`；BusyOverlay `shadowElevation=6.dp`→`modal`；AnchoredMenu shadow/tonal 2dp→`floating` ×2。`MenuDefaults` 未改，`CornerRadius`/`Elevation` 保留并由等值单测锁定。
  - 颜色 3：DiaryCard 边框颜色 if/else→`contentBorder` / `contentBorderStrong`（宽度同步）；BusyOverlay `scrim.copy(alpha=.32f)`→`scrimBusy`。
  - 跳过：`chartFillMuted`（现有 `primary.copy(alpha=.55f)` 与 token `primaryContainer` 不等值，会改颜色）；imageScrim/onImage/imageSurface/chartFill/chartFillTrack/overlayContentDisabled（本范围无等值调用点）；`outlineVariant` 细线/边框 4 处（contentBorder 高对比下会变 `onSurfaceVariant`，非全状态等值）。
  - 未用 token：`JustDiaryShapes.small`、`Spacing.xxl`、`Spacing.xxxl`、`JustDiaryElevation.flat`、`draggingShadow`、`draggingTonal`、全部 `JustDiaryMotion` / `JustDiaryEasing`（范围内无显式等值动画）；`MotionScheme` 等未引入。
- 测试支撑：既有单测直接渲染 DiaryCard/SearchScreen 时不一定包 `JustDiaryTheme`，首次单测有 **14 个 `LocalJustDiaryColors is not provided` 失败**。给 `LocalJustDiaryColors` 补与 `MaterialTheme` 默认 light scheme 一致的默认派生 fallback（生产仍由 `JustDiaryTheme` 提供当前 colorScheme + contrast），并加回归断言；不是在替换处写死颜色。最终 **90 suites / 773 tests / 0 failures / 0 errors / 0 skipped**（以 90/771 为基础 +2 等值/回退单测）。
- 验证：`./gradlew :app:testDebugScreenshotTestDefaultTestSuite --console=plain` → **BUILD SUCCESSFUL in 8s**（3 executed, 29 up-to-date），**18 tests / 0 fail / 0 error / 0 skip**；`--rerun-tasks` → **BUILD SUCCESSFUL in 12s**（32 executed），18 tests 全过；18 张 reference SHA-256 与改动前一致（**零视觉变化**，未 update）。`./gradlew :app:assembleDebug :app:testDebugUnitTest --console=plain` → **BUILD SUCCESSFUL in 15s**；`--rerun-tasks` → **BUILD SUCCESSFUL in 25s**（49 executed），**90 suites / 773 tests / 0 / 0 / 0**。31 条既有 warning（含 2 条 `rememberModalBottomSheetState`），无新增 error；`DateRangeSheet` 既有 warning 从 :65 移到 :64（删 import），未修。
- 提交：`0da4e10 refactor(theme): adopt design tokens in shared and pilot controls`（代码 + 等值单测 + audit §17 + ROADMAP B4 完成）；随后本 `chore: update refactor state`。
- 状态：**B4 已完成**（token 层已建立，共享组件与 Settings/Search 已试点）；**未迁移的其它调用点交给 B5，B5 未开始**；`MotionScheme`/`MaterialExpressiveTheme` 与 `rememberModalBottomSheetState` 迁移未做。`python3 tools/verify_docs.py` PASS；`git diff --check` exit 0；提交后工作区干净。

## 3.0 设计地基 — B5 第一批：D2 共享组件归位（进行中，B5 未勾选）

- 2026-12-26：按用户指示执行 **B5 第一批（D2）**；开工确认 HEAD `4140a27`、工作区干净。只做 D2 组件归位；**未做 D1、D3–D8**（转入 3.0 设计实施阶段评估）、未做动效 / reduce-motion、未处理 `rememberModalBottomSheetState` 弃用、未运行 screenshot update；未改逻辑、样式、文案或注释语义。
- 迁移（`ui/diary` → `ui/components`；`git` 识别 5 个 rename）：
  - `DiaryImageCard.kt` → `ui/components/DiaryImageCard.kt`（private `SingleImageFrame` / `MultiImagePager` / `ImageFrameContent` 随文件）。
  - `LocationCard.kt` → `ui/components/LocationCard.kt`（`LocationCardMetrics` 随文件）。
  - `BlockMarkers.kt` → `ui/components/BlockMarkers.kt`（private `MarkerCheckbox` / `markerTopPadding` 随文件）。
  - `BlockGeometry.kt` → `ui/components/BlockGeometry.kt`（已被 HomeDayPanel 使用，MarkerRow 依赖；阅读 / 编辑 / 首页三面共用）。
  - `ReadLayout.kt` → `ui/components/ReadLayout.kt`：**只迁共享的 `ReadLayout` object**；diary-only `DiarySearch` + `DiaryScroll` 原样拆到新 `ui/diary/DiarySearch.kt`（仍同包，调用方无需改 import）。
  - 从 `DiaryImagePreview.kt` 抽出 `ImagePreviewOrigin` → 新 `ui/components/ImagePreviewOrigin.kt`（共享 DiaryImageCard 的 public 签名需要；数据类与 KDoc 原样）。
- import / 调用点更新（仅 import，无逻辑）：
  - `DiaryReadScreen.kt` +6（BlockGeometry / DiaryImageCard / ImagePreviewOrigin / LocationCard / MarkerRow / ReadLayout）；`EditorScreen.kt` +4（BlockGeometry / ImagePreviewOrigin / LocationCardMetrics / ReadLayout）；`EditorSpans.kt` +2（BlockGeometry / ReadLayout）；`EditorTextArea.kt` +2（BlockGeometry / ImagePreviewOrigin）；`DiaryEditText.kt` +1（ImagePreviewOrigin）；`DiaryImagePreview.kt` +1（ImagePreviewOrigin，同时移出旧 data class）；`HomeDayPanel.kt` 5 条 import 由 `ui.diary` 改 `ui.components`（BlockGeometry / DiaryImageCard / LocationCard / MarkerRow / ReadLayout）。
  - 测试：`ReadLayoutTest.kt` + `ReadLayout`；`EditorMarkerRenderTest.kt` + `BlockGeometry`。搬走文件内删掉已同包的旧 import（DiaryImageCard 的 AppIcons；LocationCard 的 AppIcons / locPrecisionLabel）；新 `DiarySearch.kt` 加 ReadLayout 及所需 model/service/Locale import。
  - 文档链接：`performance-baseline.md` Q2 的 `ReadLayout.kt:285` → `DiarySearch.kt:54`（`findMatches` 留在 diary）；`verify_docs.py` PASS。
- 等价与依赖校验：去掉 `package` / `import` 行后，4 个整文件 move 的代码正文与旧文件逐行相同；`ReadLayout` 共享前缀 / `DiarySearch` 后缀与旧文件逐行相同；`ImagePreviewOrigin` 与旧定义相同。`ui/components` 中 `ui.diary` import/引用 **0**；`ui/home` 中 `ui.diary` import **0**（迁前 HomeDayPanel 5 条）；`ui/diary` → `ui/components` 为允许方向；无循环依赖、无编译/测试失败。`RootScreen` 的 `DiaryPageScreen` 导航 import 未动。
- 验证：
  - `./gradlew :app:assembleDebug :app:testDebugUnitTest --console=plain` → **BUILD SUCCESSFUL in 20s**（9 executed, 40 up-to-date），**90 suites / 773 tests / 0 failures / 0 errors / 0 skipped**；`--rerun-tasks` → **BUILD SUCCESSFUL in 26s**（49 executed），同样 90/773/0/0/0。
  - `./gradlew :app:testDebugScreenshotTestDefaultTestSuite --console=plain` → **BUILD SUCCESSFUL in 7s**（2 executed, 30 up-to-date），**18 tests / 0 fail / 0 error / 0 skip**；`--rerun-tasks` → **BUILD SUCCESSFUL in 13s**（32 executed），18 tests 全过；18 张 reference SHA-256 与改动前逐一一致（零视觉变化，未 update）。
  - 警告：31 条既有 warning，无新 error；`EditorScreen.kt` 既有 when 警告因新增 import 从 :655 移到 :659，`DateRangeSheet.kt` 既有弃用仍 :64；`rememberModalBottomSheetState` 等未修。
- 提交：`c4b947b refactor(ui): move shared cards to components`（迁移 + import + 测试 import + audit §18 + ROADMAP B5 第一批状态 + performance-baseline 链接）；随后本 `chore: update refactor state`。
- 状态：**B5 进行中，第一批完成、B5 仍未勾选**；**D1、D3–D8 本轮不实施，转入 3.0 设计实施阶段评估**；B5 第二批（动效 / reduce-motion）与 B4 未迁移的其它调用点仍待做；B6 未开始。`python3 tools/verify_docs.py` PASS；`git diff --check` exit 0；提交后工作区干净。

## 3.0 设计地基 — B5 第二批：统一 reduce-motion、motion token 与 bottom sheet API（B5 已完成）

- 2026-12-26：按用户指示执行 **B5 第二批**（B5 完成）；开工确认 HEAD `635c043`、工作区干净。只改 reduce-motion 统一、等值 motion token、两处 bottom sheet API 与必要单测 / 文档；未做 D1、D3–D8（延后至 3.0 设计实施阶段评估），未做 B6 / 真机验证，未改任何 UI 数值或布局，未运行 screenshot update。
- 统一入口：新增 `ui/theme/ReduceMotion.kt` 的 `@Composable rememberReduceMotion()`，判据 = `LocalReduceMotion.current || !ValueAnimator.areAnimatorsEnabled()`（与原 HomeScreen 逻辑一致）；`LocalReduceMotion` 的 provider / `isReduceMotionEnabled` 语义未变。原 5 个 `LocalReduceMotion.current` 读取点（HomeScreen / RootScreen / FootprintScreen / DiaryImagePreview ×2）与所有新 reduce 点都改用 helper；生产代码中的 `LocalReduceMotion.current` 只剩 helper 内部。
- 补上的 reduce 分支（正常路径逐项保持，均使用 snap / 直接终值）：
  - RootScreen tab AnimatedContent：正常 180 fadeIn + `FastMs` fadeOut（Standard）；reduce `fadeIn(snap()) togetherWith fadeOut(snap())` 并 `.using(null)`（无 size transform）。
  - RootScreen 日记层：enter 正常 260 slide + `DefaultMs` fade；exit 240；reduce enter `visibilityFadeIn(snap())`、exit `slideOutHorizontally(snap())`（保持原 enter 无 slide / exit 有 slide 的形态）。
  - SearchScreen 摘要行 AnimatedVisibility：正常默认 fadeIn()/fadeOut()；reduce 对应 snap。
  - MonthFlowCanvas 滚动条 alpha：正常 `tween(180, Standard)`；reduce snap；700ms 隐藏等待逻辑未变。
  - HomeScreen 翻年 settle、HomeCalendarLayers 翻周 settle：正常 220→`DefaultMs` / 180 cancel + `Standard`；reduce snap（共用 `dragPagerSettleSpec`）。
  - MonthFlow 外部跳月：正常 300 + `Standard`；reduce snap（`monthFlowJumpSpec`）。
  - MonthFlowPhysics 松手惯性：正常 spring（1.14 / 130 / 0.5）+ 初速；reduce snap（`monthFlowFlingSpec`），目标仍是同一 `projectedTarget`，仍走同一 `animateOffset → onSettle → animJob` 清理路径；仅 reduce 时 `initialVelocity=0`，无额外状态机，最终 offset 与 dominant index 一致。
  - DiaryReadScreen 命中定位：正常 `animateScrollToItem(index, -viewport/3)`；reduce `scrollToItem(index, -viewport/3)`。
  - 既有 reduce 点（Home morph 180、Footprint 0ms、DiaryImagePreview snap）走同一 helper；Home morph 的 600ms + iOS cubic 由 `MorphMs` / `Morph` 表示（值不变），180 reduce 分支用 `ReducedMorphMs` + `Linear`，-slow-morph 3000 仍用 DebugFlags + `Linear`；其它 180ms 未误用 `ReducedMorphMs`，保留字面量 / 本地常量。300 / 200 / 260 / 240 无同值 token，保留。
- motion token：生产代码 `JustDiaryMotion` 9 处（5 个 token 全用到）、`JustDiaryEasing` 21 处（Standard 16 / Exit 2 / Linear 2 / Morph 1，4 个全用到）；新增 `ui/home/HomeMotion.kt` 集中 5 个规格选择器便于纯断言。FootprintScreen 的 220 / 350 也改成 DefaultMs / SlowMs + Standard。
- bottom sheet API：DateRangeSheet / ShareSheet 两处由 `rememberModalBottomSheetState(skipPartiallyExpanded = true)` 改为 `rememberBottomSheetState(initialValue=SheetValue.Hidden, enabledValues=setOf(Hidden, Expanded))`。1.5.0 中 skipPartiallyExpanded 由 enabledValues 推导；无 PartiallyExpanded 时 partial anchor 不存在，初始 Hidden / 默认 confirmValueChange 不变；新 deterministic flag 只影响 partial 锚点，故等价。`rememberModalBottomSheetState` 全仓归零，两条弃用 warning 消失（31→29 条既有 warning，无新增）。
- 单测 **+3 suites / +8 tests → 93 suites / 781 tests**：新 `ReduceMotionTest`（1，真值表）、`HomeMotionTest`（4，morph 三分支 / settle / jump+scrollbar / fling）、`BottomSheetStateMigrationTest`（1，Robolectric：初始 Hidden、无 partial、partialExpand 抛错）；`ThemeTokenWiringTest` +2（local reduce 覆盖、local=false 跟随 animator availability）。全部是纯函数 / AnimationSpec 类型参数 / Robolectric 组合断言，不依赖真实时间或帧率。
- 验证：`./gradlew :app:assembleDebug :app:testDebugUnitTest --console=plain` → **BUILD SUCCESSFUL in 17s**（4 executed, 45 up-to-date），**93 / 781 / 0 / 0 / 0**；`--rerun-tasks` → **BUILD SUCCESSFUL in 29s**（49 executed），同样 93/781/0/0/0。截图 validate → **BUILD SUCCESSFUL in 7s**（2 executed），18 tests 全过；`--rerun-tasks` → **15s**（32 executed），18 tests 全过；18 张 reference SHA-256 与改动前一致（零视觉变化，未 update）。warning 31→29（两条 bottom-sheet 弃用消失），无新 error。
- 未覆盖：直接跟手手势（PredictiveBack / 拖拽本身）；Material 3 自带组件默认动效（NavigationBar/FilterChip/Switch/AlertDialog/ModalBottomSheet/Snackbar/ProgressIndicator/ripple 等）；`DiaryEditText` 的 Android ValueAnimator 越界回弹仍直接读 `areAnimatorsEnabled()`；MonthFlowCanvas 700ms 隐藏等待保留。**D1、D3–D8 延后至 3.0 设计实施阶段评估**。
- 提交：`d3ef250 refactor(motion): unify reduce-motion handling`（同一提交也包含 motion token 采用、bottom-sheet API 迁移、新测试、audit §19、ROADMAP B5 完成）；随后本 `chore: update refactor state`。
- 状态：**B5 已完成；B6 未开始**。`python3 tools/verify_docs.py` PASS；`git diff --check` exit 0；提交后工作区干净。

## 3.0 设计地基 — B6 第一批：无障碍语义与触控目标修复（B6 进行中，第一批完成）

- 2026-12-27：按用户指示执行 **B6 第一批**；开工确认 HEAD `566fa53`、工作区干净。只做无障碍语义与触控目标（优先高影响、小改动）；不做视觉改版、不做大字号/高对比全量、不做性能测量。**B6 仍未勾选**（第二批大字号/高对比、第三批性能测量待做）。
- **触控目标**：阅读页待办 `TodoRow` 的 `MarkerRow` modifier 在 `toggleable` 前加 `heightIn(min = Spacing.hitTarget)`（48dp；文字样式 / 对齐不变；`MarkerRow` 的 HomeDayPanel 只读调用点不改）。`BlockStyleMenuButton` 46→48dp 宽（`FormatBarMetrics.MenuWidth`，`TotalWidth` 384→386dp ≤ 412dp）。**未修并记录**：`FormatButton` 40×48（8 个×48 会到 450dp > 412dp）；月历日格最小行高 44dp（改 cellH / morph / 流度量）；单图卡最小高 40dp（改 ReadLayout / 图片高度契约）。测试：待办整行未裁剪高度 ≥48dp；9 个格式控件高 ≥48dp、样式菜单宽 ≥48dp、TotalWidth≤412dp。
- **语义**：`PageHeader` 标题、`SectionTitle`、阅读页 Hero 合并节点加 `heading()`（副标题不 heading）。`AnchoredMenu` 新增可选 `paneTitle`（EditorScreen 两处传 `editor_tool_style` / `card_actions`）与遮罩 `onClickLabel = a11y_close`；不改焦点 / 不新增焦点约束（焦点约束记录为后续）。`InputPill` 加 `onClick(label = a11y_remove_item(text), action=null)`（原 clickable 仍执行 onRemove）。`DateRangeSheet` 的 `RangeDayField` 卡片 contentDescription = `a11y_date_field(label, 当前日期或 search_time_pick)` + `onClick(label=search_time_pick, action=null)`，内部 Row `clearAndSetSemantics {}` 防重复朗读；`RangeDayField` 改 internal 供测试。`BusyOverlay` 文本节点加 polite liveRegion；搜索 `CountBadge` 计数节点 `mergeDescendants + polite liveRegion`（两处 PageHeader 共用）；**M3 1.5.0 SnackbarHost 已自带 liveRegion = Polite（SnackbarHost.kt:366），未重复添加**。`SettingsRows.ValueRow` 的 action contentDescription 由写死中文逗号改为 `settings_value_action_description` 资源（`, ` / `，` 随 locale）；新增 `a11y_remove_item`、`a11y_date_field`、`settings_value_action_description` 三个字符串 × `values` / `values-zh-rCN`。测试：PageHeader/SectionTitle/Hero heading、AnchoredMenu paneTitle + 遮罩 onClickLabel、InputPill remove label、date field 描述与 pick label、BusyOverlay / 搜索计数 liveRegion、ValueRow 中英文逗号。
- **测试**：**+4 suites / +9 tests → 97 suites / 790 tests / 0 failures / 0 errors / 0 skipped**；新 `ComponentsA11yTest`（2）、`AnchoredMenuA11yTest`（1）、`DateRangeFieldA11yTest`（2）、`SettingsRowsA11yTest`（2）；`PageHeaderTest` +1、`DiaryFormatBarTest` +1，`DiaryReadScreenTest` / `SearchScreenTest` 在既有用例中追加断言。新测试用 `junit4.v2.createComposeRule`，无新增弃用 warning。
- **测试夹具（非业务）**：首次全量跑在 00:10 左右遇到既有 `DiaryPageStateTest` 14 个 NPE（`seedToday` 的 `now - 1h` 跨 00:00 落到前一天，`getDiaryByDay(todayKey())` 为 null）；已在干净基线 `566fa53` 临时 worktree 复现同样 14 failed，确认与 B6 业务改动无关；`seedToday` 改用今日正午 `todayNoonMillis()` 后全过。只改测试夹具。
- **截图（触控目标预期变化，已审查接受）**：初次 validate 18 tests / 4 failed（正好 `DiaryRead` light/dark + `DiaryFormatBar` light/dark；其余 14 张 SHA-256 不变）；`DiaryRead` 1.92%（bbox y 2018–2199 / x 44–945）、`DiaryFormatBar` 1.40%/1.44%（bbox x 73–1049 / y 165–274），无文字裁切 / 重叠。保存 before/after/diff 与 SHA 到 `.refactor/b6-batch1-diff/`，报告 `.refactor/b6-batch1-touch-target-diff-report.md`。update 后仅 4 张 reference 变化（新哈希：DiaryReadLight `492d0903…`、DiaryReadDark `459926d8…`、DiaryFormatBarLight `3a18e8ea…`、DiaryFormatBarDark `732b4132…`），validate 6s / rerun 12s 全过；最终 rerun validate 13s 18 张 SHA 一致。
- **验证**：`./gradlew :app:assembleDebug :app:testDebugUnitTest --rerun-tasks --console=plain` → **BUILD SUCCESSFUL in 24s**（49 executed）；**97 suites / 790 tests / 0 failures / 0 errors / 0 skipped**；`./gradlew :app:testDebugScreenshotTestDefaultTestSuite --rerun-tasks --console=plain` → **BUILD SUCCESSFUL in 13s**（32 executed），**18 / 0 / 0 / 0**，18 张 reference SHA 与接受清单一致。warning 共 **29** 条（与 B5 完成时相同，无新增）；`python3 tools/verify_docs.py` PASS；`git diff --check` exit 0。
- **未做 / 延后**：FormatButton 宽、月历 44dp、单图卡 40dp；AnchoredMenu 焦点约束；长按多选 / 图片缩放读屏动作；年历 Canvas 标题 / 生肖 / 星期栏独立语义；TalkBack 真机、对比度 / 大字号渲染（B6 第二批）；性能测量 / 最终验收（B6 第三批）。
- 提交：`d5045d6 fix(a11y): improve touch targets and semantics`（代码、资源、测试、4 张 reference、audit §20、ROADMAP B6 进度、差异报告与 12 张 before/after/diff）；随后本 `chore: update refactor state`。
- 状态：**B6 第一批完成；B6 仍未勾选；B6 第二/三批与 C 未开始**。`python3 tools/verify_docs.py` PASS；`git diff --check` exit 0；提交后工作区干净。

## 3.0 设计地基 — B6 第二批：大字号与高对比（B6 进行中，第二批完成）

- 2026-12-27：按用户指示执行 **B6 第二批**；开工确认 HEAD `092b5ce`、工作区干净。只做无障碍相关的大字号 / 高对比改进与证据预览；不做视觉改版、不做性能测量。**B6 仍未勾选**；第三批（性能测量、最终验收）待做。
- **截图防线（18 → 27）**：新增 9 张 preview（7 张 fontScale=2.0：`diary_read_font_scale_2`、`home_day_panel_font_scale_2`、`footprint_font_scale_2`、`date_range_sheet_font_scale_2`、`home_top_bar_font_scale_2`、`diary_top_bar_font_scale_2`、`compact_month_title_font_scale_2`；2 张高对比：`search_screen_high_contrast`、`footprint_high_contrast`）；**原有 18 张 reference 零字节变化**；新增 9 张均经 before / after / diff 审查（报告 `.refactor/b6-batch2-accessibility-diff-report.md`，证据 `.refactor/b6-batch2-diff/`）。`PreviewFrame` 支持 `highContrast`：`LocalIncreasedContrast=true` + `JustDiaryColors.from(colorScheme,true)`。
- **大字号修复**：`FootprintCardHeightFor(units,fontScale)` + `FOOTPRINT_LARGE_TEXT_SCALE=1.5f`：普通 140/292dp，≥1.5× 380/540dp；大字号 `Overview` 五列→两列、`Streak` 并排→上下、`Monthly` 半速 `calendarSp(11dp)` 数字月轴且隐藏逐柱值。初始 2.0× 暴露 `86,42(` 硬裁 / `Curre/Longe` / `Highest` 丢行 / `1013` 连读；修复后 2000dp 完整预览无裁切重叠。`DateRangeSheet` chip 行改 `FlowRow`、≥1.5× 日期改上下排列（原 `This year` 消失、日期折行）。`CalendarLayout.compactMonthTitleHeight`：≤1× 34dp、≥1.5× 57dp（32dp×1.40=44.8dp + 12dp）；仅分栏 `titleH` 用它。`EditorScreen` 11sp 角标改 `DynamicTypeMetrics.effectiveSp(11.dp,fontScale)`（2.0× 19.25px 而非 22px）；`rememberGalleryStyle` 放宽 internal 供测。`HomeTopBar` / `DiaryTopBar` 2.0× 预览完整、无需改。**延后**：`CalendarDayGrid` 日号 / 固定行高（日历几何）、`CalendarWeekdayHeader` 常量、新发现的既有正常字号 Footprint 五列大数值硬裁（大字号已用两列；高对比预览以 8,420 避开）。
- **高对比修复**：新增 `DiaryContrast.kt`：`DiaryHorizontalDivider` / `DiaryVerticalDivider`（普通 1dp `outlineVariant`、高对比 1.5dp `contentBorder`），替换 7 处分隔线 + split 竖线；`LocationCard` 高对比 1.5dp strong；`DayBlockCard` / `FootprintCardSlot` 仅高对比加 1.5dp 描边；`DateRangeSheet` OutlinedCard 高对比强描边；`diaryOutlinedTextFieldColors()` 普通=默认、高对比加深 focused/unfocused/disabled 边框（error 保留），应用到 6 个 `OutlinedTextField`；`AssistPill` 高对比 1.5dp contentBorder；`EditorScreen` Canvas 地点卡边框跟随。文字 / 容器 / 图表填充等未改。高对比预览：Search diff 2.39%（仅边界）、Footprint diff 2.99%（边界 + 示例 totalChars 86,420→8,420，勿当纯边界 diff）；普通 18 张和所有非高对比新预览未变。
- **测试**：**+2 suites / +4 tests → 99 suites / 794 tests / 0-0-0**（起点 97/790）。新 `DiaryContrastTest`（1）、`GalleryIndicatorFontScaleTest`（1）；`FootprintScreenTest` +1、`CalendarLayoutTest` +1。全部不依赖真实时间 / 帧率。
- **验证**：`./gradlew :app:assembleDebug :app:testDebugUnitTest --rerun-tasks --console=plain` → **BUILD SUCCESSFUL in 25s**（49 executed）；**99 / 794 / 0 / 0 / 0**。截图 validate `--rerun-tasks` → **BUILD SUCCESSFUL in 15s**（32 executed）；**27 tests / 0-0-0**；27 张 SHA 与接受后清单一致（原 18 不变 + 新 9）。warning **29**（与 B5 相同）；`verify_docs.py` PASS；`git diff --check` exit 0。
- **未做 / 延后**：见 audit §21 与报告 §4（CalendarDayGrid 日号 / 固定行高、既有正常字号 Footprint 五列大数值硬裁、CalendarWeekdayHeader 常量、Dialog/Snackbar 等 M3 组件大字号/高对比、TalkBack/对比度实测；B6 第三批性能测量与最终验收）。
- 提交：`08ef4b7 fix(a11y): improve large-text and high-contrast support`（代码、9 张新 preview、测试、audit §21、ROADMAP B6 进度、差异报告与 before/after/diff 证据）；随后本 `chore: update refactor state`。
- 状态：**B6 第一、二批完成；B6 仍未勾选；B6 第三批与 C 未开始**。`python3 tools/verify_docs.py` PASS；`git diff --check` exit 0；提交后工作区干净。


## 3.0 设计地基 — B6 第三批：性能复测与 B 阶段最终验收（B6 完成；B 阶段完成）

- 2026-12-27：按用户指示执行 **B6 第三批**；开工确认 HEAD `59e4859`、工作区干净。只做最终回归、性能复测与验收文档；**不改业务代码 / 测试 / 资源 / reference，不进入 C，不做性能优化**。**B6 已勾选，B 阶段完成；C 未开始。**报告 `.refactor/b-stage-final-report.md`，数据 `.refactor/b6-third-perf-evidence.json`，audit §22，performance-baseline §12。
- **最终回归**：`:app:assembleDebug :app:testDebugUnitTest --rerun-tasks --console=plain` → **99 suites / 794 tests / 0-0-0**（28s，49 executed）；截图 validate `--rerun-tasks` → **27 tests / 0-0-0**（15s，32 executed），27 张 reference 全 match；**29 条既有 warning**；`verify_docs` PASS、`git diff --check` 0。
- **性能复测（当前 debug 2.0.10/24；同一 Pixel 10 Pro AVD/60Hz/SwiftShader/数据；host load 4.6–8.8；历史基线 2.0.9/23）**：E1 9 轮 W1 = 499.1 / 502.1 / 467.6 / 467.2 / 468.4 / 463.2 / 468.2 / 483.3 / 461.3ms → **中位 468.2ms（461.3–502.1）**，`fromSpannable` **1/键**（9/9 采样；代码只 `EditorTextState.kt:87` 一处）；历史 501.2 → 395.9 的 395.9 未在当前宿主复现，但同机重装 E1 后旧提交 `b7b4927`（2.0.9/23）3 轮中位 **458.8ms**，当前 +2.0%，**无代码回归**。B1 全 SKIP = **44 / 41 / 37ms，中位 41ms / P95 44ms**（历史 377 → post 41），88 跳过、0 新增/覆盖/片段/图，无 rebuild 日志。D2 冷启动 5 次 **1150 / 1255 / 1078 / 1164 / 1041ms，中位 1150ms**（历史 1192）；D0 未复测。morph 5 循环 20/20：中位 fps 月→周 35.7（29.8）/ 周→月 36.2（34.0）/ 月→年 34.9（34.3）/ 年→月 34.0（33.0）。滚动中位 56 帧 / 39.66% jank / p95 61ms（历史 55 / 44.44% / 69ms），run1 1 次 missed vsync（其余 4 次 0）。**未发现显著回归**。
- **HomeScreen 组合期 `weekProgress.value`：确认仍在，未修，交 C**：`HomeScreen.kt:850`（showMonthFlow）/ `:885`（showWeekLayer）/ `:1028`（topBarMode）仍直接读；`Animatable<Float>` 每帧使 HomeScreen 作用域重组。已有 `weekProgressReader`（:597→:966）模式未用于这三处。建议 C：改 `derivedStateOf` / 传 `() -> Float`，用临时重组计数录 5 个完整月↔周循环对比，并同时看 morph-log 与端点交班。
- **延后 / 未做**：D1、D3–D8（交 C）；CalendarDayGrid 大字号日号 / 固定行高；1.0× Footprint Overview 五列既有大数值裁切；Baseline Profile / Macrobenchmark 未做；真机验证 pending（TalkBack / 对比度 / 系统大字号 / dynamic color / reduce motion 等，按长期约定不阻塞）；B2 screenshot CI 接入暂缓；D0 本次未复测；CalendarWeekdayHeader / M3 组件层大字号与高对比等其余 B6 延后项。**B 阶段就绪，可进入 C。**
- 提交：`05f12a2 docs: record B6 performance validation and close design foundation`（最终报告、performance-baseline §12、audit §22、ROADMAP B6 勾选 / B 阶段完成、证据 JSON）；随后本 `chore: update refactor state`。
- 状态：**B1–B6 全部完成，B6 已勾选，B 阶段完成；C 未开始**。`python3 tools/verify_docs.py` PASS；`git diff --check` exit 0；提交后工作区干净。

## 3.0 设计实施 — C1：3.0 设计方向与页面迁移计划（已确认）

- 2026-12-27：按用户指示执行 **C1**；开工确认 HEAD `0f1adfb`、工作区干净（`git log -5` / `git status`）。本轮只新增/更新设计文档：新增 `.refactor/c-design-direction.md`，更新 `.refactor/ROADMAP-3.0.md`（C 阶段拆为 C1–C7，C1 标为“方案待确认”，C 阶段未完成），随后本 `chore: update refactor state`。**未修改业务代码、资源、依赖、测试或 screenshot reference；未运行 screenshot update；未开始 C2。**
- 阅读/核对：`.refactor/STATE.md`、`ROADMAP-3.0.md`、`b-stage-final-report.md`、`design-system-audit.md` §1–§11（及 §13–§22）、README、`docs/app-current-state.md`、`docs/screens/*`；`git log -5` → HEAD `0f1adfb chore: update refactor state`（其下依次为 `05f12a2` B6 最终验收、`59e4859`、`08ef4b7`、`092b5ce`）；`git status --short --branch` → `## main...origin/main [ahead 24]`、无未提交改动；`git diff --stat 59e4859..0f1adfb -- app/src gradle tools` 为空（B6 验收后没有业务代码变更）。
- 文档内容：推荐方向「平静的表达型日记：纸面 90%，表达 10%」；3 支柱（纸面底盘/内容优先、表达有边只在层级/选择/出发、每个人都能安静地读）与 3 不做（不全局高饱和、不全局弹簧、不 M3E 组件大赏/借机重排）；material3 1.5.0 sources 实读采用矩阵（**`MaterialExpressiveTheme` 显式四参**、`MotionScheme.standard/expressive`、15 个 Emphasized 角色、`JustDiaryShapes`、新 Shapes 角色、`MaterialShapes`、`ButtonGroup`、`SplitButtonLayout`、`ToggleButton`、Chip shape morph、Button 按压 morph、`FloatingToolbar`、wavy progress、`LoadingIndicator`、`SegmentedListItem`/`SegmentedButton`、`expressiveLightColorScheme`）；逐项设计决策（动态取色/fallback、暗色、字体层级、形状梯级、间距、600ms + iOS morph、reduce-motion、高对比、大字号、普通字号是否变化）；迁移顺序 **Settings → Search → Home → Footprint → Diary/Editor** 与逐屏要改/不改/验收；Home `weekProgress.value` 三处组合期读取的 `derivedStateOf` 修复 + 重组计数/`morph-log` 测量与门槛；截图 27 → 约 49（建议 +22）、性能门槛与回滚。C1–C7 拆分与状态同步进 ROADMAP：**C1 方案待确认，C2–C7 未开始，C 阶段未完成**。
- API 核对要点（1.5.0 sources，2026-12-27 重新读取；详见文档 §3）：`MaterialExpressiveTheme` 在顶层缺省为 `expressiveLightColorScheme()` + `MotionScheme.expressive()` + `Shapes()` + `Typography()`；放在普通 `MaterialTheme` 内也不会继承，只有另一个 `MaterialExpressiveTheme` 内层才继承，**必须显式传 `colorScheme`/`shapes`/`typography` 且 `motionScheme = MotionScheme.standard()`**，否则会丢 dynamic color、深色、`JustDiaryShapes`、`justDiaryTypography(fontScale)`；显式四参后与 `MaterialTheme` 等价（`LocalUsingExpressiveTheme` 只在 `MaterialTheme.kt` 内使用）；1.5.0 公开五参 `MaterialTheme` 与 `MaterialTheme.motionScheme`；`MaterialShapes` 与 `LoadingIndicator` 是 `@ExperimentalMaterial3ExpressiveApi`，其余列出的组件/shape 重载在 1.5.0 无调用方 opt-in 注解；1.5.0 没有公开通用 `animateShape`，shape morph 只经组件 `*Shapes` 重载；`Shapes` 新角色为 20/32/48dp。
- 验证：`python3 tools/verify_docs.py` PASS；`git diff --check` exit 0；`git status` 干净。**只改文档，未重跑 Gradle 单测 / screenshot validate，沿用 B 阶段最终门禁（99 suites / 794 tests、27/27 screenshot、29 warning）作为起点，不称本轮重测；未改任何 reference。**
- 提交：`7644dcb docs: add 3.0 design direction`（新增 `.refactor/c-design-direction.md`、更新 `.refactor/ROADMAP-3.0.md`）；随后本 `chore: update refactor state`（仅 `.refactor/STATE.md`）。
- 状态：**C1 已确认（2026-12-27）；C 阶段未完成；C2 已开始/完成见下。** 用户确认记录与 C2 执行见下节。

## 3.0 设计实施 — C2：主题入口 + Settings 试点（已完成）

- 2026-12-27：按用户确认的 C1 方案执行 **C2**；开工确认 HEAD `c60af9f`、工作区干净（`git log -3` / `git status`）。范围：显式四参 `MaterialExpressiveTheme`、fallback secondary 角色、PageHeader Emphasized、Settings 4 张真实静态预览与验证；**未开始 C3**（未做 Search chip shape morph、主 CTA 按压 morph、Home `weekProgress.value` 修复）；未改 DB/备份/权限/依赖/资源/CI；未改 Settings 行/开关/对话框/备份导入行为。
- **主题入口**（`b7c036e`）：`JustDiaryTheme` 的 `MaterialTheme` 改为显式四参 `MaterialExpressiveTheme(colorScheme, motionScheme = MotionScheme.standard(), shapes = JustDiaryShapes, typography = justDiaryTypography(fontScale))`；不零参、不省 `colorScheme`；dynamic/fallback/dark 的 `colorScheme` 计算保持。`ThemeTokenWiringTest` 增 3：显式 standard motion、light/dark fallback 经 expressive 入口仍生效、dynamic light/dark 与系统取色结果一致（`ColorScheme` 无 equals，按 `toString` 全角色比较）；既有 shapes/typography/colors 断言保留。
- **fallback 色板**：`FallbackLightScheme` / `FallbackDarkScheme` 只新增覆写 `secondaryContainer` / `onSecondaryContainer` —— light `#DBEAFE` / `#001A41`（复用 `BrandLightPrimaryContainer` / `BrandLightOnPrimaryContainer`），dark `#00458F` / `#D6E3FF`（复用 dark 对应）；对比度 **14.06:1 / 7.25:1**（≥ WCAG AA 4.5:1）；不改 dynamic、不新造 hex、不改 primary 四角色与其它角色。新 `FallbackColorSchemeTest` 4 tests（品牌 tonal 复用、替换基线紫、对比度、其它角色不动）。
- **PageHeader / Emphasized**：`PageHeader` 标题由 `headlineMedium` 改为 `headlineMediumEmphasized`（仅标题；副标题/SectionTitle/字号/行高/heading 语义不变）。**发现并修正**：1.5.0 无参 `Typography()` 会命中 15 角色重载，把 15 个 `*Emphasized` 全部别名成普通角色（weight 400）；`justDiaryTypography` 改用 `Typography(fontFamily = FontFamily.Default)` 的 30 角色构造，emphasized 得到官方 medium/bold 字重并仍走 `scaledRole()` 封顶（字号/行高不变）。`DynamicTypeMetricsTest` +1 字重断言；`PageHeaderTest` +1 以真实 `TextLayoutResult` 断言标题 Medium 28/36、副标题 Normal 14。
- **Settings 4 张静态预览**：`SettingsScreen.kt` 把 `SettingsBody` 的 `viewModel` 参数改为 `SettingsBodyActions` 回调（生产逐项委托 ViewModel，行为不变）；preview 用 no-op 回调 + 纯内存 `SettingsUiState`，渲染真实 `SettingsBody`/`SettingsRows`/`PageHeader`，无 ViewModel/DB/权限/网络。新增 `C2SettingsPreviews.kt`：`settings_light`、`settings_dark`、`settings_font_scale_2`、`settings_high_contrast`（360×1520；2.0× 360×3000，engine 上限 3000；内容底约 1412 / 2786.5dp，无视口裁切）。`PreviewFrame` 改 internal 供同源集复用；**先以 c60af9f 旧外观生成 4 张初始基线**，再叠加 C2 改动逐张 before/after/diff 审查后 update。
- **验证（最终）**：`./gradlew :app:assembleDebug :app:testDebugUnitTest --rerun-tasks --console=plain` → **BUILD SUCCESSFUL**；**100 suites / 803 tests / 0 failures / 0 errors / 0 skipped**（99/794 → +1 suite / +9 tests：Fallback 4、Theme wiring +3、PageHeader +1、DynamicTypeMetrics +1）。截图 `:app:testDebugScreenshotTestDefaultTestSuite --rerun-tasks --console=plain` → **31 tests / 0 failures / 0 errors / 0 skipped**（旧 27 + Settings 4）。**29 条既有 warning**（不增）；`verify_docs` PASS；`git diff --check` 0。
- **截图差异**：旧 27 张中 **12 张变化**（PageHeader：DesignSystemSmoke 2、Footprint 2、Search 4；fallback `secondaryContainer`：DiaryFormatBar 2、UpgradeChips、UpgradeNavigationBar、Search 4 的选中 chip；Search 4 同时含两类），**15 张逐字节不变**；4 张新 Settings 基线按 before（旧外观）→ after 变化（PageHeader + IconBadge/相关 secondary 颜色）。全部为预期类别、无未解释 diff；新增/改动区域无新裁切、无重叠。既有 Settings 2.0 的 4 处 `sub` 两行省略与 1.0× 英文 `Object-storage` 折词（既有 `maxLines=2`/窄列）已在报告 §1.4 记录、未扩大范围修。证据：`.refactor/c2-theme-settings-diff-report.md`、`.refactor/c2-theme-settings-diff/`（before/after/diff、`diff-stats.json`、`preview-hashes.txt`、`SHA256SUMS.txt`）。
- 提交：`b7c036e feat(theme): use explicit MaterialExpressiveTheme entry`（Theme/Type/PageHeader、tests、12 张旧 refs）；`5950e10 feat(settings): add settings pilot baseline and report`（SettingsBodyActions、C2SettingsPreviews、4 张新 refs、证据/报告、c-design-direction、ROADMAP）；随后本 `chore: update refactor state`（仅 STATE）。
- 状态（C2 记录时）：C1 已确认；C2 已完成；当时 C3–C7 未开始。**C3 已于 2026-12-27 完成，见下节。** `python3 tools/verify_docs.py` PASS；`git diff --check` exit 0；提交后工作区干净。

## 3.0 设计实施 — C3：Search 搜索页试点（已完成）

- 2026-12-27：按用户指示执行 **C3**；开工确认 HEAD `7cd91a0`、工作区干净（`git log -3` / `git status`）。只做 C3 Search：Search 时间范围 `FilterChip` 与 DateRangeSheet 快选 chip 的 shape morph、reduce 门控、3 张 Search 预览、测试与截图验证。**未开始 C4**；未改 Home、Footprint、Diary/Editor；未改查询/防抖/旧结果丢弃/时间范围/分栏/可访问性语义；未改 DB/备份/权限/依赖/资源/CI。
- **形状规则**：新增 `app/src/main/java/com/cov/justdiary/ui/components/FilterChipShapes.kt` —— `filterChipShapesFor(shapes, reduceMotion)` 纯函数（正常：未选中/按下 `shapes.small` 8dp、选中 `CircleShape` full；reduce：三态全 `small`）；`rememberFilterChipShapes()` 经统一 `rememberReduceMotion()` 门控。Search 时间范围 `FilterChip` 与 DateRangeSheet 三个快捷 chip 使用 `shapes` 重载，并**显式回传** `FilterChipDefaults.filterChipColors()` + `FilterChipDefaults.horizontalArrangement()` 保持未选中颜色与图标/文字间距不变（shapes 重载默认是 tonal colors / compact 排列）。DateRangeSheet 快选实际是 `selected=false` 动作 chip（无选中态），未改选择语义；三态皆 small，无可见 morph / 无 diff。
- **reduce 门控**：`PreviewFrame` 新增 screenshot-test-only `reduceMotion` 参数，在 `JustDiaryTheme` 内提供 `LocalReduceMotion=true`；`search_screen_reduce_motion` 的 `rememberReduceMotion()` 为真，选中 chip 保持 8dp（before→after 逐字节相同），普通 light 同状态为 full；选中颜色 + 勾选图标保留（diff 仅四角轮廓）。
- **`MotionScheme.expressive()` 局部评估（已回退）**：仅临时把 `SearchScreen.timeFilter` 的 Row 包在局部 `MaterialTheme(motionScheme = MotionScheme.expressive())`；screenshot validate 与 standard 完全相同（仍 6 个预期 diff）、无视觉收益；FastSpatial token standard 0.9/1400 vs expressive 0.6/800，spring 阶跃响应 overshoot 0.15%→9.48%、2% 稳定 0.13s→0.21s（更弹更慢），与「安静」冲突 → 回退，最终代码无 expressive、默认仍 standard。证据 `.refactor/c3-search-diff/expressive-trial.txt`。
- **新增 3 张预览**：`search_screen_font_scale_2`（360×720，2.0×，选中 `ThisWeek`）、`search_screen_empty`（360×720，`quiet` + `ThisMonth` 无结果态）、`search_screen_reduce_motion`（360×720，同 populated 状态，reduce）；真实 `SearchScreen` + 内存假状态，locale=en-rUS、dynamicColor=false；先以旧外观生成 3 张基线再叠加 feature diff。`B2ExpandedPreviews.kt` 的 `SearchPreviewContent`/`previewSearchState`/`previewSearchFilters` 扩为 internal 并加 height/reduce/state/filter 参数；`PreviewFrame` 加 reduce 注入（test-only）。参考总数 **31 → 34**。
- **测试**：`FilterChipShapesTest`（新 suite，3 tests：normal 三态 / reduce 三态 / 主题内 LocalReduceMotion 门控）；`SearchScreenTest` +1（`This month` 仍 selected、`This week` not selected、点击回调 `ThisWeek`）；既有 `SearchScreenTest`、`DateRangeFieldA11yTest` 等全部通过。**101 suites / 807 tests / 0-0-0**（C2 → C3：+1 suite / +4 tests）。
- **验证**：`./gradlew :app:assembleDebug :app:testDebugUnitTest --rerun-tasks --console=plain` → **BUILD SUCCESSFUL in 25s**（49 executed）；截图 validate `--rerun-tasks` → **34 tests / 0-0-0**（5 suites，BUILD SUCCESSFUL in 17s）；**29 条既有 warning**（不增）；`verify_docs` PASS；`git diff --check` 0。
- **截图差异**：34 张中 **6 张变化** —— 旧 Search light/dark/HC/wide（1,459/1,485/1,459/942 px；0.07/0.08/0.07/0.04%）+ 新 `search_screen_font_scale_2`（1,569 / 0.08%）+ 新 `search_screen_empty`（1,459 / 0.07%）；bbox 全在被选中 `FilterChip` 的轮廓范围，diff 只在四角圆角（bbox 内 60% 中心区 0 diff；勾选图标、文字、颜色不变）；**28 张逐字节不变**（27 旧 + `search_screen_reduce_motion`，含 DateRangeSheet 2 张与 UpgradeChips）。无未解释 diff、无新裁切/重叠。证据：`.refactor/c3-search-diff-report.md`、`.refactor/c3-search-diff/`（before/after/diff、`diff-stats.json`、`preview-hashes.txt`、`SHA256SUMS.txt`）。
- **提交**：`11d24ff feat(search): adopt shape-morphing filter chips`（FilterChipShapes helper、SearchScreen/DateRangeSheet、FilterChipShapesTest、SearchScreenTest +1、4 张旧 Search refs）；`fdb80b7 test(search): add search baseline variants`（C3SearchPreviews、PreviewFrame reduce 注入、3 张新 refs、证据/报告、c-design-direction、ROADMAP）；随后本 `chore: update refactor state`（仅 STATE）。
- 状态（C3 记录时）：C1 已确认；C2 已完成；C3 已完成；当时 C4–C7 未开始。**C4 已于 2026-12-27 完成，见下节。** `python3 tools/verify_docs.py` PASS；`git diff --check` exit 0；提交后工作区干净。

## 3.0 设计实施 — C4：Home 重组修复 + 主 CTA 按压形态试点 + 截图基线（已完成）

- 2026-12-27：按用户指示执行 **C4**；开工确认 HEAD `b10dc74`、工作区干净。只做 C4 Home：先测后改 `weekProgress.value` 三处组合期读取；主 CTA 按压 shape 试点；6 张 Home 月态预览。**未开始 C5**；未改 Footprint、Diary/Editor、Search；未改 Home 业务状态机、600ms/iOS morph、阈值、几何、手势或其它延迟读取点；不改 DB/备份/权限/依赖/版本号/CI。
- **测量装置**：同 B6 Pixel 10 Pro AVD（API37 / 1280×2856 / 480dpi / 60Hz / SwiftShader），debug 2.0.10/24，D2 快照 **3,088 diary / 3,642 edit_block**，`animator_duration_scale=1.0`，屏幕常亮；`--ez morph-log true`；1 warmup + 5 个完整「月→周→月（+年方向）」循环（2.8s/步）。临时 `SideEffect` 计数器放在承载三处读取的 `BoxWithConstraints` content scope（外层 HomeScreen 函数体 before/after 都为 0，单独记录），`morph 开始` 清零、`morph 结束` 读取；提交前删除。host load：baseline 4.08→5.43，after 4.12→4.41（1-min avg）。原始 rows/补充复核：[c4-home-recomposition-evidence.json](c4-home-recomposition-evidence.json)。
- **baseline → after 重组**：每循环 `43,42,44,43,43`（中位 43；月→周 22/21/22/21/22、周→月 21/21/22/22/21、年 0）→ **4,4,4,4,4**（每方向 2、年 0）：**−90.70%**；每循环 4 ≤8；不随帧数增长（no-CTA/with-CTA 复核均 4/cycle）。
- **fps / 最长帧 / 墙钟**：after 中位 fps **33.9 / 35.0 / 35.0 / 33.8**，四方向均 ≥ B6 中位 −10%（32.13/32.58/31.41/30.60）；最长帧中位 **49/66/49/66**（≤ 基线 66/66/49/66 与 B6）；墙钟合计中位 **658.5→650.5ms（−8ms）**，3/4 改善，周→月 +8ms=+1.2%；月→年 652ms 低于本轮基线 657ms（比 B6 639ms +2.0%）。host-load 噪声的补充运行全部存于证据 JSON（3/4 组过阈值，1 组紧接录屏/2.0 测试后的低值随后复测恢复），主门槛使用紧邻 baseline/after 对照；无实质劣化。
- **derivedStateOf**：`HomeScreen.kt` 新增 `showMonthFlow` / `showWeekLayer` / `topBarMode` 三个 `remember { derivedStateOf { ... } }`，替换三处组合期调用；纯函数与阈值（<=0、>=1、>=0.5）未改，其它延迟读取点未动。`HomeCalendarNavigationTest` +1 边界矩阵（0/0.499/0.5/0.999/1 × MONTH/WEEK × 两 morph 标志）确认真实层互斥、interior 仅 morph、端点交班、0.5 顶栏唯一翻转。
- **slow-morph**（`--ez slow-morph true` + `screenrecord`；1280×2856 codec 配置失败自动回退 720×1280；170 帧 VFR）：enter 83 帧/3037ms，exit 82 帧/3003ms（每方向 content 重组 2）；顶栏唯一一次切换在历时 **50.8% / 49.9%**；全帧覆盖度最小 ink 60,588（无空帧）；enter 末→exit 首 MAE 0.0006，端点稳定（无重叠）；接触表/analysis 在 `.refactor/c4-home-slow-morph/`。
- **主 CTA**：`app/src/main/java/com/cov/justdiary/ui/components/PrimaryCtaButtonShapes.kt` —— 正常静息 `CircleShape`（pill）/按下 `shapes.small`（8dp）；reduce 两态均 pill；`rememberReduceMotion()` 门控；用 Material 3 1.5.0 shapes 重载默认 `DefaultEffects`（不 bounce）；只接 HomeDayPanel「继续写日记 / 写日记」两个 CTA，显式 `contentPadding=ButtonDefaults.ContentPadding` 保尺寸/颜色；未改阅读页（C6 再复用）。`PrimaryCtaButtonShapesTest` 3 tests；旧 34 张截图（含 `home_day_panel_*` 的 CTA 静息）逐字节不变。
- **Home 预览**：`C4HomePreviews.kt` 6 张（真实 `HomeScreen` + 静态假状态：today=2026-09-28、previewDayBlocks、flags 4 天、LANGUAGE_EN、locale en-rUS、dynamicColor=false）：`home_month_light`、`home_month_dark`、`home_month_font_scale_2`、`home_month_high_contrast`（360×800）、`home_split_wide`（840×420 真实分栏）、`home_month_reduce_motion`（360×800，与 light 逐字节同）。**旧 34 张不变 → 40/40 screenshot（6 classes）**。**既有问题**：`home_month_font_scale_2` 顶部星期栏下既有 2.0× 裁切片段；live 模拟器 font_scale=2.0 复现（`c4-home-diff/live-font2-home.png`），非 C4 引入，未修，记录于报告 §7。
- **验证**：`./gradlew :app:assembleDebug :app:testDebugUnitTest --rerun-tasks --console=plain` → **BUILD SUCCESSFUL in 27s**；**102 suites / 811 tests / 0-0-0**（+1 suite / +4 tests：PrimaryCtaButtonShapesTest 3 + HomeCalendarNavigationTest 1）；截图 validate **40 tests / 0-0-0**；**29 条既有 warning**；`verify_docs` PASS；`git diff --check` 0。
- **提交**：`bf6a651 perf(home): derive week-morph layer state from thresholds`（HomeScreen + boundary test）；`1e4e425 feat(home): add primary CTA press shape pilot`（helper、2 CTA、tests）；`4da28ed test(home): add home screenshot baselines`（6 预览/refs、证据、报告、c-design-direction、ROADMAP）；随后本 `chore: update refactor state`（仅 STATE）。
- 状态（C4 记录时）：C1 已确认；C2 已完成；C3 已完成；C4 已完成；当时 C5–C7 未开始。**C5 已于 2026-12-27 完成，见下节。** `python3 tools/verify_docs.py` PASS；`git diff --check` exit 0；提交后工作区干净。

## 3.0 设计实施 — C5：Footprint 迁移（已完成）

- 2026-12-27：按用户指示执行 **C5**；开工确认 HEAD `36ed885`、工作区干净。只做 C5 Footprint：主连续记录数字 Emphasized、1.0× Overview 五列长数字 fit、`footprint_light`/`footprint_dark` 预览与测试。**未开始 C6**；未改 Home、Search、Settings、Diary/Editor、数据结构、布局持久化、拖拽/改尺寸、统计聚合、图表几何。
- **先复现量化**：360dp、1.0× 下 Overview 内容宽 296dp（360−2×16 page−2×16 card padding），五列 cell 59–60dp。Robolectric `@GraphicsMode(NATIVE)` + 真实 `FootprintCardBody` 的 `TextLayoutResult`：改前 `86,420` `getLineRight=64dp` > cell `59dp`，`hasVisualOverflow=true`（溢出 5dp ≈8.5%，截图显示 `86,42(`）；128/342/57/23 的 lineRight 36/36/24/24 ≤ cell，均 22sp/28sp fit。screenshot 渲染环境同证：`86,420` width=163/maxWidth=163、overflow=true；2.0×（396px 两列）与 HC 的 8,420 本就 fit。证据 `.refactor/c5-footprint-diff/overflow-measurement.json`。
- **实现**（`app/src/main/java/com/cov/justdiary/ui/footprint/FootprintCards.kt`）：
  - `StreakStat(primary=true)` 从 `displaySmall` → `displaySmallEmphasized`（36/44 Medium 500）；`primary=false` 仍 `headlineSmall`；标签/颜色/字号/行高不变。
  - `fitFootprintStatValueStyle(text, baseStyle, maxWidthPx, measurer)`：先量 `titleLarge`（22/28）；fit → 原样返回（短数字 0 变化）；溢出 → 仅该数字按 0.5sp 步进缩小（下限 12sp），**lineHeight 保持 28sp**；`StatCell` 用 `BoxWithConstraints` 取真实 cell 宽并 remember。列数、等宽 weight、卡高、整体布局、图表几何、2.0× 两列路径、高对比路径未改。改后 screenshot env `86,420` 19.5sp / 160≤163px；mdpi NATIVE 20.5sp / lineRight 59≤59。
- **预览/截图**：新增 `footprint_light`、`footprint_dark`（360×800，真实 `FootprintScreen` + 静态 `previewFootprintStats` 含 `totalChars=86420`）。先以旧外观生成 2 张新基线（before 42 = C4 40 + 2），改后 4 张变化：`footprint_light` 4,026px/0.18%、`footprint_dark` 4,029/0.18%（两段：`86,420` fit + 主 `6` 字重）、`footprint_font_scale_2` 679/0.01%（仅主 `6`）、`footprint_high_contrast` 676/0.03%（仅主 `6`）；**38 张逐字节不变**。2.0×/HC 仅字重、无布局变化；无裁切/重叠。证据 `.refactor/c5-footprint-diff-report.md` 与 `.refactor/c5-footprint-diff/`。
- **测试**：新增 `app/src/test/java/com/cov/justdiary/ui/footprint/FootprintTypographyFitTest.kt`（NATIVE，w360dp-h800dp-mdpi，2 tests）：五值单行 `getLineRight<=maxWidth`、86,420 缩字号而 lineHeight 28、短值保持 titleLarge 22/28/regular、五个 bounds 不重叠；主 `6` Medium 36/44、secondary `21` 仍 headlineSmall regular。既有 `FootprintScreenTest` 等全绿。**103 suites / 813 tests / 0-0-0**（+1 suite / +2 tests）；**29 条既有 warning**；截图 validate **42/42**；`verify_docs` PASS；`git diff --check` 0。
- **范围收口**：D1/D3–D8 仍不合并；CalendarDayGrid 大字号等 B6 延后项继续延后；本轮只修 1.0× Footprint 长数字、主数字 Emphasized、补 light/dark 基线，未做其它改版。
- **提交**：`cdd75a9 feat(footprint): emphasize streak and fit long numbers`（FootprintCards、FootprintTypographyFitTest、2 张旧 Footprint refs）；`17954c7 test(footprint): add footprint light dark baselines`（2 预览/refs、证据、报告、c-design-direction、ROADMAP）；随后本 `chore: update refactor state`（仅 STATE）。
- 状态（C5 记录时）：C1 已确认；C2 已完成；C3 已完成；C4 已完成；C5 已完成；当时 C6–C7 未开始。**C6 已于 2026-12-27 完成，见下节。** `python3 tools/verify_docs.py` PASS；`git diff --check` exit 0；提交后工作区干净。

## 3.0 设计实施 — C6：Diary / Editor 迁移（已完成）

- 2026-12-27：按用户指示执行 **C6**；开工确认 HEAD `0056dcb`、工作区干净。只做 C6 Diary / Editor：DiaryRead 底端 CTA 复用 `PrimaryCtaButtonShapes`；新增 7 张 Editor/DiaryRead 预览；E1 单键 trace 回归。**未开始 C7**；未改 Home、Search、Settings、Footprint；未改 EditorTextArea/EditorTextState/格式栏/ParagraphOps/IME/键盘/草稿/跨日/返回/多选/删除/页内搜索/图片预览/分享/地点捕获；未引入 FloatingToolbar、ToggleButton、新字体/阴影/卡片形状/新动效。
- **CTA**：`DiaryReadScreen` 底端 `showWriteButton` 按钮 `shapes = rememberPrimaryCtaButtonShapes()` + 显式 `contentPadding = ButtonDefaults.ContentPadding`（静息 pill / 按下 8dp / reduce pill；`DefaultEffects` 无 bounce）；仅此 CTA，编辑器内按钮未改。`DiaryReadScreenTest` +1（48dp tap target、clickable、onWrite）；旧 42 张逐字节不变。
- **7 张新预览**（`C6DiaryPreviews.kt`，真实组件 + 静态假状态）：`editor_light`、`editor_dark`（360×800；真实 DiaryTopBar(Edit)+EditorScreen+真实 EditText；`editor_dark` 的 AndroidView 文字色需宿主 DayNight Context，仅 preview wrapper 提供 night 配置 + `ContextThemeWrapper(Theme.JustDiary)`，未改生产主题/Context/EditorTextArea）、`editor_font_scale_2`（360×800；长正文由 EditText 滚动，同 DiaryRead 2.0）、`editor_high_contrast`（360×800）、`editor_wide`（840×600，设计允许；9 键格式栏完整）、`diary_read_high_contrast`（360×800）、`diary_read_wide`（840×420）。旧 42 张逐字节不变 → **49/49 screenshot**（7 classes）；360dp 格式栏既有横向滚动（最右 U）仅记录，不是本轮 bug。证据 `.refactor/c6-diary-diff/`、`.refactor/c6-diary-report.md`。
- **E1**：同 Pixel 10 Pro AVD/API37/60Hz/SwiftShader，debug 2.0.10/24，D2 3,088/3,642，`2023-06-15` 56,424 字符；9 轮单键 trace（`--sampling 1000`、`input keyevent 29`），W1 `496.0/392.0/388.3/400.0/383.1/381.5/377.8/382.0/397.1` → 中位 **388.3ms**（B6 468.2，门槛 515.0；低 17.1%）；**fromSpannable 9/9 轮 = 1 次/键**；onUserText 21.3、serializeContent 25.1ms（中位）。C6 未改 Editor 代码，W1 已低于 B6 → 无需旧版同 session 对照。E1 后清除 `files/drafts`，DB 3,088 / 3,642。证据 `.refactor/c6-diary-e1-evidence.json`。
- **验证**：`./gradlew :app:assembleDebug :app:testDebugUnitTest --rerun-tasks --console=plain` → **103 suites / 814 tests / 0-0-0**（+1 test）；截图 validate **49/49**；**29 条既有 warning**；`verify_docs` PASS；`git diff --check` 0。`DiaryReadScreenTest`、`DiaryFormatBarTest`、`DiarySearchBarKeyboardTest`、`DiaryDraftLifecycleTest`、`ShareSheetTest`、`EditReadPixelParityTest`（8% 阈值未改）全过。
- **提交**：`c67ae92 feat(diary): reuse primary CTA press shape`（DiaryReadScreen CTA + DiaryReadScreenTest）；`c975e88 test(diary): add editor and reader baselines`（C6DiaryPreviews、7 新 refs、证据、报告、c-design-direction、ROADMAP）；随后本 `chore: update refactor state`（仅 STATE）。
- 状态：**C1 已确认；C2 已完成；C3 已完成；C4 已完成；C5 已完成；C6 已完成；C7 未开始；C 阶段未完成。** `python3 tools/verify_docs.py` PASS；`git diff --check` exit 0；提交后工作区干净。到此停下，不开始 C7。


## 3.0 设计实施 — C6.5：Settings 文案精简与高级内容收起（已完成）

- 2026-12-27：按用户指示执行 **C6.5**；开工确认 HEAD `8f7bd19`、工作区干净。只做 Settings 文案、资源与可折叠高级展示；**不开始 C6.6/C7**；未改业务逻辑、设置行为、存储、权限、提醒、备份/导入流程、依赖或版本。
- **默认列表**：Language / Theme / Week start / Share time / Reminder time 删除重复副标题；位置权限改“仅用于添加地点”；历史编辑保留“不能新增日记”；导出改“Export backup / 导出备份（日记与设置）”；检查更新行由 `Version` 改为 `Check for updates`（右侧仍显示 2.0.10；状态作为副标题），更新状态/对话框不再拼更新源。全部中英资源同步；`settings_version` 等 6 个旧 key 删除；默认列表不再出现 RAM/AccessKey/justdiary/ 路径/签名/回退 GitHub。
- **高级区域**：About 末尾新增 `ExpandableRow`（`SettingsIcons.advanced = AppIcons.Tune`；`AppIcons.ExpandMore` 旋转；`Role.Button` + `stateDescription` Expanded/Collapsed；`rememberSaveable`），默认收起。展开后显示 `Update source`（Not checked yet / Checking… / Unavailable / GitHub / Update mirror）与 `Update mirror credentials`（`Optional · stored locally`，Configured/Not configured；仍打开原 `MirrorAuthDialog`）。`Check for updates` 与凭据行均可达；`SettingsScreen` 仅把 `updaterState` 映射为 `updateStatus`/`updateSource` 展示串，`onCheckUpdate`/`onEditMirrorAuth` 与写入流程未改。更新对话框去 source；`update_ready_message` 改 1 个参数；`update_source_mirror` 值改 `Update mirror`；`release notes` 空文案缩短。
- **安全提示保留**：覆盖导入（mode msg + error 色 overwrite hint）、备份口令不保存/忘记无法恢复、口令错误无法恢复且不会导入任何内容（导入口令框正文 + `BackupService` wrong-passphrase 资源）、未知来源安装许可、修改通知权限后果、历史编辑不能新增、口令至少 8 位。`SettingsUpdateController` 3 处英文兜底、`BackupService` 硬编码中文错误均改中英资源。
- **截图**：before 49 → after **51**：4 张 C2 Settings + `m3_upgrade_passphrase_dialog` 更新（5 张设置文案相关）；新增 `settings_advanced`（1.0× 展开，GitHub/Not configured）与 `settings_advanced_font_scale_2`（2.0× 展开，Update mirror/Configured）→ 2 张新基线；旧图其余 44 张逐字节不变，无无关旧图变化。2.0× 无新裁切/重叠；`ValueRow.subMaxLines` 仅对 storage 用 3 行（并修掉原有 “Backu…” 省略号）。`C65SettingsPreviews.kt` 新增 group `c65_settings_copy`；截图 validate **51/51**（8 suites）。
- **测试**：`./gradlew :app:assembleDebug :app:testDebugUnitTest --rerun-tasks --console=plain` → **104 suites / 817 tests / 0-0-0**（+1 suite / +3 tests：`SettingsAdvancedCopyTest`：默认收起隐藏源诊断与凭证；Check for updates 旧入口可达；展开后 source/credentials 可达且 stateDescription 正确；中文文案/状态）；**29 条既有 warning**；`verify_docs` PASS；`git diff --check` 0。
- **文档**：`docs/screens/settings.md`、`docs/update-source-mirror.md`、`docs/release.md` 同步新入口/更新源展示；`c-design-direction.md` §14；ROADMAP 新增并勾选 C6.5；本 STATE 单独提交。
- **提交**：`d402760 refactor(settings): simplify settings copy and hide advanced update details`（SettingsScreen/Rows/Format、SettingsUpdateController、BackupService、两份 strings、SettingsAdvancedCopyTest、C65SettingsPreviews、5 refs 更新 +2 refs 新增、证据/报告、3 docs、c-design §14、ROADMAP）；随后本 `chore: update refactor state`（仅 STATE）。
- 状态（C6.5 记录时）：C1 已确认；C2 已完成；C3 已完成；C4 已完成；C5 已完成；C6 已完成；C6.5 已完成；当时 C6.6/C7 未开始。**C6.6 已于 2026-12-27 完成，见下节。** `python3 tools/verify_docs.py` PASS；`git diff --check` exit 0；提交后工作区干净。


## 3.0 设计实施 — C6.6：QuickWriteFab + 首页 one-shot 直接写（已完成）

- 2026-12-27：按用户指示执行 **C6.6**；开工确认 HEAD `a7cf012`、工作区干净。只做 QuickWriteFab + 首页 one-shot 直接编辑 + 阅读 FAB；**不开始 C7**；未改版本号/打包/发布。未改 Home 月/周/年状态机、选中日期、morph、阈值、日历几何（rowH/cell/restOffset/morph 数学）；未改 Editor 内部、EditorTextArea/EditorTextState/格式栏/IME；未改 DiaryPageViewModel 保存/草稿/多选/跨日；顶部铅笔与底部 CTA 保持。
- **共享 QuickWriteFab**（`ui/components/QuickWriteFab.kt`）：`ExtendedFloatingActionButton`，`AppIcons.Edit`（装饰性，contentDescription=null）+ 现有 `index_write` / `index_continue_write`；`primaryContainer` / `onPrimaryContainer`、`MaterialTheme.shapes.large`（JustDiaryShapes）、`FloatingActionButtonDefaults.elevation` 四态 = `JustDiaryElevation.floating`（2dp）；≥48dp；`testTag` 仅测试；label 只读一次、无重复 ContentDescription。空日 “写日记/Write”，有内容 “继续写日记/Continue writing”。
- **显示规则**：首页仅月/周（含 `splitsMasterDetail` 月份分栏）且选中 today 且非 morph 时显示（`homeQuickWriteFabVisible` 纯策略；年/历史/未来/ morph 隐藏；`quickWriteFabEnabled = openDayKey == null` 防覆盖后重复 FAB）。阅读态仅 `showQuickWriteFab && isToday && !selectMode && !showSearch && !imeVisible`（`diaryQuickWriteFabVisible`）；`DiaryPageScreen` 在 `state.isRead && !selectMode && !showSearch && state.canEditToday` 传入；点击 `viewModel::enterWrite`（现有路径）；编辑态不渲染 `DiaryReadScreen` → 隐藏。阅读 FAB 与顶部铅笔/底部 CTA 并存。
- **one-shot 导航**：RootScreen `quickWriteDayKey`（rememberSaveable）；`openDayForQuickWrite` 同时置 `openDayKey` + `quickWriteDayKey`；`DiaryPageScreen(startInWrite = quickWriteDayKey == dayKey)`；`onStartInWriteConsumed` 消费；`onClose`、`openDayForReading`（普通 onOpenDay/深链/通知/搜索/设置）清 one-shot。普通路径仍阅读；RootScreen 真 UI 测试证明「FAB→直接编辑→关闭→普通深链同一天=阅读」。
- **底部安全位置**：阅读列表与 DayPanel 的 scroll **viewport** 底部让出 `QuickWriteFabDefaults.clearance(fabHeight)=fab实高+16+16`（2.0× 量实际高）；FAB end/bottom 16；系统栏/底部导航沿用父层 insets/padding；首页 Snackbar 在 FAB 可见时上移 `snackbarBottomPadding`。**首页月视图**：只把竖屏 `MonthFlow` 的可见视口底部让出同一 band（`monthViewportH`；`quickWriteVisible` 才非 0）；`heightDp` 仍 `bandH`，**不改 rowH/cell/restOffset/morph 数学**；FAB 在视口下方空白带，不盖日期格；分栏左栏不缩（由右栏 DayPanel 让位）。周/分栏/阅读为视口留带，无内容与 FAB 重叠。
- **截图**：before 51 → after **52**：**11 张更新** = home_month light/dark/2.0/HC/reduce（5）+ home_split_wide（1）+ diary_read light/dark/2.0/HC/wide（5）；**1 张新增** = `home_week_light`（真实 HomeScreen，WEEK 初态，360×800，Continue writing）；其余 40 张逐字节不变，无无关 diff；`home_month_reduce_motion` 与 light 逐字节同。逐张看过 dark/HC/2.0/wide/week；FAB 无裁切、不被系统栏/导航遮挡；周/分栏/阅读内容不压；月流按上条。证据 `.refactor/c6-6-quick-write-fab-diff/`、`.refactor/c6-6-quick-write-fab-report.md`。
- **测试**：`./gradlew :app:assembleDebug :app:testDebugUnitTest --rerun-tasks --console=plain` → **108 suites / 832 tests / 0-0-0**（+4 suites / +15 tests：HomeQuickWriteFabTest 7、DiaryReadScreenTest +5、DiaryQuickWriteFabTest 1、RootQuickWriteNavigationTest 1、QuickWriteFabTest 1）；**29 条既有 warning**；截图 validate **52/52**（9 suites）；`verify_docs` PASS；`git diff --check` 0。
- **文档**：`docs/screens/home.md`、`docs/screens/diary.md`、`c-design-direction.md` §15、ROADMAP 新增并勾选 C6.6；STATE 单独提交。
- **提交**：`79b724d feat(ui): add quick write floating button`（QuickWriteFab、Home/Diary UI 接线、HomeReader/Clearance/MonthFlow、预览+11 refs+1 new、UI tests）；`7aa3874 feat(navigation): open quick write directly in edit mode`（RootScreen one-shot、RootQuickWriteNavigationTest、docs/report/evidence/c-design/ROADMAP）；`3aa1d26 fix(ui): reserve month viewport band for quick write fab`（月流可见视口让出 band；home_month 5 refs/证据、报告/设计/Roadmap 修订）；随后本 `chore: update refactor state`（仅 STATE）。
- 状态（C6.6 记录时）：C1 已确认；C2 已完成；C3 已完成；C4 已完成；C5 已完成；C6 已完成；C6.5 已完成；C6.6 已完成；当时 C7 未开始。**C7 已于 2026-12-27 完成，见下节。** `python3 tools/verify_docs.py` PASS；`git diff --check` exit 0；提交后工作区干净。


## 3.0 设计实施 — C7：全量验收与 3.0 设计阶段收尾（已完成）

- 2026-12-27：按用户指示执行 **C7**；开工与收尾均 HEAD `bb89c5e`、工作区干净。只做验收与收尾：**未改业务代码/资源/依赖/screenshot reference，未改版本号（2.0.10 / 24），未打包/上传/发布**；**C8 发布未开始**。新增 `.refactor/c7-final-validation.md`、`.refactor/c7-final-validation-evidence.json`；更新 c-design §16、ROADMAP（C7 勾选、C 阶段完成、C8 未开始）。**不开始 C8；到此停下。**
- **最终门禁**：`./gradlew :app:assembleDebug :app:testDebugUnitTest --rerun-tasks --console=plain` → **108 suites / 832 tests / 0-0-0**（31s）；`./gradlew :app:testDebugScreenshotTestDefaultTestSuite --rerun-tasks --console=plain` → **9 suites / 52 tests / 0-0-0**（22s）；**29 warning 与 C6.6 最终日志逐条相同**；`verify_docs` PASS；`git diff --check` exit 0；未运行 screenshot update，reference 未变。
- **性能（B6 同协议；Pixel 10 Pro AVD API37/60Hz/SwiftShader；debug 2.0.10；D2 3,088 diaries / 3,642 edit_block；animator 1.0；host load 2.80–6.15（B6 4.6–8.8）；时间线见证据 JSON）**：
  - **E1**：9 轮 W1 **中位 394.1ms**（366.3–482.2；B6 468.2，门槛 515.0），`fromSpannable=1/键` 9/9；通过。
  - **B1**：3/3 全 SKIP（+0 天/~88 跳过/0 覆盖/0 片段/0 图），中位 **46ms**（49/40/46；B6 41，旧 rebuild 377），无 rebuild 日志；通过。
  - **D2 冷启动**：pre-reboot 中位 1222/1214，post-reboot **1228ms**（B6 1150，历史 1192）；全 COLD、TotalTime=Displayed；无硬门槛，轻微上漂记录为非阻塞。
  - **morph**：primary 四方向中位 **32.6 / 34.3 / 33.6 / 32.8 fps** ≥ 门槛 32.13 / 32.58 / 31.41 / 30.60，同 build 复核 33.9 / 34.0 / 34.4 / 32.3；20/20 + 20/20 捕获；通过。
  - **月历滚动**：pre-reboot 两组中位 55 帧 / **45.45%** / p95 69ms（janky 超历史 44.44% 约 1pp）；同 session C6.5 旧版对照更差 **48.15%**（54 帧 / p95 69，单轮 p95 89）；host load 3.51–5.35。`adb reboot`（同 AVD/D2）后当前 build 组 B **56 帧 / 41.07% / p95 65ms**，5/5 全过（帧 54–57、janky 40.35–44.44、p95 65）。门禁以 clean post-reboot 组判定通过；pre-reboot 边缘值、组 A 单轮 49 帧、旧版对照全部保留在证据 JSON，判为长时间运行 AVD 环境漂移、非 C6.6 回归。
- **C4 重组回归**：C4 after 4 次/循环；C7 临时 `SideEffect` 计数（测后删除并重建干净 APK；`git grep C7REC/C7-TEMP` 为空）5 循环均 **4**（月→周 2 / 周→月 2 / 年方向 0）；三处 `derivedStateOf` 仍在，C6.6 未引入组合期 `weekProgress.value` 读取；**无退化**。
- **C6.6 矩阵/路由/a11y**：`HomeQuickWriteFabTest` 7、`DiaryReadScreenTest` 18（+5）、`DiaryQuickWriteFabTest` 1、`RootQuickWriteNavigationTest` 1、`QuickWriteFabTest` 1 全过；月/周/分栏+今天显示、年/历史/未来/morph 隐藏、阅读可写/多选/搜索/IME/编辑隐藏、≥48dp、单 label/无重复 ContentDescription 均保持；普通入口仍阅读、QuickWrite 进编辑、one-shot 不残留；29 warning 集合无新增。
- **52 张截图摘要**：9 个 reference 目录 / 9 个 preview 源文件；分布 B2Expanded 21、C2 4、C3 3、C4 6、C65 2、C66 1、C6Diary 7、Smoke 2、M3Upgrade 6；manifest SHA `7066161a08ed12c113e65122ea4f593f4c828e1d9915baff2a3bd3e2d5232f80`；C7 无 diff/未 update。
- **剩余延期/非阻塞**：C8 发布未开始；Baseline Profile / Macrobenchmark 未做；真机验证 pending（TalkBack/真实高对比/动态色/GPU 等不写成已通过）；B2 screenshot CI 暂缓；D1/D3–D8、D9/D10 不合并；CalendarDayGrid 大字号等 B6 延后项继续延后；E1 为 1ms sampling 上界、无 Perfetto；D0 冷启动未复测；debug+SwiftShader 数字不外推 release/真机。
- **提交**：`ee96bef docs: record C7 final validation and close 3.0 design stage`（报告/证据 JSON/c-design/ROADMAP）；随后本 `chore: update refactor state`（仅 STATE）。**状态（C7 记录时）：C1 已确认；C2–C7 全部完成；C 阶段（C1–C7）完成；当时 C8 未开始。C8 已于 2026-12-27 发布，见下节。** `python3 tools/verify_docs.py` PASS；`git diff --check` exit 0；提交后工作区干净。


## C8：3.0 发布（已完成）

- 2026-12-27：按用户指示执行 **C8**；开工确认 HEAD `71b09c1`、工作区干净，远端 `origin/main` `b1f56c0` 是 HEAD 的祖先（ahead 50，可快进）、无远端 v3.0.0 tag / GitHub Release。发布前检查 `.env` 两项 `JustDiaryPublisher` 凭据存在且文件 600（未打印内容）、`gh auth status` 已登录、签名 `keystore.properties` 四项齐全且证书 SHA-256 与 2.0.10 相同（`885ef7dd…dcb9`）、`local.properties` 的 `justdiary.updateManifestUrl` 为 HTTPS 镜像清单、当前线上 update.json 为 2.0.10 / 24、GitHub v3.0.0 不存在。所有预检通过。
- **版本与文档**：`version.properties` → **VERSION_CODE=25 / VERSION_NAME=3.0.0**；新增 `docs/release-notes/3.0.0.md`（3.0 设计/体验更新、C4 重组 43→4、C7 性能保持、Footprint 长数字修复；明确 schema v6、backup formatVersion 2、ContentDocument v3 不变；性能为 debug AVD/SwiftShader、真机 pending）；README / docs/release.md 当前版本改为 3.0.0 / 25（历史 notes 与审计未改）。版本 bump 后复跑门禁：**108 suites / 832 tests / 0-0-0、52/52 screenshot、29 warning（同 C7 集合）、verify_docs PASS、git diff --check 0**。提交 **`772895b chore(release): 3.0.0`**；tag **`v3.0.0` → `772895b`**；推送 main 与 tag（远端均确认指向 `772895b`）。
- **首次发布**：`JAVA_HOME=/Applications/Android Studio.app/Contents/jbr/Contents/Home ./gradlew publishRelease -PnotesFile=docs/release-notes/3.0.0.md` 完成 `:app:testDebugUnitTest` / `:app:assembleRelease` / `:app:bundleRelease` 后，在 publisher preflight 报 `Working tree is not clean. Commit the release before publishing.`（构建后临时脏文件，同类 2.0.10）。**确认未发生任何上传**：公开 update.json 仍 **2.0.10 / 24**（sha256 `60f35f9b…c333`，与失败前逐字节相同）、GitHub release v3.0.0 不存在、无镜像 3.0.0 资产。`git status --porcelain` 已为空后，严格按 `docs/release.md` 允许的重试路径，用同一构建产物执行：
  `python3 tools/publish_release.py --notes-file docs/release-notes/3.0.0.md --skip-tests --skip-build`（JAVA_HOME 同上）。
- **重试结果（成功）**：`verify_release_apk` 通过 → APK 4,698,044 bytes / SHA-256 **`d77ab209c051845a8d1ff859372091cc158daf252e408f525b05fa71750d9c0c`**；V4-signed GET 核对 4,698,044 bytes / SHA；GitHub Release **v3.0.0** 创建（asset `JustGDiary-3.0.0.apk` size 4,698,044、digest=`sha256:d77ab…c0c` 匹配）；最后上传 update.json（**3.0.0 / 25**，manifest SHA-256 `b91263d3a70b588a330f05cae3ef6eb1733000317bfa10fba5bdaa7045e66abb`，`Cache-Control: no-cache`，公开字节==本地清单）。AAB 6,942,243 bytes / SHA-256 `d6a17ad7b7af71f489428c9e9077f47109e5f6b38ac390eed7d288edebc48448`；签名证书与 2.0.10 相同。工具：`verify_sqlite_schema` PASS、`verify_backup_contract` PASS、`verify_docs` PASS、`python3 -m unittest discover -s tools -p 'test_*.py'` 4 tests PASS。GitHub release / mirror APK / update.json URL 与完整验证见 `docs/ui-audit/3.0.0/release-verification.txt`。
- **发布后**：新建 `docs/ui-audit/3.0.0/release-verification.txt`（真实 version/size/SHA/测试/截图/脚本/URL/验证数据/首次 preflight 与重试）；更新 `docs/update-source-mirror.md` 状态为 **3.0.0 已发布，待真机验证** 并补 3.0.0 真机待办（Manual pass 仍 pending，不写成通过）；ROADMAP 勾选 C8 完成并写实际发布结果；c-design §17 记录 C8；提交 **`35ac9f7 docs: record successful 3.0.0 automated publish`**；随后本 `chore: update refactor state`（仅 STATE）并推送 main。
- **Manual pass 仍 pending（真机）**：2.0.10 → 3.0.0 应用内“检查更新”（确认来源“更新镜像”、下载/校验/安装成功），3.0 设计/QuickWriteFab/Settings/Footprint/深色/动态色/高对比/2.0×/减少动态/TalkBack 真机体验，以及 2.0.10 遗留的草稿后台保存、大文本输入、加密镜像凭证备份恢复、镜像回退与签名/版本校验。未在真机验证前不写成通过。
- **状态**：C1 确认；C2–C7 完成；**C8 完成：3.0.0 已发布到阿里云 OSS 镜像和 GitHub，update.json 指向 3.0.0 / 25；待真机验证**。无进一步自动发布。`python3 tools/verify_docs.py` PASS；`git diff --check` exit 0；提交后工作区干净。

## 3.0.0 后待发布修复：QuickWriteFab 真正悬浮（已完成）

- 2026-12-27：按用户指示执行最高优先级视觉 bug 修复；开工确认 `git log -3` → HEAD `dab3483 chore: update refactor state`（其下 `35ac9f7 docs: record successful 3.0.0 automated publish`、`772895b chore(release): 3.0.0`）；`git status --short --branch` → `## main...origin/main`，工作区干净。最新发布仍为 **3.0.0 / v3.0.0**；本轮**不改版本号、不打 tag、不打包、不上传/发布**，作为 3.0.0 后的待发布修复。
- **复现与根因**：首页月（`home_month_light`）、周（`home_week_light`）、日记阅读（`diary_read_light`）及宽屏/分栏/2.0×/高对比/reduce 的 12 张含 FAB 图底部都有一整条横贯内容区的空白带，内容在带子上沿被硬裁切。实测按钮自身在 360×800dp 下约 **176×56dp**（2.0× 标签变宽到约 244×56dp），右下各 16dp，仅图标 + 文字宽度；按钮不在 Row/Column 布局流中，无 `fillMaxWidth` / `weight` / `matchParentSize`。真正的全宽来源是调用点把安全让位做成了 **viewport band**：`DiaryReadScreen` 旧 `LazyColumn` 视口外 `.padding(bottom = quickWriteBand)`、`HomeScreen` 旧 `monthViewportH = viewportH - clearance` 传给 `MonthFlow`、`HomeDayPanel` 旧滚动 `Box` 视口外 `.padding(bottom = bottomContentPadding)`；360×800dp 下 band 为 `56+16+16=88dp`，内容视口底边从 800dp 被抬到 **712dp**。旧 52 张 reference 记录了这个错误外观，所以截图 validate 曾通过不代表视觉正确。
- **修复**：`QuickWriteFab.kt` **未改**（编辑图标、短标签、主题色、`JustDiaryShapes.large`、`JustDiaryElevation.floating`、≥48dp、reduce、语义全部保持）。`DiaryReadScreen` 移除视口 band，改为 `contentPadding.bottom = 32.dp + clearance`（保留原有 32dp 底部列表留白）；`HomeDayPanel` 移除视口 padding，改为滚动内容内部 `.padding(bottom = bottomContentPadding)`；`HomeScreen` 删除 `monthViewportH`、恢复 `MonthFlow(viewportH = viewportH)`，仅以 `bottomInset = clearance` 放宽滚动末端；`MonthFlow` 只增加测试 tag。`DayPanel` / `WeekLayer` 调用传递、首页 Snackbar `snackbarBottomPadding` 上移、RootScreen Scaffold innerPadding、DiaryPageScreen `safeDrawing` / `.imePadding()` 全部保留。显示规则、目标日期、one-shot `startInWrite`、QuickWrite 直达编辑 / 普通入口阅读、Home 日历几何与 morph 数学、DiaryPageViewModel 均未改。
- **回归防线（+5 tests，suite 数不变）**：`QuickWriteFabTest` +1（BottomEnd、16dp 右/底边距、宽度 < 屏宽 70%、≥48dp）；`HomeQuickWriteFabTest` +3（月、周、840×420 宽屏分栏：紧凑边界 + 内容视口铺到底部）；`DiaryReadScreenTest` +1（阅读列表 FAB 边界 + `LazyColumn` 视口铺到底部）。反向验证（临时改动已还原）：给 FAB 临时加 `fillMaxWidth()` 时 5 个新布局用例全部失败；仅恢复旧视口 band 时月/周/分栏/阅读 4 个视口断言失败（月视口底 712dp / 内容区底 800dp），确认能抓住本次 bug。
- **验证**：`./gradlew :app:assembleDebug :app:testDebugUnitTest --console=plain` → **BUILD SUCCESSFUL**；**108 suites / 837 tests / 0 failures / 0 errors / 0 skipped**（原 832 + 5）；`./gradlew :app:testDebugScreenshotTestDefaultTestSuite --rerun-tasks --console=plain` → **9 suites / 52 tests / 0-0-0（52/52）**；`python3 tools/verify_docs.py` PASS；`git diff --check` 0。
- **截图**：before 52 → after **52**；**12 张更新**（`home_month_*` 5、`home_split_wide`、`home_week_light`、`diary_read_*` 5）、**40 张逐字节不变**，无新增/缺失；变化仅在原底部 band 区域，按钮像素位置/尺寸/颜色/圆角/阴影/label 不变。逐张审查 light/dark/HC/2.0/reduce/week/split/read-wide：按钮无裁切、无系统栏/底部导航遮挡、label 完整；内容按真正悬浮从按钮下方经过，旧全宽空白带消失。refs 与 evidence `after/` 逐字节一致。
- **证据/文档**：新增 [quick-write-fab-fix-report.md](quick-write-fab-fix-report.md) 与 [quick-write-fab-fix-diff/](quick-write-fab-fix-diff/)（before 52、after 52、diff 12、`diff-stats.json`、`preview-hashes.txt`、`before-sha256.txt`、`after-sha256.txt`、`diff-sha256.txt`、`reference-after-sha256.txt`、`SHA256SUMS.txt`；reference manifest SHA-256 `14f99cb613165b805107be4e06feecda2d890b1c6e80fced2d218fbd66f22189`，证据总 manifest `74d796dc8298fcbb0e8fd8db498f6ce8458b8b0ba7556948f481df57eb486f48`）；更新 [c6-6-quick-write-fab-report.md](c6-6-quick-write-fab-report.md) 修正说明、[ROADMAP-3.0.md](ROADMAP-3.0.md)、`docs/screens/home.md`、`docs/screens/diary.md`。
- **提交**：`595ae1d73acd67d568cfe2153a698aaeb3185c8c` — `fix(quick-write): make quick write button compact and floating`（代码、测试、12 refs、证据/报告、c6-6 修正、home/diary 文档、ROADMAP）；随后本 `chore: update refactor state`（仅 STATE）。
- **状态**：修复已完成并提交；**3.0.0 仍是已发布版本，3.0.0 之后为待发布修复；未改版本号、未打 tag、未打包或上传**；无进一步自动发布。`python3 tools/verify_docs.py` PASS；`git diff --check` exit 0；提交后工作区干净。

## 3.0.0 后待发布修复：设置页移除 Advanced 折叠并精简存储（已完成）

- 2026-12-27：按用户指示执行设置页纠正；开工确认 HEAD `a70660eb5bd80b5104a1b4a84c1117d3aa766c8e`、工作区干净（`main...origin/main [ahead 2]`），最新发布仍为 **3.0.0 / v3.0.0**。长期规则先写入本文件“长期约定 — 设置页不折叠、不藏项”、[c-design-direction.md](c-design-direction.md) §1.3 与 [docs/screens/settings.md](../docs/screens/settings.md)：设置项不使用折叠、展开或二级菜单，所有设置项直接显示在一级列表；不需要给用户看的内容实际删除，不藏起来。
- **移除**：`Advanced` 行、`ExpandableRow`、`advancedExpanded` / `rememberSaveable` 展开状态、`SettingsIcons.advanced`、`settings_advanced` / `_sub` / `_expanded` / `_collapsed` 中英资源；Settings 的更新源参数/映射/诊断行与 7 个 `update_source_*` 中英资源；下载进度通知的 `source` 形参 / `sourceLabel` 与来源文案（Worker 内部仍保留 `activeSource`、`progressData` 与 `onSource` 回退切换）；存储分类明细 `settings_storage_sub` 与仅服务该明细的 `ValueRow.subMaxLines`。删除 `C65SettingsPreviews.kt`、`settings_advanced` / `settings_advanced_font_scale_2` 两张 reference 与空目录。
- **保留 / 改法**：更新镜像凭证改为普通 `ValueRow`，直接放在“检查更新”下方，点击仍走原 `MirrorAuthDialog`；`update_mirror_auth_*`、`mirrorAuthConfigured`、保存/清除与备份口令加密/恢复流程不变。检查更新仍显示状态/版本但不显示来源；更新完成/确认对话框不显示来源。存储行只在 sub 显示一次 `settings_storage_total`（`Total X` / `共 X`），value 为空；`StorageUsage.databaseBytes/imagesBytes/backupBytes/totalBytes` 与测量、孤儿图清理、数据库统计、`StorageUsageTest` 全部保留。设置读写、备份/导入、权限、提醒、更新检查/镜像回退/下载校验行为未改；`UpdateSource` / `UpdaterUiState` 内部来源仍供回退与诊断使用。
- **测试**：删除旧 `SettingsAdvancedCopyTest.kt`（3 tests），替换为 [SettingsSimplifiedCopyTest.kt](../app/src/test/java/com/cov/justdiary/ui/settings/SettingsSimplifiedCopyTest.kt)（5 tests）：中英文均无 `Advanced`/`高级`、无展开状态、无更新源标题/来源值进入可见文本、contentDescription 或 stateDescription；镜像凭证直接可见可点击；存储只出现一次总大小且无 Images/Backups（中文图片/备份）明细；下载通知正文无来源。`SettingsRowsA11yTest` 两项保持通过。
- **验证**：`./gradlew :app:assembleDebug :app:testDebugUnitTest --console=plain` → **BUILD SUCCESSFUL**；**108 suites / 839 tests / 0 failures / 0 errors / 0 skipped**（837 − 3 + 5，suite 数不变）；`--rerun-tasks` 复验同样结果且 **29 条 warning（与既有基线一致，不新增）**；截图 validate `--rerun-tasks` → **8 suites / 50 tests / 0-0-0（50/50）**（C65 预览移除后 suite 9→8）；`python3 tools/verify_docs.py` PASS；`git diff --check` 0。
- **截图**：before 52 → after **50**；**4 张更新** = `settings_light` / `settings_dark` / `settings_font_scale_2` / `settings_high_contrast`；**2 张删除** = `settings_advanced` / `settings_advanced_font_scale_2`；**46 张逐字节不变**；无新增、无范围外 diff。变化只在 Data/About 区域（存储只留一次总大小；镜像凭证直接显示；Advanced/更新源移除后的重排）；逐张审查 light/dark/HC/2.0 无裁切、无重叠。证据：[settings-simplify-fix-diff/](settings-simplify-fix-diff/)（before 52、after 50、diff 4、`diff-stats.json`、`preview-hashes.txt`、`before-sha256.txt`、`after-sha256.txt`、`diff-sha256.txt`、`reference-after-sha256.txt`、`SHA256SUMS.txt`；reference manifest SHA-256 `5261da50a40ea88f13aba552f39caa4fff30eb5d28a8f0ba88d58871e87a7155`，证据总 manifest `941b4b96b7eab30c18fbe0977a7cb12c383edfb33364660e5951306426cca512`）；报告 [settings-simplify-fix-report.md](settings-simplify-fix-report.md)。
- **文档**：`docs/screens/settings.md`、`docs/update-source-mirror.md`、`docs/release.md` 更新当前结构、入口与验证说明；README 无 Advanced/更新源展示描述，未改；[c6-5-settings-copy-report.md](c6-5-settings-copy-report.md) 标注该报告 Advanced 方案已被撤销；[c-design-direction.md](c-design-direction.md) 增加 §1.3 长期规则、§14 注与 §18 实施记录；[ROADMAP-3.0.md](ROADMAP-3.0.md) 新增本修复条目。
- **提交**：`72f1d26c9c88c6380af6948ddf953665087e1f3d` — `fix(settings): remove advanced fold and simplify storage`（代码、测试、4 refs 更新、2 refs + 旧预览删除、证据/报告、docs、c-design、ROADMAP、c6-5 注）；随后本 `chore: update refactor state`（仅 STATE）。
- **状态**：设置页纠正完成并提交；**3.0.0 仍是已发布版本，QuickWriteFab 与设置页纠正均为待发布修复；未改版本号、未打 tag、未打包或上传**。`python3 tools/verify_docs.py` PASS；`git diff --check` exit 0；提交后工作区干净。

## 3.0.1 补丁：组件共享、无障碍收尾与清理（已发布）

- 2026-12-27：按用户指示完成 3.0 路线图遗留 D1、D3–D8 组件共享、B6 无障碍 / 大字号项与可选清理，并统一打 3.0.1 补丁发布。开工 HEAD `c8b1da5`；最新发布仍为 3.0.0 / v3.0.0。D9 / D10 仍不合并。
- **组件共享**：新增 `DiaryCardShell`（D1）并接入 DiaryCard / DayBlockCard / FootprintCardSlot / LocationCard（DayBlockCard `contentPadding=0` 保留内部 12dp；LocationCard 高对比保留旧宽与旧 contentBorder 色）；新增 `JustDiaryAlertDialog`（D3，13 处调用点；高对比加 1.5dp 强描边）；`EmptyState` 扩展并删除 `DayEmptyState`（D4）；新增 `Modifier.iconActionSemantics`（D5，格式栏段落菜单与 FormatButton 最小安全接入）；新增 `FilterChipOption`（D6，Search 两处与 DateRangeSheet 快选）；新增 `AppSnackbarHost` / `showActionSnackbar`（D7，三处宿主不改位置与 insets，首页未来日与编辑器定位失败四处改用动作通道，默认 Indefinite）；DateFormats 增加短星期 / 短月份并让 FootprintCards 委托（D8）。正常字号外观除已通过的截图 diff 外保持不变。
- **无障碍 / 大字号**：FormatButton 宽 40→48dp，新增 `VisualDiameter=40dp`；测试每个控件宽高 ≥48、总宽 ≤450dp，窄屏继续横向滚动；单图最小高 40→48dp；`MIN_CELL_H` 44→48dp，矮分栏由月流滚动承载；MonthFlowLabel 显式 lineHeight = 带高 + 3dp、CalendarWeekdayHeader lineHeight = 条带高度（1× 不变，2.0× 不再溢出）；年历标题 heading + 生肖独立语义、月流隐藏标题 `clearAndSetSemantics`；阅读条目卡自定义动作补“选择”（`read_select_action`）；图片预览补放大 / 缩小 / 重置动作、百分比状态描述，`previewZoomedScale` 1.5× 步进；两处对话框双按钮 Row 改 FlowRow；`AppSnackbar` 在 fontScale ≥1.5 且有 action 时换行，修复 2.0× 关闭按钮压住正文 / 动作消失；对话框与 Snackbar 高对比 1.5dp 强描边（Snackbar 描边在 12dp 留白内）；新增 6 张 2.0× / 高对比 dialog+Snackbar 预览。**AnchoredMenu 初始焦点 / 背景隔离不强改**（同窗口为保 IME，需真机评估）；TalkBack、真实高对比、动态色、系统大字号真机验证仍 pending。
- **清理**：删除 BrandSeed、ShareLayout.headerFooterOnlyHeight、CalendarLayout.circleCenterY、DateUtil.dayOfWeekAt/referenceTime/ISO_DATE、DiaryCards.fromPart、DateFormats.blockStartLine/dateOnlyFor/dayStartLabel 及 6 KEY / 12 条资源与旧测试、SELECT_DAY_KEY_OF_DIARY、ImageShareRenderer.BRAND_NAME、BackupService 的备份 / 图片扩展名别名、ReleaseDownloadWorker 的通知与旧输入键别名、ReminderScheduler.CHANNEL_ID/buildReminderNotification、CalendarDayGrid.LUNAR_PROBE_TEXT、YearMonthMorph.FLOW_LUNAR_FONT_REF、UpdateManifest 四个转发 wrapper、旧 fullMonthGridRect 重载；移除 setComposingForTest（测试改用真实 updateComposition）、TypeSize.editorLadder、顶层 JustDiaryTypography（测试用 justDiaryTypography(1f)）、SettingsViewModel.runImport（测试走 onImportModeChosen）与顶层 buildReminderNotification（测试用 ReminderNotifier 版本）；UpdateUrlPolicy 转发测试改直调、ReminderScheduler.CHANNEL_ID 测试改 ReminderNotifier。保留 TH-01/03/06 seam、typealias、兼容入口与 Lunar.clearCache；EditorLine.imageSrc 与 Home 回调默认值按低优先暂不处理。
- **验证**：`./gradlew :app:assembleDebug :app:testDebugUnitTest --rerun-tasks --console=plain` → **111 suites / 842 tests / 0-0-0**（相对 3.0.0 后基线 108/839；新增 YearCanvasA11yTest、ImageZoomA11yTest、SnackbarSupportTest）；**29 条既有 warning（不新增）**；截图 validate `--rerun-tasks` → **9 suites / 56 tests（56/56）**；verify_docs PASS、git diff --check 0、发布器工具单测 4 PASS、schema/backup 脚本 PASS。
- **截图**：3.0.0 基线 50 → **56**；40 张逐字节不变；10 张更新（DiaryFormatBar light/dark、CompactMonthTitle 2.0×、HomeMonth 2.0×、HomeSplitWide、Editor light/dark/2.0/HC/wide）；6 张新增（DialogImportMode 2.0×、DialogExportPassphrase 2.0×/HC、DialogImportCredentials 2.0×、Snackbar 2.0×/HC）。月流 2.0× 的 Oct 小标题不再被切，Snackbar 2.0× 正文与动作不再重叠；无裁切 / 重叠的意外。证据 [a11y-refactor-3.0.1-diff/](a11y-refactor-3.0.1-diff/)（before 50 / after 56 / diff 10 / new 6、diff-stats、before/after/diff SHA-256），报告 [a11y-refactor-3.0.1-report.md](a11y-refactor-3.0.1-report.md)。
- **提交与发布**：代码 / 测试 / refs 提交 `80ced7f refactor: unify components and complete accessibility cleanup`；版本、release notes、README / docs/release、报告与证据、ROADMAP / c-design 提交 `f0964ed chore(release): 3.0.1`（versionName 3.0.1 / versionCode 26）；tag `v3.0.1` → `f0964ed`；main 与 tag 均已推送 origin。
- **发布结果**：首次 `./gradlew publishRelease -PnotesFile=docs/release-notes/3.0.1.md` 完成 test / assembleRelease / bundleRelease 后，preflight 因短暂构建文件报 “Working tree is not clean”（无上传：update.json 仍 3.0.0/25、GitHub v3.0.1 不存在）；工作区恢复干净后按文档允许的 `python3 tools/publish_release.py --notes-file docs/release-notes/3.0.1.md --skip-tests --skip-build` 重试成功。APK **4,712,948 bytes / SHA-256 `e0c6175db78d4a8aca6551a7d0da2da731f8049d1540f41a2dc45b24f1bb8b22`**；AAB 6,944,624 bytes / `9babcc5425b1eb6a0497b8bc13f04364180a74e320da16aab73b15df533a771d`；签名证书与 2.0.10 / 3.0.0 相同（`885ef7dd…9dcb9`）。V4 签名 GET 核对 4,712,948 bytes / SHA；GitHub Release v3.0.1 资产 size / digest 匹配；最后上传 update.json（3.0.1 / 26，manifest SHA-256 `196263f1a2e1ea5ad8bfee14116a86063348cc6c18a041f3f9bfd2cf288f913d`，Cache-Control no-cache；公开字节 == 本地清单）。APK 直链 https://justdiary-updates-android.oss-cn-hangzhou.aliyuncs.com/justdiary/apk/JustGDiary-3.0.1.apk ；update.json https://justdiary-updates-android.oss-cn-hangzhou.aliyuncs.com/justdiary/update.json ；GitHub https://github.com/SeanCSLegion/JustGDiary/releases/tag/v3.0.1 。验证记录提交 `5a95afd docs: record successful 3.0.1 automated publish`（release-verification、update-source-mirror 状态 / 待办、报告）。
- **Manual pass 仍 pending（真机）**：3.0.0 → 3.0.1 应用内检查更新（确认“更新镜像凭证”直接在“检查更新”下方）与下载 / 校验 / 安装；3.0.1 组件 / 无障碍修复的 TalkBack、真实高对比、动态色、大字号、reduce motion 真机体验；3.0.0 与 2.0.10 的 carry-over 真机项也未写成通过。**未触碰 AnchoredMenu 焦点**，留真机评估。
- **状态**：3.0.1 已发布到阿里云 OSS 镜像与 GitHub，update.json 指向 3.0.1 / 26；Manual pass pending。无进一步自动发布。`python3 tools/verify_docs.py` PASS；`git diff --check` exit 0。

## Expressive 3.1.0：设置页改版、主导航与主题基础（已发布）

- 2026-12-27：按用户确认的 Material 3 Expressive 方向，先完成设计记录与新的底部导航，再实现设置页改版并发布 **3.1.0 / 27**。设计母本 [expressive-design-system.md](expressive-design-system.md)、设置页设计 [expressive-settings-design.md](expressive-settings-design.md) 与 design-proposal 图稿（字体目录未提交）一并入库；母本 §10.12、§14、§16 记录主导航与落地索引，维护文档 `docs/screens/settings.md`、`docs/landscape-and-foldables.md`、`docs/app-current-state.md` 同步更新。
- **实现**：`JustDiaryShapes` 扩到 8 个形状角色；fallback 色板补全品牌蓝 primary / berry secondary / teal tertiary / error / 中性表面；主题显式使用 `MotionScheme.expressive()`；新增 `JustDiaryExpressiveType`、`JustDiaryExpressiveColors`、`PageSunMark`。`SettingsBody` 改为 Hero + 7 张 Expressive 卡片（宽屏 720dp 内容列），选项/时间/导入方式/口令/镜像凭证统一为底部 sheet，导入结果与更新结果使用 ResultDialog，`BusyOverlay` 支持 hint 与 reduce-motion 静态环。`RootScreen` 接入 `ExpressiveNavigationBar`（悬浮胶囊、4 个固定 Tab、primaryContainer 选中胶囊、弹簧指示器；2× 标签 autoSize）。
- **无障碍**：彩卡 supporting 文本对 fallback 浅/深色均 ≥ 4.5:1（`SettingsCardContrastTest`）；行值在 fontScale ≥ 1.5 下移；结果统计在 2× 改整行；Sheet 40dp close 视觉圆保留 48dp IconButton 目标；导航四项 Tab 语义与点击切换有 Compose 测试；大字号下 Hero 品牌 pill 省略版本后缀避免裁切。
- **验证**：`115 suites / 850 tests / 0-0-0`；截图 `10 suites / 67 tests（67/67）`（56 → 67）；`verify_docs`、`verify_sqlite_schema`、`verify_backup_contract` PASS。新增截图覆盖设置页中文 / 2× / 高对比、导航 light / dark / 高对比 / 2×、导入结果 light / 2×、2× 镜像凭证与更新面板、忙碌遮罩 light / 2×；既有基线因 fallback 色板与 Expressive 主题变化更新。
- **提交与发布**：功能、测试、截图与设计记录提交 `3254bdd feat: redesign settings and navigation with Material 3 Expressive`；版本 / README / docs/release 提交 `1a3acec chore(release): 3.1.0`（tag `v3.1.0` 轻量标签 → `1a3acec`，main 与 tag 均推送 origin）。首次 `./gradlew publishRelease` 完成 test / assembleRelease / bundleRelease 后，publisher preflight 报工作区瞬时脏（无上传）；`--skip-tests --skip-build` 的第一次重试因该 shell 无 Java 在 verify 阶段失败（无上传）；带 `JAVA_HOME` 与 `$JAVA_HOME/bin` PATH 重试成功。APK **4,766,140 bytes / SHA-256 `38cc98543abd5b252a399e75bc771113a299d30187c031b5180a9db1907846cc`**；AAB 7,046,995 bytes / `1b9a0a224d13caeda8405f7fd4f49e10c64a3b5fd03af02a16e4fdad8a7a212e`；签名证书与 2.0.10 / 3.0.0 / 3.0.1 相同（`885ef7dd…dcb9`）。OSS V4-signed GET、GitHub Release v3.1.0 资产 size/digest、最后上传的 update.json（3.1.0 / 27，manifest SHA-256 `14753afc270048bc9a5b7f60ca4351387c52959ce76b0582b3fe91fc91a8fea6`，Cache-Control no-cache，公开字节 == 本地清单）均由发布器验证。完整记录见 [release-verification.txt](../docs/ui-audit/3.1.0/release-verification.txt) 与 [发布说明](../docs/release-notes/3.1.0.md)。
- **状态**：3.1.0 已发布到阿里云 OSS 镜像与 GitHub，update.json 指向 3.1.0 / 27；真机 3.1.0 检查更新、TalkBack、真实高对比 / 动态色 / 2× / reduce-motion 抽检仍 **pending**，未写成通过。`python3 tools/verify_docs.py` PASS；`git diff --check` exit 0；提交后工作区干净。

## 搜索页 Expressive 设计（设计已确认，未实现）

- 2026-12-27：按用户“接下来进行搜索页的设计，但不要改代码，还是设置页类似的思路”的要求，完成 [expressive-search-design.md](expressive-search-design.md)、[design-proposal/README.md](design-proposal/README.md) 搜索章节、母本 §2/§12/§15/§18，以及 11 张搜索图稿和 3 个 HTML/CSS 源文件（`design-proposal/search-expressive.*`、`search-expressive-date-sheet.html`）。方向是 **SearchHero 入口 → 紧凑搜索模式**：Hero 只在无生效条件、搜索框未聚焦、字号正常且非宽屏时出现；进入搜索后保留渐变顶栏和同一个搜索框（后续复核收紧为完整收进栏内），标题仅保留语义；结果计数、高亮（`secondaryContainer` + 加粗）、独立的开始/加载/加载更多/无结果/错误/索引准备状态、共享日期面板外衣均已定义。设计图紫色为动态取色示例，实现只走主题角色/fallback；PageSun 用固定品牌插画色。
- **2026-12-27 复核收紧**：用户指出紧凑顶栏与搜索框叠压的问题并确认“只保留展开态 Hero 的叠压”。已把紧凑态改为**搜索框完整收进渐变顶栏**，与宽屏顶部 bar 同构（同一渐变、32dp 底角、4dp/14dp 垂直留白）；只有展开态 Hero 保留 30dp 叠压。重新渲染全部受影响搜索图稿与日期面板，同步更新 [expressive-search-design.md](expressive-search-design.md) §3/§4/§8/§12/§13、design-proposal README、母本 §18 与顶部状态。仍是设计-only，无应用代码/测试/版本改动。
- **范围**：只改设计记录与图稿。未修改应用源码、资源、版本号、release notes、测试或截图基线；未构建、未重新打包、未打 tag、未上传。已发布的 3.1.0 APK 与当前 main 的搜索实现保持原样。
- **共享边界（2026-12-27 复核纠正）**：`DateRangeSheet` 当前实际只由 `SearchScreen` 调用；组件注释里的“与足迹共用”不是当前代码事实。仍保留共享组件边界和 `onQuickPick`/`onApply`/`onClear`/`onDismiss` 回调语义，不再声称外衣会同时改变足迹页。后续实现不改 `SearchViewModel`、`SearchFilters`、`SearchHistoryStore`、FTS/分页/取消逻辑。Search 顶部沉浸需要后续把该页纳入安全区 opt-in（本次未改 `AppTab`/`RootScreen`）。
- **后续确认**：2026-12-27 已按用户逐项选择确认；见下方“搜索/足迹逐项确认”记录与 [expressive-search-design.md](expressive-search-design.md) §11/§12。设计状态已改为“设计已确认，未实现”。
- **验证**：设计图 10 张 1081×2343（393×852@2.75×）+ 宽屏 2310×1155（840×420@2.75×）；`python3 tools/verify_docs.py` PASS；`git diff --check` exit 0；字体目录未提交。提交为设计-only。

## 足迹页 Expressive 设计（设计已确认，未实现；全部卡片自定义取消）

- 2026-12-27：在搜索页顶栏复核完成后，按用户“开始设计足迹页、所有卡片重新设计、取消自定义排列和自定义大小、由设计固定最合适的大小和位置”的要求，完成 [expressive-footprint-design.md](expressive-footprint-design.md)、[design-proposal/README.md](design-proposal/README.md) 足迹章节、母本 §2/§5.2/§10.13/§12/§15/§19，以及 6 张足迹图稿和 [footprint-expressive.html](design-proposal/footprint-expressive.html)/[footprint-expressive.css](design-proposal/footprint-expressive.css)。方向是 **固定编排的写作旅程数据页**：FootprintHero（与设置/搜索同源渐变、PageSun、64sp 标题、新支持句）→ 唯一焦点「累计」→ 连续记录 + 月度之最 → 写作时段 + 星期分布 → 最近 12 个月。六张卡固定顺序、列宽与基准高度：4/4×260、2/4×252×2、2/4×286×2、4/4×280；不再提供用户排序、尺寸、显隐或恢复默认；卡片不可点击。
- **用户确认**：先确认取消排序与尺寸，随后在明确选择中确认**连隐藏/显示也取消**，即移除整个自定义入口与编辑态、卡片拖拽/缩放手势、已隐藏卡片区与恢复默认；后续实现还应移除 `FootprintLayoutStore`/本地布局状态及其资源。布局只在本机、不随 `.jdiary`，旧键不影响数据。当前应用仍保留旧自定义 UI，本轮未改代码。
- **卡片与数据**：累计卡用 primaryContainer/focusContainer 焦点与 `metricDisplay` 主数字，显示 totalDays 及原默认/放大态才有的次要统计（去重地点、本月片段、日均字；本月天数移到 12 个月头部 pill）；连续卡用 tertiaryContainer、当前/最长与 28 天实心/空心日格；月度之最用 secondaryContainer 与最高/最低/覆盖/月均；写作时段/星期/12 个月用白卡、图标头、圆角轨道与峰值色（时段固定 8 个 3 小时桶）。统计字段、聚合口径、格式化与周起始/语言设置全部沿用 `WritingStats*`，没有新数据字段。
- **设计新增**：共享数据字号 `metricDisplay` 58/52/900、`metricFocus` 48/44/900 已获确认（已记入母本 §5.2，代码未实现）；新文案 `footprint_tagline`、`footprint_time_most` 全部采用；新增图标 `insights`、`local_fire_department`、`emoji_events`、`calendar_view_week`（其余复用现有 icon）。空数据态保留六卡、零值/空心/`footprint_empty_chart`，不加 CTA。重新聚合沿用旧值与现有重建语义。
- **范围/验证**：只改设计记录与图稿，未改应用代码、资源、版本号、release notes、测试或截图基线；未构建、未打包、未上传。图稿：`footprint-expressive-{viewport,full,dark-viewport,dark-full,wide,empty}.png`（首屏 1081×2343、完整页 1081×3740、英文宽屏 2310×3740）。浅/深色、宽屏、空态已目视检查；设计源额外用 360dp 英文检查换行与卡片等高增长（页面由 1360 增高至约 1419dp，不裁字）。`fontScale≥1.5` 的单列适配与 2× 未单独出图，按规范记录。`python3 tools/verify_docs.py` PASS；`git diff --check` 退出码 0；字体目录未提交。

## 搜索/足迹逐项确认与全页品牌 pill（设计同步，未实现）

- 2026-12-27：用户逐项确认了搜索/足迹的剩余选择。搜索：紧凑态只留渐变顶栏与搜索框（隐藏可视标题、品牌 pill、PageSun，标题保留 heading 语义）；宽屏顶部标题+搜索框、左栏只筛选且 320dp；结果计数移到结果标题行且仅 `total > 0` 显示；三条新文案全部采用，日期面板副标题采用；日期面板使用新外衣、关闭按钮、副标题；输入框非空时即使失焦也保持 compact。足迹：固定 bento 顺序/列宽/基准高度；写作时段固定 8 个 3 小时桶并保留半宽卡；本地化/大字号下成对卡等高增长，`fontScale ≥ 1.5` 或内容宽 <320dp 时整行单列；新增 `metricDisplay` 58/52/900、`metricFocus` 48/44/900；新增四个图标；两条新增文案全部采用；空数据保留六卡、零值/空心与现有提示，不新增 CTA。搜索/足迹文档状态已改为“设计已确认，未实现”，确认结果、Hero/失焦/响应式/数据字号/图标/空态与清理边界见各自规范 §11–§14。
- **品牌 pill**：用户确认**所有页面统一为“页面图标 + JUSTDIARY”、不带版本**。已把设置页设计源 `settings-full.html` 的 Hero overline 改为 `settings` 图标 + `JUSTDIARY`，重新渲染全部 18 张 `settings-expressive-*.png`：浅/深首屏与底部弹层/对话框/忙碌遮罩仍为 1081×2343，浅/深完整页为 1081×5258；导航图一并重渲。设置页设计规范、搜索/足迹设计规范、母本 §5.2/§10.1/§14 与设计图索引同步。3.1.0 当前设置页代码仍由 `settingsVersionBadge` 生成版本后缀，代码未改；关于卡中的完整版本与更新说明占位未动。
- **历史纠正**：`DateRangeSheet` 实际只有 `SearchScreen` 调用（足迹页面没有日期范围面板）；搜索/足迹设计、母本与图稿索引已去掉“搜索/足迹共享，外衣同时生效”的旧表述，保留组件的回调语义。搜索/足迹/设置设计文档和品牌 pill 均为设计-only，未改应用代码、资源、版本、release notes、测试或截图基线。
- **状态**：搜索、足迹“设计已确认，未实现”；全页品牌 pill 仅设计源/图稿已同步，代码未实现；已有 `v3.1.0` / `main` 代码与已发布 APK 保持原样。

## 首页小改与日记页大改 Expressive 设计（设计阶段记录；已实现）

- **状态更新（2026-12-27）**：本节保留设计阶段（基线 `962a04f`）的记录；用户随后确认首页 DayPanel 底部 CTA 移除（A）与 DayCover 64sp 完整封面（A），实现、测试、截图与验证见本文件末尾“首页与日记页 Expressive 实现（已完成，待提交 / 推送）”。
- 2026-12-27：用户要求继续收尾后设计首页与日记页：首页只做小调整且**不改变月/周/年三态的基本逻辑与切换动画**；日记页大调整但以写日记为本、不过度装饰；所有界面更统一；**悬浮的“继续写日记”只在首页，日记页移除**。已完成 [expressive-home-design.md](expressive-home-design.md)、[expressive-diary-design.md](expressive-diary-design.md)、[design-proposal/README.md](design-proposal/README.md) 首页/日记章节，以及母本 §2/§5.2/§8/§9.2/§10.11/§10.14/§12/§14/§15/§20/§21。
- **首页方向**：安静日历、清晰落笔。两枚顶栏胶囊统一为同款 `primaryContainer` tonal（44dp 视觉 / 48dp 触控，Today 保持无日历图标）；“有日记”改为 secondary 短墨条；DayPanel 使用 16dp/12dp 纸卡与 24dp 时间胶囊；新增 64dp HomeWriteFab（28dp 圆角、48dp 主色编辑圆章，标签沿用 `index_write`/`index_continue_write`，仅首页可选当天、非 morph 时显示，大字号退为图标）。日历几何、`HomeViewMode`、`HomeMotion`/600ms morph、分栏阈值、白纸日历/无迷你月底、底部导航均不改，不加 PageSun 或日历背景渐变。**待拍板**：移除首页 DayPanel 中与 FAB 重叠/重复的底部写作 CTA（有内容与空日两处），让 FAB 成为唯一首页写作入口；卡片点击阅读不变。此唯一产品级取舍待用户确认后再实现。
- **日记页方向**：阅读像翻开一天，编辑像一张安静的纸。阅读使用 28dp DayCover 日期封面（主题角色派生渐变、64sp 日号复用 `heroDisplay`，右上仅当天 Today，下方现有首条时间 + `read_hero_segments`，不新增文案/字体/图标/PageSun/品牌 pill），白色条目标签与不变正文几何；顶栏圆形 tonal 按钮 + 现有“写日记”胶囊；“写日记/继续写日记”底部 CTA 保留。阅读/编辑卡片沿用 16dp 圆角、12dp 内边距、0dp 阴影、660dp 内容列；编辑器不出现 DayCover，顶栏下仅一行现有 dayTitle 日期上下文，纸张改白、保存改主色圆形，格式栏保持顺序/56dp 高/8dp 边距/水平滚动，只去掉默认常驻粉色样式块。输入、选区、IME、草稿、跨日、只读、保存/定位/图片失败与格式动作均不改。
- **FAB 清理与入口**：日记路由移除 FAB 及其列表 clearance/测量/调用；共享组件保留给首页。日记阅读顶部写入口与底部 CTA 数量不变；不新增第三个入口。首页待确认项见上。
- **设计源/图稿**：新增 `home-expressive.html/.css` 与 `diary-expressive.html/.css`；新增 13 张 PNG —— `home-expressive-{month,week,year,dark-month,wide}.png`（手机 1081×2343，宽屏 2310×1155）、`diary-expressive-{read-light,read-dark,read-empty,read-select,editor-light,editor-dark,read-wide,editor-wide}.png`（手机全部 1081×2343，宽屏阅读 2310×1155、宽屏编辑 2310×1650）。手机首页图包含 3.1.0 dock 作为定位上下文；宽屏首页图省略 dock；日记图无 dock。紫色/日期/内容均为样张示意；字体目录不提交。
- **验证**：`python3 tools/verify_docs.py` PASS；`git diff --check` 退出码 0；逐张目视检查浅/深色、空日、多选、宽屏、编辑场景。视口边缘的长内容按滚动截断；悬浮 FAB 与底部条目重叠是既有浮动控件行为，并已按 clearance 允许滚动避开，没有重复的文字按钮。设计-only，未改应用代码、资源、版本号、release notes、测试或截图基线；未构建、未打包、未上传。**待评审**：首页 DayPanel CTA 去留、DayCover 64sp 日期封面强度（备选 40sp `pageDisplay`）；其余按记录中的设计默认。

## 首页与日记页 Expressive 实现（已完成，已提交）

- 2026-12-27：按用户要求在已确认设计基线上实现首页与日记页；开工确认 `git status --short --branch` 为干净的 `## main...origin/main`，HEAD **`962a04f`**（`docs: add Expressive home and diary page designs`）。先读完 `AGENTS.md`、两份页面设计、设计母本 §10.14/§20/§21、`docs/screens/home.md`、`docs/screens/diary.md` 及相关源码 / 测试。用户明确选择：**首页 DayPanel 底部写作 CTA 移除（A，仅保留 FAB）；DayCover 保持 64sp 日号（复用 `heroDisplay`）与完整封面（A）**。设计文档状态按这两项确认更新。
- **范围**：仅首页、日记页，以及两页共用的纸卡、时间胶囊、写作 FAB 外观；搜索、足迹、设置页品牌 pill 均未实现。未改数据模型、持久化、备份、通知、权限、设置语义、搜索 / 日期范围逻辑；未改 `HomeViewMode`、三态状态机、切换触发 / 取消、预测性返回、`HomeMotion` / 600ms morph 时长 / 曲线、`CalendarLayout` 几何、月流滚动物理、分栏阈值、`CalendarCanvas` / 月流 Canvas 几何；首页未加整页 Hero、PageSun 或日历背景渐变；年历迷你月仍无卡片底。未新增可见文案、字符串资源、字号角色或图标；版本号、发布说明、tag 与已发布 APK 均未改。
- **共享层**：`AssistPill` 新增 `Tonal`（44dp 视觉 / 48dp 触控，Today 38dp 紧凑）与 `primaryContainer` / `onPrimaryContainer`；`DiaryCard` 支持 `color` 纸面语义色；新增 `DiaryTimeChip`（24dp 最小高度、`surfaceContainerHigh`、现有 `schedule` 图标，大字号自然增高）；`PrimaryCtaButtonShapes` 支持传入静息形状，首页胶囊复用按下 / reduce 规则；`QuickWriteFab` 改为仅首页的 `HomeWriteFab`（64dp、28dp 圆角、48dp 主色编辑圆章、15sp/700 现有角色、大字号 / 宽度不足回退 64dp 图标并保留标签）。`DiaryCardShell`、`EditorTypography`、`ReadLayout`、`ShapedPressFeedback` 与既有主 CTA helper 继续复用。
- **首页**：顶栏两枚胶囊与 DayPanel 紧凑 Today 同款 tonal；日历“有日记”改为 `secondary` 短墨条（选中日 `onPrimary`），月 / 年大标题字重 800，自绘 / morph 调用点同步同名画笔；DayPanel 条目改用 16dp / 12dp 共享纸卡 + 时间胶囊；按 A 移除有内容与空日的底部写作 CTA 并清理对应 `onWrite` UI 链路；`HomeWriteFab` 仅首页显示，可见性仍复用 `homeQuickWriteFabVisible`，列表 / 月流 clearance 与 Snackbar 抬高保留。`HomeWriteFab` 通过实际标签测量决定图标回落，标签测量节点不进入语义树。
- **日记**：新增 `DayCover`（28dp 圆角、主题三容器渐变 / 高对比纯 `primaryContainer` + 1.5dp 边界、64sp 现有 `heroDisplay`、年月 / 大日号 / 星期 / 农历 / Today / 首条时间 + 片段数；`clearAndSetSemantics` + heading，大日号不重复朗读）；阅读页改 `page` 底、`quietCard` 纸卡、共享时间胶囊、空日白纸与 56dp 主色底部 CTA；顶栏改返回 / 搜索 / 分享 / 写日记的 48dp 圆形 tonal 按钮 + 可回落写作胶囊；多选关闭 / 计数 / `errorContainer` 删除圆钮保留；编辑器改圆形按钮、主色保存圆、独立现有 `dayTitle` 日期上下文、`quietCard` 纸张与中性时间胶囊；格式栏保留 28dp / 56dp 几何、顺序、宽度预算与水平滚动，仅段落样式默认中性 `Tt + chevron`、展开用 `primaryContainer`，分隔线降对比。顶部写作与底部 CTA 动作 / 条件 / 文案不变，无第三个写入口。
- **FAB 彻底移除**：`DiaryPageScreen`、`DiaryReadScreen` 的参数 / 调用 / 渲染 / `diaryQuickWriteFabVisible` / 列表 clearance / 高度测量 / import 全部删除；编辑态本来不渲染 FAB，路由整体不再出现 FAB。首页 `HomeWriteFab` 仍走 one-shot `startInWrite`。
- **测试**：完整 `:app:testDebugUnitTest` → **118 suites / 860 tests / 0 failures / 0 errors / 0 skipped**。新增 / 替换：`HomeWriteFabTest`（4；标签 / 64dp / 宽度与 2.0× 图标回落 / 无障碍标签）、`DiaryTimeChipTest`（2）、`DiaryChromeTest`（3；顶栏顺序 / 48dp / 2.0× 写作回退 / 日期上下文）、`DiaryWriteEntriesTest`（1；真实日记路由无 FAB 且顶部写入口进编辑），更新 `HomeQuickWriteFabTest`、`HomeDayPanelTest`、`DiaryReadScreenTest`、`PrimaryCtaButtonShapesTest`、`RootQuickWriteNavigationTest`、`DiaryFormatBarTest` 等；删去只描述“日记页有 FAB”的旧测试并替换为“无 FAB”断言，未弱化其余断言。
- **截图**：完整 `:app:updateDebugScreenshotTestDefaultTestSuite` 后 `:app:testDebugScreenshotTestDefaultTestSuite` → **10 suites / 71 tests / 0-0-0（71/71）**。before 68 → after **71**：**26 张更新**（B2 12、C4 6、C66 1、C6Diary 7）、**3 张新增**（`home_year_light`、`diary_read_empty`、`diary_read_select`）、**42 张逐字节不变**。逐张目视审查首页月 / 周 / 年 / 分栏 / 2.0× / 高对比 / reduce、日记阅读浅 / 深 / 空日 / 多选 / 高对比 / 宽屏 / 2.0×、编辑浅 / 深 / 2.0× / 高对比 / 宽屏、DayPanel 与格式栏：未见无法解释的裁切或重叠；滚动长内容在视口边缘自然截断属于预期，FAB 仍为悬浮覆盖、靠列表 clearance 滚到底。DayCover 装饰环透明度已回调到设计样张的柔和程度；首页年态背景的极淡月流残留来自既有 `HIDDEN_ALPHA = 0.004`，本轮按硬约束未改。
- **文档**：`docs/screens/home.md`、`docs/screens/diary.md` 已更新为当前实现；`expressive-home-design.md` / `expressive-diary-design.md` 标为已实现并补实现记录；母本 §2 / §10.14 / §12 / §14 / §15 / §17 / §20 / §21 与顶部状态更新；本 STATE 记录实现与验证。
- **仍待真机 / 人工**：320dp 窄屏、键盘弹出、滚动末端 clearance、TalkBack 实际朗读与焦点、系统动态色 / 高对比 / reduce-motion / 2.0× 真机抽检；release 发布相关步骤均未执行。
- **提交与状态**：代码、测试、受影响截图与必要文档提交 **`344116e`** — `feat(ui): implement expressive home and diary pages`；随后本提交（仅 STATE）记录哈希并推送 `main`。**不升版本、不打 tag、不打包、不上传、不发布**。`python3 tools/verify_docs.py` PASS；`git diff --check` exit 0；提交前工作区状态已复核。

## 3.2.0 发布（已完成）

- 2026-12-27：用户确认本地测试通过后按 `docs/release.md` 打包上传。发布前确认 `main` / `origin/main` 在 `3952e18`、工作区干净；线上 `update.json` 仍为 3.1.0 / 27 / `v3.1.0`；签名配置、发布 RAM 凭据与 `gh` 登录均可用。按语义化版本将 [`version.properties`](../version.properties) 升至 **VERSION_NAME=3.2.0 / VERSION_CODE=28**。
- **版本与文档**：新增 [3.2.0 发布说明](../docs/release-notes/3.2.0.md)，概述首页 / 日记阅读 / 编辑器 / 无障碍与主题变化，并记录兼容性与验证结果；README 与 `docs/release.md` 当前版本改为 3.2.0 / 28，`docs/app-current-state.md` 同步首页 / 日记 / 编辑器现状。数据库 schema v6、备份 formatVersion 2、`ContentDocument` v3 不变，无新迁移 / 权限 / 依赖 / 字体。
- **发布前门禁**：版本变更后重新运行 `:app:testDebugUnitTest` 与 `:app:testDebugScreenshotTestDefaultTestSuite` → 通过；截图仍 **71/71**。提交版本与发布说明 **`0d2c197efb62e1fcef8b0b446dbc22ee63dc1a68`** — `chore(release): 3.2.0`；轻量 tag **`v3.2.0` → `0d2c197`**，与 `main` 均已推送 origin 并确认。
- **首次 `publishRelease`**：`JAVA_HOME=/Applications/Android Studio.app/Contents/jbr/Contents/Home ./gradlew publishRelease -PnotesFile=docs/release-notes/3.2.0.md` 完成 `:app:testDebugUnitTest`（up-to-date）/ `:app:assembleRelease` / `:app:bundleRelease` → PASS；发布器预检报 `Working tree is not clean. Commit the release before publishing.`，**无上传开始**。失败后确认工作区立即干净，公开 `update.json` 仍为 3.1.0 / 27 / `v3.1.0`，APK/AAB 已生成。
- **同产物重试（成功）**：按 `docs/release.md` 允许路径，带 `JAVA_HOME` 与 `$JAVA_HOME/bin` 执行 `python3 tools/publish_release.py --notes-file docs/release-notes/3.2.0.md --skip-tests --skip-build` → APK 验证、文档 / schema / 备份契约、V4 签名 GET、GitHub Release 与最后的 `update.json` 全部成功。APK **4,782,524 bytes / SHA-256 `cf5005329f293e93ac8770da9ead4bf1172a79da4a8d91c7b0eba8923371ac05`**；AAB **7,079,637 bytes / SHA-256 `a700f1d6ac9259ed1daa69a89d835a4187dd9f1d253f71c01cacfabfbc833dfb`**；签名证书 SHA-256 `885ef7ddaba8f4c17680ca92263a63bd8440b3de96667b75e91c9ab8d3b9dcb9`，与 2.0.10 / 3.0.0 / 3.0.1 / 3.1.0 相同。
- **上传结果**：APK 先上传至 OSS，再用 V4 签名 GET 核对 4,782,524 bytes / SHA-256；GitHub Release **v3.2.0** 创建，资产 `JustGDiary-3.2.0.apk` size/digest 匹配；最后上传 `update.json`（**3.2.0 / 28 / tag v3.2.0**，manifest SHA-256 `a8383f73f2132126056dbd9f41616c7b657eddbcf2ae235e8850b344e4f40bfd`，Content-Length 5035，`Cache-Control: no-cache`，公开 GET 字节 == 本地清单）。镜像 APK：https://justdiary-updates-android.oss-cn-hangzhou.aliyuncs.com/justdiary/apk/JustGDiary-3.2.0.apk ；update.json：https://justdiary-updates-android.oss-cn-hangzhou.aliyuncs.com/justdiary/update.json ；GitHub Release：https://github.com/SeanCSLegion/JustGDiary/releases/tag/v3.2.0 。
- **验证记录**：新增 [release-verification.txt](../docs/ui-audit/3.2.0/release-verification.txt)；`verify_release_apk.py` 输出 `APK verified: com.cov.justdiary 3.2.0 (versionCode 28), signed, 4,782,524 bytes`；发布后强制复跑完整单元测试 **118 suites / 860 tests / 0-0-0**；`verify_sqlite_schema.py` PASS（41 SQL 常量）、`verify_backup_contract.sh` PASS、`verify_docs.py` PASS。截图 **10 suites / 71 tests（71/71）**。
- **发布后文档**：`docs/update-source-mirror.md` 状态改为 **3.2.0 已发布，待真机验证**，并在待办中新增 3.1.0 → 3.2.0 的应用内检查更新与真机抽检项；本 STATE 记录发布结果。随后文档提交并推送 `main`（**不改版本号、不再打 tag、不重新上传**）。
- **Manual pass 仍 pending（真机）**：3.1.0 → 3.2.0 应用内检查更新与下载 / 校验 / 安装；首页与日记页 Expressive 外衣、DayCover、无 FAB 路由、编辑器 chrome、TalkBack、真实动态色 / fallback、高对比、深色、2.0×、reduce-motion、320dp 窄屏、键盘 / IME 与滚动末端 clearance；3.0.0 / 3.0.1 / 3.1.0 遗留真机项仍未完成，未写成通过。
- **状态**：3.2.0 已发布到阿里云 OSS 镜像与 GitHub；`update.json` 指向 3.2.0 / 28。无进一步自动发布。`python3 tools/verify_docs.py` PASS；`git diff --check` exit 0。

## 3.2.0 验收反馈修复（已完成，未发布）

- 2026-12-27：用户反馈三项：底部导航仍接近占满整行、没有达到预期悬浮效果；所有点击时产生或增加阴影的效果观感不佳，应删除；日记页顶部按钮在阅读与编辑模式下都应做成悬浮样式，而不是占据整行。开工确认 `main` / `origin/main` / `HEAD` 均为已发布 `3.2.0` 的 `ee2e99d`，工作区干净。本轮只做这三项验收后修复，**不升版本、不打 tag、不打包、不上传、不发布**。
- **导航（`ui/root/ExpressiveNavigationBar.kt`）**：胶囊改为内容宽度并水平居中；正常字号上限 **300dp**，`fontScale ≥ 1.3` 放宽到 **336dp**，保留 72dp 高 / 32dp 圆角 / `surfaceContainerHigh` / 1.5dp 高对比描边。仍位于 `Scaffold.bottomBar`；视觉上已是紧凑 dock，但布局上仍占底部槽位，内容不会从胶囊下方滚过。新增 `ExpressiveNavigationBarTestTag`；`ExpressiveNavigationBarTest` 增加居中与宽度上限断言。2.0× 截图渲染与旧基线相同（仍 336dp），未更新。
- **点击阴影（`HomeWriteFab.kt`、`PrimaryCtaButtonShapes.kt`、`Components.kt`）**：`HomeWriteFab` 改用 `staticButtonShapesFor(28dp)`，按下与松手形状相同，静态 2dp `floating` 不随按压跳动；新增 helper，撤销上一版 `rememberPrimaryCtaButtonShapes` 的 `restingShape` 参数，普通主 CTA 仍为 pill / 按下 8dp / reduce 同 pill。`FilterChipOption` 的 `FilterChip` 显式固定所有交互态 elevation 为 0dp；`AssistPill` 的 Tonal 显式固定 default/pressed/focused/hovered/dragged/disabled 均为 `JustDiaryElevation.raised`。审计确认 Material3 主 Button 默认按下 elevation 为 0，未发现其它点击时增加的阴影。`PrimaryCtaButtonShapesTest` 改为断言有阴影的悬浮按钮按下形状不变。
- **日记悬浮顶栏（`ui/diary/DiaryTopBar.kt`，整体重写）**：移除 `TopAppBar`，改为 64dp 槽位内、56dp 高的内容宽度居中悬浮胶囊（`CircleShape`、`surfaceContainerHigh`、静态 2dp floating、边框按对比度 1dp / 1.5dp）。阅读 = 返回 / 搜索 / 分享 / 写日记；多选 = 关闭 / 现有已选计数 / 删除；编辑 = 返回 / 插入图片 / 插入地点 / 保存。48dp 触控、未激活按钮透明底、搜索激活 `primaryContainer`、保存 `primary` 实心圆、删除 `errorContainer`、写作胶囊 `primaryContainer` 均保留；定位中禁用/18dp 进度与空白处收键盘不变。仍是 `Scaffold.topBar`：视觉为悬浮胶囊，但布局上仍占 64dp 顶部槽位，没有让内容从按钮下滚过；搜索浮条偏移未改。新增 `DiaryTopBarTestTag` 与 `DiaryChromeTest` 的居中/宽度断言。
- **测试**：`:app:testDebugUnitTest --rerun-tasks` → **118 suites / 862 tests / 0 failures / 0 errors / 0 skipped**；`:app:testDebugScreenshotTestDefaultTestSuite --rerun-tasks` → **10 suites / 71 tests（71/71）**。截图引用经 `updateDebugScreenshotTestDefaultTestSuite` 更新 **16 张**：B2 DiaryRead dark / fontScale2 / light、DiaryTopBar fontScale2（4）；C31 ExpressiveNav light / dark / high contrast（3）；C6 DiaryRead empty / high contrast / select / wide（4）；C6 Editor dark / fontScale2 / high contrast / light / wide（5）。已目视检查普通字号紧凑导航、大字号放宽、阅读/编辑/多选/暗色/高对比/宽屏/2.0× 顶栏，未见裁切或重叠。
- **文档**：`docs/screens/diary.md`、`docs/app-current-state.md`、`.refactor/expressive-design-system.md` §10.12 / §10.14、`.refactor/expressive-home-design.md` §2.4、`.refactor/expressive-diary-design.md` §2.1 / §4.1 / §8.1 已同步为紧凑悬浮导航、悬浮顶栏与“点击不增加阴影/不改形状”；本 STATE 记录结果。
- **状态**：版本仍 **3.2.0 / versionCode 28**，已发布 APK / OSS / GitHub Release 均未改动；本轮修复提交 **`6d6b3d2`**（`fix(ui): tighten floating navigation and diary top bar`）并推送 `main`。如需发布这批修复，下一版本建议 **3.2.1 / versionCode 29**，需用户明确确认后按 `docs/release.md` 执行。`python3 tools/verify_docs.py` PASS；`git diff --check` exit 0。

## Expressive 搜索、足迹与全页品牌 pill（3.3.0 实现，已提交待发布）

- 2026-12-27：按用户要求实现剩余 Expressive 设计并发布 3.3.0。开工确认 `main` HEAD `c243a0f`、工作区干净；`version.properties` 仍为 3.2.0 / 28，`v3.2.0` 存在并指向 `0d2c197`；3.2.0 之后已有 `6d6b3d2` / `c243a0f` 两个未发布修复（本轮一并进入 3.3.0）。不重做、不改首页与日记页已落地行为；只做共享 Hero、导航 opt-in 与页面外衣联动。
- **共享层**：新增 `ExpressivePageHero` / `PageHeroContent` / `PageBrandPill` / `HiddenPageHeading` / `QuietCard`；设置、搜索、足迹 Hero 统一使用页面图标 + `JUSTDIARY` 品牌 pill（齿轮 / 放大镜 / 行走），不显示版本。`SettingsHero` 删除 `settingsVersionBadge` 与 `appVersion` 参数，完整版本仍只在设置关于卡的“检查更新”行显示。`JustDiaryExpressiveType` 新增共享 `metricDisplay`（58/52/900）与 `metricFocus`（48/44/900）；新增图标 `history`、`search_off`、`manage_search`、`insights`、`local_fire_department`、`emoji_events`、`calendar_view_week`。`DiaryCard` 增加默认保持不变的 `shape` 参数；`FilterChipOption` / `InputPill` / `CountBadge` 增加可选颜色参数。
- **搜索**：按 `.refactor/expressive-search-design.md` 实现 SearchHero → 紧凑搜索模式；紧凑态用渐变顶栏完整包住同一个 `BasicTextField` 节点，隐藏可视标题 / 品牌 pill / PageSun 并保留 heading 语义；非空输入失焦仍 compact；宽屏顶部 bar + 320dp 仅筛选左栏；筛选卡、条件胶囊（关键词 primary / 时间 tertiary）、结果标题行、`total > 0` 计数条件、开始/历史、初始加载骨架、加载更多、独立无结果/错误/准备卡、结果卡整卡语义与 secondaryContainer + 粗体高亮（高对比加下划线）。`DateRangeSheet` 改为 tertiary medallion、30sp 标题、`search_time_hint` 副标题与统一 close，保留全部回调；仍只由搜索页调用。`AppTab.Search.drawsBehindStatusBar = true`，页面内部消费 safeDrawing。
- **搜索不变项**：未改 `SearchViewModel`、`SearchFilters`、`SearchHistoryStore`、FTS/查询语义、提交才查询、多词 AND、时间及时生效、历史保存、分页与旧结果取消；`DateRangeSheet` 回调签名不变。新增文案资源 `search_tagline`、`search_results_title`、`search_no_result_hint`、`search_time_hint`（中英同步）。
- **足迹**：按 `.refactor/expressive-footprint-design.md` 改为 FootprintHero + 固定六卡 bento（累计 4/4×260、连续记录与月度之最 2/4×252×2、写作时段与星期分布 2/4×286×2、最近 12 个月 4/4×280）；卡片不可点、无自定义/编辑/排序/缩放/显隐/恢复默认。彻底删除 `FootprintLayout`、`FootprintLayoutStore`、`AppContainer.footprintLayout`、`FootprintViewModel` 的 layout/customizing/reset 状态、相关 16 条中英字符串、旧布局/存储测试；旧 `footprint_layout` 本机键保留但不读取，无 `.jdiary` 迁移。累计、连续、月度之最、固定 8 个 3 小时桶、星期与 12 个月全部沿用 `WritingStats*` 字段；空数据保留六卡、零值/空心 28 天格与 `footprint_empty_chart`；旧值在重新聚合期间保留，固定 3dp 进度槽不位移。大字号 / 内容宽 <320dp 按同序单列，成对卡在标准字号下等高；360dp 保持月份短名，320dp 与大字号使用紧凑数字月份轴避免裁切；`fontScale ≥ 1.5` 时 PageSun 让位给整行 Hero 文字。卡片合并摘要扩展覆盖可见数值、最近 28 天活跃天数、12 个月逐月天数与月度最低/覆盖/月均。新增文案 `footprint_tagline`、`footprint_time_most` 与上述四个足迹图标。`AppTab.Footprint.drawsBehindStatusBar = true`。
- **导航 / 安全区**：`AppTab` 仅让 Search、Footprint 与既有 Settings opt-in 顶部沉浸；RootScreen 的 tabContentPadding 仍只去掉目标页顶部 inset，左右/底部、主导航、底部 dock、系统返回与 Home/Diary 路由均未改。
- **测试**：`./gradlew :app:testDebugUnitTest --console=plain` → **120 suites / 865 tests / 0 failures / 0 errors / 0 skipped**（相对 3.2.0 基线 118/860；删除旧 FootprintLayout/Store 与 SettingsHero 测试，新增 SearchExpressiveTest、SearchWideTest、DateRangeSheetTest、BrandPillTest、RootTabNavigationTest 等；保留并更新 SearchScreenTest、FootprintScreenTest、FootprintTypographyFitTest、RootTabInsetsTest 等）。重点覆盖 SearchHero/compact 失焦与空输入、宽屏 320dp、计数条件、状态、高亮、DateRangeSheet 回调、固定版式/8 桶/空态/旧布局键无效/存储类清理、品牌 pill 无版本与关于卡完整版本、目标页顶部沉浸与根导航。
- **截图**：`updateDebugScreenshotTestDefaultTestSuite` 后 `testDebugScreenshotTestDefaultTestSuite` → **12 suites / 85 tests（85/85）**。从 71 张增至 **85 张**：新增搜索 `search_hero_light/dark`、`search_compact_focus_light`、`search_loading_light`、`search_error_light`、`search_preparing_light`、`search_date_sheet_light/dark` 8 张；新增足迹 `footprint_full_light/dark`、`footprint_wide_light`、`footprint_empty_light`、`footprint_320_light`、`footprint_reduce_motion_light` 6 张；`footprint_font_scale_2` 因高度调整换新参考文件（旧文件删除）；既有搜索/足迹/日期面板/设置/导航参考按新外衣更新。已逐张审查搜索浅/深 Hero、紧凑聚焦、结果、空态、加载、错误、准备、宽屏、日期面板浅/深/2.0×、2.0×、高对比、reduce-motion；足迹首屏浅/深、完整页浅/深、宽屏、空数据、320dp、2.0×、高对比、reduce-motion；设置 light/dark/zh/2.0×/高对比/Hero 安全区与受影响日期面板。审查中发现并修正：足迹 360dp “May” 月份标签裁切（月图 spacing 4→2dp，320dp 改用数字月份）、足迹 2.0× Hero 文字压 PageSun（大字号隐藏 PageSun 并放宽文字列）、搜索加载/准备进度条 track 使用 `surfaceContainerHigh`；再次更新后无无法解释的裁切/重叠。
- **文档**：更新 `docs/screens/search.md`、`docs/screens/footprint.md`、`docs/screens/settings.md`、`docs/app-current-state.md`、`docs/landscape-and-foldables.md`、`.refactor/expressive-search-design.md`、`.refactor/expressive-footprint-design.md`、`.refactor/expressive-design-system.md`、`.refactor/design-proposal/README.md` 为已实现状态与真实行为；历史设计-only 记录保留。`python3 tools/verify_docs.py` 与 `git diff --check`、schema/backup 校验在提交前复核。
- **发布状态**：实现、测试、截图与设计文档先提交功能 commit；随后再提交版本 3.3.0 / versionCode 29、README、`docs/release-notes/3.3.0.md` 等发布材料并按 `docs/release.md` 发布。3.2.0 的 tag / 资产 / update.json 不覆盖。真机 TalkBack、真实高对比 / 动态色 / reduce-motion / 2.0×、IME 与 320dp 人工抽检仍 pending，未写成通过。

## 3.3.0 发布（已完成）

- 2026-12-27：按用户指示在完整门禁通过后发布 **3.3.0 / versionCode 29**。发布前确认 `v3.3.0` 不存在、线上 `update.json` 仍为 3.2.0 / 28 / tag v3.2.0、GitHub v3.2.0 资产仍为 4,782,524 bytes / `cf500532…ac05`、工作区干净、签名 `keystore.properties` 四项齐全且 `.env` 发布凭据存在、`gh` 已登录。
- **提交 / tag**：功能、测试、截图、设计与实现文档提交 **`aed33cb`**（`feat(ui): implement expressive search footprint and brand pill`）；版本 / README / docs/release / 3.3.0 release notes 提交 **`1499452d86eb0191084eaecc5f243adc780aeb9d`**（`chore(release): 3.3.0`）；轻量 tag **`v3.3.0` → `1499452`**；`main` 与 tag 均已推送 origin 并确认指向同一提交。版本号唯一来源 [`version.properties`](../version.properties) = 3.3.0 / 29；3.2.0 的版本文件、tag、资产与 update.json 未被覆盖。
- **发布前门禁（版本变更后）**：`:app:testDebugUnitTest` → **120 suites / 865 tests / 0-0-0**；`:app:testDebugScreenshotTestDefaultTestSuite` → **12 suites / 85 tests（85/85）**；`verify_docs.py` PASS；`git diff --check` 0。截图由 71 增至 85（新增搜索 8、足迹 6；`footprint_font_scale_2` 因高度调整换新参考文件并删除旧文件；既有搜索/足迹/日期面板/设置/导航参考按新外衣更新；Home / Diary / Editor 参考未变）。逐张审查并修正 360dp 月份标签裁切、2.0× Hero PageSun 重叠与搜索进度条 track 色后再次通过；无无法解释的裁切或重叠。
- **首次 `publishRelease`**：`JAVA_HOME=/Applications/Android Studio.app/Contents/jbr/Contents/Home ./gradlew publishRelease -PnotesFile=docs/release-notes/3.3.0.md` 完成 `:app:testDebugUnitTest`（up-to-date）/ `:app:assembleRelease` / `:app:bundleRelease`，随后 publisher preflight 报 `Working tree is not clean. Commit the release before publishing.`（`publish failed`），**无上传开始**：公开 update.json 仍 3.2.0 / 28 / v3.2.0，GitHub v3.3.0 不存在，工作区随即恢复干净。按文档允许的同产物重试路径执行 `python3 tools/publish_release.py --notes-file docs/release-notes/3.3.0.md --skip-tests --skip-build`（`JAVA_HOME` 与 `$JAVA_HOME/bin` PATH）→ 成功。
- **成品**：APK `app/build/outputs/apk/release/JustGDiary-3.3.0.apk` **4,765,860 bytes / SHA-256 `8d80b3181c74dfaa9dbeca3a9c9d8ebd448324f694c21c40eb47e27a9be4bc89`**；AAB `app/build/outputs/bundle/release/app-release.aab` **7,067,669 bytes / SHA-256 `536f713b0722451449d9cd23c1819a4f2973cc245554212c4beb5442a309a969`**。`verify_release_apk.py` → `APK verified: com.cov.justdiary 3.3.0 (versionCode 29), signed, 4,765,860 bytes`；`apksigner` 证书 SHA-256 `885ef7ddaba8f4c17680ca92263a63bd8440b3de96667b75e91c9ab8d3b9dcb9`，与 2.0.10 / 3.0.0 / 3.0.1 / 3.1.0 / 3.2.0 相同；非调试版。
- **上传结果**：发布器先上传 OSS APK，再用 V4 签名 GET 核对 4,765,860 bytes / SHA-256；本轮另做独立 V4 签名 GET 复核 → HTTP 200、同大小、同 SHA-256、与本地 APK 逐字节一致（匿名直取 APK 返回 400 是镜像既有的 V4 签名下载契约，不是发布失败）。GitHub Release **v3.3.0** 创建，资产 `JustGDiary-3.3.0.apk` size/digest 匹配（GitHub 公开资产下载独立核对同大小 / 同 SHA-256）。最后上传 `update.json`：**3.3.0 / 29 / tag v3.3.0**，Content-Length 6,490，公开 GET SHA-256 `f099819f41ed18a24ba00ff6da95dc0f87c534ab4d9f2e675ba396bdf1fc7094`，`Cache-Control: no-cache`，公开字节 == 本地 `app/build/outputs/update/update.json` 逐字节一致；清单 APK 条目同时指向 OSS 镜像与 GitHub fallback，大小 / SHA 与 APK 一致。旧 3.2.0 的 tag（`0d2c197`）、GitHub 资产（4,782,524 bytes / `cf500532…ac05`）与 OSS 镜像（独立 V4 签名 GET 同大小 / 同 SHA）均未变。
- **地址 / 记录**：APK 镜像 https://justdiary-updates-android.oss-cn-hangzhou.aliyuncs.com/justdiary/apk/JustGDiary-3.3.0.apk ；update.json https://justdiary-updates-android.oss-cn-hangzhou.aliyuncs.com/justdiary/update.json ；GitHub Release https://github.com/SeanCSLegion/JustGDiary/releases/tag/v3.3.0 。完整记录见 [docs/ui-audit/3.3.0/release-verification.txt](../docs/ui-audit/3.3.0/release-verification.txt)、[发布说明](../docs/release-notes/3.3.0.md)；`docs/update-source-mirror.md` 状态已更新为 **3.3.0 已发布，待真机验证**。
- **状态**：3.3.0 已发布到阿里云 OSS 镜像与 GitHub，`update.json` 指向 3.3.0 / 29，`v3.3.0` 与 main 均已推送；实现提交 `aed33cb`、发布提交 `1499452`。`docs/ui-audit/3.3.0/`、mirror 状态与本节随后单独提交并推送 main（不改版本、不再打 tag、不重新上传）。
- **Manual pass 仍 pending（真机）**：3.2.0 → 3.3.0 应用内检查更新 / 下载 / SHA 与版本校验 / 安装；搜索与足迹的 TalkBack 实际朗读与焦点、真实高对比、动态色 / fallback、reduce-motion、2.0×、320dp、IME 与滚动末端；设置页其它既有真机项与 3.0.0–3.2.0 carry-over 也仍未写成通过。本轮未运行设备端 instrumentation / connected tests。

## 3.3.1 悬浮导航、顶栏与点击反馈修复（已实现，已发布）

- 2026-12-27：用户再次反馈两项问题：底部导航与日记页顶部按钮虽然居中收窄，但仍占据整行，内容不会从下方经过；导航 / 设置项等点击仍有阴影特效（此前“取消所有点击阴影”未清理干净）。用户明确不喜欢居中，要求恢复原按钮位置、真正悬浮；最终版本 **3.3.1 / versionCode 30**。
- **根因**：主导航仍放在 `Scaffold.bottomBar`、日记顶栏仍放在 `Scaffold.topBar`，Scaffold 会为二者预留整行布局空间，内容只收到 innerPadding 后的视口；3.2.0 后修复只改了视觉宽度/居中。点击反馈来自 `ShapedPressFeedback` 与 Material ripple；主题仍未关闭默认 indication / ripple 配置。
- **底部导航**：移除 `Scaffold.bottomBar`，在 `RootScreen` 的根 Box 中作为 `Alignment.BottomCenter` 覆盖层绘制（`ExpressiveNavigationBar`），仍消费 `navigationBars` 并保留 72dp / 32dp 圆角 / 静态阴影；恢复原先接近满宽的四等分按钮位置（左右 12dp），移除 300dp / 336dp 居中上限。新增 `ui/components/FloatingDock.kt`：`FloatingDockDefaults` 与 `LocalBottomDockClearance`（86dp）。Root 向标签页下发 clearance；首页月流 / DayPanel、搜索结果、设置与足迹列表只在滚动末端留白；首页 FAB / Snackbar 按 clearance 上移。列表视口不再被导航缩短。
- **日记顶栏**：移除 `DiaryPageScreen` 的 `Scaffold` 与 `Scaffold.topBar`，顶栏作为 safeDrawing Box 内最后的透明覆盖层；`DiaryTopBar` 恢复原位置（左返回/关闭，右搜索/分享/写日记或编辑动作；多选计数紧随关闭），独立 48dp 圆钮恢复中性/激活/主色/错误容器、描边与静态 2dp floating 阴影；不再有整行底条或居中胶囊。`DiaryReadScreen` 的 `contentPadding` 从 modifier padding 改为 LazyColumn contentPadding（顶部 64dp + 搜索浮条），阅读 / 多选列表视口从安全区顶部开始，滚动内容可从按钮下方经过；搜索浮条下移到顶栏下方；编辑页内容顶部留白 64dp。移除顶栏空白区域的 pointerInput（不再拦截滚动，亦不再由顶栏空白收键盘）；点击正文/卡片空白收键盘保留，清理了不再使用的 `EditorActions.onDismissKeyboard`。
- **点击反馈**：新增 `ui/theme/NoPressIndication.kt`；`JustDiaryTheme` 在 `MaterialExpressiveTheme` 内提供 `LocalIndication = NoPressIndication` 与 `LocalRippleConfiguration = null`，全局关闭 ripple / 状态层。删除 `ui/components/PressFeedback.kt`，移除主导航、设置行（MenuRow / ValueRow / SwitchRow）、日记阅读卡片 / 待办、AnchoredMenu、DiaryFormatBar、DiaryCardShell 的 `ShapedPressFeedback` / ripple 调用（仍保留显式 `indication = null` 与语义/触控区）。静态阴影与所有交互态 elevation 不变。
- **测试**：新增 `ThemePressFeedbackTest`（主题 locals + 按下 Material Surface 像素不变）；新增 / 更新 `RootTabNavigationTest`（导航覆盖首页视口、FAB 位于导航上方、原宽度）、`DiaryWriteEntriesTest`（列表视口与顶栏同起点并延伸到下方）、`ExpressiveNavigationBarTest`（恢复 336dp @360 / 12dp 边距）、`DiaryChromeTest`（顶栏左返回右操作、非居中胶囊）。完整 `:app:testDebugUnitTest --rerun-tasks` → **121 suites / 868 tests / 0 failures / 0 errors / 0 skipped**；`:app:testDebugScreenshotTestDefaultTestSuite --rerun-tasks` → **12 suites / 85 tests（85/85）**。
- **截图**：`updateDebugScreenshotTestDefaultTestSuite` 更新 **16 张**：ExpressiveNav light / dark / high contrast（3）；B2 DiaryRead dark / fontScale2 / light、DiaryTopBar fontScale2（4）；C6 DiaryRead empty / high contrast / select / wide（4）；C6 Editor dark / fontScale2 / high contrast / light / wide（5）。已目视检查导航恢复满宽、顶栏左右布局、阅读/编辑静态阴影、多选 2.0× 大字号，无裁切或异常重叠。
- **文档**：更新 `docs/app-current-state.md`、`docs/landscape-and-foldables.md`、`docs/screens/{home,diary,search,footprint,settings}.md`、`.refactor/expressive-design-system.md`（§6.1 / §8 / §10.12 / §10.14）、`.refactor/expressive-{diary,settings,search,home}-design.md` 为真实覆盖层行为与无点击状态层规则；README / docs/release / version.properties 升至 3.3.1 / 30；新增 `docs/release-notes/3.3.1.md`。
- **发布前校验**：`python3 tools/verify_docs.py` PASS；`git diff --check` 0；`:app:assembleRelease` / `:app:bundleRelease` 成功；最终发布产物 `verify_release_apk.py` → `APK verified: com.cov.justdiary 3.3.1 (versionCode 30), signed, 4,765,860 bytes`；APK SHA-256 `bbf57abfe62b8dfb7dcc0e0394c9ddbefcacc916702eb67202a135373e659f74`；AAB 7,060,980 bytes / SHA-256 `9aa961b573a8f3389d89fcf98de849f94c758e96a85eef5d9f4feada08bb015e`；签名证书 SHA-256 与 3.3.0 相同。真机人工验证仍 pending，未写成通过。

## 3.3.1 发布（已完成）

- 2026-12-27：按用户要求在完整门禁通过后发布 **3.3.1 / versionCode 30**。发布前确认 `v3.3.1` 不存在、线上 `update.json` 仍为 3.3.0 / 29 / v3.3.0、工作区干净、签名与发布凭据可用、`gh` 已登录。
- **提交 / tag**：功能、测试、截图与文档提交 **`4b55acd7a12c71bca14ed2ff43279bc93af77248`**（`fix(ui): make navigation and diary chrome truly float`）；版本 / README / docs/release / 发布说明提交 **`dd706a2e76116daeef878a75866751624b510322`**（`chore(release): 3.3.1`）；轻量 tag **`v3.3.1` → `dd706a2e76116daeef878a75866751624b510322`**；`main` 与 tag 均已推送 origin（首次推送遇 GitHub HTTP 408，重试后成功；未改动代码）。`origin/main` 与 tag 指向同一提交。版本号唯一来源 [`version.properties`](../version.properties) = 3.3.1 / 30；3.3.0 tag / 资产 / 旧镜像未被覆盖。
- **发布前门禁**：`:app:testDebugUnitTest --rerun-tasks` → **121 suites / 868 tests / 0 failures / 0 errors / 0 skipped**；`:app:testDebugScreenshotTestDefaultTestSuite --rerun-tasks` → **12 suites / 85 tests（85/85）**；`verify_docs.py` PASS；`git diff --check` 0。
- **一键发布**：`JAVA_HOME=... ./gradlew publishRelease -PnotesFile=docs/release-notes/3.3.1.md` → **PASS**（`testDebugUnitTest` up-to-date / `assembleRelease` / `bundleRelease`；文档、SQLite schema、备份契约校验；APK 验证；清单生成；OSS APK 优先上传与 V4 签名读取；GitHub Release；最后上传 `update.json` 并公开回读核对）。
- **成品**：APK `app/build/outputs/apk/release/JustGDiary-3.3.1.apk` **4,765,860 bytes / SHA-256 `bbf57abfe62b8dfb7dcc0e0394c9ddbefcacc916702eb67202a135373e659f74`**；AAB `app/build/outputs/bundle/release/app-release.aab` **7,060,980 bytes / SHA-256 `9aa961b573a8f3389d89fcf98de849f94c758e96a85eef5d9f4feada08bb015e`**；`verify_release_apk.py` 通过，签名证书 SHA-256 `885ef7ddaba8f4c17680ca92263a63bd8440b3de96667b75e91c9ab8d3b9dcb9`，与 2.0.10–3.3.0 相同。
- **独立复核**：公开 `update.json` HTTP 200、4,382 bytes、SHA-256 `c618697b9fda516d290091144a9a07d9b2fd6d1760daae14bf3b5444b32ea6f4`、`Cache-Control: no-cache`、与本地清单逐字节一致；OSS 镜像 APK V4 签名 GET → HTTP 200、4,765,860 bytes、SHA-256 `bbf57abf…659f74`、与本地 APK 逐字节一致；GitHub Release v3.3.1 资产 `JustGDiary-3.3.1.apk` size 4,765,860 / digest `sha256:bbf57abf…659f74`。旧 3.3.0 GitHub 资产（4,765,860 / `8d80b318…ae4bc89`）、tag `1499452` 与 OSS 镜像（V4 签名 GET 同大小 / 同 SHA）均未变。
- **地址 / 记录**：APK 镜像 https://justdiary-updates-android.oss-cn-hangzhou.aliyuncs.com/justdiary/apk/JustGDiary-3.3.1.apk ；update.json https://justdiary-updates-android.oss-cn-hangzhou.aliyuncs.com/justdiary/update.json ；GitHub Release https://github.com/SeanCSLegion/JustGDiary/releases/tag/v3.3.1 。完整记录见 [docs/ui-audit/3.3.1/release-verification.txt](../docs/ui-audit/3.3.1/release-verification.txt) 与 [发布说明](../docs/release-notes/3.3.1.md)。
- **Manual pass 仍 pending（真机）**：3.3.0 → 3.3.1 应用内检查更新 / 下载 / 校验 / 安装；底部导航与日记顶栏悬浮滚动、FAB / Snackbar 避让、无点击阴影特效，以及 TalkBack、IME、高对比、动态色、reduce-motion、2.0×、320dp。未运行设备端 instrumentation / connected tests，未写成通过。

## 3.3.2 搜索 Hero / 间距 / 日记状态栏沉浸修复（已实现，待发布）

- 2026-12-28：用户要求修复 issue #34–#38 并发布 3.3.2。开工确认 `main` / `origin/main` 均为 `eeb822c`、工作区干净、`version.properties` 为 3.3.1 / 30、签名与 `.env` 发布凭据存在。实现、测试、截图与文档先行提交；版本与发布说明随后单独提交，再按 `docs/release.md` 打包上传。
- **#34 Hero 高度统一**：搜索页删除独立的 `heroHeight = topInset + 228dp`、`compactBarHeight = topInset + 82dp` 等背景高度来源；展开态渐变由 `SearchHeroSurface` 内部的共享 `PageHeroContent` 自然测高驱动（`minimumHeight` 回到共享默认 238dp），渐变与内容同源。设备 52dp inset 下三页 Hero 渐变实测均 804px / 268dp（修复前搜索 840px / 280dp、另两页 804px）；无 inset 预览均为 238dp。紧凑顶栏仍为 82dp（大字号 / 窄宽聚焦并显示 Cancel 时按字段行实测高度 + 4dp + 14dp = 134dp，动画过渡）。
- **#35 Hero 内容过渡与 PageSun**：用单一 `headerExpansion`（`animateFloatAsState`，220ms / reduce-motion 0ms）同时驱动渐变高度、字段纵向位置与 Hero 内容 alpha；`SearchHeroSurface` 把 Hero 内容按增长高度测量、按当前渐变高度与圆角裁剪，紧凑态保留内容但 `clearAndSetSemantics` 并隐藏 `search_hero` 测试标签。搜索框仍为同一子节点，始终由同一 `Layout` 放置。`PageHeroContent` 的 `animatePageSun` 由页面级一次性状态控制：页面首次即可展开时立即启用，初始 compact 延后到首次展开；Hero 内容在单列模式下始终保留在组合内，因此反复聚焦 / 清空不重播。10× 动画录屏确认收起时标题 / PageSun / 渐变 / 字段同步过渡；搜索入口处 PageSun 页扇渐次展开。
- **#36 搜索框下移**：展开态字段顶改为 Hero 底 + 16dp（header 高度 = Hero + 16dp + 字段行 + 16dp，由自定义 `Layout` 按 `SearchHeroSurface` 实测高度计算）；不再使用 34dp 下探或 30dp 负叠压。设备实测 Hero 底 804px → 搜索框顶 852px、搜索框底 1044px → 筛选卡顶 1092px，均 48px / 16dp。紧凑态字段仍完整位于渐变顶栏内（顶 4dp、底 14dp）。
- **#37 间距对齐设置页**：搜索页单列 / 宽屏的字段→筛选卡、筛选卡→搜索区域均为 16dp；移除筛选列 / 结果标题行的额外 12dp 顶部 padding 与结果 LazyColumn 的 8dp 顶部 padding，结果标题行到首卡固定 12dp（属于搜索区域内部），结果 / 历史 / 状态卡列表 `spacedBy(Spacing.lg)`。紧凑态筛选卡位于顶栏下方 2dp，使字段底到筛选卡顶仍为 16dp。足迹 `FootprintBento` 纵向与 `FootprintCardPair` 横向间距由 12dp 改为 `Spacing.lg` = 16dp；新增测试锁住全部横纵卡片间距 16dp。
- **#38 日记状态栏沉浸**：`DiaryPageScreen` 外层由整页 `windowInsetsPadding(WindowInsets.safeDrawing)` 改为仅消费 `Horizontal + Bottom`；阅读 / 多选列表视口从 y=0 开始，`contentPadding` 顶部改为 `topInset + DiaryTopBarHeight`，页内搜索浮条与编辑内容顶部留白同样加 `topInset`，透明顶栏覆盖层整体下移 `topInset`。设备截图确认长日记滚动时白纸卡片穿过状态栏下沿、按钮仍位于 52dp 状态栏下方；页面底色仍全屏铺满，左右 / 底部安全区与 Snackbar 保持原有避让。
- **测试**：新增 `SearchLayoutTest`（4：展开态共享高度与 16dp 间距、紧凑态字段在栏内且间距 16dp、结果标题 / 结果卡 16dp、收放中段 Hero 未移除且最终 82dp）、`SearchInsetTest`（模拟 52dp 状态栏：Hero 高度等于共享 `PageHeroContent` 且 >238dp、三段 16dp）、`DiaryImmersiveInsetTest`（模拟 72dp 状态栏：列表视口从 0 开始、顶栏 top=72dp、切到编辑态后顶栏仍避让）；`FootprintScreenTest` 新增全部横纵卡片 16dp 断言。完整 `:app:testDebugUnitTest` → **124 suites / 875 tests / 0 failures / 0 errors / 0 skipped**。
- **截图**：`updateDebugScreenshotTestDefaultTestSuite` 更新搜索 13 张（Hero light/dark、紧凑聚焦、结果 light/dark/high-contrast/wide、空态、加载、错误、准备、2.0×、reduce-motion）与足迹 10 张（首屏 light/dark/2.0×/高对比、完整页 light/dark/宽屏/空数据/320dp/reduce-motion）；`testDebugScreenshotTestDefaultTestSuite` → **12 suites / 85 tests（85/85）**。逐张检查搜索 Hero 不再叠压、三段 16dp、紧凑阶梯、宽屏标题与左栏、2.0× 不裁切；足迹 16dp 间距与单列无空洞；日记预览的既有布局未产生意外变化。
- **文档**：更新 `docs/screens/search.md`、`docs/screens/footprint.md`、`docs/screens/diary.md`、`docs/screens/settings.md`、`docs/app-current-state.md`、`docs/landscape-and-foldables.md`、`.refactor/expressive-search-design.md`（§3/§4/§6/§8/§12/§13/§16）、`.refactor/expressive-footprint-design.md`、`.refactor/expressive-diary-design.md`、`.refactor/expressive-design-system.md`（§7.4/§10.13/§10.14/§18/§21）与 `.refactor/design-proposal/README.md`。
- **设备验证**：Pixel 10 Pro AVD / Android 17 / 1280×2856 @ 480dpi（3.0×）/ 状态栏 52dp；安装 debug 构建后核对三页 Hero 高度、搜索三段间距、搜索收放录屏、PageSun 入口、日记滚动穿过状态栏。设备只作本轮补充验证，未写成 TalkBack / 真机高对比等完整人工通过。

## 3.3.2 发布（已完成）

- 2026-12-28：功能提交 **`d336e3f`**，版本 / README / 发布说明提交 **`8b33f7fd7505469fdf4ec0d965c1259bd01f914b`**（`chore(release): 3.3.2`）；轻量 tag **`v3.3.2` → `8b33f7f`**，`main` 与 tag 均已推送 origin 并确认同一提交。版本号唯一来源 = 3.3.2 / 31。
- **发布前门禁**：`:app:testDebugUnitTest` → **124 suites / 875 tests / 0-0-0**；`:app:testDebugScreenshotTestDefaultTestSuite` → **12 suites / 85 tests（85/85）**；`verify_docs.py` PASS；`git diff --check` 0。
- **首次 `publishRelease`**：`JAVA_HOME=... ./gradlew publishRelease -PnotesFile=docs/release-notes/3.3.2.md` 完成 `:app:testDebugUnitTest`（up-to-date）/ `:app:assembleRelease` / `:app:bundleRelease` 后，publisher preflight 报 `Working tree is not clean. Commit the release before publishing.`，**无上传开始**；之后工作区立即干净、公开 update.json 仍为 3.3.1 / 30 / v3.3.1、GitHub v3.3.2 不存在。按既定同产物重试路径执行 `python3 tools/publish_release.py --notes-file docs/release-notes/3.3.2.md --skip-tests --skip-build` → **PASS**（文档 / schema / 备份契约 / APK 验证、V4 签名 GET、GitHub Release、最后 update.json 上传）。
- **成品**：APK `app/build/outputs/apk/release/JustGDiary-3.3.2.apk` **4,765,860 bytes / SHA-256 `fbcc6d3e0caa8c6507d0f935537080bfd32399c1ff4082ebd402546fde99af29`**；AAB `app/build/outputs/bundle/release/app-release.aab` **7,067,402 bytes / SHA-256 `cd4f29dd8a8aa7ac893259b1d20f105d7795c76cd0f848ba91dea15d95bc83d3`**；`verify_release_apk.py` 通过；签名证书 SHA-256 `885ef7ddaba8f4c17680ca92263a63bd8440b3de96667b75e91c9ab8d3b9dcb9`，与 2.0.10–3.3.1 相同。
- **独立复核**：公开 `update.json` HTTP 200、4,452 bytes、SHA-256 `63bf40f0d56796e3f10dc3ba90a30a1d68ef6b167ebbb1a10abfde8dfe0f7a8d`、`Cache-Control: no-cache`、与本地清单逐字节一致，版本 3.3.2 / 31 / tag v3.3.2，两条 APK 条目均指向相同大小 / SHA-256 的 OSS 镜像与 GitHub fallback URLs；GitHub Release v3.3.2 资产 `JustGDiary-3.3.2.apk` 为 4,765,860 bytes / `sha256:fbcc6d3e…99af29`；旧 v3.3.1 tag 仍为 `dd706a2`、资产仍为 4,765,860 / `bbf57abf…659f74`。
- **地址 / 记录**：APK 镜像 https://justdiary-updates-android.oss-cn-hangzhou.aliyuncs.com/justdiary/apk/JustGDiary-3.3.2.apk ；update.json https://justdiary-updates-android.oss-cn-hangzhou.aliyuncs.com/justdiary/update.json ；GitHub Release https://github.com/SeanCSLegion/JustGDiary/releases/tag/v3.3.2 。完整记录见 [docs/ui-audit/3.3.2/release-verification.txt](../docs/ui-audit/3.3.2/release-verification.txt) 与 [发布说明](../docs/release-notes/3.3.2.md)。
- **Manual pass 仍 pending（真机）**：3.3.1 → 3.3.2 应用内检查更新 / 下载 / 校验 / 安装；搜索 Hero 动效 / 间距与日记状态栏沉浸的真机抽检；TalkBack、真实高对比、动态色、reduce-motion、2.0× / 320dp / IME。本轮设备检查只在 Pixel 10 Pro AVD / Android 17 的 debug 构建上完成，未写成真机人工通过。

## 2026-12-28 少描边设计规则与首页年视图遮挡 issue（设计修订，未实现）

- 用户新规则：“尽可能少用描边”，参考设置页分区卡片；重点检查足迹/搜索/首页及按钮。本轮以 **设计修订 + 建 issue** 处理，未改应用代码、测试、版本或 release；当前 `main` 基线是 3.3.2 / `f529529`，各页“已实现”仍指旧描边外观。新增 [expressive-outline-free-design.md](expressive-outline-free-design.md)，并在母本 §22、§8/§10.12/§10.14/§14/§15/§20/§21、Home/Search/Footprint/Diary/Settings 规范和 design-proposal README 写入普通态无描边、高对比/焦点/选择状态例外、禁止用更重阴影替代等规则。
- **审计（3.3.2 普通对比度）**：共享 `DiaryCardShell` / `QuietCard`（Home DayPanel、Search 筛选/历史/结果/状态卡、Diary 条目/编辑纸张、空态、LocationCard 等）1dp；`showBorder = quiet` 的足迹三张白卡 1dp；`AssistPill` tonal 1dp（首页年份/今天、DayPanel Today）；`HomeWriteFab` 1dp；`DayCover` 1dp；Diary 顶栏除保存外圆钮与写日记胶囊 1dp；搜索框静息 1dp；`FilterChipOption` 默认轮廓、未选中时间 chip 仍带边；`DateRangeSheet` 日期字段 `OutlinedCard`；设置选择面板未选中 1dp / 选中 2dp 淡描边；`ExpressiveNavigationBar` 普通 1dp 外圈。全部保留现有圆角、内边距、字体、点击区域和正文排版。
- **目标**：普通态去装饰性描边，改用语义填充+间距+0–1dp 轻环境阴影（设置页安静卡 1dp/彩色卡 0dp 为参照）；高对比 1.5dp 强描边、搜索框/表单聚焦主色状态描边、复选框/单选框/多选圈、选中卡态、日历今日环、足迹 28 天空心日格等必要状态/数据线保留；分隔线/引用竖线不是元件描边。禁止新增 ripple/反馈或改动首页三态与日记编辑内部行为。
- **暂未更新**：design-proposal 的旧页面图仍保留原描边；README 已注明该规则取代图中相关描边，后续重出图时按新规则执行。`expressive-design-system.md` 顶部与各页状态已标“2026-12-28 无描边设计修订待实现”。
- **首页年视图遮挡 issue**：用户报告悬浮底栏遮住年视图最下一排（10–12 月）。已创建 [GitHub issue #39](https://github.com/SeanCSLegion/JustGDiary/issues/39)（bug）。代码核对：`LocalBottomDockClearance = 86dp`（72+4+10），Home 仅在月流/DayPanel/FAB/Snackbar 使用；年历 `bandH` 全高只留 `YEAR_BOTTOM_PAD = 14dp`，约 72dp 落在悬浮导航下。issue 要求：用同一有效高度重算 `YearCanvas`、`YearLayer`、`yearMiniGrid`/`YearMonthMorph` targetGrid、缩放锚点、`PagerViewport` 位移，必要时给带 dock 的年态截图/布局测试；morph 时长/曲线不因该问题重算，需重算目标矩形与起止几何。该问题与去描边分开跟踪，不偷改年历几何。
- **验证**：`python3 tools/verify_docs.py` PASS；`git diff --check` exit 0；仅设计文档与 `STATE` 修改，未运行应用测试、构建、打包或发布。当前版本保持 3.3.2 / versionCode 31 未改。

## 2026-12-28 少描边修订与年视图底栏修复（3.3.3，已实现并发布）

- 开工确认：`main` / `origin/main` 为 `e5005de`（docs 设计提交），工作区干净；`version.properties` = 3.3.2 / 31；`v3.3.2` 已存在；issue #39 为 OPEN；`.env` 发布凭据与 `keystore.properties` 存在；JDK 使用 `/Applications/Android Studio.app/Contents/jbr/Contents/Home`（系统 PATH 默认无 Java）。
- **少描边实现**：`DiaryCardShell` 普通分支默认无静息描边，仅保留显式状态描边与高对比 1.5dp 强描边；`DiaryCard` / `QuietCard` 安静纸卡改为语义填充 + 1dp 轻环境阴影；`AssistPill` 各变体普通无描边并保留静态 1dp 层高（Outlined 改为 `surfaceContainerHigh` 填充）；`FilterChipOption` 未选中用 `surfaceContainerHigh` 填充、普通/选中无描边；`InputPill`、`HomeWriteFab`、搜索框静息态、`LocationCard`（含编辑画布 span）、`DayCover`、日记顶栏圆钮/写作胶囊、设置选择面板未选中选项、`ExpressiveNavigationBar` 普通外圈、足迹三张安静图表卡、日期面板字段/最近搜索胶囊均已清理；高对比 1.5dp、搜索/设置输入框聚焦 2dp primary（设置字段高对比含禁用 1.5dp）、选中卡 2dp、多选/复选/单选圈、今日环、28 天空心日格及分隔线全部保留。未改圆角/内边距/字号/触控区/正文排版，未新增 ripple。
- **年视图几何**：`CalendarLayout.yearAreaHeight(bandH, dockClearance)` 扣减 `LocalBottomDockClearance`（Root = 86dp）；HomeScreen 以 `yearBandH` / `yearContentH` 统一驱动 `YearCanvas` / `YearLayer` 的 `yearHeight`、`yearCardRect`、`yearMiniGrid`、`yearMorphTargetGrid`、`YearLayer` 缩放锚点、`PagerViewport` 年页高度/拖动比例及 `HomeMorphLayers` 目标；单独保留月/周视口与滚动物理。极矮窗口（有效高度 < `YEAR_MIN_READABLE_HEIGHT = 414dp`）采用完整可读卡片高度 + 年视图自身垂直滚动，morph 目标按滚动偏移换算并在 morph 层同步裁剪/偏移；正常窗口保留上下滑翻年。morph 仍为 600ms / 原曲线。`LocalBottomDockClearance = 0` 预览几何保持不变。
- **测试**：完整 `:app:testDebugUnitTest` → **126 suites / 888 tests / 0 failures / 0 errors / 0 skipped**；新增 `OutlineFreeTest`（5 个像素/状态断言）、`HomeYearDockLayoutTest`（标准、320dp、500×600 小窗口、2×、极矮窗口滚动回退与 12 月点击）、`CalendarLayoutTest` / `CalendarMorphTest` 新增有效高度/目标/锚点断言；新增 `OutlineFreePreviews`（地点卡浅/高对比）、设置选项面板 3 张、带底栏年态 4 张截图。
- **截图**：`:app:updateDebugScreenshotTestDefaultTestSuite` 后 `:app:testDebugScreenshotTestDefaultTestSuite` → **13 suites / 94 tests（94/94）**；更新 56 张既有受影响基线并新增 9 张；逐张审查浅/深/高对比/2×/宽屏/搜索紧凑与宽/足迹白卡/日期面板/设置选项/导航与带底栏年态，未见无描边导致的透明按钮/消失 chip、卡片层次丢失或底栏遮挡。
- **文档**：更新 `docs/screens/{home,search,footprint,diary,settings}.md`、`docs/app-current-state.md`、`docs/landscape-and-foldables.md`、`.refactor/expressive-outline-free-design.md`（含 §7 实现记录）、母本 §14/§15/§22 与五页设计规范状态及 design-proposal README；旧图稿明确仅为历史样张、不是 app 资源。
- **实现阶段状态（发布前记录）**：完成上述实现、测试、截图与文档时版本仍为 3.3.2 / 31；随后按 3.3.3 / 32 完成版本提交、tag 与正式发布，结果见下节“3.3.3 发布（已完成）”。真机 / TalkBack / 系统动态色 / 真实高对比 / 大字号人工抽检仍 pending。

## 3.3.3 发布（已完成）

- 2026-12-28：按用户要求发布 **3.3.3 / versionCode 32**。发布前确认 `v3.3.3` 本地与远端均不存在、`update.json` 仍为 3.3.2 / 31 / v3.3.2、工作区干净、签名与 `.env` 发布凭据可用、`gh` 已登录、系统 PATH 默认无 Java（使用 `/Applications/Android Studio.app/Contents/jbr/Contents/Home`）。
- **提交 / tag**：去描边功能、测试与截图提交 **`7ab45a1`**（`feat(ui): remove decorative resting outlines`）；年视图遮挡修复、几何 / 布局测试与截图提交 **`081c24d`**（`fix(home): keep year view above the floating dock`）；设计 / 页面文档提交 **`51ebf4e`**（`docs: record 3.3.3 outline-free and year view changes`）；版本 / README / docs/release / 发布说明提交 **`a52286d9f6a9372413029d3d6c8b86eea4c3e0b1`**（`chore(release): 3.3.3`）；轻量 tag **`v3.3.3` → `a52286d`**；`main` 与 tag 均已推送 origin 并确认同一提交。版本号唯一来源 [`version.properties`](../version.properties) = 3.3.3 / 32；3.3.2 的版本文件、tag、资产与 update.json 未被覆盖。
- **发布前门禁（版本变更后）**：`:app:testDebugUnitTest` → **126 suites / 888 tests / 0-0-0**；`:app:testDebugScreenshotTestDefaultTestSuite` → **13 suites / 94 tests（94/94）**；`verify_docs.py` / `verify_sqlite_schema.py` / `verify_backup_contract.sh` PASS；`git diff --check` 0；`:app:assembleRelease` / `:app:bundleRelease` 成功，`verify_release_apk.py` 验证签名与 3.3.3 / 32。
- **发布**：`JAVA_HOME=... ./gradlew publishRelease -PnotesFile=docs/release-notes/3.3.3.md` 一次完成（本次无 preflight 脏工作区问题）：发布器内测试 / 构建 / 文档 / schema / 备份契约校验、APK V4 签名 GET、GitHub Release 创建、最后上传 update.json 并公开回读全部 PASS。
- **成品**：APK `app/build/outputs/apk/release/JustGDiary-3.3.3.apk` **4,765,860 bytes / SHA-256 `a808b3bef3d80e3a858d8ec1448cfbc93851020f88d953c126439a5b707d4bab`**；AAB `app/build/outputs/bundle/release/app-release.aab` **7,063,992 bytes / SHA-256 `cbc47b1f70f9fe6083c5370bd7415975d611c39988774580bceec0c38b54c7a5`**；`verify_release_apk.py` → `APK verified: com.cov.justdiary 3.3.3 (versionCode 32), signed, 4,765,860 bytes`；apksigner 证书 SHA-256 `885ef7ddaba8f4c17680ca92263a63bd8440b3de96667b75e91c9ab8d3b9dcb9`，与 2.0.10–3.3.2 相同。
- **独立复核**：公开 `update.json` HTTP 200、4,583 bytes、SHA-256 `4973f75da212072b6568a81e44b605651c16e9d1e73ddf080aa242f8c3b4880b`、`Cache-Control: no-cache`、与本地 `app/build/outputs/update/update.json` 逐字节一致，版本 3.3.3 / 32 / tag v3.3.3，两条 APK 条目均指向相同大小 / SHA-256 的 OSS 镜像与 GitHub fallback；OSS V4 签名 GET APK → HTTP 200、4,765,860 bytes、同 SHA-256、与本地 APK 逐字节一致；GitHub Release v3.3.3 资产 `JustGDiary-3.3.3.apk` 为 4,765,860 bytes / `sha256:a808b3be…7d4bab`，公开下载字节同本地 APK；旧 3.3.2 的 tag、GitHub 资产（4,765,860 / `fbcc6d3e…99af29`）与 OSS 镜像（V4 签名 GET 同大小 / 同 SHA-256）均未变。
- **地址 / 记录**：APK 镜像 https://justdiary-updates-android.oss-cn-hangzhou.aliyuncs.com/justdiary/apk/JustGDiary-3.3.3.apk ；update.json https://justdiary-updates-android.oss-cn-hangzhou.aliyuncs.com/justdiary/update.json ；GitHub Release https://github.com/SeanCSLegion/JustGDiary/releases/tag/v3.3.3 。完整记录见 [docs/ui-audit/3.3.3/release-verification.txt](../docs/ui-audit/3.3.3/release-verification.txt)、[发布说明](../docs/release-notes/3.3.3.md)；`docs/update-source-mirror.md` 状态更新为 **3.3.3 已发布，待真机验证**。
- **验证记录与 issue**：发布后文档 / 镜像状态 / 本 STATE 提交并推送 main（不改版本、不再打 tag、不重新上传）；issue #39 留下修复版本 3.3.3 / 32、提交与验证说明后关闭。
- **Manual pass 仍 pending（真机）**：3.3.2 → 3.3.3 应用内检查更新 / 下载 / 校验 / 安装；无描边浅 / 深 / 高对比 / 动态色 / reduce-motion / 2× / 320dp / IME、年视图上下翻年 / 月↔年动画 / 窄窗与滚动回退、TalkBack 实际朗读与焦点；本轮未运行设备端 instrumentation / 真机人工验证，未写成通过。

## 2026-12-28 design-proposal 按 3.3.3 实现同步（设计文档与图稿，未改代码）

- 开工状态：`main` / `origin/main` 为 `f7d1808`（3.3.3 成功发布记录），`v3.3.3` 指向 `a52286d`；应用实现为 3.3.3 / versionCode 32。本轮只改 `.refactor/design-proposal` 的 HTML/CSS/PNG/README 与 `.refactor` 设计规范、`STATE`，未改 Kotlin、资源、版本、发布说明、测试或截图基线，未重新打包、打 tag 或上传资产。
- **差异审计**：旧设计源仍含普通态 1dp 卡片/按钮/胶囊/chip/FAB/导航/输入框静息描边与较重投影；搜索仍沿用 3.3.1 之前展开态 30dp 叠压，筛选/结果间距、历史卡、状态卡和宽屏条件行早于 3.3.2；首页年历仍按整屏高度排 12 月、会进入底栏；日记顶栏/纸张早于 3.3.1/3.3.3；设置选项/表单字段/导航/版本占位早于 3.3.x；足迹仍为 12dp 间距、1360dp 满页高度与旧阴影。
- **Home**：去掉 pill / FAB / 悬浮 dock / FAB coin 普通态 inset 线与选中导航阴影，dock 背景/底距对齐当前悬浮导航；年历按底栏上方有效区域重写（`.year-main` 底部 14px、head 70px、mini grid 填满行高），`main bottom` 86px 对应 `LocalBottomDockClearance`；英文隐藏生肖；DayPanel 条目改轻阴影、无描边。5 张 Home 图重渲染。
- **Search**：展开态 Hero → 16dp → 搜索框 → 16dp → 筛选卡，取消 30dp 叠压；筛选/结果区域间距、宽屏条件行（胶囊换行 + Clear 独立右对齐）、结果列表 16dp、历史卡普通 section label 与 primary 历史 chip、状态卡圆形图标/字号、32dp chip、无阴影取消按钮与 56dp 日期字段、48dp 右对齐日期操作按钮均按 3.3.2/3.3.3 对齐；静息无描边，聚焦保留 2dp primary。11 张 Search 图（含日期面板）重渲染。
- **Footprint**：卡片横纵间距 12 → 16dp，内容底部留白 28dp；只有 `.quiet-card` 保留 1dp 轻阴影，其余色卡/焦点卡无阴影；满页高度 1360 → 1400dp。完整页/深色完整页/空态为 1081×3850，宽屏为 2310×3850（英文 360dp 实测高度 1459dp），首屏仍 1081×2343。6 张图重渲染。
- **Diary**：顶栏圆钮/写日记胶囊、DayCover、cover meta chip、条目/空日卡、编辑纸张与格式栏去普通描边，改语义填充/轻阴影；保留选择圈、选中卡 2dp、引用竖线等语义线。8 张图重渲染。
- **Settings**：主页面卡片阴影回到轻层级、彩色卡无阴影，导入/导出/开关/时间块按 3.3.3 去静息描边；选择面板未选中选项无描边、选中仅保留状态轮廓，字段静息无边框、聚焦 2dp、错误 1.5dp，主题面板同步；悬浮导航去外圈/选中阴影、底距 10px、背景对齐；设置版本、更新就绪与更新说明中的占位统一为 3.3.3。18 张 Settings 图重渲染。
- **设计规范**：更新 [design-proposal/README.md](design-proposal/README.md)、[expressive-outline-free-design.md](expressive-outline-free-design.md)、[expressive-design-system.md](expressive-design-system.md)、[expressive-home-design.md](expressive-home-design.md)、[expressive-search-design.md](expressive-search-design.md)、[expressive-footprint-design.md](expressive-footprint-design.md)、[expressive-diary-design.md](expressive-diary-design.md)、[expressive-settings-design.md](expressive-settings-design.md)，去掉“旧图稿仍保留描边/叠压”等过时说明，回写 3.3.1–3.3.3 的导航、间距、Hero、去描边、底栏让位与尺寸事实。图稿仍是概念样张，动态色/日期/示例数据不代表实现值；真实像素基线始终是 `app/src/screenshotTestDefaultDebug/reference/`。
- **图稿验证**：用系统 Chrome headless 按原逻辑视口重渲染，`--force-device-scale-factor=2.75`；竖屏 393×852、完整足迹 393×1400、宽屏按 840×420 / 840×1400 / 840×600、设置完整页 393×1912；共更新 48 张 PNG，`brand-page-sun.png` 未变。浅/深/高对比规则、宽屏、空态、日期/主题/选择面板、导航与更新弹层均复核；图稿中高对比强描边继续由实现和截图基线覆盖。
- **验证**：`python3 tools/verify_docs.py`（`Documentation/configuration checks passed`）与 `git diff --check`（退出码 0）均通过；变更仅在 `.refactor/`，未运行应用单测/截图/构建/发布。提交信息 `docs(design): sync mockups with 3.3.3 implementation`，完成后推送 `main`；`v3.3.3` tag、APK、update.json 与已发布资产保持原样。
