package com.cov.justdiary.ui.theme

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp
import com.cov.justdiary.ui.components.MenuDefaults
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * 度量令牌测试。
 *
 * 形状与触控目标的取值**对齐 Material 3**（`ShapeKeyTokens` 的
 * `extraSmall 4 / small 8 / medium 12 / large 16 / extraLarge 28`，以及
 * Material 的 48dp 最小触控目标）；首轮那套数字是从 iOS `DesignSystem.swift`
 * 逐字搬来的（20 / 26 / 14 / 44），不是 Google 的梯级，已改。
 * 有人"顺手改一下圆角"时这里会立刻失败。
 */
class DesignTokensTest {

    @Test
    fun `radius tokens sit on the material 3 shape scale`() {
        // M3 large / extraLarge / medium / medium
        assertEquals(16f, Radius.card.value, 1e-6f)
        assertEquals(28f, Radius.panel.value, 1e-6f)
        assertEquals(12f, Radius.field.value, 1e-6f)
        assertEquals(12f, Radius.image.value, 1e-6f)
        assertEquals(12f, Radius.badge.value, 1e-6f)
        assertEquals(4f, Radius.bar.value, 1e-6f)
        assertEquals(1f, Radius.hairline.value, 1e-6f)
        assertEquals(8f, Radius.small.value, 1e-6f)
        assertEquals(20f, Radius.largeIncreased.value, 1e-6f)
        assertEquals(32f, Radius.extraLargeIncreased.value, 1e-6f)
        assertEquals(48f, Radius.extraExtraLarge.value, 1e-6f)
    }

    @Test
    fun `just diary shapes match the radius tokens on the material 3 scale`() {
        assertEquals(RoundedCornerShape(4.dp), JustDiaryShapes.extraSmall)
        assertEquals(RoundedCornerShape(8.dp), JustDiaryShapes.small)
        assertEquals(RoundedCornerShape(12.dp), JustDiaryShapes.medium)
        assertEquals(RoundedCornerShape(16.dp), JustDiaryShapes.large)
        assertEquals(RoundedCornerShape(28.dp), JustDiaryShapes.extraLarge)
        assertEquals(RoundedCornerShape(20.dp), JustDiaryShapes.largeIncreased)
        assertEquals(RoundedCornerShape(32.dp), JustDiaryShapes.extraLargeIncreased)
        assertEquals(RoundedCornerShape(48.dp), JustDiaryShapes.extraExtraLarge)

        // 自绘内容与 M3 theme 形状共用同一组数值/令牌，不允许各写一套。
        assertEquals(RoundedCornerShape(Radius.bar), JustDiaryShapes.extraSmall)
        assertEquals(RoundedCornerShape(Radius.small), JustDiaryShapes.small)
        assertEquals(RoundedCornerShape(Radius.field), JustDiaryShapes.medium)
        assertEquals(RoundedCornerShape(Radius.card), JustDiaryShapes.large)
        assertEquals(RoundedCornerShape(Radius.panel), JustDiaryShapes.extraLarge)
        assertEquals(RoundedCornerShape(Radius.largeIncreased), JustDiaryShapes.largeIncreased)
        assertEquals(RoundedCornerShape(Radius.extraLargeIncreased), JustDiaryShapes.extraLargeIncreased)
        assertEquals(RoundedCornerShape(Radius.extraExtraLarge), JustDiaryShapes.extraExtraLarge)
    }

    @Test
    fun `concentric radius subtracts the inset`() {
        assertEquals(12.dp, Radius.concentric(Radius.card, 4.dp))
        assertEquals(Radius.field, Radius.concentric(Radius.card, 4.dp))
        assertEquals(0.dp, Radius.concentric(Radius.card, Radius.card))
    }

    @Test
    fun `concentric radius never goes negative`() {
        assertEquals(0.dp, Radius.concentric(Radius.field, Radius.card))
        assertEquals(0.dp, Radius.concentric(0.dp, 8.dp))
    }

    @Test
    fun `spacing tokens follow material 3`() {
        assertEquals(12f, Spacing.card.value, 1e-6f)
        assertEquals(12f, Spacing.rowIcon.value, 1e-6f)
        // Material 的硬性最小触控目标（iOS HIG 是 44pt）
        assertEquals(48f, Spacing.hitTarget.value, 1e-6f)
    }

    @Test
    fun `spacing scale exposes all eight steps and preserves legacy aliases`() {
        assertEquals(
            listOf(2f, 4f, 8f, 12f, 16f, 24f, 32f, 48f),
            listOf(
                Spacing.xxs,
                Spacing.xs,
                Spacing.sm,
                Spacing.md,
                Spacing.lg,
                Spacing.xl,
                Spacing.xxl,
                Spacing.xxxl,
            ).map { it.value },
        )
        assertEquals(Spacing.md, Spacing.card)
        assertEquals(Spacing.md, Spacing.rowIcon)
        assertEquals(Spacing.xxxl, Spacing.hitTarget)
        assertEquals(Spacing.lg, Spacing.page)
        assertEquals(16f, Spacing.page.value, 1e-6f)
    }

    @Test
    fun `elevation tokens keep the current shadow and border values`() {
        assertEquals(0f, JustDiaryElevation.flat.value, 1e-6f)
        assertEquals(1f, JustDiaryElevation.raised.value, 1e-6f)
        assertEquals(2f, JustDiaryElevation.floating.value, 1e-6f)
        assertEquals(6f, JustDiaryElevation.modal.value, 1e-6f)
        assertEquals(8f, JustDiaryElevation.draggingShadow.value, 1e-6f)
        assertEquals(4f, JustDiaryElevation.draggingTonal.value, 1e-6f)
        assertEquals(1f, JustDiaryElevation.borderWidth.value, 1e-6f)
        assertEquals(1.5f, JustDiaryElevation.borderWidthStrong.value, 1e-6f)
    }

    @Test
    fun `anchored menu local metrics match the adopted theme tokens`() {
        // AnchoredMenu 的 Surface shape/elevation 已切到主题 token；本地 MenuDefaults
        // 仍保留原值（不迁走它的几何），这里锁住两者的等值关系。
        assertEquals(RoundedCornerShape(MenuDefaults.CornerRadius), JustDiaryShapes.extraSmall)
        assertEquals(MenuDefaults.Elevation, JustDiaryElevation.floating)
    }

    @Test
    fun `motion tokens keep the current durations`() {
        assertEquals(120, JustDiaryMotion.FastMs)
        assertEquals(220, JustDiaryMotion.DefaultMs)
        assertEquals(350, JustDiaryMotion.SlowMs)
        assertEquals(600, JustDiaryMotion.MorphMs)
        assertEquals(180, JustDiaryMotion.ReducedMorphMs)
    }

    @Test
    fun `easing tokens keep the current curves`() {
        val expectedMorph = CubicBezierEasing(0.2f, 0.75f, 0.3f, 1f)
        for (t in listOf(0f, 0.1f, 0.25f, 0.5f, 0.75f, 0.9f, 1f)) {
            assertEquals("standard @ $t", FastOutSlowInEasing.transform(t), JustDiaryEasing.Standard.transform(t), 1e-6f)
            assertEquals("exit @ $t", FastOutLinearInEasing.transform(t), JustDiaryEasing.Exit.transform(t), 1e-6f)
            assertEquals("morph @ $t", expectedMorph.transform(t), JustDiaryEasing.Morph.transform(t), 1e-6f)
            assertEquals("linear @ $t", LinearEasing.transform(t), JustDiaryEasing.Linear.transform(t), 1e-6f)
        }
    }
}
