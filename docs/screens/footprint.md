# 足迹

实现位于 `ui/footprint/`。`WritingStatsAggregator` 聚合仓库数据，`FootprintViewModel` 只读取统计、保留旧值并在重新聚合期间显示细进度；页面布局完全固定，不再有 `FootprintLayoutStore`、本机布局状态或自定义入口。卡片布局不再随 `.jdiary` 导出，旧的 `footprint_layout` 设备键即使残留也不会影响页面。

统计按日记日期、片段时间和正文内容计算写作天数、连续记录、时段、星期与月份等汇总。地点和图片计数来自正文卡片；地点卡和图片不计入正文字符。统计字段、聚合口径、周起始旋转、语言与日期/数字格式化继续沿用既有 `WritingStats*` 与 `DateFormats`。

## 固定页面

- **FootprintHero**：全宽三容器渐变、底部 32dp 圆角、方向行走图标品牌 pill + `JUSTDIARY`（不带版本）、64sp 标题、`footprint_tagline` 与 PageSun。Hero 不放数据、不加按钮；`fontScale ≥ 1.5` 时 PageSun 让位，标题与支持句获得整行宽度。`AppTab.Footprint.drawsBehindStatusBar = true`，背景铺到状态栏下，内容内部消费 `safeDrawing` 顶部。
- **固定六卡 bento**：4 列等宽网格、**16dp** 横纵间距，内容列最大 720dp 居中；顺序固定为累计（4/4，基准 260dp，唯一 `focusContainer`）、连续记录（2/4，252dp，tertiaryContainer）与月度之最（2/4，252dp，secondaryContainer）、写作时段（2/4，286dp）与星期分布（2/4，286dp，两张 quiet 白卡）、最近 12 个月（4/4，280dp，quiet 白卡）。3.3.2 起所有卡片间距与设置页的分区卡片间距一致。基准高度是下限，本地化或字号放大时成对卡等高增长，不裁字；`fontScale ≥ 1.5` 或内容宽不足 320dp 时六卡按同序改为整行单列，纵向间距仍为 16dp。
- **没有自定义**：页面没有“自定义”、编辑态、拖拽/缩放/隐藏/显示、恢复默认、卡片点击或 chevron；六张卡始终全部显示，不设置按钮角色、点击动作或自定义无障碍动作。重新聚合进度位于固定 3dp 槽位，不让卡片位移。
- **累计**：`metricDisplay`（58/52/900）显示 totalDays，四列 totalBlocks/totalChars/totalImages/totalLocations，分隔线下列出 distinctPlaces、thisMonthBlocks、日均字数（totalChars / totalDays，无数据为 0）；`thisMonthDays` 移到最近 12 个月头部 pill。大字号下四列改 2×2、底部三列换行；长数字仍按列的可用宽度逐级缩小而不裁切。
- **连续记录**：`metricFocus`（48/44/900）显示当前连续、较小数字显示最长连续；最近 28 天固定为 7×4 日格，有记录实心、无记录空心描边（同一前景色）。空数据保留卡片与全空心格。这组空心 / 实心描边是数据编码，不属于去描边范围。
- **月度之最**：两张内嵌 16dp tile 显示最高/最低月及平均值（`insufficientSample` 时使用总天数格式），下方显示覆盖年份或不足两年说明与平均每月天数；`monthlyBest == null` 时在中间显示 `footprint_empty_chart`。
- **写作时段**：固定 8 个 3 小时桶（00–03、03–06……21–24），由同一份 `byHour` 聚合；圆角轨道/柱、tertiary 峰值与 0/6/12/18/24 轴，底部显示 `footprint_time_most` 峰值胶囊（如“最多：18–21”）。空数据在图表区居中显示 `footprint_empty_chart`。
- **星期分布**：7 根柱按设置里的周起始日旋转，secondary 峰值，底部沿用 `footprint_weekday_most` 结论；空数据显示空提示。
- **最近 12 个月**：始终画 12 个月，柱顶在天数正常字号下保留当月天数，当前月 primary 实色与数字；头部 pill 显示本周月天数（`footprint_this_month_days_value`）。大字号 / 320dp 使用紧凑数字月份轴，避免 12 个长月份名重叠；空数据显示 `footprint_empty_chart` 且 pill 为 0。
- **数据字号**：`JustDiaryExpressiveType` 中共享的 `metricDisplay`（58/52/900）与 `metricFocus`（48/44/900），均经过 `DynamicTypeMetrics` 逐档封顶。新增图标 `insights` / `local_fire_department` / `emoji_events` / `calendar_view_week`，其余复用 `directions_walk`、`schedule` 与 `calendar_month`。
- **卡片层次（3.3.3 少描边修订）**：三张白色安静图表卡（写作时段 / 星期 / 最近 12 个月）普通对比度去掉 1dp 静息描边，使用 `quietCard` 填充 + 1dp 轻环境阴影；焦点/彩色卡保持语义容器色且不叠阴影；高对比下六卡统一 1.5dp 强描边。空数据仍保留六卡与空提示。
- **无障碍**：Hero 标题 heading；每张卡合并为一个 `contentDescription`，覆盖可见数值与结论（累计八项、连续当前/最长/28 天活跃、月度之最高低与覆盖/月均、时段峰值、星期峰值、12 个月逐月天数），图标、装饰圆、轨道、柱与日格不重复朗读。高对比下卡片 1.5dp 强描边，空/实心日格以形态区分；reduce-motion 下柱形直接终态。
- **底部与按压**：底部主导航是覆盖层，页面视口延伸至导航下方，列表末端留 `LocalBottomDockClearance + 28dp`。页面卡片不可点击；主题全局关闭点击 ripple / 状态层。

## 不变边界

不改 `WritingStats` / `WritingStatsAggregator` 的统计口径、数据来源、重建语义、周起始、语言与格式化；不新增统计字段、地点筛选/地图、点击详情、编辑替代入口、导出、CTA、通知或权限。重新读取失败仍记录日志并显示空统计；首帧继续使用 `EMPTY_STATS`；重新聚合保留旧值。

## 验证索引

- 测试：`WritingStatsAggregatorTest` / `WritingStatsPerformanceTest`（统计与重建口径）、`FootprintScreenTest`（固定六卡顺序与基准高度、全部横纵卡片间距 16dp、无点击/自定义动作、合并摘要、空数据、旧布局键无效、8 个 3 小时桶、大字号单列、布局存储清理）、`FootprintTypographyFitTest`（数据字号与 DynamicType 上限、长数字适配）、`RootTabInsetsTest` / `RootTabNavigationTest`（仅目标页顶部沉浸）。
- 截图：`B2ExpandedPreviews.kt`（首屏浅/深、2.0×、高对比）与 `C53FootprintExpressivePreviews.kt`（完整页浅/深、宽屏、空数据、320dp、reduce-motion），逐张审查无裁切或重叠；3.3.3 更新三张白色卡片无描边 + 轻阴影的基线。
