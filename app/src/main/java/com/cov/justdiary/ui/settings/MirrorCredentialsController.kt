package com.cov.justdiary.ui.settings

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.cov.justdiary.service.OssCredentialStore
import com.cov.justdiary.service.OssCredentials

/**
 * 设置页镜像凭证状态与读写入口。
 *
 * 从 [SettingsScreen] 拆出：界面保留镜像设置对话框，只通过这里读取凭证与
 * [mirrorAuthConfigured] 状态。
 */
internal class MirrorCredentialsController(context: Context) {
    private val store = OssCredentialStore(context.applicationContext)

    var mirrorAuthConfigured by mutableStateOf(store.load() != null)
        private set

    fun load(): OssCredentials? = store.load()

    fun save(accessKeyId: String, accessKeySecret: String) {
        store.save(accessKeyId, accessKeySecret)
        mirrorAuthConfigured = true
    }

    fun clear() {
        store.clear()
        mirrorAuthConfigured = false
    }

    fun refresh() {
        mirrorAuthConfigured = store.load() != null
    }
}
