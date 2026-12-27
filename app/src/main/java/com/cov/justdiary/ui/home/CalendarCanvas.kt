package com.cov.justdiary.ui.home

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import com.cov.justdiary.R
import com.cov.justdiary.model.DateUtil
import com.cov.justdiary.ui.theme.DynamicTypeMetrics
import com.cov.justdiary.ui.theme.Radius
import com.cov.justdiary.ui.theme.TypeSize
import java.time.LocalDate

/**
 * 年历页：3 列 × 4 行的迷你月，**每张卡片是一个独立的可点/可聚焦区域**。
 *
 * ## 为什么年历仍然用 Canvas 画，月格却改成了真实组件
 *
 * 见 `CalendarDayGrid.kt` 的类注释。一句话：月格的**每一天**都是用户要点的目标，
 * 必须逐格暴露给 TalkBack；年历的 12 张卡片各自是**一个整体点击目标**，迷你月里的
 * 日号（9–14sp）属于装饰性内容，逐个朗读只会让导航变得冗长。
 *
 * 所以这里的做法是：Canvas 负责画，位置由 [CalendarLayout.yearCardRect] 的**比例**决定；
 * 在其上按同一组比例叠 12 个透明但可聚焦的卡片层 —— 画在哪、点在哪、读在哪三者同源。
 */
@Composable
fun YearCanvas(
    year: Int,
    selectedMonth: Int,
    todayKey: String,
    flags: Set<String>,
    modifier: Modifier = Modifier,
    /** 选中的那一天：年历里它才是实心圆（此前错画成"今天"）。 */
    selectedKey: String = "",
    weekStart: String = DateUtil.WEEK_START_MONDAY,
    onMonthClick: ((Int) -> Unit)? = null,
    /**
     * 迷你月的标题文案（**必传**）。
     *
     * Canvas 的绘制 lambda 不是 `@Composable` 上下文，所以文案必须由调用方在组合期准备好。
     * 原先这里写死 `monthValue + "月"`，切到英文后年历仍显示中文 —— 现在没有默认值，
     * 调用方必须给出跟随语言的文案（见 `HomeScreen` 的 `DateFormats.monthName`）。
     */
    /** 页内大标题（`2026年`，32sp bold primary）。 */
    yearTitle: String = "",
    /**
     * 这一张迷你月**不画**（`1..12`，仅供年↔月 morph 使用）。
     *
     * 与 iOS 的 `YearPageView(hiddenMonth:)` 同一个用途：morph 期间"缩进卡片的那块网格"
     * 由 morph 层自己画在同一个矩形里，卡片再画一份就成了双重影像。
     */
    hiddenMonth: Int? = null,
    /** 大标题右侧的干支生肖（`丙午马年`；非中文时为空字符串）。 */
    zodiacLabel: String = "",
    monthLabel: (LocalDate) -> String,
) {
    val density = LocalDensity.current
    val measurer = rememberTextMeasurer(cacheSize = TEXT_CACHE_SIZE)
    // ⚠️ 年历是 Canvas：**每帧重画就每帧重新测量**（12 个月标题 + 当月 30 个日号）。
    // 实测每帧 15ms 里 11ms 是这些测量，而内容在这段动画里完全静止 —— 因此按
    // 「文本 + 字号档 + 字重 + 颜色」自己存一份，跨帧复用（见 `MorphTextLayouts`）。
    val textLayouts = MorphTextLayouts.shared

    // Canvas 的绘制 lambda 不是 @Composable 上下文，主题色必须在这里先取出
    val primary = MaterialTheme.colorScheme.primary
    val onPrimary = MaterialTheme.colorScheme.onPrimary
    val secondary = MaterialTheme.colorScheme.secondary
    val onSurface = MaterialTheme.colorScheme.onSurface
    val onSurfaceVariant = MaterialTheme.colorScheme.onSurfaceVariant
    val hasDiaryLabel = stringResource(R.string.index_has_diary)
    val noDiaryLabel = stringResource(R.string.index_no_diary)
    // 哪几个月有日记：只算一次（12 张卡片共用一个集合）
    val monthsWithDiary = remember(flags, year) {
        flags.mapNotNull { DateUtil.parseDayKey(it) }
            .filter { it.year == year }
            .map { it.monthValue }
            .toSet()
    }

    BoxWithConstraints(modifier = modifier) {
        val canvasW = maxWidth.value
        val canvasH = maxHeight.value

        Canvas(modifier = Modifier.fillMaxSize()) {
            val widthDp = size.width / density.density
            val heightDp = size.height / density.density

            // ---- 页内大标题（规范 §5.4）：32sp bold primary + 右侧干支生肖 ----
            // 只在中文下画生肖；英文用户看干支没有意义（与 iOS 一致）。
            if (yearTitle.isNotEmpty()) {
                val titleStyle = TextStyle(
                    fontSize = DynamicTypeMetrics.effectiveSp(TypeSize.display, density.fontScale),
                    fontWeight = FontWeight.ExtraBold,
                    color = primary,
                )
                val titleText = textLayouts.layout(
                    measurer = measurer,
                    text = yearTitle,
                    fontSize = titleStyle.fontSize,
                    fontWeight = titleStyle.fontWeight ?: FontWeight.ExtraBold,
                    color = titleStyle.color,
                    style = titleStyle,
                )
                drawText(
                    textLayoutResult = titleText,
                    topLeft = Offset(
                        CalendarLayout.YEAR_PAD.dp.toPx(),
                        (CalendarLayout.YEAR_TITLE_H.dp.toPx() - titleText.size.height) / 2f,
                    ),
                )
                if (zodiacLabel.isNotEmpty()) {
                    val zodiacStyle = TextStyle(
                        fontSize = DynamicTypeMetrics.effectiveSp(TypeSize.caption, density.fontScale),
                        color = onSurfaceVariant,
                    )
                    val zodiacText = textLayouts.layout(
                        measurer = measurer,
                        text = zodiacLabel,
                        fontSize = zodiacStyle.fontSize,
                        color = zodiacStyle.color,
                        style = zodiacStyle,
                    )
                    drawText(
                        textLayoutResult = zodiacText,
                        topLeft = Offset(
                            size.width - CalendarLayout.YEAR_PAD.dp.toPx() - zodiacText.size.width,
                            (CalendarLayout.YEAR_TITLE_H.dp.toPx() - zodiacText.size.height) / 2f,
                        ),
                    )
                }
            }

            val monthTitleStyle = TextStyle(
                fontSize = DynamicTypeMetrics.effectiveSp(TypeSize.rowTitle, density.fontScale),
                fontWeight = FontWeight.SemiBold,
            )

            monthLoop@ for (month in 1..12) {
                val card = CalendarLayout.yearCardRect(month, widthDp, heightDp)
                val title = CalendarLayout.miniTitleRect(card)
                val grid = CalendarLayout.miniGridRect(card)
                // morph 期间那一张卡片的**网格**不画（morph 层正在同一位置画它）
                val gridHidden = month == hiddenMonth

                val monthFirst = LocalDate.of(year, month, 1)
                val isCurrentMonth = month == selectedMonth
                val titleColor = if (isCurrentMonth) primary else onSurfaceVariant

                // ⚠️ **卡片底一律不画**：
                //  - 2026-09-26 用户："年视图的每个月底部的背景其实没必要，干脆去掉算了"；
                //  - 2026-09-27 用户："当前选中的月份卡片背景也去掉"（连选中月那层淡底也不要了）。
                // 选中月仍然可辨：**标题用 `primary`**（见上面的 `titleColor`）。

                val titleText = textLayouts.layout(
                    measurer = measurer,
                    text = monthLabel(monthFirst),
                    fontSize = monthTitleStyle.fontSize,
                    fontWeight = monthTitleStyle.fontWeight ?: FontWeight.Normal,
                    color = titleColor,
                    style = monthTitleStyle,
                )
                drawText(
                    textLayoutResult = titleText,
                    topLeft = Offset(
                        title.x.dp.toPx(),
                        title.y.dp.toPx() + (title.h.dp.toPx() - titleText.size.height) / 2f,
                    ),
                )

                // ---- 迷你月：6 行 × 7 列的**日号**（规范 §5.2）----
                //
                // 首轮这里画的是"有记录的日期一个圆点"，理由是"卡片只有 ~50dp 高"。
                // 实测卡片是 128 × 168dp（383 × 503px），这个前提早就不成立 ——
                // 没有日号，迷你月读不出"这个月是几号星期几"，而且年↔月 morph
                // 也就没有落点（只能退化成空白缩放，这正是"年历动画不对"的根因）。
                val cellW = grid.w.dp.toPx() / 7f
                val cellH = grid.h.dp.toPx() / CalendarLayout.MONTH_ROWS
                val dayFont = CalendarLayout.miniDayFont(grid.w / 7f, grid.h / CalendarLayout.MONTH_ROWS)
                val dayFontSize = DynamicTypeMetrics.calendarSp(dayFont.dp, density.fontScale)
                val rows = CalendarGrid.displayedWeeks(monthFirst, weekStart)
                // 选中 / 今天的实心圆：半径按格子的短边取（与月视图同一档比例）
                val todayRadius = CalendarLayout.yearDayCircleRadius(cellW, cellH)

                // 只跳过"网格"，卡片标题照画（它是"我在哪个月"的锚点）
                if (gridHidden) continue@monthLoop
                rows.forEachIndexed { row, week ->
                    week.forEachIndexed { col, date ->
                        if (date.year != year || date.monthValue != month) return@forEachIndexed
                        val key = DateUtil.dayKeyOf(date)
                        val isSelected = key == selectedKey
                        val isToday = key == todayKey
                        val hasDiary = flags.contains(key)

                        // 与月格、与 iOS `DayDraw` 同一套优先级：
                        //   **选中** = 实心圆 + onPrimary 字；**今天**（未选中）= 圆环；
                        //   有日记 = 加粗 + 主色（在实心圆上用 onPrimary，否则对比度不够）。
                        //
                        // ⚠️ 这里原来只画"今天"（`isToday`），于是年历里高亮的永远是今天 ——
                        // 用户 2026-09-27："年视图下，选中日期不对，没有变为真实的选中日期，
                        // 而是一直都是选中的今天。"
                        val layout = textLayouts.layout(
                            measurer = measurer,
                            text = date.dayOfMonth.toString(),
                            fontSize = dayFontSize,
                            fontWeight = if (isSelected || hasDiary) {
                                FontWeight.Bold
                            } else {
                                FontWeight.Normal
                            },
                            color = if (isSelected) onPrimary else onSurface,
                        )
                        val cx = grid.x.dp.toPx() + (col + 0.5f) * cellW
                        val cy = grid.y.dp.toPx() + (row + 0.5f) * cellH

                        when {
                            isSelected -> drawCircle(color = primary, radius = todayRadius, center = Offset(cx, cy))
                            isToday -> drawCircle(
                                color = primary,
                                radius = todayRadius - CalendarLayout.TODAY_RING_WIDTH.dp.toPx() / 2f,
                                center = Offset(cx, cy),
                                style = Stroke(width = CalendarLayout.TODAY_RING_WIDTH.dp.toPx()),
                            )
                        }
                        drawText(
                            textLayoutResult = layout,
                            topLeft = Offset(
                                cx - layout.size.width / 2f,
                                cy - layout.size.height / 2f,
                            ),
                        )
                        // 有日记：日号下方 2dp 短横线（宽 = min(20, cellW × 0.5)，与月格同一条尺子）
                        if (hasDiary) {
                            val markW = minOf(20f, cellW * 0.5f)
                            // 挂在**日号行盒底**，而不是圆半径上 —— 放大圆不会把标记带远。
                            val markY = CalendarLayout.yearDiaryMarkTop(cy, layout.size.height.toFloat())
                            drawRoundRect(
                                color = if (isSelected) onPrimary else secondary,
                                topLeft = Offset(cx - markW / 2f, markY),
                                size = androidx.compose.ui.geometry.Size(markW, 2f.dp.toPx()),
                                cornerRadius = androidx.compose.ui.geometry.CornerRadius(1f.dp.toPx()),
                            )
                        }
                    }
                }
            }
        }

        // 年历标题与生肖只在 Canvas 里绘制；给它们独立的语义节点，读屏先读年份标题
        // 和生肖，再读 12 张月卡（不要合并进任何一张月卡）。
        if (yearTitle.isNotEmpty() || zodiacLabel.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(CalendarLayout.YEAR_TITLE_H.dp)
                    .padding(horizontal = CalendarLayout.YEAR_PAD.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Spacer(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .semantics(mergeDescendants = true) {
                            if (yearTitle.isNotEmpty()) {
                                heading()
                                contentDescription = yearTitle
                            }
                        },
                )
                if (zodiacLabel.isNotEmpty()) {
                    Spacer(
                        modifier = Modifier
                            .height(CalendarLayout.YEAR_TITLE_H.dp)
                            .semantics(mergeDescendants = true) {
                                contentDescription = zodiacLabel
                            },
                    )
                }
            }
        }

        if (onMonthClick != null && canvasW > 0f && canvasH > 0f) {
            for (month in 1..12) {
                val card = CalendarLayout.yearCardRect(month, canvasW, canvasH)
                val monthName = monthLabel(LocalDate.of(year, month, 1))
                val interaction = remember(month) { MutableInteractionSource() }
                Box(
                    modifier = Modifier
                        .offset(x = card.x.dp, y = card.y.dp)
                        .fillMaxWidth(card.w / canvasW)
                        .fillMaxHeight(card.h / canvasH)
                        // 点击**不要特效**（用户 2026-09-27："年视图的点击特效不要了"）。
                        //
                        // 这里曾经是 `ripple`，还专门按卡片圆角 `clip` 过（因为默认涟漪是
                        // 直角的、和卡片对不上）。现在整块点击区域做成透明的 —— 没有涟漪、
                        // 没有高亮，点下去只发生"进这个月"这一件事。
                        .clip(RoundedCornerShape(Radius.card))
                        .clickable(
                            interactionSource = interaction,
                            indication = null,
                            role = Role.Button,
                            onClick = { onMonthClick(month) },
                        )
                        .background(Color.Transparent)
                        .semantics(mergeDescendants = true) {
                            contentDescription = monthName
                            stateDescription =
                                if (month in monthsWithDiary) hasDiaryLabel else noDiaryLabel
                        },
                )
            }
        }
    }
}

/** 文本测量缓存的容量（对应 iOS 的 24000 条 + 0.5pt 量化）。 */
private const val TEXT_CACHE_SIZE = 512
