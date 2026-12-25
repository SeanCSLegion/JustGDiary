package com.cov.justdiary.service

import android.content.Context
import com.cov.justdiary.data.BackupException
import com.cov.justdiary.data.BackupImageRef
import com.cov.justdiary.data.BackupManifest
import com.cov.justdiary.data.BackupStats
import com.cov.justdiary.data.DiaryRepository
import com.cov.justdiary.data.ImportMode
import com.cov.justdiary.model.AppSettingsJson
import com.cov.justdiary.model.ImagePathUtil
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * 备份包的导出与导入。对应 iOS `Services/BackupService.swift`。
 *
 * ## 包结构（跨端契约，不能改）
 *
 * ```
 * JustDiary_yyyyMMdd_HHmmss.jdiary   （= 标准 zip）
 * ├── manifest.json       BackupManifest
 * ├── db/just_diary.db    SQLite 快照（iOS 用 sqlite3_backup，这里用 VACUUM INTO）
 * └── images/<name>       被引用的图片
 * ```
 *
 * 导入兼容旧布局 `jdiary_export/…` 前缀（与 iOS 一致）。
 *
 * ## 与 iOS 的差异（都是为了不在 Android 上 OOM）
 *
 * - 导出**流式**写 zip（iOS 把整个包拼成 `Data`）；
 * - 导入用 [ZipArchive.Reader] 按需读 entry、流式落盘（iOS 解成 `[String: Data]`）。
 *
 * ## 注意
 *
 * 2.0 的 `settingsJson` 只含 11 个业务设置项；`search_index_version` 不是偏好，
 * 刻意不在其中（恢复备份不能重置它）。备份只接受 `formatVersion = 2`。
 */
class BackupService(
    context: Context,
    private val repository: DiaryRepository,
    private val settings: SettingsStore,
) {

    private val appContext: Context = context.applicationContext
    private val mirrorCredentials = OssCredentialStore(appContext)

    private val json = Json {
        encodeDefaults = true
        explicitNulls = false
        ignoreUnknownKeys = true
        prettyPrint = false
    }

    private val imagesDir: File get() = repository.imagesDir

    // ------------------------------------------------------------------ 导出

    /**
     * 导出备份包，返回落在缓存目录里的 `.jdiary` 文件。
     *
     * @param includeSettings 是否把设置写进 `settingsJson`（对应 iOS 的"仅数据 / 数据+设置"）。
     */
    suspend fun exportBackup(
        includeSettings: Boolean,
        credentialPassphrase: String? = null,
    ): File = withContext(Dispatchers.IO) {
        repository.ensureSearchIndex()

        val stamp = System.currentTimeMillis()
        val workDir = File(appContext.cacheDir, "jdiary_export_$stamp").apply { mkdirs() }
        try {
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
                add(ZipArchive.Source.Bytes(MANIFEST_NAME, json.encodeToString(manifest).toByteArray()))
                add(ZipArchive.Source.FileSource(DATABASE_NAME, snapshot))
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

    // ------------------------------------------------------------------ 导入

    /**
     * 导入备份包。`mode` 决定已存在的日期是**整天跳过**还是**整天替换**
     * （没有块级合并 —— 与 iOS 一致）。
     */
    suspend fun importBackup(
        backupFile: File,
        mode: ImportMode,
        credentialPassphrase: String? = null,
    ): BackupStats = withContext(Dispatchers.IO) {
        val stamp = System.currentTimeMillis()
        val workDir = File(appContext.cacheDir, "jdiary_import_$stamp").apply { mkdirs() }
        try {
            ZipArchive.open(backupFile).use { zip ->
                val manifest = BackupManifestReader.readManifest(zip, json)
                if (manifest.formatVersion != BackupManifest.FORMAT_VERSION) {
                    throw BackupException.InvalidVersion(manifest.formatVersion)
                }
                val restoredMirrorCredentials = manifest.encryptedMirrorCredentials
                    .takeIf { it.isNotEmpty() }
                    ?.let { envelope ->
                        if (credentialPassphrase.isNullOrEmpty()) {
                            null
                        } else {
                            runCatching { MirrorCredentialBackup.decrypt(envelope, credentialPassphrase) }
                                .getOrElse {
                                    throw BackupException.InvalidMirrorCredentials(
                                        "备份口令不正确，或备份里的镜像凭证已损坏；未导入任何内容，请重新选择备份",
                                    )
                                }
                        }
                    }

                val backupDb = File(workDir, "backup.db")
                val dbExtracted = zip.extractTo(DATABASE_NAME, backupDb) ||
                    zip.extractTo("$LEGACY_PREFIX$DATABASE_NAME", backupDb)
                if (!dbExtracted) throw BackupException.InvalidManifest("备份包里没有数据库")

                // 先校验 manifest 里的图片映射，任何可疑路径都整包拒绝。
                val srcMap = BackupManifestReader.validatedImageEntries(zip, manifest)
                val imageImporter = BackupImageImporter(zip, srcMap, imagesDir, stamp)

                val merged = try {
                    repository.mergeBackupDatabase(backupDb.absolutePath, mode, imageImporter::copyImage)
                } catch (error: Throwable) {
                    // 整个 DB 合并在一个事务里，回滚后这些图片已经没有任何引用。
                    imageImporter.rollbackCreatedImages()
                    throw error
                }
                var stats = merged.copy(importedImages = imageImporter.importedImages)

                if (manifest.settingsJson.isNotEmpty()) {
                    val current = settings.load()
                    val parsed = runCatching {
                        json.decodeFromString(AppSettingsJson.serializer(), manifest.settingsJson)
                    }.getOrNull()
                    if (parsed != null) {
                        // 服务层不写设置：语言/主题要由 SettingsViewModel 执行副作用。
                        val restored = parsed.toSettings(current)
                        stats = stats.copy(
                            settingsRestored = true,
                            restoredSettings = restored,
                        )
                    }
                }

                if (restoredMirrorCredentials != null) {
                    mirrorCredentials.save(
                        restoredMirrorCredentials.accessKeyId,
                        restoredMirrorCredentials.accessKeySecret,
                    )
                    stats = stats.copy(mirrorCredentialsRestored = true)
                }

                Log.backup.i(
                    "导入完成：+${stats.importedDays} 天 / ~${stats.skippedDays} 跳过 / " +
                        "${stats.overwrittenDays} 覆盖 / ${stats.importedBlocks} 片段 / ${stats.importedImages} 图",
                )
                stats
            }
        } finally {
            workDir.deleteRecursively()
        }
    }

    /**
     * Whether the selected backup contains an encrypted mirror credential.
     *
     * Used by the settings UI to ask for the backup passphrase before importing;
     * callers treat a malformed package as false and let normal import validation
     * report the actual problem.
     */
    suspend fun hasEncryptedMirrorCredentials(backupFile: File): Boolean =
        withContext(Dispatchers.IO) {
            ZipArchive.open(backupFile).use { zip ->
                BackupManifestReader.readManifest(zip, json).encryptedMirrorCredentials.isNotEmpty()
            }
        }

    // ------------------------------------------------------------------ 工具

    private fun appVersionName(): String = runCatching {
        @Suppress("DEPRECATION")
        appContext.packageManager.getPackageInfo(appContext.packageName, 0).versionName
    }.getOrNull() ?: DEFAULT_APP_VERSION

    private fun timestampForFileName(): String =
        SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())

    companion object {
        const val MANIFEST_NAME: String = BackupManifestReader.MANIFEST_NAME
        const val DATABASE_NAME: String = "db/just_diary.db"
        const val LEGACY_PREFIX: String = BackupManifestReader.LEGACY_PREFIX
        const val DEFAULT_IMAGE_EXT: String = BackupManifestReader.DEFAULT_IMAGE_EXT
        val IMAGE_EXTENSIONS: Set<String> = BackupManifestReader.IMAGE_EXTENSIONS
        const val DEFAULT_APP_VERSION: String = "1.0"
        const val BACKUP_EXTENSION: String = "jdiary"
        const val BACKUP_MIME: String = "application/octet-stream"
    }
}
