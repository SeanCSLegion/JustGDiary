package com.cov.justdiary.service

import java.net.URI
import java.security.MessageDigest
import java.time.Instant
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

/** A dedicated, read-only Alibaba Cloud RAM user for signing mirror downloads. */
internal data class OssCredentials(
    val accessKeyId: String,
    val accessKeySecret: String,
)

/** Bucket + region parsed from an Aliyun OSS virtual-hosted default endpoint. */
internal data class OssEndpoint(val bucket: String, val region: String) {
    companion object {
        private val HOST = Regex("""^([a-z0-9][a-z0-9-]{1,62})\.oss-([a-z0-9-]+)\.aliyuncs\.com$""")

        fun fromUrl(url: String): OssEndpoint? {
            val host = runCatching { URI(url).host }.getOrNull()?.lowercase(Locale.ROOT) ?: return null
            val match = HOST.matchEntire(host) ?: return null
            return OssEndpoint(bucket = match.groupValues[1], region = match.groupValues[2])
        }
    }
}

/**
 * Signs a GET request for the Aliyun OSS V4 Authorization header.
 *
 * Alibaba Cloud blocks `.apk` downloads from the bucket's default domain unless the
 * request carries a signed Authorization header. The signature uses the caller's
 * clock, so a phone whose clock is more than 15 minutes off will be rejected by OSS;
 * the update path then falls back to GitHub.
 */
internal object OssV4Signer {
    private const val ALGORITHM = "OSS4-HMAC-SHA256"
    private const val PRODUCT = "oss"
    private const val TERMINATOR = "aliyun_v4_request"
    private const val UNSIGNED_PAYLOAD = "UNSIGNED-PAYLOAD"

    private val DATE_TIME = DateTimeFormatter
        .ofPattern("yyyyMMdd'T'HHmmss'Z'", Locale.US)
        .withZone(ZoneOffset.UTC)
    private val DATE = DateTimeFormatter
        .ofPattern("yyyyMMdd", Locale.US)
        .withZone(ZoneOffset.UTC)

    fun headersForGet(
        url: String,
        credentials: OssCredentials,
        now: Instant = Instant.now(),
    ): Map<String, String> {
        val uri = URI(url)
        require(uri.scheme.equals("https", ignoreCase = true)) { "OSS request must use HTTPS" }
        require(uri.rawQuery == null) { "OSS signed URL must not contain a query string" }
        val endpoint = OssEndpoint.fromUrl(url) ?: error("Not an Aliyun OSS bucket URL")
        val rawPath = uri.rawPath.orEmpty()
        require(rawPath.startsWith("/") && rawPath.length > 1) { "OSS object path is missing" }

        val dateTime = DATE_TIME.format(now)
        val date = DATE.format(now)
        val scope = "$date/${endpoint.region}/$PRODUCT/$TERMINATOR"
        val canonicalUri = "/${endpoint.bucket}$rawPath"
        // OSS V4 requires x-oss-content-sha256 and x-oss-date in the canonical
        // headers; Content-Type and Content-MD5 only participate when present.
        val canonicalHeaders = "x-oss-content-sha256:$UNSIGNED_PAYLOAD\nx-oss-date:$dateTime\n"
        val canonicalRequest = "GET\n$canonicalUri\n\n$canonicalHeaders\n\n$UNSIGNED_PAYLOAD"
        val stringToSign = "$ALGORITHM\n$dateTime\n$scope\n${sha256Hex(canonicalRequest)}"
        val signingKey = hmac(
            hmac(
                hmac(
                    hmac(("aliyun_v4" + credentials.accessKeySecret).toByteArray(Charsets.UTF_8), date),
                    endpoint.region,
                ),
                PRODUCT,
            ),
            TERMINATOR,
        )
        val signature = hex(hmac(signingKey, stringToSign))
        return mapOf(
            "x-oss-date" to dateTime,
            "x-oss-content-sha256" to UNSIGNED_PAYLOAD,
            "Authorization" to
                "$ALGORITHM Credential=${credentials.accessKeyId}/$scope,Signature=$signature",
        )
    }

    private fun hmac(key: ByteArray, value: String): ByteArray {
        val mac = Mac.getInstance("HmacSHA256")
        mac.init(SecretKeySpec(key, "HmacSHA256"))
        return mac.doFinal(value.toByteArray(Charsets.UTF_8))
    }

    private fun sha256Hex(value: String): String =
        hex(MessageDigest.getInstance("SHA-256").digest(value.toByteArray(Charsets.UTF_8)))

    private fun hex(value: ByteArray): String = value.joinToString("") { "%02x".format(it) }
}
