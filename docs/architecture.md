# 架构与数据契约

## 代码边界

- `app/`：Application、Activity、启动入口和依赖装配。
- `ui/root/`：顶层导航与日记全屏路由；`ui/<feature>/`：页面、交互和对应 ViewModel。
- `ui/components/`、`ui/adaptive/`、`ui/theme/`：共享 UI、自适应窗口信息和主题。
- `data/`：SQLite 查询、仓库、索引、聚合和分享排版。
- `model/`：持久化与领域类型；`service/`：系统 API、备份、提醒、媒体和设置副作用。

Composable 负责渲染状态和发出事件；ViewModel 协调界面状态；仓库负责读写；Service 封装平台能力。状态归属 ViewModel 或明确的导航状态，不放入可变全局对象。

## 持久化格式

- SQLite：`JustDiarySchema.VERSION = 6`（2.x 内从 v5 起逐版本、事务迁移并重建 FTS；缺步骤或失败整体回滚）。`diary` 保存日期、摘要和搜索文本；`edit_block` 保存时间、正文 JSON 和搜索文本；FTS5 可用时建立全文索引，不可用时搜索降级。日记标记由 `diary.day_key` 查询。
- 正文：`ContentDocument.CURRENT_VERSION = 3`，文档由 `parts` 数组组成。段落样式、图片和地点卡存在 `content_json`；地点不存于独立数据库列。
- 备份：`.jdiary` 是 ZIP，含 `manifest.json`、`db/just_diary.db` 和引用图片。当前只接受 `formatVersion = 2`，导入校验数据库与媒体引用后合并。可选的 `manifest.encryptedMirrorCredentials`（默认空、旧包没有）保存用户用备份口令加密的对象存储镜像凭证；字段用 PBKDF2-HMAC-SHA256 + AES-256-GCM，明文凭证不写进备份。
- 2.x 不迁移 1.x 数据库、设置或备份；旧备份会明确拒绝。2.x 内的 schema 升级只允许走 `JustDiaryMigrations` 的逐版本事务步骤，保留日记、地点卡与媒体引用；v5/v6 的 formatVersion 2 备份都可合并。1.x clean break 与后续迁移分开处理。

这些格式都是用户数据边界。调整 schema、正文编码或备份布局时，应检查读写、搜索、媒体清理、导入失败回滚和已有备份行为，并同步更新相关测试与本页。

## 主要流程

- 首页、阅读/编辑、足迹、搜索、设置各由自己的 ViewModel 管理页面状态。
- 搜索文本由正文内容生成；地点卡不进入搜索文本。FTS 索引可重建。
- 编辑草稿写入应用私有目录；图片由应用私有媒体目录管理，导入导出通过系统文件选择器。
- 提醒使用 WorkManager；定位和图库等系统能力由 `service/` 提供。
- 农历日期由 `service/Lunar` 的内置 1900–2100 历表换算，不再依赖设备 ICU 推算；表值与香港天文台对照表核对，范围外才回退平台日历。月/年历、DayPanel 和日记 DayCover 共用这一入口。显示标签另由 `service/LunarEvents` 原位覆盖中国大陆现行法定节假日（元旦、除夕、春节、清明、五一、端午、中秋、国庆）与 1901–2100 二十四节气；节气按中国标准时间日期，覆盖只改文字，不改变农历日期或日记数据。

## 页面指南

- [首页](screens/home.md)
- [日记阅读与编辑](screens/diary.md)
- [足迹](screens/footprint.md)
- [搜索](screens/search.md)
- [设置](screens/settings.md)
- [横屏与可变窗口](landscape-and-foldables.md)
