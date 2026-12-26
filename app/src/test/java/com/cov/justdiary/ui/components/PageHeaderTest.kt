package com.cov.justdiary.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.cov.justdiary.model.AppSettings
import com.cov.justdiary.ui.theme.JustDiaryTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** 顶层页面 PageHeader 的标题高度 / 垂直位置不随尾部操作（48dp 图标按钮）而变化。 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class PageHeaderTest {

    @get:Rule
    val rule = createComposeRule()

    @Test
    fun `a trailing 48dp action does not change the title position`() {
        rule.setContent {
            Column {
                Box(Modifier.testTag("no-trailing")) {
                    PageHeader(title = "Settings")
                }
                Box(Modifier.testTag("with-trailing")) {
                    PageHeader(
                        title = "Footprint",
                        trailing = { Spacer(Modifier.size(48.dp)) },
                    )
                }
            }
        }

        val plain = rule.onNodeWithTag("no-trailing").fetchSemanticsNode()
        val withAction = rule.onNodeWithTag("with-trailing").fetchSemanticsNode()
        assertEquals(
            "尾部操作不能把页头撑高",
            plain.size.height,
            withAction.size.height,
        )
        val plainTitle = rule.onNodeWithText("Settings").fetchSemanticsNode()
        val actionTitle = rule.onNodeWithText("Footprint").fetchSemanticsNode()
        assertEquals(
            "标题相对页头的垂直位置一致",
            plainTitle.boundsInRoot.top - plain.boundsInRoot.top,
            actionTitle.boundsInRoot.top - withAction.boundsInRoot.top,
            0.5f,
        )
    }

    @Test
    fun `page and section titles expose heading semantics`() {
        rule.setContent {
            Column {
                PageHeader(title = "Settings", subtitle = "Subtitle")
                SectionTitle(text = "General")
            }
        }

        rule.onNodeWithText("Settings").assert(isHeading())
        rule.onNodeWithText("General").assert(isHeading())
        // 副标题只是补充说明，不抢 heading 层级。
        rule.onNodeWithText("Subtitle").assert(!isHeading())
    }

    @Test
    fun `page header title uses emphasized headline and subtitle stays regular`() {
        val titleLayouts = mutableListOf<TextLayoutResult>()
        val subtitleLayouts = mutableListOf<TextLayoutResult>()

        rule.setContent {
            JustDiaryTheme(
                themeMode = AppSettings.THEME_LIGHT,
                dynamicColor = false,
            ) {
                PageHeader(title = "Settings", subtitle = "Subtitle")
            }
        }
        rule.waitForIdle()

        rule.onNodeWithText("Settings").fetchSemanticsNode()
            .config[SemanticsActions.GetTextLayoutResult].action!!.invoke(titleLayouts)
        rule.onNodeWithText("Subtitle").fetchSemanticsNode()
            .config[SemanticsActions.GetTextLayoutResult].action!!.invoke(subtitleLayouts)

        val titleStyle = titleLayouts.single().layoutInput.style
        val subtitleStyle = subtitleLayouts.single().layoutInput.style
        assertEquals(FontWeight.Medium, titleStyle.fontWeight)
        assertEquals(28f, titleStyle.fontSize.value, 0.01f)
        assertEquals(36f, titleStyle.lineHeight.value, 0.01f)
        assertEquals(FontWeight.Normal, subtitleStyle.fontWeight)
        assertEquals(14f, subtitleStyle.fontSize.value, 0.01f)
    }
}
