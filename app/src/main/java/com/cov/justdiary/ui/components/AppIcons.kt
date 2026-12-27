package com.cov.justdiary.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

/**
 * 本设计需要、但 `material-icons-core` 里没有的图标。
 *
 * ## 为什么不引 `material-icons-extended`
 *
 * 这里按需内联 Material Symbols path，避免为少量图标引入大型依赖。
 *
 * 用法与 `Icons.Filled.*` 完全一样：`Icon(AppIcons.CalendarMonth, contentDescription = …)`。
 */
object AppIcons {

    /** `calendar_month`：日历 + 一个代表"某一天"的小方块。主导航「日记」用。 */
    val CalendarMonth: ImageVector by lazy {
        materialIcon(
            "CalendarMonth",
            "M19 3h-1V1h-2v2H8V1H6v2H5c-1.11 0-1.99.9-1.99 2L3 19c0 1.1.89 2 2 2h14c1.1 0 2-.9 2-2V5c0-1.1-.9-2-2-2zm0 16H5V8h14v11zM7 10h5v5H7z",
        )
    }

    /** `directions_walk`：行走的人。主导航「足迹」用。 */
    val DirectionsWalk: ImageVector by lazy {
        materialIcon(
            "DirectionsWalk",
            "M13.5 5.5c1.1 0 2-.9 2-2s-.9-2-2-2-2 .9-2 2 .9 2 2 2zM9.8 8.9L7 23h2.1l1.8-8 2.1 2v6h2v-7.5l-2.1-2 .6-3C14.8 12 16.8 13 19 13v-2c-1.9 0-3.5-1-4.3-2.4l-1-1.6c-.4-.6-1-1-1.7-1-.3 0-.5.1-.8.1L6 8.3V13h2V9.6l1.8-.7",
        )
    }

/** `language`：语言 / 地区。 */
    val Language: ImageVector by lazy {
        materialIcon(
            "Language",
            "M11.99 2C6.47 2 2 6.48 2 12s4.47 10 9.99 10C17.52 22 22 17.52 22 12S17.52 2 11.99 2zm6.93 6h-2.95c-.32-1.25-.78-2.45-1.38-3.56 1.84.63 3.37 1.91 4.33 3.56zM12 4.04c.83 1.2 1.48 2.53 1.91 3.96h-3.82c.43-1.43 1.08-2.76 1.91-3.96zM4.26 14C4.1 13.36 4 12.69 4 12s.1-1.36.26-2h3.38c-.08.66-.14 1.32-.14 2s.06 1.34.14 2H4.26zm.82 2h2.95c.32 1.25.78 2.45 1.38 3.56-1.84-.63-3.37-1.9-4.33-3.56zm2.95-8H5.08c.96-1.66 2.49-2.93 4.33-3.56C8.81 5.55 8.35 6.75 8.03 8zM12 19.96c-.83-1.2-1.48-2.53-1.91-3.96h3.82c-.43 1.43-1.08 2.76-1.91 3.96zM14.34 14H9.66c-.09-.66-.16-1.32-.16-2s.07-1.35.16-2h4.68c.09.65.16 1.32.16 2s-.07 1.34-.16 2zm.25 5.56c.6-1.11 1.06-2.31 1.38-3.56h2.95c-.96 1.65-2.49 2.93-4.33 3.56zM16.36 14c.08-.66.14-1.32.14-2s-.06-1.34-.14-2h3.38c.16.64.26 1.31.26 2s-.1 1.36-.26 2h-3.38z",
        )
    }

    /** `palette`：动态取色 / 主题色。 */
    val Palette: ImageVector by lazy {
        materialIcon(
            "Palette",
            "M12 3c-4.97 0-9 4.03-9 9s4.03 9 9 9c.83 0 1.5-.67 1.5-1.5 0-.39-.15-.74-.39-1.01-.23-.26-.38-.61-.38-.99 0-.83.67-1.5 1.5-1.5H16c2.76 0 5-2.24 5-5 0-4.42-4.03-8-9-8zm-5.5 9c-.83 0-1.5-.67-1.5-1.5S5.67 9 6.5 9 8 9.67 8 10.5 7.33 12 6.5 12zm3-4C8.67 8 8 7.33 8 6.5S8.67 5 9.5 5s1.5.67 1.5 1.5S10.33 8 9.5 8zm5 0c-.83 0-1.5-.67-1.5-1.5S13.67 5 14.5 5s1.5.67 1.5 1.5S15.33 8 14.5 8zm3 4c-.83 0-1.5-.67-1.5-1.5S16.67 9 17.5 9s1.5.67 1.5 1.5-.67 1.5-1.5 1.5z",
        )
    }

    /** `dark_mode`：深色模式（月牙）。 */
    val DarkMode: ImageVector by lazy {
        materialIcon(
            "DarkMode",
            "M12 3c-4.97 0-9 4.03-9 9s4.03 9 9 9 9-4.03 9-9c0-.46-.04-.92-.1-1.36-.98 1.37-2.58 2.26-4.4 2.26-2.98 0-5.4-2.42-5.4-5.4 0-1.81.89-3.42 2.26-4.4-.44-.06-.9-.1-1.36-.1z",
        )
    }

    /** `light_mode`：浅色模式。 */
    val LightMode: ImageVector by lazy {
        materialIcon(
            "LightMode",
            "M12 7c-2.76 0-5 2.24-5 5s2.24 5 5 5 5-2.24 5-5-2.24-5-5-5zM2 13h2c.55 0 1-.45 1-1s-.45-1-1-1H2c-.55 0-1 .45-1 1s.45 1 1 1zm18 0h2c.55 0 1-.45 1-1s-.45-1-1-1h-2c-.55 0-1 .45-1 1s.45 1 1 1zM11 2v2c0 .55.45 1 1 1s1-.45 1-1V2c0-.55-.45-1-1-1s-1 .45-1 1zm0 18v2c0 .55.45 1 1 1s1-.45 1-1v-2c0-.55-.45-1-1-1s-1 .45-1 1zM5.99 4.58c-.39-.39-1.03-.39-1.41 0-.39.39-.39 1.03 0 1.41l1.06 1.06c.39.39 1.03.39 1.41 0s.39-1.03 0-1.41L5.99 4.58zm12.37 12.37c-.39-.39-1.03-.39-1.41 0-.39.39-.39 1.03 0 1.41l1.06 1.06c.39.39 1.03.39 1.41 0 .39-.39.39-1.03 0-1.41l-1.06-1.06zm1.06-10.96c.39-.39.39-1.03 0-1.41-.39-.39-1.03-.39-1.41 0l-1.06 1.06c-.39.39-.39 1.03 0 1.41s1.03.39 1.41 0l1.06-1.06zM7.05 18.36c.39-.39.39-1.03 0-1.41-.39-.39-1.03-.39-1.41 0l-1.06 1.06c-.39.39-.39 1.03 0 1.41s1.03.39 1.41 0l1.06-1.06z",
        )
    }

    /** `contrast`：跟随系统主题。 */
    val Contrast: ImageVector by lazy {
        materialIcon(
            "Contrast",
            "M12 2C6.48 2 2 6.48 2 12s4.48 10 10 10 10-4.48 10-10S17.52 2 12 2zm0 18V4c4.41 0 8 3.59 8 8s-3.59 8-8 8z",
        )
    }

    /** `wallpaper`：动态取色 / 壁纸取色。 */
    val Wallpaper: ImageVector by lazy {
        materialIcon(
            "Wallpaper",
            "M4 4h7V2H4c-1.1 0-2 .9-2 2v7h2V4zm6 9l-4 5h12l-3-4-2.03 2.71L10 13zm7-4.5c0-.83-.67-1.5-1.5-1.5S14 7.67 14 8.5s.67 1.5 1.5 1.5S17 9.33 17 8.5zM20 2h-7v2h7v7h2V4c0-1.1-.9-2-2-2zm0 18h-7v2h7c1.1 0 2-.9 2-2v-7h-2v7zM4 13H2v7c0 1.1.9 2 2 2h7v-2H4v-7z",
        )
    }

    /** `auto_awesome`：品牌 pill / 页脚的小星芒。 */
    val AutoAwesome: ImageVector by lazy {
        materialIcon(
            "AutoAwesome",
            "M19 9l1.25-2.75L23 5l-2.75-1.25L19 1l-1.25 2.75L15 5l2.75 1.25L19 9zm-7.5.5L9 4 6.5 9.5 1 12l5.5 2.5L9 20l2.5-5.5L17 12l-5.5-2.5zM19 15l-1.25 2.75L15 19l2.75 1.25L19 23l1.25-2.75L23 19l-2.75-1.25L19 15z",
        )
    }

    /** `schedule`：时刻。 */
    val Schedule: ImageVector by lazy {
        materialIcon(
            "Schedule",
            "M11.99 2C6.47 2 2 6.48 2 12s4.47 10 9.99 10C17.52 22 22 17.52 22 12S17.52 2 11.99 2zM12 20c-4.42 0-8-3.58-8-8s3.58-8 8-8 8 3.58 8 8-3.58 8-8 8zm.5-13H11v6l5.25 3.15.75-1.23-4.5-2.67z",
        )
    }

    /** `image`：图片（内联图占位与「缺图」提示）。 */
    val Image: ImageVector by lazy {
        materialIcon(
            "Image",
            "M21 19V5c0-1.1-.9-2-2-2H5c-1.1 0-2 .9-2 2v14c0 1.1.9 2 2 2h14c1.1 0 2-.9 2-2zM8.5 13.5l2.5 3.01L14.5 12l4.5 6H5l3.5-4.5z",
        )
    }

    /** `tune`：自定义布局（足迹页头）。 */
    val Tune: ImageVector by lazy {
        materialIcon(
            "Tune",
            "M3 17v2h6v-2H3zM3 5v2h10V5H3zm10 16v-2h8v-2h-8v-2h-2v6h2zM7 9v2H3v2h4v2h2V9H7zm14 4v-2H11v2h10zm-6-4h2V7h4V5h-4V3h-2v6z",
        )
    }

    /** `add_location`：插入地点（编辑顶栏）。 */
    val AddLocation: ImageVector by lazy {
        materialIcon(
            "AddLocation",
            "M12 2C8.13 2 5 5.13 5 9c0 5.25 7 13 7 13s7-7.75 7-13c0-3.87-3.13-7-7-7zm4 8h-3v3h-2v-3H8V8h3V5h2v3h3v2z",
        )
    }

    /** `place`：地点。 */
    val Place: ImageVector by lazy {
        materialIcon(
            "Place",
            "M12 2C8.13 2 5 5.13 5 9c0 5.25 7 13 7 13s7-7.75 7-13c0-3.87-3.13-7-7-7zm0 9.5c-1.38 0-2.5-1.12-2.5-2.5s1.12-2.5 2.5-2.5 2.5 1.12 2.5 2.5-1.12 2.5-2.5 2.5z",
        )
    }

    /** `my_location`：定位权限 / 当前位置。 */
    val MyLocation: ImageVector by lazy {
        materialIcon(
            "MyLocation",
            "M12 8c-2.21 0-4 1.79-4 4s1.79 4 4 4 4-1.79 4-4-1.79-4-4-4zm8.94 3c-.46-4.17-3.77-7.48-7.94-7.94V1h-2v2.06C6.83 3.52 3.52 6.83 3.06 11H1v2h2.06c.46 4.17 3.77 7.48 7.94 7.94V23h2v-2.06c4.17-.46 7.48-3.77 7.94-7.94H23v-2h-2.06z",
        )
    }

    /** `edit`：编辑 / 历史日记可改。 */
    val Edit: ImageVector by lazy {
        materialIcon(
            "Edit",
            "M3 17.25V21h3.75L17.81 9.94l-3.75-3.75L3 17.25zM20.71 7.04c.39-.39.39-1.02 0-1.41l-2.34-2.34a.9959.9959 0 0 0-1.41 0l-1.83 1.83 3.75 3.75 1.83-1.83z",
        )
    }

    /** `notifications`：提醒。 */
    val Notifications: ImageVector by lazy {
        materialIcon(
            "Notifications",
            "M12 22c1.1 0 2-.9 2-2h-4c0 1.1.89 2 2 2zm6-6v-5c0-3.07-1.64-5.64-4.5-6.32V4c0-.83-.67-1.5-1.5-1.5s-1.5.67-1.5 1.5v.68C7.63 5.36 6 7.92 6 11v5l-2 2v1h16v-1l-2-2z",
        )
    }

    /** `upload` / `download`：导出 / 导入备份。 */
    val Upload: ImageVector by lazy {
        materialIcon("Upload", "M9 16h6v-6h4l-7-7-7 7h4zm-4 2h14v2H5z")
    }

    val Download: ImageVector by lazy {
        materialIcon("Download", "M19 9h-4V3H9v6H5l7 7 7-7zM5 18v2h14v-2H5z")
    }

    /** `info`：版本 / 关于。 */
    val Info: ImageVector by lazy {
        materialIcon("Info", "M12 2C6.48 2 2 6.48 2 12s4.48 10 10 10 10-4.48 10-10S17.52 2 12 2zm1 15h-2v-6h2v6zm0-8h-2V7h2v2z")
    }

    /** `system_update`：检查更新。 */
    val SystemUpdate: ImageVector by lazy {
        materialIcon(
            "SystemUpdate",
            "M17 1H7c-1.1 0-2 .9-2 2v18c0 1.1.9 2 2 2h10c1.1 0 2-.9 2-2V3c0-1.1-.9-2-2-2zm0 18H7V5h10v14zm-1-6h-3V8h-2v5H8l4 4 4-4z",
        )
    }

    /** `key`：更新镜像凭证。 */
    val Key: ImageVector by lazy {
        materialIcon(
            "Key",
            "M12.65 10C11.83 7.67 9.61 6 7 6c-3.31 0-6 2.69-6 6s2.69 6 6 6c2.61 0 4.83-1.67 5.65-4H17v4h4v-4h2v-4H12.65zM7 14c-1.1 0-2-.9-2-2s.9-2 2-2 2 .9 2 2-.9 2-2 2z",
        )
    }

    /** `error`：错误 / 失败结果。 */
    val Error: ImageVector by lazy {
        materialIcon(
            "Error",
            "M12 2C6.48 2 2 6.48 2 12s4.48 10 10 10 10-4.48 10-10S17.52 2 12 2zm1 15h-2v-2h2v2zm0-4h-2V7h2v6z",
        )
    }

    /** `history`：最近搜索（动作型历史 chip）。 */
    val History: ImageVector by lazy {
        materialIcon(
            "History",
            "M13 3c-4.97 0-9 4.03-9 9H1l3.89 3.89.07.14L9 12H6c0-3.87 3.13-7 7-7s7 3.13 7 7-3.13 7-7 7c-1.93 0-3.68-.79-4.94-2.06l-1.42 1.42C8.27 19.99 10.51 21 13 21c4.97 0 9-4.03 9-9s-4.03-9-9-9zm-1 5v5l4.28 2.54.72-1.21-3.5-2.08V8H12z",
        )
    }

    /** `search_off`：无结果状态。 */
    val SearchOff: ImageVector by lazy {
        materialIcon(
            "SearchOff",
            "M15.5,14h-0.79l-0.28-0.27C15.41,12.59,16,11.11,16,9.5C16,5.91,13.09,3,9.5,3C6.08,3,3.28,5.64,3.03,9h2.02 " +
                "C5.3,6.75,7.18,5,9.5,5C11.99,5,14,7.01,14,9.5S11.99,14,9.5,14c-0.17,0-0.33-0.03-0.5-0.05v2.02C9.17,15.99,9.33,16,9.5,16 " +
                "c1.61,0,3.09-0.59,4.23-1.57L14,14.71v0.79l5,4.99L20.49,19L15.5,14z " +
                "M6.47,10.82 L4,13.29 L1.53,10.82 L0.82,11.53 L3.29,14 L0.82,16.47 L1.53,17.18 L4,14.71 L6.47,17.18 L7.18,16.47 L4.71,14 L7.18,11.53 Z",
        )
    }

    /** `manage_search`：索引准备状态。 */
    val ManageSearch: ImageVector by lazy {
        materialIcon(
            "ManageSearch",
            "M7,9H2V7h5V9z M7,12H2v2h5V12z M20.59,19l-3.83-3.83C15.96,15.69,15.02,16,14,16c-2.76,0-5-2.24-5-5s2.24-5,5-5s5,2.24,5,5 " +
                "c0,1.02-0.31,1.96-0.83,2.75L22,17.59L20.59,19z M17,11c0-1.65-1.35-3-3-3s-3,1.35-3,3s1.35,3,3,3S17,12.65,17,11z M2,19h10v-2H2 " +
                "V19z",
        )
    }

    /** `insights`：足迹累计卡。 */
    val Insights: ImageVector by lazy {
        materialIcon(
            "Insights",
            "M21,8c-1.45,0-2.26,1.44-1.93,2.51l-3.55,3.56c-0.3-0.09-0.74-0.09-1.04,0l-2.55-2.55C12.27,10.45,11.46,9,10,9 " +
                "c-1.45,0-2.27,1.44-1.93,2.52l-4.56,4.55C2.44,15.74,1,16.55,1,18c0,1.1,0.9,2,2,2c1.45,0,2.26-1.44,1.93-2.51l4.55-4.56 " +
                "c0.3,0.09,0.74,0.09,1.04,0l2.55,2.55C12.73,16.55,13.54,18,15,18c1.45,0,2.27-1.44,1.93-2.52l3.56-3.55 " +
                "C21.56,12.26,23,11.45,23,10C23,8.9,22.1,8,21,8z " +
                "M15,9 L15.94,6.93 L18,6 L15.94,5.07 L15,3 L14.08,5.07 L12,6 L14.08,6.93 Z " +
                "M3.5,11 L4,9 L6,8.5 L4,8 L3.5,6 L3,8 L1,8.5 L3,9 Z",
        )
    }

    /** `local_fire_department`：足迹连续记录卡。 */
    val LocalFireDepartment: ImageVector by lazy {
        materialIcon(
            "LocalFireDepartment",
            "M19.48,12.35c-1.57-4.08-7.16-4.3-5.81-10.23c0.1-0.44-0.37-0.78-0.75-0.55C9.29,3.71,6.68,8,8.87,13.62 " +
                "c0.18,0.46-0.36,0.89-0.75,0.59c-1.81-1.37-2-3.34-1.84-4.75c0.06-0.52-0.62-0.77-0.91-0.34C4.69,10.16,4,11.84,4,14.37 " +
                "c0.38,5.6,5.11,7.32,6.81,7.54c2.43,0.31,5.06-0.14,6.95-1.87C19.84,18.11,20.6,15.03,19.48,12.35z M10.2,17.38 " +
                "c1.44-0.35,2.18-1.39,2.38-2.31c0.33-1.43-0.96-2.83-0.09-5.09c0.33,1.87,3.27,3.04,3.27,5.08C15.84,17.59,13.1,19.76,10.2,17.38z",
        )
    }

    /** `emoji_events`：足迹月度之最卡。 */
    val EmojiEvents: ImageVector by lazy {
        materialIcon(
            "EmojiEvents",
            "M19,5h-2V3H7v2H5C3.9,5,3,5.9,3,7v1c0,2.55,1.92,4.63,4.39,4.94c0.63,1.5,1.98,2.63,3.61,2.96V19H7v2h10v-2h-4v-3.1 " +
                "c1.63-0.33,2.98-1.46,3.61-2.96C19.08,12.63,21,10.55,21,8V7C21,5.9,20.1,5,19,5z M5,8V7h2v3.82C5.84,10.4,5,9.3,5,8z M19,8 " +
                "c0,1.3-0.84,2.4-2,2.82V7h2V8z",
        )
    }

    /** `calendar_view_week`：足迹星期分布卡。 */
    val CalendarViewWeek: ImageVector by lazy {
        materialIcon(
            "CalendarViewWeek",
            "M20,4H4C2.9,4,2,4.9,2,6v12c0,1.1,0.9,2,2,2h16c1.1,0,2-0.9,2-2V6C22,4.9,21.1,4,20,4z M13,6h2.5v12H13V6z M11,18H8.5V6H11 " +
                "V18z M4,6h2.5v12H4V6z M20,18h-2.5V6H20V18z",
        )
    }

    /** 把 Material Symbols 的 24dp path 数据变成 [ImageVector]（填充色留黑，由 `Icon` 着色）。 */

    // ---------------------------------------------------------------- 编辑器格式栏（9 键）
    //
    // Material Symbols 使用 24dp 网格。

    /** `format_size`：段落样式（大标题 / 小标题 / 正文）。 */
    val FormatSize: ImageVector by lazy {
        materialIcon("FormatSize", "M9 4v3h5v12h3V7h5V4H9zm-6 8h3v7h3v-7h3V9H3v3z")
    }

    /** `expand_more`：下拉指示（段落样式是**菜单**，不是开关）。 */
    val ExpandMore: ImageVector by lazy {
        materialIcon("ExpandMore", "M16.59 8.59L12 13.17 7.41 8.59 6 10l6 6 6-6z")
    }

    /** `format_align_center`：居中。 */
    val AlignCenter: ImageVector by lazy {
        materialIcon("AlignCenter", "M7 15v2h10v-2H7zm-4 6h18v-2H3v2zm0-8h18v-2H3v2zm4-6v2h10V7H7zM3 3v2h18V3H3z")
    }

    /** `format_list_bulleted`：列表。 */
    val BulletList: ImageVector by lazy {
        materialIcon(
            "BulletList",
            "M4 10.5c-.83 0-1.5.67-1.5 1.5s.67 1.5 1.5 1.5 1.5-.67 1.5-1.5-.67-1.5-1.5-1.5zm0-6c-.83 0-1.5.67-1.5 1.5S3.17 7.5 4 7.5 5.5 6.83 5.5 6 4.83 4.5 4 4.5zm0 12c-.83 0-1.5.68-1.5 1.5s.68 1.5 1.5 1.5 1.5-.68 1.5-1.5-.67-1.5-1.5-1.5zM7 19h14v-2H7v2zm0-6h14v-2H7v2zm0-8v2h14V5H7z",
        )
    }

    /** `checklist`：待办。 */
    val Checklist: ImageVector by lazy {
        materialIcon(
            "Checklist",
            "M22 7h-9v2h9V7zm0 8h-9v2h9v-2zM5.54 11L2 7.46l1.41-1.41 2.12 2.12 4.24-4.24 1.41 1.41L5.54 11zm0 8L2 15.46l1.41-1.41 2.12 2.12 4.24-4.24 1.41 1.41L5.54 19z",
        )
    }

    /** `format_quote`：引用（**不在**段落样式菜单里，它有自己的按钮）。 */
    val Quote: ImageVector by lazy {
        materialIcon("Quote", "M6 17h3l2-4V7H5v6h3zm8 0h3l2-4V7h-6v6h3z")
    }

    /** `format_bold`：粗体。 */
    val Bold: ImageVector by lazy {
        materialIcon(
            "Bold",
            "M15.6 10.79c.97-.67 1.65-1.77 1.65-2.79 0-2.26-1.75-4-4-4H7v14h7.04c2.09 0 3.71-1.7 3.71-3.79 0-1.52-.86-2.82-2.15-3.42zM10 6.5h3c.83 0 1.5.67 1.5 1.5s-.67 1.5-1.5 1.5h-3v-3zm3.5 9H10v-3h3.5c.83 0 1.5.67 1.5 1.5s-.67 1.5-1.5 1.5z",
        )
    }

    /** `format_italic`：斜体。 */
    val Italic: ImageVector by lazy {
        materialIcon("Italic", "M10 4v3h2.21l-3.42 8H6v3h8v-3h-2.21l3.42-8H18V4z")
    }

    /** `strikethrough`：删除线。 */
    val Strikethrough: ImageVector by lazy {
        materialIcon(
            "Strikethrough",
            "M7.24 8.75c-.26-.48-.39-1.03-.39-1.67 0-.61.13-1.16.4-1.67.26-.5.63-.93 1.11-1.29.48-.35 1.05-.63 1.72-.83.66-.19 1.39-.29 2.18-.29.81 0 1.54.11 2.21.34.66.22 1.23.54 1.69.94.47.4.83.88 1.08 1.43.25.55.38 1.15.38 1.81h-3.01c0-.31-.05-.59-.15-.85-.09-.27-.24-.49-.44-.68-.2-.19-.45-.33-.75-.44-.3-.1-.66-.16-1.06-.16-.39 0-.74.04-1.03.13-.29.09-.53.21-.72.36-.19.16-.34.34-.44.55-.1.21-.16.43-.16.66 0 .25.05.48.16.68.11.2.28.39.51.55.23.16.53.31.9.44.36.13.79.26 1.28.38h.03c.34.08.68.17 1.02.28h6.77v3H7.24zM21 14c0 .34-.02.66-.06.97-.04.31-.11.6-.21.87-.1.27-.24.52-.43.75-.19.23-.42.43-.7.6-.28.17-.61.3-.99.4-.38.1-.81.15-1.29.15-.9 0-1.68-.17-2.33-.5-.65-.33-1.16-.78-1.52-1.34-.36-.56-.54-1.2-.54-1.92h3.01c0 .34.07.63.21.86.14.23.33.42.57.55.24.13.52.2.83.2.3 0 .55-.05.76-.14.21-.09.38-.22.51-.38.13-.16.23-.35.29-.56.06-.21.09-.44.09-.68 0-.24-.03-.47-.1-.68-.07-.21-.17-.4-.3-.56-.13-.16-.29-.29-.47-.38H21z",
        )
    }

    /** `format_underlined`：下划线。 */
    val Underline: ImageVector by lazy {
        materialIcon(
            "Underline",
            "M12 17c3.31 0 6-2.69 6-6V3h-2.5v8c0 1.93-1.57 3.5-3.5 3.5S8.5 12.93 8.5 11V3H6v8c0 3.31 2.69 6 6 6zm-7 2v2h14v-2H5z",
        )
    }

    private fun materialIcon(name: String, pathData: String): ImageVector =
        ImageVector.Builder(
            name = name,
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).addPath(
            pathData = addPathNodes(pathData),
            fill = SolidColor(Color.Black),
        ).build()
}
