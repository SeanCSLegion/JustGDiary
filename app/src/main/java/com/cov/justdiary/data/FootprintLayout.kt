package com.cov.justdiary.data

import kotlinx.serialization.Serializable

/** 足迹 dashboard 的卡片目录。 */
@Serializable
enum class FootprintCardId { Overview, Streak, TimeOfDay, Weekday, Monthly, MonthlyBest }

/**
 * 一张卡的布局配置。
 *
 * `width` 只能是 2 / 4（4 列网格的 span），`height` 是 2 / 4 个高度单位；
 * 具体合法组合由 [FootprintLayoutDefaults.allowedSizes] 声明。
 */
@Serializable
data class FootprintCardConfig(
    val id: FootprintCardId,
    val visible: Boolean = true,
    val width: Int = 4,
    val height: Int = 2,
)

@Serializable
data class FootprintLayout(
    val version: Int = 1,
    val cards: List<FootprintCardConfig>,
) {
    fun config(id: FootprintCardId): FootprintCardConfig? = cards.firstOrNull { it.id == id }
    fun visibleCards(): List<FootprintCardConfig> = cards.filter { it.visible }
}

/**
 * 默认布局与全部布局操作的纯函数。
 *
 * 读取时做 [sanitize]：未知 id 丢掉、重复 id 只留第一次、缺的卡片补到末尾、
 * 非法尺寸回退默认、至少保留一张可见卡。
 */
object FootprintLayoutDefaults {

    val DEFAULT: FootprintLayout = FootprintLayout(
        cards = listOf(
            // 默认顺序按 4 列网格成对排布：每一行内卡片高度一致，
            // 不留孤立半行或大块空洞（两列短卡成对、两列高卡成对、整行卡独占）。
            FootprintCardConfig(FootprintCardId.Overview, width = 4, height = 2),
            FootprintCardConfig(FootprintCardId.Streak, width = 2, height = 2),
            FootprintCardConfig(FootprintCardId.MonthlyBest, width = 2, height = 2),
            FootprintCardConfig(FootprintCardId.TimeOfDay, width = 2, height = 4),
            FootprintCardConfig(FootprintCardId.Weekday, width = 2, height = 4),
            FootprintCardConfig(FootprintCardId.Monthly, width = 4, height = 4),
        ),
    )

    /** 目录顺序（自定义面板按它补齐缺失卡片）。 */
    val ORDER: List<FootprintCardId> = FootprintCardId.entries.toList()

    /** 每张卡允许的尺寸；第一个是默认尺寸。 */
    fun allowedSizes(id: FootprintCardId): List<Pair<Int, Int>> = when (id) {
        FootprintCardId.Overview -> listOf(4 to 2, 4 to 4)
        FootprintCardId.Streak -> listOf(2 to 2, 2 to 4)
        FootprintCardId.TimeOfDay -> listOf(2 to 4, 2 to 2, 4 to 4)
        FootprintCardId.Weekday -> listOf(2 to 4, 2 to 2, 4 to 4)
        FootprintCardId.Monthly -> listOf(4 to 4, 2 to 4)
        FootprintCardId.MonthlyBest -> listOf(2 to 2, 2 to 4)
    }

    fun defaultSize(id: FootprintCardId): Pair<Int, Int> = allowedSizes(id).first()

    fun sanitize(layout: FootprintLayout?): FootprintLayout {
        if (layout == null) return DEFAULT
        val seen = mutableSetOf<FootprintCardId>()
        val cards = mutableListOf<FootprintCardConfig>()
        layout.cards.forEach { raw ->
            if (raw.id in seen) return@forEach
            seen += raw.id
            val allowed = allowedSizes(raw.id)
            val size = allowed.firstOrNull { it.first == raw.width && it.second == raw.height }
                ?: defaultSize(raw.id)
            cards += FootprintCardConfig(
                id = raw.id,
                visible = raw.visible,
                width = size.first,
                height = size.second,
            )
        }
        ORDER.forEach { id ->
            if (id !in seen) {
                val size = defaultSize(id)
                cards += FootprintCardConfig(id, visible = true, width = size.first, height = size.second)
            }
        }
        if (cards.none { it.visible }) {
            val overview = cards.indexOfFirst { it.id == FootprintCardId.Overview }.coerceAtLeast(0)
            cards[overview] = cards[overview].copy(visible = true)
        }
        return FootprintLayout(cards = cards)
    }

    fun toggle(layout: FootprintLayout, id: FootprintCardId): FootprintLayout {
        val toggled = layout.copy(
            cards = layout.cards.map { if (it.id == id) it.copy(visible = !it.visible) else it },
        )
        return sanitize(toggled)
    }

    fun setSize(layout: FootprintLayout, id: FootprintCardId, width: Int, height: Int): FootprintLayout {
        if (allowedSizes(id).none { it.first == width && it.second == height }) return layout
        return layout.copy(
            cards = layout.cards.map {
                if (it.id == id) it.copy(width = width, height = height) else it
            },
        )
    }

    /** 上移 / 下移一位（无障碍主路径，不做拖拽）。 */
    fun move(layout: FootprintLayout, id: FootprintCardId, delta: Int): FootprintLayout {
        val index = layout.cards.indexOfFirst { it.id == id }
        if (index < 0) return layout
        val target = (index + delta).coerceIn(0, layout.cards.lastIndex)
        if (target == index) return layout
        val cards = layout.cards.toMutableList()
        val item = cards.removeAt(index)
        cards.add(target, item)
        return layout.copy(cards = cards)
    }

    /**
     * 拖拽排序：把 [id] 移到 [targetId] 当前的槽位。
     *
     * 往原列表**目标的原下标**插入（不是交换）：向下拖时落在目标之后，向上拖时落在目标之前，
     * 与「拖到某张卡上」的直觉一致。隐藏卡也留在 [cards] 里，只是不参与页面的可见顺序；
     * 它们原本占的相对槽位不变，可见卡片在自己之间重排。
     */
    fun moveTo(layout: FootprintLayout, id: FootprintCardId, targetId: FootprintCardId): FootprintLayout {
        if (id == targetId) return layout
        val from = layout.cards.indexOfFirst { it.id == id }
        val target = layout.cards.indexOfFirst { it.id == targetId }
        if (from < 0 || target < 0) return layout
        val cards = layout.cards.toMutableList()
        val moving = cards.removeAt(from)
        cards.add(target.coerceIn(0, cards.size), moving)
        return layout.copy(cards = cards)
    }

    fun reset(): FootprintLayout = DEFAULT
}
