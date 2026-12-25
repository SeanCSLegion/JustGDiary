package com.cov.justdiary.service

import androidx.work.Data
import java.io.File

internal object ReleaseWorkData {
    const val KEY_TAG = "tag"
    const val KEY_VERSION = "version"
    const val KEY_VERSION_CODE = "version_code"
    const val KEY_SOURCE = "source"
    const val KEY_NOTES = "notes"
    const val KEY_URL = "url"
    const val KEY_URLS = "urls"
    const val KEY_SIZE = "size"
    const val KEY_SHA256 = "sha256"
    const val KEY_FILE = "file"
    const val KEY_ERROR = "error"
    const val KEY_DOWNLOADED = "downloaded"

    fun input(release: GitHubReleaseUpdater.Release): Data = baseData(release).build()

    private fun baseData(release: GitHubReleaseUpdater.Release): Data.Builder = Data.Builder()
        .putString(KEY_TAG, release.tag).putString(KEY_VERSION, release.versionName)
        .putString(KEY_NOTES, release.notes).putString(KEY_URL, release.downloadUrls.firstOrNull())
        .putStringArray(KEY_URLS, release.downloadUrls.toTypedArray())
        .putLong(KEY_VERSION_CODE, release.versionCode ?: 0L)
        .putString(KEY_SOURCE, release.source.name)
        .putLong(KEY_SIZE, release.expectedSize).putString(KEY_SHA256, release.sha256)

    /** Reads both current URL lists and pre-mirror work items that only carry KEY_URL. */
    fun releaseFrom(data: Data): GitHubReleaseUpdater.Release {
        val urls = data.getStringArray(KEY_URLS)?.filter { it.isNotBlank() }.orEmpty()
            .ifEmpty { listOfNotNull(data.getString(KEY_URL)?.takeIf { it.isNotBlank() }) }
        require(urls.isNotEmpty()) { "Missing download URL" }
        return GitHubReleaseUpdater.Release(
            tag = data.getString(KEY_TAG) ?: error("Missing release tag"),
            versionName = data.getString(KEY_VERSION) ?: error("Missing version"),
            notes = data.getString(KEY_NOTES).orEmpty(),
            downloadUrls = urls,
            expectedSize = data.getLong(KEY_SIZE, 0L),
            sha256 = data.getString(KEY_SHA256),
            source = data.getString(KEY_SOURCE)?.let { name ->
                UpdateSource.entries.firstOrNull { it.name == name }
            } ?: UpdateSource.GITHUB,
            versionCode = data.getLong(KEY_VERSION_CODE, 0L).takeIf { it > 0 },
        )
    }

    fun progressData(source: UpdateSource?, downloaded: Long, total: Long): Data {
        val builder = Data.Builder().putLong(KEY_DOWNLOADED, downloaded).putLong(KEY_SIZE, total)
        if (source != null) builder.putString(KEY_SOURCE, source.name)
        return builder.build()
    }

    fun successData(release: GitHubReleaseUpdater.Release, file: File): Data =
        baseData(release).putString(KEY_FILE, file.absolutePath).build()

    fun workDataOfError(error: Throwable): Data =
        Data.Builder().putString(KEY_ERROR, error.message ?: "APK verification failed").build()
}
