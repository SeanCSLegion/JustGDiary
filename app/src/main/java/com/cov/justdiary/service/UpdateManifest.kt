package com.cov.justdiary.service

import java.net.URI
import java.util.Locale
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject

/**
 * Reader for the optional static `update.json` hosted on the object-storage mirror.
 *
 * The manifest only supplies candidate download URLs and expected bytes. It is not a
 * trust anchor: [GitHubReleaseUpdater] still requires the APK to carry the installed
 * app's signing certificate and a greater versionCode.
 */
internal object UpdateManifest {
    const val SCHEMA_VERSION = 1

    private val VERSION_NAME = Regex("\\d+(?:\\.\\d+){0,2}")
    private val SHA256 = Regex("[0-9a-f]{64}")
    private val GITHUB_HOSTS = setOf("github.com", "objects.githubusercontent.com")

    fun parse(raw: String, manifestUrl: String): GitHubReleaseUpdater.Release {
        val hosts = allowedDownloadHosts(manifestUrl)
        val json = Json.parseToJsonElement(raw).jsonObject
        require(json.long("schema") == SCHEMA_VERSION.toLong()) { "Unsupported update manifest schema" }
        val versionName = json.text("versionName")
        require(VERSION_NAME.matches(versionName)) { "Unsupported update version: $versionName" }
        val tag = json.text("tag")
        require(tag.removePrefix("v").removePrefix("V") == versionName) {
            "Update manifest tag does not match versionName"
        }
        val versionCode = json.long("versionCode")
        require(versionCode > 0) { "Update manifest versionCode is invalid" }
        val notes = (json["notes"] as? JsonPrimitive)?.takeIf { it.isString }?.content.orEmpty()
        val entries = json["apks"]?.jsonArray ?: error("Update manifest apks are missing")
        require(entries.isNotEmpty()) { "Update manifest has no APK URLs" }

        val apks = entries.map { element ->
            val entry = element.jsonObject
            val url = entry.text("url")
            requireTrustedDownloadUrl(url, hosts)
            val size = entry.long("size")
            require(size in 1..GitHubReleaseUpdater.MAX_APK_BYTES) { "Update manifest APK size is invalid" }
            val sha256 = entry.text("sha256").lowercase(Locale.ROOT)
            require(SHA256.matches(sha256)) { "Update manifest SHA-256 is invalid" }
            Apk(url, size, sha256)
        }
        require(apks.map { it.sha256 }.distinct().size == 1) { "Update manifest APK hashes disagree" }
        require(apks.map { it.size }.distinct().size == 1) { "Update manifest APK sizes disagree" }

        return GitHubReleaseUpdater.Release(
            tag = tag,
            versionName = versionName,
            notes = notes,
            downloadUrls = apks.map { it.url }.distinct(),
            expectedSize = apks.first().size,
            sha256 = apks.first().sha256,
            source = UpdateSource.MIRROR,
            versionCode = versionCode,
        )
    }

    fun allowedDownloadHosts(manifestUrl: String): Set<String> {
        val uri = parseHttpsUri(manifestUrl, "Update manifest URL")
        return GITHUB_HOSTS + uri.host.lowercase(Locale.ROOT)
    }

    fun requireTrustedDownloadUrl(url: String, manifestUrl: String?) {
        val hosts = if (manifestUrl == null) GITHUB_HOSTS else allowedDownloadHosts(manifestUrl)
        requireTrustedDownloadUrl(url, hosts)
    }

    fun requireTrustedGitHubDownloadUrl(url: String) {
        requireTrustedDownloadUrl(url, GITHUB_HOSTS)
    }

    fun sourceFor(url: String): UpdateSource {
        val uri = parseHttpsUri(url, "Update URL")
        return if (uri.host?.lowercase(Locale.ROOT) in GITHUB_HOSTS) UpdateSource.GITHUB else UpdateSource.MIRROR
    }

    private fun requireTrustedDownloadUrl(url: String, allowedHosts: Set<String>) {
        val uri = parseHttpsUri(url, "Update URL")
        val host = uri.host?.lowercase(Locale.ROOT) ?: error("Update URL host is missing")
        require(host in allowedHosts) { "Update URL host is not trusted: $host" }
    }

    private fun parseHttpsUri(value: String, label: String): URI {
        val uri = try {
            URI(value)
        } catch (error: Exception) {
            throw IllegalArgumentException("$label is invalid", error)
        }
        require(uri.scheme.equals("https", ignoreCase = true)) { "$label must use HTTPS" }
        require(uri.userInfo == null) { "$label must not include user info" }
        require(!uri.host.isNullOrBlank()) { "$label host is missing" }
        return uri
    }

    private fun JsonObject.text(name: String): String {
        val value = this[name] as? JsonPrimitive ?: error("Update manifest field is missing: $name")
        require(value.isString) { "Update manifest field is not a string: $name" }
        return value.content
    }

    private fun JsonObject.long(name: String): Long {
        val value = this[name] as? JsonPrimitive ?: error("Update manifest field is missing: $name")
        require(!value.isString) { "Update manifest field is not a number: $name" }
        return value.content.toLongOrNull() ?: error("Update manifest field is not an integer: $name")
    }

    private data class Apk(val url: String, val size: Long, val sha256: String)
}

/** Tries download sources in priority order; cancellation is never treated as a retryable failure. */
internal suspend fun <T> firstSuccessfulSource(
    sources: List<String>,
    attempt: suspend (String) -> T,
): T {
    require(sources.isNotEmpty()) { "Release has no download URL" }
    var lastError: Exception? = null
    for (source in sources) {
        try {
            return attempt(source)
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            lastError = error
        }
    }
    throw IllegalStateException(
        "APK download failed from all ${sources.size} source(s): ${lastError?.message ?: "unknown error"}",
        lastError,
    )
}
