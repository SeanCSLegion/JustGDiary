package com.cov.justdiary.ui.settings

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import com.cov.justdiary.R
import androidx.compose.ui.res.stringResource
import com.cov.justdiary.ui.components.ExpressivePageHero

/**
 * 设置页 Hero：与搜索 / 足迹共用 [ExpressivePageHero]（三容器渐变、PageSun、64sp 标题、
 * 支持句）。品牌 pill 统一为设置齿轮图标 + `JUSTDIARY`，不带版本；完整版本只留在关于卡。
 */
@Composable
internal fun SettingsHero(
    /**
     * 状态栏 / 刘海等顶部安全区。背景保持全宽不缩，只有内容从这里往下让。
     * 由设置页在根 Scaffold 去掉顶部 inset 后传入（见 `AppTab.drawsBehindStatusBar`）。
     */
    topInset: Dp,
    modifier: Modifier = Modifier,
) {
    ExpressivePageHero(
        title = stringResource(R.string.settings_title),
        tagline = stringResource(R.string.settings_hero_tagline),
        brandIcon = Icons.Filled.Settings,
        topInset = topInset,
        modifier = modifier,
    )
}
