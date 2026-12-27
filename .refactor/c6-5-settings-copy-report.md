# C6.5：Settings 文案精简与高级内容收起

> 注：本报告的 Advanced 折叠区已在 3.0.0 后被用户明确撤销；当前规则是设置页不折叠、不藏项。修订见 [settings-simplify-fix-report.md](settings-simplify-fix-report.md)。本报告保留为历史记录。

- 记录时间：2026-12-27（Asia/Shanghai）
- 开工确认：HEAD `8f7bd19 chore: update refactor state`、`git status` 干净（`main...origin/main [ahead 42]`）；开工基线 **103 suites / 814 tests、49 张 reference**。
- 范围：只做 C6.5——Settings 默认列表文案去重/精简；更新源诊断与更新镜像凭证收进默认收起的 **Advanced** 区域；中英资源同步；Settings 相关截图与必要测试。**不开始 C6.6/C7**；不改业务逻辑、设置写入/生效行为、存储、权限、提醒、备份/导入流程；不新增/删除设置项。
- 结果摘要：**104 suites / 817 tests**（+1 suite / +3 tests）；**51/51 screenshot**（before 49 → after 51：**5 张更新 + 2 张新增**，44 张旧图逐字节不变，无无关旧图变化）；**29 条既有 warning**；`verify_docs` PASS。**未发现 2.0× 新裁切/重叠**；之前 2.0× 的 storage 明细省略号也通过 3 行副标题修正。**停在 C6.5，不开始 C6.6/C7。**

## 1. 改了什么

1. **默认列表去重**：删除 Language / Theme / Week start / Share time / Reminder time 的重复副标题；保留有信息量的短句并缩短（Dynamic color、Auto-record time、Location permission、History edit、Journal reminder、Notification permission、Storage、Import、Export）。
2. **关于 / 更新**：原 `Version` 行改为可见的 **Check for updates**（右侧仍显示 `2.0.10`；状态显示在行下，不再拼 `Update source:`）；更新状态/对话框不再显示更新源；About 末尾新增 **Advanced**；`UpdaterUiState -> updateStatus / updateSource` 只影响展示。
3. **高级区域**：默认收起；展开后显示 **Update source** 诊断与 **Update mirror credentials**（`Optional · stored locally`，Configured/Not configured）；点击仍打开原 `MirrorAuthDialog`；`onCheckUpdate` / `onEditMirrorAuth` 等回调与写入流程完全未改。
4. **术语与安全**：用户可见的“对象存储镜像”改为“更新镜像 / 更新镜像凭证”；RAM、AccessKey、justdiary/ 路径、签名、回退 GitHub 不再出现在默认列表（只在高级入口/凭据对话框内按需出现）。覆盖导入、备份口令不保存、忘记无法恢复、口令错误无法恢复且不导入任何内容等安全提示全部保留，只缩短。
5. **可访问性**：新增 `ExpandableRow`（`Role.Button` + `StateDescription` = Expanded/Collapsed；箭头旋转，不引入新动效）；`rememberSaveable` 保存展开态；新增 `SettingsAdvancedCopyTest` 覆盖默认隐藏、旧入口可达、展开后可达及中文本地化。
6. **2.0× 小修**：`ValueRow` 增加 `subMaxLines` 参数，仅 Storage 明细用 3 行，避免 2.0× 原有省略号（`Backu…`）；未改行样式/字体/间距/其他组件默认值。
7. **错误文案兜底**：`SettingsUpdateController` 三处硬编码英文兜底、`BackupService` 硬编码中文“口令不正确…”改走中英资源；不改错误类型/重试/失败流程。

## 2. 高级区域与旧入口可达性

- **默认（收起）**：About 只有 `Check for updates` 与 `Advanced` 两行；`Update source`、`Update mirror credentials` 不在语义树中（测试断言 `assertDoesNotExist`）。默认列表不再出现 `GitHub` / `Update source` / `AccessKey` / `RAM` / `justdiary/`。
- **展开**：点 `Advanced` 后出现 `Update source`（GitHub / Update mirror；未检查/检查中/不可用分别为 Not checked yet / Checking… / Unavailable）与 `Update mirror credentials` 行；状态描述从 Collapsed 变 Expanded（中文“已收起/已展开”）。
- **可达性**：`Check for updates` 仍可点击并回调 `onCheckUpdate`；`Advanced -> Update mirror credentials` 仍可点击并回调 `onEditMirrorAuth`（`SettingsScreen` 仍打开原 `MirrorAuthDialog`，其保存/清除/回填/备份口令导出逻辑未改）。旧入口不是被删除，而是默认收起。
- **更新弹窗**：`Available` 只保留版本标题 + release notes（去掉来源行）；`Ready` 只保留版本与 Android 安装确认（去掉来源）；`Failed` 仍显示错误文本以保留诊断，兜底文案走资源。`update_source_line` 仍用于下载通知；`update_source_mirror` 值改为 `Update mirror`。
- **2.0 展开态**：新增 `settings_advanced_font_scale_2` 预览（360×3000，`initiallyAdvancedExpanded=true`）确认 source/credentials/status 完整显示，无省略号或重叠；1.0× 展开态另见 `settings_advanced`。

## 3. 完整文案审计（before → after → 理由）

范围：Settings UI 引用的 **115 个现存资源键** + **6 个删除键** + 仍用于下载通知的 `update_source_line`（共 122 个；下表按 UI 分组，未改的也逐项列出，after=before）。动态值（版本号、时间、存储字节数、当前语言/主题/周起始/权限状态）不重复列为 key。`Cancel/OK/Save` 与 TalkBack 模板见 A.25；运行期错误详情（供应商异常 message）不属于本轮 UI 文案，保留原样。

### A.1 页头与分组标题

| 资源键 | Before（EN ｜ ZH） | After（EN ｜ ZH） | 理由 |
|---|---|---|---|
| `settings_title` | EN: Settings<br>ZH: 设置 | EN: Settings<br>ZH: 设置 | 页头与分组标题已是最短名词，保留。 |
| `settings_section_general` | EN: General<br>ZH: 通用 | EN: General<br>ZH: 通用 | 页头与分组标题已是最短名词，保留。 |
| `settings_section_time` | EN: Time<br>ZH: 时间 | EN: Time<br>ZH: 时间 | 页头与分组标题已是最短名词，保留。 |
| `settings_section_privacy` | EN: Privacy<br>ZH: 隐私 | EN: Privacy<br>ZH: 隐私 | 页头与分组标题已是最短名词，保留。 |
| `settings_section_diary` | EN: Diary<br>ZH: 日记 | EN: Diary<br>ZH: 日记 | 页头与分组标题已是最短名词，保留。 |
| `settings_section_remind` | EN: Reminders<br>ZH: 提醒 | EN: Reminders<br>ZH: 提醒 | 页头与分组标题已是最短名词，保留。 |
| `settings_section_data` | EN: Data<br>ZH: 数据 | EN: Data<br>ZH: 数据 | 页头与分组标题已是最短名词，保留。 |
| `settings_section_about` | EN: About<br>ZH: 关于 | EN: About<br>ZH: 关于 | 页头与分组标题已是最短名词，保留。 |

### A.2 语言

| 资源键 | Before（EN ｜ ZH） | After（EN ｜ ZH） | 理由 |
|---|---|---|---|
| `settings_language` | EN: Language<br>ZH: 语言 | EN: Language<br>ZH: 语言 | 标题 + 当前值已说明用途；删掉重复的 “Display language of the app”。选项是固定语言名。 |
| `settings_language_sub` | EN: Display language of the app<br>ZH: 应用内显示语言 | —（移除） | 标题 + 当前值已说明用途；删掉重复的 “Display language of the app”。选项是固定语言名。 |
| `settings_lang_system` | EN: Follow system<br>ZH: 跟随系统 | EN: Follow system<br>ZH: 跟随系统 | 标题 + 当前值已说明用途；删掉重复的 “Display language of the app”。选项是固定语言名。 |
| `settings_lang_zh` | EN: 中文<br>ZH: 中文 | EN: 中文<br>ZH: 中文 | 标题 + 当前值已说明用途；删掉重复的 “Display language of the app”。选项是固定语言名。 |
| `settings_lang_en` | EN: English<br>ZH: English | EN: English<br>ZH: English | 标题 + 当前值已说明用途；删掉重复的 “Display language of the app”。选项是固定语言名。 |

### A.3 主题

| 资源键 | Before（EN ｜ ZH） | After（EN ｜ ZH） | 理由 |
|---|---|---|---|
| `settings_theme` | EN: Theme<br>ZH: 主题 | EN: Theme<br>ZH: 主题 | 标题 + 当前值 + 选项已自明；删掉重复的 “Light, dark, or follow system”。 |
| `settings_theme_sub` | EN: Light, dark, or follow system<br>ZH: 浅色、深色或跟随系统 | —（移除） | 标题 + 当前值 + 选项已自明；删掉重复的 “Light, dark, or follow system”。 |
| `settings_theme_system` | EN: Follow system<br>ZH: 跟随系统 | EN: Follow system<br>ZH: 跟随系统 | 标题 + 当前值 + 选项已自明；删掉重复的 “Light, dark, or follow system”。 |
| `settings_theme_light` | EN: Light<br>ZH: 浅色 | EN: Light<br>ZH: 浅色 | 标题 + 当前值 + 选项已自明；删掉重复的 “Light, dark, or follow system”。 |
| `settings_theme_dark` | EN: Dark<br>ZH: 深色 | EN: Dark<br>ZH: 深色 | 标题 + 当前值 + 选项已自明；删掉重复的 “Light, dark, or follow system”。 |

### A.4 动态取色

| 资源键 | Before（EN ｜ ZH） | After（EN ｜ ZH） | 理由 |
|---|---|---|---|
| `settings_dynamic_color` | EN: Dynamic color<br>ZH: 动态取色 | EN: Dynamic color<br>ZH: 动态取色 | 需要解释动态取色跟随壁纸；保留一行短句。 |
| `settings_dynamic_color_sub` | EN: Match your wallpaper<br>ZH: 跟随壁纸取色 | EN: Match your wallpaper<br>ZH: 跟随壁纸取色 | 需要解释动态取色跟随壁纸；保留一行短句。 |

### A.5 周起始

| 资源键 | Before（EN ｜ ZH） | After（EN ｜ ZH） | 理由 |
|---|---|---|---|
| `settings_week_start` | EN: Start of the week<br>ZH: 一周从哪一天开始 | EN: Week starts on<br>ZH: 一周从哪天开始 | 标题缩为 “Week starts on”，当前值 Monday 即说明；删掉 “Calendar week starts on”。 |
| `settings_week_start_sub` | EN: Calendar week starts on<br>ZH: 日历周起始于 | —（移除） | 标题缩为 “Week starts on”，当前值 Monday 即说明；删掉 “Calendar week starts on”。 |
| `settings_week_monday` | EN: Monday<br>ZH: 周一 | EN: Monday<br>ZH: 周一 | 标题缩为 “Week starts on”，当前值 Monday 即说明；删掉 “Calendar week starts on”。 |
| `settings_week_sunday` | EN: Sunday<br>ZH: 周日 | EN: Sunday<br>ZH: 周日 | 标题缩为 “Week starts on”，当前值 Monday 即说明；删掉 “Calendar week starts on”。 |

### A.6 自动记录时间

| 资源键 | Before（EN ｜ ZH） | After（EN ｜ ZH） | 理由 |
|---|---|---|---|
| `settings_auto_time` | EN: Auto-record time<br>ZH: 自动记录时间 | EN: Auto-record time<br>ZH: 自动记录时间 | 标题保留；副标题说明开关效果，改为更短、语法正确的短句。 |
| `settings_auto_time_sub` | EN: Show each entry time<br>ZH: 显示片段时间 | EN: Show time for each entry<br>ZH: 显示每条日记的时间 | 标题保留；副标题说明开关效果，改为更短、语法正确的短句。 |

### A.7 位置权限

| 资源键 | Before（EN ｜ ZH） | After（EN ｜ ZH） | 理由 |
|---|---|---|---|
| `settings_loc_permission` | EN: Location permission<br>ZH: 位置权限 | EN: Location permission<br>ZH: 位置权限 | 原副标题 “Stored on this device” 不说明权限用途；改为 “For adding places”。状态/操作值缩短，保持可操作性并避免值列省略。 |
| `settings_loc_permission_sub` | EN: Stored on this device<br>ZH: 仅保存在本机 | EN: For adding places<br>ZH: 仅用于添加地点 | 原副标题 “Stored on this device” 不说明权限用途；改为 “For adding places”。状态/操作值缩短，保持可操作性并避免值列省略。 |
| `settings_loc_none` | EN: Not granted<br>ZH: 未授权 | EN: Not granted<br>ZH: 未授权 | 原副标题 “Stored on this device” 不说明权限用途；改为 “For adding places”。状态/操作值缩短，保持可操作性并避免值列省略。 |
| `settings_loc_exact` | EN: Precise<br>ZH: 精确 | EN: Precise<br>ZH: 精确 | 原副标题 “Stored on this device” 不说明权限用途；改为 “For adding places”。状态/操作值缩短，保持可操作性并避免值列省略。 |
| `settings_loc_fuzzy` | EN: Approximate<br>ZH: 模糊 | EN: Approximate<br>ZH: 模糊 | 原副标题 “Stored on this device” 不说明权限用途；改为 “For adding places”。状态/操作值缩短，保持可操作性并避免值列省略。 |
| `settings_loc_denied` | EN: Denied — enable in system settings<br>ZH: 已拒绝，去系统设置开启 | EN: Denied — open Settings<br>ZH: 已拒绝，去系统设置 | 原副标题 “Stored on this device” 不说明权限用途；改为 “For adding places”。状态/操作值缩短，保持可操作性并避免值列省略。 |
| `settings_loc_services_off` | EN: Location services are off<br>ZH: 定位服务已关闭 | EN: Location services off<br>ZH: 定位服务已关闭 | 原副标题 “Stored on this device” 不说明权限用途；改为 “For adding places”。状态/操作值缩短，保持可操作性并避免值列省略。 |

### A.8 分享时间

| 资源键 | Before（EN ｜ ZH） | After（EN ｜ ZH） | 理由 |
|---|---|---|---|
| `settings_share_time` | EN: Show time in shared image<br>ZH: 分享时显示时间 | EN: Time in shared image<br>ZH: 分享图显示时间 | 标题已说明；删掉重复的 “Affects shared images only”。标题缩短为 “Time in shared image”，1.0× 单行。 |
| `settings_share_time_sub` | EN: Affects shared images only<br>ZH: 仅影响分享图 | —（移除） | 标题已说明；删掉重复的 “Affects shared images only”。标题缩短为 “Time in shared image”，1.0× 单行。 |

### A.9 历史编辑

| 资源键 | Before（EN ｜ ZH） | After（EN ｜ ZH） | 理由 |
|---|---|---|---|
| `settings_history_edit` | EN: Edit or delete past entries<br>ZH: 允许编辑或删除历史片段 | EN: Edit or delete past entries<br>ZH: 允许编辑或删除历史片段 | 保留重要后果：只能编辑/删除已有日记、不能新增；副标题缩为 “No new entries”。 |
| `settings_history_edit_sub` | EN: Existing entries only; no new ones<br>ZH: 只能处理已有片段，不能新增 | EN: No new entries<br>ZH: 不能新增日记 | 保留重要后果：只能编辑/删除已有日记、不能新增；副标题缩为 “No new entries”。 |

### A.10 提醒

| 资源键 | Before（EN ｜ ZH） | After（EN ｜ ZH） | 理由 |
|---|---|---|---|
| `settings_remind_enabled` | EN: Journal reminder<br>ZH: 写日记提醒 | EN: Journal reminder<br>ZH: 写日记提醒 | 提醒标题保留；副标题缩为 “Remind me on blank days”；时间行删去无信息的 “Daily”。 |
| `settings_remind_enabled_sub` | EN: Remind me when a day is blank<br>ZH: 当天没写日记时提醒我 | EN: Remind me on blank days<br>ZH: 当天没写时提醒 | 提醒标题保留；副标题缩为 “Remind me on blank days”；时间行删去无信息的 “Daily”。 |
| `settings_remind_time` | EN: Reminder time<br>ZH: 提醒时间 | EN: Reminder time<br>ZH: 提醒时间 | 提醒标题保留；副标题缩为 “Remind me on blank days”；时间行删去无信息的 “Daily”。 |
| `settings_remind_time_sub` | EN: Daily<br>ZH: 每天提醒 | —（移除） | 提醒标题保留；副标题缩为 “Remind me on blank days”；时间行删去无信息的 “Daily”。 |

### A.11 通知权限

| 资源键 | Before（EN ｜ ZH） | After（EN ｜ ZH） | 理由 |
|---|---|---|---|
| `settings_notif_permission` | EN: Notification permission<br>ZH: 通知权限 | EN: Notification permission<br>ZH: 通知权限 | 保留权限后果；副标题缩为 “Needed for reminders”，Off 值不变。 |
| `settings_notif_permission_sub` | EN: Reminders won\'t arrive when off<br>ZH: 关闭后无法收到提醒 | EN: Needed for reminders<br>ZH: 提醒需要此权限 | 保留权限后果；副标题缩为 “Needed for reminders”，Off 值不变。 |
| `settings_notif_off` | EN: Off<br>ZH: 未开启 | EN: Off<br>ZH: 未开启 | 保留权限后果；副标题缩为 “Needed for reminders”，Off 值不变。 |

### A.12 存储

| 资源键 | Before（EN ｜ ZH） | After（EN ｜ ZH） | 理由 |
|---|---|---|---|
| `settings_storage` | EN: Storage<br>ZH: 存储占用 | EN: Storage<br>ZH: 存储占用 | 分类明细是有效状态，保留；2.0× 允许 3 行以完整显示三项（不再 “Backu…” 截断）；Total 值保留。 |
| `settings_storage_sub` | EN: Journal %1$s · Images %2$s · Backups %3$s<br>ZH: 日记 %1$s · 图片 %2$s · 备份 %3$s | EN: Journal %1$s · Images %2$s · Backups %3$s<br>ZH: 日记 %1$s · 图片 %2$s · 备份 %3$s | 分类明细是有效状态，保留；2.0× 允许 3 行以完整显示三项（不再 “Backu…” 截断）；Total 值保留。 |
| `settings_storage_total` | EN: Total %1$s<br>ZH: 共 %1$s | EN: Total %1$s<br>ZH: 共 %1$s | 分类明细是有效状态，保留；2.0× 允许 3 行以完整显示三项（不再 “Backu…” 截断）；Total 值保留。 |

### A.13 导出

| 资源键 | Before（EN ｜ ZH） | After（EN ｜ ZH） | 理由 |
|---|---|---|---|
| `settings_export` | EN: Export all entries<br>ZH: 导出全部日记 | EN: Export backup<br>ZH: 导出备份 | “Export all entries” → “Export backup”，与 Import backup 对齐；默认列表不再提 encrypted mirror credentials；失败文案缩短。 |
| `settings_export_sub` | EN: Entries, settings, and optional encrypted mirror credentials<br>ZH: 备份包含日记与设置，可选加密保存镜像凭证 | EN: Entries and settings<br>ZH: 日记与设置 | “Export all entries” → “Export backup”，与 Import backup 对齐；默认列表不再提 encrypted mirror credentials；失败文案缩短。 |
| `settings_export_busy` | EN: Generating backup…<br>ZH: 正在生成备份… | EN: Generating backup…<br>ZH: 正在生成备份… | “Export all entries” → “Export backup”，与 Import backup 对齐；默认列表不再提 encrypted mirror credentials；失败文案缩短。 |
| `settings_export_failed_title` | EN: Export failed<br>ZH: 导出失败 | EN: Export failed<br>ZH: 导出失败 | “Export all entries” → “Export backup”，与 Import backup 对齐；默认列表不再提 encrypted mirror credentials；失败文案缩短。 |
| `settings_export_failed_msg` | EN: Something went wrong while generating or saving the backup. Please try again.<br>ZH: 生成或保存备份时出错，请重试。 | EN: Couldn’t create the backup. Please try again.<br>ZH: 无法生成备份，请重试。 | “Export all entries” → “Export backup”，与 Import backup 对齐；默认列表不再提 encrypted mirror credentials；失败文案缩短。 |

### A.14 导入

| 资源键 | Before（EN ｜ ZH） | After（EN ｜ ZH） | 理由 |
|---|---|---|---|
| `settings_import` | EN: Import backup<br>ZH: 导入备份 | EN: Import backup<br>ZH: 导入备份 | 导入/覆盖后果与结果提示保留；短句更短、同义；“object-storage mirror” 改 “更新镜像”；恢复说明缩短。 |
| `settings_import_sub` | EN: Restore entries from another device<br>ZH: 从其他设备恢复日记 | EN: Restore from another device<br>ZH: 从其他设备恢复 | 导入/覆盖后果与结果提示保留；短句更短、同义；“object-storage mirror” 改 “更新镜像”；恢复说明缩短。 |
| `settings_import_mode_title` | EN: Import mode<br>ZH: 导入方式 | EN: Import mode<br>ZH: 导入方式 | 导入/覆盖后果与结果提示保留；短句更短、同义；“object-storage mirror” 改 “更新镜像”；恢复说明缩短。 |
| `settings_import_mode_msg` | EN: Entries from the backup are merged into this device. When a day exists in both:<br>ZH: 备份里的日记会合并到本机。同一天既有本机日记又有备份日记时： | EN: Backup entries are merged into this device. If a day exists in both:<br>ZH: 备份日记会合并到本机。同一天两边都有时： | 导入/覆盖后果与结果提示保留；短句更短、同义；“object-storage mirror” 改 “更新镜像”；恢复说明缩短。 |
| `settings_import_skip` | EN: Skip existing<br>ZH: 跳过已有日记 | EN: Skip existing<br>ZH: 跳过已有日记 | 导入/覆盖后果与结果提示保留；短句更短、同义；“object-storage mirror” 改 “更新镜像”；恢复说明缩短。 |
| `settings_import_skip_hint` | EN: Skip — keep the entry already on this device<br>ZH: 跳过 —— 保留本机已有的那一天 | EN: Skip — keep this device’s day<br>ZH: 跳过 —— 保留本机这一天 | 导入/覆盖后果与结果提示保留；短句更短、同义；“object-storage mirror” 改 “更新镜像”；恢复说明缩短。 |
| `settings_import_overwrite` | EN: Overwrite existing<br>ZH: 覆盖已有日记 | EN: Overwrite existing<br>ZH: 覆盖已有日记 | 导入/覆盖后果与结果提示保留；短句更短、同义；“object-storage mirror” 改 “更新镜像”；恢复说明缩短。 |
| `settings_import_overwrite_hint` | EN: Overwrite — replace it with the backup version<br>ZH: 覆盖 —— 用备份里的那一天替换 | EN: Overwrite — replace this device’s day with the backup<br>ZH: 覆盖 —— 用备份替换本机这一天 | 导入/覆盖后果与结果提示保留；短句更短、同义；“object-storage mirror” 改 “更新镜像”；恢复说明缩短。 |
| `settings_import_busy` | EN: Importing backup…<br>ZH: 正在导入备份… | EN: Importing backup…<br>ZH: 正在导入备份… | 导入/覆盖后果与结果提示保留；短句更短、同义；“object-storage mirror” 改 “更新镜像”；恢复说明缩短。 |
| `settings_import_success_title` | EN: Import complete<br>ZH: 导入完成 | EN: Import complete<br>ZH: 导入完成 | 导入/覆盖后果与结果提示保留；短句更短、同义；“object-storage mirror” 改 “更新镜像”；恢复说明缩短。 |
| `settings_import_success_msg` | EN: Added %1$d days, skipped %2$d, overwritten %3$d (%4$d blocks, %5$d images).<br>ZH: 新增 %1$d 天，跳过 %2$d 天，覆盖 %3$d 天（共 %4$d 个编辑块、%5$d 张图片）。 | EN: Added %1$d days, skipped %2$d, overwritten %3$d (%4$d blocks, %5$d images).<br>ZH: 新增 %1$d 天，跳过 %2$d 天，覆盖 %3$d 天（共 %4$d 个编辑块、%5$d 张图片）。 | 导入/覆盖后果与结果提示保留；短句更短、同义；“object-storage mirror” 改 “更新镜像”；恢复说明缩短。 |
| `settings_import_failed_title` | EN: Import failed<br>ZH: 导入失败 | EN: Import failed<br>ZH: 导入失败 | 导入/覆盖后果与结果提示保留；短句更短、同义；“object-storage mirror” 改 “更新镜像”；恢复说明缩短。 |
| `settings_import_failed_msg` | EN: The backup file is invalid or the import failed. Please try again.<br>ZH: 备份文件无效或导入出错，请重试。 | EN: The backup file is invalid or the import failed. Please try again.<br>ZH: 备份文件无效或导入出错，请重试。 | 导入/覆盖后果与结果提示保留；短句更短、同义；“object-storage mirror” 改 “更新镜像”；恢复说明缩短。 |
| `settings_settings_restored` | EN: App settings were restored as well.<br>ZH: 已同时恢复应用设置。 | EN: Settings were restored too.<br>ZH: 已同时恢复设置。 | 导入/覆盖后果与结果提示保留；短句更短、同义；“object-storage mirror” 改 “更新镜像”；恢复说明缩短。 |
| `settings_mirror_credentials_restored` | EN: The object-storage mirror credentials were restored as well.<br>ZH: 已同时恢复对象存储镜像凭证。 | EN: Update mirror credentials were also restored.<br>ZH: 已同时恢复更新镜像凭证。 | 导入/覆盖后果与结果提示保留；短句更短、同义；“object-storage mirror” 改 “更新镜像”；恢复说明缩短。 |

### A.15 关于 / 检查更新

| 资源键 | Before（EN ｜ ZH） | After（EN ｜ ZH） | 理由 |
|---|---|---|---|
| `settings_version` | EN: Version<br>ZH: 版本 | —（移除） | 移除 “Version” 行标题，行标题直接为 “Check for updates”，右侧仍显示版本；状态文案不再拼更新源；Ready 状态用 “Update ready”；失败状态用 “Update failed”。 |
| `update_check` | EN: Check for updates<br>ZH: 检查更新 | EN: Check for updates<br>ZH: 检查更新 | 移除 “Version” 行标题，行标题直接为 “Check for updates”，右侧仍显示版本；状态文案不再拼更新源；Ready 状态用 “Update ready”；失败状态用 “Update failed”。 |
| `update_checking` | EN: Checking for updates…<br>ZH: 正在检查更新… | EN: Checking for updates…<br>ZH: 正在检查更新… | 移除 “Version” 行标题，行标题直接为 “Check for updates”，右侧仍显示版本；状态文案不再拼更新源；Ready 状态用 “Update ready”；失败状态用 “Update failed”。 |
| `update_current` | EN: You have the latest version<br>ZH: 已是最新版本 | EN: You have the latest version<br>ZH: 已是最新版本 | 移除 “Version” 行标题，行标题直接为 “Check for updates”，右侧仍显示版本；状态文案不再拼更新源；Ready 状态用 “Update ready”；失败状态用 “Update failed”。 |
| `update_available` | EN: Update available<br>ZH: 发现新版本 | EN: Update available<br>ZH: 发现新版本 | 移除 “Version” 行标题，行标题直接为 “Check for updates”，右侧仍显示版本；状态文案不再拼更新源；Ready 状态用 “Update ready”；失败状态用 “Update failed”。 |
| `update_failed` | EN: Update unavailable<br>ZH: 无法更新 | EN: Update failed<br>ZH: 更新失败 | 移除 “Version” 行标题，行标题直接为 “Check for updates”，右侧仍显示版本；状态文案不再拼更新源；Ready 状态用 “Update ready”；失败状态用 “Update failed”。 |
| `update_progress` | EN: Downloading update: %1$d%%<br>ZH: 正在下载更新：%1$d%% | EN: Downloading update: %1$d%%<br>ZH: 正在下载更新：%1$d%% | 移除 “Version” 行标题，行标题直接为 “Check for updates”，右侧仍显示版本；状态文案不再拼更新源；Ready 状态用 “Update ready”；失败状态用 “Update failed”。 |
| `update_ready_title` | EN: Download verified<br>ZH: 安装包校验通过 | EN: Update ready<br>ZH: 更新已就绪 | 移除 “Version” 行标题，行标题直接为 “Check for updates”，右侧仍显示版本；状态文案不再拼更新源；Ready 状态用 “Update ready”；失败状态用 “Update failed”。 |

### A.16 高级入口（新增）

| 资源键 | Before（EN ｜ ZH） | After（EN ｜ ZH） | 理由 |
|---|---|---|---|
| `settings_advanced` | —（新增） | EN: Advanced<br>ZH: 高级 | 新增默认收起的 Advanced 入口；展开/收起状态经 stateDescription 暴露给 TalkBack；不改设置写入路径。 |
| `settings_advanced_sub` | —（新增） | EN: Update source & credentials<br>ZH: 更新源与镜像凭证 | 新增默认收起的 Advanced 入口；展开/收起状态经 stateDescription 暴露给 TalkBack；不改设置写入路径。 |
| `settings_advanced_expanded` | —（新增） | EN: Expanded<br>ZH: 已展开 | 新增默认收起的 Advanced 入口；展开/收起状态经 stateDescription 暴露给 TalkBack；不改设置写入路径。 |
| `settings_advanced_collapsed` | —（新增） | EN: Collapsed<br>ZH: 已收起 | 新增默认收起的 Advanced 入口；展开/收起状态经 stateDescription 暴露给 TalkBack；不改设置写入路径。 |

### A.17 更新源诊断（高级内）

| 资源键 | Before（EN ｜ ZH） | After（EN ｜ ZH） | 理由 |
|---|---|---|---|
| `update_source_title` | —（新增） | EN: Update source<br>ZH: 更新源 | 更新源诊断移入高级；“Object-storage mirror” → “Update mirror”；未知状态显示 Not checked yet / Checking… / Unavailable，默认列表不显示来源。 |
| `update_source_unchecked` | —（新增） | EN: Not checked yet<br>ZH: 尚未检查 | 更新源诊断移入高级；“Object-storage mirror” → “Update mirror”；未知状态显示 Not checked yet / Checking… / Unavailable，默认列表不显示来源。 |
| `update_source_checking` | —（新增） | EN: Checking…<br>ZH: 检查中… | 更新源诊断移入高级；“Object-storage mirror” → “Update mirror”；未知状态显示 Not checked yet / Checking… / Unavailable，默认列表不显示来源。 |
| `update_source_unavailable` | —（新增） | EN: Unavailable<br>ZH: 暂不可用 | 更新源诊断移入高级；“Object-storage mirror” → “Update mirror”；未知状态显示 Not checked yet / Checking… / Unavailable，默认列表不显示来源。 |
| `update_source_github` | EN: GitHub<br>ZH: GitHub | EN: GitHub<br>ZH: GitHub | 更新源诊断移入高级；“Object-storage mirror” → “Update mirror”；未知状态显示 Not checked yet / Checking… / Unavailable，默认列表不显示来源。 |
| `update_source_mirror` | EN: Object-storage mirror<br>ZH: 对象存储镜像 | EN: Update mirror<br>ZH: 更新镜像 | 更新源诊断移入高级；“Object-storage mirror” → “Update mirror”；未知状态显示 Not checked yet / Checking… / Unavailable，默认列表不显示来源。 |

### A.18 更新镜像凭证入口（高级内）

| 资源键 | Before（EN ｜ ZH） | After（EN ｜ ZH） | 理由 |
|---|---|---|---|
| `update_mirror_auth_title` | EN: Object-storage mirror credentials<br>ZH: 对象存储镜像凭证 | EN: Update mirror credentials<br>ZH: 更新镜像凭证 | “对象存储镜像凭证” → “更新镜像凭证”；默认列表不再显示 RAM/AccessKey 等技术细节；副标题说明“可选、仅保存在本机”；原行仍只在高级展开后可达（点击打开原对话框）。 |
| `update_mirror_auth_sub` | EN: Read-only RAM key for signing APK downloads; stored on this device<br>ZH: 用于签名 APK 下载的只读 RAM 密钥，仅保存在本机 | EN: Optional · stored locally<br>ZH: 可选 · 仅保存在本机 | “对象存储镜像凭证” → “更新镜像凭证”；默认列表不再显示 RAM/AccessKey 等技术细节；副标题说明“可选、仅保存在本机”；原行仍只在高级展开后可达（点击打开原对话框）。 |
| `update_mirror_auth_configured` | EN: Configured<br>ZH: 已配置 | EN: Configured<br>ZH: 已配置 | “对象存储镜像凭证” → “更新镜像凭证”；默认列表不再显示 RAM/AccessKey 等技术细节；副标题说明“可选、仅保存在本机”；原行仍只在高级展开后可达（点击打开原对话框）。 |
| `update_mirror_auth_not_configured` | EN: Not configured<br>ZH: 未配置 | EN: Not configured<br>ZH: 未配置 | “对象存储镜像凭证” → “更新镜像凭证”；默认列表不再显示 RAM/AccessKey 等技术细节；副标题说明“可选、仅保存在本机”；原行仍只在高级展开后可达（点击打开原对话框）。 |

### A.19 更新镜像凭证对话框

| 资源键 | Before（EN ｜ ZH） | After（EN ｜ ZH） | 理由 |
|---|---|---|---|
| `update_mirror_auth_hint` | EN: Use a RAM AccessKey that can only read justdiary/. It is kept in app-private storage; an export can include it encrypted with your backup passphrase. If signing fails, the update falls back to GitHub.<br>ZH: 填写只对 justdiary/ 有读取权限的 RAM AccessKey。凭证保存在本机应用私有存储；导出备份时可用备份口令加密后随备份保存。签名失败时会回退 GitHub。 | EN: Optional read-only AccessKey for the update mirror. It stays in app-private storage; backups can include it encrypted with your backup passphrase. If it’s missing or doesn’t work, updates fall back to GitHub.<br>ZH: 可选的更新镜像只读 AccessKey。凭证保存在本机应用私有存储；导出备份时可用备份口令加密携带。未配置或无法使用时，更新会回退 GitHub。 | 对话框保留必要说明：去掉 RAM、justdiary/ 路径、签名等；保留只读 AccessKey、私有存储、可用备份口令加密、未配置/失败回退 GitHub；字段与按钮词保留。 |
| `update_mirror_auth_key_id` | EN: AccessKey ID<br>ZH: AccessKey ID | EN: AccessKey ID<br>ZH: AccessKey ID | 对话框保留必要说明：去掉 RAM、justdiary/ 路径、签名等；保留只读 AccessKey、私有存储、可用备份口令加密、未配置/失败回退 GitHub；字段与按钮词保留。 |
| `update_mirror_auth_key_secret` | EN: AccessKey Secret<br>ZH: AccessKey Secret | EN: AccessKey Secret<br>ZH: AccessKey Secret | 对话框保留必要说明：去掉 RAM、justdiary/ 路径、签名等；保留只读 AccessKey、私有存储、可用备份口令加密、未配置/失败回退 GitHub；字段与按钮词保留。 |
| `update_mirror_auth_save` | EN: Save<br>ZH: 保存 | EN: Save<br>ZH: 保存 | 对话框保留必要说明：去掉 RAM、justdiary/ 路径、签名等；保留只读 AccessKey、私有存储、可用备份口令加密、未配置/失败回退 GitHub；字段与按钮词保留。 |
| `update_mirror_auth_clear` | EN: Clear credentials<br>ZH: 清除凭证 | EN: Clear credentials<br>ZH: 清除凭证 | 对话框保留必要说明：去掉 RAM、justdiary/ 路径、签名等；保留只读 AccessKey、私有存储、可用备份口令加密、未配置/失败回退 GitHub；字段与按钮词保留。 |

### A.20 更新弹窗

| 资源键 | Before（EN ｜ ZH） | After（EN ｜ ZH） | 理由 |
|---|---|---|---|
| `update_available_title` | EN: Version %1$s is available<br>ZH: 发现版本 %1$s | EN: Version %1$s is available<br>ZH: 发现版本 %1$s | 更新对话框不再显示来源行；Ready 标题/正文缩短；保留版本号、安装确认和未知来源安装授权提示。 |
| `update_release_notes_empty` | EN: No release notes provided.<br>ZH: 此版本没有更新说明。 | EN: No release notes.<br>ZH: 暂无更新说明。 | 更新对话框不再显示来源行；Ready 标题/正文缩短；保留版本号、安装确认和未知来源安装授权提示。 |
| `update_download_install` | EN: Download<br>ZH: 下载 | EN: Download<br>ZH: 下载 | 更新对话框不再显示来源行；Ready 标题/正文缩短；保留版本号、安装确认和未知来源安装授权提示。 |
| `update_ready_title` | EN: Download verified<br>ZH: 安装包校验通过 | EN: Update ready<br>ZH: 更新已就绪 | 更新对话框不再显示来源行；Ready 标题/正文缩短；保留版本号、安装确认和未知来源安装授权提示。 |
| `update_ready_message` | EN: Version %1$s is ready. Update source: %2$s. Android will ask you to confirm installation.<br>ZH: 版本 %1$s 已就绪。更新源：%2$s。Android 将请求确认安装。 | EN: Version %1$s is ready. Android will ask you to confirm installation.<br>ZH: 版本 %1$s 已就绪。Android 将请求确认安装。 | 更新对话框不再显示来源行；Ready 标题/正文缩短；保留版本号、安装确认和未知来源安装授权提示。 |
| `update_open_installer` | EN: Install update<br>ZH: 安装更新 | EN: Install update<br>ZH: 安装更新 | 更新对话框不再显示来源行；Ready 标题/正文缩短；保留版本号、安装确认和未知来源安装授权提示。 |
| `update_install_permission_required` | EN: Allow this app to install unknown apps, then try again.<br>ZH: 请允许此应用安装未知应用，然后重试。 | EN: Allow this app to install unknown apps, then try again.<br>ZH: 请允许此应用安装未知应用，然后重试。 | 更新对话框不再显示来源行；Ready 标题/正文缩短；保留版本号、安装确认和未知来源安装授权提示。 |
| `update_failed_title` | EN: Couldn’t update<br>ZH: 更新失败 | EN: Couldn’t update<br>ZH: 更新失败 | 更新对话框不再显示来源行；Ready 标题/正文缩短；保留版本号、安装确认和未知来源安装授权提示。 |

### A.21 更新错误兜底（新资源）

| 资源键 | Before（EN ｜ ZH） | After（EN ｜ ZH） | 理由 |
|---|---|---|---|
| `update_error_check` | —（新增） | EN: Couldn’t check for updates. Try again.<br>ZH: 检查更新失败，请重试。 | 原先三处硬编码英文兜底改走资源并补中文；错误类型与流程不变。供应商原始错误文本仍原样进入 Failed 对话框。 |
| `update_error_installer` | —（新增） | EN: Couldn’t open the installer.<br>ZH: 无法打开安装器。 | 原先三处硬编码英文兜底改走资源并补中文；错误类型与流程不变。供应商原始错误文本仍原样进入 Failed 对话框。 |
| `update_error_verification` | —（新增） | EN: The update couldn’t be verified.<br>ZH: 更新包校验失败。 | 原先三处硬编码英文兜底改走资源并补中文；错误类型与流程不变。供应商原始错误文本仍原样进入 Failed 对话框。 |

### A.22 导出备份口令对话框

| 资源键 | Before（EN ｜ ZH） | After（EN ｜ ZH） | 理由 |
|---|---|---|---|
| `backup_export_passphrase_title` | EN: Export mirror credentials<br>ZH: 导出加密凭证 | EN: Export update mirror credentials<br>ZH: 导出更新镜像凭证 | 改用“更新镜像凭证”；保留口令不保存、无法恢复、留空只导日记设置的安全说明；说明缩短，字段保留 8 位/可留空信息。 |
| `backup_export_passphrase_msg` | EN: Set a backup passphrase to include the object-storage mirror credentials in this .jdiary file. They are encrypted with AES-GCM; the passphrase is not saved and cannot be recovered. Leave blank to export only entries and settings.<br>ZH: 设置备份口令后，这份 .jdiary 备份会同时带上对象存储镜像凭证。凭证用 AES-GCM 加密；口令不会保存，忘记后无法恢复凭证。留空则只导出日记与设置。 | EN: Set a passphrase to include update mirror credentials in this backup. They are encrypted with the passphrase; it isn’t saved and can’t be recovered. Leave blank to export entries and settings only.<br>ZH: 设置口令后，这份备份会包含更新镜像凭证。凭证用口令加密；口令不会保存，忘记后无法恢复凭证。留空则只导出日记与设置。 | 改用“更新镜像凭证”；保留口令不保存、无法恢复、留空只导日记设置的安全说明；说明缩短，字段保留 8 位/可留空信息。 |
| `backup_export_passphrase_label` | EN: Backup passphrase (8+ characters, optional)<br>ZH: 备份口令（至少 8 位，可留空） | EN: Backup passphrase (optional, 8+ characters)<br>ZH: 备份口令（可留空，至少 8 位） | 改用“更新镜像凭证”；保留口令不保存、无法恢复、留空只导日记设置的安全说明；说明缩短，字段保留 8 位/可留空信息。 |
| `backup_export_passphrase_too_short` | EN: At least 8 characters<br>ZH: 至少 8 位 | EN: At least 8 characters<br>ZH: 至少 8 位 | 改用“更新镜像凭证”；保留口令不保存、无法恢复、留空只导日记设置的安全说明；说明缩短，字段保留 8 位/可留空信息。 |
| `backup_export_passphrase_confirm_label` | EN: Confirm passphrase<br>ZH: 再次输入口令 | EN: Confirm passphrase<br>ZH: 再次输入口令 | 改用“更新镜像凭证”；保留口令不保存、无法恢复、留空只导日记设置的安全说明；说明缩短，字段保留 8 位/可留空信息。 |
| `backup_export_passphrase_mismatch` | EN: The passphrases do not match<br>ZH: 两次输入的口令不一致 | EN: The passphrases do not match<br>ZH: 两次输入的口令不一致 | 改用“更新镜像凭证”；保留口令不保存、无法恢复、留空只导日记设置的安全说明；说明缩短，字段保留 8 位/可留空信息。 |
| `backup_export_passphrase_action` | EN: Choose save location<br>ZH: 选择保存位置 | EN: Choose save location<br>ZH: 选择保存位置 | 改用“更新镜像凭证”；保留口令不保存、无法恢复、留空只导日记设置的安全说明；说明缩短，字段保留 8 位/可留空信息。 |

### A.23 导入备份口令对话框

| 资源键 | Before（EN ｜ ZH） | After（EN ｜ ZH） | 理由 |
|---|---|---|---|
| `backup_import_passphrase_title` | EN: Decrypt mirror credentials<br>ZH: 解密镜像凭证 | EN: Import update mirror credentials<br>ZH: 导入更新镜像凭证 | 改“导入更新镜像凭证”；新增“口令错误无法恢复且不会导入任何内容”的明确提示；保留留空只导日记设置与恢复/跳过按钮。 |
| `backup_import_passphrase_msg` | EN: This backup contains an encrypted object-storage mirror credential. Enter the backup passphrase used when exporting it to restore the credential; leave it blank to import only entries and settings.<br>ZH: 这份备份带有加密的对象存储镜像凭证。输入导出时设置的备份口令来恢复凭证；留空则只导入日记与设置，不恢复凭证。 | EN: This backup includes update mirror credentials. Enter the backup passphrase to restore them; a wrong passphrase can’t recover them and nothing will be imported. Leave blank to import entries and settings only.<br>ZH: 这份备份包含更新镜像凭证。输入备份口令可恢复；口令错误将无法恢复，也不会导入任何内容。留空则只导入日记与设置。 | 改“导入更新镜像凭证”；新增“口令错误无法恢复且不会导入任何内容”的明确提示；保留留空只导日记设置与恢复/跳过按钮。 |
| `backup_import_passphrase_label` | EN: Backup passphrase<br>ZH: 备份口令 | EN: Backup passphrase<br>ZH: 备份口令 | 改“导入更新镜像凭证”；新增“口令错误无法恢复且不会导入任何内容”的明确提示；保留留空只导日记设置与恢复/跳过按钮。 |
| `backup_import_passphrase_restore` | EN: Restore credentials<br>ZH: 恢复凭证 | EN: Restore credentials<br>ZH: 恢复凭证 | 改“导入更新镜像凭证”；新增“口令错误无法恢复且不会导入任何内容”的明确提示；保留留空只导日记设置与恢复/跳过按钮。 |
| `backup_import_passphrase_skip` | EN: Skip credentials<br>ZH: 不恢复凭证 | EN: Skip credentials<br>ZH: 不恢复凭证 | 改“导入更新镜像凭证”；新增“口令错误无法恢复且不会导入任何内容”的明确提示；保留留空只导日记设置与恢复/跳过按钮。 |
| `backup_import_passphrase_wrong` | —（新增） | EN: Wrong passphrase, or the encrypted credentials are damaged. Nothing was imported. Please choose the backup again.<br>ZH: 备份口令不正确，或备份里的镜像凭证已损坏；未导入任何内容，请重新选择备份。 | 改“导入更新镜像凭证”；新增“口令错误无法恢复且不会导入任何内容”的明确提示；保留留空只导日记设置与恢复/跳过按钮。 |

### A.24 通用确认 / TalkBack

| 资源键 | Before（EN ｜ ZH） | After（EN ｜ ZH） | 理由 |
|---|---|---|---|
| `cancel` | EN: Cancel<br>ZH: 取消 | EN: Cancel<br>ZH: 取消 | 通用按钮与 TalkBack 动作描述模板清楚，保留。 |
| `ok` | EN: OK<br>ZH: 好 | EN: OK<br>ZH: 好 | 通用按钮与 TalkBack 动作描述模板清楚，保留。 |
| `save` | EN: Save<br>ZH: 保存 | EN: Save<br>ZH: 保存 | 通用按钮与 TalkBack 动作描述模板清楚，保留。 |
| `settings_value_action_description` | EN: %1$s %2$s, %3$s<br>ZH: %1$s %2$s，%3$s | EN: %1$s %2$s, %3$s<br>ZH: %1$s %2$s，%3$s | 通用按钮与 TalkBack 动作描述模板清楚，保留。 |

### A.25 更新通知（非设置默认列表）

| 资源键 | Before（EN ｜ ZH） | After（EN ｜ ZH） | 理由 |
|---|---|---|---|
| `update_source_line` | EN: Update source: %1$s<br>ZH: 更新源：%1$s | EN: Update source: %1$s<br>ZH: 更新源：%1$s | 仅在下载通知使用的 “Update source: %1$s” 保持不变；默认设置列表与更新对话框不再显示。 |



## 4. 截图验证

- **基线与方向**：before = C6 后的 **49 张**（`c6-5-settings-copy-diff/before/`）；after = **51 张**（`after/`）；diff 图 5 张（`diff/`）。
- **实际变化清单**（全部为 Settings 文案相关；无无关旧图变化）：

| 旧图（before → after） | 变化像素 / 占比 | 原因 |
|---|---:|---|
| `SettingsLightPreview_settings_light_593b6c5e_0.png` | 1,400,406 px / 33.84% | 去重复副标题 + 更新/导出/导入/权限等文案变更；整体上移 |
| `SettingsDarkPreview_settings_dark_e61bea44_0.png` | 1,400,546 px / 33.84% | 同 light，深色同源 |
| `SettingsHighContrastPreview_settings_high_contrast_b8ca897e_0.png` | 1,454,835 px / 35.16% | 同 light + 高对比边界 |
| `SettingsFontScale2Preview_settings_font_scale_2_5bb5c444_0.png` | 2,306,522 px / 28.24% | 同 light；2.0× 文案缩短、storage 明细由 2 行省略改 3 行完整 |
| `UpgradePassphraseDialogPreview_m3_upgrade_passphrase_dialog_6bc72526_0.png` | 184,638 px / 10.60% | 导入更新镜像凭证标题/正文（含口令错误安全提示） |

- **2 张新增**：`settings_advanced`（360×1520，1.0× 展开，GitHub / Not configured）与 `settings_advanced_font_scale_2`（360×3000，2.0× 展开，Update mirror / Configured）。均为真实 `SettingsBody` + 静态状态，`initiallyAdvancedExpanded=true`；`C65SettingsPreviews.kt` 新增 group `c65_settings_copy`。
- **逐张审查**：4 张 C2 Settings + 1 张口令对话框 + 2 张高级展开均看过完整 after；无裁切/重叠/异常色。2.0× 折叠态不再有任何省略号（before 的 “Existing entries…” / “…encry…” / “Backu…” 都随文案精简消除；storage 用 3 行保完整）；2.0× 展开态 source/credentials 完整；1.0× 首屏无溢出。
- **其他预览**：剩余 **44 张旧图逐字节不变**（含 `m3_upgrade_reminder_time_dialog` 等未改文案）；validate `--rerun-tasks`：**8 suites / 51 tests / 0 failures / 0 errors**。
- **哈希 / 证据**：[c6-5-settings-copy-diff/](c6-5-settings-copy-diff/)：
  - `before/` 49、`after/` 51、`diff/` 5；`diff-stats.json`、`preview-hashes.txt`、`before-sha256.txt`、`after-sha256.txt`、`SHA256SUMS.txt`（逐文件 SHA-256）。
  - 变更/新增截图哈希（完整列表见 `preview-hashes.txt` / `SHA256SUMS.txt`）：

| 图 | before SHA-256 | after SHA-256 |
|---|---|---|
| SettingsLight | `fcfa7725f9b2b175d36c46e8cde4ef07d1f4aa562648499a12e845431c946eef` | `46b5031c79c55bf29d0739740a1f6db04a0bc6f75090bd7f078a07d70c3b1ee4` |
| SettingsDark | `3bdd1145c044c6dc48629aecb149c42c687b9ce37bf0c0384e009c675de08eab` | `0cb9e75c0530e154afa9607db187a61dd2d7ef6f4a88928d80a0fe8701088756` |
| SettingsHighContrast | `deeb72cfa291719ef97fad6cb4976e5481e69857f33722662fa541f0db551a79` | `765a66c414258a4fef003de13a7bfb136772f3b661031753f13538913469cb6f` |
| SettingsFontScale2 | `c66fc10937b55cb63ae6c47cc8c0e003d42d2a36a9bab5c66598e67551b799b6` | `3bec6d0e0034db5858f60f6a90f369947e0ee922d182e3f64a96c462a0b05c9c` |
| PassphraseDialog | `95db06767df28ee932ab0175f1ee355e390734c5f92d8becb97fb4d851744d02` | `e174937f485c3e9c07f40763a0d14aa1290a372a4116e423a1f071d8eba7c47d` |
| settings_advanced（新） | `—` | `beda97c4502eb8798b94156235f0f1bd92f41ffb6c7e214c857e729238d032b7` |
| settings_advanced_font_scale_2（新） | `—` | `216bef755435a3b5d2c26e50d62afb805a7a3f1953727bd1e04daccfe6006e73` |

- **哈希校验**：`before-sha256.txt` 与 C6 后 49 张一致；`after-sha256.txt` 与工作区 51 张 reference 逐一相同；44 张交集文件 before/after hash 相同（见 `diff-stats.json` 的 `changed` 仅 5 项）。update 已在校验通过后执行；没有在有无关变化时 update。

## 5. 测试与验证

- `./gradlew :app:assembleDebug :app:testDebugUnitTest --rerun-tasks --console=plain` → **BUILD SUCCESSFUL**；**104 suites / 817 tests / 0 failures / 0 errors / 0 skipped**（C6 后 103/814 → +1 suite / +3 tests；warnings **29**，与 C6 后一致）。
- 新增 `SettingsAdvancedCopyTest.kt`（已随 Advanced 在 3.0.0 后移除，当前测试为 [SettingsSimplifiedCopyTest.kt](../app/src/test/java/com/cov/justdiary/ui/settings/SettingsSimplifiedCopyTest.kt)）：
  1. 默认收起：`Update source`/`Update mirror credentials` 不存在，`Advanced` 的 stateDescription=Collapsed，`Check for updates` 仍可点击并触发回调（0→1）。
  2. 展开：stateDescription Collapsed→Expanded，`Update source` 显示 GitHub，`Update mirror credentials` 可点击并触发 `onEditMirrorAuth`（0→1）；收起后重新隐藏。
  3. 中文 locale：`高级`、`已收起/已展开`、`更新源`、`更新镜像凭证` 本地化状态可用。
- 既有 Settings/rows a11y 测试与 `SettingsImportRobolectricTest` 等全量测试继续通过；无新 warning。
- 截图 validate：**51/51**；`python3 tools/verify_docs.py` PASS；`git diff --check` 0。
- 本轮未改 Editor/EditorState/输入/IME 路径，未重跑 E1；C6 的 E1 证据仍有效（fromSpannable 1/键、W1 中位 388.3ms）。
- 未改：依赖、版本号、数据库/schema、备份格式/流程、权限、提醒、设置存储 key。`SettingsBody` 只新增默认值参数 `updateSource` / `initiallyAdvancedExpanded`（后者供 C6.5 预览初态展开，生产默认 false）；未改 `SettingsViewModel`。

## 6. 文档、提交与回滚

- 更新：[docs/screens/settings.md](../docs/screens/settings.md)、[docs/update-source-mirror.md](../docs/update-source-mirror.md)、[docs/release.md](../docs/release.md)、[c-design-direction.md](c-design-direction.md)（§14）、[ROADMAP-3.0.md](ROADMAP-3.0.md)（新增并勾选 C6.5）、[STATE.md](STATE.md)（单独提交）。
- 提交：
  1. `refactor(settings): simplify settings copy and hide advanced update details` —— 代码/资源/测试/2 新预览+5 refs/证据/报告/文档（含 ROADMAP/C6.5 与 c-design §14）。
  2. `chore: update refactor state` —— 仅 STATE.md。
- 回滚：revert 上述两个提交即可回到 C6（49 refs / 103 suites 814 tests）；本轮无数据/schema/存储变更，无迁移成本。
- 限制：未做真机 TalkBack 实测；中文仅以资源 + zh Robolectric 文案测试覆盖，没有生成中文截图；`SettingsUpdateController`/`GitHubReleaseUpdater` 的供应商原始异常 message 仍在失败对话框中原样显示（不属于默认列表文案）。不开始 C6.6/C7。
