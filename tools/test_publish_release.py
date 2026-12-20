#!/usr/bin/env python3
"""Unit tests for the release publisher's non-network helpers."""

from __future__ import annotations

import sys
import unittest
from datetime import datetime, timezone
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
import publish_release as publisher


class PublishReleaseTest(unittest.TestCase):
    def test_get_signature_matches_the_kotlin_test_vector(self) -> None:
        headers = publisher.oss_headers(
            "GET",
            "https://examplebucket.oss-cn-hangzhou.aliyuncs.com/exampleobject",
            "test-access-key-id",
            "test-secret",
            now=datetime(2026, 12, 20, 9, 30, tzinfo=timezone.utc),
        )
        self.assertEqual("20261220T093000Z", headers["x-oss-date"])
        self.assertEqual("UNSIGNED-PAYLOAD", headers["x-oss-content-sha256"])
        self.assertEqual(
            "OSS4-HMAC-SHA256 Credential=test-access-key-id/20261220/cn-hangzhou/oss/aliyun_v4_request,"
            "Signature=bd60abbd3fcec0df95c20995e004df106507d5fd96e1023b604e0b2aee5f06e5",
            headers["Authorization"],
        )

    def test_put_uses_unsigned_payload_and_signs_the_method(self) -> None:
        body = b"hello update"
        headers = publisher.oss_headers(
            "PUT",
            "https://examplebucket.oss-cn-hangzhou.aliyuncs.com/justdiary/update.json",
            "test-access-key-id",
            "test-secret",
            payload=body,
            now=datetime(2026, 12, 20, 9, 30, tzinfo=timezone.utc),
            content_type="application/json",
        )
        self.assertEqual("UNSIGNED-PAYLOAD", headers["x-oss-content-sha256"])
        self.assertIn("Credential=test-access-key-id/", headers["Authorization"])

    def test_mirror_manifest_url_resolves_to_its_base(self) -> None:
        self.assertEqual(
            "https://justdiary-updates-android.oss-cn-hangzhou.aliyuncs.com/justdiary",
            publisher.resolve_mirror_base(
                "https://justdiary-updates-android.oss-cn-hangzhou.aliyuncs.com/justdiary/update.json",
            ),
        )

    def test_oss_endpoint_rejects_non_oss_hosts(self) -> None:
        with self.assertRaises(publisher.PublishError):
            publisher.oss_headers(
                "GET", "https://github.com/SeanCSLegion/JustGDiary/releases/download/v1/a.apk",
                "id", "secret",
            )


if __name__ == "__main__":
    unittest.main()
