# TODO · 2.0 更新

> **状态**：规划稿（2026-12-13），**未改任何代码**。  
> **基线**：1.5.8 / versionCode 14；schema v4；content v2。  
> **目标**：2.0.0 / versionCode 15。  
> **详细方案**：[`docs/plans/2.0/`](docs/plans/2.0/README.md)。

使用方式：每项完成后勾选并补一行“实际改动/偏差”；不要只勾不写，后续回归需要知道口径是否变过。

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

- [ ] **SC-01** 冻结 2.0 schema：`edit_block` 7 列、无 `diary_flag`、两个索引
  - 目标见 [05](docs/plans/2.0/05-schema-and-backup.md) §2
  - 验收：DDL 评审通过；字段不再增删
- [ ] **SC-02** `JustDiarySchema.VERSION = 5`，`onCreate` 直接建 2.0 schema
- [ ] **SC-03** `onUpgrade` 破坏式重建：删旧表 → 建新表；记录日志
  - 验收：旧库升级后是空库；不崩溃
- [ ] **SC-04** 删除 15 个地点列、`diary_flag`、`idx_block_country_region`、`idx_block_diary_quality`
- [ ] **SC-05** 删除 v1→v3、v3→v4 迁移函数与旧 schema 常量
- [ ] **SC-06** `getDiaryFlagsRange()` 改为 `SELECT day_key FROM diary WHERE ...`
- [ ] **SC-07** 删除 `INSERT/ DELETE / REBUILD_DIARY_FLAGS` 与 `diary_flag` 相关 SQL

### 1.2 模型与仓储

- [ ] **SC-08** `EditBlock` 删除 `locText/latitude/longitude/locPrecision/locQuality/country/countryCode/region1..3/recordedLocText/recordedLocPrecision/placeName/thoroughfare`
  - 保留 `id/diaryId/startTimeUtc/contentJson/searchText/createdUtc/updatedUtc`
- [ ] **SC-09** `DiaryRepository` 删除地点参数、地点 SQL、`getLocationOptions()`、`allFootprintRows()`
- [ ] **SC-10** `INSERT_BLOCK` / `UPDATE_BLOCK_CONTENT` / `TOUCH_DIARY` 去掉地点列
- [ ] **SC-11** 删除 `LocRegion` / `LocQuality` / `FootprintRow` / `FootprintNode` / `PlaceOrder` 等无用模型
- [ ] **SC-12** 删除 `RegionBackfiller`、`RootScreen` 启动回填、`SettingsEffects.BackfillRegions`
- [ ] **SC-13** 删除 `ContentFormat` 旧迁移路径；v3 直接写入，无 v2→v3 迁移
- [ ] **SC-25** 删除 `normalizeDiaryDays` / 旧日界迁移 / 相关只跑一次的启动逻辑

### 1.3 备份格式 2

- [ ] **SC-14** `manifest.formatVersion = 2`；导出写 2
- [ ] **SC-15** 导入只接受 formatVersion 2；旧包明确拒绝并提示
- [ ] **SC-16** `DiaryBackupReads` 按 2.0 列严格读取，删缺列回落
- [ ] **SC-17** `tools/make_test_backup.py` 改为 2.0 fixture
- [ ] **SC-18** `tools/verify_sqlite_schema.py` 期望 7 列、无 `diary_flag`
- [ ] **SC-19** `tools/verify_backup_interop.sh` 增加“旧包被拒绝”用例

### 1.4 测试

- [ ] **SC-20** 干净安装：建表成功、7 列、无 `diary_flag`
- [ ] **SC-21** 旧库升级：破坏式重建、空库、可正常写入
- [ ] **SC-22** 2.0 备份导出/导入往返幂等
- [ ] **SC-23** 旧 `.jdiary` 被拒绝，且不留下半套数据
- [ ] **SC-24** 全仓 grep：无 `loc_text/locText/region1/recorded_loc/place_name` 等旧列引用

---

## 2. 地点卡（L）

### 2.1 内容模型

- [ ] **L-01** 冻结 `ContentLocation` 字段、JSON 样例、精度语义
- [ ] **L-02** 新增 `ContentLocation` / `ContentPartStyle.location` / `ContentPart.location`
- [ ] **L-03** `ContentDocument.CURRENT_VERSION = 3` + golden
- [ ] **L-04** `ContentFlatten.flattenPart(location)` 返回空串
- [ ] **L-05** `ReadLayout` 增加 `PartRender.Location`
- [ ] **L-06** `DiaryText` 增加 `[地点] ...`（按卡片 `displayPrecision`）
- [ ] **L-07** `DiarySearch` 地点不参与命中、partIndex 不错位
- [ ] **L-08** `ImagePathUtil.normalizeContent` 保留 location 段

### 2.2 编辑器行模型

- [ ] **L-09** `EditorLine.location` + `isLocation`
- [ ] **L-10** `EditorPartsCodec` 双向转换（location 不参与列表/待办分组）
- [ ] **L-11** `EditorLineOps.insertLocationLine` / 删除 / 光标落点
- [ ] **L-12** 空行替换、文字行下方插入、图片行旁插入、连续两张卡

### 2.3 捕获与规则

- [ ] **L-13** `LocationCardRules`：记录档、默认显示档、可用档、文案派生
- [ ] **L-14** 手动捕获链路：权限 → `currentLocation` → `reverseGeocode` → 构造卡
- [ ] **L-15** 失败/取消：占位卡回滚、协程取消、8s 超时
- [ ] **L-16** 权限状态：精确/大致/拒绝/永久拒绝/定位服务关闭
- [ ] **L-17** 清理旧 `LocationRules` 自动状态机（Hidden/Locating/LocateFailed/NotRecorded/Recorded 只保留卡需要的部分）
- [ ] **L-18** 删除打开编辑器自动定位、回前台重试、保存缺位置确认

### 2.4 编辑 UI

- [ ] **L-19** 顶栏 `onDiscard` → `onInsertLocation`（图标/文案/禁用态）
- [ ] **L-20** 地点卡 Compose/Spannable 渲染（pin、地址、精度、chevron）
- [ ] **L-21** 点卡片打开精度菜单（复用 `AnchoredMenu`，不收键盘）
- [ ] **L-22** 改精度只改 `displayPrecision`，写回 `default_loc_precision`
- [ ] **L-23** 退格/删除卡片；删空后保留空行
- [ ] **L-24** 插入中占位卡 + 按钮进度
- [ ] **L-25** 卡片语义/无障碍动作（`地点：…；显示精度：…`、`更改显示精度`）
- [ ] **L-46** 移除顶栏「放弃修改」；返回二选一弹窗（保留草稿 / 舍弃；外部点击继续编辑）
- [ ] **L-47** 删除 `DiscardConfirm` / `performDiscardEditing`；新增退出保留/舍弃动作

### 2.5 阅读/首页/分享

- [ ] **L-26** 阅读卡片删除地点抬头；Hero 删除首条地点
- [ ] **L-27** 阅读页渲染地点卡（正文顺序、静态、语义）
- [ ] **L-28** 首页当日面板删除地点抬头；地点卡紧凑预览
- [ ] **L-29** `ShareBlock` 删除 `location`；`ShareLayout` 新增 location 段
- [ ] **L-30** 分享长图/文字按卡片 `displayPrecision` 渲染；无独立分享精度
- [ ] **L-31** 分享 `showTime` 改用 `share_show_time`
- [ ] **L-32** 分享精确/街道/区县/城市/省份各一例；精确用 `recordedText`

### 2.6 测试

- [ ] **L-40** `ContentLocation` / Editor / LocationCardRules / DiaryText / DiarySearch 单测
- [ ] **L-41** `ShareLayout` 各精度/时间组合 + 文字/长图同精度
- [ ] **L-42** `DiaryRepository` 2.0 读写：无地点列、地点只来自 content
- [ ] **L-43** Compose：插入/精度/删除/顶栏/阅读/首页/分享
- [ ] **L-44** 真机：权限/超时/拒绝/深色/英文/2.0×/横竖屏
- [ ] **L-45** 截图证据入 `docs/ui-audit/2.0/`

---

## 3. 设置与隐私（S）

- [ ] **S-01** 冻结 2.0 设置 key（11 个）与分享口径
- [ ] **S-02** `AppSettings`：删 `autoLoc` / `shareLocPrecision`，加 `shareShowTime`
- [ ] **S-03** `SettingsKeys` / `SettingsStore` 对应增删
- [ ] **S-04** `AppSettingsJson`：11 键全量往返 + 取值校验
- [ ] **S-05** 删除 `auto_loc` / `share_loc_precision` 的旧 key 与引用
- [ ] **S-06** `SettingsEffects` 删除 autoLoc/Backfill/分享精度副作用；保留 `shareShowTime` 刷新
- [ ] **S-07** 删除“地点”卡；新增“隐私”卡（权限 / 分享时间）
- [ ] **S-08** 定位权限行常驻，五种状态与点击行为
- [ ] **S-09** 分享时间开关（只影响分享图）
- [ ] **S-10** 删除 `setAutoLoc` / `setDefaultLocPrecision` / `setShareLocPrecision` 的 UI 入口
- [ ] **S-11** 字符串/图标/中英资源/无障碍
- [ ] **S-12** 设置页 Compose 测试 + 真机截图
- [ ] **S-13** 2.0 设置导入/导出全键往返
- [ ] **S-14** 全仓无 `shareLocPrecision` / `LocationResolver.shareText` 上限逻辑

---

## 4. 足迹统计（F）

### 4.1 统计引擎

- [ ] **F-01** 冻结指标口径（天/段/字/图/地点/连续/时段/星期/月度/月均）
- [ ] **F-02** `WritingStats` 模型 + `WritingStatsAggregator` 纯函数
- [ ] **F-03** 轻量查询：`day_key, start_time_utc, content_json`
- [ ] **F-04** 聚合在 `Dispatchers.Default`；旧值保留 + 代际号
- [ ] **F-05** 字数统计（非空白码点；排除地点/图片）
- [ ] **F-06** 地点计数/去重（地区优先，坐标兜底）
- [ ] **F-07** 连续天数（今天未写/昨天未写/跨年）
- [ ] **F-08** 时段 4/8/24 桶、星期 7 桶、最近 12 个月
- [ ] **F-09** 月均之最与样本不足规则

### 4.2 布局与卡片

- [ ] **F-10** `FootprintCardId` / `FootprintCardConfig` / 尺寸能力表
- [ ] **F-11** `FootprintLayoutStore`（SharedPreferences + JSON + 版本）
- [ ] **F-12** `sanitize` / `move` / `setSize` / `toggle` / `reset` 纯函数
- [ ] **F-13** 4 列 `LazyVerticalGrid` + `GridItemSpan(2/4)`
- [ ] **F-14** 6 张卡：overview / streak / time_of_day / weekday / monthly / monthly_best
- [ ] **F-15** 各尺寸内容策略（2×2 / 2×4 / 4×2 / 4×4）
- [ ] **F-16** 图表绘制/空态/数字格式
- [ ] **F-17** 自定义 sheet：显隐/尺寸/上移下移/恢复默认
- [ ] **F-18** 即时预览 + 重启保留
- [ ] **F-19** 拖拽排序（P1，可后置）

### 4.3 体验与质量

- [ ] **F-20** 动画：柱生长/尺寸/重排；减弱动态
- [ ] **F-21** 无障碍：每卡一条摘要、图表描述、自定义动作
- [ ] **F-22** 深色/英文/2.0×/横屏/折叠屏
- [ ] **F-23** 性能：10k 片段 <150ms；主线程无 JSON 解析
- [ ] **F-24** 删除地点树/年份筛选/摘要/旧 ViewState
- [ ] **F-25** 测试：聚合/布局/Compose/性能/截图

---

## 5. 搜索（Q）

- [ ] **Q-01** 删除 `SearchUiState.locFilter` / `SearchFilterItem.Kind.Location`
- [ ] **Q-02** 删除 `SearchViewModel` 地点候选/搜索/选择方法
- [ ] **Q-03** 删除 `SearchSql` 地点 `EXISTS` / `NO_LOC_SQL` 分支
- [ ] **Q-04** 删除 `DiaryRepository.getLocationOptions()` 与地点 SQL
- [ ] **Q-05** 删除地点筛选 UI / 地点面板 / 相关字符串
- [ ] **Q-06** 搜索框重排（56dp、圆角、清除、取消、IME）
- [ ] **Q-07** 时间筛选移到搜索框下方（单行横滑）
- [ ] **Q-08** 条件摘要只保留关键词/时间，逐条撤销/清除全部
- [ ] **Q-09** 结果列表优化（日期徽标/时间/摘要/高亮/分页）
- [ ] **Q-10** 空态/加载/错误/索引状态重做
- [ ] **Q-11** 横屏左栏 340dp + 右栏结果
- [ ] **Q-12** 动效/无障碍
- [ ] **Q-13** 关键词提交/删除/清空回归（必须与 1.5.8 一致）
- [ ] **Q-14** `SearchSqlTest` / `SearchFiltersTest` / Compose 测试
- [ ] **Q-15** 月份分组（P1，可选）

---

## 6. 清理、文档与发布（M5）

### 6.1 清理

- [ ] **C-01** 全仓无 `autoLoc` / `EditorLocationState.Hidden` / `LocationRow` / 旧精度菜单引用
- [ ] **C-02** 删除 `DiscardConfirm` / `performDiscardEditing` / `editor_discard*` 字符串
- [ ] **C-03** 删除搜索地点相关死代码/字符串
- [ ] **C-04** 删除足迹地点树死代码（`FootprintAggregator` 旧函数、`FootprintNode`、`PlaceOrder` 等）
- [ ] **C-05** 删除未使用资源/图标；确认 R8 资源压缩
- [ ] **C-06** 删除 `RegionBackfiller` / `SettingsEffects.BackfillRegions` / 启动回填
- [ ] **C-07** 删除 `day_start_hour` 之外确认无用的旧设置键（可选）
- [ ] **C-08** 全仓 grep：无旧地点列/`diary_flag`/旧备份读取

### 6.2 文档

- [ ] **D-01** `docs/app-current-state.md`：设置、地点、足迹、搜索、2.0 数据模型、变更记录
- [ ] **D-02** `docs/screens/diary.md` / `footprint.md` / `search.md` / `settings.md`
- [ ] **D-03** `docs/android-design/04-diary.md` / `05-search-footprint-settings.md`
- [ ] **D-04** `docs/architecture.md`：地点卡内容模型、统计聚合归属、2.0 schema
- [ ] **D-05** `README.md` / `docs/release.md`：2.0.0、clean break、旧包拒绝
- [ ] **D-06** `docs/android-ui-inventory.md` / `docs/android-design/README.md` 状态
- [ ] **D-07** 新增 `docs/ui-audit/2.0/` 截图与说明

### 6.3 回归

- [ ] **R-01** `./gradlew testDebugUnitTest`
- [ ] **R-02** `./gradlew assembleDebug`
- [ ] **R-03** `python3 tools/verify_sqlite_schema.py`
- [ ] **R-04** `bash tools/verify_backup_interop.sh`
- [ ] **R-05** `python3 tools/verify_docs.py`
- [ ] **R-06** 干净安装：空库建表、7 列、无 `diary_flag`
- [ ] **R-07** 旧库升级：破坏式重建、空库可写
- [ ] **R-08** 2.0 备份导出再导入；旧包被拒绝
- [ ] **R-09** 编辑草稿：进程死亡/旋转/深色/语言切换
- [ ] **R-10** 分享：精确/街道/区县/城市/省份、深色/长图/时间开关
- [ ] **R-11** 权限：允许/拒绝/大致/永久拒绝/定位关闭
- [ ] **R-12** 足迹：默认布局/自定义/重启/大数据
- [ ] **R-13** 搜索：关键词/时间/空态/错误/分页/横屏
- [ ] **R-14** TalkBack：编辑卡/地点卡/统计卡/搜索/设置
- [ ] **R-15** 性能：10k 片段统计、滚动、图表

### 6.4 发布

- [ ] **P-01** `version.properties`：`VERSION_NAME=2.0.0`，`VERSION_CODE=15`
- [ ] **P-02** `./gradlew :app:assembleRelease`
- [ ] **P-03** `python3 tools/verify_release_apk.py <apk>`
- [ ] **P-04** 真机安装 release；冷启动/卸载重装/2.0 备份导入
- [ ] **P-05** 发布说明：地点卡、移除自动地点、分享按卡片精度、足迹统计、2.0 不兼容 1.x
- [ ] **P-06** 归档截图/测试证据/构建产物校验结果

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

- [ ] 需求一/二/三/四的用户可见行为全部落地。
- [ ] 没有自动地点、没有分享精度设置、没有搜索地点筛选。
- [ ] 2.0 schema 无地点列/`diary_flag`；旧数据/旧备份不兼容是明确行为。
- [ ] 分享按卡片显示精度，长图与文字一致。
- [ ] 统计口径有文档 + 单测；自定义布局重启保留。
- [ ] 关键流程 TalkBack 可走；2.0× 字号不裁切。
- [ ] 全量单测、Robolectric、Compose 测试、schema/backup/docs 校验全绿。
- [ ] `docs/app-current-state.md` 与实现一致；发布说明写完。
- [ ] release APK 已签名、版本号正确、干净安装验证通过。
