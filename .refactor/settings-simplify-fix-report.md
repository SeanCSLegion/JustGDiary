# 3.0.0 后待发布修复：设置页移除 Advanced 折叠并精简存储

- 记录时间：2026-12-27（Asia/Shanghai）
- 开工基线：`git log -3` → HEAD `a70660eb5bd80b5104a1b4a84c1117d3aa766c8e chore: update refactor state`（其下 `595ae1d fix(quick-write): make quick write button compact and floating`、`dab3483 chore: update refactor state`）；`git status --short --branch` → `## main...origin/main [ahead 2]`，工作区干净。最新发布仍为 **3.0.0 / v3.0.0**。
- 本轮范围：设置页文案 / 展示结构与必要测试；不改设置业务、持久化、备份、存储测量与孤儿图清理、更新检查/镜像回退/下载任务逻辑、权限与通知行为；不改版本号、不打 tag、不打包、不上传。
- 长期规则（已写入 [c-design-direction.md](c-design-direction.md) §1.3、[docs/screens/settings.md](../docs/screens/settings.md) 与 [STATE.md](STATE.md) 长期约定）：**设置页的设置项不使用折叠、展开或二级菜单；所有设置项直接显示在一级列表里；不需要给用户看的内容应当实际删除，而不是藏起来。**

## 1. 移除 / 保留的文案与能力

### 1.1 移除的 UI 与代码

- **Advanced 折叠区**：删除 `SettingsBody` 的 `initiallyAdvancedExpanded`、`advancedExpanded`、`rememberSaveable` 展开状态；删除 `ExpandableRow`（`SettingsRows.kt`）及专用 `SettingsIcons.advanced` 图标入口；删除 `settings_advanced` / `settings_advanced_sub` / `settings_advanced_expanded` / `settings_advanced_collapsed` 中英资源。
- **更新源展示**：删除 Settings 的 `updateSource` 参数、`updateSourceLabel` 映射与“更新源”诊断行；删除 `update_source_github` / `update_source_mirror` / `update_source_title` / `update_source_checking` / `update_source_unchecked` / `update_source_unavailable` / `update_source_line` 中英资源。更新状态、更新完成/确认对话框均不再显示来源。
- **下载通知来源文案**：`ReleaseDownloadNotification.notificationInfo` 移除 `source` 参数与 `sourceLabel`，只显示进度；`ReleaseDownloadWorker` 相应停止把 source 传入通知文案。Worker 内部仍保留 `activeSource`、`progressData` 与 `onSource` 切换逻辑，镜像/GitHub 候选回退、校验、下载与进度数据不变。
- **存储分类明细**：删除 `settings_storage_sub`（Journal / Images / Backups 与中文“日记 / 图片 / 备份”），`ValueRow` 删除仅为三行明细添加的 `subMaxLines` 参数；存储行现在只在 sub 显示一次 `settings_storage_total`（`Total X` / `共 X`），value 为空，不重复显示总数。
- **旧测试 / 预览**：删除 `SettingsAdvancedCopyTest.kt`（3 tests），替换为 `SettingsSimplifiedCopyTest.kt`（5 tests）；删除 `C65SettingsPreviews.kt` 及 `settings_advanced`、`settings_advanced_font_scale_2` 两张 reference（含空 reference 目录）。

### 1.2 保留的能力与文案

- **更新镜像凭证**：改为普通 `ValueRow`，直接放在“检查更新”下方，不再需要展开；保留 `update_mirror_auth_title` / `_sub` / `_configured` / `_not_configured`、`MirrorAuthDialog`、`mirrorAuthConfigured` 状态、保存/清除与备份口令加密/恢复流程。`onEditMirrorAuth` 点击路径不变。
- **检查更新**：仍直接显示在关于卡片中；`updateEnabled` / 状态文案（检查中、下载进度、已是最新、发现新版本、更新已就绪、失败）保留，但不拼来源。`SettingsUpdateController` 与 `UpdateSource` 内部状态保留，用于重试顺序、回退与诊断。
- **设置业务**：设置读写、导入/导出、备份口令保护、覆盖导入安全提示、权限申请、提醒、存储测量、孤儿图清理、数据库统计、更新检查/下载/安装行为均未改。
- **存储计算**：`StorageUsage.databaseBytes / imagesBytes / backupBytes / totalBytes` 与 `StorageUsageTest` 原样保留；只是不再把分项展示给用户。
- **其他设置项与文案**：语言、主题、动态取色、周起始、自动记录时间、位置权限、分享时间、历史编辑、提醒、导出/导入、安全后果提示等保持。

## 2. 存储行与设置页结构

- 数据分组存储行：标题 `Storage` / `存储占用`，副标题仅 `Total 23 MB` / `共 23 MB`（测试数据总字节 22,754,099），无 Journal / Images / Backups 或“日记 / 图片 / 备份”分项，无重复总数。
- 关于分组：`Check for updates` → `Update mirror credentials` 两行直接可见；无 `Advanced` / `高级`、无折叠箭头/展开状态、无更新源标题或来源值。
- 中英文文案与语义树均按同一结构；设置页没有折叠或二级菜单入口。

## 3. 测试与验证

### 3.1 新增/替换测试

[SettingsSimplifiedCopyTest.kt](../app/src/test/java/com/cov/justdiary/ui/settings/SettingsSimplifiedCopyTest.kt)（5 tests）：

1. 英文：默认设置页无 Advanced/折叠入口、更新源不出现在可见文本/contentDescription/stateDescription；检查更新可点击，镜像凭证行直接可见并可点击进入。
2. 英文：存储行只出现一次总大小，无 Images / Backups 分类明细。
3. 中文：无高级/折叠入口、无更新源；检查更新与更新镜像凭证直接可达。
4. 中文：存储只出现一次“共 X”，无图片/备份分类明细。
5. 下载进度通知正文仅含进度，不含 Update source / GitHub / Update mirror / 更新源 / 更新镜像。

### 3.2 门禁结果

- `./gradlew :app:assembleDebug :app:testDebugUnitTest --console=plain` → **BUILD SUCCESSFUL**；**108 suites / 839 tests / 0 failures / 0 errors / 0 skipped**（基线 837，移除旧 3 tests、新增 5 tests；suite 数不变）。
- 追加 `--rerun-tasks`：**108 suites / 839 tests / 0-0-0**，**29 条 warning**（与既有基线一致，未新增）。
- `./gradlew :app:testDebugScreenshotTestDefaultTestSuite --rerun-tasks --console=plain` → **8 suites / 50 tests / 0 failures / 0 errors / 0 skipped（50/50）**；删除 C65SettingsPreviews 后 suite 数从 9 降为 8。
- `python3 tools/verify_docs.py` PASS；`git diff --check` 0。

## 4. 截图 before / after / diff 与哈希

### 4.1 范围

- before：52 张（HEAD `a70660e` 的 reference，含 2 张 advanced）；after：**50 张**。
- **4 张更新**：`settings_light`、`settings_dark`、`settings_font_scale_2`、`settings_high_contrast`；变化只在 Data / About 区域（存储只留总大小、镜像凭证直接显示、移除 Advanced/更新源导致的下移），上方 General–Reminders 像素不变。
- **2 张删除**：`settings_advanced`、`settings_advanced_font_scale_2`（不再有对应 preview）。
- **46 张未变**（含 `m3_upgrade_passphrase_dialog`、其它所有页面与设置相关基线逐字节不变）；无新增、无 range 外 diff。
- 逐张检查 light/dark/HC/fontScale 2.0：无裁切、无重叠，存储只显示一次总数，更新镜像凭证行及 Configured/Not configured 完整可见；2.0× 长标题换行但不截断。

### 4.2 变化像素

| 图片（preview） | 变化像素 | 占比 | bbox (px) |
|---|---:|---:|---|
| `SettingsLightPreview_settings_light` | 244,169 | 5.90% | `[44,2471,946,3444]` |
| `SettingsDarkPreview_settings_dark` | 244,499 | 5.91% | `[44,2471,946,3444]` |
| `SettingsHighContrastPreview_settings_high_contrast` | 255,317 | 6.17% | `[44,2476,946,3452]` |
| `SettingsFontScale2Preview_settings_font_scale_2` | 395,527 | 4.84% | `[44,4592,946,6434]` |

### 4.3 变化与删除文件的 SHA-256

| 文件 | before SHA-256 | after SHA-256 |
|---|---|---|
| `SettingsLightPreview_settings_light_593b6c5e_0.png` | `46b5031c79c55bf29d0739740a1f6db04a0bc6f75090bd7f078a07d70c3b1ee4` | `6bd89c1c7bea65717495f24cb848254dbc50dad0e643fdca114c78cc392c35f2` |
| `SettingsDarkPreview_settings_dark_e61bea44_0.png` | `0cb9e75c0530e154afa9607db187a61dd2d7ef6f4a88928d80a0fe8701088756` | `97bcaed4d57a95c66f1c1d51a9691d70cfddc263a03ebec9e38eb4ae1b9daa76` |
| `SettingsHighContrastPreview_settings_high_contrast_b8ca897e_0.png` | `765a66c414258a4fef003de13a7bfb136772f3b661031753f13538913469cb6f` | `e64cb8073958e4dce6ab695308236a5358d217e82a4f8d171fdfc710155c4e70` |
| `SettingsFontScale2Preview_settings_font_scale_2_5bb5c444_0.png` | `3bec6d0e0034db5858f60f6a90f369947e0ee922d182e3f64a96c462a0b05c9c` | `9d18dc3944b0de3bd39fd6bb5e8e1d102fb6c5ac49dab080d441235ff95293fd` |
| `SettingsAdvancedPreview_settings_advanced_dc38bbf2_0.png`（删除） | `beda97c4502eb8798b94156235f0f1bd92f41ffb6c7e214c857e729238d032b7` | — |
| `SettingsAdvancedFontScale2Preview_settings_advanced_font_scale_2_99e19705_0.png`（删除） | `216bef755435a3b5d2c26e50d62afb805a7a3f1953727bd1e04daccfe6006e73` | — |

### 4.4 证据目录

- [settings-simplify-fix-diff/before/](settings-simplify-fix-diff/before/)（52）、[after/](settings-simplify-fix-diff/after/)（50，与工作区 reference 逐字节一致）、[diff/](settings-simplify-fix-diff/diff/)（4 张差异可视化）。
- [diff-stats.json](settings-simplify-fix-diff/diff-stats.json)、[preview-hashes.txt](settings-simplify-fix-diff/preview-hashes.txt)、[before-sha256.txt](settings-simplify-fix-diff/before-sha256.txt)、[after-sha256.txt](settings-simplify-fix-diff/after-sha256.txt)、[diff-sha256.txt](settings-simplify-fix-diff/diff-sha256.txt)、[reference-after-sha256.txt](settings-simplify-fix-diff/reference-after-sha256.txt)、[SHA256SUMS.txt](settings-simplify-fix-diff/SHA256SUMS.txt)。
- reference manifest SHA-256（`reference-after-sha256.txt`）：`5261da50a40ea88f13aba552f39caa4fff30eb5d28a8f0ba88d58871e87a7155`；证据总 manifest SHA-256（`SHA256SUMS.txt`）：`941b4b96b7eab30c18fbe0977a7cb12c383edfb33364660e5951306426cca512`。

## 5. 文档、提交与回滚

- 更新：`docs/screens/settings.md`（长期规则 + 当前结构/存储/更新源说明）、`docs/update-source-mirror.md`（入口与当前 UI 展示）、`docs/release.md`（发布后验证路径）、[c-design-direction.md](c-design-direction.md) §1.3 长期规则与 §18 实施记录、[ROADMAP-3.0.md](ROADMAP-3.0.md)；README 未描述 Advanced/更新源展示，无需改动。`c6-5-settings-copy-report.md` 增补被本轮纠正的说明。
- 修复提交：`fix(settings): remove advanced fold and simplify storage`（实现、测试、4 refs 更新 + 2 refs 删除、报告/证据、文档、设计/路线图）；随后 `chore: update refactor state`（仅 STATE，写实际 fix 提交哈希）。
- 回滚：revert 本次 fix 提交即回到 `a70660e`；无 schema、依赖、数据或版本变更。3.0.0 仍保持已发布，**本轮不打包、不上传**。
