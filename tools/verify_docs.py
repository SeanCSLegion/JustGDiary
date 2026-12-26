#!/usr/bin/env python3
"""Check maintained documentation links and release configuration."""

from __future__ import annotations

import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
failures: list[str] = []


def fail(message: str) -> None:
    failures.append(message)


def check_markdown_links() -> None:
    for source in ROOT.rglob("*.md"):
        if ".git" in source.parts or "build" in source.parts:
            continue
        text = source.read_text(encoding="utf-8")
        for target in re.findall(r"!?\[[^]]*\]\(([^)]+)\)", text):
            target = target.split("#", 1)[0].strip()
            if not target or "://" in target or target.startswith("mailto:"):
                continue
            if target.startswith("/"):
                fail(
                    f"{source.relative_to(ROOT)} links to a machine-specific absolute path: {target}",
                )
                continue
            path = (source.parent / target).resolve()
            if not path.exists():
                fail(f"{source.relative_to(ROOT)} links to missing path: {target}")


def check_release_config() -> None:
    gradle = (ROOT / "app/build.gradle.kts").read_text(encoding="utf-8")
    release_doc = (ROOT / "docs/release.md").read_text(encoding="utf-8")
    if "isMinifyEnabled = true" not in gradle:
        fail("release minification is disabled")
    if "isShrinkResources = true" not in gradle:
        fail("release resource shrinking is disabled")
    if not (ROOT / "app/proguard-rules.pro").is_file():
        fail("missing app/proguard-rules.pro")
    if not (ROOT / "version.properties").is_file():
        fail("missing version.properties")
    if "verify_release_apk.py" not in release_doc:
        fail("docs/release.md omits release APK verification")
    if "make_update_manifest.py" not in release_doc:
        fail("docs/release.md omits update manifest generation")
    for required in ("publishRelease", "tools/publish_release.py", "JustDiaryPublisher", ".env"):
        if required not in release_doc:
            fail(f"docs/release.md omits release publisher requirement: {required}")
    for path in (
        "tools/publish_release.py",
        "tools/test_publish_release.py",
        ".env.example",
    ):
        if not (ROOT / path).is_file():
            fail(f"missing release publisher file: {path}")
    if ".env" not in (ROOT / ".gitignore").read_text(encoding="utf-8"):
        fail(".env must be gitignored")


def check_updater_config() -> None:
    manifest = (ROOT / "app/src/main/AndroidManifest.xml").read_text(encoding="utf-8")
    provider_paths = (ROOT / "app/src/main/res/xml/file_paths.xml").read_text(encoding="utf-8")
    updater = (ROOT / "app/src/main/java/com/cov/justdiary/service/GitHubReleaseUpdater.kt").read_text(encoding="utf-8")
    if 'android:name="android.permission.INTERNET"' not in manifest:
        fail("app update is missing INTERNET permission")
    if 'android:name="android.permission.REQUEST_INSTALL_PACKAGES"' not in manifest:
        fail("app update is missing REQUEST_INSTALL_PACKAGES permission")
    if 'name="updates" path="updates/"' not in provider_paths:
        fail("FileProvider is missing the update cache path")
    for marker in (
        "JustGDiary-$versionName.apk",
        'APK_ASSET_NAME = "JustGDiary.apk"',
        "SHA-256",
        "longVersionCode",
        "packageName",
        "UPDATE_MANIFEST_URL",
        "downloadUrls",
        "OssV4Signer",
    ):
        if marker not in updater:
            fail(f"app update is missing check: {marker}")
    if not (ROOT / "app/src/main/java/com/cov/justdiary/service/UpdateManifest.kt").is_file():
        fail("missing update manifest reader")
    if not (ROOT / "app/src/main/java/com/cov/justdiary/service/OssV4Signer.kt").is_file():
        fail("missing OSS V4 request signer")
    if not (ROOT / "tools/verify_release_apk.py").is_file():
        fail("missing tools/verify_release_apk.py")


def main() -> int:
    check_markdown_links()
    check_release_config()
    check_updater_config()
    if failures:
        print("Documentation/configuration checks failed:")
        for item in failures:
            print(f"- {item}")
        return 1
    print("Documentation/configuration checks passed")
    return 0


if __name__ == "__main__":
    sys.exit(main())
