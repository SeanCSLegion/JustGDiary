# 3.0 路线图

- 记录时间：2026-12-26（Asia/Shanghai）；最后更新：2026-12-26（A1 完成）
- 起点：`d79d8c9 chore: update refactor state`
- 这是 3.0 准备的第一阶段，按 A → B → C 推进；本轮只做 A1，不进入 B/C，也不做其它候选。

## 阶段总览

| 阶段 | 主题 | 内容 | 状态 |
|---|---|---|---|
| A | 2.0 收尾 | 修复 `flushEditorDraft` 数据丢失窗口 | 已完成（仅 A1，`8bf6150`） |
| B | 3.0 设计地基 | 视觉与行为验证基线、Material3 升级、主题 token、动效与共享组件、无障碍与性能测量 | 未开始 |
| C | 3.0 设计实施 | 设计规范、单页试点、逐屏迁移、最终验证 | 未开始 |

## A. 2.0 收尾

- [x] **A1：审计并修复 `flushEditorDraft` 数据丢失窗口** — 已完成（`8bf6150 fix: flush editor draft before app goes to background`）。确认 ON_STOP 只重启 250ms 去抖的丢稿窗口后，ON_STOP、预测性返回与顶栏返回改为先 `editorActions.flushDraft()` 同步更新 pendingDraft，再 `viewModel.flushEditorDraft()` 同步落盘；正常输入的 250ms 去抖、保存 / 放弃 / 清空语义不变，onCleared 兜底未重复写。新增 8 个回归测试（`DiaryPageStateTest` +6、`DiaryDraftLifecycleTest` +2）。验证：`./gradlew :app:assembleDebug :app:testDebugUnitTest --console=plain` → **88 suites / 762 tests，0 failures / 0 errors / 0 skipped**（原 754 + 新增 8）。详细记录见 `.refactor/STATE.md` “3.0 准备第一阶段 — A1（已完成）”。本轮只做这一项，B/C 未开始。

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
