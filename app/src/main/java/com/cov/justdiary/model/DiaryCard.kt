package com.cov.justdiary.model

/**
 * 正文里的一张**卡片**（地点 / 图片）。
 *
 * 卡片在持久化层仍然是普通的 [ContentPart]：地点是 `style=location`，
 * 一组图片是连续的多个 `style=image`。这里只是编辑与渲染层的抽象 ——
 * 编辑器把一张卡当成**独立的一行**，阅读/分享仍把它当成日记块里的一段内容。
 *
 * 新增卡片类型时：
 * 1. 在这里加一个 [DiaryCard] 子类（或复用 [Images]）；
 * 2. 在 `EditorPartsCodec` 里加 `ContentPart` ↔ 卡片的映射；
 * 3. 在 `SpannableEncoder` 里给它一个 `EditorCardSpan`；
 * 4. 阅读态在 `ReadLayout` 里加一个 `PartRender` 分支。
 *
 * 这样卡片类型、持久化形态和点击/长按行为各自只有一处落点，不会散落在编辑器的
 * 行操作里。
 */
sealed interface DiaryCard {
    val kind: CardKind

    /** 地点卡：卡片数据就是 `content_json` 里的 `ContentLocation`。 */
    data class Location(val location: ContentLocation) : DiaryCard {
        override val kind: CardKind get() = CardKind.Location
    }

    /**
     * 图片卡：一次插入的 1..N 张图片。
     *
     * 落库时**一张图片一个 `style=image` 段**（与 iOS 的格式完全一致）；
     * 读取时连续的 image 段会重新合成一张图片卡，因此备份/跨端都没有新字段。
     */
    data class Images(val images: List<CardImage>) : DiaryCard {
        override val kind: CardKind get() = CardKind.Images
    }
}

/** 卡片里的一张图片（`src` 为 `images/<name>`）。 */
data class CardImage(
    val src: String,
    val width: Double? = null,
    val height: Double? = null,
)

/** 卡片类型；用于点击/长按的**按类型分派**，避免 UI 层做 `is Xxx` 的链式判断。 */
enum class CardKind { Location, Images }

/** `ContentPart` ↔ [DiaryCard] 的纯映射（读入侧把连续的图片段合成一张卡）。 */
object DiaryCards {

    /** 一个段落如果是卡片，返回它；图片段只取本段这一张（调用方负责合并连续段）。 */
    fun fromPart(part: ContentPart): DiaryCard? = when (part.style) {
        ContentPartStyle.location -> part.location?.let(DiaryCard::Location)
        ContentPartStyle.image -> part.src?.takeIf { it.isNotEmpty() }?.let {
            DiaryCard.Images(listOf(CardImage(it, part.w, part.h)))
        }
        else -> null
    }

    /** 一张图片卡落库成几个 `style=image` 段（顺序保持不变）。 */
    fun imageParts(card: DiaryCard.Images): List<ContentPart> = card.images.map { image ->
        ContentPart(
            style = ContentPartStyle.image,
            src = image.src,
            w = image.width,
            h = image.height,
        )
    }
}
