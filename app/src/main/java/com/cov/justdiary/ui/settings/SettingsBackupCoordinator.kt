package com.cov.justdiary.ui.settings

import android.content.Context
import android.net.Uri
import com.cov.justdiary.app.AppContainer
import com.cov.justdiary.data.ImportMode
import com.cov.justdiary.service.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

internal class SettingsBackupCoordinator(
    private val container: AppContainer,
    private val state: MutableStateFlow<SettingsUiState>,
    private val scope: () -> CoroutineScope,
) {
    /** Only held in memory while the passphrase dialog is moving into the import. */
    private var pendingImportPassphrase: String? = null
    private var pendingImportMode: ImportMode? = null

    fun exportTo(
        context: Context,
        target: Uri,
        includeSettings: Boolean,
        credentialPassphrase: String? = null,
    ) {
        if (state.value.busy != null) return
        state.value = state.value.copy(busy = BusyKind.EXPORT)
        scope().launch {
            val result = runCatching {
                val source = container.backupService.exportBackup(includeSettings, credentialPassphrase)
                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(target, "wt")?.use { out ->
                        source.inputStream().use { it.copyTo(out) }
                    } ?: error("无法写入所选位置")
                }
                source.delete()
            }
            state.value = state.value.copy(
                busy = null,
                alert = if (result.isFailure) SettingsAlert.ExportFailed else state.value.alert,
            )
            result.onFailure { Log.backup.e("导出失败：${it.message}") }
        }
    }

    fun stageImport(context: Context, source: Uri) {
        if (state.value.busy != null) return
        scope().launch {
            val file = withContext(Dispatchers.IO) {
                runCatching {
                    val target = File(context.cacheDir, "jdiary_import_${System.currentTimeMillis()}.jdiary")
                    context.contentResolver.openInputStream(source)?.use { input ->
                        target.outputStream().use { input.copyTo(it) }
                    } ?: error("无法读取所选文件")
                    target
                }.getOrNull()
            }
            if (file == null) {
                state.value = state.value.copy(alert = SettingsAlert.ImportFailed())
                return@launch
            }
            val hasEncryptedCredentials = withContext(Dispatchers.IO) {
                runCatching { container.backupService.hasEncryptedMirrorCredentials(file) }.getOrDefault(false)
            }
            pendingImportPassphrase = null
            pendingImportMode = null
            state.value = state.value.copy(
                pendingImport = file,
                pendingImportHasEncryptedCredentials = hasEncryptedCredentials,
                importModePromptVisible = true,
                importCredentialPromptVisible = false,
            )
        }
    }

    fun cancelImportPrompt() {
        pendingImportPassphrase = null
        pendingImportMode = null
        state.value = state.value.copy(
            importModePromptVisible = false,
            importCredentialPromptVisible = false,
            pendingImportHasEncryptedCredentials = false,
            pendingImport = null,
        )
    }

    fun onImportModeChosen(mode: ImportMode) {
        if (!state.value.importModePromptVisible) return
        if (!state.value.pendingImportHasEncryptedCredentials) {
            runImport(mode)
            return
        }
        pendingImportMode = mode
        state.value = state.value.copy(
            importModePromptVisible = false,
            importCredentialPromptVisible = true,
        )
    }

    fun submitImportCredentialPassphrase(passphrase: String?) {
        val mode = pendingImportMode ?: return
        pendingImportPassphrase = passphrase?.takeIf { it.isNotBlank() }
        pendingImportMode = null
        state.value = state.value.copy(importCredentialPromptVisible = false)
        runImport(mode)
    }

    fun runImport(mode: ImportMode) {
        val file = state.value.pendingImport
        val credentialPassphrase = pendingImportPassphrase
        pendingImportPassphrase = null
        pendingImportMode = null
        state.value = state.value.copy(
            importModePromptVisible = false,
            importCredentialPromptVisible = false,
            pendingImportHasEncryptedCredentials = false,
            pendingImport = null,
        )
        if (file == null || state.value.busy != null) return
        val old = container.settings.load()
        state.value = state.value.copy(busy = BusyKind.IMPORT)
        scope().launch {
            val result = runCatching {
                container.backupService.importBackup(file, mode, credentialPassphrase)
            }
            file.delete()
            result.onSuccess { stats ->
                runCatching {
                    val protected = withContext(Dispatchers.IO) { container.editorDrafts.referencedImageSources() }
                    container.repository.cleanupOrphanImages(protected)
                }.onFailure { Log.db.w("恢复后清理孤儿图片失败：${it.message}") }
                val restored = stats.restoredSettings
                if (restored == null) {
                    container.reminderScheduler.rearm()
                    state.value = state.value.copy(
                        busy = null,
                        settings = container.settings.load(),
                        alert = SettingsAlert.ImportSucceeded(stats),
                    )
                    return@onSuccess
                }

                runCatching { container.appSettingsApplier.applyImported(old, restored) }
                    .onFailure { Log.app.e("导入后应用设置失败：${it.message}") }
                state.value = state.value.copy(settings = container.settings.load())

                state.value = state.value.copy(
                    busy = null,
                    settings = container.settings.load(),
                    alert = SettingsAlert.ImportSucceeded(stats),
                )
            }
            result.onFailure { error ->
                Log.backup.e("导入失败：${error.message}")
                state.value = state.value.copy(
                    busy = null,
                    alert = SettingsAlert.ImportFailed(error.message),
                )
            }
        }
    }

    fun consumeAlert() {
        state.value = state.value.copy(alert = null)
    }
}
