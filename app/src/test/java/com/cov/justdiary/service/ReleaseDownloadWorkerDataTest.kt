package com.cov.justdiary.service

import androidx.work.Data
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ReleaseDownloadWorkerDataTest {
    private val sha = "ab".repeat(32)
    private val mirrorUrl = "https://justdiary-mirror.oss-cn-hangzhou.aliyuncs.com/justdiary/apk/JustGDiary-2.0.6.apk"
    private val githubUrl =
        "https://github.com/SeanCSLegion/JustGDiary/releases/download/v2.0.6/JustGDiary-2.0.6.apk"
    private val release = GitHubReleaseUpdater.Release(
        tag = "v2.0.6",
        versionName = "2.0.6",
        notes = "Mirror update",
        downloadUrls = listOf(mirrorUrl, githubUrl),
        expectedSize = 4_200_000L,
        sha256 = sha,
        source = UpdateSource.MIRROR,
        versionCode = 20L,
    )

    @Test
    fun `work input round trips candidate urls and version code`() {
        val restored = ReleaseDownloadWorker.releaseFrom(ReleaseDownloadWorker.input(release))

        assertEquals(release, restored)
    }

    @Test
    fun `work input from before the mirror still loads its single url`() {
        val legacy = Data.Builder()
            .putString(ReleaseDownloadWorker.KEY_TAG, "v2.0.5")
            .putString(ReleaseDownloadWorker.KEY_VERSION, "2.0.5")
            .putString(ReleaseDownloadWorker.KEY_NOTES, "Old notes")
            .putString(ReleaseDownloadWorker.KEY_URL, githubUrl)
            .putLong(ReleaseDownloadWorker.KEY_SIZE, 4_100_000L)
            .putString(ReleaseDownloadWorker.KEY_SHA256, sha)
            .build()

        val restored = ReleaseDownloadWorker.releaseFrom(legacy)

        assertEquals(listOf(githubUrl), restored.downloadUrls)
        assertEquals("2.0.5", restored.versionName)
        assertEquals(UpdateSource.GITHUB, restored.source)
        assertNull(restored.versionCode)
    }
}
