package com.cov.justdiary.ui.settings

import android.content.Context
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkInfo
import androidx.work.WorkManager
import com.cov.justdiary.R
import com.cov.justdiary.service.GitHubReleaseUpdater
import com.cov.justdiary.service.ReleaseDownloadWorker
import com.cov.justdiary.service.UpdateSource
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import java.io.File

internal sealed interface UpdaterUiState {
    data object Idle : UpdaterUiState
    data object Checking : UpdaterUiState
    data class Current(val source: UpdateSource) : UpdaterUiState
    data class Downloading(val percent: Int = 0, val source: UpdateSource? = null) : UpdaterUiState
    data class Available(val release: GitHubReleaseUpdater.Release) : UpdaterUiState
    data class Ready(val file: File, val release: GitHubReleaseUpdater.Release) : UpdaterUiState
    data class Failed(val message: String) : UpdaterUiState
}

/**
 * 设置页的更新状态机：检查更新、下载入队、WorkManager 观察与安装回调。
 *
 * 从 [SettingsScreen] 拆出：界面只保留 Compose 渲染和 ActivityResult launcher。
 */
internal class SettingsUpdateController(
    private val context: Context,
    private val scope: CoroutineScope,
) {
    private val updater = GitHubReleaseUpdater(context.applicationContext)

    var state by mutableStateOf<UpdaterUiState>(UpdaterUiState.Idle)
        private set

    private var terminalWorkId: String? = null

    suspend fun observeWork() {
        WorkManager.getInstance(context).getWorkInfosForUniqueWorkFlow(ReleaseDownloadWorker.UNIQUE_WORK).collect { infos ->
            val work = infos.firstOrNull() ?: return@collect
            val dismissedWorkId = context.getSharedPreferences("release_download", Context.MODE_PRIVATE)
                .getString("dismissed_work_id", null)
            if (work.id.toString() == dismissedWorkId && work.state.isFinished) return@collect
            when (work.state) {
                WorkInfo.State.ENQUEUED, WorkInfo.State.RUNNING, WorkInfo.State.BLOCKED -> {
                    val size = work.progress.getLong(ReleaseDownloadWorker.KEY_SIZE, 0L)
                    val downloaded = work.progress.getLong(ReleaseDownloadWorker.KEY_DOWNLOADED, 0L)
                    val percent = if (size > 0) (downloaded * 100 / size).toInt().coerceIn(0, 100) else 0
                    val progressSource = work.progress.getString(ReleaseDownloadWorker.KEY_SOURCE)?.let { name ->
                        UpdateSource.entries.firstOrNull { it.name == name }
                    }
                    val previousSource = (state as? UpdaterUiState.Downloading)?.source
                    state = UpdaterUiState.Downloading(percent, progressSource ?: previousSource)
                }
                WorkInfo.State.SUCCEEDED -> {
                    terminalWorkId = work.id.toString()
                    val path = work.outputData.getString(ReleaseDownloadWorker.KEY_FILE) ?: return@collect
                    val release = runCatching { ReleaseDownloadWorker.releaseFrom(work.outputData) }
                        .getOrNull() ?: return@collect
                    state = UpdaterUiState.Ready(File(path), release)
                }
                WorkInfo.State.FAILED -> {
                    terminalWorkId = work.id.toString()
                    state = UpdaterUiState.Failed(
                        work.outputData.getString(ReleaseDownloadWorker.KEY_ERROR) ?: context.getString(R.string.update_error_verification),
                    )
                }
                WorkInfo.State.CANCELLED -> if (state is UpdaterUiState.Downloading) state = UpdaterUiState.Idle
            }
        }
    }

    fun checkForUpdate() {
        state = UpdaterUiState.Checking
        scope.launch {
            state = runCatching { updater.check() }
                .fold(
                    onSuccess = { result ->
                        when (result) {
                            is GitHubReleaseUpdater.CheckResult.UpToDate -> UpdaterUiState.Current(result.source)
                            is GitHubReleaseUpdater.CheckResult.Available -> UpdaterUiState.Available(result.release)
                        }
                    },
                    onFailure = { UpdaterUiState.Failed(it.message ?: context.getString(R.string.update_error_check)) },
                )
        }
    }

    fun download(release: GitHubReleaseUpdater.Release) {
        state = UpdaterUiState.Downloading(source = release.source)
        val request = OneTimeWorkRequestBuilder<ReleaseDownloadWorker>()
            .setInputData(ReleaseDownloadWorker.input(release))
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork(
            ReleaseDownloadWorker.UNIQUE_WORK, ExistingWorkPolicy.KEEP, request,
        )
    }

    fun dismissAvailableUpdate() {
        state = UpdaterUiState.Idle
    }

    fun dismissDownloadResult() {
        terminalWorkId?.let {
            context.getSharedPreferences("release_download", Context.MODE_PRIVATE)
                .edit().putString("dismissed_work_id", it).apply()
        }
        terminalWorkId = null
        state = UpdaterUiState.Idle
    }

    fun installerUri(file: File): Uri = updater.installerUri(file)

    fun onInstallerLaunchFailed(message: String?) {
        state = UpdaterUiState.Failed(message ?: context.getString(R.string.update_error_installer))
    }

    fun onInstallPermissionRequired() {
        state = UpdaterUiState.Failed(context.getString(R.string.update_install_permission_required))
    }
}
