package com.cov.justdiary.service

import com.cov.justdiary.data.DiaryRepository
import com.cov.justdiary.model.LocPrecision
import com.cov.justdiary.model.LocQuality

/**
 * iOS `ReverseGeocoder.reverse(_:)` 的返回结构。
 *
 * 与 [PlacemarkText] 的区别：这个只保留**能落库的列**（`country/country_code/region1..3`），
 * 因为回填路径不需要拼地址文本。
 */
data class ReversePlacemark(
    val country: String,
    val countryCode: String,
    val region1: String,
    val region2: String,
    val region3: String,
)

/**
 * 历史片段的地区列回填。移植自 iOS `DiaryRepository.backfillBlockRegions()` +
 * `ReverseGeocoder`（`DiaryRepository.swift:804-869`、`1011-1028`）。
 *
 * 用途：把历史片段里已经存了经纬度、但 `region3` 为空的记录补齐。保留已有地区列，
 * 让旧记录也能按当前分享精度显示区县。
 *
 * ## ⚠️ 一条容易漏掉的差异
 *
 * iOS 的**回填**路径与**记录新位置**路径对 `region1` 的定义**并不相同**：
 *
 * | 路径 | region1 |
 * | --- | --- |
 * | 记录新位置（`LocationResolver.resolve`） | `administrativeArea ?? ""` |
 * | 回填（`ReverseGeocoder.reverse`） | `administrativeArea ?? subAdministrativeArea ?? ""` |
 *
 * 这里按"逐路径复刻"处理，以保证同一份数据在两端回填出同样的列值
 * （属于 [RegionBackfiller] 的既有行为，不是这里新引入的偏差）。
 *
 * ## 幂等与放弃策略
 *
 * - 更新语句带 `AND region1 = ''`，重复执行不会覆盖已有值；
 * - 反地理编码失败的 id 记入跳过名单（[SettingsStore.markRegionGeocodeSkipped]，上限 2000），
 *   避免每次开屏都重试同一批失败项；
 * - 每轮只处理 [BATCH_LIMIT] 条（与 iOS 的 `limit: 30` 一致）。
 */
object RegionBackfiller {

    /** 每轮回填上限（iOS 为 `limit: 30`）。 */
    const val BATCH_LIMIT: Int = 30

    /**
     * 反地理编码结果 → 落库列（iOS `ReverseGeocoder.reverse` 的字段映射）。
     *
     * 新记录路径已统一为：有 `locality` 就保留 `subLocality`，不依赖
     * `subAdministrativeArea` 是否存在。
     */
    fun reversePlacemark(placemark: PlacemarkText?): ReversePlacemark? {
        if (placemark == null) return null
        // 与实时记录共用同一套地区映射：Android 的 subAdminArea 既可能是市也可能是区县，
        // 不能再把 subAdminArea 无条件当成 region2。v4 修复也依赖这里覆盖旧数据。
        val region = LocationRules.regionFromLivePlacemark(placemark, LocQuality.precise)
        return ReversePlacemark(
            country = region.country,
            countryCode = region.countryCode,
            region1 = region.region1,
            region2 = region.region2,
            region3 = region.region3,
        )
    }

    /**
     * 执行一轮回填。
     *
     * @param reverseGeocode 经纬度 → 反地理编码结果；返回 null 视为失败
     * @return 成功回填的条数
     */
    suspend fun run(
        repository: DiaryRepository,
        reverseGeocode: suspend (latitude: Double, longitude: Double) -> PlacemarkText?,
    ): Int {
        val pending = repository.blocksNeedingRegionBackfill(BATCH_LIMIT)
        if (pending.isEmpty()) return 0

        var updated = 0
        val failed = mutableListOf<Long>()
        for (row in pending) {
            val placemark = reverseGeocode(row.latitude, row.longitude)
            val place = reversePlacemark(placemark)
            if (place == null || placemark == null) {
                failed.add(row.id)
                continue
            }
            // 老行如果有 precise 质量，说明当时是精确授权：按新规则把记录档补成 exact，
            // 这样旧日记也能在编辑菜单里重新选「精确位置」。显示列 loc_text/loc_precision 不动。
            val precise = row.locQuality == LocQuality.precise
            // 旧行已经记录过 exact/street 时保留原记录原文，避免"修复地区"顺手改掉历史地点名。
            val alreadyRecorded = (row.recordedLocPrecision == LocPrecision.exact ||
                row.recordedLocPrecision == LocPrecision.street) && row.recordedLocText.isNotEmpty()
            val recordPrecision = if (precise && !alreadyRecorded) LocPrecision.exact else ""
            val region = com.cov.justdiary.model.LocRegion(
                country = place.country,
                countryCode = place.countryCode,
                region1 = place.region1,
                region2 = place.region2,
                region3 = place.region3,
                locQuality = row.locQuality,
            )
            val recordedText = if (recordPrecision == LocPrecision.exact) {
                LocationResolver.textFromPlacemark(placemark, LocPrecision.exact)
                    .ifEmpty { LocationResolver.textFromRegion(region, LocPrecision.exact) }
            } else {
                ""
            }
            repository.repairBlockRegions(
                id = row.id,
                country = place.country,
                countryCode = place.countryCode,
                region1 = place.region1,
                region2 = place.region2,
                region3 = place.region3,
                locQuality = row.locQuality,
                placeName = placemark.name,
                thoroughfare = placemark.thoroughfare,
                recordedLocText = recordedText,
                recordedLocPrecision = recordPrecision,
            )
            updated++
        }
        if (failed.isNotEmpty()) repository.markRegionGeocodeSkipped(failed)
        Log.location.i("地区回填：成功 $updated 条，放弃 ${failed.size} 条")
        return updated
    }
}
