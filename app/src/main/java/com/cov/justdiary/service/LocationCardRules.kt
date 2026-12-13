package com.cov.justdiary.service

import com.cov.justdiary.model.ContentLocation
import com.cov.justdiary.model.LocPrecision
import java.util.Locale

/**
 * 地点卡的记录/显示规则（纯函数）。
 *
 * ## 两条必须守住的语义
 *
 * 1. **记录档只由权限决定**：精确授权 → `exact`，大致授权 → `city`。之后用户改
 *    「显示精度」只改 `displayPrecision`，绝不覆盖坐标、地区、`recordedText`。
 * 2. **显示只能更粗**：默认档 / 上次选择先夹到"不细于记录档"，再落到实际有字段可表达的档。
 *    例如记录档是 `city` 就永远给不出 `district` / `exact`。
 *
 * 3. **文案与精度同源**：卡片、阅读页、首页、分享长图、分享文字都调用 [textFor]，
 *    不存在"一处精确一处降级"。
 */
object LocationCardRules {

    const val SEPARATOR = " · "

    // ------------------------------------------------------------------ 构造

    /**
     * 由一次定位 + 反地理编码构造地点卡；地址为空时返回 null（不插入半张卡）。
     *
     * @param preferred 设置里记住的显示档（`default_loc_precision`）；只作为默认显示。
     */
    fun build(
        fix: LocationFix,
        placemark: PlacemarkText?,
        precise: Boolean,
        preferred: String,
        capturedAtUtc: Long = System.currentTimeMillis(),
    ): ContentLocation? {
        if (placemark == null) return null
        val recordedPrecision = if (precise) LocPrecision.exact else LocPrecision.city
        var card = ContentLocation(
            accuracyMeters = fix.accuracy.toDouble().takeIf { it > 0.0 },
            capturedAtUtc = capturedAtUtc,
            country = placemark.country,
            countryCode = placemark.isoCountryCode,
            displayPrecision = recordedPrecision,
            latitude = fix.latitude,
            longitude = fix.longitude,
            placeName = placemark.name,
            recordedPrecision = recordedPrecision,
            recordedText = "",
            region1 = placemark.administrativeArea,
            region2 = placemark.locality.ifEmpty { placemark.subAdministrativeArea },
            region3 = districtOf(placemark),
            thoroughfare = placemark.thoroughfare,
        )
        val recordedText = textFor(card, recordedPrecision)
        if (recordedText.isBlank()) return null
        card = card.copy(recordedText = recordedText)
        val display = clampPrecision(card, preferred)
        card = card.copy(displayPrecision = display)
        return card.takeIf { displayText(it).isNotBlank() }
    }

    /**
     * 地区三级在 Android 上的映射：
     * - `subAdminArea` 既可能是市也可能是区县/郡，因此 `region2` 优先 `locality`；
     * - `region3` 才从 `subLocality` / 与市不同的 `subAdminArea` 里取。
     */
    private fun districtOf(placemark: PlacemarkText): String {
        val admin = placemark.administrativeArea
        val locality = placemark.locality
        val subAdmin = placemark.subAdministrativeArea
        val subLocality = placemark.subLocality
        val region2 = locality.ifEmpty { subAdmin }
        return when {
            subLocality.isNotEmpty() && subLocality != region2 -> subLocality
            subAdmin.isNotEmpty() && subAdmin != region2 && subAdmin != admin -> subAdmin
            else -> ""
        }
    }

    // ------------------------------------------------------------------ 显示档

    /**
     * 这张卡实际能表达的显示档（由细到粗）。
     *
     * 结果永远不细于记录档；`province` 在有国家/省字段时作为保底。
     */
    fun availableLevels(card: ContentLocation): List<String> {
        val recorded = card.recordedPrecision.takeIf(LocPrecision::isLevel) ?: LocPrecision.province
        val levels = mutableSetOf<String>()
        when (recorded) {
            LocPrecision.exact -> {
                levels += LocPrecision.exact
                if (card.thoroughfare.isNotEmpty()) levels += LocPrecision.street
            }

            LocPrecision.street -> levels += LocPrecision.street
            else -> levels += LocPrecision.city
        }
        if (card.region3.isNotEmpty()) levels += LocPrecision.district
        if (card.region2.isNotEmpty()) levels += LocPrecision.city
        if (card.region1.isNotEmpty() || card.country.isNotEmpty()) levels += LocPrecision.province
        val filtered = LocPrecision.all.filter {
            it in levels && LocPrecision.rank(it) >= LocPrecision.rank(recorded)
        }
        return filtered.ifEmpty { listOf(recorded) }
    }

    /** 把 [preferred] 夹到这张卡可表达的档位（结果不会比记录档更细）。 */
    fun clampPrecision(card: ContentLocation, preferred: String): String {
        val available = availableLevels(card)
        val requested = preferred.takeIf(LocPrecision::isLevel)
            ?: card.recordedPrecision.takeIf(LocPrecision::isLevel)
            ?: LocPrecision.province
        val capped = LocPrecision.coarser(requested, card.recordedPrecision)
        return available.firstOrNull { LocPrecision.rank(it) >= LocPrecision.rank(capped) }
            ?: available.last()
    }

    /** 用户点选显示档：只改 `displayPrecision`。 */
    fun withDisplayPrecision(card: ContentLocation, precision: String): ContentLocation =
        card.copy(displayPrecision = clampPrecision(card, precision))

    /**
     * 点一下地点卡时的下一档：在**这张卡可表达的档位**里按"细 → 粗"循环。
     *
     * 只改 `displayPrecision`，坐标/地区/原文一律不动。只有一档时返回原值。
     */
    fun nextDisplayPrecision(card: ContentLocation): String {
        val available = availableLevels(card)
        if (available.size <= 1) return available.firstOrNull() ?: effectiveDisplayPrecision(card)
        val current = effectiveDisplayPrecision(card)
        val index = available.indexOf(current)
        return available[if (index < 0) 0 else (index + 1) % available.size]
    }

    /** 点地点卡：切到下一档显示精度。 */
    fun cycleDisplayPrecision(card: ContentLocation): ContentLocation =
        withDisplayPrecision(card, nextDisplayPrecision(card))

    /** 卡片当前应显示的文字。 */
    fun displayText(card: ContentLocation): String {
        val display = textFor(card, effectiveDisplayPrecision(card))
        if (display.isNotEmpty()) return display
        val recorded = textFor(card, card.recordedPrecision)
        return recorded.ifEmpty { card.recordedText }
    }

    /**
     * 当前显示档；坏数据（`none` / 未知 / 比记录档更细）会落到卡片可表达的档位。
     */
    fun effectiveDisplayPrecision(card: ContentLocation): String {
        val display = card.displayPrecision
        val available = availableLevels(card)
        if (display in available) return display
        return clampPrecision(card, display)
    }

    /**
     * 按某一档重建地址。
     *
     * - 回到**记录档**时原样使用 `recordedText`（保证精确位置/街道原文不丢）；
     * - 其余档只用卡片字段重建，**重建为空就返回空串**（分享因此跳过，而不是退回更细的原文）。
     */
    fun textFor(card: ContentLocation, precision: String): String {
        if (precision == card.recordedPrecision && card.recordedText.isNotEmpty()) {
            // recordedText 是记录当时写的原文；早期版本在精确/街道档漏掉了区县，
            // 这里补进去（已有原文里的精确地点/街道保持不动）。
            return if (precision == LocPrecision.exact || precision == LocPrecision.street) {
                ensureDistrict(card.recordedText, card.region3)
            } else {
                card.recordedText
            }
        }
        return when (precision) {
            LocPrecision.exact -> {
                val name = card.placeName
                val street = card.thoroughfare
                val place = when {
                    name.isEmpty() -> street
                    street.isEmpty() || name.contains(street) -> name
                    street.contains(name) -> street
                    else -> "$name, $street"
                }
                join(place, card.region3, card.region2, card.region1, card.country)
            }

            LocPrecision.street -> join(card.thoroughfare, card.region3, card.region2, card.region1, card.country)
            LocPrecision.district -> join(card.region3, card.region2, card.region1, card.country)
            LocPrecision.city -> join(card.region2, card.region1, card.country)
            LocPrecision.province -> join(card.region1, card.country)
            else -> ""
        }
    }

    /**
     * 精确/街道原文里补区县。
     *
     * 旧数据的 `recordedText` 形如「地点/街道 · 城市 · 省 · 国家」，没有区县；
     * 在**第一段之后**插入 `region3`，既保留原文的地点/街道，又补上行政区划。
     * 原文已经包含区县、或 `region3` 为空时原样返回。
     */
    private fun ensureDistrict(text: String, district: String): String {
        if (district.isBlank() || text.contains(district)) return text
        val parts = text.split(SEPARATOR)
        if (parts.size <= 1) return join(text, district)
        return join(parts.first(), district, *parts.drop(1).toTypedArray())
    }

    /** 分享长图/文字使用：只按当前显示精度取文案；空串表示这一档没有可分享的地址。 */
    fun shareText(card: ContentLocation): String = textFor(card, effectiveDisplayPrecision(card))

    /** 统计去重：地区优先，其次地点名/街道，最后坐标（4 位小数）。 */
    fun dedupeKey(card: ContentLocation): String {
        val region = listOf(card.country, card.region1, card.region2, card.region3)
            .filter { it.isNotBlank() }
        if (region.isNotEmpty()) return "region:" + region.joinToString("|")
        val place = listOf(card.placeName, card.thoroughfare).filter { it.isNotBlank() }
        if (place.isNotEmpty()) return "place:" + place.joinToString("|")
        return if (card.hasCoordinates) {
            "geo:" + String.format(Locale.US, "%.4f,%.4f", card.latitude, card.longitude)
        } else {
            "none:"
        }
    }

    private fun join(vararg parts: String): String =
        parts.filter { it.isNotEmpty() }.distinct().joinToString(SEPARATOR)
}

/**
 * 手动插入地点的结果。权限与定位服务状态由宿主（Activity）判断，捕获本身由
 * ViewModel 执行；这个类型让编辑器只关心"成功 / 为什么失败"。
 */
sealed interface LocationCaptureResult {
    data class Success(val location: ContentLocation) : LocationCaptureResult

    /** 用户拒绝了权限（还可以再次申请）。 */
    data object PermissionDenied : LocationCaptureResult

    /** 永久拒绝：系统不再弹窗，只能去应用设置。 */
    data object PermissionPermanentlyDenied : LocationCaptureResult

    /** 有权限但系统定位服务关闭。 */
    data object ServicesOff : LocationCaptureResult

    /** 超时 / 反地理编码失败 / 其他错误。 */
    data object Failed : LocationCaptureResult
}
