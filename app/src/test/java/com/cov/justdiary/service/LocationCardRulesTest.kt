package com.cov.justdiary.service

import com.cov.justdiary.model.ContentLocation
import com.cov.justdiary.model.LocPrecision
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** 地点卡的记录事实 / 显示精度规则。 */
class LocationCardRulesTest {

    private fun placemark(
        name: String = "深圳湾公园",
        street: String = "滨海大道",
        subLocality: String = "南山区",
        locality: String = "深圳市",
        admin: String = "广东省",
        country: String = "中国",
    ) = PlacemarkText(
        name = name,
        thoroughfare = street,
        subLocality = subLocality,
        locality = locality,
        administrativeArea = admin,
        country = country,
        isoCountryCode = "CN",
    )

    private fun fix(precise: Boolean = true) = LocationFix(22.5, 113.9, if (precise) 8f else 900f)

    private fun CardRulesBuild(
        precise: Boolean = true,
        preferred: String = LocPrecision.exact,
    ) = LocationCardRules.build(
        fix = fix(precise),
        placemark = placemark(),
        precise = precise,
        preferred = preferred,
        capturedAtUtc = 1000L,
    )!!

    @Test
    fun `precise permission records exact and keeps the full address`() {
        val card = CardRulesBuild(precise = true)
        assertEquals(LocPrecision.exact, card.recordedPrecision)
        assertEquals(LocPrecision.exact, card.displayPrecision)
        assertEquals("深圳湾公园, 滨海大道 · 南山区 · 深圳市 · 广东省 · 中国", card.recordedText)
        assertEquals(1000L, card.capturedAtUtc)
        assertEquals(8.0, card.accuracyMeters!!, 1e-9)
        assertEquals("南山区", card.region3)
    }

    @Test
    fun `coarse permission records city and can never show exact`() {
        val card = CardRulesBuild(precise = false)
        assertEquals(LocPrecision.city, card.recordedPrecision)
        assertEquals(LocPrecision.city, card.displayPrecision)
        assertEquals("深圳市 · 广东省 · 中国", card.recordedText)
        assertEquals(
            listOf(LocPrecision.city, LocPrecision.province),
            LocationCardRules.availableLevels(card),
        )
        assertEquals(
            "偏好 exact 也只能夹到 city",
            LocPrecision.city,
            LocationCardRules.clampPrecision(card, LocPrecision.exact),
        )
    }

    @Test
    fun `display precision changes never touch recorded facts`() {
        val card = CardRulesBuild()
        val changed = LocationCardRules.withDisplayPrecision(card, LocPrecision.city)

        assertEquals(LocPrecision.city, changed.displayPrecision)
        assertEquals("深圳市 · 广东省 · 中国", LocationCardRules.displayText(changed))
        assertEquals(card.recordedPrecision, changed.recordedPrecision)
        assertEquals(card.recordedText, changed.recordedText)
        assertEquals(card.latitude, changed.latitude, 0.0)
        assertEquals(card.longitude, changed.longitude, 0.0)
        assertEquals(card.placeName, changed.placeName)
        assertEquals(card.thoroughfare, changed.thoroughfare)
    }

    @Test
    fun `available levels follow recorded precision and actual fields`() {
        val exact = CardRulesBuild()
        assertEquals(
            listOf(LocPrecision.exact, LocPrecision.street, LocPrecision.district, LocPrecision.city, LocPrecision.province),
            LocationCardRules.availableLevels(exact),
        )

        val withoutStreet = exact.copy(thoroughfare = "")
        assertFalse(LocationCardRules.availableLevels(withoutStreet).contains(LocPrecision.street))

        val streetOnly = exact.copy(recordedPrecision = LocPrecision.street)
        assertEquals(
            listOf(LocPrecision.street, LocPrecision.district, LocPrecision.city, LocPrecision.province),
            LocationCardRules.availableLevels(streetOnly),
        )

        val cityOnly = exact.copy(region3 = "", thoroughfare = "")
        assertEquals(
            listOf(LocPrecision.exact, LocPrecision.city, LocPrecision.province),
            LocationCardRules.availableLevels(cityOnly),
        )
    }

    @Test
    fun `default display is clamped to a level the card can express`() {
        val card = CardRulesBuild()
        assertEquals(
            "偏好街道但卡里没有街道 → 落到下一个可用档",
            LocPrecision.district,
            LocationCardRules.clampPrecision(card.copy(thoroughfare = ""), LocPrecision.street),
        )
        assertEquals(
            "偏好省份 → 省份",
            LocPrecision.province,
            LocationCardRules.clampPrecision(card, LocPrecision.province),
        )
    }

    @Test
    fun `empty geocode result produces no card`() {
        assertNull(
            LocationCardRules.build(
                fix = fix(),
                placemark = null,
                precise = true,
                preferred = LocPrecision.exact,
            ),
        )
        assertNull(
            LocationCardRules.build(
                fix = fix(),
                placemark = PlacemarkText(),
                precise = true,
                preferred = LocPrecision.exact,
            ),
        )
    }

    @Test
    fun `text for non-recorded levels rebuilds only from fields`() {
        val card = CardRulesBuild()
        assertEquals("滨海大道 · 南山区 · 深圳市 · 广东省 · 中国", LocationCardRules.textFor(card, LocPrecision.street))
        assertEquals("南山区 · 深圳市 · 广东省 · 中国", LocationCardRules.textFor(card, LocPrecision.district))
        assertEquals("深圳市 · 广东省 · 中国", LocationCardRules.textFor(card, LocPrecision.city))
        assertEquals("广东省 · 中国", LocationCardRules.textFor(card, LocPrecision.province))
        assertEquals(card.recordedText, LocationCardRules.textFor(card, LocPrecision.exact))

        val empty = card.copy(
            placeName = "",
            thoroughfare = "",
            region1 = "",
            region2 = "",
            region3 = "",
            country = "",
            recordedText = "",
        )
        assertEquals("重建为空就返回空串（分享时跳过）", "", LocationCardRules.textFor(empty, LocPrecision.city))
    }

    @Test
    fun `legacy exact and street text gains the missing district`() {
        val legacy = CardRulesBuild().copy(
            recordedText = "深圳湾公园, 滨海大道 · 深圳市 · 广东省 · 中国",
        )
        assertEquals(
            "深圳湾公园, 滨海大道 · 南山区 · 深圳市 · 广东省 · 中国",
            LocationCardRules.textFor(legacy, LocPrecision.exact),
        )
        assertEquals(
            "滨海大道 · 南山区 · 深圳市 · 广东省 · 中国",
            LocationCardRules.textFor(legacy, LocPrecision.street),
        )
    }

    @Test
    fun `share text follows the current display precision`() {
        val card = CardRulesBuild()
        val city = LocationCardRules.withDisplayPrecision(card, LocPrecision.city)
        assertEquals("深圳市 · 广东省 · 中国", LocationCardRules.shareText(city))
        val exact = LocationCardRules.withDisplayPrecision(card, LocPrecision.exact)
        assertEquals(card.recordedText, LocationCardRules.shareText(exact))
    }

    @Test
    fun `dedupe key prefers region then place then coordinates`() {
        val card = CardRulesBuild()
        assertTrue(LocationCardRules.dedupeKey(card).startsWith("region:"))
        assertTrue(LocationCardRules.dedupeKey(card.copy(country = "", region1 = "", region2 = "", region3 = "")).startsWith("place:"))
        assertTrue(
            LocationCardRules.dedupeKey(
                card.copy(country = "", region1 = "", region2 = "", region3 = "", placeName = "", thoroughfare = ""),
            ).startsWith("geo:"),
        )
    }

    @Test
    fun `build assigns the preferred default when it is coarser`() {
        val card = CardRulesBuild(preferred = LocPrecision.district)
        assertEquals(LocPrecision.district, card.displayPrecision)
        assertEquals("南山区 · 深圳市 · 广东省 · 中国", LocationCardRules.displayText(card))
        assertNotNull(card.recordedText)
    }

    @Test
    fun `clicking a card cycles through its available precisions`() {
        var card = LocationCardRules.withDisplayPrecision(CardRulesBuild(), LocPrecision.exact)
        val seen = mutableListOf(card.displayPrecision)
        // exact → street → district → city → province → exact（只在这张卡的可用档里循环）
        repeat(5) {
            card = LocationCardRules.cycleDisplayPrecision(card)
            seen.add(card.displayPrecision)
        }
        assertEquals(
            listOf(
                LocPrecision.exact,
                LocPrecision.street,
                LocPrecision.district,
                LocPrecision.city,
                LocPrecision.province,
                LocPrecision.exact,
            ),
            seen,
        )
        // 坐标与记录事实不变
        assertEquals(CardRulesBuild().recordedText, card.recordedText)
        assertEquals(CardRulesBuild().latitude, card.latitude, 1e-6)
    }

    @Test
    fun `a card with one available precision stays put when clicked`() {
        val card = CardRulesBuild().copy(
            country = "",
            region1 = "",
            region2 = "",
            region3 = "",
            displayPrecision = LocPrecision.city,
            recordedPrecision = LocPrecision.city,
        )
        assertEquals(card, LocationCardRules.cycleDisplayPrecision(card))
    }
}
