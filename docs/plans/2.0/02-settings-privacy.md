# 02 · 设置与隐私

> 对应需求二，以及本轮确认的分享口径：**不再提供“分享位置精度”设置**，分享直接使用地点卡片当前的显示精度。  
> 目标：移除所有自动地点设置；保留定位权限并常驻可见；新增“隐私”卡，只承载定位权限与分享时间。

---

## 1. 现状（1.5.8）

设置页 7 张卡：通用 / 时间 / **地点** / 日记 / 提醒 / 数据 / 关于（`SettingsScreen.kt:348-604`）。

“地点”卡（`SettingsScreen.kt:421-490`）：

| 行 | 显示条件 | 行为 |
| --- | --- | --- |
| 自动插入地点 | 常驻 | 开关；打开时申请定位权限 + 回填地区 |
| 位置权限 | 仅 `autoLoc` 开 | 精确/模糊/未授权；点击申请或去系统设置 |
| 新增日记的默认精度 | 仅 `autoLoc` 开 | 单选：精确/区县/城市/省份 |
| 分享位置精度 | 常驻 | 隐藏/区县（默认）/城市/省份；只影响分享长图 |

相关代码：

- `model/AppSettings.kt`：`autoLoc`、`defaultLocPrecision`、`shareLocPrecision`。
- `model/AppSettingsJson.kt`：`auto_loc`、`default_loc_precision`、`share_loc_precision`。
- `service/SettingsEffects.kt`：`auto_loc` 由关变开触发权限 + 回填。
- `ui/settings/SettingsViewModel.kt`：`setAutoLoc` / `setDefaultLocPrecision` / `setShareLocPrecision`。
- `ui/diary/DiaryPageShareController.kt`：分享 `showTime` 复用 `settings.autoTime`；地点按 `shareLocPrecision` 降级。

---

## 2. 目标结构

```
通用
  语言 / 主题 / 动态取色

时间
  一周从哪天开始 / 自动记录时间

隐私
  定位权限                 ← 常驻，不再依赖任何开关
  分享时显示时间           ← 新增，独立于“自动记录时间”

日记
  允许编辑或删除历史片段

提醒
  ...

数据
  ...

关于
  ...
```

- 删除整个“地点”卡。
- “隐私”卡放在“时间”之后、“日记”之前，只有两行。
- 定位权限行**始终可见**，即使未授权、即使从未点过插入地点。
- **没有**“分享位置精度”行：分享使用地点卡自身的显示精度（见 §3.3）。
- 不再有“自动插入地点”开关，因此也不存在“关掉后权限行消失”的状态。

---

## 3. 逐行设计

### 3.1 定位权限（常驻）

| 状态 | 值文案 | 点击行为 |
| --- | --- | --- |
| 未申请 | `未开启` | 申请 `FINE + COARSE` |
| 精确 | `精确` | 打开系统应用设置，或再次申请（视系统能力） |
| 大致 | `大致` | 打开系统应用设置，提示可升级为精确 |
| 永久拒绝 | `未开启` + 副标题“已拒绝，去系统设置开启” | `ACTION_APPLICATION_DETAILS_SETTINGS` |
| 定位服务关闭 | `已授权，但定位服务关闭` | `ACTION_LOCATION_SOURCE_SETTINGS` |

- 副标题：`仅保存在本机`。
- 这一行只管理权限，不触发定位、不写入地点。
- 权限结果回到页面后刷新状态；不要缓存“永久拒绝”为永久状态。
- 如果用户从系统设置返回并授权，下一次点「插入地点」应直接可用。

### 3.2 分享时显示时间

- 新设置 key：`share_show_time`，布尔，默认 `true`。
- 只影响**分享长图**：
  - 关闭：不画头部“8:40 开始写”，也不画每条记录的时间行；
  - 开启：按现有 `showTime` 行为；
  - **不影响**阅读页、首页、编辑器的时间显示。
- 与“自动记录时间”（`auto_time`）完全解耦。
- 2.0 不兼容旧设置，因此不做“从 auto_time 种子”的迁移；新安装默认 `true`。
- 旧 `.jdiary` 不支持（见 05）；2.0 备份里存在该键，导入时直接恢复。

### 3.3 分享位置：不再有独立设置

本轮确认：**分享按用户插入的地点卡当前显示精度来**。

| 地点卡显示 | 分享图/分享文字里的地点 |
| --- | --- |
| 精确位置 | 精确位置（含地点名/街道） |
| 街道 | 街道 |
| 区县 | 区县 |
| 城市 | 城市 |
| 省份 | 省份 |

- 不存在 `share_loc_precision` 设置；设置页没有这一行。
- 分享不改变卡片、不改变保存事实、不改变下一张卡片的默认精度。
- 分享图与“分享/复制文字”必须使用**同一精度**，不能一个精确一个区县。
- **隐私提醒**：这允许精确位置进入分享图/文字。这是用户本轮明确选择；文档、发布说明、分享面板文案都需要明确“分享会带上当前显示的位置精度”，不再承诺自动降级。
- `LocationResolver.shareText` 的“只能更粗”上限逻辑删除；改为按 `ContentLocation.displayPrecision` 取文案。
- 若卡片显示精确位置，分享必须使用 `recordedText`（写日记时的完整地址），不能临时重新反地理编码。

举例：

- 日记 A 的地点卡显示“深圳湾公园 · 滨海大道 · 深圳市…” → 分享图就是这一串。
- 日记 B 的地点卡被用户改成“区县” → 分享图只出现“南山区 · 深圳市 · 广东省 · 中国”。
- 同一天两张卡精度不同：分享图各按各的显示精度，不做统一降级。

---

## 4. 设置模型与备份

### 4.1 `AppSettings` 字段变化

删除：

```kotlin
val autoLoc: Boolean
val shareLocPrecision: String
```

保留但改语义：

```kotlin
val defaultLocPrecision: String = LocPrecision.exact
```

新增：

```kotlin
val shareShowTime: Boolean = true
```

`SettingsKeys`：

- 删除 `AUTO_LOC`、`SHARE_LOC_PRECISION`。
- 保留 `DEFAULT_LOC_PRECISION`（地点卡上次选择的显示精度）。
- 新增 `SHARE_SHOW_TIME = "share_show_time"`。

### 4.2 `AppSettingsJson`

2.0 只服务 2.0 备份，不再兼容 1.x 的 10/12 键：

- 删除 `auto_loc`、`share_loc_precision`。
- 新增 `share_show_time`。
- 保留 `default_loc_precision`（内部值，不出现在设置页）。
- 业务键从 12 个变为 **11 个**：
  `day_start_hour`, `auto_time`, `allow_history_edit`, `theme_mode`, `app_language`, `week_start`, `remind_enabled`, `remind_hour`, `remind_minute`, `default_loc_precision`, `share_show_time`。
- `AppSettingsJson.toSettings` 仍做取值域校验；但不再需要 `presentKeys` 缺键兼容（2.0 备份总是全键）。
  - 若未来要兼容旧包，再单独加；2.0 不做。
- `BUSINESS_KEYS` 同步为 11 个。

> `day_start_hour` 仍是历史键：日界已固定为本地自然日，代码里恒为 0。是否在 2.0 一起从 DTO 删除，可作为收尾项；如果删，`AppSettingsJson` 变成 10 键，需同步备份测试。默认建议**保留**这个键到 2.1 再清理，避免牵动过多旧调用点。

### 4.3 设置副作用

`SettingsEffects.effectsOf`：

- 删除 `autoLoc` 由关变开的 `RequestLocationPermission` + `BackfillRegions`。
- 删除 `shareLocPrecision` 变化相关处理。
- 新增 `shareShowTime` 变化时的 `RefreshUi`（分享面板下次渲染使用新值）。
- `SettingsEffect.RequestLocationPermission` / `BackfillRegions` 若不再有调用点，删除枚举与 `AppSettingsApplier` 分支。
- 权限申请改由设置行/插入地点按钮直接触发，不再经过“设置副作用”。

---

## 5. UI 与文案

### 5.1 隐私卡

```
┌ 隐私 ────────────────────────────────┐
│ [icon] 定位权限              精确   │
│        仅保存在本机                  │
│ ─────────────────────────────────── │
│ [icon] 分享时显示时间           ●   │
│        仅影响分享图                  │
└──────────────────────────────────────┘
```

- 图标：`my_location`、`schedule`/`share`。
- 行高 64dp（带副标题）；48dp 触控目标。
- 分享时间开关副标题写“仅影响分享图”，不要写“关闭后不记录时间”。
- 由于没有分享精度行，建议在“分享”面板/首次分享时用一句轻提示说明“地点按卡片显示精度分享”，避免用户误以为仍会自动隐藏精确位置。

### 5.2 新增/修改字符串

| key | 中文 | English |
| --- | --- | --- |
| `settings_section_privacy` | 隐私 | Privacy |
| `settings_share_time` | 分享时显示时间 | Show time in shared image |
| `settings_share_time_sub` | 仅影响分享图 | Affects shared images only |
| `settings_loc_services_off` | 定位服务已关闭 | Location services are off |
| `settings_loc_denied` | 已拒绝，去系统设置开启 | Denied — enable in system settings |
| `editor_insert_location` | 插入地点 | Insert location |
| `editor_location_locating` | 正在获取位置… | Getting location… |
| `editor_location_failed` | 没有获取到位置 | Couldn’t get your location |
| `editor_location_permission_needed` | 需要位置权限才能插入地点 | Location permission is needed |
| `editor_location_services_off` | 请打开定位服务 | Turn on location services |
| `editor_location_go_settings` | 去设置 | Open settings |
| `location_card_precision` | 显示精度 | Display precision |
| `location_card_a11y` | 地点：%1$s；显示精度：%2$s | Location: %1$s; display precision: %2$s |
| `share_location_precision_hint` | 地点按卡片上显示的精度分享 | Location is shared at the precision shown on its card |

删除/不再引用：

- `settings_auto_loc` / `settings_auto_loc_sub`
- `settings_default_loc` / `settings_default_loc_sub`
- `settings_share_loc` / `settings_share_loc_sub` / `settings_share_loc_hidden`
- `settings_section_location`
- `editor_location_missing_msg`
- `editor_location_retry`（若仍用于失败 Snackbar，可改文案后保留）
- `editor_location_fetching`（改由 `editor_location_locating`）
- 自动地点相关的“保存后无法再添加位置”提示

### 5.3 无障碍

- 定位权限行：`contentDescription` 包含“定位权限，当前精确/大致/未开启”；点击语义是“申请权限”或“打开系统设置”。
- 分享时间开关：开关状态由 M3 `Switch` 自带；副标题说明作用范围。
- 所有行 ≥48dp；字号放大不裁切。

---

## 6. 测试清单

### JVM / Robolectric

- `AppSettings.from`：
  - 缺 `share_show_time` → 默认 true；
  - `auto_loc` / `share_loc_precision` 键即使出现也不再生效；
  - `default_loc_precision` 非法值 → exact。
- `AppSettingsJson`：
  - 2.0 全键往返；
  - 非法值回退；
  - 不再需要 1.x 缺键测试（旧包不支持）。
- `SettingsEffects`：
  - `auto_loc` 不再产生权限/回填副作用；
  - `shareShowTime` 变化产生 `RefreshUi`；
  - `shareLocPrecision` 不再存在。
- `SettingsViewModel`：
  - 权限行在未授权时仍显示；
  - 点击申请/打开设置事件正确；
  - 分享时间写入串行化不丢；
  - 没有 `setShareLocPrecision` / `setAutoLoc` 入口。

### Compose / 真机

- 设置页没有“自动插入地点”“新增日记的默认精度”“分享位置精度”。
- 隐私卡两行顺序正确；权限行始终可见；五种状态。
- 分享时间开关只影响分享图，不影响阅读/首页。
- 分享图/分享文字按卡片显示精度；精确/街道/区县/城市/省份各测一遍。
- 语言切换、深色、2.0× 字号、横屏。
- TalkBack：两行可读、可操作；开关状态正确。

---

## 7. 任务拆解

| ID | 任务 | 优先级 | 依赖 | 产出/验收 |
| --- | --- | --- | --- | --- |
| S-01 | 冻结 2.0 设置 key（11 个）与分享口径 | P0 | D2/D7 | 本文档 §4 定稿 |
| S-02 | `AppSettings` / `SettingsKeys` 增删字段 | P0 | S-01 | 编译通过 |
| S-03 | `AppSettingsJson` 2.0 全键往返 + 校验 | P0 | S-02 | 单测 |
| S-04 | `SettingsEffects` 清理 autoLoc / shareLoc 副作用 | P0 | S-02 | 无死枚举/调用 |
| S-05 | 设置页删“地点”卡、加“隐私”卡 | P0 | S-02 | 两行 UI |
| S-06 | 权限行常驻 + 五种状态 | P0 | S-05 | 权限流程测试 |
| S-07 | 分享时间接线 | P0 | S-05/L-30 | 分享图测试 |
| S-08 | 删除分享精度设置/字符串/`shareText` 上限 | P0 | S-02/L-30 | 全仓无 shareLocPrecision |
| S-09 | 字符串/图标/无障碍 | P0 | S-05 | 中英资源齐 |
| S-10 | 设置页回归与截图 | P1 | S-05–S-09 | 证据入 `docs/ui-audit/2.0/` |
