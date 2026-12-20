package com.cov.justdiary.data.db

/**
 * 2.0 数据库 schema 与全部 SQL。
 *
 * 2.0 是**破坏式**升级：`edit_block` 不再保存任何地点列，`diary_flag` 表被删除。
 * 地点成为 `content_json` 里的内容卡（见 `ContentLocation`），因此这里只保留
 * 真正有读取点的派生列（`summary` / `search_text`）。
 *
 * 表 / 列名仍与 iOS 的 1.x 基线同名（`diary`、`edit_block`、`diary_fts`），
 * 方便阅读与后续跨端讨论；但 2.0 **不承诺**兼容 1.x 备份或 iOS 备份。
 */
object JustDiarySchema {

    const val DB_NAME: String = "just_diary.db"

    /** 当前 2.x schema 版本；1.5.8 是 4（1.x 仍按 clean break 清空重建）。 */
    const val VERSION: Int = 6

    /** 仍能按 2.0 数据契约读取/合并的 formatVersion=2 备份 schema 版本。 */
    val SUPPORTED_BACKUP_SCHEMA_VERSIONS: IntRange = 5..VERSION

    const val TABLE_DIARY: String = "diary"
    const val TABLE_EDIT_BLOCK: String = "edit_block"
    const val TABLE_DIARY_FTS: String = "diary_fts"

    // ------------------------------------------------------------------ 建表

    const val CREATE_DIARY: String = """
        CREATE TABLE IF NOT EXISTS diary (
          id INTEGER PRIMARY KEY AUTOINCREMENT,
          day_key TEXT NOT NULL UNIQUE,
          summary TEXT NOT NULL DEFAULT '',
          search_text TEXT NOT NULL DEFAULT '',
          created_utc INTEGER NOT NULL,
          updated_utc INTEGER NOT NULL
        );
    """

    const val CREATE_EDIT_BLOCK: String = """
        CREATE TABLE IF NOT EXISTS edit_block (
          id INTEGER PRIMARY KEY AUTOINCREMENT,
          diary_id INTEGER NOT NULL,
          start_time_utc INTEGER NOT NULL,
          content_json TEXT NOT NULL DEFAULT '{"parts":[],"v":3}',
          search_text TEXT NOT NULL DEFAULT '',
          created_utc INTEGER NOT NULL,
          updated_utc INTEGER NOT NULL
        );
    """

    val CREATE_INDICES: List<String> = listOf(
        "CREATE INDEX IF NOT EXISTS idx_block_diary ON edit_block(diary_id);",
        "CREATE INDEX IF NOT EXISTS idx_block_start ON edit_block(start_time_utc);",
        // v6：按天按开始时间读取片段的联合索引。
        "CREATE INDEX IF NOT EXISTS idx_block_diary_start ON edit_block(diary_id, start_time_utc);",
    )

    // ------------------------------------------------------------------ FTS5

    const val CREATE_FTS: String =
        "CREATE VIRTUAL TABLE IF NOT EXISTS diary_fts USING fts5(diary_id UNINDEXED, text, tokenize='unicode61');"

    const val FTS_TABLE_EXISTS: String =
        "SELECT name FROM sqlite_master WHERE type='table' AND name='diary_fts';"

    const val FTS_DELETE_ALL: String = "DELETE FROM diary_fts;"
    const val FTS_DELETE_BY_DIARY: String = "DELETE FROM diary_fts WHERE diary_id = ?;"
    const val FTS_INSERT: String = "INSERT INTO diary_fts(diary_id, text) VALUES (?, ?);"
    const val FTS_SOURCE_ROWS: String = "SELECT id, search_text FROM diary WHERE search_text <> '';"

    // ------------------------------------------------------------------ 读

    const val SELECT_DIARY_BY_DAY: String = "SELECT * FROM diary WHERE day_key = ?;"

    /** 日历上的"有日记"标记：直接查 `diary.day_key`（2.0 不再有 `diary_flag` 副本）。 */
    const val SELECT_DIARY_FLAGS_RANGE: String =
        "SELECT day_key FROM diary WHERE day_key >= ? AND day_key <= ?;"

    const val SELECT_BLOCKS_BY_DIARY: String =
        "SELECT * FROM edit_block WHERE diary_id = ? ORDER BY start_time_utc ASC;"

    const val SELECT_ALL_BLOCKS: String = "SELECT * FROM edit_block;"

    const val SELECT_BLOCKS_FOR_INDEX: String = "SELECT id, content_json FROM edit_block ORDER BY id;"

    /**
     * 足迹统计的轻量查询：只取三列，不读 `search_text`，避免把整库文本读进内存。
     *
     * `day_key` 是日记归属日（连续天数以它为准），`start_time_utc` 是片段本地时刻
     * （时段 / 星期分桶以它为准）。
     */
    const val STATS_ROWS: String = """
        SELECT d.day_key AS day_key,
               b.start_time_utc AS start_time_utc,
               b.content_json AS content_json
        FROM edit_block b JOIN diary d ON d.id = b.diary_id
        ORDER BY d.day_key ASC, b.start_time_utc ASC;
    """

    const val COUNT_DIARIES: String = "SELECT COUNT(*) AS cnt FROM diary;"
    const val COUNT_BLOCKS: String = "SELECT COUNT(*) AS cnt FROM edit_block;"

    // ------------------------------------------------------------------ 写

    const val INSERT_DIARY_IF_ABSENT: String =
        "INSERT OR IGNORE INTO diary(day_key, created_utc, updated_utc) VALUES (?, ?, ?);"

    const val SELECT_DIARY_ID_BY_DAY: String = "SELECT id FROM diary WHERE day_key = ?;"

    const val INSERT_BLOCK: String = """
        INSERT INTO edit_block(diary_id, start_time_utc, content_json, search_text, created_utc, updated_utc)
        VALUES (?, ?, ?, ?, ?, ?);
    """

    const val SELECT_BLOCK_JSON_AND_DIARY: String =
        "SELECT content_json, diary_id FROM edit_block WHERE id = ?;"

    const val UPDATE_BLOCK_CONTENT_ONLY: String =
        "UPDATE edit_block SET content_json = ?, search_text = ?, updated_utc = ? WHERE id = ?;"

    const val SELECT_BLOCK_JSON_BY_IDS_PREFIX: String = "SELECT content_json FROM edit_block WHERE id IN ("
    const val SELECT_DIARY_IDS_BY_BLOCK_IDS_PREFIX: String =
        "SELECT DISTINCT diary_id FROM edit_block WHERE id IN ("
    const val DELETE_BLOCKS_PREFIX: String = "DELETE FROM edit_block WHERE id IN ("

    const val COUNT_BLOCKS_OF_DIARY: String =
        "SELECT COUNT(*) AS cnt FROM edit_block WHERE diary_id = ?;"

    const val SELECT_DAY_KEY_OF_DIARY: String = "SELECT day_key FROM diary WHERE id = ?;"
    const val DELETE_DIARY_BY_ID: String = "DELETE FROM diary WHERE id = ?;"

    /** 由片段重算某一天的 `summary` / `search_text`（全库最热的语句）。 */
    const val TOUCH_DIARY: String = """
        UPDATE diary SET
          summary = substr(IFNULL((SELECT group_concat(search_text, ' ') FROM edit_block WHERE diary_id = ?), ''), 1, 40),
          search_text = IFNULL((SELECT group_concat(search_text, ' ') FROM edit_block WHERE diary_id = ?), ''),
          updated_utc = ?
        WHERE id = ?;
    """

    const val SELECT_DIARY_SUMMARY_FOR_FTS: String =
        "SELECT id, search_text FROM diary WHERE id = ? AND search_text <> '';"

    // ------------------------------------------------------------------ 索引重建

    const val UPDATE_BLOCK_INDEX_TEXT: String =
        "UPDATE edit_block SET content_json = ?, search_text = ? WHERE id = ?;"

    const val RECOMPUTE_ALL_DIARY_TEXTS: String = """
        UPDATE diary SET
          summary = substr(IFNULL((SELECT group_concat(search_text, ' ') FROM edit_block WHERE diary_id = diary.id), ''), 1, 40),
          search_text = IFNULL((SELECT group_concat(search_text, ' ') FROM edit_block WHERE diary_id = diary.id), '');
    """

    // ------------------------------------------------------------------ 备份合并

    const val SELECT_BACKUP_DIARIES: String = "SELECT * FROM diary ORDER BY day_key ASC;"

    const val SELECT_BACKUP_BLOCKS_OF_DIARY: String =
        "SELECT * FROM edit_block WHERE diary_id = ? ORDER BY start_time_utc ASC;"

    const val DELETE_BLOCKS_OF_DIARY: String = "DELETE FROM edit_block WHERE diary_id = ?;"

    const val INSERT_DIARY: String =
        "INSERT INTO diary(day_key, created_utc, updated_utc) VALUES (?, ?, ?);"

    const val UPDATE_DIARY_TEXTS: String =
        "UPDATE diary SET summary = ?, search_text = ? WHERE id = ?;"

    const val SELECT_DIARY_ID_BY_DAY_FOR_MERGE: String = "SELECT id FROM diary WHERE day_key = ?;"

    /** 把主库快照成备份包里的 `db/just_diary.db`。 */
    fun vacuumInto(path: String): String = "VACUUM INTO '${path.replace("'", "''")}';"

    // ------------------------------------------------------------------ 版本

    /** 搜索索引格式版本；2.0 重新解析地点段并重建一次。 */
    const val SEARCH_INDEX_VERSION: Int = 4

    /** 单页搜索上限（多取 1 条判断 `hasMore`）。 */
    const val SEARCH_LIMIT: Int = 200

    /** 索引重建时每批处理的行数。 */
    const val REBUILD_CHUNK: Int = 500
}
