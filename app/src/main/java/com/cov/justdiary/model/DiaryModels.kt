package com.cov.justdiary.model

/** 一天一条日记。对应 iOS `DiaryModels.swift` 的 `DiaryRecord`。 */
data class DiaryRecord(
    val id: Long,
    val dayKey: String,
    val summary: String,
    val searchText: String,
    val createdUtc: Long,
    val updatedUtc: Long,
)

/**
 * 一条日记里的一个片段。2.0 的 `edit_block` 只有这些字段 —— 地点已经进入
 * `content_json` 的 `location` 段，不再有地点列。
 */
data class EditBlock(
    val id: Long,
    val diaryId: Long,
    val startTimeUtc: Long,
    val contentJson: String,
    val searchText: String,
    val createdUtc: Long,
    val updatedUtc: Long,
)

/** 搜索结果里的一条。 */
data class SearchResultItem(
    val id: Long,
    val dayKey: String,
    val summary: String,
    val snippet: String,
    val updatedUtc: Long,
)

/** 搜索结果一页。`total = -1` 表示库还没准备好。 */
data class SearchPageResult(
    val items: List<SearchResultItem>,
    val hasMore: Boolean,
    val total: Int,
)

/**
 * 地点显示精度档位。字符串会落库（`ContentLocation.recordedPrecision` /
 * `displayPrecision`），因此是稳定值。
 */
object LocPrecision {
    const val none = "none"
    const val province = "province"
    const val city = "city"
    const val district = "district"
    const val street = "street"
    const val exact = "exact"

    /** 由细到粗：索引越大越粗。 */
    val all: List<String> = listOf(exact, street, district, city, province)

    /** 在梯子上的位置：0 = 最细。未知值 / `none` 按"最粗"处理，坏数据往安全一侧倒。 */
    fun rank(precision: String): Int {
        val index = all.indexOf(precision)
        return if (index >= 0) index else all.size
    }

    /** 两个级别里**更粗**的那个。 */
    fun coarser(a: String, b: String): String = if (rank(a) >= rank(b)) a else b

    /** 是否为可用的显示档位（`none` 与未知值返回 false）。 */
    fun isLevel(precision: String): Boolean = all.contains(precision)
}
