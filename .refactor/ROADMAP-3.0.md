# 3.0 路线图

- 记录时间：2026-12-26（Asia/Shanghai）；最后更新：2026-12-26（A1、A2 完成）
- 起点：`d79d8c9 chore: update refactor state`
- 这是 3.0 准备的第一阶段，按 A → B → C 推进；A1、A2 已完成，B/C 未开始，不进入 B/C，也不做其它候选。

## 阶段总览

| 阶段 | 主题 | 内容 | 状态 |
|---|---|---|---|
| A | 2.0 收尾 | 修复 `flushEditorDraft` 数据丢失窗口；发布 2.0.10 供真机下载测试 | 已完成（A1 `8bf6150`；A2 `d95ef62` / `9d63063`） |
| B | 3.0 设计地基 | 视觉与行为验证基线、Material3 升级、主题 token、动效与共享组件、无障碍与性能测量 | 未开始 |
| C | 3.0 设计实施 | 设计规范、单页试点、逐屏迁移、最终验证 | 未开始 |

## A. 2.0 收尾

- [x] **A1：审计并修复 `flushEditorDraft` 数据丢失窗口** — 已完成（`8bf6150 fix: flush editor draft before app goes to background`）。确认 ON_STOP 只重启 250ms 去抖的丢稿窗口后，ON_STOP、预测性返回与顶栏返回改为先 `editorActions.flushDraft()` 同步更新 pendingDraft，再 `viewModel.flushEditorDraft()` 同步落盘；正常输入的 250ms 去抖、保存 / 放弃 / 清空语义不变，onCleared 兜底未重复写。新增 8 个回归测试（`DiaryPageStateTest` +6、`DiaryDraftLifecycleTest` +2）。验证：`./gradlew :app:assembleDebug :app:testDebugUnitTest --console=plain` → **88 suites / 762 tests，0 failures / 0 errors / 0 skipped**（原 754 + 新增 8）。详细记录见 `.refactor/STATE.md` “3.0 准备第一阶段 — A1（已完成）”。
- [x] **A2：把 2.0.10 正式发布到阿里云对象存储镜像和 GitHub，供真机下载测试** — 已完成。版本 `2.0.10` / `24`；tag `v2.0.10` 指向 `d95ef62 chore(release): 2.0.10`；发布记录提交 `9d63063`。`./gradlew publishRelease -PnotesFile=docs/release-notes/2.0.10.md` 首次通过测试 / 构建后，在发布器 preflight 因短暂未跟踪的 `.kotlin/sessions` 文件报 “Working tree is not clean” 而中止（未上传）；工作区恢复干净后，用已通过校验的同一产物按文档允许的重试路径（`--skip-tests --skip-build`）发布成功。APK **4,472,878 bytes**，sha256 `b454298a76a5c502b9355773e43f952cac4f895d0f565499e453a7775289bc2a`；测试 762。GitHub Release 与 update.json 已上线，**真机验证仍待做**（未写成已完成）；详情与 URL 见 `docs/ui-audit/2.0.10/release-verification.txt` 与 `.refactor/STATE.md` “3.0 准备第二阶段 — A2（已完成）”。本轮只做 A2，B/C 未开始。

## B. 3.0 设计地基

- 视觉与行为验证基线
- Material3 升级
- 主题 token
- 动效与共享组件
- 无障碍与性能测量

## C. 3.0 设计实施

- 设计规范
- 单页试点
- 逐屏迁移
- 最终验证
