package com.cov.justdiary.ui.diary

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.cov.justdiary.R
import com.cov.justdiary.data.DiaryTopBarState
import com.cov.justdiary.ui.components.AppIcons

/**
 * 日记页顶栏（Material 3 `TopAppBar`，64dp）。
 *
 * | 形态 | 左侧 | 右侧 |
 * | --- | --- | --- |
 * | 阅读 | `←` 返回 | `search`（active 高亮）· `edit` 写日记（**仅当天**）· `share` |
 * | 多选 | `close` 退出多选 | 标题「已选择 N 项」+ `delete`（`error` 色，空选禁用） |
 *
 * 形态判断**不在这里**：由纯函数 [DiaryTopBarState.of] 给出（阅读 / 编辑 / 多选是三个维度，
 * 见该文件的类注释），这里只按结果渲染。编辑态的顶栏仍在 [EditorScreen] 内部
 * —— 它要用编辑器自己的内容状态（脏标记、保存载荷）。
 *
 * 顶栏**钉在页面顶部、不进滚动区**（iOS 早期把它挂在 `safeAreaInset` 上，
 * 键盘一弹就被滚出屏幕，返回按钮跑到 y = −51；规范 §2.2 要求钉住）。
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
    TopAppBar(
        // 点顶栏**空白处**收键盘（规范 §2.2/§3.8）：手势挂在整条栏上，
        // 图标按钮自己会消费点击，因此只有落到空白处的点才会走到这里。
        //
        // 注意不要把这个手势放进 `title` 槽：标题槽没有固定高度，
        // `fillMaxSize` 会把整条 TopAppBar 撑到父容器的最大高度（实测：图标被顶到屏幕中间、
        // 内容整块被挤出屏幕）。
        modifier = modifier.pointerInput(onTapBlank) {
            detectTapGestures { onTapBlank() }
        },
        // 外层已经做过一次系统栏避让（`DiaryPageScreen` 的 `safeDrawing`），
        // 这里再避一次会多出一条状态栏高度的空白。
        windowInsets = WindowInsets(0, 0, 0, 0),
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.background,
            titleContentColor = MaterialTheme.colorScheme.onSurface,
        ),
        navigationIcon = {
            when (state.mode) {
                DiaryTopBarState.Mode.Select -> IconButton(onClick = onExitSelect) {
                    Icon(Icons.Filled.Close, contentDescription = EXIT_SELECT_LABEL)
                }

                else -> IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = BACK_LABEL)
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
            when (state.mode) {
                DiaryTopBarState.Mode.Read -> ReadActions(
                    searchActive = state.searchActive,
                    showWrite = state.showWrite,
                    onToggleSearch = onToggleSearch,
                    onWrite = onWrite,
                    onShare = onShare,
                )

                DiaryTopBarState.Mode.Select -> IconButton(
                    onClick = onDeleteSelected,
                    enabled = state.canDeleteSelected,
                ) {
                    Icon(
                        Icons.Filled.Delete,
                        contentDescription = DELETE_SELECTED_LABEL,
                        tint = MaterialTheme.colorScheme.error,
                    )
                }

                DiaryTopBarState.Mode.Edit -> EditActions(
                    onInsertImage = onInsertImage,
                    onInsertLocation = onInsertLocation,
                    insertingLocation = insertingLocation,
                    onSave = onSave,
                )
            }
        },
    )
}

@Composable
private fun RowScope.ReadActions(
    searchActive: Boolean,
    showWrite: Boolean,
    onToggleSearch: () -> Unit,
    onWrite: () -> Unit,
    onShare: () -> Unit,
) {
    IconButton(
        onClick = onToggleSearch,
        modifier = Modifier.semantics { selected = searchActive },
    ) {
        Icon(
            Icons.Filled.Search,
            contentDescription = SEARCH_LABEL,
            tint = if (searchActive) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
        )
    }
    // 「写日记」只在当天出现：历史日期只能改、不能新增（规范 §2.2）。
    if (showWrite) {
        IconButton(onClick = onWrite) {
            Icon(
                AppIcons.Edit,
                contentDescription = WRITE_LABEL,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
    IconButton(onClick = onShare) {
        Icon(
            Icons.Filled.Share,
            contentDescription = SHARE_LABEL,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/**
 * 编辑态的右侧三动作：插入图片 · 插入地点 · 保存（保存为 `primary` 前景）。
 *
 * 「插入地点」替换了 1.x 顶栏的「放弃修改」：退出时仍可在「保留草稿 / 舍弃」里选择。
 */
@Composable
private fun RowScope.EditActions(
    onInsertImage: () -> Unit,
    onInsertLocation: () -> Unit,
    insertingLocation: Boolean,
    onSave: () -> Unit,
) {
    IconButton(onClick = onInsertImage) {
        Icon(
            AppIcons.Image,
            contentDescription = INSERT_IMAGE_LABEL,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    val locatingLabel = stringResource(R.string.editor_location_locating)
    IconButton(onClick = onInsertLocation, enabled = !insertingLocation) {
        if (insertingLocation) {
            CircularProgressIndicator(
                modifier = Modifier
                    .size(18.dp)
                    .semantics { contentDescription = locatingLabel },
                strokeWidth = 2.dp,
                color = MaterialTheme.colorScheme.primary,
            )
        } else {
            Icon(
                AppIcons.AddLocation,
                contentDescription = INSERT_LOCATION_LABEL,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
    // 定位期间还没有可落库的正式内容；保存必须等临时卡成功/失败收尾。
    IconButton(onClick = onSave, enabled = !insertingLocation) {
        Icon(
            Icons.Filled.Check,
            contentDescription = SAVE_LABEL,
            tint = if (insertingLocation) {
                MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
            } else {
                MaterialTheme.colorScheme.primary
            },
        )
    }
}

private val BACK_LABEL: String
    @Composable get() = stringResource(R.string.a11y_back)
private val SEARCH_LABEL: String
    @Composable get() = stringResource(R.string.search_title)
private val WRITE_LABEL: String
    @Composable get() = stringResource(R.string.index_write)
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
