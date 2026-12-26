package com.cov.justdiary.ui.components

import androidx.compose.ui.geometry.Rect

/**
 * 图片卡点击时传出的来源信息，用来从缩略图平滑展开 / 回到对应位置。
 *
 * @param index 点击的是图片卡里的第几张（0 起）。
 * @param bounds 该缩略图在窗口坐标系里的像素矩形。
 * @param pageStridePx 多图卡里相邻两页的水平步长；单图卡为 0。
 */
data class ImagePreviewOrigin(
    val index: Int,
    val bounds: Rect,
    val pageStridePx: Float = 0f,
)
