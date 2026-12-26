package com.cov.justdiary.data

import android.database.sqlite.SQLiteDatabase
import com.cov.justdiary.data.db.JustDiarySchema
import java.io.File

/**
 * 备份快照的数据库工作。
 *
 * 从 [DiaryRepository] 拆出：数据库由仓库传入；本类不打开 / 关闭数据库、不获取锁，
 * 调度与公开入口仍由仓库负责。
 */
internal class DiaryBackupSnapshot {
    fun snapshotDatabaseTo(db: SQLiteDatabase, target: File) {
        target.parentFile?.mkdirs()
        if (target.exists() && !target.delete()) {
            throw BackupException.Database("无法删除旧的快照文件：${target.absolutePath}")
        }
        db.execSQL(JustDiarySchema.vacuumInto(target.absolutePath))
    }

    fun rawBlocksForBackup(db: SQLiteDatabase): List<Pair<Long, String>> =
        db.rawQuery(JustDiarySchema.SELECT_BLOCKS_FOR_INDEX, null).use { c ->
            buildList { while (c.moveToNext()) add(c.getLong(0) to (c.getString(1) ?: "[]")) }
        }
}
