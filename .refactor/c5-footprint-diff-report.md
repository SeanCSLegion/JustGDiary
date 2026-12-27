# C5：Footprint 迁移（Emphasized 主数字 + 1.0× 长数字 fit + light/dark 基线）差异报告

- 记录时间：2026-12-27（Asia/Shanghai）
- 开工基线：`36ed885 chore: update refactor state`；`git log -3` / `git status` 确认 HEAD=36ed885、工作区干净（`main`，ahead 36）。
- 范围：**只做 C5 Footprint**。StreakStat `primary=true` 的主连续记录数字改 `displaySmallEmphasized`；1.0× Overview 五列长数字 fit；新增 `footprint_light`、`footprint_dark`。**未开始 C6**；未改 Home、Search、Settings、Diary/Editor、数据结构、布局持久化、拖拽/改尺寸、图表几何或业务聚合。
- 结论：**C5 完成**。1.0× 360dp 下 `86,420` 从 `86,42(` 硬裁修为完整显示（实测 `lineRight: 64dp → ≤59dp`，字号 22sp → 20.5sp @mdpi / 19.5sp @screenshot-env，`lineHeight 28sp` 保持）；短数字保持 22sp/28sp 原样；主 Streak 数字 400 → **500 Medium**；旧 40 张中仅 2 张 Footprint 预览变化（仅主数字 `6` 字重），新 2 张后 **42/42 screenshot**；**103 suites / 813 tests / 0-0-0**；**29 条既有 warning**。

## 1. 复现与量化（改代码前）

- **测量条件**：`360dp` 屏、1.0× 字号；Overview 卡片内容宽 = 360 − 2×16（页面边距）− 2×16（卡片内边距）= **296dp**；五列等宽 `weight(1f)`（实测列宽 60/59/59/59/59dp）。
- **方法**：真实 `FootprintCardBody`（Overview）在 Robolectric `@GraphicsMode(NATIVE)`、`w360dp-h800dp-mdpi` 下渲染，取 `TextLayoutResult`；同时用临时 `onTextLayout` 日志在 screenshot 渲染环境（360dp → 990px，2.75× 密度）核对真实预览；临时日志已删除，不提交。
- **改动前实测（NATIVE, mdpi）**：

| 值 | cell maxWidth | size | getLineRight(0) | hasVisualOverflow | fontSize | lineHeight |
|---|---:|---:|---:|---|---:|---:|
| `128` | 60 | 36×28 | 36 | false | 22sp | 28sp |
| `342` | 59 | 36×28 | 36 | false | 22sp | 28sp |
| **`86,420`** | **59** | **59×28（被裁后）** | **64** | **true / didOverflowWidth=true** | 22sp | 28sp |
| `57` | 59 | 24×28 | 24 | false | 22sp | 28sp |
| `23` | 59 | 24×28 | 24 | false | 22sp | 28sp |

  → `86,420` 需要 64dp，但 cell 只有 59dp：**溢出 5dp（约 8.5%）**；截掉最后一个 `0` 及部分字形，截图里实际显示为 **`86,42(`**（另见 `footprint_light` / `footprint_dark` before）。
- **改动前 screenshot 渲染环境**：`86,420` 的 `TextLayoutResult.width=163/maxWidth=163`、`hasVisualOverflow=true`；短数字 128/342/57/23 为 102/102/68/68px、22sp，均不溢出。2.0× 预览的 `86,420` 在 396px 两列路径内（230px）完整；高对比预览的 `8,420` 为 148≤163px 完整——既有 2.0 / HC 路径无需改。
- 证据：[overflow-measurement.json](c5-footprint-diff/overflow-measurement.json)。

## 2. 适配方案（只动溢出数值）

实现于 [FootprintCards.kt](../app/src/main/java/com/cov/justdiary/ui/footprint/FootprintCards.kt)：

- `fitFootprintStatValueStyle(text, baseStyle, maxWidthPx, measurer)`：
  1. 先用 `TextMeasurer` 在**该 cell 的真实 maxWidth**（`BoxWithConstraints` 的 `constraints.maxWidth`）下量 `MaterialTheme.typography.titleLarge`；
  2. **fit → 原样返回 baseStyle**（短数字零变化：仍 22sp/28sp、regular 400）；
  3. 溢出 → 以 **0.5sp** 步进缩小**仅该数字**的 `fontSize`，直到单行完整放下（下限 12sp，仅作兜底）；**lineHeight 保持 28sp 不变**，因此该列行高、标签位置、五列等宽 weight 均不变，不挤压/不重排，也不改卡片高度/列数/整体布局/图表几何；
  4. 在 `StatCell` 内用 `BoxWithConstraints` 获取真实 cell 宽，`remember` 选好的 style；`Text` 仍 `maxLines=1, softWrap=false`。
- **结果**：
  - screenshot 渲染环境：`86,420` **19.5sp**，`width=160 ≤ maxWidth=163`，`hasVisualOverflow=false`；短数字仍 22sp、102/102/68/68px 完全不变；
  - mdpi NATIVE 测试：`86,420` **20.5sp**，`lineRight=59 ≤ 59`、不溢出；128/342/57/23 仍 22sp/28sp/regular；字号由实际测量决定，不是写死 19.5/20.5。
  - 2.0× 两列（380/540dp 卡高、`largeText` 路径）与高对比路径**未改**；2.0 下 `86,420` 自然 fits（base 原样返回），只有主 Streak 数字的字重差异；高对比样例 `8,420` 仍 fit。
- **主数字字重**：`StreakStat` 的 `primary=true` 分支 `MaterialTheme.typography.displaySmall` → **`displaySmallEmphasized`**（36sp/44sp，Medium 500）。`primary=false` 的 longest streak 仍 `headlineSmall` regular；标签/颜色/字号/行高不变。仅 `StreakStat` primary 一处，未改其它 `displaySmall`。
- 未改：`OverviewCard` 列数、`OverviewStatGroup`、卡高、`FootprintLayout`、`FootprintViewModel`、图表/拖拽/隐藏/重置/读屏摘要/`FootprintScreen` 公共 API。

## 3. 新增预览与截图差异

- 新增（真实 `FootprintScreen` + 静态 `previewFootprintStats`，含 `totalChars=86420`，locale=en-rUS、dynamicColor=false、360×800、group `c5_footprint`）：
  - `footprint_light`（360×800，light）
  - `footprint_dark`（360×800，dark）
- 既有两个 Footprint 参考保持原文件名/尺寸：`footprint_font_scale_2`（360×2000，2.0× 两列）、`footprint_high_contrast`（360×800；仍使用的 `totalChars=8420` 未改）。旧 40 张其余 36 张逐字节不变。
- **before** = 40 张 C4 后参考 + 在未改 C5 代码时先以旧外观生成的 2 张新 Footprint 基线（共 42）；**after** = 改动后渲染；diff 用 `ImageChops.difference`（any channel > 0），pct = changed/(w×h)，bbox `[x0,y0,x1,y1)`。
- 实际差异 **4 张**（2 旧 Footprint + 2 新 baseline），38 张逐字节不变：

| 预览 | 类型 | changed px / % | bbox | 归因 |
|---|---|---:|---|---|
| `footprint_light` | 新 | 4,026 / 0.18% | [93,323,576,821] | 两段：`86,420` fit（x416–576, y323–375）+ 主 `6` 字重（x93–141, y749–821） |
| `footprint_dark` | 新 | 4,029 / 0.18% | [93,323,576,821] | 同上（same bands） |
| `footprint_font_scale_2` | 旧 2.0× | 679 / 0.01% | [93,1446,141,1518] | **仅** 主 Streak `6` 字重；2.0× 两列、86,420、其它所有区域不变 |
| `footprint_high_contrast` | 旧 HC | 676 / 0.03% | [93,749,141,821] | **仅** 主 Streak `6` 字重；边框/颜色/8,420/布局不变 |

- **逐项审查**：查看 before/after/diff 与完整 after light/dark：`86,420` 完整（无 `86,42(`），同排 `128 / 342 / 57 / 23` 及 `days / entries / chars / images / places` 全部完整、无重叠；数字基线与标签位置不变；未选中/其它卡/图表/分隔线/边框零 diff（4 张 diff 的 bbox 均只覆盖 `86,420` 与主 `6`）。无新裁切、无重叠。
- 旧 `footprint_font_scale_2` / `footprint_high_contrast` 的 after 人工查看：仅主 `6` 更实（Medium），无换行/裁切/布局变化。
- 哈希与全部 42 张 before/after 见 [c5-footprint-diff/](c5-footprint-diff/)（`preview-hashes.txt`、`SHA256SUMS.txt`、`diff-stats.json`、`before/`、`after/`、`diff/`）。
- **范围收口**：依 C1 已确认决定，D1/D3–D8 仍不合并，CalendarDayGrid 大字号等 B6 延后项继续延后；本轮只修 1.0× Footprint 长数字、主数字 Emphasized、补 light/dark 基线，未做其它 Footprint 改版。无 D1/D3–D8 代码改动。

## 4. 测试与验证

- 新 [FootprintTypographyFitTest.kt](../app/src/test/java/com/cov/justdiary/ui/footprint/FootprintTypographyFitTest.kt)（Robolectric `@GraphicsMode(NATIVE)`，`w360dp-h800dp-mdpi`，真实 `FootprintCardBody`；2 tests）：
  1. `long overview value fits at 360dp while short values keep titleLarge`：五个值单行；`getLineRight(0) <= maxWidth`、measured width ≤ maxWidth、无 ellipsis；`86,420` fontSize < 22sp 且 ≥12sp、lineHeight=28sp、weight=Normal；128/342/57/23 保持 titleLarge 22sp/28sp/regular；五个 value bounds 按 x 排序互不重叠。
  2. `primary streak value uses displaySmallEmphasized while secondary stays unchanged`：primary `6` 为 Medium 500、36sp/44sp（`displaySmallEmphasized`）；secondary `21` 仍 `headlineSmall` regular。
- 既有 `FootprintScreenTest`（411dp）等全部通过；全量 `./gradlew :app:assembleDebug :app:testDebugUnitTest --rerun-tasks --console=plain` → **BUILD SUCCESSFUL in 27s**；**103 suites / 813 tests / 0 failures / 0 errors / 0 skipped**（C4 → C5：+1 suite / +2 tests）；**29 条既有 warning**；`git diff --check` 0。
- 截图 validate `--rerun-tasks`：**42 tests / 0 failures / 0 errors / 0 skipped**（6 个 screenshot 类；40 → 42）。旧 40 张中仅 2 张 Footprint 变化；其余 38 张旧图逐字节不变，无范围外差异。
- 未运行真机 TalkBack / release 构建（长期 pending）；未改 DB/schema/备份/权限/依赖/版本号/CI。

## 5. 提交与回滚

- 本轮提交（自 `36ed885` 起）：
  - `cdd75a9 feat(footprint): emphasize streak and fit long numbers` —— `FootprintCards.kt`（fit helper、StatCell、StreakStat primary）、`FootprintTypographyFitTest.kt`、2 张旧 Footprint refs 更新；
  - `test(footprint): add footprint light dark baselines` —— `footprint_light`/`footprint_dark` 预览与 2 新 refs、C5 证据/报告、`c-design-direction.md`/`ROADMAP-3.0.md`；
  - 随后 `chore: update refactor state` —— `STATE.md`。
- 回滚：`git revert` 两个 C5 代码/测试提交即可回 C4 的 40 张基线；主数字字重与长数字 fit 可分开回退（StreakStat 一处 style / `fitFootprintStatValueStyle`+`StatCell` 的 `BoxWithConstraints` 一处）。不改数据结构，回滚无迁移成本。
- **未开始 C6**：Diary/Editor、阅读页 CTA 复用、Editor/DiaryRead 新预览均未动。
