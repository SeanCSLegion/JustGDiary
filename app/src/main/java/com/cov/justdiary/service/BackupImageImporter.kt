package com.cov.justdiary.service

import com.cov.justdiary.data.BackupException
import com.cov.justdiary.model.ImagePathUtil
import java.io.File

internal class BackupImageImporter(
    private val zip: ZipArchive.Reader,
    private val srcMap: Map<String, String>,
    private val imagesDir: File,
    private val stamp: Long,
) {
    private val copied = mutableMapOf<String, String>()
    // 本次导入新落盘的图片。DB 事务失败时整批删掉，不留"半套图片"。
    private val createdImages = mutableListOf<File>()
    var importedImages: Int = 0
        private set

    fun copyImage(rawSrc: String): String {
        if (!ImagePathUtil.isValidStoredSrc(rawSrc)) {
            throw BackupException.InvalidManifest("备份包含非法图片路径：$rawSrc")
        }
        val key = ImagePathUtil.normalizeSrcKey(rawSrc)
        return copied[key] ?: run {
            val entryName = srcMap[key]
            var result = key
            if (entryName != null) {
                val ext = BackupManifestReader.imageExtension(entryName)
                // 自增序号 + 存在性检查：同名旧文件绝不被覆盖（备份可重复导入）。
                var slot = importedImages + 1
                var target = File(imagesDir, "imp_${stamp}_$slot.$ext")
                while (target.exists()) {
                    slot += 1
                    target = File(imagesDir, "imp_${stamp}_$slot.$ext")
                }
                if (!ImagePathUtil.isInside(imagesDir, target)) {
                    throw BackupException.InvalidManifest("图片目标路径越界：${target.name}")
                }
                // 先登记再解：`extractTo` 中途抛异常时也在这批清理名单里。
                createdImages += target
                if (zip.extractTo(entryName, target)) {
                    importedImages += 1
                    result = ImagePathUtil.IMAGE_DIR_PREFIX + target.name
                    copied[key] = result
                } else {
                    target.delete()
                    createdImages.remove(target)
                }
            }
            result
        }
    }

    fun rollbackCreatedImages() {
        createdImages.forEach { image ->
            runCatching { image.delete() }
                .onFailure { Log.backup.w("清理未提交的导入图片失败：${image.name}") }
        }
    }
}
