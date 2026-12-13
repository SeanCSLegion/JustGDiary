package com.cov.justdiary.ui.footprint

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.cov.justdiary.R
import com.cov.justdiary.data.FootprintCardConfig
import com.cov.justdiary.data.FootprintCardId
import com.cov.justdiary.data.FootprintLayout
import com.cov.justdiary.data.FootprintLayoutDefaults
import com.cov.justdiary.data.WritingStats
import com.cov.justdiary.model.AppLanguage
import com.cov.justdiary.model.AppSettings
import com.cov.justdiary.service.DateFormats
import com.cov.justdiary.ui.components.AppIcons
import com.cov.justdiary.ui.components.PageHeader
import com.cov.justdiary.ui.theme.LocalReduceMotion
import com.cov.justdiary.ui.theme.Radius
import com.cov.justdiary.ui.theme.Spacing
import java.util.Locale

/** 2 个高度单位 ≈ 140dp；4 个 ≈ 292dp。 */
private val SHORT_CARD_HEIGHT = 140.dp
private val TALL_CARD_HEIGHT = 292.dp

private fun heightFor(units: Int) = if (units >= 4) TALL_CARD_HEIGHT else SHORT_CARD_HEIGHT

/**
 * 足迹页：时间维度的写作 dashboard。
 *
 * 4 列固定网格；卡片可显隐、改尺寸、上下移动，布局存本机。没有数据时卡片仍显示
 * 0 值骨架，不做整页空态。
 */
@Composable
fun FootprintScreen(
    stats: WritingStats,
    layout: FootprintLayout,
    modifier: Modifier = Modifier,
    rebuilding: Boolean = false,
    customizing: Boolean = false,
    resetPrompt: Boolean = false,
    appLanguage: String = AppSettings.LANGUAGE_SYSTEM,
    weekStart: String = AppSettings.WEEK_START_MONDAY,
    onCustomize: (Boolean) -> Unit = {},
    onToggleCard: (FootprintCardId) -> Unit = {},
    onSetCardSize: (FootprintCardId, Int, Int) -> Unit = { _, _, _ -> },
    onMoveCard: (FootprintCardId, Int) -> Unit = { _, _ -> },
    onResetLayout: () -> Unit = {},
    onRequestReset: () -> Unit = {},
    onDismissReset: () -> Unit = {},
) {
    val locale = remember(appLanguage) { DateFormats.localeFor(appLanguage) }
    val reduceMotion = LocalReduceMotion.current

    Column(modifier = modifier.fillMaxSize()) {
        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
            Column(modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth()) {
                PageHeader(
                    title = stringResource(R.string.footprint_title),
                    subtitle = stringResource(R.string.footprint_subtitle),
                    trailing = {
                        IconButton(onClick = { onCustomize(true) }) {
                            Icon(
                                AppIcons.Tune,
                                contentDescription = stringResource(R.string.footprint_customize),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    },
                )
                if (rebuilding) {
                    LinearProgressIndicator(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(2.dp),
                    )
                }
                LazyVerticalGrid(
                    columns = GridCells.Fixed(4),
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = Spacing.page,
                        end = Spacing.page,
                        top = 4.dp,
                        bottom = 24.dp,
                    ),
                    verticalArrangement = Arrangement.spacedBy(Spacing.card),
                    horizontalArrangement = Arrangement.spacedBy(Spacing.card),
                ) {
                    items(
                        items = layout.visibleCards(),
                        key = { it.id },
                        span = { config -> GridItemSpan(config.width) },
                    ) { config ->
                        FootprintCardSlot(
                            config = config,
                            stats = stats,
                            locale = locale,
                            weekStart = weekStart,
                            reduceMotion = reduceMotion,
                            modifier = Modifier.animateContentSize(
                                animationSpec = tween(if (reduceMotion) 0 else 220),
                            ),
                        )
                    }
                }
            }
        }
    }

    if (customizing) {
        CustomizeSheet(
            layout = layout,
            onDismiss = { onCustomize(false) },
            onToggle = onToggleCard,
            onSetSize = onSetCardSize,
            onMove = onMoveCard,
            onRequestReset = onRequestReset,
        )
    }
    if (resetPrompt) {
        AlertDialog(
            onDismissRequest = onDismissReset,
            title = { Text(stringResource(R.string.footprint_reset_title)) },
            text = { Text(stringResource(R.string.footprint_reset_msg)) },
            confirmButton = {
                TextButton(onClick = onResetLayout) {
                    Text(stringResource(R.string.footprint_reset_confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissReset) { Text(stringResource(R.string.cancel)) }
            },
        )
    }
}

@Composable
private fun FootprintCardSlot(
    config: FootprintCardConfig,
    stats: WritingStats,
    locale: Locale,
    weekStart: String,
    reduceMotion: Boolean,
    modifier: Modifier = Modifier,
) {
    var appeared by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { appeared = true }
    val progress by animateFloatAsState(
        targetValue = if (appeared || reduceMotion) 1f else 0f,
        animationSpec = tween(if (reduceMotion) 0 else 350),
        label = "footprint-card-${config.id.name}",
    )
    val summary = footprintCardSummary(config, stats, locale, weekStart)
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .height(heightFor(config.height))
            .clearAndSetSemantics { contentDescription = summary },
        shape = RoundedCornerShape(Radius.card),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = footprintCardTitle(config.id),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                FootprintCardBody(config, stats, weekStart, locale, progress)
            }
        }
    }
}

// ---------------------------------------------------------------------------- 自定义面板

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CustomizeSheet(
    layout: FootprintLayout,
    onDismiss: () -> Unit,
    onToggle: (FootprintCardId) -> Unit,
    onSetSize: (FootprintCardId, Int, Int) -> Unit,
    onMove: (FootprintCardId, Int) -> Unit,
    onRequestReset: () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.footprint_customize_title),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f),
                )
                TextButton(onClick = onRequestReset) {
                    Text(stringResource(R.string.footprint_reset))
                }
            }
            layout.cards.forEachIndexed { index, config ->
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = footprintCardTitle(config.id),
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.weight(1f),
                    )
                    val title = footprintCardTitle(config.id)
                    val showLabel = stringResource(R.string.footprint_show_card, title)
                    Switch(
                        checked = config.visible,
                        onCheckedChange = { onToggle(config.id) },
                        modifier = Modifier.semantics { contentDescription = showLabel },
                    )
                    SizeMenu(
                        config = config,
                        onSetSize = { width, height -> onSetSize(config.id, width, height) },
                    )
                    IconButton(
                        onClick = { onMove(config.id, -1) },
                        enabled = index > 0,
                    ) {
                        Icon(
                            Icons.Filled.KeyboardArrowUp,
                            contentDescription = stringResource(R.string.footprint_move_up),
                        )
                    }
                    IconButton(
                        onClick = { onMove(config.id, 1) },
                        enabled = index < layout.cards.lastIndex,
                    ) {
                        Icon(
                            Icons.Filled.KeyboardArrowDown,
                            contentDescription = stringResource(R.string.footprint_move_down),
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
private fun SizeMenu(config: FootprintCardConfig, onSetSize: (Int, Int) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    val title = footprintCardTitle(config.id)
    val sizeLabel = stringResource(R.string.footprint_size, config.width, config.height)
    Box {
        TextButton(
            onClick = { expanded = true },
            modifier = Modifier.semantics { contentDescription = "$title, $sizeLabel" },
        ) {
            Text(stringResource(R.string.footprint_size_value, config.width, config.height))
            Icon(
                Icons.Filled.KeyboardArrowDown,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
            )
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            FootprintLayoutDefaults.allowedSizes(config.id).forEach { (width, height) ->
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.footprint_size_value, width, height)) },
                    onClick = {
                        expanded = false
                        onSetSize(width, height)
                    },
                )
            }
        }
    }
}
