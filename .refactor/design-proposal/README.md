# JustDiary Expressive 设计图索引

本目录是 2026-12-27 确认的 Material 3 Expressive 改版设计稿，服务设置页试点（D1）以及后续页面复用。规范母本：

- [expressive-design-system.md](../expressive-design-system.md)
- [expressive-settings-design.md](../expressive-settings-design.md)

设计图均以 393dp 逻辑宽度、2.75× 渲染生成（1081px 宽）；用来评审视觉和交互状态，不是 app 资源。

## 设置页

| 文件 | 用途 |
|---|---|
| [settings-expressive-full.png](settings-expressive-full.png) | 浅色完整设置页（可滚动长图） |
| [settings-expressive-viewport.png](settings-expressive-viewport.png) | 浅色首屏 |
| [settings-expressive-dark-full.png](settings-expressive-dark-full.png) | 深色完整设置页 |
| [settings-expressive-dark-viewport.png](settings-expressive-dark-viewport.png) | 深色首屏 |

## 设置页弹层

| 文件 | 用途 |
|---|---|
| [settings-expressive-theme-sheet.png](settings-expressive-theme-sheet.png) | 主题选择（视觉选项面板） |
| [settings-expressive-language-sheet.png](settings-expressive-language-sheet.png) | 语言选择 |
| [settings-expressive-week-sheet.png](settings-expressive-week-sheet.png) | 一周起始日选择 |
| [settings-expressive-time-sheet.png](settings-expressive-time-sheet.png) | 提醒时间（12 小时示例；真实时制跟随系统） |
| [settings-expressive-import-mode-sheet.png](settings-expressive-import-mode-sheet.png) | 导入方式（破坏性确认） |
| [settings-expressive-passphrase-sheet.png](settings-expressive-passphrase-sheet.png) | 导出 / 导入口令表单样板 |
| [settings-expressive-import-passphrase-sheet.png](settings-expressive-import-passphrase-sheet.png) | 导入口令与“不恢复凭证” |
| [settings-expressive-mirror-auth-sheet.png](settings-expressive-mirror-auth-sheet.png) | 更新镜像凭证表单（未配置/保存禁用示例） |
| [settings-expressive-result-dialog.png](settings-expressive-result-dialog.png) | 导入结果 / 结果类对话框 |
| [settings-expressive-result-error-dialog.png](settings-expressive-result-error-dialog.png) | 结果错误（导出失败/导入失败/更新失败共用） |
| [settings-expressive-update-ready-dialog.png](settings-expressive-update-ready-dialog.png) | 更新已就绪（安装/取消） |
| [settings-expressive-update-sheet.png](settings-expressive-update-sheet.png) | 发现新版本（内容面板） |
| [settings-expressive-busy-overlay.png](settings-expressive-busy-overlay.png) | 导出/导入忙碌遮罩 |

图中的 3.1.0、更新说明、统计数字等是设计占位；实现使用真实版本、发布说明和 `BackupStats`。

## 主导航

3.1.0 接入的 Expressive 底部导航（4 个固定入口，悬浮胶囊容器，选中项 `primaryContainer` 胶囊）：

| 文件 | 用途 |
|---|---|
| [settings-expressive-navbar.png](settings-expressive-navbar.png) | 主导航设计稿；设置页选中状态示例 |
| [settings-navbar.html](settings-navbar.html) | 主导航的 HTML/CSS 源文件 |

导航规范见 [expressive-design-system.md](../expressive-design-system.md) §10.12。实际实现中的 2.0× 字号标签使用 autoSize 保持完整；设计稿仍按默认字号展示。

## 品牌图形

| 文件 | 用途 |
|---|---|
| [brand-page-sun.svg](brand-page-sun.svg) | “页光”矢量资产（页扇 + 太阳 + 日晕） |
| [brand-page-sun.png](brand-page-sun.png) | 透明底 PNG 预览 |

## 设计源文件

设计稿由本地 HTML/CSS 渲染，源文件保留用于后续改稿：

- 主页面：[settings-full.html](settings-full.html)
- 弹层基础样式：[sheets.css](sheets.css)
- 各场景：[settings-theme-sheet.html](settings-theme-sheet.html)、[settings-language-sheet.html](settings-language-sheet.html)、[settings-week-sheet.html](settings-week-sheet.html)、[settings-time-sheet.html](settings-time-sheet.html)、[settings-import-mode-sheet.html](settings-import-mode-sheet.html)、[settings-passphrase-sheet.html](settings-passphrase-sheet.html)、[settings-import-passphrase-sheet.html](settings-import-passphrase-sheet.html)、[settings-mirror-auth-sheet.html](settings-mirror-auth-sheet.html)、[settings-result-dialog.html](settings-result-dialog.html)、[settings-result-error-dialog.html](settings-result-error-dialog.html)、[settings-update-ready-dialog.html](settings-update-ready-dialog.html)、[settings-update-sheet.html](settings-update-sheet.html)、[settings-busy-overlay.html](settings-busy-overlay.html)
- 品牌图形：[brand-page-sun.html](brand-page-sun.html)

源文件使用 Noto Sans SC 和 Material Symbols Rounded 渲染。字体文件体积较大，**不作为设计规范或 app 资源**；重新渲染时需从 Google Fonts 获取并放到 `fonts/`。设计图本身已经固化最终效果。
