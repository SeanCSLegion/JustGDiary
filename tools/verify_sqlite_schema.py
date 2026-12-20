#!/usr/bin/env python3
"""用宿主 sqlite3 真执行一遍 2.0 schema 与关键查询。

验证对象是 `JustDiarySchema.kt` 里的原始 SQL 常量：2.0 的 `edit_block` 只有 7 列、
没有 `diary_flag`、地点只存在于 `content_json` 的地点卡里。

用法：  python3 tools/verify_sqlite_schema.py
"""
import re
import sqlite3
import sys
import pathlib

ROOT = pathlib.Path(__file__).resolve().parent.parent
SCHEMA_KT = ROOT / "app/src/main/java/com/cov/justdiary/data/db/JustDiarySchema.kt"

failures: list[str] = []


def check(label: str, ok: bool, detail: str = "") -> None:
    print(f"  {'PASS' if ok else 'FAIL'}  {label}" + (f"  — {detail}" if detail and not ok else ""))
    if not ok:
        failures.append(label)


def load_constants() -> dict:
    src = SCHEMA_KT.read_text(encoding="utf-8")
    out: dict = {}
    for m in re.finditer(r'const val (\w+): String\s*=\s*"(?!")', src):
        start = m.end()
        end = src.index('"', start)
        out[m.group(1)] = src[start:end].replace('\\"', '"').replace("\\'", "'").strip()
    for m in re.finditer(r'const val (\w+): String\s*=\s*"""(.*?)"""', src, re.S):
        out[m.group(1)] = m.group(2).strip()
    m = re.search(r"val CREATE_INDICES: List<String> = listOf\((.*?)\)\n", src, re.S)
    if m:
        out["CREATE_INDICES"] = re.findall(r'"([^"]+)"', m.group(1).replace('\\"', '"'))
    return out


def segment(text: str) -> str:
    def is_cjk(ch: str) -> bool:
        cp = ord(ch)
        return 0x4E00 <= cp <= 0x9FFF or 0x3400 <= cp <= 0x4DBF or 0x3000 <= cp <= 0x303F
    out = []
    prev = None
    for ch in text:
        if prev is not None and is_cjk(prev) and is_cjk(ch):
            out.append(" ")
        out.append(ch)
        prev = ch
    return "".join(out)


def main() -> int:
    sql = load_constants()
    print(f"从 JustDiarySchema.kt 提取到 {len(sql)} 个 SQL 常量\n")

    db = sqlite3.connect(":memory:")
    db.execute("PRAGMA foreign_keys=OFF;")

    # ---------------------------------------------------------------- schema
    print("[schema 2.0]")
    db.execute(sql["CREATE_DIARY"])
    db.execute(sql["CREATE_EDIT_BLOCK"])
    for index in sql["CREATE_INDICES"]:
        db.execute(index)
    db.execute(sql["CREATE_FTS"])
    tables = {r[0] for r in db.execute("SELECT name FROM sqlite_master WHERE type='table'")}
    check("三张表 + FTS5 虚拟表建表成功", {"diary", "edit_block", "diary_fts"} <= tables, str(tables))
    check("没有 diary_flag", "diary_flag" not in tables, str(tables))

    cols = {r[1] for r in db.execute("PRAGMA table_info(edit_block)")}
    expected = {"id", "diary_id", "start_time_utc", "content_json", "search_text", "created_utc", "updated_utc"}
    check("edit_block 恰好 7 列", cols == expected, str(cols ^ expected))
    check("没有任何地点列", not any(c.startswith(("loc_", "region", "recorded_loc", "place_", "thoroughfare")) for c in cols))

    indices = {r[0] for r in db.execute("SELECT name FROM sqlite_master WHERE type='index'") if r[0].startswith("idx_")}
    check("三个索引（v6 新增按天开始时间联合索引）", indices == {"idx_block_diary", "idx_block_start", "idx_block_diary_start"}, str(indices))

    # ---------------------------------------------------------------- 写入与派生列
    print("\n[写入与派生列]")
    day_key = "2026-09-15"
    db.execute(sql["INSERT_DIARY_IF_ABSENT"], (day_key, 1000, 1000))
    diary_id = db.execute(sql["SELECT_DIARY_ID_BY_DAY"], (day_key,)).fetchone()[0]
    content = (
        '{"parts":[{"runs":[{"text":"搬来深圳第一周"}],"style":"title"},'
        '{"location":{"country":"中国","displayPrecision":"exact","latitude":22.5,'
        '"longitude":113.9,"placeName":"深圳湾公园","recordedPrecision":"exact",'
        '"recordedText":"深圳湾公园 · 深圳市 · 广东省 · 中国","region1":"广东省",'
        '"region2":"深圳市"},"style":"location"},'
        '{"runs":[{"text":"楼下肠粉很温柔"}],"style":"body"}],"v":3}'
    )
    text = "搬来深圳第一周楼下肠粉很温柔"
    db.execute(sql["INSERT_BLOCK"], (diary_id, 1000, content, text, 1000, 1000))
    block_id = db.execute("SELECT last_insert_rowid()").fetchone()[0]
    db.execute(sql["TOUCH_DIARY"], (diary_id, diary_id, 2000, diary_id))
    summary, search_text = db.execute("SELECT summary, search_text FROM diary WHERE id=?", (diary_id,)).fetchone()
    check("summary 取前 40 字", summary.startswith("搬来深圳第一周"), summary)
    check("search_text 只含正文（地点卡不进入索引）", search_text == text, search_text)
    stored = db.execute("SELECT content_json FROM edit_block WHERE id=?", (block_id,)).fetchone()[0]
    check("地点只存在于 content_json", '"location"' in stored and "latitude" in stored)
    check("content_json 版本为 3", stored.endswith('"v":3}') or '"v": 3' in stored, stored[-20:])

    flags = [r[0] for r in db.execute(sql["SELECT_DIARY_FLAGS_RANGE"], ("2026-09-01", "2026-09-30"))]
    check("日历标记直接查 diary.day_key", flags == [day_key], str(flags))
    blocks = db.execute(sql["SELECT_BLOCKS_BY_DIARY"], (diary_id,)).fetchall()
    check("SELECT_BLOCKS_BY_DIARY 按 start_time 升序返回", len(blocks) == 1 and blocks[0][0] == block_id)
    stats = db.execute(sql["STATS_ROWS"]).fetchall()
    check("统计查询只取三列", len(stats) == 1 and stats[0][0] == day_key and stats[0][1] == 1000, str(stats))
    check("diary 查询返回一天记录", db.execute(sql["SELECT_DIARY_BY_DAY"], (day_key,)).fetchone()[0] == diary_id)

    # ---------------------------------------------------------------- FTS + CJK
    print("\n[FTS5 与 CJK 切分]")
    db.execute(sql["FTS_DELETE_BY_DIARY"], (diary_id,))
    db.execute(sql["FTS_INSERT"], (diary_id, segment(search_text)))
    phrase = '"' + segment("深圳") + '"'
    hit = db.execute(
        "SELECT diary_id, snippet(diary_fts, 1, '<hl>', '</hl>', '…', 24) "
        "FROM diary_fts WHERE diary_fts MATCH ?",
        (phrase,),
    ).fetchall()
    check("分词后能用 FTS 子串命中中文", len(hit) == 1 and hit[0][0] == diary_id, str(hit))
    check("snippet 产出 <hl> 高亮标签", bool(hit) and "<hl>" in hit[0][1], str(hit))

    # ---------------------------------------------------------------- 搜索 WHERE 形态
    print("\n[搜索语句形态（无地点参数）]")
    where = (
        "d.day_key >= ? AND d.day_key <= ? AND "
        "(EXISTS (SELECT 1 FROM diary_fts WHERE diary_fts.diary_id = d.id AND diary_fts MATCH ?) "
        "OR (d.search_text LIKE ? ESCAPE '\\'))"
    )
    rows = db.execute(
        f"SELECT d.id, (SELECT snippet(diary_fts, 1, '<hl>', '</hl>', '…', 24) FROM diary_fts "
        f"WHERE diary_fts.diary_id = d.id AND diary_fts MATCH ? LIMIT 1) AS snip "
        f"FROM diary d WHERE {where} ORDER BY d.day_key DESC LIMIT 201 OFFSET 0;",
        (phrase, "0000-01-01", "9999-12-31", phrase, "%深圳%"),
    ).fetchall()
    check("搜索语句（含 ESCAPE 与 snippet 子查询）语法与绑定顺序正确", len(rows) == 1, str(rows))
    check("snippet 子查询取到高亮片段", bool(rows) and "<hl>" in (rows[0][1] or ""), str(rows))

    count = db.execute(f"SELECT COUNT(*) AS cnt FROM diary d WHERE {where};",
                       ("0000-01-01", "9999-12-31", phrase, "%深圳%")).fetchone()[0]
    check("总数查询与列表查询使用同一 WHERE", count == 1, str(count))

    # ---------------------------------------------------------------- 删除整天
    print("\n[删除]")
    db.execute(sql["DELETE_BLOCKS_OF_DIARY"], (diary_id,))
    db.execute(sql["DELETE_DIARY_BY_ID"], (diary_id,))
    check("删片段/删日记语句可执行", db.execute("SELECT COUNT(*) FROM edit_block").fetchone()[0] == 0)

    print()
    if failures:
        print(f"❌ {len(failures)} 项失败：")
        for f in failures:
            print(f"   - {f}")
        return 1
    print("✅ 全部 SQL 验证通过")
    return 0


if __name__ == "__main__":
    sys.exit(main())
