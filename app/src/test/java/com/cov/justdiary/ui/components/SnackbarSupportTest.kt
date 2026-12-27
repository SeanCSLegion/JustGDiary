package com.cov.justdiary.ui.components

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Snackbar 的换行阈值：普通字号保持单行，大字号把动作放到正文下方。 */
class SnackbarSupportTest {

    @Test
    fun `actions move to a new line only for large text with an action`() {
        assertFalse(snackbarActionOnNewLine(fontScale = 1f, hasAction = true))
        assertFalse(snackbarActionOnNewLine(fontScale = 1.49f, hasAction = true))
        assertTrue(snackbarActionOnNewLine(fontScale = 1.5f, hasAction = true))
        assertTrue(snackbarActionOnNewLine(fontScale = 2f, hasAction = true))
        assertFalse(snackbarActionOnNewLine(fontScale = 2f, hasAction = false))
    }
}
