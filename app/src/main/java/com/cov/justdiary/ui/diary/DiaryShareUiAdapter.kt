package com.cov.justdiary.ui.diary

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import com.cov.justdiary.R
import com.cov.justdiary.data.ShareLayout
import com.cov.justdiary.model.ContentPart
import com.cov.justdiary.model.DateUtil
import com.cov.justdiary.model.EditBlock
import com.cov.justdiary.service.DateFormats
import com.cov.justdiary.service.ShareIntents
import java.io.File
import java.time.LocalDate

/**
 * 日记分享的界面适配：分享文案拼装、纯文本格式化、剪贴板、系统分享 Intent 与
 * Snackbar 消息映射。
 *
 * 从 [DiaryPageScreen] 拆出：文本拼装方法只接受不可变快照与格式化器，
 * 不触碰 Compose / 主线程状态（`textsFor` / `timeLabel` 会在 IO 线程调用）。
 */
internal class DiaryShareUiAdapter(
    private val context: Context,
) {
    fun shareTextsFor(
        dayKey: String,
        blocks: List<EditBlock>,
        formats: DateFormats,
        appLabel: String,
        locationPrecisionLabels: Map<String, String>,
    ): ShareLayout.ShareTexts {
        val date = DateUtil.parseDayKey(dayKey) ?: LocalDate.now()
        val firstTime = blocks.firstOrNull()?.startTimeUtc ?: 0L
        return ShareLayout.ShareTexts(
            brand = appLabel,
            year = formats.year(date.year),
            date = formats.dateOnly(date),
            weekday = formats.weekdayShort(date),
            // 头部第二行**只有时间**（`read_start_time`）：地点在第一条记录的时间行里
            startLine = if (firstTime > 0) {
                formats.startTimeOnly(formats.timeOf(java.time.Instant.ofEpochMilli(firstTime)))
            } else {
                null
            },
            footerBrand = "$appLabel · JustDiary",
            dayKey = dayKey,
            locationPrecisionLabels = locationPrecisionLabels,
        )
    }

    fun timeLabel(epoch: Long, formats: DateFormats): String =
        formats.timeOf(java.time.Instant.ofEpochMilli(epoch))

    fun plainText(
        dayKey: String,
        blocks: List<EditBlock>,
        partsByBlock: Map<Long, List<ContentPart>>,
        formats: DateFormats,
    ): String {
        val date = DateUtil.parseDayKey(dayKey) ?: LocalDate.now()
        return DiaryText.format(
            title = formats.dayTitle(date),
            blocks = blocks,
            partsByBlock = partsByBlock,
        )
    }

    fun copyText(text: String, label: String): Boolean {
        val clipboard = context.getSystemService(ClipboardManager::class.java)
        return runCatching {
            clipboard?.setPrimaryClip(
                ClipData.newPlainText(label, text),
            )
        }.isSuccess
    }

    fun shareImage(file: File, chooserTitle: String): Boolean =
        runCatching {
            context.startActivity(ShareIntents.shareImage(context, file, chooserTitle))
        }.isSuccess

    fun shareText(text: String, chooserTitle: String): Boolean =
        runCatching {
            context.startActivity(ShareIntents.shareText(context, text, chooserTitle))
        }.isSuccess

    fun snackbarMessage(message: DiaryPageMessage): String = when (message) {
        DiaryPageMessage.SavedToGallery -> context.getString(R.string.share_saved)
        DiaryPageMessage.SaveToGalleryFailed -> context.getString(R.string.share_save_failed)
        DiaryPageMessage.NoShareApp -> context.getString(R.string.share_no_app)
        DiaryPageMessage.TextCopied -> context.getString(R.string.share_text_copied)
    }
}
