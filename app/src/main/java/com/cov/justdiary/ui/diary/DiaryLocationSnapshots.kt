package com.cov.justdiary.ui.diary

import com.cov.justdiary.model.EditBlock
import com.cov.justdiary.model.LocPrecision
import com.cov.justdiary.model.LocRegion
import com.cov.justdiary.service.LocationRules

/** 片段自己的地区列（编辑态重建快照、分享重建地址都用它）。 */
internal fun regionOf(block: EditBlock): LocRegion = LocRegion(
    country = block.country,
    countryCode = block.countryCode,
    region1 = block.region1,
    region2 = block.region2,
    region3 = block.region3,
    locQuality = block.locQuality,
)

/** 从库里的片段重建一份只读位置快照；没有位置时返回 null。 */
internal fun locationSnapshotOf(block: EditBlock): LocationRules.LocationSnapshot? {
    val displayPrecision = block.locPrecision.ifEmpty { LocPrecision.none }
    if (block.locText.isEmpty() && block.recordedLocText.isEmpty() &&
        displayPrecision == LocPrecision.none
    ) {
        return null
    }
    // v4 之前的老行没有 recorded_*：把显示值当作记录值（无法还原更细的原文）。
    val recordedPrecision = block.recordedLocPrecision
        .takeIf { it.isNotEmpty() && it != LocPrecision.none }
        ?: displayPrecision
    val recordedText = block.recordedLocText.ifEmpty { block.locText }
    // 用库里的地点名/街道 + 地区列重建 placemark，这样编辑态切换街道时还能拼出地址。
    val placemark = if (
        block.placeName.isNotEmpty() || block.thoroughfare.isNotEmpty() || block.region3.isNotEmpty()
    ) {
        com.cov.justdiary.service.PlacemarkText(
            name = block.placeName,
            thoroughfare = block.thoroughfare,
            subLocality = block.region3,
            locality = block.region2,
            administrativeArea = block.region1,
            country = block.country,
            isoCountryCode = block.countryCode,
        )
    } else {
        null
    }
    return LocationRules.LocationSnapshot(
        latitude = block.latitude,
        longitude = block.longitude,
        locText = block.locText,
        locPrecision = displayPrecision,
        region = regionOf(block),
        maxPrecision = recordedPrecision,
        placemark = placemark,
        recordedPrecision = recordedPrecision,
        recordedText = recordedText,
    )
}
