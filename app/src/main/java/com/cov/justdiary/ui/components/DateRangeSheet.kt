package com.cov.justdiary.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.ui.Alignment
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import com.cov.justdiary.R
import com.cov.justdiary.data.DayKeyInput
import com.cov.justdiary.data.TimeRangeKind
import com.cov.justdiary.ui.theme.JustDiaryElevation
import com.cov.justdiary.ui.theme.JustDiaryExpressiveType
import com.cov.justdiary.ui.theme.LocalIncreasedContrast
import com.cov.justdiary.ui.theme.LocalJustDiaryColors
import com.cov.justdiary.ui.theme.LocalJustDiaryExpressiveColors
import com.cov.justdiary.ui.theme.Radius
import com.cov.justdiary.ui.theme.Spacing
import java.time.LocalDate

/**
 * 自定义时间范围面板（由搜索页调用）。
 *
 * 保留共享组件的回调语义：快捷范围 `onQuickPick`、确定 `onApply(from, to)`、
 * 清除 `onClear`、关闭 `onDismiss`。视觉为 Expressive 外衣：tertiary 日历 medallion、
 * 30sp 标题、副标题与统一 close；fields、快捷范围和校验语义不变。
 *
 * 起止两端**带校验**：格式不对或日期不存在时在对应输入框下报错、并禁用「确定」。
 * 不做校验的后果很隐蔽 —— 范围过滤是字符串比较，`2026-9-1` 会算出空区间，
 * 界面上只表现为"没有找到匹配的日记"（见 [DayKeyInput]）。
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun DateRangeSheet(
    initialFrom: String?,
    initialTo: String?,
    onQuickPick: (TimeRangeKind) -> Unit,
    onApply: (from: String, to: String) -> Unit,
    onClear: () -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
    )
    val today = remember { LocalDate.now() }
    val defaultFrom = remember(today) { today.withDayOfMonth(1) }
    var from by remember { mutableStateOf(initialFrom ?: defaultFrom.toString()) }
    var to by remember { mutableStateOf(initialTo ?: today.toString()) }

    // 两端只可能来自日历选择，用户已经没有"手打错"的路径了。
    // 这里仍走一遍归一化：面板可能被传入**历史脏值**（旧版本存的 `2026-9-1`），
    // 那种值一样会让字符串比较算出空区间。
    val normalized = DayKeyInput.normalizeRange(from, to)
    val largeText = LocalDensity.current.fontScale >= 1.5f
    // C3 试点与 Search 时间范围共用同一 shape 规则。这里的快捷项是 selected=false 的动作 chip，
    // 没有选中态；使用 helper 后静止/按下都仍是 small(8dp)，因此不产生视觉变化。显式回传
    // colors / horizontalArrangement 以维持原 FilterChip 默认外观。
    val chipShapes = rememberFilterChipShapes()

    val expressive = LocalJustDiaryExpressiveColors.current
    val scheme = MaterialTheme.colorScheme
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = androidx.compose.foundation.shape.RoundedCornerShape(
            topStart = Radius.extraLargeIncreased,
            topEnd = Radius.extraLargeIncreased,
        ),
        containerColor = expressive.sheet,
        contentColor = scheme.onSurface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .padding(start = 18.dp, end = 18.dp, bottom = 22.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 14.dp),
                verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(MaterialTheme.shapes.large)
                        .background(scheme.tertiaryContainer),
                    contentAlignment = androidx.compose.ui.Alignment.Center,
                ) {
                    Icon(
                        imageVector = AppIcons.CalendarMonth,
                        contentDescription = null,
                        modifier = Modifier.size(24.dp),
                        tint = scheme.onTertiaryContainer,
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = stringResource(R.string.search_time_title),
                        modifier = Modifier.semantics { heading() },
                        style = JustDiaryExpressiveType.sheetTitle(),
                        color = scheme.onPrimaryContainer,
                    )
                    Text(
                        text = stringResource(R.string.search_time_hint),
                        style = JustDiaryExpressiveType.listSupporting(),
                        color = scheme.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.width(10.dp))
                IconButton(onClick = onDismiss) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(scheme.surfaceContainerHigh),
                        contentAlignment = androidx.compose.ui.Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = stringResource(R.string.a11y_close),
                            tint = scheme.onSurfaceVariant,
                        )
                    }
                }
            }
            // 2.0× 字号下三枚 FilterChip 会超出一行，第三枚直接消失。FlowRow 允许换行；
            // 正常字号三枚仍在同一行，布局与之前一致。
            FlowRow(
                modifier = Modifier.padding(top = Spacing.lg),
                horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                verticalArrangement = Arrangement.spacedBy(Spacing.sm),
            ) {
                FilterChipOption(
                    label = stringResource(R.string.search_time_week),
                    selected = false,
                    onClick = { onQuickPick(TimeRangeKind.ThisWeek) },
                    chipShapes = chipShapes,
                )
                FilterChipOption(
                    label = stringResource(R.string.search_time_month),
                    selected = false,
                    onClick = { onQuickPick(TimeRangeKind.ThisMonth) },
                    chipShapes = chipShapes,
                )
                FilterChipOption(
                    label = stringResource(R.string.search_time_year),
                    selected = false,
                    onClick = { onQuickPick(TimeRangeKind.ThisYear) },
                    chipShapes = chipShapes,
                )
            }
            if (largeText) {
                // 两个日期并排时每个字段只剩 ~155dp，2026-09-01 会被折成「2026-0 / 9-01」。
                // 大字号改为上下排列，字段获得整行宽度，日期保持单行可读。
                Column(
                    modifier = Modifier.padding(top = Spacing.lg),
                    verticalArrangement = Arrangement.spacedBy(Spacing.md),
                ) {
                    RangeDayField(
                        label = stringResource(R.string.search_time_from),
                        value = from,
                        onValueChange = { from = it },
                        modifier = Modifier.fillMaxWidth(),
                        // 结束日不能早于开始日（反之亦然）：从源头上不给"空区间"的机会
                        maxDate = DayKeyInput.parse(to),
                    )
                    RangeDayField(
                        label = stringResource(R.string.search_time_to),
                        value = to,
                        onValueChange = { to = it },
                        modifier = Modifier.fillMaxWidth(),
                        minDate = DayKeyInput.parse(from),
                    )
                }
            } else {
                Row(
                    modifier = Modifier.padding(top = Spacing.lg),
                    horizontalArrangement = Arrangement.spacedBy(Spacing.md),
                ) {
                    RangeDayField(
                        label = stringResource(R.string.search_time_from),
                        value = from,
                        onValueChange = { from = it },
                        modifier = Modifier.weight(1f),
                        // 结束日不能早于开始日（反之亦然）：从源头上不给"空区间"的机会
                        maxDate = DayKeyInput.parse(to),
                    )
                    RangeDayField(
                        label = stringResource(R.string.search_time_to),
                        value = to,
                        onValueChange = { to = it },
                        modifier = Modifier.weight(1f),
                        minDate = DayKeyInput.parse(from),
                    )
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 20.dp, bottom = Spacing.xl),
                horizontalArrangement = Arrangement.End,
            ) {
                TextButton(onClick = onClear) { Text(stringResource(R.string.search_time_clear)) }
                Button(
                    // 两端都合法才可点：写反了会自动交换，所以不算错
                    enabled = normalized != null,
                    onClick = { normalized?.let { (a, b) -> onApply(a, b) } },
                    modifier = Modifier.padding(start = Spacing.sm),
                ) { Text(stringResource(R.string.search_time_apply)) }
            }
        }
    }
}

/**
 * 起止日期的**选择**入口（不是输入框）。
 *
 * 用户 2026-09-26 两次要求："日期选择不要是输入日期，而是可以有菜单之类的进行选择"。
 * 手打日期既容易写错（`2026-9-1` 与 `2026-09-01` 字典序不同 → 静默空区间），
 * 也完全没有必要 —— Material 3 自带 [DatePicker]。
 *
 * 现在是"只读展示 + 点开日历"：值仍以 `YYYY-MM-DD` 存在状态里（与查询口径一致），
 * 但用户永远不需要亲手敲它。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun RangeDayField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    /** 早于这一天 / 晚于这一天不可选（起止互相约束，避免选出一个空区间）。 */
    minDate: LocalDate? = null,
    maxDate: LocalDate? = null,
) {
    var picking by remember { mutableStateOf(false) }
    val display = DayKeyInput.normalize(value)
    val increasedContrast = LocalIncreasedContrast.current
    val justDiaryColors = LocalJustDiaryColors.current
    val pickDateLabel = stringResource(R.string.search_time_pick)
    val fieldDescription = stringResource(
        R.string.a11y_date_field,
        label,
        display ?: pickDateLabel,
    )

    Column(modifier = modifier) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 6.dp),
        )
        OutlinedCard(
            onClick = { picking = true },
            modifier = Modifier
                .fillMaxWidth()
                .semantics {
                    contentDescription = fieldDescription
                    onClick(label = pickDateLabel, action = null)
                },
            shape = MaterialTheme.shapes.medium,
            border = if (increasedContrast) {
                BorderStroke(
                    JustDiaryElevation.borderWidthStrong,
                    justDiaryColors.contentBorderStrong,
                )
            } else {
                CardDefaults.outlinedCardBorder()
            },
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = Spacing.hitTarget)
                    .padding(horizontal = 14.dp)
                    // 卡片节点已经带着「字段名 + 当前日期」的完整描述；避免读屏再把
                    // 日历图标 / 日期文本重复念一遍。点击仍由 OutlinedCard 自己处理。
                    .clearAndSetSemantics {},
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
            ) {
                Icon(
                    imageVector = AppIcons.CalendarMonth,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    // 已经归一化过，展示的就是查询真正用的那个字符串
                    text = display ?: stringResource(R.string.search_time_pick),
                    style = MaterialTheme.typography.bodyLarge,
                    color = if (display != null) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
            }
        }
    }

    if (picking) {
        val state = rememberDatePickerState(
            initialSelectedDateMillis = (DayKeyInput.parse(value) ?: LocalDate.now())
                .toEpochMillisUtc(),
            selectableDates = object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long): Boolean {
                    val date = utcTimeMillis.toLocalDateUtc()
                    if (minDate != null && date < minDate) return false
                    if (maxDate != null && date > maxDate) return false
                    return true
                }
            },
        )
        DatePickerDialog(
            onDismissRequest = { picking = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        state.selectedDateMillis?.let { onValueChange(it.toLocalDateUtc().toString()) }
                        picking = false
                    },
                ) { Text(stringResource(R.string.ok)) }
            },
            dismissButton = {
                TextButton(onClick = { picking = false }) { Text(stringResource(R.string.cancel)) }
            },
        ) { DatePicker(state = state) }
    }
}

/** Material 的 `DatePicker` 用 **UTC 零点**的毫秒表示"哪一天"，这里做双向换算。 */
private fun LocalDate.toEpochMillisUtc(): Long =
    atStartOfDay(java.time.ZoneOffset.UTC).toInstant().toEpochMilli()

private fun Long.toLocalDateUtc(): LocalDate =
    java.time.Instant.ofEpochMilli(this).atZone(java.time.ZoneOffset.UTC).toLocalDate()
