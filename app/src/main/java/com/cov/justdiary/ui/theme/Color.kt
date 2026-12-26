package com.cov.justdiary.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * 品牌蓝（#2563EB）的常量值；当前没有代码引用 `BrandSeed`。
 *
 * 动态取色使用系统壁纸色；回落色板使用下面的 `BrandLightPrimary` / `BrandDarkPrimary` 等固定值。
 */
val BrandSeed = Color(0xFF2563EB)

// ---------------------------------------------------------------------------
// 回落色板：品牌蓝的 M3 tonal 取值。
// 说明：这些值是按 Material 3 的色调规则（tone 40/90/10 用于浅色，80/30/90 用于深色）
// 为品牌蓝选定的近似值。
// ---------------------------------------------------------------------------

internal val BrandLightPrimary = Color(0xFF2563EB)
internal val BrandLightOnPrimary = Color(0xFFFFFFFF)
internal val BrandLightPrimaryContainer = Color(0xFFDBEAFE)
internal val BrandLightOnPrimaryContainer = Color(0xFF001A41)

internal val BrandDarkPrimary = Color(0xFFAAC7FF)
internal val BrandDarkOnPrimary = Color(0xFF002E69)
internal val BrandDarkPrimaryContainer = Color(0xFF00458F)
internal val BrandDarkOnPrimaryContainer = Color(0xFFD6E3FF)
