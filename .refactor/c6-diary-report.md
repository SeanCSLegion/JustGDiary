# C6：Diary / Editor 迁移（阅读页 CTA 复用 + Editor/DiaryRead 新基线 + E1 回归）

- 记录时间：2026-12-27（Asia/Shanghai）
- 开工基线：`0056dcb chore: update refactor state`；`git log -3` / `git status` 确认 HEAD=0056dcb、工作区干净（`main`，ahead 39）。
- 范围：**只做 C6 Diary / Editor**。阅读页底端「写日记 / 继续写日记」CTA 复用 C4 `PrimaryCtaButtonShapes`；新增 7 张 Editor/DiaryRead 截图基线；E1 单键 trace 回归。**未开始 C7**；未改 Home、Search、Settings、Footprint；未改 EditorTextArea/EditorTextState/格式栏/ParagraphOps/IME/键盘/草稿/跨日/返回/多选/删除/页内搜索/图片预览/分享/地点捕获；未引入 FloatingToolbar、ToggleButton、新字体/阴影/卡片形状/新动效。
- 结论：**C6 完成**。旧 **42 张逐字节不变**，新增 **7 张** → **49/49 screenshot**；**103 suites / 814 tests / 0-0-0**（+1 test，既有 diary 测试与 `EditReadPixelParityTest` 8% 阈值全部通过）；**29 条既有 warning**；E1 `fromSpannable` **1/键（9/9 轮）**，W1 中位 **388.3ms**（B6 468.2ms，门槛 515.0ms）通过。

## 1. 阅读页「写日记」CTA 复用 C4 helper

- 唯一代码改动：[DiaryReadScreen.kt](../app/src/main/java/com/cov/justdiary/ui/diary/DiaryReadScreen.kt) 的底端列表项按钮（`showWriteButton && !selectMode` 时显示；有内容 = 继续写日记，空日 = 写日记）：
  - `val ctaShapes = rememberPrimaryCtaButtonShapes()`；
  - `Button(onClick = onWrite, modifier = Modifier.fillMaxWidth(), shapes = ctaShapes, contentPadding = ButtonDefaults.ContentPadding)`；
  - 其余按钮/编辑器内按钮/格式栏按钮未动；位置、文案、大小、颜色未动。
- 复用 [PrimaryCtaButtonShapes.kt](../app/src/main/java/com/cov/justdiary/ui/components/PrimaryCtaButtonShapes.kt)：静息 `CircleShape`（pill）、按下 `shapes.small`（8dp）、reduceMotion 时两态均 pill；仍使用 Material 3 1.5.0 `Button` shapes 重载默认 `DefaultEffects`（不 bounce）。显式回传 `ButtonDefaults.ContentPadding`，避免 shapes 重载的 small 默认 padding 改变既有尺寸（与 C4 Home CTA 同一处理）。
- **静态/测试验证**：改完 CTA 先 validate 旧 42 张：**全部逐字节一致**（旧 DiaryRead 参考不包含列表底部 CTA；其静息外观与 C4 相同的 helper 规则未变）；`PrimaryCtaButtonShapesTest` 3 tests 继续覆盖 normal/reduce/门控；[DiaryReadScreenTest.kt](../app/src/test/java/com/cov/justdiary/ui/diary/DiaryReadScreenTest.kt) 新增 1 个 `bottom write CTA keeps its 48dp tap target after the C6 shape helper reuse`（`assertHeightIsAtLeast(48.dp)`、可点击、onWrite 仍回调），既有「继续写日记/空日写日记/多选隐藏」用例全部保留。
- 按下态为交互态，不进 static 截图；未读取页按钮以外的 CTA 复用（编辑器内没有任何按钮改动）。

## 2. 新增 7 张截图基线

均使用**真实组件 + 静态假状态**，不接 ViewModel / 数据库；`locale=en-rUS`、`dynamicColor=false`；新增 [C6DiaryPreviews.kt](../app/src/screenshotTest/kotlin/com/cov/justdiary/ui/screenshot/C6DiaryPreviews.kt)（`previewReadBlocks` 从 B2 的 preview-only 数据改为 internal 复用，无生产影响）：

| preview | 尺寸 | 真实组件 / 状态 |
|---|---|---|
| `editor_light` | 360×800 | 真实 `DiaryTopBar`（编辑态）+ 真实 `EditorScreen`；`previewReadBlocks.first().parts`、`loadToken=1`、`startTimeLabel="09:41"`、真实 `EditorTextArea`（AndroidView/EditText） |
| `editor_dark` | 360×800 | 同上，dark（见下方 preview-only context 说明） |
| `editor_font_scale_2` | 360×800 | 同上，fontScale 2.0；时间胶囊/正文/格式栏按实际 2.0× 布局，长正文由 EditText 自身滚动（与既有 DiaryRead 2.0 相同，视口底部自然截断，非布局裁切） |
| `editor_high_contrast` | 360×800 | 同上，HighContrast（`PreviewFrame(highContrast=true)`） |
| `editor_wide` | 840×600 | 同上，`LocalAdaptiveLayout` 宽屏；按设计「若 420 放不下用 840×600」采用 **840×600**（内容列 660dp 居中、真实格式栏 9 键全显示、时间胶囊/正文完整） |
| `diary_read_high_contrast` | 360×800 | 真实 `DiaryReadScreen` + `previewReadBlocks` + `showWriteButton=true`，HighContrast |
| `diary_read_wide` | 840×420 | 真实 `DiaryReadScreen`，宽屏 840×420（正文列 660dp 居中） |

- **Editor 宿主复现**：真实页面里 `EditorScreen` 的顶栏/内边距由 `DiaryPageScreen` 的 Scaffold 提供；preview-only wrapper 用**同一个真实 `DiaryTopBar`（编辑态）** + `Scaffold.innerPadding` + 真实 `EditorScreen`，只把 `EditorActions` 换成无副作用对象、数据固定；不改 `EditorScreen`/`DiaryPageScreen` 业务行为。
- **dark EditText 的 preview-only 上下文**：`EditorScreen` 的正文由 `AndroidView(EditText)` 绘制，其默认文字色取宿主 Context 的 `Theme.JustDiary`（AppCompat DayNight）而非 Compose colorScheme；screenshot 预览宿主没有把 `uiMode=night` 传给 AndroidView 的 Context，直接 `uiMode=night` 会得到暗底暗字的假象。`editor_dark` 预览中仅在此 preview wrapper 里，用 `createConfigurationContext(UI_MODE_NIGHT_YES)` + `ContextThemeWrapper(..., R.style.Theme_JustDiary)` 提供真实暗色宿主 Context；`diary_read_*`（纯 Compose）照旧走 `JustDiaryTheme` 的 dark。**未改生产 Context/主题/EditorTextArea**；真实 app 使用 AppCompatDelegate DayNight 主题。
- **截图结果**：旧 42 张全部逐字节不变（包括 `diary_read_light/dark/2.0`、`diary_format_bar_*`、`diary_top_bar_*`）；新增 7 张 → **49/49 validate**（7 classes，`--rerun-tasks`）。before/after/49 哈希与 7 张新基线在 [c6-diary-diff/](c6-diary-diff/)（`before/` 42、`after/` 49、`new/` 7、`preview-hashes.txt`、`diff-stats.json`、`SHA256SUMS.txt`）。
- **视觉审查**：7 张均查看完整 after：编辑器顶栏/返回/插图/地点/保存、时间胶囊、正文卡片、格式栏；`editor_wide` 全 9 个格式键可见；`editor_light/dark/HC` 360dp 下格式栏按既有 `DiaryFormatBar` 的 `horizontalScroll` 显示，最右 `U` 需横滑（现有设计，不是本轮裁切 bug），无重叠/越界；`editor_font_scale_2` 正文由 EditText 滚动，顶栏/时间胶囊/格式栏完整；DiaryRead HC 仅高对比描边/边界，wide 正文列 660dp 居中、无重叠。**未发现本轮代码引入的新裁切或溢出**；既有 360dp 格式栏横向滚动行为记录在案，不在 C6 扩大修改范围（如需优化留 C7/后续）。
- 观察/限制：`editor_dark` 的 AndroidView Context 是 preview-only 补齐（见上）；真机暗色由 AppCompat DayNight 提供，本轮未做真机 TalkBack/对比度实测（长期 pending）。

## 3. E1 回归（单键 trace，同 AVD / D2 / 协议）

- 条件：同一 `Pixel_10_Pro` AVD（API37 / 1280×2856 / 60Hz / SwiftShader）、debug 2.0.10/24；D2 快照 **3,088 diary / 3,642 edit_block**；`2023-06-15` 编辑器初始文本 **56,424 字符 / 251 行**；`animator_duration_scale=1.0`；host load（1-min）：E1 前约 2.78，结束后 6.11（运行期间波动）。每次 `am profile start --sampling 1000` → 0.5s → `input keyevent 29` → 2.5s → `am profile stop`；**9 轮**，每轮文本 56,424→56,433（首字符依次 a…a），与 B6 同口径。
- **W1**（`commitText` 起点 → 第二次 `EditorScreenKt.hasChanges` 结束）逐轮：
  `496.0 / 392.0 / 388.3 / 400.0 / 383.1 / 381.5 / 377.8 / 382.0 / 397.1 ms`
  → 中位 **388.3ms**（范围 377.8–496.0）；B6 中位 **468.2ms**，门槛 = 468.2×1.10 = **515.0ms** → **通过**（比 B6 中位低 17.1%，比门槛低 24.6%）。
- **`fromSpannable`：9/9 轮均为 1 次/键**（`fromSpannable_n = [1,1,1,1,1,1,1,1,1]`）；`onUserText` 中位 21.3ms、`hasChanges` 中位 5.5ms、`serializeContent` 中位 25.1ms。C6 未改 EditorScreen/EditorTextArea/EditorTextState/SpannableBridge；W1 已明显低于 B6 且远低于 +10% 门槛，无需另做旧版同 session 对照（同 AVD/D2/同协议；C6 的 CTA change 只涉及 DiaryReadScreen）。
- E1 后清理：force-stop、删除 `files/drafts`（9 次未保存草稿）；DB 仍 **3,088 / 3,642**（E1 编辑未落库）。证据：[c6-diary-e1-evidence.json](c6-diary-e1-evidence.json)（逐轮 W1 / fromSpannable / 计数 / 文本长度 / host load）。
- 全量 diary 回归：`DiaryReadScreenTest`、`DiaryFormatBarTest`、`DiarySearchBarKeyboardTest`、`DiaryDraftLifecycleTest`、`ShareSheetTest`、`EditReadPixelParityTest`（8% parity 阈值未改）全部通过。

## 4. 测试与验证

- `./gradlew :app:assembleDebug :app:testDebugUnitTest --rerun-tasks --console=plain` → **BUILD SUCCESSFUL in 26s**；**103 suites / 814 tests / 0 failures / 0 errors / 0 skipped**（C5 → C6：+1 test；新增 `DiaryReadScreenTest` CTA 用例；无新 suite）。
- 截图 validate `--rerun-tasks`：**49 tests / 0 failures / 0 errors / 0 skipped**（7 个 screenshot 类；42 → 49）；旧 42 张逐字节不变。
- **29 条既有 warning**；`git diff --check` 0；`python3 tools/verify_docs.py` PASS。
- 未改 DB/schema/备份/权限/导出格式/依赖/版本号/CI；未运行 release / 真机 TalkBack（长期 pending）。

## 5. 提交与回滚

- `c67ae92 feat(diary): reuse primary CTA press shape` —— `DiaryReadScreen.kt` CTA、`DiaryReadScreenTest` +1；
- `test(diary): add editor and reader baselines` —— `C6DiaryPreviews.kt`、`previewReadBlocks` visibility、7 新 refs、C6 证据/报告、`c-design-direction.md`/`ROADMAP-3.0.md`；
- 随后 `chore: update refactor state` —— `STATE.md`。
- 回滚：`git revert` 上述 C6 提交即可回 C5 的 42 张基线；CTA 复用与 7 张预览相互独立（CTA 可单 revert；预览/测试为 screenshot-only）。未改业务数据/结构，无迁移成本。
- **未开始 C7**：不做全量 3.0 收尾报告/性能总复测/最终参考审计；停在 C6。
