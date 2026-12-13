package com.cov.justdiary.data

import com.cov.justdiary.data.db.JustDiarySchema
import com.cov.justdiary.service.FtsSegment
import com.cov.justdiary.service.SearchUtil

/**
 * 搜索语句的构造（纯函数）。
 *
 * 2.0 只支持关键词 + 时间范围：地点已经是正文内容，不参与全文搜索与筛选。
 *
 * 语义要点：
 *  - 关键词按空白切成词项，**词项之间是"与"**；
 *  - FTS 侧每个词项被切成 CJK 单字后包成短语，多个短语用空格连接；
 *  - 同时提供 `LIKE ... ESCAPE '\'` 兜底，两者取 OR；
 *  - 没有关键词时不加正文条件；
 *  - 排序只有 `day_key DESC`，没有 rank/BM25。
 *
 * `LIMIT`/`OFFSET` 以字面量内联：Android 的 `rawQuery` 只接受字符串参数，
 * 而这两个值是内部整数，内联可保证以整数类型参与比较。
 */
data class SearchSql(
    val whereSql: String,
    /** 绑定参数，顺序必须与 [whereSql] 里的 `?` 一一对应。 */
    val countArgs: List<String>,
    val snippetSql: String,
    val listSql: String,
    /** snippet 子查询的 fts 参数（若有）在前，其余与 [countArgs] 相同。 */
    val listArgs: List<String>,
) {
    companion object {

        fun build(
            keyword: String,
            fromKey: String,
            toKey: String,
            offset: Int,
            ftsEnabled: Boolean,
            limit: Int = JustDiarySchema.SEARCH_LIMIT,
        ): SearchSql {
            val terms = SearchUtil.terms(keyword)

            val whereParts = mutableListOf("d.day_key >= ?", "d.day_key <= ?")
            val args = mutableListOf(fromKey, toKey)

            var ftsQuery = ""
            if (terms.isNotEmpty()) {
                ftsQuery = terms.joinToString(separator = " ") { term ->
                    "\"" + FtsSegment.segment(term.replace("\"", "")) + "\""
                }
                val likeParts = terms.map { "d.search_text LIKE ? ESCAPE '\\'" }
                val likeArgs = terms.map { "%" + SearchUtil.escapeLikeTerm(it.replace("\"", "")) + "%" }
                val matchSql = if (ftsEnabled) {
                    "EXISTS (SELECT 1 FROM diary_fts WHERE diary_fts.diary_id = d.id AND diary_fts MATCH ?)"
                } else {
                    "1=0"
                }
                whereParts.add("($matchSql OR (${likeParts.joinToString(" AND ")}))")
                // ftsEnabled=false 时 matchSql 没有占位符，不能再加 ftsQuery。
                if (ftsEnabled) args.add(ftsQuery)
                args.addAll(likeArgs)
            }

            val whereSql = whereParts.joinToString(" AND ")

            val snippetSql = if (ftsEnabled && terms.isNotEmpty()) {
                "(SELECT snippet(diary_fts, 1, '<hl>', '</hl>', '…', ${SearchUtil.SNIPPET_TOKENS}) " +
                    "FROM diary_fts WHERE diary_fts.diary_id = d.id AND diary_fts MATCH ? LIMIT 1)"
            } else {
                "''"
            }

            val listArgs = mutableListOf<String>()
            if (ftsEnabled && terms.isNotEmpty()) listArgs.add(ftsQuery)
            listArgs.addAll(args)

            val safeLimit = (limit + 1).coerceAtLeast(1)
            val safeOffset = offset.coerceAtLeast(0)
            val listSql = """
                SELECT d.id AS id, d.day_key AS day_key, d.summary AS summary, d.updated_utc AS updated_utc,
                       $snippetSql AS snip
                FROM diary d
                WHERE $whereSql
                ORDER BY d.day_key DESC LIMIT $safeLimit OFFSET $safeOffset;
            """.trimIndent()

            return SearchSql(
                whereSql = whereSql,
                countArgs = args.toList(),
                snippetSql = snippetSql,
                listSql = listSql,
                listArgs = listArgs.toList(),
            )
        }

        fun countSql(whereSql: String): String = "SELECT COUNT(*) AS cnt FROM diary d WHERE $whereSql;"
    }
}
