package com.cov.justdiary.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 搜索语句构造测试：SQL 文本与绑定参数顺序必须一一对应。
 *
 * 2.0 不再有地点筛选，参数因此只剩"时间区间 + 关键词"。
 */
class SearchSqlTest {

    private val from = "0000-01-01"
    private val to = "9999-12-31"

    @Test
    fun `no keyword filters only by date range`() {
        val sql = SearchSql.build("", from, to, offset = 0, ftsEnabled = true)

        assertEquals("d.day_key >= ? AND d.day_key <= ?", sql.whereSql)
        assertEquals(listOf(from, to), sql.countArgs)
        assertEquals("''", sql.snippetSql)
        assertEquals(listOf(from, to), sql.listArgs)
        assertTrue(sql.listSql.contains("ORDER BY d.day_key DESC LIMIT 201 OFFSET 0"))
    }

    @Test
    fun `keyword terms are segmented into cjk phrases and bound in order`() {
        val sql = SearchSql.build("深圳 天气", from, to, offset = 40, ftsEnabled = true)

        val ftsQuery = "\"深 圳\" \"天 气\""
        assertTrue(sql.whereSql.contains("diary_fts MATCH ?"))
        assertTrue(sql.whereSql.contains("d.search_text LIKE ? ESCAPE '\\'"))
        assertEquals(listOf(from, to, ftsQuery, "%深圳%", "%天气%"), sql.countArgs)
        assertEquals(listOf(ftsQuery, from, to, ftsQuery, "%深圳%", "%天气%"), sql.listArgs)
        assertTrue(sql.listSql.contains("LIMIT 201 OFFSET 40"))
    }

    @Test
    fun `snippet uses the fts5 signature with highlight markers and token budget`() {
        val sql = SearchSql.build("深圳", from, to, offset = 0, ftsEnabled = true)
        assertTrue(sql.snippetSql.contains("snippet(diary_fts, 1, '<hl>', '</hl>', '…', 24)"))
    }

    @Test
    fun `double quotes in a term are stripped before quoting`() {
        val sql = SearchSql.build("\"深圳\"", from, to, offset = 0, ftsEnabled = true)
        assertEquals(listOf(from, to, "\"深 圳\"", "%深圳%"), sql.countArgs)
    }

    @Test
    fun `like wildcards in terms are escaped`() {
        val sql = SearchSql.build("50%_x", from, to, offset = 0, ftsEnabled = true)
        assertEquals("%50\\%\\_x%", sql.countArgs[3])
    }

    @Test
    fun `without fts the match clause is a contradiction and snippet is empty`() {
        val sql = SearchSql.build("深圳", from, to, offset = 0, ftsEnabled = false)

        assertTrue(sql.whereSql.contains("1=0"))
        assertEquals("''", sql.snippetSql)
        assertEquals(listOf(from, to, "%深圳%"), sql.listArgs)
    }

    @Test
    fun `negative offset is clamped and page size is limit plus one`() {
        val sql = SearchSql.build("", from, to, offset = -5, ftsEnabled = true, limit = 10)
        assertTrue(sql.listSql.contains("LIMIT 11 OFFSET 0"))
    }

    @Test
    fun `count sql wraps the same where clause`() {
        val sql = SearchSql.build("深圳", from, to, offset = 0, ftsEnabled = true)
        assertEquals(
            "SELECT COUNT(*) AS cnt FROM diary d WHERE ${sql.whereSql};",
            SearchSql.countSql(sql.whereSql),
        )
    }
}
