package com.cov.justdiary.service

import kotlinx.serialization.json.addJsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdateManifestTest {
    private val sha = "ab".repeat(32)
    private val manifestUrl = "https://justdiary-mirror.oss-cn-hangzhou.aliyuncs.com/justdiary/update.json"
    private val mirrorUrl = "https://justdiary-mirror.oss-cn-hangzhou.aliyuncs.com/justdiary/apk/JustGDiary-2.0.6.apk"
    private val githubUrl =
        "https://github.com/SeanCSLegion/JustGDiary/releases/download/v2.0.6/JustGDiary-2.0.6.apk"

    private fun manifestJson(
        schema: Int = 1,
        tag: String = "v2.0.6",
        versionName: String = "2.0.6",
        versionCode: Long = 20,
        notes: String = "Mirror update",
        urls: List<String> = listOf(mirrorUrl, githubUrl),
        sizes: List<Long> = urls.map { 4_200_000L },
        hashes: List<String> = urls.map { sha },
    ): String = buildJsonObject {
        put("schema", schema)
        put("tag", tag)
        put("versionName", versionName)
        put("versionCode", versionCode)
        put("notes", notes)
        putJsonArray("apks") {
            urls.forEachIndexed { index, url ->
                addJsonObject {
                    put("url", url)
                    put("size", sizes.getOrElse(index) { 4_200_000L })
                    put("sha256", hashes.getOrElse(index) { sha })
                }
            }
        }
    }.toString()

    @Test
    fun `parses the ordered mirror candidates and version code`() {
        val release = UpdateManifest.parse(manifestJson(), manifestUrl)

        assertEquals("v2.0.6", release.tag)
        assertEquals("2.0.6", release.versionName)
        assertEquals("Mirror update", release.notes)
        assertEquals(20L, release.versionCode)
        assertEquals(4_200_000L, release.expectedSize)
        assertEquals(sha, release.sha256)
        assertEquals(UpdateSource.MIRROR, release.source)
        assertEquals(listOf(mirrorUrl, githubUrl), release.downloadUrls)
    }

    @Test
    fun `accepts the github objects host as a fallback candidate`() {
        val objectsUrl =
            "https://objects.githubusercontent.com/github-production-release-asset/JustGDiary-2.0.6.apk"
        val release = UpdateManifest.parse(manifestJson(urls = listOf(mirrorUrl, objectsUrl)), manifestUrl)

        assertEquals(listOf(mirrorUrl, objectsUrl), release.downloadUrls)
    }

    @Test
    fun `rejects an unsupported schema`() {
        val error = assertThrows(IllegalArgumentException::class.java) {
            UpdateManifest.parse(manifestJson(schema = 2), manifestUrl)
        }
        assertTrue(error.message.orEmpty().contains("schema"))
    }

    @Test
    fun `rejects a tag that disagrees with the version name`() {
        assertThrows(IllegalArgumentException::class.java) {
            UpdateManifest.parse(manifestJson(tag = "v2.0.7"), manifestUrl)
        }
    }

    @Test
    fun `rejects a non positive or missing version code`() {
        assertThrows(IllegalArgumentException::class.java) {
            UpdateManifest.parse(manifestJson(versionCode = 0), manifestUrl)
        }
        assertThrows(IllegalStateException::class.java) {
            UpdateManifest.parse(manifestJson().replace(",\"versionCode\":20", ""), manifestUrl)
        }
    }

    @Test
    fun `rejects insecure or lookalike download hosts`() {
        val insecure = mirrorUrl.replace("https://", "http://")
        val lookalike = "https://github.com.evil.example/JustGDiary-2.0.6.apk"
        val foreign = "https://downloads.example/JustGDiary-2.0.6.apk"
        listOf(insecure, lookalike, foreign).forEach { url ->
            assertThrows(IllegalArgumentException::class.java) {
                UpdateManifest.parse(manifestJson(urls = listOf(url)), manifestUrl)
            }
        }
    }

    @Test
    fun `rejects an insecure manifest url before trusting its host`() {
        assertThrows(IllegalArgumentException::class.java) {
            UpdateUrlPolicy.allowedDownloadHosts("http://justdiary-mirror.oss-cn-hangzhou.aliyuncs.com/update.json")
        }
    }

    @Test
    fun `rejects download sources that disagree on size or hash`() {
        assertThrows(IllegalArgumentException::class.java) {
            UpdateManifest.parse(manifestJson(sizes = listOf(4_200_000L, 4_200_001L)), manifestUrl)
        }
        assertThrows(IllegalArgumentException::class.java) {
            UpdateManifest.parse(manifestJson(hashes = listOf(sha, "cd".repeat(32))), manifestUrl)
        }
    }

    @Test
    fun `rejects missing apks and malformed hashes`() {
        assertThrows(IllegalArgumentException::class.java) {
            UpdateManifest.parse(manifestJson(urls = emptyList()), manifestUrl)
        }
        assertThrows(IllegalArgumentException::class.java) {
            UpdateManifest.parse(manifestJson(hashes = listOf("not-a-sha", "not-a-sha")), manifestUrl)
        }
    }

    @Test
    fun `github url validation requires an exact https host`() {
        UpdateUrlPolicy.requireTrustedGitHubDownloadUrl(githubUrl)
        assertThrows(IllegalArgumentException::class.java) {
            UpdateUrlPolicy.requireTrustedGitHubDownloadUrl("https://github.com.evil.example/JustGDiary.apk")
        }
        assertThrows(IllegalArgumentException::class.java) {
            UpdateUrlPolicy.requireTrustedGitHubDownloadUrl("http://github.com/JustGDiary.apk")
        }
    }

    @Test
    fun `classifies the source of each trusted download url`() {
        assertEquals(UpdateSource.MIRROR, UpdateUrlPolicy.sourceFor(mirrorUrl))
        assertEquals(UpdateSource.GITHUB, UpdateUrlPolicy.sourceFor(githubUrl))
        assertEquals(
            UpdateSource.GITHUB,
            UpdateUrlPolicy.sourceFor("https://objects.githubusercontent.com/github-production-release-asset/JustGDiary.apk"),
        )
    }
}
