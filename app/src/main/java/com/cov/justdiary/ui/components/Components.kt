package com.cov.justdiary.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonShapes
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ChipShapes
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.InputChip
import androidx.compose.material3.InputChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.cov.justdiary.R
import com.cov.justdiary.model.LocPrecision
import com.cov.justdiary.ui.theme.JustDiaryElevation
import com.cov.justdiary.ui.theme.JustDiaryExpressiveType
import com.cov.justdiary.ui.theme.LocalIncreasedContrast
import com.cov.justdiary.ui.theme.LocalJustDiaryColors
import com.cov.justdiary.ui.theme.LocalJustDiaryExpressiveColors
import com.cov.justdiary.ui.theme.rememberReduceMotion
import com.cov.justdiary.ui.theme.Spacing
import com.cov.justdiary.ui.theme.TypeSize

/**
 * 共享 UI 原语。与 iOS `Views/Components/Components.swift` 同构：一个文件放多个小组件。
 *
 * ## 设计语言
 *
 * 这些组件**按 Material 3 实现**（已确认：不模仿 iOS 的 Liquid Glass，见方案 §7）：
 * 内容面优先用 M3 的 surface 层级、语义填充与留白区分，普通对比度不画装饰性静息描边；
 * 安静纸卡可带 1dp 轻环境阴影（高对比 / 焦点 / 选中态才保留描边）。
 *
 * 行为上仍与 iOS 对齐的部分：卡片在"增强对比度"下描边加粗（→ 1.5dp / 90%）。
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun DiaryCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    /**
     * 长按（日记条目卡用它进多选态）。给出时点击改走 `combinedClickable` ——
     * `Surface(onClick)` 只支持单击，没有长按位。
     */
    onLongClick: (() -> Unit)? = null,
    /** 覆盖默认描边（日记条目卡"被选中"时是 2dp `primary`，规范 §2.8）。 */
    border: BorderStroke? = null,
    contentPadding: PaddingValues = PaddingValues(Spacing.card),
    /**
     * 加在**内容层**（`Surface` 的 clickable 之内）的修饰符。
     *
     * 需要 `clearAndSetSemantics` 时**必须用它**，不能塞进 [modifier]：
     * `Surface(onClick)` 把自己的 `.clickable` 追加在调用方 modifier **之后**，
     * 而 Compose 是自内向外算语义、遇到 `shouldClearDescendantSemantics` 就重置 ——
     * 放在外层会把 clickable 的 onClick 与 Role 一起清掉，
     * 结果 TalkBack 只读得到描述、**按不动**（实测缺陷）。
     */
    contentModifier: Modifier = Modifier,
    /** 纸面语义色：首页条目用 `surfaceContainerLow`，日记阅读/编辑用 `quietCard`。 */
    color: Color = MaterialTheme.colorScheme.surfaceContainerLow,
    /** 形状：内容条目保持 16dp；搜索页 Expressive 卡片使用 28dp。 */
    shape: Shape = MaterialTheme.shapes.large,
    /** 安静纸卡的轻环境阴影；彩色/焦点卡由调用方传 0dp。 */
    shadowElevation: Dp = JustDiaryElevation.raised,
    content: @Composable () -> Unit,
) {
    DiaryCardShell(
        modifier = modifier,
        shape = shape,
        color = color,
        border = border,
        onClick = onClick,
        onLongClick = onLongClick,
        contentPadding = contentPadding,
        contentModifier = contentModifier,
        shadowElevation = shadowElevation,
        content = content,
    )
}

/**
 * Expressive 安静卡片：28dp 圆角、quiet 表面、可选出高对比强描边。页面只传内容，
 * 不再各自拼装圆角 / 表面角色。
 */
@Composable
fun QuietCard(
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(Spacing.lg),
    content: @Composable () -> Unit,
) {
    DiaryCardShell(
        modifier = modifier,
        shape = MaterialTheme.shapes.extraLarge,
        color = LocalJustDiaryExpressiveColors.current.quietCard,
        shadowElevation = JustDiaryElevation.raised,
        contentPadding = contentPadding,
        content = content,
    )
}

/**
 * 共享卡片外壳：DiaryCard、首页 DayBlockCard、FootprintCardSlot 与 LocationCard
 * 都从这里取同一套 surfaceContainerLow / 高对比描边规则。
 *
 * 普通对比度默认无静息描边，靠语义填充与 0–1dp 环境阴影区分；高对比统一 1.5dp 强描边。
 * 各调用点只覆盖 shape、显式状态描边、拖动 elevation 与内容 padding。
 */
@Composable
internal fun DiaryCardShell(
    modifier: Modifier = Modifier,
    shape: Shape = MaterialTheme.shapes.large,
    color: Color = MaterialTheme.colorScheme.surfaceContainerLow,
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
    border: BorderStroke? = null,
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(Spacing.card),
    contentModifier: Modifier = Modifier,
    tonalElevation: Dp = 0.dp,
    shadowElevation: Dp = 0.dp,
    content: @Composable () -> Unit,
) {
    val increased = LocalIncreasedContrast.current
    val justDiaryColors = LocalJustDiaryColors.current
    // 增强对比度：所有卡片都使用同一强描边；普通对比度仅保留显式状态描边（选中/焦点等）。
    val resolvedBorder = border ?: if (increased) {
        BorderStroke(
            width = JustDiaryElevation.borderWidthStrong,
            color = justDiaryColors.contentBorderStrong,
        )
    } else {
        null
    }
    val body: @Composable () -> Unit = {
        Box(modifier = Modifier.padding(contentPadding).then(contentModifier)) { content() }
    }

    if (onLongClick != null) {
        // Surface(onClick) 只支持单击；长按要把 combinedClickable 留在卡片语义节点上。
        // 手势仍由 Surface 的 shape 裁剪；按压不绘制 ripple / 状态层。
        Surface(
            modifier = modifier.combinedClickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick ?: {},
                onLongClick = onLongClick,
            ),
            shape = shape,
            color = color,
            contentColor = contentColor,
            border = resolvedBorder,
            tonalElevation = tonalElevation,
            shadowElevation = shadowElevation,
        ) {
            body()
        }
    } else if (onClick != null) {
        Surface(
            onClick = onClick,
            modifier = modifier,
            shape = shape,
            color = color,
            contentColor = contentColor,
            border = resolvedBorder,
            tonalElevation = tonalElevation,
            shadowElevation = shadowElevation,
        ) {
            body()
        }
    } else {
        Surface(
            modifier = modifier,
            shape = shape,
            color = color,
            contentColor = contentColor,
            border = resolvedBorder,
            tonalElevation = tonalElevation,
            shadowElevation = shadowElevation,
        ) {
            body()
        }
    }
}

/** 顶栏胶囊的两种变体。 */
enum class PillVariant {
    /** 中性填充胶囊；普通对比度无描边，高对比 1.5dp 强描边。 */
    Outlined,

    /** 动作用：`surfaceContainerLow` 底 + 阴影，微微浮起。 */
    Elevated,

    /** 首页同款导航/动作胶囊：`primaryContainer` 底 + `onPrimaryContainer` 字。 */
    Tonal,
}

/**
 * 顶栏胶囊（M3 **assist chip**）。
 *
 * 首页顶部两枚：左侧是导航（月态读 `2026年` → 去年历；周态读 `九月` → 回月态），
 * 右侧是动作（`今天` → 回到今天）。视觉 40dp 高，触控目标由
 * `minimumInteractiveComponentSize` 撑到 48dp。
 */
@Composable
fun AssistPill(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leading: ImageVector? = null,
    variant: PillVariant = PillVariant.Outlined,
    /** Tonal 的紧凑形态（宽屏右栏 Today）：视觉 38dp，触控仍不小于 48dp。 */
    compact: Boolean = false,
) {
    val shape = CircleShape
    val increasedContrast = LocalIncreasedContrast.current
    val justDiaryColors = LocalJustDiaryColors.current
    val colors = when (variant) {
        PillVariant.Elevated -> AssistChipDefaults.assistChipColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            labelColor = MaterialTheme.colorScheme.onSurface,
            leadingIconContentColor = MaterialTheme.colorScheme.onSurface,
        )

        PillVariant.Outlined -> AssistChipDefaults.assistChipColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            labelColor = MaterialTheme.colorScheme.onSurface,
            leadingIconContentColor = MaterialTheme.colorScheme.onSurface,
        )

        PillVariant.Tonal -> AssistChipDefaults.assistChipColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            labelColor = MaterialTheme.colorScheme.onPrimaryContainer,
            // 首页左胶囊的前导 chevron 用 primary，与设计样张一致；右胶囊没有前导图标。
            leadingIconContentColor = MaterialTheme.colorScheme.primary,
        )
    }
    val labelStyle = if (variant == PillVariant.Tonal) {
        MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
    } else {
        MaterialTheme.typography.labelLarge
    }
    val minVisualHeight = when {
        variant != PillVariant.Tonal -> 40.dp
        compact -> 38.dp
        else -> 44.dp
    }
    AssistChip(
        onClick = onClick,
        label = { Text(text, style = labelStyle) },
        modifier = modifier.heightIn(min = minVisualHeight),
        leadingIcon = leading?.let { { Icon(it, contentDescription = null, modifier = Modifier.size(18.dp)) } },
        shape = shape,
        colors = colors,
        border = if (increasedContrast) {
            BorderStroke(
                width = JustDiaryElevation.borderWidthStrong,
                color = justDiaryColors.contentBorderStrong,
            )
        } else {
            null
        },
        elevation = // 悬浮胶囊的层次是静态的：按下/悬停/拖拽都不再加阴影。
            AssistChipDefaults.assistChipElevation(
                elevation = JustDiaryElevation.raised,
                pressedElevation = JustDiaryElevation.raised,
                focusedElevation = JustDiaryElevation.raised,
                hoveredElevation = JustDiaryElevation.raised,
                draggedElevation = JustDiaryElevation.raised,
                disabledElevation = JustDiaryElevation.raised,
            ),
    )
}

/**
 * 可删除的条件胶囊（`InputChip`）。
 *
 * 用在搜索页与足迹页的"条件摘要行"：**每一条筛选都必须能单独撤销** ——
 * 这是 iOS 的条件栏唯一展示位职责，重建时不要退化成静态小块。
 */
@Composable
fun InputPill(
    text: String,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.primaryContainer,
    contentColor: Color = MaterialTheme.colorScheme.onPrimaryContainer,
) {
    val removeLabel = stringResource(R.string.a11y_remove_item, text)
    val increasedContrast = LocalIncreasedContrast.current
    InputChip(
        selected = true,
        onClick = onRemove,
        label = { Text(text, style = MaterialTheme.typography.labelLarge) },
        // Surface/clickable 的 onClickAction 从最外层带 label 的 semantics 合并；
        // action 留空，实际点击仍由 InputChip 自己的 clickable 处理，不改变交互。
        modifier = modifier.semantics { onClick(label = removeLabel, action = null) },
        trailingIcon = {
            Icon(
                Icons.Filled.Close,
                contentDescription = null,
                modifier = Modifier.size(14.dp),
            )
        },
        colors = InputChipDefaults.inputChipColors(
            selectedContainerColor = containerColor,
            selectedLabelColor = contentColor,
            selectedTrailingIconColor = contentColor,
        ),
        border = if (increasedContrast) {
            BorderStroke(
                width = JustDiaryElevation.borderWidthStrong,
                color = LocalJustDiaryColors.current.contentBorderStrong,
            )
        } else {
            null
        },
    )
}

/**
 * 搜索与日期范围的唯一筛选 chip 入口。
 *
 * 复用 [rememberFilterChipShapes] 的 shape 规则，并显式回传标准 colors /
 * horizontalArrangement，避免 shapes 重载的 tonal 默认值改变未选中外观。
 * [showCheck] 只在选中时显示对勾（时间范围用）；历史词与快捷日期不显示。
 */
@Composable
fun FilterChipOption(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    showCheck: Boolean = false,
    chipShapes: ChipShapes = rememberFilterChipShapes(),
    selectedContainerColor: Color? = null,
    selectedContentColor: Color? = null,
) {
    val scheme = MaterialTheme.colorScheme
    val selectedContainer = selectedContainerColor ?: scheme.secondaryContainer
    val selectedContent = selectedContentColor ?: scheme.onSecondaryContainer
    val colors = FilterChipDefaults.filterChipColors(
        containerColor = scheme.surfaceContainerHigh,
        labelColor = scheme.onSurface,
        iconColor = scheme.onSurfaceVariant,
        selectedContainerColor = selectedContainer,
        selectedLabelColor = selectedContent,
        selectedLeadingIconColor = selectedContent,
        selectedTrailingIconColor = selectedContent,
    )
    val increasedContrast = LocalIncreasedContrast.current
    val border = if (increasedContrast) {
        BorderStroke(
            width = JustDiaryElevation.borderWidthStrong,
            color = LocalJustDiaryColors.current.contentBorderStrong,
        )
    } else {
        null
    }
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(label) },
        modifier = modifier,
        shapes = chipShapes,
        colors = colors,
        border = border,
        horizontalArrangement = FilterChipDefaults.horizontalArrangement(),
        // 筛选 chip 的点击只改变形状/选中状态；所有交互态都不额外抬升阴影。
        elevation = FilterChipDefaults.filterChipElevation(
            elevation = 0.dp,
            pressedElevation = 0.dp,
            focusedElevation = 0.dp,
            hoveredElevation = 0.dp,
            draggedElevation = 0.dp,
            disabledElevation = 0.dp,
        ),
        leadingIcon = if (showCheck && selected) {
            { Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(18.dp)) }
        } else {
            null
        },
    )
}

/** 计数徽标（「找到 3 条日记」「1/3」）。 */
@Composable
fun CountBadge(
    text: String,
    modifier: Modifier = Modifier,
    leading: ImageVector? = null,
    containerColor: Color = MaterialTheme.colorScheme.primaryContainer,
    contentColor: Color = MaterialTheme.colorScheme.onPrimaryContainer,
) {
    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = containerColor,
        contentColor = contentColor,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            if (leading != null) {
                Icon(leading, contentDescription = null, modifier = Modifier.size(12.dp))
            }
            Text(text, style = MaterialTheme.typography.labelMedium)
        }
    }
}

/**
 * 骨架行。用于**首屏加载**（搜索正在执行、足迹首次载入）。
 *
 * 首屏用骨架行，
 * 翻页用底部小进度圈，**不要用整屏菊花**。
 */
@Composable
fun SkeletonRows(
    modifier: Modifier = Modifier,
    count: Int = 3,
    widthFractions: List<Float> = listOf(0.38f, 0.88f, 0.64f),
) {
    Column(
        modifier = modifier.fillMaxWidth().padding(Spacing.page),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        repeat(count) {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                widthFractions.forEach { f ->
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(f)
                            .height(14.dp)
                            .clip(RoundedCornerShape(7.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                    )
                }
            }
        }
    }
}

/**
 * 忙碌遮罩（导出 / 导入备份）。
 *
 * **不可取消**：导入中途取消会留下半写状态。因此这里没有关闭入口，
 * 只有 scrim + 居中的圆角卡片 + 不确定进度圈。
 */
@Composable
fun BusyOverlay(
    text: String,
    visible: Boolean,
    modifier: Modifier = Modifier,
    hint: String? = null,
) {
    if (!visible) return
    val justDiaryColors = LocalJustDiaryColors.current
    val expressive = LocalJustDiaryExpressiveColors.current
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(justDiaryColors.scrimBusy)
            .semantics { paneTitle = text },
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            modifier = Modifier
                .padding(horizontal = 24.dp)
                .widthIn(max = 292.dp)
                .fillMaxWidth(),
            shape = MaterialTheme.shapes.extraLargeIncreased,
            color = expressive.dialog,
            shadowElevation = JustDiaryElevation.modal,
        ) {
            Column(
                modifier = Modifier.padding(start = 24.dp, top = 26.dp, end = 24.dp, bottom = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (rememberReduceMotion()) {
                    // 减弱动态效果：用静态进度弧代替无限旋转；进度语义不变。
                    CircularProgressIndicator(
                        progress = { 0.72f },
                        modifier = Modifier.size(64.dp),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.primaryContainer,
                        strokeWidth = 8.dp,
                    )
                } else {
                    CircularProgressIndicator(
                        modifier = Modifier.size(64.dp),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.primaryContainer,
                        strokeWidth = 8.dp,
                    )
                }
                Text(
                    text = text,
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                    style = JustDiaryExpressiveType.optionTitle(),
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    textAlign = TextAlign.Center,
                )
                if (hint != null) {
                    Text(
                        text = hint,
                        style = JustDiaryExpressiveType.listSupporting(),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }
}

/**
 * 页面标题（`TypeSize.pageTitle`）。
 *
 * 高度用 `heightIn(min = ...)` 而不是固定高度：放大字号时标题行要能长高（iOS 侧的
 * 溢出处理原则）。
 */
@Composable
fun PageHeader(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    // 页头的最小高度把上下各 8dp 内边距也算进去：内容行至少 48dp（与尾部 IconButton
    // 的触控高度一致）+ 16dp padding。否则有 48dp 尾部按钮的页面（足迹）会把整行撑到
    // 64dp，而没有尾按钮的设置 / 搜索只有 52dp，标题的垂直位置就会差 6dp。
    val verticalPadding = Spacing.sm
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = Spacing.hitTarget + verticalPadding * 2)
            .padding(horizontal = Spacing.page, vertical = verticalPadding),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                modifier = Modifier.semantics { heading() },
                // 页面标题 = M3 `headlineMedium` 的 Emphasized 角色（28 / 36，只从 regular
                // 变 medium 字重；字号、行高不变）。这是 C2 确认的 3.0 表达点白名单之一。
                // 原来用的 `headlineLarge` 是 32sp —— 那是首页「九月 / 2026年」的高度，
                // 用在搜索/足迹/设置上会比设计稿重一档。
                style = MaterialTheme.typography.headlineMediumEmphasized,
                color = MaterialTheme.colorScheme.onSurface,
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        trailing?.invoke()
    }
}

/** 卡片内的小节标题（`TypeSize.sectionTitle`）。 */
@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        // ⚠️ 上边距 12dp **写在这里**，调用方只给左右内边距。
        //
        // 原来卡片只有 4dp 的上下内边距、标题自己又没有任何上边距，于是标题紧贴卡片上沿 ——
        // 视觉上与卡片圆角"没有对齐"（用户反馈）。卡片圆角 16dp、标题左内边距 16dp，
        // 上边距也该是两位数才成比例。
        modifier = modifier
            .padding(top = Spacing.md, bottom = 6.dp)
            .semantics { heading() },
        // 12sp → 14sp：`labelMedium` 在设置卡里当"章节名"用偏小（用户反馈"太小"）
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

/**
 * 图标徽标：**40dp 圆** + `secondaryContainer` 底 + 20dp 图标（设计规范 `05-…` §3.1）。
 *
 * ⚠️ 必须保持正方形：放进 `Row` 时只用 `size`，**不要**用 `fillMaxHeight`，
 * 否则会被行高拉成长条（iOS 侧踩过这个坑）。
 */
@Composable
fun IconBadge(
    icon: ImageVector,
    modifier: Modifier = Modifier,
    contentDescription: String? = null,
    tint: Color = MaterialTheme.colorScheme.onSecondaryContainer,
    background: Color = MaterialTheme.colorScheme.secondaryContainer,
    size: androidx.compose.ui.unit.Dp = 40.dp,
) {
    Surface(
        modifier = modifier.size(size),
        shape = CircleShape,
        color = background,
        contentColor = tint,
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                modifier = Modifier.size(size * 0.5f),
            )
        }
    }
}

/**
 * 空状态：图标 + 文案（+ 可选副文案与行动按钮）。
 *
 * 对应 iOS `GlassEmptyState`（图标 26pt + 文案 15pt + 可选 compact 按钮）。
 * 行动按钮是规范 §9.5 要求的：**有条件但无结果**时必须给一个「清除全部条件」的出口，
 * 否则用户只能一个个点掉胶囊才能回到空态。
 */
@Composable
fun EmptyState(
    icon: ImageVector,
    text: String,
    modifier: Modifier = Modifier,
    contentDescription: String? = null,
    hint: String? = null,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    /** 图标与标题的着色（错误态传 `error`）。 */
    tint: Color? = null,
    /** 图标的尺寸；默认沿用搜索空态的 40dp，首页空态用 28dp。 */
    iconSize: Dp = 40.dp,
    /** 给图标加圆形底板（首页空态使用）；null 表示只有图标本身。 */
    iconContainerColor: Color? = null,
    /** 整个空态的外边距；默认沿用搜索空态的四边页边距。 */
    contentPadding: PaddingValues = PaddingValues(Spacing.page),
    /** 主文案限宽；null 表示不额外限宽（首页日空态沿用整行）。 */
    textMaxWidth: Dp? = 320.dp,
    /** 有行动按钮时使用的按钮形状；默认普通 Button，首页用共享主 CTA 形状。 */
    buttonShapes: ButtonShapes? = null,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(contentPadding),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Spacing.md),
    ) {
        if (iconContainerColor != null) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(iconContainerColor, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = contentDescription,
                    modifier = Modifier.size(iconSize),
                    tint = tint ?: MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                modifier = Modifier.size(iconSize),
                tint = tint ?: MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = if (textMaxWidth != null) Modifier.widthIn(max = textMaxWidth) else Modifier,
        )
        if (hint != null) {
            Text(
                text = hint,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.widthIn(max = 320.dp),
            )
        }
        if (actionLabel != null && onAction != null) {
            if (buttonShapes != null) {
                Button(
                    onClick = onAction,
                    shapes = buttonShapes,
                    contentPadding = ButtonDefaults.ContentPadding,
                ) { Text(actionLabel) }
            } else {
                Button(onClick = onAction) { Text(actionLabel) }
            }
        }
    }
}

/**
 * 位置精度档位 → 文案。**唯一映射点**：编辑器的地点菜单与设置页的「分享位置精度」都用它。
 *
 * 隐藏（`none`）不在梯子上，单独一条文案（设置页那一档叫「隐藏」而不是「未设置」）。
 */
@Composable
fun locPrecisionLabel(precision: String): String =
    stringResource(locPrecisionLabelRes(precision))

/** 同一套映射的非 Composable 入口（`Spannable` 的无障碍节点等场景要用）。 */
fun locPrecisionLabelFor(context: android.content.Context, precision: String): String =
    context.getString(locPrecisionLabelRes(precision))

internal fun locPrecisionLabelRes(precision: String): Int = when (precision) {
    LocPrecision.exact -> R.string.loc_precision_exact
    LocPrecision.street -> R.string.loc_precision_street
    LocPrecision.district -> R.string.loc_precision_district
    LocPrecision.city -> R.string.loc_precision_city
    LocPrecision.province -> R.string.loc_precision_province
    LocPrecision.none -> R.string.settings_share_loc_hidden
    else -> R.string.loc_precision_none
}
