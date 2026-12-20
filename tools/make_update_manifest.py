#!/usr/bin/env python3
"""Build the object-storage mirror's update.json for the current release.

The signed APK is NOT uploaded here. Upload the APK first, verify its public
URL, then upload the generated manifest last. See docs/release.md.

Example:
    python3 tools/make_update_manifest.py \
        --base-url https://justdiary.oss-cn-hangzhou.aliyuncs.com/justdiary \
        --notes "修复更新下载不稳定"
"""

from __future__ import annotations

import argparse
import hashlib
import json
import os
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
REPO = "SeanCSLegion/JustGDiary"
DEFAULT_APK = ROOT / "app/build/outputs/apk/release/app-release.apk"
DEFAULT_OUT = ROOT / "app/build/outputs/update/update.json"


def read_version() -> tuple[str, int]:
    values: dict[str, str] = {}
    for line in (ROOT / "version.properties").read_text(encoding="utf-8").splitlines():
        line = line.strip()
        if not line or line.startswith("#") or "=" not in line:
            continue
        key, _, value = line.partition("=")
        values[key.strip()] = value.strip()
    version_name = values.get("VERSION_NAME", "")
    try:
        version_code = int(values["VERSION_CODE"])
    except (KeyError, ValueError):
        raise SystemExit("version.properties is missing a valid VERSION_CODE")
    if not version_name:
        raise SystemExit("version.properties is missing VERSION_NAME")
    return version_name, version_code


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--apk", type=Path, default=DEFAULT_APK)
    parser.add_argument(
        "--base-url",
        default=os.environ.get("JUSTDIARY_UPDATE_MIRROR_BASE", ""),
        help="公开的对象存储前缀，例如 https://bucket.oss-cn-xxx.aliyuncs.com/justdiary",
    )
    parser.add_argument("--notes", default="")
    parser.add_argument("--notes-file", type=Path)
    parser.add_argument("--out", type=Path, default=DEFAULT_OUT)
    args = parser.parse_args()

    base_url = args.base_url.strip().rstrip("/")
    if not base_url.startswith("https://"):
        parser.error("--base-url must be an https:// URL (or set JUSTDIARY_UPDATE_MIRROR_BASE)")
    if not args.apk.is_file():
        raise SystemExit(f"APK not found: {args.apk}")
    notes = args.notes
    if args.notes_file:
        notes = args.notes_file.read_text(encoding="utf-8")

    version_name, version_code = read_version()
    tag = f"v{version_name}"
    apk_bytes = args.apk.stat().st_size
    apk_sha256 = hashlib.sha256(args.apk.read_bytes()).hexdigest()
    mirror_url = f"{base_url}/apk/JustGDiary-{version_name}.apk"
    github_url = f"https://github.com/{REPO}/releases/download/{tag}/JustGDiary-{version_name}.apk"
    manifest = {
        "schema": 1,
        "tag": tag,
        "versionName": version_name,
        "versionCode": version_code,
        "notes": notes,
        "apks": [
            {"url": mirror_url, "size": apk_bytes, "sha256": apk_sha256},
            {"url": github_url, "size": apk_bytes, "sha256": apk_sha256},
        ],
    }
    args.out.parent.mkdir(parents=True, exist_ok=True)
    args.out.write_text(json.dumps(manifest, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")

    print(f"Wrote {args.out}")
    print(f"  version {version_name} ({version_code})")
    print(f"  APK {apk_bytes:,} bytes, sha256 {apk_sha256}")
    print(f"  mirror: {mirror_url}")
    print(f"  update.json URL (set justdiary.updateManifestUrl): {base_url}/update.json")
    print("Upload the APK first, verify it, then upload update.json last.")
    return 0


if __name__ == "__main__":
    sys.exit(main())
