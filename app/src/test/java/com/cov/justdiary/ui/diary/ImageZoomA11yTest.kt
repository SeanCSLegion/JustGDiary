package com.cov.justdiary.ui.diary

import android.graphics.Bitmap
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.unit.dp
import com.cov.justdiary.R
import com.cov.justdiary.ui.theme.JustDiaryTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/** 全屏图片缩放的读屏替代动作：放大/缩小/重置与缩放百分比状态。 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ImageZoomA11yTest {

    @get:Rule
    val rule = createComposeRule()

    private val context get() = RuntimeEnvironment.getApplication()

    @Test
    fun `zoom custom actions update scale and are only offered when available`() {
        val bitmap = Bitmap.createBitmap(100, 100, Bitmap.Config.ARGB_8888).asImageBitmap()
        rule.setContent {
            JustDiaryTheme {
                Box(Modifier.size(300.dp)) {
                    ZoomableImage(
                        bitmap = bitmap,
                        contentDescription = "Photo",
                        onTapDismiss = {},
                    )
                }
            }
        }

        val node = rule.onNodeWithContentDescription("Photo")
        node.assertExists()
        val initial = node.fetchSemanticsNode()
        assertEquals(
            context.getString(R.string.image_zoom_state, 100),
            initial.config[SemanticsProperties.StateDescription],
        )
        assertTrue(
            "1× 时只应有放大动作",
            initial.config[SemanticsActions.CustomActions].map { it.label } ==
                listOf(context.getString(R.string.image_zoom_in)),
        )

        initial.config[SemanticsActions.CustomActions].first().action()
        rule.waitForIdle()

        val zoomed = node.fetchSemanticsNode()
        assertEquals(
            context.getString(R.string.image_zoom_state, 150),
            zoomed.config[SemanticsProperties.StateDescription],
        )
        val zoomedActions = zoomed.config[SemanticsActions.CustomActions].map { it.label }
        assertTrue(context.getString(R.string.image_zoom_in) in zoomedActions)
        assertTrue(context.getString(R.string.image_zoom_out) in zoomedActions)
        assertTrue(context.getString(R.string.image_zoom_reset) in zoomedActions)

        zoomed.config[SemanticsActions.CustomActions]
            .first { it.label == context.getString(R.string.image_zoom_reset) }
            .action()
        rule.waitForIdle()
        assertEquals(
            context.getString(R.string.image_zoom_state, 100),
            node.fetchSemanticsNode().config[SemanticsProperties.StateDescription],
        )
    }
}
