package com.cov.justdiary.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import com.cov.justdiary.ui.theme.rememberReduceMotion

/**
 * “页光”品牌图形：一叠展开的日记页 + 当日页上的太阳 + 金色日晕。
 *
 * 固定品牌插画色，不随动态色重算；只用于装饰，不承载信息。UI 语义色仍全部走动态色。
 * 设计来源：`.refactor/expressive-design-system.md` §3、`design-proposal/brand-page-sun.svg`。
 */
object PageSunPalette {
    val teal = Color(0xFF00A59D)
    val indigo = Color(0xFF5446D8)
    val lavender = Color(0xFFE5DEFF)
    val rose = Color(0xFFC34B87)
    val paper = Color(0xFFFFF7EC)
    val fold = Color(0xFFE6D9F8)
    val sun = Color(0xFFFFC857)
    val ink = Color(0xFF5446D8)
}

@Composable
fun PageSunMark(
    modifier: Modifier = Modifier,
    animate: Boolean = true,
) {
    val reduceMotion = rememberReduceMotion()
    val progress = remember { Animatable(if (animate && !reduceMotion) 0f else 1f) }
    LaunchedEffect(animate, reduceMotion) {
        if (!animate || reduceMotion) {
            progress.snapTo(1f)
        } else {
            progress.snapTo(0f)
            progress.animateTo(
                targetValue = 1f,
                animationSpec = spring(dampingRatio = 0.78f, stiffness = 260f),
            )
        }
    }
    val scale = 0.94f + 0.06f * progress.value
    Canvas(
        modifier = modifier.graphicsLayer {
            scaleX = scale
            scaleY = scale
            alpha = 0.55f + 0.45f * progress.value
        },
    ) {
        val s = size.width / 400f
        val haloCenter = Offset(206f * s, 184f * s)
        val haloRadius = 158f * s
        drawCircle(
            color = PageSunPalette.sun.copy(alpha = .28f),
            radius = haloRadius,
            center = haloCenter,
        )
        drawCircle(
            color = PageSunPalette.sun.copy(alpha = .28f),
            radius = haloRadius,
            center = haloCenter,
            style = Stroke(width = 10f * s),
        )

        val pivot = Offset(200f * s, 335f * s)
        val fan = 0.55f + 0.45f * progress.value

        fun page(angle: Float, color: Color) {
            rotate(degrees = angle * fan, pivot = pivot) {
                drawRoundRect(
                    color = color,
                    topLeft = Offset(pivot.x - 65f * s, pivot.y - 218f * s),
                    size = Size(130f * s, 206f * s),
                    cornerRadius = CornerRadius(28f * s),
                )
            }
        }

        page(-40f, PageSunPalette.teal)
        page(-20f, PageSunPalette.indigo)
        page(40f, PageSunPalette.lavender)
        page(20f, PageSunPalette.rose)

        rotate(degrees = 0f, pivot = pivot) {
            drawRoundRect(
                color = PageSunPalette.paper,
                topLeft = Offset(pivot.x - 65f * s, pivot.y - 224f * s),
                size = Size(130f * s, 214f * s),
                cornerRadius = CornerRadius(28f * s),
            )
            val fold = Path().apply {
                moveTo(pivot.x + 35f * s, pivot.y - 224f * s)
                lineTo(pivot.x + 65f * s, pivot.y - 194f * s)
                lineTo(pivot.x + 36f * s, pivot.y - 194f * s)
                close()
            }
            drawPath(fold, PageSunPalette.fold)

            val sunCenter = Offset(pivot.x - 13f * s, pivot.y - 169f * s)
            drawCircle(color = PageSunPalette.sun, radius = 27f * s, center = sunCenter)

            fun ray(x1: Float, y1: Float, x2: Float, y2: Float) {
                drawLine(
                    color = PageSunPalette.sun,
                    start = Offset(pivot.x + x1 * s, pivot.y + y1 * s),
                    end = Offset(pivot.x + x2 * s, pivot.y + y2 * s),
                    strokeWidth = 7f * s,
                    cap = StrokeCap.Round,
                )
            }
            ray(-13f, -205f, -13f, -211f)
            ray(-13f, -127f, -13f, -133f)
            ray(-49f, -169f, -55f, -169f)
            ray(29f, -169f, 23f, -169f)
            ray(-39f, -195f, -43f, -199f)
            ray(17f, -195f, 13f, -199f)
            ray(-39f, -143f, -43f, -139f)
            ray(17f, -143f, 13f, -139f)

            drawRoundRect(
                color = PageSunPalette.ink.copy(alpha = .68f),
                topLeft = Offset(pivot.x - 39f * s, pivot.y - 112f * s),
                size = Size(78f * s, 10f * s),
                cornerRadius = CornerRadius(5f * s),
            )
            drawRoundRect(
                color = PageSunPalette.ink.copy(alpha = .38f),
                topLeft = Offset(pivot.x - 39f * s, pivot.y - 88f * s),
                size = Size(60f * s, 10f * s),
                cornerRadius = CornerRadius(5f * s),
            )
            drawRoundRect(
                color = PageSunPalette.ink.copy(alpha = .25f),
                topLeft = Offset(pivot.x - 39f * s, pivot.y - 64f * s),
                size = Size(48f * s, 10f * s),
                cornerRadius = CornerRadius(5f * s),
            )
        }
    }
}
