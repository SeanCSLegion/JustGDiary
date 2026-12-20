#!/usr/bin/env python3
"""Publish a JustGDiary release end to end.

This is the canonical release command. In order it:

1. optionally runs the full unit tests and produces the signed release APK/AAB;
2. verifies the APK (version, signature), docs and backup/schema checks;
3. builds `update.json` from version.properties and the release notes;
4. uploads `JustGDiary-<version>.apk` to the Aliyun OSS mirror and verifies it
   with a V4-signed read;
5. creates/updates the GitHub Release with the same APK;
6. uploads `update.json` last with `Cache-Control: no-cache`, then checks the
   public manifest and its mirror URL.

The uploader uses a **separate** RAM user with only PutObject/GetObject on
`justdiary/*`. The app's read-only downloader credential is never used here.
Credentials come from JUSTDIARY_OSS_PUBLISHER_ACCESS_KEY_ID /
JUSTDIARY_OSS_PUBLISHER_ACCESS_KEY_SECRET or the gitignored root `.env` file.

Before running, commit the release, push a `v<versionName>` tag, and make sure
the worktree is clean. Pass --skip-tests/--skip-build only when those checks
have already passed locally for exactly this artifact.
"""

from __future__ import annotations

import argparse
import hashlib
import hmac
import json
import os
import re
import shutil
import subprocess
import sys
import time
import urllib.error
import urllib.request
from datetime import datetime, timezone
from pathlib import Path
from urllib.parse import urlsplit

ROOT = Path(__file__).resolve().parent.parent
DEFAULT_APK = ROOT / "app/build/outputs/apk/release/app-release.apk"
DEFAULT_MANIFEST = ROOT / "app/build/outputs/update/update.json"
REPO = "SeanCSLegion/JustGDiary"
ALGORITHM = "OSS4-HMAC-SHA256"
PRODUCT = "oss"
TERMINATOR = "aliyun_v4_request"
UNSIGNED_PAYLOAD = "UNSIGNED-PAYLOAD"


class PublishError(RuntimeError):
    pass


# --------------------------------------------------------------------------- files / version


def parse_properties(path: Path) -> dict[str, str]:
    values: dict[str, str] = {}
    if not path.is_file():
        return values
    for raw in path.read_text(encoding="utf-8").splitlines():
        line = raw.strip()
        if not line or line.startswith("#") or "=" not in line:
            continue
        key, _, value = line.partition("=")
        # local.properties escapes ':' with a backslash; our keys are uncomplicated.
        values[key.strip()] = value.strip().replace("\\:", ":")
    return values


def read_version() -> tuple[str, int]:
    values = parse_properties(ROOT / "version.properties")
    name = values.get("VERSION_NAME", "").strip()
    try:
        code = int(values.get("VERSION_CODE", ""))
    except ValueError as error:
        raise PublishError("version.properties has an invalid VERSION_CODE") from error
    if not name:
        raise PublishError("version.properties is missing VERSION_NAME")
    return name, code


def resolve_mirror_base(arg: str) -> str:
    base = (
        arg.strip()
        or os.environ.get("JUSTDIARY_UPDATE_MIRROR_BASE", "").strip()
        or parse_properties(ROOT / "local.properties").get("justdiary.updateManifestUrl", "").strip()
    )
    if not base:
        raise PublishError(
            "Missing mirror base URL (pass --base-url, or set justdiary.updateManifestUrl "
            "in local.properties / JUSTDIARY_UPDATE_MIRROR_BASE).",
        )
    base = base.rstrip("/")
    if base.endswith("/update.json"):
        base = base[: -len("/update.json")]
    parsed = urlsplit(base)
    if parsed.scheme != "https" or not parsed.netloc:
        raise PublishError("The mirror base URL must be an https:// prefix")
    if parsed.query or parsed.fragment:
        raise PublishError("The mirror base URL must not contain a query or fragment")
    return base


def load_env_file() -> dict[str, str]:
    """Read the simple KEY=VALUE gitignored .env file without extra dependencies."""
    path = Path(os.environ.get("JUSTDIARY_ENV_FILE", str(ROOT / ".env")))
    values: dict[str, str] = {}
    if not path.is_file():
        return values
    for raw in path.read_text(encoding="utf-8").splitlines():
        line = raw.strip()
        if not line or line.startswith("#") or "=" not in line:
            continue
        key, _, value = line.partition("=")
        value = value.strip()
        if len(value) >= 2 and value[0] == value[-1] and value[0] in "\"'":
            value = value[1:-1]
        values[key.strip()] = value
    return values


def load_publisher_credentials() -> tuple[str, str]:
    env_file = load_env_file()
    key_id = (
        os.environ.get("JUSTDIARY_OSS_PUBLISHER_ACCESS_KEY_ID")
        or env_file.get("JUSTDIARY_OSS_PUBLISHER_ACCESS_KEY_ID")
        or ""
    ).strip()
    secret = (
        os.environ.get("JUSTDIARY_OSS_PUBLISHER_ACCESS_KEY_SECRET")
        or env_file.get("JUSTDIARY_OSS_PUBLISHER_ACCESS_KEY_SECRET")
        or ""
    ).strip()
    if not key_id or not secret:
        raise PublishError(
            "Missing publisher credentials. Set JUSTDIARY_OSS_PUBLISHER_ACCESS_KEY_ID "
            "and JUSTDIARY_OSS_PUBLISHER_ACCESS_KEY_SECRET in the environment or the "
            "gitignored .env file.",
        )
    return key_id, secret


# --------------------------------------------------------------------------- OSS V4 request signing


def oss_endpoint(url: str) -> tuple[str, str]:
    parsed = urlsplit(url)
    if parsed.scheme != "https" or parsed.query or parsed.fragment:
        raise PublishError("OSS request must be a plain https:// URL without query parameters")
    match = re.fullmatch(r"([a-z0-9][a-z0-9-]{1,62})\.oss-([a-z0-9-]+)\.aliyuncs\.com", parsed.hostname or "")
    if not match:
        raise PublishError("Not an Aliyun OSS virtual-hosted default endpoint")
    return match.group(1), match.group(2)


def _hmac(key: bytes, message: str) -> bytes:
    return hmac.new(key, message.encode("utf-8"), hashlib.sha256).digest()


def oss_headers(
    method: str,
    url: str,
    access_key_id: str,
    access_key_secret: str,
    payload: bytes | None = None,
    now: datetime | None = None,
    content_type: str | None = None,
) -> dict[str, str]:
    """Return OSS V4 signed headers for one GET/HEAD/PUT request.

    This mirrors `OssV4Signer.headersForGet` (same canonical-request shape,
    including the two blank lines after canonical headers). Aliyun rejects any
    x-oss-content-sha256 value other than UNSIGNED-PAYLOAD for this request
    style, so HTTPS PUT also uses UNSIGNED-PAYLOAD (HTTP 400 otherwise).
    """
    method = method.upper()
    if method not in {"GET", "HEAD", "PUT"}:
        raise PublishError(f"Unsupported OSS method: {method}")
    parsed = urlsplit(url)
    bucket, region = oss_endpoint(url)
    path = parsed.path
    if not path.startswith("/") or len(path) < 2:
        raise PublishError("OSS object path is missing")
    moment = (now or datetime.now(timezone.utc)).astimezone(timezone.utc)
    date_time = moment.strftime("%Y%m%dT%H%M%SZ")
    date = moment.strftime("%Y%m%d")
    payload_hash = UNSIGNED_PAYLOAD
    header_parts = [
        ("x-oss-content-sha256", payload_hash),
        ("x-oss-date", date_time),
    ]
    if content_type is not None:
        # OSS V4 requires Content-Type in the canonical headers whenever the
        # request sends it; otherwise the server computes a different signature.
        header_parts.append(("content-type", content_type.strip()))
    header_parts.sort(key=lambda item: item[0])
    canonical_headers = "".join(f"{name}:{value}\n" for name, value in header_parts)
    canonical_uri = f"/{bucket}{path}"
    canonical_request = f"{method}\n{canonical_uri}\n\n{canonical_headers}\n\n{payload_hash}"
    scope = f"{date}/{region}/{PRODUCT}/{TERMINATOR}"
    string_to_sign = (
        f"{ALGORITHM}\n{date_time}\n{scope}\n"
        f"{hashlib.sha256(canonical_request.encode('utf-8')).hexdigest()}"
    )
    signing_key = _hmac(("aliyun_v4" + access_key_secret).encode("utf-8"), date)
    signing_key = _hmac(signing_key, region)
    signing_key = _hmac(signing_key, PRODUCT)
    signing_key = _hmac(signing_key, TERMINATOR)
    signature = hmac.new(signing_key, string_to_sign.encode("utf-8"), hashlib.sha256).hexdigest()
    return {
        "x-oss-date": date_time,
        "x-oss-content-sha256": payload_hash,
        "Authorization": (
            f"{ALGORITHM} Credential={access_key_id}/{scope},Signature={signature}"
        ),
    }


def http_request(
    method: str,
    url: str,
    *,
    headers: dict[str, str] | None = None,
    data: bytes | None = None,
    timeout: int = 120,
) -> tuple[int, dict[str, str], bytes]:
    request = urllib.request.Request(url, data=data, method=method, headers=headers or {})
    try:
        with urllib.request.urlopen(request, timeout=timeout) as response:
            return response.status, dict(response.headers.items()), response.read()
    except urllib.error.HTTPError as error:
        body = error.read()
        detail = body[:700].decode("utf-8", "replace")
        raise PublishError(f"{method} {url} failed: HTTP {error.code}: {detail}") from error
    except urllib.error.URLError as error:
        raise PublishError(f"{method} {url} failed: {error.reason}") from error


def oss_put(url: str, body: bytes, credential_id: str, credential_secret: str, extra: dict[str, str]) -> None:
    content_type = next((v for k, v in extra.items() if k.lower() == "content-type"), None)
    headers = oss_headers(
        "PUT", url, credential_id, credential_secret, body, content_type=content_type,
    )
    headers.update(extra)
    headers["Content-Length"] = str(len(body))
    status, _, response = http_request("PUT", url, headers=headers, data=body)
    if status not in (200, 201, 204):
        raise PublishError(f"OSS PUT {url} returned HTTP {status}: {response[:200]!r}")


def oss_signed_get(url: str, credential_id: str, credential_secret: str) -> tuple[int, dict[str, str], bytes]:
    headers = oss_headers("GET", url, credential_id, credential_secret)
    return http_request("GET", url, headers=headers)


# --------------------------------------------------------------------------- preflight / commands


def run(command: list[str], *, env: dict[str, str] | None = None) -> subprocess.CompletedProcess[str]:
    printable = " ".join(str(part) for part in command)
    print(f"[run] {printable}")
    result = subprocess.run(command, cwd=ROOT, env=env, text=True)
    if result.returncode:
        raise PublishError(f"Command failed ({result.returncode}): {printable}")
    return result


def capture(command: list[str]) -> str:
    result = subprocess.run(command, cwd=ROOT, text=True, capture_output=True)
    if result.returncode:
        raise PublishError(
            f"Command failed ({result.returncode}): {' '.join(command)}\n{result.stderr.strip()}",
        )
    return result.stdout.strip()


def preflight(version: str) -> None:
    status = capture(["git", "status", "--porcelain"])
    if status:
        raise PublishError("Working tree is not clean. Commit the release before publishing.")
    if "JUSTDIARY_OSS_PUBLISHER_ACCESS_KEY_SECRET" not in os.environ:
        env_text = (ROOT / ".env").read_text(encoding="utf-8") if (ROOT / ".env").is_file() else ""
        if "JUSTDIARY_OSS_PUBLISHER_ACCESS_KEY_SECRET" in env_text:
            ignored = subprocess.run(
                ["git", "check-ignore", "-q", ".env"], cwd=ROOT, text=True,
            ).returncode
            if ignored != 0:
                raise PublishError(".env is not gitignored; refusing to continue")
    tag = f"v{version}"
    local_tag = capture(["git", "rev-parse", "-q", "--verify", f"refs/tags/{tag}^{{commit}}"])
    head = capture(["git", "rev-parse", "HEAD"])
    if local_tag != head:
        raise PublishError(f"Tag {tag} must point at HEAD before publishing")
    remote_tag = capture(["git", "ls-remote", "--tags", "origin", f"refs/tags/{tag}"])
    if not remote_tag or remote_tag.split()[0] != head:
        raise PublishError(f"Tag {tag} has not been pushed to origin at HEAD")
    gh = capture(["gh", "auth", "status"])
    if not gh:
        raise PublishError("gh is not authenticated")


def build_and_verify(version: str, version_code: int, apk: Path, skip_tests: bool, skip_build: bool) -> None:
    env = os.environ.copy()
    java_home = env.get("JAVA_HOME", "")
    default_jbr = Path("/Applications/Android Studio.app/Contents/jbr/Contents/Home")
    if not java_home and default_jbr.is_dir():
        java_home = str(default_jbr)
        env["JAVA_HOME"] = java_home
        env["PATH"] = str(default_jbr / "bin") + os.pathsep + env.get("PATH", "")

    tasks: list[str] = []
    if not skip_tests:
        tasks.append(":app:testDebugUnitTest")
    if not skip_build:
        tasks.append(":app:assembleRelease")
        tasks.append(":app:bundleRelease")
    if tasks:
        run([str(ROOT / "gradlew"), *tasks, "--console=plain"], env=env)

    if not apk.is_file():
        raise PublishError(f"APK not found after build: {apk}")
    verified = capture([sys.executable, str(ROOT / "tools/verify_release_apk.py"), str(apk)])
    print(verified)
    if f"com.cov.justdiary {version} " not in verified or f"versionCode {version_code}" not in verified:
        raise PublishError("APK version does not match version.properties")
    run([sys.executable, str(ROOT / "tools/verify_docs.py")])
    run([sys.executable, str(ROOT / "tools/verify_sqlite_schema.py")])
    run(["bash", str(ROOT / "tools/verify_backup_contract.sh")])


# --------------------------------------------------------------------------- GitHub release


def github_release(version: str, apk_path: Path, notes_file: Path) -> None:
    tag = f"v{version}"
    exists = subprocess.run(
        ["gh", "release", "view", tag], cwd=ROOT, text=True, capture_output=True,
    ).returncode == 0
    if exists:
        run(["gh", "release", "upload", tag, str(apk_path), "--clobber"])
        run(["gh", "release", "edit", tag, "--notes-file", str(notes_file)])
        print(f"Updated GitHub release {tag}")
    else:
        run([
            "gh", "release", "create", tag, str(apk_path),
            "--verify-tag",
            "--title", f"JustGDiary {version}",
            "--notes-file", str(notes_file),
        ])
        print(f"Created GitHub release {tag}")

    data = json.loads(capture(["gh", "api", f"repos/{REPO}/releases/tags/{tag}"]))
    assets = [asset for asset in data.get("assets", []) if asset.get("name") == apk_path.name]
    if not assets:
        raise PublishError(f"GitHub release {tag} has no asset named {apk_path.name}")
    asset = assets[0]
    expected_sha = hashlib.sha256(apk_path.read_bytes()).hexdigest()
    digest = str(asset.get("digest") or "")
    if digest and digest != f"sha256:{expected_sha}":
        raise PublishError("GitHub release asset digest does not match the local APK")
    if int(asset.get("size", -1)) != apk_path.stat().st_size:
        raise PublishError("GitHub release asset size does not match the local APK")


# --------------------------------------------------------------------------- main


def parse_args() -> argparse.Namespace:
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    notes = parser.add_mutually_exclusive_group(required=True)
    notes.add_argument("--notes-file", type=Path)
    notes.add_argument("--notes", help="Release notes as a string (prefer a file for long markdown)")
    parser.add_argument("--apk", type=Path, default=DEFAULT_APK)
    parser.add_argument("--base-url", default="", help="Public OSS prefix ending before /update.json")
    parser.add_argument("--skip-tests", action="store_true", help="Reuse already-passed unit tests for this artifact")
    parser.add_argument("--skip-build", action="store_true", help="Reuse the already-built signed APK")
    return parser.parse_args()


def main() -> int:
    args = parse_args()
    version, version_code = read_version()
    base_url = resolve_mirror_base(args.base_url)
    apk = args.apk.resolve()
    manifest_out = DEFAULT_MANIFEST
    notes_text = (
        args.notes_file.read_text(encoding="utf-8")
        if args.notes_file
        else (args.notes or "")
    ).strip()
    if not notes_text:
        raise PublishError("Release notes must not be empty")

    preflight(version)
    build_and_verify(version, version_code, apk, args.skip_tests, args.skip_build)

    named_apk = apk.with_name(f"JustGDiary-{version}.apk")
    shutil.copy2(apk, named_apk)
    sha = hashlib.sha256(named_apk.read_bytes()).hexdigest()
    size = named_apk.stat().st_size

    notes_path = manifest_out.parent / "release-notes.md"
    notes_path.parent.mkdir(parents=True, exist_ok=True)
    notes_path.write_text(notes_text, encoding="utf-8")
    run([
        sys.executable, str(ROOT / "tools/make_update_manifest.py"),
        "--apk", str(named_apk),
        "--base-url", base_url,
        "--notes-file", str(notes_path),
        "--out", str(manifest_out),
    ])
    manifest = json.loads(manifest_out.read_text(encoding="utf-8"))
    if manifest.get("versionCode") != version_code or manifest.get("versionName") != version:
        raise PublishError("Generated manifest does not match version.properties")
    if manifest.get("tag") != f"v{version}":
        raise PublishError("Generated manifest has an unexpected tag")
    expected_apk_url = f"{base_url}/apk/JustGDiary-{version}.apk"
    if manifest.get("apks", [{}])[0].get("url") != expected_apk_url:
        raise PublishError("Generated manifest has an unexpected mirror URL")

    credential_id, credential_secret = load_publisher_credentials()
    manifest_url = f"{base_url}/update.json"

    print("[oss] uploading APK first")
    oss_put(
        expected_apk_url, named_apk.read_bytes(), credential_id, credential_secret,
        {"Content-Type": "application/vnd.android.package-archive"},
    )
    status, _, mirror_apk = oss_signed_get(expected_apk_url, credential_id, credential_secret)
    if status != 200 or hashlib.sha256(mirror_apk).hexdigest() != sha or len(mirror_apk) != size:
        raise PublishError("The OSS mirror APK failed its signed read-back verification")
    print(f"[oss] signed GET verified {size} bytes sha256={sha}")

    github_release(version, named_apk, notes_path)

    print("[oss] uploading update.json last")
    oss_put(
        manifest_url, manifest_out.read_bytes(), credential_id, credential_secret,
        {"Content-Type": "application/json", "Cache-Control": "no-cache"},
    )
    status, headers, public_manifest = http_request("GET", manifest_url)
    if status != 200:
        raise PublishError(f"Public manifest GET returned HTTP {status}")
    if hashlib.sha256(public_manifest).hexdigest() != hashlib.sha256(manifest_out.read_bytes()).hexdigest():
        raise PublishError("Public update.json does not match the generated manifest")
    cache_control = next((v for k, v in headers.items() if k.lower() == "cache-control"), "")
    if "no-cache" not in cache_control.lower():
        raise PublishError("Public update.json is missing Cache-Control: no-cache")
    parsed = json.loads(public_manifest)
    print(f"[ok] update {parsed['versionName']} ({parsed['versionCode']}) published")
    print(f"[ok] mirror manifest: {manifest_url}")
    print(f"[ok] mirror APK:      {expected_apk_url}")
    print(f"[ok] GitHub release:  https://github.com/{REPO}/releases/tag/v{version}")
    print(f"[ok] APK sha256:      {sha}")
    return 0


if __name__ == "__main__":
    try:
        sys.exit(main())
    except PublishError as error:
        print(f"publish failed: {error}", file=sys.stderr)
        sys.exit(1)
