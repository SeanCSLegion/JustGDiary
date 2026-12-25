package com.cov.justdiary.ui.diary

import android.graphics.Rect
import android.os.Bundle
import android.view.accessibility.AccessibilityEvent
import androidx.core.view.accessibility.AccessibilityNodeInfoCompat
import androidx.customview.widget.ExploreByTouchHelper

/**
 * 卡片在编辑器里的虚拟无障碍节点。
 *
 * `ReplacementSpan` 对读屏只是一个占位字符，因此用 [ExploreByTouchHelper] 为每张卡
 * 生成一个可聚焦的子节点：地点卡朗读「地点：…；显示精度：…」，图片卡朗读数量。
 * 双击走卡片的**主操作**（地点切精度 / 图片看大图），长按动作打开卡片菜单
 * （删除、选精度）。卡片的视觉位置来自 `Layout` 的行边界，因此与绘制完全对齐。
 */
internal class EditorCardAccessibilityHelper(
    private val view: DiaryEditText,
    private val onActivate: (line: Int) -> Unit,
    private val onLongPress: (line: Int) -> Unit,
) : ExploreByTouchHelper(view) {

    private val precisionLabel: String =
        view.context.getString(com.cov.justdiary.R.string.location_card_precision)
    private val actionsLabel: String =
        view.context.getString(com.cov.justdiary.R.string.card_actions)

    private fun spanAtLine(line: Int): EditorCardSpan? {
        val content = view.text ?: return null
        val layout = view.layout ?: return null
        if (line !in 0 until layout.lineCount) return null
        val start = layout.getLineStart(line).coerceIn(0, content.length)
        val end = layout.getLineEnd(line).coerceIn(start, content.length)
        return content.getSpans(start, end, EditorCardSpan::class.java)
            .firstOrNull { content.getSpanStart(it) in start until end.coerceAtLeast(start + 1) }
    }

    private fun lineForVirtualId(id: Int): Int = id

    override fun getVirtualViewAt(x: Float, y: Float): Int {
        val layout = view.layout ?: return HOST_ID
        val offset = view.getOffsetForPosition(x, y).coerceIn(0, view.text?.length ?: 0)
        if (layout.lineCount == 0) return HOST_ID
        val line = layout.getLineForOffset(offset)
        return if (spanAtLine(line) != null) line else HOST_ID
    }

    override fun getVisibleVirtualViews(virtualViewIds: MutableList<Int>) {
        val layout = view.layout ?: return
        for (line in 0 until layout.lineCount) {
            if (spanAtLine(line) != null) virtualViewIds.add(line)
        }
    }

    override fun onPopulateNodeForVirtualView(
        virtualViewId: Int,
        node: AccessibilityNodeInfoCompat,
    ) {
        val span = spanAtLine(lineForVirtualId(virtualViewId))
        if (span == null) {
            node.contentDescription = ""
            node.setBoundsInParent(Rect(0, 0, 1, 1))
            return
        }
        val context = view.context
        if (span.pendingLocationId != null) {
            node.contentDescription = context.getString(com.cov.justdiary.R.string.editor_location_locating)
            node.className = "android.widget.TextView"
            node.isFocusable = true
            node.isClickable = false
            node.addAction(AccessibilityNodeInfoCompat.ACTION_ACCESSIBILITY_FOCUS)
            val layout = view.layout
            if (layout != null) {
                val line = virtualViewId
                val left = view.paddingLeft - view.scrollX + layout.getLineLeft(line)
                val right = view.paddingLeft - view.scrollX + layout.width
                val top = view.extendedPaddingTop - view.scrollY + layout.getLineTop(line)
                val bottom = view.extendedPaddingTop - view.scrollY + layout.getLineBottom(line)
                node.setBoundsInParent(
                    Rect(
                        left.toInt().coerceAtMost(right.toInt() - 1).coerceAtLeast(0),
                        top.toInt().coerceAtLeast(0),
                        right.toInt().coerceAtLeast(1),
                        bottom.toInt().coerceAtLeast(1),
                    ),
                )
            }
            return
        }
        when (val card = span.card) {
            is com.cov.justdiary.model.DiaryCard.Location -> {
                val address = com.cov.justdiary.service.LocationCardRules.displayText(card.location)
                val precision = com.cov.justdiary.service.LocationCardRules
                    .effectiveDisplayPrecision(card.location)
                val precisionText =
                    com.cov.justdiary.ui.components.locPrecisionLabelFor(context, precision)
                node.contentDescription = context.getString(
                    com.cov.justdiary.R.string.location_card_a11y,
                    address,
                    precisionText,
                )
            }

            is com.cov.justdiary.model.DiaryCard.Images -> {
                node.contentDescription = context.getString(
                    com.cov.justdiary.R.string.image_card_a11y,
                    card.images.size,
                )
            }
        }
        node.className = "android.widget.Button"
        node.isFocusable = true
        node.isClickable = true
        node.addAction(AccessibilityNodeInfoCompat.ACTION_CLICK)
        node.addAction(
            AccessibilityNodeInfoCompat.AccessibilityActionCompat(
                if (span.card.kind == com.cov.justdiary.model.CardKind.Location) {
                    ACTION_CHANGE_PRECISION
                } else {
                    ACTION_CARD_ACTIONS
                },
                if (span.card.kind == com.cov.justdiary.model.CardKind.Location) {
                    precisionLabel
                } else {
                    actionsLabel
                },
            ),
        )
        if (span.card.kind == com.cov.justdiary.model.CardKind.Location) {
            node.addAction(
                AccessibilityNodeInfoCompat.AccessibilityActionCompat(
                    ACTION_CARD_ACTIONS,
                    actionsLabel,
                ),
            )
        }

        val layout = view.layout
        if (layout != null) {
            val line = virtualViewId
            val left = view.paddingLeft - view.scrollX + layout.getLineLeft(line)
            val right = view.paddingLeft - view.scrollX + layout.width
            val top = view.extendedPaddingTop - view.scrollY + layout.getLineTop(line)
            val bottom = view.extendedPaddingTop - view.scrollY + layout.getLineBottom(line)
            node.setBoundsInParent(
                Rect(
                    left.toInt().coerceAtMost(right.toInt() - 1).coerceAtLeast(0),
                    top.toInt().coerceAtLeast(0),
                    right.toInt().coerceAtLeast(1),
                    bottom.toInt().coerceAtLeast(1),
                ),
            )
        }
    }

    override fun onPerformActionForVirtualView(virtualViewId: Int, action: Int, arguments: Bundle?): Boolean {
        val span = spanAtLine(lineForVirtualId(virtualViewId)) ?: return false
        if (span.pendingLocationId != null) return false
        if (action == AccessibilityNodeInfoCompat.ACTION_CLICK) {
            onActivate(lineForVirtualId(virtualViewId))
            return true
        }
        if (action == ACTION_CHANGE_PRECISION || action == ACTION_CARD_ACTIONS) {
            onLongPress(lineForVirtualId(virtualViewId))
            return true
        }
        return false
    }

    override fun onPopulateEventForVirtualView(virtualViewId: Int, event: AccessibilityEvent) {
        val span = spanAtLine(lineForVirtualId(virtualViewId)) ?: return
        if (span.pendingLocationId != null) {
            event.contentDescription = view.context.getString(com.cov.justdiary.R.string.editor_location_locating)
            return
        }
        event.contentDescription = when (val card = span.card) {
            is com.cov.justdiary.model.DiaryCard.Location ->
                com.cov.justdiary.service.LocationCardRules.displayText(card.location)

            is com.cov.justdiary.model.DiaryCard.Images ->
                card.images.size.toString()
        }
    }

    companion object {
        private const val ACTION_CHANGE_PRECISION = 0x0102_0001
        private const val ACTION_CARD_ACTIONS = 0x0102_0002
    }
}
