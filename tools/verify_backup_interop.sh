#!/usr/bin/env bash
# 2.0 备份契约验证（取代 1.x 的 iOS 互导检查）。
#
# 2.0 是 clean break：不再与 1.x / iOS 互相导入，因此这里验证的是：
#   1. 旧 formatVersion / 旧 user_version 的包会被明确拒绝（Robolectric）；
#   2. tools/make_test_backup.py 生成的 2.0 fixture 结构正确：
#      manifest.formatVersion = 2、edit_block 7 列、无 diary_flag、content v3。
#
# 用法：tools/verify_backup_interop.sh
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
export JAVA_HOME="${JAVA_HOME:-/Applications/Android Studio.app/Contents/jbr/Contents/Home}"

echo "[1/2] 旧备份拒绝 + 备份模型单测"
(cd "$ROOT" && ./gradlew :app:testDebugUnitTest \
  --tests '*BackupRejectionRobolectricTest*' \
  --tests '*BackupModelsTest*' --console=plain >/dev/null)

echo "[2/2] 生成并检查 2.0 fixture"
PYTHON="${PYTHON:-python3}"
FIXTURE="$ROOT/app/src/test/resources/testdata/JustDiary_test.jdiary"
if "$PYTHON" -c 'import PIL' >/dev/null 2>&1; then
  "$PYTHON" "$ROOT/tools/make_test_backup.py" "$FIXTURE" >/dev/null
elif [[ -f "$FIXTURE" ]]; then
  echo "  （当前 python 没有 Pillow，直接检查已提交的 fixture）"
else
  echo "生成 fixture 需要 Pillow：python3 -m pip install pillow" >&2
  exit 1
fi

WORK="$(mktemp -d)"
trap 'rm -rf "$WORK"' EXIT
unzip -q "$FIXTURE" -d "$WORK"
python3 - "$WORK" <<'PY'
import json, pathlib, sqlite3, sys
work = pathlib.Path(sys.argv[1])
manifest = json.loads((work / "manifest.json").read_text())
assert manifest["formatVersion"] == 2, manifest
db = sqlite3.connect(work / "db/just_diary.db")
version = db.execute("PRAGMA user_version").fetchone()[0]
assert version == 5, version
cols = [r[1] for r in db.execute("PRAGMA table_info(edit_block)")]
assert cols == ["id", "diary_id", "start_time_utc", "content_json", "search_text", "created_utc", "updated_utc"], cols
tables = {r[0] for r in db.execute("SELECT name FROM sqlite_master WHERE type='table'")}
assert "diary_flag" not in tables, tables
versions = {json.loads(r[0])["v"] for r in db.execute("SELECT content_json FROM edit_block")}
assert versions == {3}, versions
locations = sum(1 for r in db.execute("SELECT content_json FROM edit_block") if '"style": "location"' in r[0] or '"style":"location"' in r[0])
assert locations > 0, "fixture 应当包含地点卡"
precisions = set()
for (raw,) in db.execute("SELECT content_json FROM edit_block"):
    for part in json.loads(raw)["parts"]:
        if part.get("style") == "location":
            precisions.add(part["location"].get("displayPrecision"))
assert {"exact", "street", "district", "city", "province"} <= precisions, precisions
print(f"  2.0 fixture OK：user_version={version}，{len(cols)} 列，地点卡 {locations} 张，精度 {sorted(precisions)}")
PY

echo "✅ 2.0 备份契约验证通过"
