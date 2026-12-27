package com.cov.justdiary.ui.components

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarData
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.cov.justdiary.R
import com.cov.justdiary.ui.theme.JustDiaryElevation
import com.cov.justdiary.ui.theme.LocalIncreasedContrast

/**
 * 三处 Snackbar 共用的宿主外壳；位置、insets 与避让仍由调用点 modifier 决定。
 *
 * 通过自定义槽位保留 M3 的默认 Snackbar，只补两件事：大字号时动作换到正文下方，
 * 以及高对比下的强描边。
 */
@Composable
fun AppSnackbarHost(
    hostState: SnackbarHostState,
    modifier: Modifier = Modifier,
) {
    SnackbarHost(hostState = hostState, modifier = modifier) { data ->
        AppSnackbar(data)
    }
}

/**
 * 大字号下动作与关闭按钮放到正文下一行。
 *
 * M3 的单行布局从容器宽里先扣掉动作和关闭按钮；2.0× 时两者几乎占满一行，
 * 正文被压成 0 宽并和关闭图标重叠。换行后正文拥有整行，动作仍在右下方。
 */
internal fun snackbarActionOnNewLine(fontScale: Float, hasAction: Boolean): Boolean =
    hasAction && fontScale >= SNACKBAR_NEW_LINE_FONT_SCALE

internal const val SNACKBAR_NEW_LINE_FONT_SCALE = 1.5f

/** 实际绘制的 M3 Snackbar；拆出来便于静态预览用假数据覆盖同一路径。 */
@Composable
internal fun AppSnackbar(data: SnackbarData) {
    val fontScale = LocalDensity.current.fontScale
    val actionLabel = data.visuals.actionLabel
    val action = if (actionLabel != null) {
        @Composable {
            TextButton(
                onClick = data::performAction,
                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.inversePrimary),
            ) { Text(actionLabel) }
        }
    } else {
        null
    }
    val dismiss = if (data.visuals.withDismissAction) {
        @Composable {
            IconButton(onClick = data::dismiss) {
                Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.a11y_dismiss))
            }
        }
    } else {
        null
    }
    val contrastBorder = if (LocalIncreasedContrast.current) {
        Modifier.border(
            JustDiaryElevation.borderWidthStrong,
            MaterialTheme.colorScheme.onSurface,
            MaterialTheme.shapes.extraSmall,
        )
    } else {
        Modifier
    }
    Snackbar(
        // M3 的 SnackbarData 重载会自己加 12dp 外留白；这里复刻同样留白，
        // 把描边放在留白之内，才能贴着真正的 Snackbar 表面（而不是包住透明外框）。
        modifier = Modifier.padding(12.dp).then(contrastBorder),
        action = action,
        dismissAction = dismiss,
        actionOnNewLine = snackbarActionOnNewLine(fontScale, actionLabel != null),
        shape = MaterialTheme.shapes.extraSmall,
    ) {
        Text(data.visuals.message)
    }
}

/**
 * 带单一动作的 Snackbar 通道；返回用户是否真的触发了动作。
 *
 * 首页「未来日期」与编辑器定位失败的四处可执行提示共用这一入口，保证
 * `withDismissAction` / duration 语义只写一次。
 */
internal suspend fun SnackbarHostState.showActionSnackbar(
    message: String,
    actionLabel: String,
    // M3 showSnackbar 对带 action 的默认时长是 Indefinite；保持首页未来日提示的既有行为。
    duration: SnackbarDuration = SnackbarDuration.Indefinite,
    withDismissAction: Boolean = false,
): Boolean = showSnackbar(
    message = message,
    actionLabel = actionLabel,
    withDismissAction = withDismissAction,
    duration = duration,
) == SnackbarResult.ActionPerformed
