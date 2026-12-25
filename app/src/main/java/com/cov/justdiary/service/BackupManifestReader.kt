package com.cov.justdiary.service

import com.cov.justdiary.data.BackupException
import com.cov.justdiary.data.BackupManifest
import com.cov.justdiary.model.ImagePathUtil
import kotlinx.serialization.json.Json
import java.util.Locale

internal object BackupManifestReader {
    const val MANIFEST_NAME: String = "manifest.json"
    const val LEGACY_PREFIX: String = "jdiary_export/"
    const val DEFAULT_IMAGE_EXT: String = "jpg"
    val IMAGE_EXTENSIONS: Set<String> = setOf("jpg", "jpeg", "png", "webp", "heic", "heif")

    fun readManifest(zip: ZipArchive.Reader, json: Json): BackupManifest {
        val bytes = zip.readBytes(MANIFEST_NAME)
            ?: zip.readBytes("$LEGACY_PREFIX$MANIFEST_NAME")
            ?: throw BackupException.InvalidManifest()
        return runCatching {
            json.decodeFromString(BackupManifest.serializer(), bytes.decodeToString())
        }.getOrElse { throw BackupException.InvalidManifest("manifest.json 解析失败：${it.message}") }
    }

    /**
     * 校验 manifest 里的图片映射。
     *
     * 规则：
     * - `src` 归一后必须是 `images/<safe-name>`；
     * - `file` 必须是 `images/<safe-name>`（允许旧布局的 `jdiary_export/` 前缀）；
     * - 扩展名必须在白名单里（备份只可能有图片）；
     * - 同一个 `src` 可以出现多次（导出时两个片段共用一张图会产生多条），取第一条。
     *
     * 返回 `src -> zip entry`（entry 取实际存在的那个；缺失图片允许，后续只指向原 key）。
     */
    fun validatedImageEntries(
        zip: ZipArchive.Reader,
        manifest: BackupManifest,
    ): Map<String, String> {
        val result = LinkedHashMap<String, String>()
        for (ref in manifest.images) {
            val src = normalizedManifestSrc(ref.src)
                ?: throw BackupException.InvalidManifest("备份包含非法图片 src：${ref.src}")
            val entry = validatedImageEntry(ref.file)
                ?: throw BackupException.InvalidManifest("备份包含非法图片路径：${ref.file}")
            // 同一个 src 可能有多条（两个片段共用一张图），取第一条即可；
            // 不能因此拒绝整包，否则本应用自己导出的包都导不回来。
            result.putIfAbsent(src, zipEntryFor(zip, entry))
        }
        return result
    }

    /** manifest 的 `src` 允许省略 `images/` 前缀（旧包），但归一后必须安全。 */
    private fun normalizedManifestSrc(raw: String): String? {
        val candidate = if (raw.startsWith(ImagePathUtil.IMAGE_DIR_PREFIX)) {
            raw
        } else {
            ImagePathUtil.IMAGE_DIR_PREFIX + raw
        }
        return candidate.takeIf(ImagePathUtil::isValidStoredSrc)
    }

    /** manifest 的 `file` 必须是 zip 内的 `images/<safe-name>`；允许旧布局前缀。 */
    private fun validatedImageEntry(raw: String): String? {
        val stripped = raw.removePrefix(LEGACY_PREFIX)
        if (!stripped.startsWith(ImagePathUtil.IMAGE_DIR_PREFIX)) return null
        val name = stripped.removePrefix(ImagePathUtil.IMAGE_DIR_PREFIX)
        if (!ImagePathUtil.isSafeImageFileName(name)) return null
        val ext = name.substringAfterLast('.', "").lowercase(Locale.ROOT)
        if (ext !in IMAGE_EXTENSIONS) return null
        return ImagePathUtil.IMAGE_DIR_PREFIX + name
    }

    /** 实际 zip entry：优先无前缀布局，再兼容 `jdiary_export/` 前缀。 */
    private fun zipEntryFor(zip: ZipArchive.Reader, entry: String): String =
        if (zip.contains(entry)) entry
        else if (zip.contains(LEGACY_PREFIX + entry)) LEGACY_PREFIX + entry
        else entry

    fun imageExtension(entry: String): String {
        val ext = entry.substringAfterLast('.', "").lowercase(Locale.ROOT)
        return if (ext in IMAGE_EXTENSIONS) ext else DEFAULT_IMAGE_EXT
    }
}
