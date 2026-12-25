package com.cov.justdiary.service

import android.content.Context
import com.cov.justdiary.data.BackupImageRef
import com.cov.justdiary.data.BackupManifest
import com.cov.justdiary.data.DiaryRepository
import com.cov.justdiary.model.AppSettingsJson
import com.cov.justdiary.model.ImagePathUtil
import kotlinx.serialization.json.Json
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

internal class BackupPackageWriter(
    private val appContext: Context,
    private val repository: DiaryRepository,
    private val settings: SettingsStore,
    private val mirrorCredentials: OssCredentialStore,
    private val json: Json,
) {
    suspend fun write(includeSettings: Boolean, credentialPassphrase: String?): File {
        val stamp = System.currentTimeMillis()
        val workDir = File(appContext.cacheDir, "jdiary_export_$stamp").apply { mkdirs() }
        return try {
            val dbDir = File(workDir, "db").apply { mkdirs() }
            val imagesWorkDir = File(workDir, "images").apply { mkdirs() }

            val snapshot = File(dbDir, "just_diary.db")
            repository.snapshotDatabaseTo(snapshot)

            val imageRefs = collectImageRefs(imagesWorkDir)

            val manifest = BackupManifest(
                formatVersion = BackupManifest.FORMAT_VERSION,
                appVersion = appVersionName(),
                exportedAt = stamp,
                includeSettings = includeSettings,
                diaryCount = repository.countDiaries(),
                blockCount = repository.countBlocks(),
                imageCount = imageRefs.size,
                images = imageRefs,
                settingsJson = if (includeSettings) {
                    json.encodeToString(AppSettingsJson.from(settings.load()))
                } else {
                    ""
                },
                encryptedMirrorCredentials = if (includeSettings && !credentialPassphrase.isNullOrEmpty()) {
                    mirrorCredentials.load()?.let {
                        MirrorCredentialBackup.encrypt(it, credentialPassphrase)
                    }.orEmpty()
                } else {
                    ""
                },
            )

            val sources = buildList {
                add(ZipArchive.Source.Bytes(BackupService.MANIFEST_NAME, json.encodeToString(manifest).toByteArray()))
                add(ZipArchive.Source.FileSource(BackupService.DATABASE_NAME, snapshot))
                imagesWorkDir.listFiles()
                    ?.sortedBy { it.name }
                    ?.forEach { add(ZipArchive.Source.FileSource("images/${it.name}", it)) }
            }

            val outName = "JustDiary_${timestampForFileName()}.jdiary"
            val outFile = File(appContext.cacheDir, outName)
            if (outFile.exists()) outFile.delete()
            ZipArchive.create(outFile, sources)
            Log.backup.i("导出完成：${manifest.diaryCount} 天 / ${manifest.blockCount} 片段 / ${imageRefs.size} 图")
            outFile
        } finally {
            workDir.deleteRecursively()
        }
    }

    /** 收集被引用的图片，按 basename 去重改名后复制到工作目录。 */
    private suspend fun collectImageRefs(imagesWorkDir: File): List<BackupImageRef> {
        val refs = mutableListOf<BackupImageRef>()
        val usedNames = mutableSetOf<String>()

        for ((_, contentJson) in repository.rawBlocksForBackup()) {
            for (rawSrc in ImagePathUtil.collectImageSrcs(contentJson)) {
                val key = ImagePathUtil.normalizeSrcKey(rawSrc)
                val source = repository.resolveImagePath(key)
                if (!source.exists()) continue

                val target = uniqueTarget(imagesWorkDir, key.substringAfterLast('/'), usedNames)
                try {
                    source.copyTo(target, overwrite = true)
                    refs.add(BackupImageRef(src = key, file = "images/${target.name}"))
                } catch (error: Throwable) {
                    // 单张图失败不中断整包导出（与 iOS 一致）
                    Log.backup.e("复制图片失败：$key", error)
                }
            }
        }
        return refs
    }

    private fun uniqueTarget(dir: File, fileName: String, usedNames: MutableSet<String>): File {
        var name = fileName
        var target = File(dir, name)
        var counter = 1
        while (target.name in usedNames) {
            val base = name.substringBeforeLast('.', name)
            val ext = name.substringAfterLast('.', "")
            name = if (ext.isEmpty()) "${base}_$counter" else "${base}_$counter.$ext"
            target = File(dir, name)
            counter++
        }
        usedNames.add(target.name)
        return target
    }

    private fun appVersionName(): String = runCatching {
        @Suppress("DEPRECATION")
        appContext.packageManager.getPackageInfo(appContext.packageName, 0).versionName
    }.getOrNull() ?: BackupService.DEFAULT_APP_VERSION

    private fun timestampForFileName(): String =
        SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
}
