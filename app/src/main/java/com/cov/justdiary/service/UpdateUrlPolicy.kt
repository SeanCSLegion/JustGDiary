package com.cov.justdiary.service

import java.net.URI
import java.util.Locale

internal object UpdateUrlPolicy {
    private val GITHUB_HOSTS = setOf("github.com", "objects.githubusercontent.com")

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

    internal fun requireTrustedDownloadUrl(url: String, allowedHosts: Set<String>) {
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
}
