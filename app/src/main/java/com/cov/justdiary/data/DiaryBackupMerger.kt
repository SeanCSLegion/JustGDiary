package com.cov.justdiary.data

import android.database.sqlite.SQLiteDatabase
import com.cov.justdiary.data.db.JustDiarySchema
import com.cov.justdiary.model.ContentFlatten
import com.cov.justdiary.model.ImagePathUtil

/**
 * 备份库的整天合并实现。
 *
 * 从 [DiaryRepository] 拆出：主库、备份库、ImportMode、copyImage 与 FTS 标志由仓库传入；
 * 本类不打开 / 关闭数据库、不获取写锁；旧图片清理与公开入口仍由仓库负责。
 */
internal class DiaryBackupMerger(
    private val searchIndex: DiarySearchIndex,
) {
    data class MergeResult(
        val stats: BackupStats,
        val removedImageSrcs: List<String>,
    )

    fun merge(
        mainDb: SQLiteDatabase,
        backupDb: SQLiteDatabase,
        mode: ImportMode,
        copyImage: (String) -> String,
        ftsSupported: Boolean,
        afterRebuildBeforeCommitForTest: (() -> Unit)? = null,
    ): MergeResult {
        requireBackupSchema(backupDb)
        validateBackupImageSources(backupDb)

        var importedDays = 0
        var skippedDays = 0
        var overwrittenDays = 0
        var importedBlocks = 0
        val removedImageSrcs = mutableListOf<String>()
        var rebuiltBlockCount: Int? = null

        mainDb.beginTransactionNonExclusive()
        try {
            backupDb.rawQuery(JustDiarySchema.SELECT_BACKUP_DIARIES, null).use { diaryCursor ->
                while (diaryCursor.moveToNext()) {
                    val dayKey = diaryCursor.stringOrNull("day_key") ?: ""
                    val existingId = mainDb.rawQuery(
                        JustDiarySchema.SELECT_DIARY_ID_BY_DAY_FOR_MERGE,
                        arrayOf(dayKey),
                    ).use { c -> if (c.moveToFirst()) c.getLong(0) else null }

                    if (mode == ImportMode.SKIP && existingId != null) {
                        skippedDays += 1
                        continue
                    }

                    val backupCreated = diaryCursor.longOrNull("created_utc")
                    val backupUpdated = diaryCursor.longOrNull("updated_utc")
                    val blocks = readBackupBlocks(backupDb, diaryCursor.longOrNull("id") ?: 0L)

                    if (existingId != null) {
                        removedImageSrcs += imageSrcsOfDiary(mainDb, existingId)
                        mainDb.execSQL(JustDiarySchema.DELETE_BLOCKS_OF_DIARY, arrayOf<Any?>(existingId))
                        mainDb.execSQL(JustDiarySchema.DELETE_DIARY_BY_ID, arrayOf<Any?>(existingId))
                        if (ftsSupported) {
                            mainDb.execSQL(JustDiarySchema.FTS_DELETE_BY_DIARY, arrayOf<Any?>(existingId))
                        }
                        overwrittenDays += 1
                    } else {
                        importedDays += 1
                    }

                    val now = System.currentTimeMillis()
                    mainDb.execSQL(
                        JustDiarySchema.INSERT_DIARY,
                        arrayOf<Any?>(dayKey, backupCreated ?: now, backupUpdated ?: now),
                    )
                    val newDiaryId = lastInsertRowId(mainDb)

                    val dayText = StringBuilder()
                    for (block in blocks) {
                        val normalized = ImagePathUtil.normalizeContent(block.contentJson)
                        val rewritten = ContentFlatten.parseContent(normalized).map { part ->
                            part.src?.let { part.copy(src = copyImage(it)) } ?: part
                        }
                        val newJson = ContentFlatten.serializeContent(rewritten)
                        val text = ContentFlatten.flattenContent(newJson)
                        mainDb.execSQL(
                            JustDiarySchema.INSERT_BLOCK,
                            arrayOf<Any?>(
                                newDiaryId,
                                block.startTimeUtc,
                                newJson,
                                text,
                                block.createdUtc,
                                block.updatedUtc,
                            ),
                        )
                        importedBlocks += 1
                        dayText.append(text).append(' ')
                    }

                    val trimmed = dayText.toString().trim()
                    if (trimmed.isNotEmpty()) {
                        mainDb.execSQL(
                            JustDiarySchema.UPDATE_DIARY_TEXTS,
                            arrayOf<Any?>(trimmed.take(40), trimmed, newDiaryId),
                        )
                    }
                    if (ftsSupported) {
                        mainDb.rawQuery(
                            JustDiarySchema.SELECT_DIARY_SUMMARY_FOR_FTS,
                            arrayOf(newDiaryId.toString()),
                        ).use { c ->
                            if (c.moveToFirst()) searchIndex.upsertFtsEntry(mainDb, c.getLong(0), c.getString(1) ?: "")
                        }
                    }
                }
            }

            val hasDataChange = importedDays > 0 || overwrittenDays > 0
            val indexUsable = searchIndex.isIndexUsable(mainDb)
            if (!hasDataChange && indexUsable) {
                // 全 SKIP / 空备份且索引可用：不重建、不写 version、不打印完成日志。
                // 事务照常提交（只读），保持原有的 stats 与数据语义。
            } else {
                rebuiltBlockCount = searchIndex.rebuildSearchIndexData(mainDb)
                afterRebuildBeforeCommitForTest?.invoke()
            }
            mainDb.setTransactionSuccessful()
        } finally {
            mainDb.endTransaction()
        }

        // 只有 endTransaction() 正常返回（索引数据已提交）之后才写版本；
        // 事务回滚或提交抛异常时走不到这里，ready 不会变成 true。
        rebuiltBlockCount?.let { searchIndex.markSearchIndexReady(it) }

        return MergeResult(
            stats = BackupStats(
                importedDays = importedDays,
                skippedDays = skippedDays,
                overwrittenDays = overwrittenDays,
                importedBlocks = importedBlocks,
            ),
            removedImageSrcs = removedImageSrcs,
        )
    }

    private fun lastInsertRowId(db: SQLiteDatabase): Long =
        db.rawQuery("SELECT last_insert_rowid();", null).use { c -> if (c.moveToFirst()) c.getLong(0) else 0L }
}
