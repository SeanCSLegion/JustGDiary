package com.cov.justdiary.ui.components

import com.cov.justdiary.model.ContentFlatten
import com.cov.justdiary.model.ContentLocation
import com.cov.justdiary.model.ContentPart
import com.cov.justdiary.model.ContentPartStyle
import com.cov.justdiary.model.CardImage
import com.cov.justdiary.service.SearchUtil
import kotlin.math.max
import kotlin.math.min

/**
 * 阅读视图的渲染模型与在篇内搜索。纯逻辑，可在 JVM 上断言。
 *
 * 对应 iOS 的两处：
 * - `Views/Diary/ReadTextView.swift`（用 `PartsCodec.attributedString` 建富文本 +
 *   `SearchUtil.highlightSegments` 做高亮 + 附件区用于待办点选与图片点击）；
 * - `Views/Diary/MediaViews.swift:25` 与 `RichTextEngine.swift:677-680` 的图片显示尺寸规则。
 *
 * Android 侧不再用一个"大 TextView"，而是把每个段落渲染成一个 Compose 组件
 * （[PartRender] 的三种形态），因此这里的职责是**把 `content_json` 变成可直接渲染的模型**。
 */
object ReadLayout {

    /** 插入编辑器时的宽度规则（`RichTextEngine.swift:677-680`）。 */
    const val INSERT_MAX_WIDTH = 343.0
    const val INSERT_SIDE_MARGIN = 24.0

    /** 图片尺寸的两条下限：宽 ≥ 60dp、可点击单图高 ≥ 48dp（Material 最小触控目标）。 */
    const val IMAGE_MIN_WIDTH = 60.0
    const val IMAGE_MIN_HEIGHT = 48.0

    /** 图片上下各留 10dp（iOS `EditorDesignSize.imageSpacing = 17 × 0.6`）。 */
    const val IMAGE_SPACING = 10.0

    /** 多图卡单页最大正方形边长、图间距与单页宽度比例（编辑/阅读/首页共用）。 */
    const val GALLERY_MAX_ITEM = 280.0
    const val GALLERY_PAGE_SPACING = 8.0
    const val GALLERY_ITEM_RATIO = 0.86

    /** 缺少 `w`/`h` 时的兜底宽高比（高 / 宽）。 */
    const val IMAGE_FALLBACK_RATIO = 0.75

    /**
     * 正文列宽上限（阅读 = 编辑）。
     *
     * `min(660, 宽 − 32)` 居中；阅读与编辑使用同一列宽，切换模式时文字不横跳。
     */
    const val CONTENT_MAX_WIDTH = 660.0

    /** 页面左右内边距（公式里的那 32）。 */
    const val PAGE_PADDING = 16.0

    // ------------------------------------------------------------------ 图片尺寸

    /**
     * 卡片内联图片的显示宽度 = **正文列宽**（规范 §2.6）。
     *
     * 与 iOS 的区别：iOS 的阅读图还有 `343` 的硬上限（那是按旧版列宽定的），
     * 规范 v3 把它去掉了 —— 图宽跟着列宽走，只有 60dp 的下限。
     */
    fun imageDisplayWidth(availableWidth: Double): Double =
        max(IMAGE_MIN_WIDTH, availableWidth)

    /** 插入图片时的宽度（编辑器用）。 */
    fun imageInsertWidth(availableWidth: Double): Double =
        max(1.0, min(availableWidth - INSERT_SIDE_MARGIN, INSERT_MAX_WIDTH))

    /** 图片的显示宽高比（高 / 宽）。 */
    fun imageRatio(part: ContentPart): Double {
        val w = part.w ?: 0.0
        val h = part.h ?: 0.0
        return if (w > 0 && h > 0) h / w else IMAGE_FALLBACK_RATIO
    }

    /** 图片的显示高度：`max(48, ratio × 显示宽)`。 */
    fun imageDisplayHeight(part: ContentPart, displayWidth: Double): Double =
        max(IMAGE_MIN_HEIGHT, imageRatio(part) * displayWidth)

    // ------------------------------------------------------------------ 渲染模型

    /** 一个段落渲染成什么。 */
    sealed interface PartRender {
        /** 一个带样式的段落（大标题/小标题/正文/引用）。 */
        data class Paragraph(
            val style: String,
            val text: String,
            val spans: List<Span>,
            val alignCenter: Boolean,
        ) : PartRender

        /** 列表或待办：逐项渲染，待办带勾选状态。 */
        data class Items(
            val style: String,
            val items: List<String>,
            val done: List<Boolean>,
        ) : PartRender {
            val isTodo: Boolean get() = style == ContentPartStyle.todo
        }

        /** 内联图片。 */
        data class Image(
            val src: String,
            val width: Double?,
            val height: Double?,
        ) : PartRender

        /** 地点卡（2.0 起地点是正文内容）。 */
        data class Location(val location: ContentLocation) : PartRender

        /** 多图卡：一次插入的多张图，阅读态横向滑动查看。 */
        data class Gallery(val images: List<CardImage>) : PartRender
    }

    /**
     * 一个渲染单元：`index` 是它在 `parts` 里的**起始下标**（搜索 / 待办回写用）。
     *
     * 连续的 image 段会合并成一个 [PartRender.Gallery]，因此渲染单元数可能少于段数；
     * 地点 / 文本 / 列表仍是一段一个单元。
     */
    data class RenderedPart(val index: Int, val render: PartRender)

    /** 一段同格式的文本（粗体/斜体/删除线/下划线）。 */
    data class Span(
        val text: String,
        val bold: Boolean,
        val italic: Boolean,
        val strike: Boolean,
        val underline: Boolean,
    )

    /**
     * 把 `content_json` 解析出来的段落映射成渲染模型。
     *
     * 未开启的行内样式在解码时已经是 `null`（见 `ContentFlatten`），这里统一归一为 `false`。
     */
    fun renderModel(parts: List<ContentPart>): List<PartRender> = parts.mapNotNull { part ->
        when (part.style) {
            ContentPartStyle.image -> part.src?.takeIf { it.isNotEmpty() }?.let {
                PartRender.Image(src = it, width = part.w, height = part.h)
            }

            ContentPartStyle.location -> part.location?.let { PartRender.Location(it) }

            ContentPartStyle.list, ContentPartStyle.todo -> {
                val items = part.items.orEmpty()
                if (items.isEmpty()) {
                    null
                } else {
                    PartRender.Items(
                        style = part.style,
                        items = items,
                        done = part.done.orEmpty(),
                    )
                }
            }

            else -> {
                val runs = part.runs
                val spans = if (!runs.isNullOrEmpty()) {
                    runs.map { run ->
                        Span(
                            text = run.text,
                            bold = run.bold == true,
                            italic = run.italic == true,
                            strike = run.strike == true,
                            underline = run.underline == true,
                        )
                    }
                } else {
                    part.text?.let { listOf(Span(it, false, false, false, false)) }.orEmpty()
                }
                if (spans.isEmpty()) {
                    null
                } else {
                    PartRender.Paragraph(
                        style = part.style,
                        text = spans.joinToString(separator = "") { it.text },
                        spans = spans,
                        alignCenter = part.align == "center",
                    )
                }
            }
        }
    }

    /**
     * 阅读态的渲染单元：把**连续的 image 段**合成一张多图卡。
     *
     * 单图仍是 [PartRender.Image]（保持 2.0 的整宽显示与既有测试口径）；
     * 多图才变成 [PartRender.Gallery]。`index` 保留首段的原始下标，页内搜索
     * 与待办回写因此不会因为合并而错位（图片段本来就不参与这两件事）。
     */
    fun renderGroups(parts: List<ContentPart>): List<RenderedPart> {
        val result = mutableListOf<RenderedPart>()
        var index = 0
        while (index < parts.size) {
            val part = parts[index]
            if (part.style == ContentPartStyle.image) {
                val groupStart = index
                val images = mutableListOf<CardImage>()
                while (index < parts.size && parts[index].style == ContentPartStyle.image) {
                    val imagePart = parts[index]
                    imagePart.src?.takeIf { it.isNotEmpty() }?.let { src ->
                        images.add(CardImage(src, imagePart.w, imagePart.h))
                    }
                    index += 1
                }
                when (images.size) {
                    0 -> Unit
                    1 -> result.add(RenderedPart(groupStart, PartRender.Image(
                        src = images[0].src,
                        width = images[0].width,
                        height = images[0].height,
                    )))
                    else -> result.add(RenderedPart(groupStart, PartRender.Gallery(images)))
                }
                continue
            }
            renderModel(listOf(part)).firstOrNull()?.let { render ->
                result.add(RenderedPart(index, render))
            }
            index += 1
        }
        return result
    }

    /** 段落的纯文本（供搜索与高亮）。 */
    fun plainText(part: ContentPart): String = ContentFlatten.flattenPart(part)

    /** 段落内的高亮分段（`ReadTextView.applyHighlight` 的等价物）。 */
    fun highlight(part: ContentPart, keyword: String): List<SearchUtil.Segment> {
        val text = plainText(part)
        if (keyword.isBlank() || text.isEmpty()) return listOf(SearchUtil.Segment(text, false))
        return SearchUtil.highlightSegments(text, keyword)
    }
}
