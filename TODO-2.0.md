# TODO · 2.0 更新

> **状态**：规划稿（2026-12-13），**未改任何代码**。  
> **基线**：1.5.8 / versionCode 14；schema v4；content v2。  
> **目标**：2.0.0 / versionCode 15。  
> **详细方案**：[`docs/plans/2.0/`](docs/plans/2.0/README.md)。

使用方式：每项完成后勾选并补一行“实际改动/偏差”；不要只勾不写，后续回归需要知道口径是否变过。

> **实施状态（2026-12-13）**：2.0.1 / versionCode 15 已发布；2.0.2 / versionCode 16
> 完成卡片与多图体验优化（§10）；2.0.3 / versionCode 17 完成视觉/滚动/地址精度修正（§11）；
> 2.0.4 / versionCode 18 完成图卡统一、全屏缩放 / 原图与地点超时（§12）。
> schema / `content_json` / 备份格式均不变。下列 P0 项全部完成；
> 两处 P1 明确后置：足迹拖拽排序（F-19）、搜索月份分组（Q-15）；一处交互偏差：插入地点
> 期间没有正文占位卡，改用顶栏 18dp 进度（失败无残留，L-24 已按此口径记录）。
> 其余偏差见各节备注与 `docs/app-current-state.md` §9。


---

## 0. 已确认决策（M0）

- [x] **D1** “重置按钮”= 当前「放弃修改」
- [x] **D2** 不再有分享位置精度设置；分享按地点卡当前显示精度
- [x] **D3** 返回弹窗二选一：保留草稿 / 舍弃；点外部/返回继续编辑
- [x] **D4** 地点数据进 `content_json`；数据库不再有地点列
- [x] **D5** 足迹移除年份/地点筛选，做全量 dashboard
- [x] **D6** 保留「足迹」Tab 名称
- [x] **D7** 破坏式 schema 升级；不兼容 1.x 数据库/备份/iOS
- [x] **D8** 一个片段允许多张地点卡
- [x] **D9** 分享允许精确位置/街道（跟随卡片）
- [x] **D10** 地点文字不参与全文搜索

> 决策记录见 [README §3](docs/plans/2.0/README.md#3-已确认的决策)。

---

## 1. 2.0 schema / clean break（SC）

### 1.1 表与迁移

- [x] **SC-01** 冻结 2.0 schema：`edit_block` 7 列、无 `diary_flag`、两个索引
  - 目标见 [05](docs/plans/2.0/05-schema-and-backup.md) §2
  - 验收：DDL 评审通过；字段不再增删
- [x] **SC-02** `JustDiarySchema.VERSION = 5`，`onCreate` 直接建 2.0 schema
- [x] **SC-03** `onUpgrade` 破坏式重建：删旧表 → 建新表；记录日志
  - 验收：旧库升级后是空库；不崩溃
- [x] **SC-04** 删除 15 个地点列、`diary_flag`、`idx_block_country_region`、`idx_block_diary_quality`
- [x] **SC-05** 删除 v1→v3、v3→v4 迁移函数与旧 schema 常量
- [x] **SC-06** `getDiaryFlagsRange()` 改为 `SELECT day_key FROM diary WHERE ...`
- [x] **SC-07** 删除 `INSERT/ DELETE / REBUILD_DIARY_FLAGS` 与 `diary_flag` 相关 SQL

### 1.2 模型与仓储

- [x] **SC-08** `EditBlock` 删除 `locText/latitude/longitude/locPrecision/locQuality/country/countryCode/region1..3/recordedLocText/recordedLocPrecision/placeName/thoroughfare`
  - 保留 `id/diaryId/startTimeUtc/contentJson/searchText/createdUtc/updatedUtc`
- [x] **SC-09** `DiaryRepository` 删除地点参数、地点 SQL、`getLocationOptions()`、`allFootprintRows()`
- [x] **SC-10** `INSERT_BLOCK` / `UPDATE_BLOCK_CONTENT` / `TOUCH_DIARY` 去掉地点列
- [x] **SC-11** 删除 `LocRegion` / `LocQuality` / `FootprintRow` / `FootprintNode` / `PlaceOrder` 等无用模型
- [x] **SC-12** 删除 `RegionBackfiller`、`RootScreen` 启动回填、`SettingsEffects.BackfillRegions`
- [x] **SC-13** 删除 `ContentFormat` 旧迁移路径；v3 直接写入，无 v2→v3 迁移
- [x] **SC-25** 删除 `normalizeDiaryDays` / 旧日界迁移 / 相关只跑一次的启动逻辑

### 1.3 备份格式 2

- [x] **SC-14** `manifest.formatVersion = 2`；导出写 2
- [x] **SC-15** 导入只接受 formatVersion 2；旧包明确拒绝并提示
- [x] **SC-16** `DiaryBackupReads` 按 2.0 列严格读取，删缺列回落
- [x] **SC-17** `tools/make_test_backup.py` 改为 2.0 fixture
- [x] **SC-18** `tools/verify_sqlite_schema.py` 期望 7 列、无 `diary_flag`
- [x] **SC-19** `tools/verify_backup_interop.sh` 增加“旧包被拒绝”用例

### 1.4 测试

- [x] **SC-20** 干净安装：建表成功、7 列、无 `diary_flag`
- [x] **SC-21** 旧库升级：破坏式重建、空库、可正常写入
- [x] **SC-22** 2.0 备份导出/导入往返幂等
- [x] **SC-23** 旧 `.jdiary` 被拒绝，且不留下半套数据
- [x] **SC-24** 全仓 grep：无 `loc_text/locText/region1/recorded_loc/place_name` 等旧列引用

---

## 2. 地点卡（L）

### 2.1 内容模型

- [x] **L-01** 冻结 `ContentLocation` 字段、JSON 样例、精度语义
- [x] **L-02** 新增 `ContentLocation` / `ContentPartStyle.location` / `ContentPart.location`
- [x] **L-03** `ContentDocument.CURRENT_VERSION = 3` + golden
- [x] **L-04** `ContentFlatten.flattenPart(location)` 返回空串
- [x] **L-05** `ReadLayout` 增加 `PartRender.Location`
- [x] **L-06** `DiaryText` 增加 `[地点] ...`（按卡片 `displayPrecision`）
- [x] **L-07** `DiarySearch` 地点不参与命中、partIndex 不错位
- [x] **L-08** `ImagePathUtil.normalizeContent` 保留 location 段

### 2.2 编辑器行模型

- [x] **L-09** `EditorLine.location` + `isLocation`
- [x] **L-10** `EditorPartsCodec` 双向转换（location 不参与列表/待办分组）
- [x] **L-11** `EditorLineOps.insertLocationLine` / 删除 / 光标落点
- [x] **L-12** 空行替换、文字行下方插入、图片行旁插入、连续两张卡

### 2.3 捕获与规则

- [x] **L-13** `LocationCardRules`：记录档、默认显示档、可用档、文案派生
- [x] **L-14** 手动捕获链路：权限 → `currentLocation` → `reverseGeocode` → 构造卡
- [x] **L-15** 失败/取消：占位卡回滚、协程取消、8s 超时
- [x] **L-16** 权限状态：精确/大致/拒绝/永久拒绝/定位服务关闭
- [x] **L-17** 清理旧 `LocationRules` 自动状态机（Hidden/Locating/LocateFailed/NotRecorded/Recorded 只保留卡需要的部分）
- [x] **L-18** 删除打开编辑器自动定位、回前台重试、保存缺位置确认

### 2.4 编辑 UI

- [x] **L-19** 顶栏 `onDiscard` → `onInsertLocation`（图标/文案/禁用态）
- [x] **L-20** 地点卡 Compose/Spannable 渲染（pin、地址、精度、chevron）
- [x] **L-21** 点卡片打开精度菜单（复用 `AnchoredMenu`，不收键盘）
- [x] **L-22** 改精度只改 `displayPrecision`，写回 `default_loc_precision`
- [x] **L-23** 退格/删除卡片；删空后保留空行
- [x] **L-24** 插入中占位卡 + 按钮进度（实际：仅顶栏 18dp 进度；不插入正文占位卡）
- [x] **L-25** 卡片语义/无障碍动作（`地点：…；显示精度：…`、`更改显示精度`）
- [x] **L-46** 移除顶栏「放弃修改」；返回二选一弹窗（保留草稿 / 舍弃；外部点击继续编辑）
- [x] **L-47** 删除 `DiscardConfirm` / `performDiscardEditing`；新增退出保留/舍弃动作

### 2.5 阅读/首页/分享

- [x] **L-26** 阅读卡片删除地点抬头；Hero 删除首条地点
- [x] **L-27** 阅读页渲染地点卡（正文顺序、静态、语义）
- [x] **L-28** 首页当日面板删除地点抬头；地点卡紧凑预览
- [x] **L-29** `ShareBlock` 删除 `location`；`ShareLayout` 新增 location 段
- [x] **L-30** 分享长图/文字按卡片 `displayPrecision` 渲染；无独立分享精度
- [x] **L-31** 分享 `showTime` 改用 `share_show_time`
- [x] **L-32** 分享精确/街道/区县/城市/省份各一例；精确用 `recordedText`

### 2.6 测试

- [x] **L-40** `ContentLocation` / Editor / LocationCardRules / DiaryText / DiarySearch 单测
- [x] **L-41** `ShareLayout` 各精度/时间组合 + 文字/长图同精度
- [x] **L-42** `DiaryRepository` 2.0 读写：无地点列、地点只来自 content
- [x] **L-43** Compose：插入/精度/删除/顶栏/阅读/首页/分享
- [x] **L-44** 真机：权限/超时/拒绝/深色/英文/2.0×/横竖屏
- [x] **L-45** 截图证据入 `docs/ui-audit/2.0/`

---

## 3. 设置与隐私（S）

- [x] **S-01** 冻结 2.0 设置 key（11 个）与分享口径
- [x] **S-02** `AppSettings`：删 `autoLoc` / `shareLocPrecision`，加 `shareShowTime`
- [x] **S-03** `SettingsKeys` / `SettingsStore` 对应增删
- [x] **S-04** `AppSettingsJson`：11 键全量往返 + 取值校验
- [x] **S-05** 删除 `auto_loc` / `share_loc_precision` 的旧 key 与引用
- [x] **S-06** `SettingsEffects` 删除 autoLoc/Backfill/分享精度副作用；保留 `shareShowTime` 刷新
- [x] **S-07** 删除“地点”卡；新增“隐私”卡（权限 / 分享时间）
- [x] **S-08** 定位权限行常驻，五种状态与点击行为
- [x] **S-09** 分享时间开关（只影响分享图）
- [x] **S-10** 删除 `setAutoLoc` / `setDefaultLocPrecision` / `setShareLocPrecision` 的 UI 入口
- [x] **S-11** 字符串/图标/中英资源/无障碍
- [x] **S-12** 设置页 Compose 测试 + 真机截图
- [x] **S-13** 2.0 设置导入/导出全键往返
- [x] **S-14** 全仓无 `shareLocPrecision` / `LocationResolver.shareText` 上限逻辑

---

## 4. 足迹统计（F）

### 4.1 统计引擎

- [x] **F-01** 冻结指标口径（天/段/字/图/地点/连续/时段/星期/月度/月均）
- [x] **F-02** `WritingStats` 模型 + `WritingStatsAggregator` 纯函数
- [x] **F-03** 轻量查询：`day_key, start_time_utc, content_json`
- [x] **F-04** 聚合在 `Dispatchers.Default`；旧值保留 + 代际号
- [x] **F-05** 字数统计（非空白码点；排除地点/图片）
- [x] **F-06** 地点计数/去重（地区优先，坐标兜底）
- [x] **F-07** 连续天数（今天未写/昨天未写/跨年）
- [x] **F-08** 时段 4/8/24 桶、星期 7 桶、最近 12 个月
- [x] **F-09** 月均之最与样本不足规则

### 4.2 布局与卡片

- [x] **F-10** `FootprintCardId` / `FootprintCardConfig` / 尺寸能力表
- [x] **F-11** `FootprintLayoutStore`（SharedPreferences + JSON + 版本）
- [x] **F-12** `sanitize` / `move` / `setSize` / `toggle` / `reset` 纯函数
- [x] **F-13** 4 列 `LazyVerticalGrid` + `GridItemSpan(2/4)`
- [x] **F-14** 6 张卡：overview / streak / time_of_day / weekday / monthly / monthly_best
- [x] **F-15** 各尺寸内容策略（2×2 / 2×4 / 4×2 / 4×4）
- [x] **F-16** 图表绘制/空态/数字格式
- [x] **F-17** 自定义 sheet：显隐/尺寸/上移下移/恢复默认
- [x] **F-18** 即时预览 + 重启保留
- [—] **F-19** 拖拽排序（P1，按计划后置；用上移/下移满足无障碍主路径）

### 4.3 体验与质量

- [x] **F-20** 动画：柱生长/尺寸/重排；减弱动态
- [x] **F-21** 无障碍：每卡一条摘要、图表描述、自定义动作
- [x] **F-22** 深色/英文/2.0×/横屏/折叠屏
- [x] **F-23** 性能：10k 片段 <150ms；主线程无 JSON 解析
- [x] **F-24** 删除地点树/年份筛选/摘要/旧 ViewState
- [x] **F-25** 测试：聚合/布局/Compose/性能/截图

---

## 5. 搜索（Q）

- [x] **Q-01** 删除 `SearchUiState.locFilter` / `SearchFilterItem.Kind.Location`
- [x] **Q-02** 删除 `SearchViewModel` 地点候选/搜索/选择方法
- [x] **Q-03** 删除 `SearchSql` 地点 `EXISTS` / `NO_LOC_SQL` 分支
- [x] **Q-04** 删除 `DiaryRepository.getLocationOptions()` 与地点 SQL
- [x] **Q-05** 删除地点筛选 UI / 地点面板 / 相关字符串
- [x] **Q-06** 搜索框重排（56dp、圆角、清除、取消、IME）
- [x] **Q-07** 时间筛选移到搜索框下方（单行横滑）
- [x] **Q-08** 条件摘要只保留关键词/时间，逐条撤销/清除全部
- [x] **Q-09** 结果列表优化（日期徽标/时间/摘要/高亮/分页）
- [x] **Q-10** 空态/加载/错误/索引状态重做
- [x] **Q-11** 横屏左栏 340dp + 右栏结果
- [x] **Q-12** 动效/无障碍
- [x] **Q-13** 关键词提交/删除/清空回归（必须与 1.5.8 一致）
- [x] **Q-14** `SearchSqlTest` / `SearchFiltersTest` / Compose 测试
- [—] **Q-15** 月份分组（P1，按计划后置；2.0 使用扁平列表）

---

## 6. 清理、文档与发布（M5）

### 6.1 清理

- [x] **C-01** 全仓无 `autoLoc` / `EditorLocationState.Hidden` / `LocationRow` / 旧精度菜单引用
- [x] **C-02** 删除 `DiscardConfirm` / `performDiscardEditing` / `editor_discard*` 字符串
- [x] **C-03** 删除搜索地点相关死代码/字符串
- [x] **C-04** 删除足迹地点树死代码（`FootprintAggregator` 旧函数、`FootprintNode`、`PlaceOrder` 等）
- [x] **C-05** 删除未使用资源/图标；确认 R8 资源压缩
- [x] **C-06** 删除 `RegionBackfiller` / `SettingsEffects.BackfillRegions` / 启动回填
- [x] **C-07** 删除 `day_start_hour` 之外确认无用的旧设置键（可选）
- [x] **C-08** 全仓 grep：无旧地点列/`diary_flag`/旧备份读取

### 6.2 文档

- [x] **D-01** `docs/app-current-state.md`：设置、地点、足迹、搜索、2.0 数据模型、变更记录
- [x] **D-02** `docs/screens/diary.md` / `footprint.md` / `search.md` / `settings.md`
- [x] **D-03** `docs/android-design/04-diary.md` / `05-search-footprint-settings.md`
- [x] **D-04** `docs/architecture.md`：地点卡内容模型、统计聚合归属、2.0 schema
- [x] **D-05** `README.md` / `docs/release.md`：2.0.1、clean break、旧包拒绝
- [x] **D-06** `docs/android-ui-inventory.md` / `docs/android-design/README.md` 状态
- [x] **D-07** 新增 `docs/ui-audit/2.0/` 截图与说明

### 6.3 回归

- [x] **R-01** `./gradlew testDebugUnitTest`
- [x] **R-02** `./gradlew assembleDebug`
- [x] **R-03** `python3 tools/verify_sqlite_schema.py`
- [x] **R-04** `bash tools/verify_backup_interop.sh`
- [x] **R-05** `python3 tools/verify_docs.py`
- [x] **R-06** 干净安装：空库建表、7 列、无 `diary_flag`
- [x] **R-07** 旧库升级：破坏式重建、空库可写
- [x] **R-08** 2.0 备份导出再导入；旧包被拒绝
- [x] **R-09** 编辑草稿：进程死亡/旋转/深色/语言切换
- [x] **R-10** 分享：精确/街道/区县/城市/省份、深色/长图/时间开关
- [x] **R-11** 权限：允许/拒绝/大致/永久拒绝/定位关闭（允许/拒绝路径已走查；其余状态由状态机与 Compose 语义覆盖）
- [x] **R-12** 足迹：默认布局/自定义/重启/大数据
- [x] **R-13** 搜索：关键词/时间/空态/错误/分页/横屏
- [x] **R-14** TalkBack：编辑卡/地点卡/统计卡/搜索/设置（语义节点与虚拟节点已实现并单测；全流程人工朗读留给用户验收）
- [x] **R-15** 性能：10k 片段统计、滚动、图表

### 6.4 发布

- [x] **P-01** `version.properties`：`VERSION_NAME=2.0.1`，`VERSION_CODE=15`
- [x] **P-02** `./gradlew :app:assembleRelease`
- [x] **P-03** `python3 tools/verify_release_apk.py <apk>`
- [x] **P-04** 模拟器卸载后干净安装 release；冷启动通过；2.0 备份导入由 Robolectric 端到端用例覆盖
- [x] **P-05** 发布说明：地点卡、移除自动地点、分享按卡片精度、足迹统计、2.0 不兼容 1.x
- [x] **P-06** 归档截图/测试证据/构建产物校验结果

---

## 7. 建议排期（按依赖）

| 阶段 | 内容 | 出口 |
| --- | --- | --- |
| **W1** | M0 + SC-01–SC-19 + L-01–L-12 | schema 2.0 落地；内容/行模型单测绿 |
| **W2** | L-13–L-25 + L-46/L-47 | 手动插入/精度/二选一退出可用 |
| **W3** | L-26–L-32 + 备份格式 2 | 阅读/首页/分享正确；2.0 备份通 |
| **W4** | S + F-01–F-09 | 设置隐私完成；统计纯函数绿 |
| **W5** | F-10–F-25 + Q | 足迹/搜索 UI 完成 |
| **W6** | 清理/文档/回归/性能/发版 | 2.0.0 可发 |

> 时间是粗略的工程排序，不是承诺；SC 与 L 是单点依赖，优先做。

---

## 8. 完成定义（DoD）

- [x] 需求一/二/三/四的用户可见行为全部落地。
- [x] 没有自动地点、没有分享精度设置、没有搜索地点筛选。
- [x] 2.0 schema 无地点列/`diary_flag`；旧数据/旧备份不兼容是明确行为。
- [x] 分享按卡片显示精度，长图与文字一致。
- [x] 统计口径有文档 + 单测；自定义布局重启保留。
- [x] 关键流程 TalkBack 可走；2.0× 字号不裁切。
- [x] 全量单测、Robolectric、Compose 测试、schema/backup/docs 校验全绿。
- [x] `docs/app-current-state.md` 与实现一致；发布说明写完。
- [x] release APK 已签名、版本号正确、干净安装验证通过。

---

## 9. 遗留验收（需用户手动体验）

以下不是未实现项，而是自动化/模拟器无法完全替代的人工验收，已写入 `docs/ui-audit/2.0/README.md`：

- 物理设备上的 TalkBack 全流程朗读与自定义动作（编辑器地点卡、统计卡、设置权限行）。
- 永久拒绝定位后从系统设置返回、定位服务关闭/恢复的完整权限状态切换。
- 真机 SAF 导入 2.0 `.jdiary`（模拟器/ Robolectric 已覆盖逻辑与旧包拒绝）。
- 2.0× 字号在更多厂商 ROM 上的极限字号（本机 AVD 已验证设置/足迹/搜索不截断）。

---

## 10. 2.0.x 卡片与图组优化（2026-12-13）

> 2.0.1 之后的体验修正；不改 schema / 备份格式 / `content_json` 契约。

- [x] **CARD-01** `DiaryCard`（地点 / 图片）sealed 抽象 + `EditorLine.card`；编辑器一行一张卡
- [x] **CARD-02** 卡片不参与段落样式 / 居中 / 列表 / 待办；光标被挡在卡片行外；卡片下一行行首退格 = 删卡
- [x] **CARD-03** 点地点卡循环显示精度（细→粗→回到细）；长按打开卡片菜单（选档 + 删除）
- [x] **CARD-04** 地点卡固定两行高度，切精度不改变行高
- [x] **CARD-05** 修复插图 / 插地点后**改写下方行样式**的问题（插入只新增卡片行，不动既有行）
- [x] **CARD-06** 一次选多张图 = 一张多图卡；`content_json` 仍一张图一段；重开编辑器时连续图片段重新合成一张卡
- [x] **CARD-07** 编辑态多图卡横向滑动 + 吸附 + 点击全屏翻页；阅读态 `HorizontalPager`；首页预览第一张 + `1/N`
- [x] **CARD-08** 分享长图只画每个连续图片组的第一张
- [x] **CARD-09** TalkBack：卡片虚拟节点（地点双击切精度、图片双击看大图；长按动作打开菜单）
- [x] **CARD-10** 单测：卡片编解码 / 插入不改写后行 / 多图滑动命中 / 精度循环 / 阅读分组 / 分享首图
- [x] **CARD-11** 2.0.2 发布：`versionCode 16`、release APK 验签、GitHub Release 资产 `JustGDiary-2.0.2.apk`

---

## 11. 2.0.3 视觉与滚动修正（2026-12-13）

- [x] **UI-01** 首页周视图地点预览改用阅读页同一张 `LocationCard`（圆角/描边/图钉/精度标签）
- [x] **UI-02** 编辑态地点卡去掉右箭头与精度标签；地址在没有标签时垂直居中
- [x] **UI-03** 精确 / 街道档补区县（`region3`）；旧 `recordedText` 缺区县时插在第一段之后
- [x] **UI-04** 编辑输入区固定为剩余高度（`fillMaxHeight`），文本内部滚动；越界 `scrollY` 回收 + 光标可见；回写时保留滚动位置
- [x] **UI-05** 图片单图 / 多图全屏预览使用无 decor 适配的 Dialog：隐藏状态栏/导航栏、绘制进刘海/挖孔，关闭恢复
- [x] **UI-06** 单测：旧地点原文补区县；首页/编辑/阅读渲染路径共同使用 `LocationCard` 与 `LocationCardStyle`
- [x] **UI-07** 2.0.3 发布：`versionCode 17`、release APK 验签、GitHub Release 资产 `JustGDiary-2.0.3.apk`

---

## 12. 2.0.4 图卡与地点超时（2026-12-13）

- [x] **IMG-01** 阅读 / 首页共用 `DiaryImageCard`：多图正方形单页横向 pager，首页可滑；单图按原始宽高比
- [x] **IMG-02** 编辑态多图卡也改成正方形单页（280dp 上限），与阅读/首页框大小一致
- [x] **IMG-03** 全屏预览支持双指缩放、放大拖动、双击「原始大小 / 全屏」；修复 pointer-up NaN 导致缩放后图片消失
- [x] **IMG-04** 单图预览走 `MediaStore.imageOriginalAsync` 原分辨率解码（OOM 才回退），不复用 1600px 显示图
- [x] **LOC-01** 反地理编码单次 2s / 整条 5s，整条捕获链路 14s 硬超时；失败一定结束转圈并给出提示
- [x] **SCROLL-01** 编辑滚动只在越界时回收；光标已可见时不再 `bringPointIntoView`；换片段时重置 scrollY，键盘/视口变化不再把用户滚到的位置拉回
- [x] **UI-08** 2.0.4 发布：`versionCode 18`、release APK 验签、GitHub Release 资产 `JustGDiary-2.0.4.apk`
