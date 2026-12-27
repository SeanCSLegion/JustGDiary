package com.cov.justdiary.ui.components

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.foundation.border
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.window.DialogProperties
import com.cov.justdiary.ui.theme.JustDiaryElevation
import com.cov.justdiary.ui.theme.LocalIncreasedContrast
import com.cov.justdiary.ui.theme.LocalJustDiaryColors

/**
 * 应用内统一的对话框外壳。
 *
 * AlertDialog 的标题/正文/按钮槽仍由各调用点决定（动作顺序和危险色语义不同），
 * 但外壳统一为 `extraLarge` 圆角 + `surfaceContainerHigh` 容器。默认值与 M3 1.5
 * AlertDialog 一致，因此迁移不改变现有视觉。
 */
@Composable
internal fun JustDiaryAlertDialog(
    onDismissRequest: () -> Unit,
    confirmButton: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    dismissButton: (@Composable () -> Unit)? = null,
    icon: (@Composable () -> Unit)? = null,
    title: (@Composable () -> Unit)? = null,
    text: (@Composable () -> Unit)? = null,
    shape: Shape = MaterialTheme.shapes.extraLarge,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
    properties: DialogProperties = DialogProperties(),
) {
    // 高对比时与其它内容容器保持同一条 1.5dp 强描边；普通对比度外观不变。
    val contrastBorder = if (LocalIncreasedContrast.current) {
        Modifier.border(
            JustDiaryElevation.borderWidthStrong,
            LocalJustDiaryColors.current.contentBorderStrong,
            shape,
        )
    } else {
        Modifier
    }
    AlertDialog(
        onDismissRequest = onDismissRequest,
        confirmButton = confirmButton,
        modifier = modifier.then(contrastBorder),
        dismissButton = dismissButton,
        icon = icon,
        title = title,
        text = text,
        shape = shape,
        containerColor = containerColor,
        properties = properties,
    )
}
