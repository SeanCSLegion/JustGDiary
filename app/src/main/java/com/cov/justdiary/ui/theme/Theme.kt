package com.cov.justdiary.ui.theme

import android.content.Context
import android.os.Build
import android.provider.Settings
import android.view.accessibility.AccessibilityManager
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.LocalRippleConfiguration
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import com.cov.justdiary.model.AppSettings

/**
 * 系统「增强对比度 / 高对比文字」是否开启。
 *
 * iOS 侧对应 `@Environment(\.colorSchemeContrast)`：开启时卡片描边从 0.5dp/45%
 * 变成 1.5dp/90% 并加一圈外描边。
 */
val LocalIncreasedContrast = staticCompositionLocalOf { false }

/**
 * 系统「减弱动态效果 / 关闭动画」是否开启。
 *
 * Android 没有与之等价的公开 API，判据取系统动画缩放：
 * `Settings.Global.ANIMATOR_DURATION_SCALE == 0`（开发者选项里"动画关闭"，
 * 也是无障碍设置里"移除动画"的落点）。
 */
val LocalReduceMotion = staticCompositionLocalOf { false }

/**
 * 动态取色不可用（或用户关闭）时的回落色板。
 *
 * 保留品牌蓝作为 primary，补全 secondary（莓 / rose）与 tertiary（teal）容器族以及
 * 中性表面，避免关闭动态色时整页退回到 M3 基线紫。完整映射与对比度见
 * `.refactor/expressive-design-system.md` §4.2。
 */
internal val FallbackLightScheme = lightColorScheme(
    primary = BrandLightPrimary,
    onPrimary = BrandLightOnPrimary,
    primaryContainer = BrandLightPrimaryContainer,
    onPrimaryContainer = BrandLightOnPrimaryContainer,
    secondary = Color(0xFF9A3D66),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFFFD8E6),
    onSecondaryContainer = Color(0xFF3C0024),
    tertiary = Color(0xFF006A67),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFF9AF2EA),
    onTertiaryContainer = Color(0xFF00201F),
    error = Color(0xFFBA1A1A),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
    background = Color(0xFFFBFAFF),
    onBackground = Color(0xFF1A1B21),
    surface = Color(0xFFFBFAFF),
    onSurface = Color(0xFF1A1B21),
    surfaceVariant = Color(0xFFE2E2EC),
    onSurfaceVariant = Color(0xFF46464F),
    outline = Color(0xFF777680),
    outlineVariant = Color(0xFFC7C6D0),
    scrim = Color(0xFF000000),
    inverseSurface = Color(0xFF2F3036),
    inverseOnSurface = Color(0xFFF1F0F7),
    inversePrimary = BrandDarkPrimary,
    surfaceDim = Color(0xFFDBDAE3),
    surfaceBright = Color(0xFFFBFAFF),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF5F4FC),
    surfaceContainer = Color(0xFFEFEEF7),
    surfaceContainerHigh = Color(0xFFE9E8F1),
    surfaceContainerHighest = Color(0xFFE3E2EB),
)

internal val FallbackDarkScheme = darkColorScheme(
    primary = BrandDarkPrimary,
    onPrimary = BrandDarkOnPrimary,
    primaryContainer = BrandDarkPrimaryContainer,
    onPrimaryContainer = BrandDarkOnPrimaryContainer,
    secondary = Color(0xFFFFB1C8),
    onSecondary = Color(0xFF5E1137),
    secondaryContainer = Color(0xFF7A2949),
    onSecondaryContainer = Color(0xFFFFD9E2),
    tertiary = Color(0xFF6FD7D0),
    onTertiary = Color(0xFF003735),
    tertiaryContainer = Color(0xFF00504D),
    onTertiaryContainer = Color(0xFF9AF2EA),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    background = Color(0xFF111318),
    onBackground = Color(0xFFE3E2E6),
    surface = Color(0xFF111318),
    onSurface = Color(0xFFE3E2E6),
    surfaceVariant = Color(0xFF46464F),
    onSurfaceVariant = Color(0xFFC7C5D0),
    outline = Color(0xFF918F9A),
    outlineVariant = Color(0xFF46464F),
    scrim = Color(0xFF000000),
    inverseSurface = Color(0xFFE3E2E6),
    inverseOnSurface = Color(0xFF2F3036),
    inversePrimary = BrandLightPrimary,
    surfaceDim = Color(0xFF111318),
    surfaceBright = Color(0xFF3B3E43),
    surfaceContainerLowest = Color(0xFF0C0E12),
    surfaceContainerLow = Color(0xFF171A1F),
    surfaceContainer = Color(0xFF1B1E23),
    surfaceContainerHigh = Color(0xFF26292E),
    surfaceContainerHighest = Color(0xFF31343A),
)

/**
 * 应用主题。设计语言是 **Google Material 3**（已确认：不模仿 iOS 的 Liquid Glass，见方案 §7）。
 *
 * @param themeMode 应用内主题设置（`light` / `dark` / `system`），对应 iOS 的 `theme_mode`。
 * @param dynamicColor **Material You 动态取色，默认开启**（Q4 已确认）。开启且系统支持时
 *   取壁纸色；关闭或系统不支持时回落到固定品牌色板（`FallbackLightScheme` / `FallbackDarkScheme`）。
 *
 * 入口使用 **显式四参** 的 [MaterialExpressiveTheme]：`colorScheme`（dynamic / fallback + dark）、
 * `shapes`、`typography`、`motionScheme = MotionScheme.expressive()` 全部显式传入。**不得省略
 * `colorScheme`**——它的缺省是 `expressiveLightColorScheme()` + `MotionScheme.expressive()`，
 * 会丢掉 dynamic color、深色、[JustDiaryShapes] 与 [justDiaryTypography]。
 *
 * 排版按当前系统字体缩放构造（[justDiaryTypography]），因此字号会按各档上限分别增长，
 * 且**默认字号下与设计完全一致**。
 */
@Composable
fun JustDiaryTheme(
    themeMode: String = AppSettings.THEME_SYSTEM,
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val fontScale = LocalDensity.current.fontScale
    val darkTheme = isDarkTheme(themeMode)

    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S ->
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)

        darkTheme -> FallbackDarkScheme
        else -> FallbackLightScheme
    }

    val increasedContrast = isHighContrastEnabled(context)
    val justDiaryColors = JustDiaryColors.from(colorScheme, increasedContrast)
    val expressiveColors = JustDiaryExpressiveColors.from(colorScheme, darkTheme)

    CompositionLocalProvider(
        LocalIncreasedContrast provides increasedContrast,
        LocalReduceMotion provides isReduceMotionEnabled(context),
        LocalJustDiaryColors provides justDiaryColors,
        LocalJustDiaryExpressiveColors provides expressiveColors,
    ) {
        MaterialExpressiveTheme(
            colorScheme = colorScheme,
            motionScheme = MotionScheme.expressive(),
            shapes = JustDiaryShapes,
            typography = justDiaryTypography(fontScale),
        ) {
            // 用户明确要求取消所有点击时出现的阴影 / 状态层特效：
            // 既覆盖 foundation 的默认 indication，也覆盖 Material 组件显式使用的 ripple()。
            CompositionLocalProvider(
                LocalIndication provides NoPressIndication,
                LocalRippleConfiguration provides null,
                content = content,
            )
        }
    }
}

/** 系统是否关闭了动画（对应 iOS 的"减弱动态效果"）。取不到时按未开启处理。 */
fun isReduceMotionEnabled(context: Context): Boolean = runCatching {
    Settings.Global.getFloat(context.contentResolver, ANIMATOR_DURATION_SCALE, 1f) == 0f
}.getOrDefault(false)

/** 系统动画缩放的比例值名（0 = 关闭动画）。 */
private const val ANIMATOR_DURATION_SCALE = "animator_duration_scale"

/**
 * 读取系统的"高对比文字"设置；取不到时按关闭处理。
 *
 * 公开 API `isHighContrastTextEnabled` 只在较新平台上存在，因此先试它、
 * 再回退读系统开关 `high_text_contrast_enabled` —— 两条路都用 `runCatching` 兜住，
 * 保证任何 API 级别上都不会因此崩溃。
 */
fun isHighContrastEnabled(context: Context): Boolean {
    val manager = context.getSystemService(Context.ACCESSIBILITY_SERVICE) as? AccessibilityManager
    if (runCatching { manager?.isHighContrastTextEnabled == true }.getOrDefault(false)) return true
    return runCatching {
        Settings.Secure.getInt(context.contentResolver, HIGH_CONTRAST_SETTING, 0) == 1
    }.getOrDefault(false)
}

/** 系统"高对比文字"开关的 secure setting 名（公开 API 不可用时的回退）。 */
private const val HIGH_CONTRAST_SETTING = "high_text_contrast_enabled"

/**
 * 主题设置 → 是否使用深色。纯函数，便于单测
 * （与 iOS `AppConfigService.colorScheme` 的三值映射等价）。
 *
 * 非法取值按"跟随系统"处理（与 `AppSettings` 的取值校验一致）。
 */
fun darkThemeFor(themeMode: String, systemInDark: Boolean): Boolean = when (themeMode) {
    AppSettings.THEME_LIGHT -> false
    AppSettings.THEME_DARK -> true
    else -> systemInDark
}

/** `@Composable` 包装：跟随系统时读系统设置。 */
@Composable
fun isDarkTheme(themeMode: String): Boolean = darkThemeFor(themeMode, isSystemInDarkTheme())
