package com.cov.justdiary.ui.root

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.fadeIn as visibilityFadeIn
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import com.cov.justdiary.ui.adaptive.AdaptiveLayout
import com.cov.justdiary.ui.adaptive.AdaptiveLayoutHost
import com.cov.justdiary.ui.adaptive.rememberAdaptiveLayout
import com.cov.justdiary.ui.adaptive.LocalAdaptiveLayout
import com.cov.justdiary.JustDiaryApplication
import com.cov.justdiary.app.AppContainer
import com.cov.justdiary.app.LaunchIntent
import com.cov.justdiary.data.LunarVisibility
import com.cov.justdiary.model.DateUtil
import com.cov.justdiary.service.DateFormats
import com.cov.justdiary.service.LocationFix
import com.cov.justdiary.service.RegionBackfiller
import com.cov.justdiary.ui.diary.DiaryPageScreen
import com.cov.justdiary.ui.footprint.FootprintScreen
import com.cov.justdiary.ui.footprint.FootprintViewModel
import com.cov.justdiary.ui.home.HomeViewModel
import com.cov.justdiary.ui.home.HomeScreen
import com.cov.justdiary.ui.search.SearchScreen
import com.cov.justdiary.ui.search.SearchViewModel
import com.cov.justdiary.ui.settings.SettingsScreen
import com.cov.justdiary.ui.theme.LocalReduceMotion

/**
 * 根界面：主导航宿主。几何只在此读取一次并经 LocalAdaptiveLayout 下发；
 * 主导航固定使用 Material 3 NavigationBar，横屏页面按窗口几何自适应。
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
    // `dayStartHour` 一变，"今天"跟着变，页面里那份 `todayKey` 不能停在旧值上。
    val settingsVersion by container.settings.version.collectAsState()
    val reduceMotion = LocalReduceMotion.current

    // v3 → v4 地区修复：旧映射把区县写进 region2、region3 为空，导致分享的「城市」
    // 显示成区县。这里按原坐标重新反地理编码，并用**覆盖**语句修正 region2/3；
    // region_meta_version 置 1 后不会重复处理。
    LaunchedEffect(container) {
        val settings = container.settings.load()
        if (container.locationService.isAuthorized()) {
            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                runCatching {
                    RegionBackfiller.run(container.repository) { latitude, longitude ->
                        container.locationService.reverseGeocode(
                            LocationFix(latitude, longitude),
                            settings.appLanguage,
                        )
                    }
                }
            }
        }
    }

    // 全屏的日记页（阅读/编辑）在标签页之上：对应 iOS 的 `.fullScreenCover`。
    //
    // P1 导航修正（2026-11-12）：iOS 首页的「写日记 / 继续写日记」虽然函数名叫
    // `openEditor`，实际接的是 `appState.openDiary(dayKey:)` —— 先进入**阅读态**，
    // 再由阅读态顶栏的铅笔 / 空态按钮进编辑。Android 之前直接 `startInWrite=true`，
    // 与 iOS 不一致；现在统一走 `openDayKey`，不再有“直接进编辑”的入口。
    var openDayKey by rememberSaveable { mutableStateOf<String?>(null) }
    var lastOpenDayKey by rememberSaveable { mutableStateOf<String?>(null) }
    SideEffect { openDayKey?.let { lastOpenDayKey = it } }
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
        openDayKey = key
        LaunchIntent.clear()
    }

    // 通知 / 快捷方式「写今天」：不带 dayKey，按当前 dayStartHour 现算（跨午夜也正确）。
    val openTodayRequest by LaunchIntent.openToday.collectAsState()
    LaunchedEffect(openTodayRequest) {
        if (openTodayRequest <= 0) return@LaunchedEffect
        val settings = container.settings.load()
        openDayKey = DateUtil.dayKeyForUtc(System.currentTimeMillis(), settings.dayStartHour)
        LaunchIntent.clearOpenToday()
    }

    // 快捷方式「搜索日记」：切到搜索标签（不打开日记页）。
    val searchRequest by LaunchIntent.search.collectAsState()
    LaunchedEffect(searchRequest) {
        if (searchRequest <= 0) return@LaunchedEffect
        openDayKey = null
        selectedName = AppTab.Search.name
        LaunchIntent.clearSearch()
    }

    val settingsRequest by LaunchIntent.settings.collectAsState()
    LaunchedEffect(settingsRequest) {
        if (settingsRequest <= 0) return@LaunchedEffect
        openDayKey = null
        selectedName = AppTab.Settings.name
        LaunchIntent.clearSettings()
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val adaptive = rememberAdaptiveLayout(maxWidth.value, maxHeight.value)
        androidx.compose.foundation.layout.Box(Modifier.fillMaxSize()) {
        Scaffold(
            bottomBar = {
                NavigationBar {
                    AppTab.entries.forEach { tab ->
                        NavigationBarItem(
                            selected = tab == selected,
                            onClick = { selectedName = tab.name },
                            icon = { Icon(tab.icon, contentDescription = null) },
                            label = { Text(stringResource(tab.labelRes)) },
                        )
                    }
                }
            },
        ) { innerPadding ->
            CompositionLocalProvider(LocalAdaptiveLayout provides adaptive) {
                AnimatedContent(
                    targetState = selected,
                    transitionSpec = {
                        fadeIn(tween(180)) togetherWith fadeOut(tween(120))
                    },
                    label = "tab-content-transition",
                ) { tab ->
                    TabContent(
                        tab = tab,
                        container = container,
                        dataVersion = dataVersion,
                        settingsVersion = settingsVersion,
                        onOpenDay = { openDayKey = it },
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding),
                    )
                }
            }
        }
        // 将日记页作为覆盖路由保留在主页面之上。首页持续处于组合树内，
        // 普通返回与预测性返回都能露出真实日历，AnimatedVisibility 负责完整进退场。
        AnimatedVisibility(
            visibleState = diaryVisibility,
            enter = if (reduceMotion) visibilityFadeIn(tween(120)) else {
                slideInHorizontally(tween(260)) { it } + visibilityFadeIn(tween(220))
            },
            // Keep the diary fully opaque while it leaves. Fading it exposes the live
            // calendar underneath before the two pages have separated, producing ghosted text.
            exit = if (reduceMotion) slideOutHorizontally(tween(120)) else {
                slideOutHorizontally(tween(240)) { it }
            },
        ) {
            val dayKey = openDayKey ?: lastOpenDayKey ?: return@AnimatedVisibility
            AdaptiveLayoutHost(modifier = Modifier.fillMaxSize()) {
                DiaryPageScreen(
                    dayKey = dayKey,
                    onClose = {
                        openDayKey = null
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
 * 四个标签页的内容。
 *
 * 每个页面的 ViewModel 在**该标签第一次被打开时**创建（Compose 的 `viewModel()` 语义），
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
                // P2-1：首页当日面板是缩略图槽位，异步解码到 480px，绝不能占主线程。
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
            LaunchedEffect(dataVersion) { viewModel.reload() }
            FootprintScreen(
                state = state.viewState,
                yearFilter = state.yearFilter,
                rebuilding = state.rebuilding,
                // 并排由 AdaptiveLayout 统一判定（内容宽 ≥548.5dp 且 宽 > 高）
                landscape = LocalAdaptiveLayout.current.splitsMasterDetail,
                expanded = state.expanded,
                onYearFilterChange = viewModel::setYearFilter,
                timeKind = state.timeKind,
                customFrom = state.customFrom,
                customTo = state.customTo,
                onTimeKindChange = viewModel::setTimeKind,
                onApplyCustomRange = viewModel::applyCustomRange,
                onClearTimeFilter = viewModel::clearTimeFilter,
                onToggleExpand = viewModel::toggleExpandNode,
                onDayClick = onOpenDay,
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
                onNoLocationChange = viewModel::setNoLocation,
                onApplyCustomRange = viewModel::applyCustomRange,
                onLoadMore = viewModel::loadMore,
                onRetry = viewModel::retry,
                onOpenDiary = onOpenDay,
                locOptions = state.locOptions,
                noLocCount = state.noLocCount,
                locLoading = state.locLoading,
                locSearch = state.locSearch,
                onLocSearchChange = viewModel::setLocSearch,
                onOpenLocPicker = { viewModel.loadLocationOptions() },
                onSelectLocation = viewModel::selectLocation,
                onResetLocation = viewModel::resetLocationFilter,
                appLanguage = container.settings.load().appLanguage,
            )
        }

        AppTab.Settings -> SettingsScreen(modifier = modifier)
    }
}
