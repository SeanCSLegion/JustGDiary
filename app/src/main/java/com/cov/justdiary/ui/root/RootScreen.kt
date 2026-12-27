package com.cov.justdiary.ui.root

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.material3.Scaffold
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.fadeIn as visibilityFadeIn
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import com.cov.justdiary.ui.adaptive.AdaptiveLayoutHost
import com.cov.justdiary.ui.adaptive.rememberAdaptiveLayout
import com.cov.justdiary.ui.adaptive.LocalAdaptiveLayout
import com.cov.justdiary.JustDiaryApplication
import com.cov.justdiary.app.AppContainer
import com.cov.justdiary.app.LaunchIntent
import com.cov.justdiary.data.LunarVisibility
import com.cov.justdiary.model.DateUtil
import com.cov.justdiary.service.DateFormats
import com.cov.justdiary.ui.diary.DiaryPageScreen
import com.cov.justdiary.ui.footprint.FootprintScreen
import com.cov.justdiary.ui.footprint.FootprintViewModel
import com.cov.justdiary.ui.home.HomeViewModel
import com.cov.justdiary.ui.home.HomeScreen
import com.cov.justdiary.ui.search.SearchScreen
import com.cov.justdiary.ui.search.SearchViewModel
import com.cov.justdiary.ui.settings.SettingsScreen
import com.cov.justdiary.ui.theme.JustDiaryEasing
import com.cov.justdiary.ui.theme.JustDiaryMotion
import com.cov.justdiary.ui.theme.rememberReduceMotion

/**
 * 根界面：主导航宿主。几何只在此读取一次并经 LocalAdaptiveLayout 下发；
 * 主导航使用 Expressive 悬浮胶囊（见 [ExpressiveNavigationBar]），横屏页面按窗口几何自适应。
 */
@Composable
fun RootScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val container = remember(context) {
        (context.applicationContext as JustDiaryApplication).container
    }
    var selectedName by rememberSaveable { mutableStateOf(AppTab.Home.name) }
    val selected = AppTab.entries.firstOrNull { it.name == selectedName } ?: AppTab.Home

    // 设置版本号：设置页改完（含"新一天的开始时间"）后，**已经活着**的页面要跟着刷新。
    // 日记页也要（`DiaryPageViewModel.refreshSettings` 原先没有任何调用点）：
    // 回前台时重新计算本地自然日，避免跨午夜后页面仍显示旧日期。
    val settingsVersion by container.settings.version.collectAsState()
    val reduceMotion = rememberReduceMotion()

    // 全屏的日记页（阅读/编辑）在标签页之上：对应 iOS 的 `.fullScreenCover`。
    //
    // P1 导航修正（2026-11-12）：iOS 首页的「写日记 / 继续写日记」虽然函数名叫
    // `openEditor`，实际接的是 `appState.openDiary(dayKey:)` —— 先进入**阅读态**，
    // 再由阅读态顶栏的铅笔 / 空态按钮进编辑。Android 之前直接 `startInWrite=true`，
    // 与 iOS 不一致；现在统一走 `openDayKey`，不再有“直接进编辑”的入口。
    var openDayKey by rememberSaveable { mutableStateOf<String?>(null) }
    // C6.6：quick-write 的 one-shot。非空时，DiaryPageScreen 以 startInWrite=true 打开这个
    // dayKey；被本次 open 消费（或关闭日记页、走任何普通入口）后就清除。这样下一次普通
    // onOpenDay（日期/日记卡/搜索/底部 CTA/深链）仍进阅读模式。
    var quickWriteDayKey by rememberSaveable { mutableStateOf<String?>(null) }
    var lastOpenDayKey by rememberSaveable { mutableStateOf<String?>(null) }
    SideEffect { openDayKey?.let { lastOpenDayKey = it } }
    fun openDayForReading(key: String) {
        quickWriteDayKey = null
        openDayKey = key
    }
    fun openDayForQuickWrite(key: String) {
        quickWriteDayKey = key
        openDayKey = key
    }
    // 日记数据变过之后，让各个页面自己刷一次（对应 iOS 的 `.diaryVersionChanged`）
    var dataVersion by rememberSaveable { mutableIntStateOf(0) }
    var refreshAfterDiaryExit by remember { mutableStateOf(false) }
    val diaryVisibility = remember { MutableTransitionState(false) }
    LaunchedEffect(openDayKey) {
        diaryVisibility.targetState = openDayKey != null
    }
    LaunchedEffect(diaryVisibility.currentState, diaryVisibility.targetState, diaryVisibility.isIdle, refreshAfterDiaryExit) {
        if (diaryVisibility.isIdle && !diaryVisibility.currentState && !diaryVisibility.targetState && refreshAfterDiaryExit) {
            dataVersion++
            refreshAfterDiaryExit = false
        }
    }

    // 深链：justdiary://editor?dayKey=… → 打开这一天的日记页
    val launchDayKey by LaunchIntent.dayKey.collectAsState()
    LaunchedEffect(launchDayKey) {
        val key = launchDayKey ?: return@LaunchedEffect
        openDayForReading(key)
        LaunchIntent.clear()
    }

    // 通知 / 快捷方式「写今天」：不带 dayKey，按当前 dayStartHour 现算（跨午夜也正确）。
    val openTodayRequest by LaunchIntent.openToday.collectAsState()
    LaunchedEffect(openTodayRequest) {
        if (openTodayRequest <= 0) return@LaunchedEffect
        val settings = container.settings.load()
        openDayForReading(DateUtil.dayKeyForUtc(System.currentTimeMillis(), settings.dayStartHour))
        LaunchIntent.clearOpenToday()
    }

    // 快捷方式「搜索日记」：切到搜索标签（不打开日记页）。
    val searchRequest by LaunchIntent.search.collectAsState()
    LaunchedEffect(searchRequest) {
        if (searchRequest <= 0) return@LaunchedEffect
        openDayKey = null
        quickWriteDayKey = null
        selectedName = AppTab.Search.name
        LaunchIntent.clearSearch()
    }

    val settingsRequest by LaunchIntent.settings.collectAsState()
    LaunchedEffect(settingsRequest) {
        if (settingsRequest <= 0) return@LaunchedEffect
        openDayKey = null
        quickWriteDayKey = null
        selectedName = AppTab.Settings.name
        LaunchIntent.clearSettings()
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val adaptive = rememberAdaptiveLayout(maxWidth.value, maxHeight.value)
        val layoutDirection = LocalLayoutDirection.current
        androidx.compose.foundation.layout.Box(Modifier.fillMaxSize()) {
        Scaffold(
            bottomBar = {
                ExpressiveNavigationBar(
                    selected = selected,
                    onSelect = { selectedName = it.name },
                )
            },
        ) { innerPadding ->
            CompositionLocalProvider(LocalAdaptiveLayout provides adaptive) {
                AnimatedContent(
                    targetState = selected,
                    transitionSpec = {
                        if (reduceMotion) {
                            (fadeIn(snap()) togetherWith fadeOut(snap())).using(null)
                        } else {
                            fadeIn(tween(180, easing = JustDiaryEasing.Standard)) togetherWith
                                fadeOut(tween(JustDiaryMotion.FastMs, easing = JustDiaryEasing.Standard))
                        }
                    },
                    label = "tab-content-transition",
                ) { tab ->
                    // 默认页面的内容由 Scaffold 统一避开状态栏；Hero/渐变背景页可以
                    // opt-in，只保留左右与底部的根 padding，把安全区处理下放给页面自己。
                    TabContent(
                        tab = tab,
                        container = container,
                        dataVersion = dataVersion,
                        settingsVersion = settingsVersion,
                        onOpenDay = { openDayForReading(it) },
                        onQuickWrite = { openDayForQuickWrite(it) },
                        quickWriteFabEnabled = openDayKey == null,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(
                                tabContentPadding(
                                    tab = tab,
                                    innerPadding = innerPadding,
                                    layoutDirection = layoutDirection,
                                ),
                            ),
                    )
                }
            }
        }
        // 将日记页作为覆盖路由保留在主页面之上。首页持续处于组合树内，
        // 普通返回与预测性返回都能露出真实日历，AnimatedVisibility 负责完整进退场。
        AnimatedVisibility(
            visibleState = diaryVisibility,
            enter = if (reduceMotion) visibilityFadeIn(snap()) else {
                slideInHorizontally(tween(260, easing = JustDiaryEasing.Standard)) { it } +
                    visibilityFadeIn(tween(JustDiaryMotion.DefaultMs, easing = JustDiaryEasing.Standard))
            },
            // Keep the diary fully opaque while it leaves. Fading it exposes the live
            // calendar underneath before the two pages have separated, producing ghosted text.
            exit = if (reduceMotion) slideOutHorizontally(snap()) { it } else {
                slideOutHorizontally(tween(240, easing = JustDiaryEasing.Standard)) { it }
            },
        ) {
            val dayKey = openDayKey ?: lastOpenDayKey ?: return@AnimatedVisibility
            AdaptiveLayoutHost(modifier = Modifier.fillMaxSize()) {
                DiaryPageScreen(
                    dayKey = dayKey,
                    // one-shot：只有 quick-write 本次打开的 dayKey 会以写模式进入；
                    // DiaryPageScreen 消费后回调清除，之后同一天的普通打开仍是阅读。
                    startInWrite = quickWriteDayKey == dayKey,
                    onStartInWriteConsumed = {
                        if (quickWriteDayKey == dayKey) quickWriteDayKey = null
                    },
                    onClose = {
                        openDayKey = null
                        quickWriteDayKey = null
                        diaryVisibility.targetState = false
                    },
                    onDataChanged = { refreshAfterDiaryExit = true },
                    settingsVersion = settingsVersion,
                )
            }
        }
        }
    }
}

/**
 * 根 Scaffold 下发给标签页的 padding。
 *
 * [AppTab.drawsBehindStatusBar] 为 true 的页面去掉顶部 inset（不改变左右/底部），
 * 由该页面在自己的全宽背景内消费安全区。把这段逻辑集中在这里，避免各页面用
 * 负 padding 或再次 `statusBarsPadding` 互相抵消。
 */
internal fun tabContentPadding(
    tab: AppTab,
    innerPadding: PaddingValues,
    layoutDirection: LayoutDirection,
): PaddingValues = if (!tab.drawsBehindStatusBar) {
    innerPadding
} else {
    PaddingValues(
        start = innerPadding.calculateStartPadding(layoutDirection),
        top = 0.dp,
        end = innerPadding.calculateEndPadding(layoutDirection),
        bottom = innerPadding.calculateBottomPadding(),
    )
}

/**
 * 四个标签页的内容。
 *
 * 每个页面的 ViewModel 在**该标签第一次被打开时**创建（Compose 的 `viewModel` 语义），
 * 之后一直存活；`dataVersion` 变化时各页面自己重新读库，因此"在日记页里改完数据、
 * 回到列表"看到的一定是新数据（对应 iOS 的 `.diaryVersionChanged` 通知）。
 */
@Composable
private fun TabContent(
    tab: AppTab,
    container: AppContainer,
    dataVersion: Int,
    /** 设置版本号（设置页保存一次 +1）：各页面据此刷新自己那份"已经读进来的"设置。 */
    settingsVersion: Int,
    onOpenDay: (String) -> Unit,
    /** C6.6：首页 QuickWriteFab 的直接编辑入口（one-shot startInWrite）。 */
    onQuickWrite: (String) -> Unit,
    /** C6.6：日记页覆盖首页时不在语义树里重复暴露首页 FAB。 */
    quickWriteFabEnabled: Boolean,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val formats = remember {
        DateFormats.forContext(context, container.settings.load().appLanguage)
    }

    when (tab) {
        AppTab.Home -> {
            val viewModel: HomeViewModel = viewModel(factory = HomeViewModel.factory(container))
            val state by viewModel.state.collectAsState()
            LaunchedEffect(dataVersion) { viewModel.refresh() }
            // 设置变化（auto_time / 周起始 / 换日时刻…）后刷新这个**已经活着**的标签页
            LaunchedEffect(settingsVersion) { viewModel.refreshSettings() }
            HomeScreen(
                modifier = modifier,
                today = state.today,
                flags = state.flags,
                weekStart = state.weekStart,
                dateFormats = formats,
                dayBlocks = state.dayBlocks,
                showTime = state.autoTime,
                // 农历只在中文环境显示（英文界面下「廿六 / 丙午年」读不懂，
                // 还会把日格挤成两行）。判据是**解析后**的语言，不是 "system" 字面量。
                showLunar = LunarVisibility.showsLunar(
                    appLanguage = container.settings.load().appLanguage,
                    systemLanguage = java.util.Locale.getDefault().language,
                ),
                onYearChange = viewModel::setVisibleYear,
                onSelectDay = viewModel::select,
                onOpenDay = { onOpenDay(DateUtil.dayKeyOf(it)) },
                // iOS 的首页「写日记」也走 openDiary：先阅读，再在阅读态里进编辑。
                onWrite = { onOpenDay(DateUtil.dayKeyOf(it)) },
                // C6.6：QuickWriteFab 是新的直接编辑入口，走 one-shot startInWrite；
                // 不改变上面的普通 onOpenDay / 现有底部 CTA 的阅读路线。
                onQuickWrite = { onQuickWrite(DateUtil.dayKeyOf(it)) },
                // 日记页覆盖期间不在语义树里重复暴露首页 FAB（编辑/阅读都由日记页自己的 FAB 负责）。
                quickWriteFabEnabled = quickWriteFabEnabled,
                // 首页当日面板是缩略图槽位，异步解码到 480px，绝不能占主线程。
                imageLoader = { src ->
                    container.mediaStore.imageAsync(src, com.cov.justdiary.service.MediaStore.THUMBNAIL_MAX_PIXEL)
                        ?.asImageBitmap()
                },
                // 只有设置变化才回「今天 + 月态」；日记数据变化只 refresh，保留周/月/年态（Issue #15）
                settingsVersion = settingsVersion,
            )
        }

        AppTab.Footprint -> {
            val viewModel: FootprintViewModel =
                viewModel(factory = FootprintViewModel.factory(container))
            val state by viewModel.state.collectAsState()
            LaunchedEffect(dataVersion, settingsVersion) { viewModel.reload() }
            FootprintScreen(
                stats = state.stats,
                layout = state.layout,
                rebuilding = state.rebuilding,
                customizing = state.customizing,
                resetPrompt = state.resetPrompt,
                appLanguage = container.settings.load().appLanguage,
                weekStart = container.settings.load().weekStart,
                onCustomize = viewModel::setCustomizing,
                onToggleCard = viewModel::toggleCard,
                onSetCardSize = viewModel::setCardSize,
                onMoveCardTo = viewModel::moveCardTo,
                onResetLayout = viewModel::resetLayout,
                onRequestReset = viewModel::requestReset,
                onDismissReset = viewModel::dismissReset,
                modifier = modifier,
            )
        }

        AppTab.Search -> {
            val viewModel: SearchViewModel = viewModel(factory = SearchViewModel.factory(container))
            val state by viewModel.state.collectAsState()
            // 日记数据变过之后重查（与其它的标签页一致）。原来是唯一漏掉这条的页面，
            // 于是在日记页改完内容回到搜索页，结果还是旧的。
            LaunchedEffect(dataVersion) { viewModel.refresh() }
            LaunchedEffect(settingsVersion) { viewModel.refresh() }
            SearchScreen(
                state = state.ui,
                filterItems = state.filterItems,
                modifier = modifier,
                onKeywordChange = viewModel::onKeywordChange,
                onCommitKeyword = viewModel::commitKeyword,
                history = state.history,
                onSelectHistory = viewModel::selectHistory,
                onClearHistory = viewModel::clearHistory,
                onRemoveKeyword = viewModel::removeKeyword,
                onClearAll = viewModel::clearAll,
                onTimeKindChange = viewModel::setTimeKind,
                onApplyCustomRange = viewModel::applyCustomRange,
                onLoadMore = viewModel::loadMore,
                onRetry = viewModel::retry,
                onOpenDiary = onOpenDay,
                appLanguage = container.settings.load().appLanguage,
            )
        }

        AppTab.Settings -> SettingsScreen(modifier = modifier)
    }
}
