package com.cov.justdiary.ui.theme

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * 设计度量令牌。Material 3 组件使用主题形状；[Radius] 用于日历、图表和分享图等自绘内容。
 */
object Radius {

    /**
     * 全部取值**对齐 Material 3 的形状梯级**（`ShapeKeyTokens` / `MaterialTheme.shapes`）：
     * `extraSmall 4` / `small 8` / `medium 12` / `large 16` / `extraLarge 28` / `full`。
     *
     * 自绘组件采用与 Material 3 形状梯级一致的值，避免与主题组件出现不一致的圆角。
     */

    /** 内容卡片、列表行、hero 面板。M3 `large`。 */
    val card: Dp = 16.dp

    /** 悬浮控件面：编辑器格式栏、sheet。M3 `extraLarge`。 */
    val panel: Dp = 28.dp

    /** 输入框与卡片内的次级面。M3 `medium`。 */
    val field: Dp = 12.dp

    /** 卡片内联图片。M3 `medium`。 */
    val image: Dp = 12.dp

    /** 小圆角。M3 `small`；供自绘内容与 `JustDiaryShapes.small` 对齐。 */
    val small: Dp = 8.dp

    /** M3 1.5 新增：比 `large` 略大的容器。 */
    val largeIncreased: Dp = 20.dp

    /** M3 1.5 新增：比 `extraLarge` 略大的容器。 */
    val extraLargeIncreased: Dp = 32.dp

    /** M3 1.5 新增：最大的非 full 容器。 */
    val extraExtraLarge: Dp = 48.dp

    /** 图标徽章与小色块。M3 `medium`。 */
    val badge: Dp = 12.dp

    /** 图表柱、进度条。M3 `extraSmall`。 */
    val bar: Dp = 4.dp

    /** 2dp 高的标记线（日历"有日记"下划线取 1dp 圆角）。 */
    val hairline: Dp = 1.dp

    /**
     * 嵌套圆角：内圆角 = 外圆角 − 内缩量（下限 0）。
     *
     * Material 3 没有等价概念，因此原样保留为纯函数。直接把内外圆角设成同一个值
     * 会产生视觉上的"尖角内衬"。
     */
    fun concentric(outer: Dp, inset: Dp): Dp = (outer - inset).coerceAtLeast(0.dp)
}

/**
 * 本项目的 Material 3 形状梯级（按审计 §9.3）。
 *
 * 数值与 Material 3 默认 [Shapes] 完全一致，因此在 `JustDiaryTheme` 中显式传入
 * `MaterialTheme(shapes = JustDiaryShapes)` 是零视觉变化；同时把“M3 主题形状”和
 * 自绘使用的 [Radius] 锁在同一组数值上。B4 第二批已把共享组件与 Settings / Search
 * 中可证明等值的圆角切到 `MaterialTheme.shapes.*`；自绘与需要 [Radius] 的地方继续
 * 使用 [Radius]。不引入 1.5.0 新增的 `largeIncreased` / `extraLargeIncreased` /
 * `extraExtraLarge` 或 `MaterialShapes`。
 */
val JustDiaryShapes: Shapes = Shapes(
    extraSmall = RoundedCornerShape(Radius.bar),
    small = RoundedCornerShape(Radius.small),
    medium = RoundedCornerShape(Radius.field),
    large = RoundedCornerShape(Radius.card),
    extraLarge = RoundedCornerShape(Radius.panel),
    largeIncreased = RoundedCornerShape(Radius.largeIncreased),
    extraLargeIncreased = RoundedCornerShape(Radius.extraLargeIncreased),
    extraExtraLarge = RoundedCornerShape(Radius.extraExtraLarge),
)

/** 间距令牌（只收敛已被重复使用的值，不重新排版）。 */
object Spacing {
    /**
     * B4 新增的全站间距梯级。
     *
     * B4 第一批只定义常量；B4 第二批已在共享组件与 Settings / Search 的等值
     * padding / spacedBy 位置采用。其余调用点留待 B5。
     */
    val xxs: Dp = 2.dp
    val xs: Dp = 4.dp
    val sm: Dp = 8.dp
    val md: Dp = 12.dp
    val lg: Dp = 16.dp
    val xl: Dp = 24.dp
    val xxl: Dp = 32.dp
    val xxxl: Dp = 48.dp

    val card: Dp = 12.dp

    /** 卡片图标徽章与文字之间的距离。 */
    val rowIcon: Dp = 12.dp

    /**
     * 最小触控目标。
     *
     * **Material 的硬性要求是 48dp**（Material 3 "Accessibility" → touch target size；
     * 也是 Android 的 `LocalMinimumInteractiveComponentSize` 默认值）。
     * 首轮这里是 iOS HIG 的 44pt —— 那是 Apple 的数值，不是 Google 的。
     */
    val hitTarget: Dp = 48.dp

    /** 页面统一边距（iOS 侧十六处一致）。 */
    val page: Dp = 16.dp
}

/**
 * 高度 / 边界宽度 token（按审计 §9.6）。
 *
 * 只收编现有值，不新建 AlertDialog / BottomSheet 的高度；`shadowElevation` 与
 * `tonalElevation` 仍由调用点分开使用。B4 第二批已在共享组件（DiaryCard /
 * BusyOverlay / AssistPill / AnchoredMenu）采用；其它调用点留待后续。
 */
object JustDiaryElevation {
    /** 无阴影、无 tonal：内容卡仅描边。 */
    val flat: Dp = 0.dp

    /** Elevated AssistPill 的 1dp shadow。 */
    val raised: Dp = 1.dp

    /** 阅读页浮层、格式栏与锚定菜单的 2dp shadow。 */
    val floating: Dp = 2.dp

    /** BusyOverlay 的 6dp shadow。 */
    val modal: Dp = 6.dp

    /** 足迹拖拽状态（阴影）：与 [draggingTonal] 一起只用于拖拽态。 */
    val draggingShadow: Dp = 8.dp

    /** 足迹拖拽状态（tonal）：与 [draggingShadow] 一起只用于拖拽态。 */
    val draggingTonal: Dp = 4.dp

    /** 普通内容边界的描边宽度（与 `contentBorder` 配对）。 */
    val borderWidth: Dp = 1.dp

    /** 高对比内容边界的描边宽度（与 `contentBorderStrong` 配对）。 */
    val borderWidthStrong: Dp = 1.5.dp
}

/**
 * 动效时长 token（毫秒），数值来自现状（审计 §9.5）。
 *
 * B4 只定义，不改任何 `tween` / `anim` 调用点；`MorphMs = 600` 与
 * `ReducedMorphMs = 180` 是已确认的首页 morph 例外，不用 `MotionScheme` 换算。
 */
object JustDiaryMotion {
    const val FastMs: Int = 120
    const val DefaultMs: Int = 220
    const val SlowMs: Int = 350
    const val MorphMs: Int = 600
    const val ReducedMorphMs: Int = 180
}

/**
 * 动效缓动 token，数值来自现状（审计 §9.5）。
 *
 * B4 只定义，不改动画调用点；不使用 `MotionScheme.expressive()`。
 */
object JustDiaryEasing {
    /** 大多数进入 / 定位。 */
    val Standard: Easing = FastOutSlowInEasing

    /** 下拉飞出 / 快速离开。 */
    val Exit: Easing = FastOutLinearInEasing

    /** 仅首页 morph 的 iOS 曲线 `(0.2, 0.75, 0.3, 1.0)`。 */
    val Morph: Easing = CubicBezierEasing(0.2f, 0.75f, 0.3f, 1f)

    /** 仅明确要求线性（reduce motion / debug）。 */
    val Linear: Easing = LinearEasing
}

/**
 * 命名语义字号（未缩放的**设计字号**）。
 *
 * ⚠️ **这一套是"内容层"的梯级**：编辑器段落、日历与自绘文本。
 * **M3 组件不用它** —— `MaterialTheme.typography` 的 15 个角色保持 Material
 * 官方字号（见 [justDiaryTypography]）。首轮把这张表挂到 M3 角色上，结果是
 * `titleLarge = 18`、`bodyLarge = 17`、`headlineSmall = 20`，顶栏 / 对话框 /
 * 输入框全都不是官方尺寸。
 *
 * **两个平台各按自己的规范**（已确认的产品决策）：
 *  - iOS 版按 **Apple HIG** 的语义梯级（Title1 28 / Title2 22 / Body 17 / Subheadline 15，
 *    见 `JustADiary/JustDiary/Views/Diary/RichTextEngine.swift:9`）；
 *  - Android 版按 **Material 3** 的角色（headlineMedium 28 / titleLarge 22 /
 *    bodyLarge 16 / bodyMedium 14）。
 *  两边因此**阅读排版不完全一致**，这是有意的：`content_json` 存的是**语义样式**
 *  （`title` / `heading` / `body` / `quote`），字号由各端在渲染时按自己的规范推导，
 *  所以 `.jdiary` 仍然双向互通（`app/src/test/resources/golden/` 的字节级断言不变）。
 *
 * 实际绘制字号由 [DynamicTypeMetrics.effectiveSp] 结合系统字体缩放算出，
 * **绝不使用本对象里的裸值直接绘制**（否则会忽略系统文字大小设置）。
 */
object TypeSize {
    /** 首页日历的月/年大标题。 */
    val display: Dp = 32.dp

    /** `PageHeader` 的页面标题。 */
    val pageTitle: Dp = 24.dp

    /** sheet 标题。 */
    val sheetTitle: Dp = 17.dp

    /** 卡片标题（阅读页的日期）。 */
    val cardTitle: Dp = 20.dp

    /** 紧凑头部胶囊里的标题（首页年月）。 */
    val headerTitle: Dp = 18.dp

    /** 足迹统计行里被强调的数字。 */
    val statValue: Dp = 18.dp

    /** 列表行/设置行的主文本。 */
    val rowTitle: Dp = 15.dp

    /** 设置行的说明第二行。 */
    val rowSub: Dp = 13.dp

    /** 设置行的尾部取值。 */
    val rowValue: Dp = 15.dp

    /** 卡片内的小节标题。 */
    val sectionTitle: Dp = 13.dp

    /** 芯片/胶囊标签。 */
    val chip: Dp = 14.dp

    /** 计数徽章。 */
    val badge: Dp = 12.dp

    /** 卡片标题下的时间与地点行。 */
    val meta: Dp = 13.dp

    /** 最次要的辅助文本。 */
    val caption: Dp = 12.dp

    // ---- 编辑器的语义段落梯级（title 28 / heading 22 / body 17 / quote 15）----

    /** 大标题 → M3 `headlineMedium`（28sp / 行高 36）。 */
    val editorTitle: Dp = 28.dp

    /** 小标题 → M3 `titleLarge`（22sp / 行高 28）。 */
    val editorHeading: Dp = 22.dp

    /** 正文 → M3 `bodyLarge`（16sp / 行高 24）。 */
    val editorBody: Dp = 16.dp

    /** 引用 → M3 `bodyMedium`（14sp / 行高 20）。 */
    val editorQuote: Dp = 14.dp

    /** 全部设计字号，从大到小。 */
    val ladder: List<Dp> = listOf(
        display, editorTitle, pageTitle, editorHeading, cardTitle,
        headerTitle, statValue, editorBody, 16.dp, rowTitle, editorQuote,
        chip, rowSub, rowValue, sectionTitle, meta, badge, caption, 11.dp,
    ).distinct().sortedDescending()
}

/**
 * 动态字体的缩放上限与解析。**逐字移植**自 iOS `DesignSystem.swift:107-220`
 * （`DynamicTypeMetrics`）。
 *
 * ## iOS 侧的做法与原因
 *
 * iOS 把每个设计字号归到**最接近的 Apple 文本样式**，再用 `UIFontMetrics` 取该样式的
 * 缩放值，最后按样式封顶。封顶是**有意的偏离**：Apple 的原始曲线在 AX5 会把 body 从
 * 17pt 推到约 53pt，而且涨得**比标题样式更快**，套到本项目的字号梯级上会出现层级倒挂
 * （15pt 正文比 22pt 标题还大）。上限对"最需要放大的小字号"给得最高，对本来就大的字号
 * 给得最低，从而在保留 Apple 曲线形状的同时让整条梯级保持单调。
 *
 * ## Android 的等价物
 *
 * Android 只有一个全局 `fontScale`，没有"每个文本样式一条曲线"。因此这里的规则是：
 *
 * ```
 * effectiveMultiplier(size, fontScale) = min(ceiling(size), max(1, fontScale))
 * ```
 *
 * - `fontScale = 1`（默认）→ 全部为 1，**默认外观与设计完全一致**；
 * - `fontScale` 取到 2.0 时，正好复现 iOS 在 AX5 的实测表
 *   （32→44.8、17→25.5、15→24 …），因为那些值就是各档的上限；
 * - 由于每档上限不同且 `min` 单调，缩放后梯级**永不倒挂**（由单测守住）。
 */
object DynamicTypeMetrics {

    /**
     * 各设计字号对应的 **Apple 文本样式**，按"最接近的默认字号"匹配
     * （`DesignSystem.swift:150-162`）。匹配默认字号意味着默认档下每个度量都返回原值。
     */
    fun appleTextStyle(designSize: Float): AppleTextStyle = when {
        designSize >= 34f -> AppleTextStyle.LargeTitle
        designSize >= 28f -> AppleTextStyle.Title1
        designSize >= 22f -> AppleTextStyle.Title2
        designSize >= 20f -> AppleTextStyle.Title3
        designSize >= 17f -> AppleTextStyle.Body
        designSize >= 16f -> AppleTextStyle.Callout
        designSize >= 15f -> AppleTextStyle.Subheadline
        designSize >= 13f -> AppleTextStyle.Footnote
        designSize >= 12f -> AppleTextStyle.Caption1
        else -> AppleTextStyle.Caption2
    }

    /** 各 Apple 文本样式的增长上限（`DesignSystem.swift:124-136`，逐字）。 */
    fun ceiling(style: AppleTextStyle): Float = when (style) {
        AppleTextStyle.LargeTitle -> 1.35f
        AppleTextStyle.Title1 -> 1.40f
        AppleTextStyle.Title2, AppleTextStyle.Title3 -> 1.45f
        AppleTextStyle.Body -> 1.50f
        AppleTextStyle.Callout -> 1.55f
        AppleTextStyle.Subheadline -> 1.60f
        AppleTextStyle.Footnote -> 1.65f
        AppleTextStyle.Caption1 -> 1.70f
        AppleTextStyle.Caption2 -> 1.75f
    }

    /** 设计字号对应的增长上限。 */
    fun ceilingForSize(designSize: Float): Float = ceiling(appleTextStyle(designSize))

    /**
     * 该设计字号在当前系统字体缩放下的**有效倍率**。
     *
     * 见类注释里的公式；[fontScale] 必须是正的，异常值按 1 处理。
     */
    fun effectiveMultiplier(designSize: Float, fontScale: Float): Float {
        val scale = if (fontScale.isFinite() && fontScale > 0f) fontScale else 1f
        return minOf(ceilingForSize(designSize), maxOf(1f, scale))
    }

    /**
     * 直接可用于绘制的 `sp`。
     *
     * Compose 会对 `sp` **自动乘一次 fontScale**，所以这里先把系统缩放除掉，
     * 让最终绘制值恰好等于 `designSize × min(ceiling, fontScale)`。
     */
    fun effectiveSp(designSize: Dp, fontScale: Float): TextUnit {
        val scale = if (fontScale.isFinite() && fontScale > 0f) fontScale else 1f
        val multiplier = effectiveMultiplier(designSize.value, scale)
        return (designSize.value * multiplier / scale).sp
    }

    /**
     * 日历专用：**半速**缩放（`DesignSystem.swift:214-219`）。
     *
     * 日历格子尺寸由屏幕决定，日号不能跟随完整曲线，否则会挤出格子。
     */
    fun calendarMultiplier(fontScale: Float): Float {
        val bodyLike = effectiveMultiplier(15f, fontScale)
        return 1f + (bodyLike - 1f) * 0.5f
    }

    /** 半速的 `sp`（同样先除掉 Compose 的自动缩放）。 */
    fun calendarSp(designSize: Dp, fontScale: Float): TextUnit {
        val scale = if (fontScale.isFinite() && fontScale > 0f) fontScale else 1f
        return (designSize.value * calendarMultiplier(scale) / scale).sp
    }

}

/** iOS `UIFont.TextStyle` 里本设计用到的子集。 */
enum class AppleTextStyle {
    LargeTitle,
    Title1,
    Title2,
    Title3,
    Body,
    Callout,
    Subheadline,
    Footnote,
    Caption1,
    Caption2,
}
