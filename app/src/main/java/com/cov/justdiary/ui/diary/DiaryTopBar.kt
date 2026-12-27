package com.cov.justdiary.ui.diary

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import com.cov.justdiary.R
import com.cov.justdiary.data.DiaryTopBarState
import com.cov.justdiary.ui.components.AppIcons
import com.cov.justdiary.ui.theme.JustDiaryElevation
import com.cov.justdiary.ui.theme.JustDiaryExpressiveType
import com.cov.justdiary.ui.theme.LocalIncreasedContrast
import com.cov.justdiary.ui.theme.LocalJustDiaryColors
import com.cov.justdiary.ui.theme.LocalJustDiaryExpressiveColors

/** 阅读态顶栏写作胶囊的定位标签；仅用于测试，不进入无障碍朗读。 */
internal const val DiaryWriteTopBarTestTag = "diary_write_top_bar"

/**
 * 日记页顶栏（Material 3 `TopAppBar`，64dp）。
 *
 * | 形态 | 左侧 | 右侧 |
 * | --- | --- | --- |
 * | 阅读 | `←` 返回 | `search` · `share` · 写日记（仅当天） |
 * | 多选 | `close` 退出多选 | 标题「已选择 N 项」+ `delete`（空选禁用） |
 * | 编辑 | `←` 返回 | `image` · `add_location` · 保存 |
 *
 * 视觉为圆形 tonal 按钮（48dp 触控），阅读写作是 `primaryContainer` 胶囊；编辑器保存
 * 使用 `primary` 实心圆。形态判断仍由纯函数 [DiaryTopBarState.of] 给出，这里只渲染。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DiaryTopBar(
    state: DiaryTopBarState,
    onBack: () -> Unit,
    onToggleSearch: () -> Unit,
    onWrite: () -> Unit,
    onShare: () -> Unit,
    onExitSelect: () -> Unit,
    onDeleteSelected: () -> Unit,
    modifier: Modifier = Modifier,
    /** 编辑态：插入图片 / 插入地点 / 保存。 */
    onInsertImage: () -> Unit = {},
    onInsertLocation: () -> Unit = {},
    /** 正在获取位置：按钮显示 18dp 进度并禁用重复点击。 */
    insertingLocation: Boolean = false,
    onSave: () -> Unit = {},
    /** 点顶栏空白处（标题区）：收键盘（规范 §2.2）。 */
    onTapBlank: () -> Unit = {},
) {
    val page = LocalJustDiaryExpressiveColors.current.page
    TopAppBar(
        // 点顶栏**空白处**收键盘：手势挂在整条栏上，图标按钮自己会消费点击。
        modifier = modifier.pointerInput(onTapBlank) {
            detectTapGestures { onTapBlank() }
        },
        // 外层已经做过一次系统栏避让（`DiaryPageScreen` 的 `safeDrawing`）。
        windowInsets = WindowInsets(0, 0, 0, 0),
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = page,
            titleContentColor = MaterialTheme.colorScheme.onSurface,
        ),
        navigationIcon = {
            // M3 TopAppBar 自带 4dp 横向内边距；这里再补 12dp，按钮视觉距屏幕边 16dp。
            Box(modifier = Modifier.padding(start = 12.dp)) {
                when (state.mode) {
                    DiaryTopBarState.Mode.Select -> DiaryTopBarIconButton(
                        icon = Icons.Filled.Close,
                        contentDescription = EXIT_SELECT_LABEL,
                        onClick = onExitSelect,
                    )

                    else -> DiaryTopBarIconButton(
                        icon = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = BACK_LABEL,
                        onClick = onBack,
                    )
                }
            }
        },
        title = {
            if (state.mode == DiaryTopBarState.Mode.Select) {
                Text(
                    text = stringResource(R.string.read_select_count, state.selectedCount),
                    style = MaterialTheme.typography.titleMedium,
                )
            }
        },
        actions = {
            Box(modifier = Modifier.padding(end = 12.dp)) {
                when (state.mode) {
                    DiaryTopBarState.Mode.Read -> ReadActions(
                        searchActive = state.searchActive,
                        showWrite = state.showWrite,
                        onToggleSearch = onToggleSearch,
                        onWrite = onWrite,
                        onShare = onShare,
                    )

                    DiaryTopBarState.Mode.Select -> Row(
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        DiaryTopBarIconButton(
                            icon = Icons.Filled.Delete,
                            contentDescription = DELETE_SELECTED_LABEL,
                            onClick = onDeleteSelected,
                            enabled = state.canDeleteSelected,
                            tone = DiaryTopBarTone.Destructive,
                        )
                    }

                    DiaryTopBarState.Mode.Edit -> EditActions(
                        onInsertImage = onInsertImage,
                        onInsertLocation = onInsertLocation,
                        insertingLocation = insertingLocation,
                        onSave = onSave,
                    )
                }
            }
        },
    )
}

@Composable
private fun ReadActions(
    searchActive: Boolean,
    showWrite: Boolean,
    onToggleSearch: () -> Unit,
    onWrite: () -> Unit,
    onShare: () -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp),
    ) {
        DiaryTopBarIconButton(
            icon = Icons.Filled.Search,
            contentDescription = SEARCH_LABEL,
            onClick = onToggleSearch,
            tone = if (searchActive) DiaryTopBarTone.Active else DiaryTopBarTone.Neutral,
            modifier = Modifier.semantics { selected = searchActive },
        )
        DiaryTopBarIconButton(
            icon = Icons.Filled.Share,
            contentDescription = SHARE_LABEL,
            onClick = onShare,
        )
        // 阅读的写作入口保持在最右；只有当天才出现。
        if (showWrite) DiaryWriteAction(onClick = onWrite)
    }
}

@Composable
private fun EditActions(
    onInsertImage: () -> Unit,
    onInsertLocation: () -> Unit,
    insertingLocation: Boolean,
    onSave: () -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp),
    ) {
        DiaryTopBarIconButton(
            icon = AppIcons.Image,
            contentDescription = INSERT_IMAGE_LABEL,
            onClick = onInsertImage,
        )
        DiaryTopBarIconButton(
            icon = AppIcons.AddLocation,
            contentDescription = INSERT_LOCATION_LABEL,
            onClick = onInsertLocation,
            enabled = !insertingLocation,
            showProgress = insertingLocation,
        )
        // 定位期间还没有可落库的正式内容；保存必须等临时卡成功/失败收尾。
        DiaryTopBarIconButton(
            icon = Icons.Filled.Check,
            contentDescription = SAVE_LABEL,
            onClick = onSave,
            enabled = !insertingLocation,
            tone = DiaryTopBarTone.Primary,
        )
    }
}

private enum class DiaryTopBarTone { Neutral, Active, Primary, Destructive }

@Composable
private fun DiaryTopBarIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    tone: DiaryTopBarTone = DiaryTopBarTone.Neutral,
    showProgress: Boolean = false,
) {
    val colors = MaterialTheme.colorScheme
    val justDiaryColors = LocalJustDiaryColors.current
    val increasedContrast = LocalIncreasedContrast.current
    val disabledContent = colors.onSurface.copy(alpha = 0.38f)
    val container = when (tone) {
        DiaryTopBarTone.Neutral, DiaryTopBarTone.Active -> when {
            !enabled -> colors.surfaceContainerHigh
            tone == DiaryTopBarTone.Active -> colors.primaryContainer
            else -> colors.surfaceContainerHigh
        }

        DiaryTopBarTone.Primary -> if (enabled) colors.primary else colors.surfaceContainerHigh
        DiaryTopBarTone.Destructive -> if (enabled) colors.errorContainer else colors.surfaceContainerHigh
    }
    val content = when (tone) {
        DiaryTopBarTone.Neutral -> if (enabled) colors.onSurface else disabledContent
        DiaryTopBarTone.Active -> if (enabled) colors.onPrimaryContainer else disabledContent
        DiaryTopBarTone.Primary -> if (enabled) colors.onPrimary else disabledContent
        DiaryTopBarTone.Destructive -> if (enabled) colors.onErrorContainer else disabledContent
    }
    val border = if (tone == DiaryTopBarTone.Primary) {
        null
    } else if (increasedContrast) {
        BorderStroke(JustDiaryElevation.borderWidthStrong, justDiaryColors.contentBorderStrong)
    } else {
        BorderStroke(JustDiaryElevation.borderWidth, justDiaryColors.contentBorder)
    }
    Surface(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.size(48.dp),
        shape = CircleShape,
        color = container,
        contentColor = content,
        border = border,
    ) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            if (showProgress) {
                CircularProgressIndicator(
                    modifier = Modifier
                        .size(18.dp)
                        .semantics { this.contentDescription = contentDescription },
                    strokeWidth = 2.dp,
                    color = content,
                )
            } else {
                Icon(
                    imageVector = icon,
                    contentDescription = contentDescription,
                    modifier = Modifier.size(24.dp),
                    tint = content,
                )
            }
        }
    }
}

@Composable
private fun DiaryWriteAction(onClick: () -> Unit) {
    val label = stringResource(R.string.index_write)
    val density = LocalDensity.current
    val fontScale = density.fontScale
    val textStyle = JustDiaryExpressiveType.actionTitle()
    val textMeasurer = rememberTextMeasurer()
    val labelWidth = remember(label, textStyle, textMeasurer, density) {
        with(density) { textMeasurer.measure(label, textStyle, maxLines = 1).size.width.toDp() }
    }
    // 14 + 19 + 6 + label + 17：与容器内边距、图标、间距一一对应；放不下就退为
    // 48dp 图标按钮，不裁掉标签，也保留“写日记”的 contentDescription。
    val fullWidth = 14.dp + 19.dp + 6.dp + labelWidth + 17.dp
    val colors = MaterialTheme.colorScheme
    val justDiaryColors = LocalJustDiaryColors.current
    val border = if (LocalIncreasedContrast.current) {
        BorderStroke(JustDiaryElevation.borderWidthStrong, justDiaryColors.contentBorderStrong)
    } else {
        BorderStroke(JustDiaryElevation.borderWidth, justDiaryColors.contentBorder)
    }

    BoxWithConstraints {
        val showLabel = fontScale < 1.5f &&
            (!constraints.hasBoundedWidth || maxWidth >= fullWidth)
        Surface(
            onClick = onClick,
            modifier = Modifier
                .then(if (showLabel) Modifier else Modifier.size(48.dp))
                .testTag(DiaryWriteTopBarTestTag)
                .then(
                    if (showLabel) {
                        Modifier
                    } else {
                        Modifier.semantics { contentDescription = label }
                    },
                ),
            shape = CircleShape,
            color = colors.primaryContainer,
            contentColor = colors.onPrimaryContainer,
            border = border,
        ) {
            if (showLabel) {
                Row(
                    modifier = Modifier
                        .height(48.dp)
                        .padding(start = 14.dp, end = 17.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(6.dp),
                ) {
                    WriteIcon(size = 19.dp, color = colors.onPrimaryContainer)
                    Text(
                        text = label,
                        style = textStyle,
                        color = colors.onPrimaryContainer,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            } else {
                Box(
                    modifier = Modifier.size(48.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    WriteIcon(size = 22.dp, color = colors.onPrimaryContainer)
                }
            }
        }
    }
}

@Composable
private fun WriteIcon(size: androidx.compose.ui.unit.Dp, color: Color) {
    Icon(
        imageVector = AppIcons.Edit,
        contentDescription = null,
        modifier = Modifier.size(size),
        tint = color,
    )
}

private val BACK_LABEL: String
    @Composable get() = stringResource(R.string.a11y_back)
private val SEARCH_LABEL: String
    @Composable get() = stringResource(R.string.search_title)
private val SHARE_LABEL: String
    @Composable get() = stringResource(R.string.a11y_share)
private val EXIT_SELECT_LABEL: String
    @Composable get() = stringResource(R.string.read_select_exit)
private val DELETE_SELECTED_LABEL: String
    @Composable get() = stringResource(R.string.delete)
private val INSERT_IMAGE_LABEL: String
    @Composable get() = stringResource(R.string.a11y_insert_image)
private val INSERT_LOCATION_LABEL: String
    @Composable get() = stringResource(R.string.editor_insert_location)
private val SAVE_LABEL: String
    @Composable get() = stringResource(R.string.save)
