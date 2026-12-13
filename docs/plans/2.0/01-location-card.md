# 01 · 地点卡片（手动插入）

> 对应需求一。前置决策：D1、D3、D4、D7、D8。  
> 目标：删除自动地点元数据链路，把地点变成**正文里的内容卡片**；用户在编辑页手动插入，点卡片改显示精度。

---

## 1. 现状（1.5.8）

### 1.1 地点是片段的元数据，不是内容

- `edit_block` 有 `loc_text / latitude / longitude / loc_precision / loc_quality / country / country_code / region1..3 / recorded_loc_text / recorded_loc_precision / place_name / thoroughfare`。
- 编辑器打开新建片段时，若 `auto_loc` 开，自动定位并反地理编码；地点显示在编辑卡顶部的一枚胶囊里。
- 阅读页/首页把 `block.locText` 显示在时间行旁边；分享长图把 `block.location` 画在每条记录的时间行。
- 足迹按 `country/region1/region2` 建地点树。
- 保存后地点不能再补；新建时没定位到会弹「未获取到位置」。

关键代码：

| 位置 | 作用 |
| --- | --- |
| `ui/diary/DiaryPageViewModel.kt:702-751` | 打开编辑器自动 `beginLocate()` |
| `ui/diary/DiaryPageScreen.kt:177-182` | 进编辑页自动申请定位权限 |
| `ui/diary/EditorScreen.kt:327-331` | 编辑卡顶部的 `LocationRow` |
| `service/LocationRules.kt` | 自动定位/重试/保存确认的全部状态机 |
| `ui/diary/DiaryPageShareController.kt:75-99` | 分享时把 `block.location` 注入 `ShareBlock` |
| `data/ShareLayout.kt:459-493` | 分享图的地点行 |
| `ui/home/HomeDayPanel.kt:282-284` | 首页片段卡的地点抬头 |
| `ui/diary/DiaryReadScreen.kt:429-447` | 阅读卡片的地点抬头 |

### 1.2 顶栏的“重置”

当前编辑态顶栏是：

```
←        [插图] [放弃修改] [保存]
```

`DiaryTopBar.kt:172-203` 的 `EditActions` 里第二个按钮是 `onDiscard`。需求里的“重置按钮”按 **D1** 理解为这个「放弃修改」。

### 1.3 需求措辞的解读

“将原本的插入地点、分享地点的内容移除”按以下口径执行：

- **移除**：自动插入地点链路、编辑卡顶部的地点胶囊、阅读/首页每条记录的地点抬头、分享图里由 `block.location` 自动生成的地点行。
- **保留**：地点能力本身；分享里的地点改由**地点卡**提供，直接使用卡片当前的显示精度，没有额外的分享精度设置。

也就是说，不是把“地点”从产品里删掉，而是把它从“每条记录的隐式元数据”改成“正文里显式的内容卡”。

---

## 2. 目标交互

### 2.1 顶栏

```
←        [插图] [插入地点] [保存]
```

- 「插入地点」放在「插图」与「保存」之间，替换原来的「放弃修改」。
- 图标建议用**自绘 pin + plus**（`AppIcons.AddLocation`），不要引入 `material-icons-extended`；内容描述：`插入地点` / `Insert location`。
- 定位中：按钮显示 18dp 环形进度并禁用重复点击；不要用全屏 loading。
- 无权限/失败：按钮恢复可点；Snackbar 说明原因并提供可执行动作（重试 / 去设置 / 打开定位服务）。

### 2.2 插入流程

```
点「插入地点」
  ├─ 正在定位 → 忽略
  ├─ 未授权 → 申请 FINE + COARSE
  │     ├─ 拒绝 → Snackbar「需要位置权限才能插入地点」[去设置]
  │     └─ 允许 → 继续
  ├─ 系统定位关闭 → Snackbar「请打开定位服务」
  ├─ currentLocation(8s) → 取系统授权范围内最高精度
  ├─ reverseGeocode(4 次重试)
  ├─ 成功 → 在光标处插入地点卡（定位中先放占位卡）
  └─ 失败 → 移除占位卡 → Snackbar「没有获取到位置」[重试]
```

- **不再**在打开编辑器时自动申请权限或定位。
- **不再**有“保存时没有位置”的二次确认。
- 反地理编码失败但坐标拿到：按失败处理，不插入半张卡；避免出现“有坐标、没有地址、无法调精度”的卡片。
- 定位结果按系统授权取最高精度：
  - `ACCESS_FINE_LOCATION` → 记录档 `exact`，保留坐标、地点名、街道；
  - 仅 `ACCESS_COARSE_LOCATION` → 记录档 `city`，保留坐标与城市/省/国家；
  - **不因为显示精度设置而降级记录**。
- 允许一个片段插入多张地点卡；不做去重（同一地点可以再次插入）。

### 2.3 卡片样式

```
┌──────────────────────────────────────┐
│ 📍  深圳湾公园 · 滨海大道 · 深圳市 …  │  ← 地址，最多 2 行
│     精确位置                      ›   │  ← 精度标签 + 可点提示（编辑态）
└──────────────────────────────────────┘
```

- 容器：`surfaceContainerLow`（浅色）/ `surfaceContainer`（深色），12dp 圆角，1dp `outlineVariant` 可选，内边距 12×10。
- 左侧：18dp pin 图标，`primary` 或 `onSurfaceVariant`（不要用高饱和色块，地点是辅助信息）。
- 主文案：`bodyMedium`，最多 2 行，`Ellipsis`；精度标签：`labelSmall`，`onSurfaceVariant`。
- 编辑态右侧：`chevron_right` 或“精度”小胶囊，点击整张卡打开精度菜单。
- 阅读态：不显示 chevron，不响应点击（或只做长按选择，跟随卡片多选规则）。
- 分享长图：使用更紧凑的“pin + 地址”一行/两行，不画编辑态的 chevron。
- 空地址不允许出现；地址至少要有地区或地点名。
- 卡片整体是一个语义节点：`地点：深圳湾公园 · 滨海大道 · 深圳市；显示精度：精确位置`。编辑态追加自定义动作「更改显示精度」。

| 设计项 | 建议值 |
| --- | --- |
| 卡片高度 | 64dp（单行）/ 76dp（两行）；按 `fontScale` 增长 |
| 内边距 | 水平 12dp / 垂直 10dp |
| 圆角 | 12dp（`Radius.field`，与图片一致） |
| 图标 | 18dp pin，`primary`（编辑态）/ `onSurfaceVariant`（阅读态） |
| 主文案 | `bodyMedium`，14/20，最多 2 行，`Ellipsis` |
| 精度标签 | `labelSmall`，11/16，`onSurfaceVariant` |
| 间距 | 图标↔文字 8dp；文字↔标签 4dp |
| 背景 | `surfaceContainerLow`；深色用 `surfaceContainer` |
| 描边 | 可选 1dp `outlineVariant`，不要和卡片阴影叠加 |
| 触控 | 整卡 ≥48dp；精度菜单项 ≥48dp |

### 2.4 精度菜单

点击卡片打开与段落样式菜单同一套 `AnchoredMenu`（不新开窗口、不收键盘）：

```
精确位置   ✓
街道
区县
城市
省份
```

- 选项由 **记录档 + 实际可表达的字段** 决定（沿用 `LocationRules.availableLevels` 的规则）：
  - 记录档 `exact`：至少提供「精确位置」；有 `thoroughfare` 才提供「街道」；
  - 记录档 `street`：只提供「街道」及更粗的档；
  - 记录档 `city`：城市 / 省份；
  - 缺区县/城市字段时，不显示对应档，或落到更粗的可用档。
- 选择后：
  - 只改 `ContentLocation.displayPrecision`；
  - 卡片文案按 `LocationCardRules.textFor(card, precision)` 重新派生；
  - 把该档写入 `default_loc_precision`，作为**下一张地点卡的默认显示精度**（需求二）；
  - **不改变** `latitude / longitude / region / recordedText / recordedPrecision`。
- 默认显示精度：
  - 新安装 / 未选择过：`exact`（若记录档是 `city`，实际落到 `city`）；
  - 用户改过：沿用 `default_loc_precision`，再夹到当前卡片可表达的档位；
  - 旧版本 `default_loc_precision` 若为 `auto/street`，归一成 `exact`（沿用现有逻辑）。
- 菜单打开时键盘不被收起；卡片不抢焦点。

### 2.5 光标与删除

- 地点卡是**独立附件行**，与图片行同级：
  - 光标在空行 → 卡片占用该空行；
  - 光标在文字行 → 卡片插到该行下面，原文字不动；
  - 插入后光标落到卡片下面新开的一行（与插图一致）。
- 卡片行内不能输入文字；点击卡片选中该行；左右方向键跨过整张卡。
- 退格/删除卡片：与删除图片行一致；若这是片段唯一内容，删完后保留一个空行。
- 不支持撤销/重做（与 1.5.8 一致）；删除即生效，保存后落库。

---

## 3. 数据模型

### 3.1 `ContentLocation`

新增到 `model/ContentPart.kt`（或同包新文件）：

```kotlin
@Serializable
data class ContentLocation(
    val latitude: Double,
    val longitude: Double,
    val accuracyMeters: Float? = null,
    val capturedAtUtc: Long? = null,
    /** 记录时最细一档与原文；用于回到 exact/street 时原样显示。 */
    val recordedPrecision: String,
    val recordedText: String,
    /** 当前显示档；只影响渲染。 */
    val displayPrecision: String,
    val placeName: String = "",
    val thoroughfare: String = "",
    val country: String = "",
    val countryCode: String = "",
    val region1: String = "",
    val region2: String = "",
    val region3: String = "",
)
```

`ContentPart` 增加：

```kotlin
val location: ContentLocation? = null
```

解码容错：`ContentLocation` 的所有字段都应能给默认值（坐标 0、文本空、精度 `none`），坏备份里的缺字段/未知值不能抛异常；`style=location` 但 `location=null` 时降级为空行/忽略，不让整篇日记打不开。

`ContentPartStyle` 增加：

```kotlin
const val location = "location"
```

### 3.2 JSON 形态

`ContentPart` 的字段顺序目前按字母序（与 iOS 逐字节兼容）。`location` 应放在 `items` 与 `runs` 之间：

```json
{
  "style": "location",
  "location": {
    "accuracyMeters": 12.5,
    "capturedAtUtc": 1760000000000,
    "country": "中国",
    "countryCode": "CN",
    "displayPrecision": "exact",
    "latitude": 22.5,
    "longitude": 113.9,
    "placeName": "深圳湾公园",
    "recordedPrecision": "exact",
    "recordedText": "深圳湾公园, 滨海大道 · 深圳市 · 广东省 · 中国",
    "region1": "广东省",
    "region2": "深圳市",
    "region3": "南山区",
    "thoroughfare": "滨海大道"
  }
}
```

> 实际序列化键顺序由 kotlinx 属性声明顺序决定；`ContentLocation` 内部也按字母序声明。golden 测试锁定。

### 3.3 `ContentDocument` 版本

- `CURRENT_VERSION = 3`。
- 新增 `location` 段是**结构新增**，不是替换旧段。
- 2.0 不做旧内容迁移：只保证新写入的 v3 内容可读；v1/v2 的宽松解码可以保留，但不作为产品承诺。
- `content_format_version` 在 2.0 直接为 3；没有“v2→v3 一次性迁移”这一步（见 [05](05-schema-and-backup.md)）。

### 3.4 2.0 不再有地点列

2.0 是 clean break：`edit_block` 的 15 个地点列全部删除，不存在“兼容影子”，也不再把第一张卡写回旧列。

- 地点只存在于 `content_json`。
- 保存、备份、统计、分享都只读 `content_json`。
- 旧数据库/旧 `.jdiary` 不迁移、不读取；测试机先卸载旧版（见 [05](05-schema-and-backup.md)）。

**影响**：2.0 不再与 1.x / iOS 互导地点；这是本轮明确接受的取舍。

### 3.5 搜索与纯文本

- `ContentFlatten.flattenPart(location)` 返回 `""`：地点不进入 `search_text`、FTS、`summary`。
- `ReadLayout.renderModel` 增加 `PartRender.Location`。
- `DiaryText` 增加 `[地点] 地址`（复制/分享文字时保留地点）；文案直接使用卡片当前的 `displayPrecision`，与长图一致，没有独立的“分享精度”降级。
- `ImagePathUtil.normalizeContent` 不应把 `location` 段丢掉；新增序列化字段后要补 golden/往返测试。
- `DiarySearch.units(location)` 返回空列表：地点卡不产生搜索命中。

---

## 4. 编辑器实现要点

### 4.1 行模型

`EditorLine` 增加：

```kotlin
val location: ContentLocation? = null
val isLocation: Boolean get() = location != null
```

`EditorPartsCodec`：

- `linesToParts`：`location != null` → `ContentPart(style = "location", location = ...)`；不参与列表/待办分组。
- `partsToLines`：`style == "location"` → `EditorLine(location = part.location)`；`location == null` 的坏数据降级成空行或正文，不能崩溃。
- `EditorLineOps` 增加：
  - `insertLocationLine(lines, index, card)` —— 规则与 `insertImageLine` 完全一致；
  - `locationLineIndexAfterInsert(lines, caretIndex)`；
  - `deleteLocationLine(lines, index)`（或复用通用行删除）。

### 4.2 渲染

`EditorTextArea` / `SpannableBridge` 当前把图片作为附件行绘制。地点卡建议复用同一套“附件行”机制：

- 新增 `LocationCardSpan`（位置、尺寸、圆角、颜色、文本布局）；
- 行高 = 卡片高度（默认 64dp，2 行文本时 76dp）；
- `onDraw` 绘制圆角底、pin、文本、精度标签、chevron；
- 点击命中卡片 → 选中该行并打开精度菜单（由 `EditorScreen` 接线）；
- 文本选择/光标跨过卡片时按一个占位符处理（与图片行一致）；
- 字体缩放时卡片高度按 `fontScale` 增长，地址最多 2 行。

> 先做纯函数行模型与几何测试，再接 `EditText` 的 `Spannable`；不要直接在 `onDraw` 里写业务判断。

### 4.3 顶栏接线

- `EditorActions` 删除 `onDiscard`，新增 `onInsertLocation`。
- `DiaryTopBar.EditActions` 参数从 `onDiscard` 改为 `onInsertLocation`；文案/图标同步。
- `DiaryPageScreen` 的权限 launcher 保留，但只在点「插入地点」时触发；删除 `LaunchedEffect(state.isRead, state.loadToken, settings.autoLoc)` 的自动申请。
- `EditorScreen` 的 `LocationRow`、`precisionMenuOpen`（旧的顶部地点胶囊菜单）删除；新增卡片点击后的精度菜单。
- `EditorActions.onFlushDraft` 保留；地点卡作为内容进入草稿序列化。

### 4.4 保存与草稿

- 地点卡是 `content_json` 的一部分，保存/草稿/恢复都走现有 `EditorDraft`，无需新增草稿字段。
- 保存时不再冻结 `location` 快照，不再有 `LocationMissing` 分支。
- 编辑已有片段时也可以插入地点（旧规则“编辑已有片段不能补地点”随自动地点一起废弃）。
- 删除全部内容（含地点卡）时，保存行为沿用“空内容退出”；已有片段删空是否删块仍由用户显式删除决定，不在本次改。

### 4.5 返回与“移除重置”后的行为（D3）

删除顶栏「放弃修改」按钮，但**保留返回时的确认弹窗**，让用户自己选择：

| 场景 | 行为 |
| --- | --- |
| 编辑中、无未保存内容 | 回阅读态（或按现有规则关闭页面） |
| 编辑中、有未保存内容 | 弹「退出编辑？」：`保留草稿` / `舍弃`（点外部或系统返回 = 继续编辑） |
| 选「保留草稿」 | 关闭/回阅读态；草稿保留，再次进入可恢复 |
| 选「舍弃」 | 清掉草稿，关闭/回阅读态；本次修改丢失 |
| 点外部 / 系统返回 | 留在编辑器，内容不变 |

- 弹窗是**两个显式动作**：安全动作（保留草稿）+ 破坏性动作（舍弃，用 `error` 色）。不额外放「继续编辑」按钮；取消通过点外部/系统返回完成。
- 顶栏不再有「放弃修改」；`DiscardConfirm`（在编辑器内回滚到打开时内容）删除。
- `performDiscardEditing`（原地回滚）删除；新增“退出并保留草稿”/“退出并舍弃”两个 ViewModel 动作。
- 这是“移除重置按钮”与“不要静默丢弃”的折中：**重置入口没了，但用户仍能在退出时明确选择丢弃**。

---

## 5. 阅读 / 首页 / 分享

### 5.1 阅读页

- 删除 `DiaryReadScreen` 卡片抬头里的 `block.locText` 行（`DiaryReadScreen.kt:429-447`）。
- 删除 Hero 卡里的首条地点（`DiaryHeroCard` 的 `first.locText`）。
- 地点卡作为 `ReadPart` 渲染在正文顺序里：
  - 与图片同宽（正文列宽），12dp 圆角；
  - 静态，不响应点击（多选/编辑仍由整卡手势处理）；
  - 语义节点：`地点：...，显示精度：...`。
- 页内搜索：地点卡不参与命中；`DiarySearch` 的 part 索引仍要正确，避免列表/待办 partIndex 偏移。

### 5.2 首页当日面板

- 删除 `DayBlockCard` 抬头里的 `block.locText`（`HomeDayPanel.kt:282-284`）。
- 地点卡在 `DayPanelPart` 中渲染为紧凑一行（pin + 单行地址，最多 1 行）；没有地点卡就不显示。
- 若一个片段只有地点卡、没有文字，卡片仍显示地点，不能空白。

### 5.3 分享长图 / 分享文字

- `ShareBlock` 删除 `location` 字段；地点完全由 `parts` 里的 location 段渲染。
- **没有** `shareLocPrecision` 设置；分享直接使用每张地点卡的 `displayPrecision`：
  - 精确位置 → 使用卡片保存的 `recordedText`（完整地址）；
  - 街道/区县/城市/省份 → 用 `ContentLocation` 的字段按该档重建；
  - 重建为空 → 不画（不退回更细的原文）；
  - 位置卡在卡片内部的间距与图片一致，但高度更小；
  - 分享图整体高度随之变化。
- `showTime` 由 `share_show_time` 决定（见 [02](02-settings-privacy.md)），不再复用 `auto_time`。
- 分享纯文本 `DiaryText` 用 `[地点] ...`，与长图使用**同一张卡的 displayPrecision**，不允许一处精确一处降级。
- 分享面板/首次分享可加一句提示：`地点按卡片上显示的精度分享`，让用户知道精确位置会进入分享。

### 5.4 首页/阅读页的“地点抬头”删除后

- 这是**有意**的用户可见变化：地点只在内容卡出现，不再出现在每条记录的时间行。
- 需要在发布说明/`app-current-state` 中明确，避免用户以为地点丢了。
- 2.0 是 clean break：没有旧数据迁移；新写的日记地点只以卡片形式出现。测试机重装后从空库开始。

---

## 6. 权限与失败

| 场景 | 行为 |
| --- | --- |
| 从未申请 | 点插入地点 → 系统权限弹窗 |
| 允许精确 | 记录 exact；卡片默认显示 exact |
| 仅允许大致 | 记录 city；卡片默认显示 city；精度菜单只到 city/province |
| 拒绝一次 | Snackbar + 「重试」；再次点击会重新申请（系统允许时） |
| 永久拒绝 | Snackbar + 「去设置」→ `ACTION_APPLICATION_DETAILS_SETTINGS` |
| 定位服务关闭 | Snackbar「请打开定位服务」+ 打开系统定位设置（`ACTION_LOCATION_SOURCE_SETTINGS`） |
| 8 秒超时 | 移除占位卡；Snackbar「没有获取到位置」[重试] |
| 反地理编码失败 | 同上；不保存坐标半成品 |
| 插入过程中退出页面 | 取消协程；占位卡不落库；草稿保持插入前内容 |

权限状态只在点按钮时读取，不缓存为“永久拒绝”；用户可能从系统设置回来改授权。

---

## 7. 测试清单

### 7.1 JVM / Robolectric

- `ContentLocation` JSON 往返：exact/street/district/city/province；缺字段；未知键。
- `ContentDocument` v3 新内容解码；golden 文件。v2 宽松解码只作为防坏数据，不列为兼容承诺。
- `EditorPartsCodec`：location 行与文字/图片/列表混排；空 location 降级不崩溃。
- `EditorLineOps`：空行替换、文字行下方插入、光标落点、删除卡片、连续两张卡。
- `LocationCardRules`：
  - 精确授权 → recorded exact；模糊 → city；
  - 默认显示 exact；用户选择 district 后下一张默认 district；
  - 改显示精度不改变 recorded 字段；
  - 无对应字段时夹到可用档。
- `DiaryText`：`[地点]` 占位；顺序正确。
- `DiarySearch`：地点不产生命中，partIndex 不错位。
- `ShareLayout`：location 段在 exact/street/district/city/province 下的文案/高度；`showTime=false` 不影响地点；分享文字与长图同精度。
- `DiaryRepository`：保存/读取的 `EditBlock` 不再有地点字段；地点只从 `content_json` 读取。
- 2.0 `.jdiary` 导出 → 再导入幂等；旧 `.jdiary` 明确拒绝。

### 7.2 Compose / 真机

- 顶栏：无「放弃修改」；「插入地点」可点；定位中禁用。
- 插入：空行/文字行/图片行旁插入；光标正确；键盘不闪。
- 精度菜单：选项正确；选择后卡片文案变化；键盘不收起。
- 删除：退格删卡；文本不被破坏。
- 阅读/首页/分享：地点卡出现，位置正确；无地点抬头。
- 权限：允许/拒绝/大致/永久拒绝/定位关闭/超时。
- 深色、英文、2.0× 字号、横竖屏、折叠屏。
- TalkBack：卡片语义、精度动作、顶栏按钮。

---

## 8. 任务拆解

| ID | 任务 | 优先级 | 依赖 | 产出/验收 |
| --- | --- | --- | --- | --- |
| LC-01 | 冻结 `ContentLocation` 字段与 JSON 样例 | P0 | D4 | 05 文档字段表定稿 |
| LC-02 | 新增模型/序列化/style + golden | P0 | LC-01 | 往返测试通过 |
| LC-03 | `ReadLayout` / `DiaryText` / `Search` 适配 | P0 | LC-02 | 纯函数测试 |
| LC-04 | 编辑器行模型 + codec + 行操作 | P0 | LC-02 | 单测覆盖插入/删除/光标 |
| LC-05 | `LocationCardRules` 重构 | P0 | LC-02 | 精度/默认档测试 |
| LC-06 | 手动捕获链路（权限、定位、geocode、取消） | P0 | LC-05 | 失败路径可回滚 |
| LC-07 | 地点卡 Compose/Spannable 渲染 | P0 | LC-04 | 编辑态可点、可删 |
| LC-08 | 顶栏替换 discard → insert location | P0 | LC-06/LC-07 | 无 discard 入口 |
| LC-09 | 阅读/首页渲染 + 删除地点抬头 | P0 | LC-03/LC-07 | 三处视觉一致 |
| LC-10 | 分享长图/文字按卡片精度渲染 + `share_show_time` | P0 | LC-02 | 精度/时间测试 |
| LC-11 | 2.0 schema 无地点列（配合 05） | P0 | D7 | 全仓无 loc 列 |
| LC-12 | 备份格式 2 / 旧包拒绝（配合 05） | P0 | LC-11 | 导入导出测试 |
| LC-13 | 删除自动地点状态机/测试 | P0 | LC-08 | 全仓无 auto locate 调用 |
| LC-14 | 移除顶栏放弃修改、二选一退出弹窗 | P0 | D3 | 保留/舍弃/外部继续 |
| LC-15 | 真机走查与截图 | P1 | LC-08–LC-14 | 证据入 `docs/ui-audit/2.0/` |
