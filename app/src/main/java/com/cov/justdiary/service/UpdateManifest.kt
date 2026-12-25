package com.cov.justdiary.service

import java.util.Locale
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

    fun parse(raw: String, manifestUrl: String): Release {
        val hosts = UpdateUrlPolicy.allowedDownloadHosts(manifestUrl)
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
            UpdateUrlPolicy.requireTrustedDownloadUrl(url, hosts)
            val size = entry.long("size")
            require(size in 1..MAX_APK_BYTES) { "Update manifest APK size is invalid" }
            val sha256 = entry.text("sha256").lowercase(Locale.ROOT)
            require(SHA256.matches(sha256)) { "Update manifest SHA-256 is invalid" }
            Apk(url, size, sha256)
        }
        require(apks.map { it.sha256 }.distinct().size == 1) { "Update manifest APK hashes disagree" }
        require(apks.map { it.size }.distinct().size == 1) { "Update manifest APK sizes disagree" }

        return Release(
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

    fun allowedDownloadHosts(manifestUrl: String): Set<String> =
        UpdateUrlPolicy.allowedDownloadHosts(manifestUrl)

    fun requireTrustedDownloadUrl(url: String, manifestUrl: String?) {
        UpdateUrlPolicy.requireTrustedDownloadUrl(url, manifestUrl)
    }

    fun requireTrustedGitHubDownloadUrl(url: String) {
        UpdateUrlPolicy.requireTrustedGitHubDownloadUrl(url)
    }

    fun sourceFor(url: String): UpdateSource = UpdateUrlPolicy.sourceFor(url)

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
