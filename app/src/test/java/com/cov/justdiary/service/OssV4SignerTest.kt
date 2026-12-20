package com.cov.justdiary.service

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test
import java.time.Instant

class OssV4SignerTest {
    private val credentials = OssCredentials("test-access-key-id", "test-secret")
    private val url = "https://examplebucket.oss-cn-hangzhou.aliyuncs.com/exampleobject"
    private val time = Instant.parse("2026-12-20T09:30:00Z")

    @Test
    fun `signs a GET with the OSS V4 authorization header`() {
        val headers = OssV4Signer.headersForGet(url, credentials, time)

        assertEquals("20261220T093000Z", headers["x-oss-date"])
        assertEquals("UNSIGNED-PAYLOAD", headers["x-oss-content-sha256"])
        assertEquals(
            "OSS4-HMAC-SHA256 Credential=test-access-key-id/20261220/cn-hangzhou/oss/aliyun_v4_request," +
                "Signature=bd60abbd3fcec0df95c20995e004df106507d5fd96e1023b604e0b2aee5f06e5",
            headers["Authorization"],
        )
    }

    @Test
    fun `signature is tied to the request time and secret`() {
        val later = OssV4Signer.headersForGet(url, credentials, Instant.parse("2026-12-20T09:31:00Z"))
        val otherSecret = OssV4Signer.headersForGet(
            url,
            credentials.copy(accessKeySecret = "another-secret"),
            time,
        )

        assertNotEquals(
            OssV4Signer.headersForGet(url, credentials, time)["Authorization"],
            later["Authorization"],
        )
        assertNotEquals(
            OssV4Signer.headersForGet(url, credentials, time)["Authorization"],
            otherSecret["Authorization"],
        )
    }

    @Test
    fun `derives bucket and region from the OSS virtual hosted endpoint`() {
        assertEquals(OssEndpoint("examplebucket", "cn-hangzhou"), OssEndpoint.fromUrl(url))
        assertEquals(
            OssEndpoint("justdiary-updates-android", "cn-hangzhou"),
            OssEndpoint.fromUrl("https://justdiary-updates-android.oss-cn-hangzhou.aliyuncs.com/justdiary/a.apk"),
        )
        assertNull(OssEndpoint.fromUrl("https://github.com/SeanCSLegion/JustGDiary/releases/download/v1/a.apk"))
    }

    @Test
    fun `rejects a signed URL with a query string`() {
        assertThrows(IllegalArgumentException::class.java) {
            OssV4Signer.headersForGet("$url?x=1", credentials, time)
        }
    }
}
