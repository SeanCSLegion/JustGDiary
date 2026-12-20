package com.cov.justdiary.data

import android.content.Context
import com.cov.justdiary.data.db.JustDiarySchema
import com.cov.justdiary.model.ContentFlatten
import com.cov.justdiary.model.ContentPart
import com.cov.justdiary.model.DateUtil
import com.cov.justdiary.service.BackupService
import com.cov.justdiary.service.OssCredentialStore
import com.cov.justdiary.service.OssCredentials
import com.cov.justdiary.service.SettingsStore
import com.cov.justdiary.service.ZipArchive
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.time.ZoneId

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class MirrorCredentialBackupServiceTest {
    private lateinit var context: Context
    private lateinit var settings: SettingsStore
    private lateinit var repository: DiaryRepository
    private lateinit var backupService: BackupService
    private lateinit var credentialStore: OssCredentialStore

    private val json = Json { ignoreUnknownKeys = true }
    private val credentials = OssCredentials("test-id", "test-secret")
    private val passphrase = "correct horse battery staple"

    @Before
    fun setUp() {
        context = RuntimeEnvironment.getApplication()
        settings = SettingsStore(context)
        repository = DiaryRepository(context, settings)
        backupService = BackupService(context, repository, settings)
        credentialStore = OssCredentialStore(context)
        credentialStore.clear()
    }

    @After
    fun tearDown() {
        credentialStore.clear()
        context.deleteDatabase(JustDiarySchema.DB_NAME)
        repository.imagesDir.deleteRecursively()
    }

    @Test
    fun `encrypted mirror credentials round trip through a backup`(): Unit = runBlocking {
        repository.prepare()
        writeDay()
        credentialStore.save(credentials.accessKeyId, credentials.accessKeySecret)

        val file = backupService.exportBackup(
            includeSettings = true,
            credentialPassphrase = passphrase,
        )
        ZipArchive.open(file).use { zip ->
            val raw = zip.readBytes("manifest.json")!!.decodeToString()
            assertFalse("access key id must not be plaintext", raw.contains(credentials.accessKeyId))
            assertFalse("access key secret must not be plaintext", raw.contains(credentials.accessKeySecret))
            val manifest = json.decodeFromString(BackupManifest.serializer(), raw)
            assertTrue(manifest.encryptedMirrorCredentials.isNotEmpty())
        }
        assertTrue(backupService.hasEncryptedMirrorCredentials(file))

        credentialStore.clear()
        val wrongPassphrase = runCatching {
            backupService.importBackup(file, ImportMode.SKIP, credentialPassphrase = "wrong passphrase")
        }
        assertTrue(
            "a wrong passphrase must not silently restore anything",
            wrongPassphrase.exceptionOrNull() is BackupException.InvalidMirrorCredentials,
        )
        assertNull(credentialStore.load())

        val stats = backupService.importBackup(file, ImportMode.SKIP, credentialPassphrase = passphrase)
        assertTrue(stats.mirrorCredentialsRestored)
        assertEquals(credentials, credentialStore.load())
        file.delete()
    }

    @Test
    fun `export without a passphrase leaves credentials out`(): Unit = runBlocking {
        repository.prepare()
        writeDay()
        credentialStore.save(credentials.accessKeyId, credentials.accessKeySecret)

        val file = backupService.exportBackup(includeSettings = true)
        ZipArchive.open(file).use { zip ->
            val manifest = json.decodeFromString(
                BackupManifest.serializer(),
                zip.readBytes("manifest.json")!!.decodeToString(),
            )
            assertEquals("", manifest.encryptedMirrorCredentials)
        }
        assertFalse(backupService.hasEncryptedMirrorCredentials(file))

        credentialStore.clear()
        val stats = backupService.importBackup(file, ImportMode.SKIP)
        assertFalse(stats.mirrorCredentialsRestored)
        assertNull(credentialStore.load())
        file.delete()
    }

    private suspend fun writeDay() {
        val startUtc = DateUtil.parseDayKey("2026-12-20")!!
            .atTime(12, 0)
            .atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        repository.addBlock(
            startTimeUtc = startUtc,
            contentJson = ContentFlatten.serializeContent(listOf(ContentPart(text = "凭证备份"))),
            dayStartHour = 4,
        )
    }
}
