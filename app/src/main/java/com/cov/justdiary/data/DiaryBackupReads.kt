package com.cov.justdiary.data

import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import com.cov.justdiary.data.db.JustDiarySchema
import com.cov.justdiary.model.ImagePathUtil

/**
 * 备份合并的读取侧：**严格按 2.0 schema 读取**。
 *
 * 1.x 备份（缺地点列 / 有 `diary_flag`）在 manifest 版本检查处就已经被拒绝；
 * 这里再校验一次数据库结构与 `user_version`，避免一个改过 manifest 的旧包被半导入。
 */

/** 某一天全部片段的 `content_json` 里引用到的图片键（OVERWRITE 前用来清理旧图）。 */
internal fun imageSrcsOfDiary(db: SQLiteDatabase, diaryId: Long): List<String> =
    db.rawQuery(
        "SELECT content_json FROM edit_block WHERE diary_id = ?;",
        arrayOf(diaryId.toString()),
    ).use { c ->
        buildList {
            while (c.moveToNext()) {
                addAll(ImagePathUtil.collectImageSrcs(c.getString(0) ?: "[]"))
            }
        }
    }

/** 导入前置校验：备份库中每个 `content_json.src` 都必须是 `images/<safe-name>`。 */
internal fun validateBackupImageSources(backupDb: SQLiteDatabase) {
    backupDb.rawQuery("SELECT content_json FROM edit_block;", null).use { cursor ->
        while (cursor.moveToNext()) {
            val raw = cursor.getString(0) ?: continue
            val srcs = runCatching { ImagePathUtil.collectImageSrcs(raw) }.getOrElse {
                throw BackupException.InvalidManifest("备份里有无法解析的 content_json：${it.message}")
            }
            for (src in srcs) {
                if (!ImagePathUtil.isValidImportSrc(src)) {
                    throw BackupException.InvalidManifest("备份包含非法图片路径：$src")
                }
            }
        }
    }
}

/** 2.0 备份库必须具备的表与列；不满足时整包拒绝。 */
internal fun requireBackupSchema(backupDb: SQLiteDatabase) {
    val version = backupDb.rawQuery("PRAGMA user_version;", null).use {
        if (it.moveToFirst()) it.getInt(0) else 0
    }
    // formatVersion=2 自 2.0 起的数据列与 content_json 格式相同；v5 备份仍可按同一
    // 数据契约合并，不因为本机升级到 v6 就拒绝用户旧版本导出的合法备份。
    if (version !in JustDiarySchema.SUPPORTED_BACKUP_SCHEMA_VERSIONS) {
        throw BackupException.InvalidVersion(version)
    }
    val tables = backupDb.rawQuery(
        "SELECT name FROM sqlite_master WHERE type='table';",
        null,
    ).use { c -> buildSet { while (c.moveToNext()) add(c.getString(0)) } }
    if (JustDiarySchema.TABLE_DIARY !in tables || JustDiarySchema.TABLE_EDIT_BLOCK !in tables) {
        throw BackupException.InvalidManifest("备份缺少 2.0 数据表")
    }
    val blockColumns = tableColumnsOf(backupDb, JustDiarySchema.TABLE_EDIT_BLOCK)
    val required = setOf(
        "id", "diary_id", "start_time_utc", "content_json", "search_text", "created_utc", "updated_utc",
    )
    if (!blockColumns.containsAll(required) || blockColumns.size != required.size) {
        throw BackupException.InvalidManifest("备份的 edit_block 不是 2.0 schema")
    }
}

/** 读备份库里某一天的片段；只读 2.0 的 7 列。 */
internal fun readBackupBlocks(backupDb: SQLiteDatabase, diaryId: Long): List<BackupBlockRow> =
    backupDb.rawQuery(
        JustDiarySchema.SELECT_BACKUP_BLOCKS_OF_DIARY,
        arrayOf(diaryId.toString()),
    ).use { c ->
        buildList {
            while (c.moveToNext()) {
                add(
                    BackupBlockRow(
                        startTimeUtc = c.longOrNull("start_time_utc") ?: 0L,
                        contentJson = c.stringOrNull("content_json") ?: "[]",
                        createdUtc = c.longOrNull("created_utc") ?: 0L,
                        updatedUtc = c.longOrNull("updated_utc") ?: 0L,
                    ),
                )
            }
        }
    }

internal fun tableColumnsOf(db: SQLiteDatabase, table: String): Set<String> =
    db.rawQuery("PRAGMA table_info($table);", null).use { c ->
        val index = c.getColumnIndex("name")
        buildSet { while (c.moveToNext()) if (index >= 0) add(c.getString(index)) }
    }

/** 备份库里一条片段的中间表示。 */
internal data class BackupBlockRow(
    val startTimeUtc: Long,
    val contentJson: String,
    val createdUtc: Long,
    val updatedUtc: Long,
)

internal fun Cursor.stringOrNull(name: String): String? {
    val index = getColumnIndex(name)
    return if (index < 0 || isNull(index)) null else getString(index)
}

internal fun Cursor.longOrNull(name: String): Long? {
    val index = getColumnIndex(name)
    return if (index < 0 || isNull(index)) null else getLong(index)
}
