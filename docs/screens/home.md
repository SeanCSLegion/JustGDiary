# 首页

实现位于 `ui/home/`，状态由 `HomeViewModel` 持有，窗口几何由 `ui/adaptive/` 提供。

- 月、周、年三种日历形态共享所选日期；日期标记直接读取日记日期。月/年大标题沿用原有 32sp 槽位与行高，字重为 800；“有日记”使用 secondary 短墨条（选中日为 `onPrimary`）。
- 顶栏月/周态仍是左“年份 / 月份”与右“今天”两枚胶囊，统一为 44dp 视觉高度、22dp 圆角的 tonal 胶囊（`primaryContainer` / `onPrimaryContainer`，左枚保留 `chevron_left`，右枚不加日历图标，触控下限仍为 48dp）。宽屏 DayPanel 的“今天”使用同结构 38dp 紧凑版；顶栏的文案、无障碍描述与动作不变。3.3.3 起普通对比度不再画静息描边，靠 `primaryContainer` 填充与静态 1dp 层高区分；高对比保留 1.5dp 强描边。年态继续隐藏左胶囊与 FAB，12 张迷你月仍无卡片底。
- 月/周视图（含宽屏月份分栏）在选中今天、非 morph 时显示右下唯一的悬浮 `HomeWriteFab`（64dp 高、28dp 圆角、2dp floating 阴影、`primaryContainer` 外底 + 48dp `primary` 编辑圆章）；空日标签为“写日记”，有内容为“继续写日记”。大字号（`fontScale ≥ 1.5`）或可用宽度不足时退为 64dp 图标按钮，保留同一无障碍标签。年态、非今天（未来或历史只读日）与 morph 中隐藏；点击经 one-shot `startInWrite` 直接进入该日编辑。FAB 可见时首页 Snackbar 上移避开按钮，并且两者都停在底部悬浮导航上方。
- 按用户确认，周态与分栏 DayPanel **移除底部写作 CTA**（有内容与空日都不再渲染），首页只保留 FAB 作为写作入口；卡片点击仍进入阅读，底栏、搜索与深链仍进阅读。FAB 只占自身尺寸并覆盖在内容之上，不缩短月流或 DayPanel 视口；列表 / 月流只在末尾保留滚动 clearance，最后内容可滚到按钮上方。底部主导航同样是覆盖层，不占页面行；首页视口延伸到导航下方，月流、DayPanel、FAB 与 Snackbar 通过 `LocalBottomDockClearance` 避开导航高度，内容仍可从导航胶囊下方滚过。
- DayPanel 的日期标题、农历与紧凑“今天”胶囊保持原有信息顺序；条目使用与日记阅读共用的 16dp 圆角、12dp 内边距纸卡（首页 `surfaceContainerLow`，3.3.3 起普通对比度无静息描边、改用 `quietCard`/表面填充 + 1dp 轻环境阴影；高对比 1.5dp 强描边）。地点卡等其他内容卡同样去普通描边，保留填充与高对比强描边。开始时间显示为 24dp 中性时间胶囊（`surfaceContainerHigh`、`onSurfaceVariant`、既有 `schedule` 图标）；关闭自动记录时间时不渲染。正文、引用、待办、图片与地点仍复用现有渲染组件，内容几何与点击动作不变。
- 横向且窗口宽度足够时显示日历与当日内容分栏；详情区支持片段、图片与地点卡预览。首页不加整页 Hero、PageSun 或日历背景渐变。
- **年视图与悬浮底栏（issue #39，3.3.3 修复）**：年历使用 `CalendarLayout.yearAreaHeight(bandH, dockClearance)` 作为底栏上方的有效高度；`YearLayer` / `YearCanvas` 的 `yearHeight`、`yearCardRect`、`yearMiniGrid`、`YearMonthMorph.targetGrid`、缩放锚点与 `PagerViewport` 的年页高度/拖动比例全部共用这一来源，月/周仍保持原位高度并通过滚动末端让位。标准手机、320dp、2× 与非分栏小窗口下 12 张迷你月都完整停在底栏上方；极矮窗口（有效高度低于可读下限 `414dp`）会保持完整可读卡片高度并由年视图自身垂直滚动，不再压缩到不可点；分栏横屏继续按既有规则不提供年态。`LocalBottomDockClearance = 0` 的独立预览保持原几何；morph 时长仍是 600ms / 原曲线，只重算目标矩形、锚点与滚动/分页位移。
- **农历换算（issue #40，3.3.4 修复）**：`Lunar.TableCalendarProvider` 使用 App 内置的 1900–2100 农历历表（闰月、大小月与春节边界），不再以设备 ICU 为权威来源；表值与香港天文台 1901–2100 公历/农历对照表逐日核对。月/年历日格、DayPanel 农历全称与日记 DayCover 都走同一换算；范围内结果只由公历日期决定，跨时区不会取到旧文案，也不受平台 ICU 版本影响。`Lunar.dayLabelCached` 仍按公历日期缓存；1900–2100 之外先回退平台 ICU，回退失败时取最近边界日期保证不崩溃，精度不在保证范围内。月/年格子的农历排版高度只影响是否绘制，不参与日期换算。
- 日历为 Canvas 绘制；开启无障碍服务时提供日期语义节点与操作。
- 所有可点击控件（含底部导航与日格外的按钮）按下时不绘制 ripple / 状态层，也不增加阴影；悬浮按钮的静态阴影不变。

`HomeViewMode`、月/周/年状态机、切换触发与取消、预测性返回、`HomeMotion` / 600ms morph 的时长与曲线、月/周 `CalendarLayout` 格位与几何、月流滚动物理、分栏阈值和日历 Canvas 的月/周几何均未改变；3.3.3 只让年视图几何改用底栏上方的有效高度，并按需启用矮窗口滚动回退。行为调整时核对选中日期加载竞态、窗口变化后的状态保持、日期语义和日历分页边界。
