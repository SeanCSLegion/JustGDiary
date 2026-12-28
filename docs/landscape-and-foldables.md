# 横屏与可变窗口

主导航始终使用 Expressive 悬浮底部导航（`ExpressiveNavigationBar`：四个固定入口的悬浮胶囊，选中项为 `primaryContainer` 胶囊，指示器按选中项滑动）。3.3.1 起保留原先接近满宽的按钮位置，并作为根页面覆盖层浮在内容之上，不再放进 `Scaffold.bottomBar` 占位；页面视口可延伸到导航下方，只在滚动末端与 FAB / Snackbar 等固定底部控件处按 `LocalBottomDockClearance` 避让。布局根据当前窗口宽、高和安全区计算，不以“平板”或设备型号分支；导航自身消费 `navigationBars` 安全区，左右各留 12dp 悬浮边距。

- 首页仅在横向且主栏、详情栏都满足最小宽度时左右分栏；宽竖屏继续使用日历主流程。
- 首页年视图（3.3.3，issue #39）使用 `bandH - LocalBottomDockClearance` 作为底栏上方的有效高度，12 张迷你月、morph 目标与缩放锚点同源；320dp、2× 与非分栏小窗口都停在底栏上方。极矮的非分栏窗口（有效高度低于 414dp 可读下限）保留可读卡片高度并由年视图自身垂直滚动；进入分栏的横屏仍按既有规则不提供年态。月/周视图保持原视口高度与滚动末端让位，`LocalBottomDockClearance = 0` 的预览几何不变。
- 搜索在满足同一窗口几何条件时将 320dp 仅筛选栏放左侧、结果放右侧（搜索框在顶部渐变 bar）；窄窗口为单列。
- 足迹使用居中的固定四列 bento（半宽卡在 320dp / 大字号时改单列），不再可自定义；阅读与设置保持单列内容。设置页卡片内容列上限 720dp 居中，Hero 背景可全宽；底部导航是覆盖层，不占整行，内容可经过其下方，列表末端另留导航 clearance。
- 窗口变化时保留选中日期、搜索条件、编辑内容和滚动状态。

顶部安全区的分配也属于窗口几何：首页继续由根 `Scaffold` 统一避让状态栏；设置、搜索、足迹因为顶部有全宽 Hero / 渐变顶栏，已通过 `AppTab.drawsBehindStatusBar` opt-in，只去掉根顶部 inset，背景绘制到状态栏下，内容自行消费 `WindowInsets.safeDrawing` 的顶部 inset。日记是覆盖标签页的全屏路由，不经过 `AppTab`：3.3.2 起外层只消费左右 / 底部安全区，顶栏、页内搜索浮条与阅读 / 编辑初始内容各自叠加顶部 inset，视口与滚动内容可从屏幕顶部 / 状态栏下经过。标签页左右/底部安全区 inset 仍由根 Scaffold 下发；底部悬浮导航覆盖在页面底部，由 `LocalBottomDockClearance` 单独提供内容避让高度。未来页面若要顶部出血，必须显式 opt-in 并自己处理安全区，不能直接给整页加状态栏 padding 或负 padding。

布局判断见 `ui/adaptive/AdaptiveLayout.kt`，页面实现见 `ui/home/`、`ui/search/`、`ui/footprint/`，主导航见 `ui/root/ExpressiveNavigationBar.kt`。新增窗口行为时应在对应页面指南描述状态保持与窄窗口回退。
