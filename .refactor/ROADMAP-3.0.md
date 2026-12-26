# 3.0 路线图

- 记录时间：2026-12-26（Asia/Shanghai）；最后更新：2026-12-27（B6 第一批完成）
- 起点：`d79d8c9 chore: update refactor state`
- 按 A → B → C 推进；A1、A2、B1 已完成，B2 静态基线完成（CI 接入暂缓），B3、B4、B5 已完成，B6 第一批完成（B6 进行中、仍未勾选），C 未开始。本轮完成 B6 第一批（无障碍语义与触控目标），不进入 B6 第二/三批。

## 阶段总览

| 阶段 | 主题 | 内容 | 状态 |
|---|---|---|---|
| A | 2.0 收尾 | 修复 `flushEditorDraft` 数据丢失窗口；发布 2.0.10 供真机下载测试 | 已完成（A1 `8bf6150`；A2 `d95ef62` / `9d63063`） |
| B | 3.0 设计地基 | 视觉与行为验证基线、Material3 升级、主题 token、动效与共享组件、无障碍与性能测量 | 进行中（B1–B5 完成；B2 CI 接入暂缓；B6 第一批完成，第二/三批待做，仍未勾选） |
| C | 3.0 设计实施 | 设计规范、单页试点、逐屏迁移、最终验证 | 未开始 |

## A. 2.0 收尾

- [x] **A1：审计并修复 `flushEditorDraft` 数据丢失窗口** — 已完成（`8bf6150 fix: flush editor draft before app goes to background`）。确认 ON_STOP 只重启 250ms 去抖的丢稿窗口后，ON_STOP、预测性返回与顶栏返回改为先 `editorActions.flushDraft()` 同步更新 pendingDraft，再 `viewModel.flushEditorDraft()` 同步落盘；正常输入的 250ms 去抖、保存 / 放弃 / 清空语义不变，onCleared 兜底未重复写。新增 8 个回归测试（`DiaryPageStateTest` +6、`DiaryDraftLifecycleTest` +2）。验证：`./gradlew :app:assembleDebug :app:testDebugUnitTest --console=plain` → **88 suites / 762 tests，0 failures / 0 errors / 0 skipped**（原 754 + 新增 8）。详细记录见 `.refactor/STATE.md` “3.0 准备第一阶段 — A1（已完成）”。
- [x] **A2：把 2.0.10 正式发布到阿里云对象存储镜像和 GitHub，供真机下载测试** — 已完成。版本 `2.0.10` / `24`；tag `v2.0.10` 指向 `d95ef62 chore(release): 2.0.10`；发布记录提交 `9d63063`。`./gradlew publishRelease -PnotesFile=docs/release-notes/2.0.10.md` 首次通过测试 / 构建后，在发布器 preflight 因短暂未跟踪的 `.kotlin/sessions` 文件报 “Working tree is not clean” 而中止（未上传）；工作区恢复干净后，用已通过校验的同一产物按文档允许的重试路径（`--skip-tests --skip-build`）发布成功。APK **4,472,878 bytes**，sha256 `b454298a76a5c502b9355773e43f952cac4f895d0f565499e453a7775289bc2a`；测试 762。GitHub Release 与 update.json 已上线，**真机验证仍待做**（未写成已完成）；详情与 URL 见 `docs/ui-audit/2.0.10/release-verification.txt` 与 `.refactor/STATE.md` “3.0 准备第二阶段 — A2（已完成）”。本轮只做 A2，B/C 未开始。

## B. 3.0 设计地基

- [x] **B1：3.0 设计系统审计** — 已完成（2026-12-26，只读）。新增 [design-system-audit.md](design-system-audit.md)：主题现状、硬编码风格、动效、组件、自适应、页面地图、无障碍、测试与预览、token 建议、material3 1.4.0 → 1.5.0 升级评估。关键结论：`MaterialTheme` 只传 `colorScheme` + `typography`（未传 shapes/motionScheme）；当前 material3 1.4.0 的 `MotionScheme` / `MaterialExpressiveTheme` 是 internal，需 B3 升 1.5.0 才能用；`@Preview` 0、无截图基线（现有 88 suites / 762 tests + 7 connected 为现状）；B2 推荐官方 Compose Preview Screenshot Testing（AGP 9.5 test suites + engine 0.0.1-alpha18，旧 `com.android.compose.screenshot` 已退役）。本轮未改业务代码、依赖、资源或测试；B2–B6 未开始。
- [x] **B2：视觉与行为验证基线** — **静态基线完成，CI 接入暂缓**。官方方案 A 在 material3 1.4.0 / AGP 9.5.3 上跑通并扩展：原有 2 个 `@PreviewTest`（smoke）+ 新增 10 个（`B2ExpandedPreviews.kt`：DiaryRead light/dark、DiaryFormatBar light/dark、HomeDayPanel light/dark + fontScale=1.5、SearchScreen light/dark + 840×420 宽屏）= **12 张 reference PNG**，覆盖 4 类真实区块；light/dark、fontScale=1.5、宽屏均已覆盖。实际任务 `:app:updateDebugScreenshotTestDefaultTestSuite`（8s）与 `:app:testDebugScreenshotTestDefaultTestSuite`（6s；`--rerun-tasks` 13s）均 BUILD SUCCESSFUL，12 tests 全过且 reference SHA-256 不变；`:app:assembleDebug :app:testDebugUnitTest --rerun-tasks` 30s → **88 suites / 762 tests / 0 fail**；material3 1.4.0 与 BOM 2026.09.00 未变。**CI 接入暂缓**（本轮未改 `.github`），B2 未全部完成；详见 `design-system-audit.md` §13–§14。
- [x] **B3：Material3 升级（1.4.0 → 1.5.0）** — **已完成（2026-12-26）**。仅 `gradle/libs.versions.toml:9` 一行 1.4.0→1.5.0；BOM 2026.09.00、Compose 1.12.1、Kotlin 2.4.20、AGP 9.5.3、compileSdk 37 未变；`debugRuntimeClasspath` 解析到 `material3:1.5.0`。升级前 6 个影响面 `@PreviewTest`（`Material3UpgradePreviews.kt`，`01db4c6`）计入，共 18 张 reference；1.5.0 截图仅 2 张变化（`UpgradeReminderTimeDialogPreview` 1.68%：TimePicker AM/PM 胶囊按钮；`UpgradePassphraseDialogPreview` 7.91%：AlertDialog 高度/动作区间距收紧）——**已人工接受**（Material3 1.5.0 默认样式变化，无裁切重叠），其余 16 张不变；`update` 8s → validate 7s / `--rerun-tasks` 14s，**18 tests 全过**；`:app:assembleDebug :app:testDebugUnitTest --rerun-tasks` 28s → **88 suites / 762 tests / 0 fail**。2 条 `rememberModalBottomSheetState` 弃用警告未修，留 B4/B5 后续项；未接 `MotionScheme`/`MaterialExpressiveTheme`、未补 Emphasized、未改 CI。详见 `design-system-audit.md` §15 与 `b3-upgrade-diff-report.md`。 (`83e6f39 build: upgrade Compose Material3 to 1.5.0`)
- [x] **B4：主题 token** — **已完成（2026-12-26）**。**第一批（token 层）**：`JustDiaryShapes`（4/8/12/16/28）接入 `MaterialTheme.shapes` + `Radius.small=8`；`Spacing` 新增 xxs–xxxl（2/4/8/12/16/24/32/48，旧名不变）；`JustDiaryElevation`（flat/raised/floating/modal/draggingShadow/draggingTonal + 边宽 1/1.5dp）、`JustDiaryMotion`（120/220/350/600/180）与 `JustDiaryEasing`（Standard/Exit/Morph/Linear）；`LocalJustDiaryColors` 10 字段由 `colorScheme` + `LocalIncreasedContrast` 派生并接入 `JustDiaryTheme`；15 个 `*Emphasized` 全部走 `scaledRole()`。**第二批（采用 / 试点）**：共享组件（AnchoredMenu / Components / DateRangeSheet）与 SettingsScreen / SettingsRows / SettingsDialogs / SearchScreen 共 7 个文件等值接入 70 处 token 引用（Spacing 55、shapes 5、elevation/边界 7、colors 3）；18 张截图零差异，90 suites / 773 tests 全过（+11 token/等价性单测）；未改数值/外观。**备注：token 层已建立，共享组件与 Settings/Search 已试点；仍未迁移的其它调用点交给 B5。** 未做 `MotionScheme`/`MaterialExpressiveTheme` 与 `rememberModalBottomSheetState` 迁移；详见 `design-system-audit.md` §16–§17。B5–B6 未开始。
- [x] **B5：动效与共享组件** — **已完成（2026-12-26）**。**第一批（D2）**（§18）：`DiaryImageCard` / `LocationCard` / `MarkerRow` 及共享 helper 迁入 `ui/components`，home→diary 反向依赖清零；只改包声明 / 文件位置 / import。**第二批**（§19）：新增统一 `@Composable rememberReduceMotion()`（LocalReduceMotion + ValueAnimator.areAnimatorsEnabled，LocalReduceMotion 语义不变）；RootScreen tab AnimatedContent、RootScreen 日记层 enter/exit、SearchScreen 摘要行、MonthFlowCanvas 滚动条、HomeScreen 翻年 settle、HomeCalendarLayers 翻周 settle、MonthFlow 跳月、MonthFlowPhysics 松手惯性、DiaryReadScreen 命中滚动全部补 reduce 分支（snap / 直接到终值）；morph 600ms + iOS cubic 与 180ms / 3000ms 分支保留。等值采用 JustDiaryMotion / JustDiaryEasing（120 / 220 / 350 / 600 + Standard / Exit / Morph / Linear）；DateRangeSheet / ShareSheet 迁移到 `rememberBottomSheetState`（skipPartiallyExpanded 等价，初始 Hidden，仅 Hidden/Expanded 锚点）。18 张截图零差异，93 suites / 781 tests 全过。**D1、D3–D8 已延后，转入 3.0 设计实施阶段评估**；**直接跟手手势（PredictiveBack / 拖拽本身）与 Material 3 自带组件默认动效未覆盖**（已记录；`DiaryEditText` 的 platform ValueAnimator 仍直接读 areAnimatorsEnabled）。B6 已开始（第一批见下）。
- [ ] **B6：无障碍与性能测量** — **进行中；第一批（无障碍语义与触控目标修复）已完成（2026-12-27，§20），B6 仍未勾选。** 第一批：待办整行 48dp 最小高度；段落样式菜单 46→48dp（FormatBar 总宽 386≤412dp）；PageHeader / SectionTitle / 阅读页 Hero 加 `heading()`；AnchoredMenu 加 paneTitle + 遮罩关闭 onClickLabel；InputPill 移除操作补 onClickLabel；DateRangeSheet 日期字段补「标签：值」描述与 pick 动作标签；BusyOverlay 文本与搜索结果计数加 polite liveRegion（M3 Snackbar 已自带，不重复）；SettingsRows 动作描述改用 locale 资源（新增 3 个字符串 × 2 语言）。**+4 suites / +9 tests → 97 suites / 790 tests 全过**；18 张截图中 4 张仅因触控目标变化（DiaryRead light/dark、DiaryFormatBar light/dark），审查无裁切/重叠后更新，其余 14 张不变（见 `.refactor/b6-batch1-touch-target-diff-report.md`）。**延后**：FormatButton 40→48dp 宽（8 个×48 会使总宽 450dp 超出 412dp 预算）、月历日格 44dp（会改大量日历几何）、单图卡最小高 40dp（Read layout 契约）、AnchoredMenu 焦点约束、长按多选 / 图片缩放读屏动作、年历 Canvas 标题、TalkBack/对比度真机；**第二批（大字号 / 高对比）与第三批（性能测量、最终验收）待做**。

> B 阶段依赖：B2 先行 → B3 后 `MotionScheme`/`MaterialExpressiveTheme` 可用 → B4 → B5 → B6。B4 中 shapes/color/spacing/elevation/motion 常量在 1.4.0 也能做，排在 B3 之后是为了直接接 1.5.0 的 API；若希望先做零视觉加层，可把该批单独前置，但不改变 B2 必须先行的原则。本轮完成 B6 第一批（无障碍语义与触控目标修复），**B6 第一批完成，B6 仍未勾选**；B6 第二批（大字号 / 高对比）与第三批（性能测量）待做；B4、B5 已完成；B4/B5 尚未覆盖的其它调用点与 D1、D3–D8 一并在 3.0 设计实施阶段评估；B2 静态基线已完成（CI 接入暂缓）。

## C. 3.0 设计实施

- 设计规范
- 单页试点
- 逐屏迁移
- 最终验证
