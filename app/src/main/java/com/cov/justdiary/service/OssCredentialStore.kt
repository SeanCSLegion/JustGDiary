package com.cov.justdiary.service

import android.content.Context

/**
 * Keeps the update-mirror AccessKey pair in app-private preferences.
 *
 * It is never written into AppSettings or the APK: the repository's GitHub release APK
 * is public. A user can optionally include it in a `.jdiary` backup as a passphrase-
 * encrypted blob (see [BackupService] / [MirrorCredentialBackup]); it is not plaintext
 * in the backup. Users create a dedicated read-only RAM user for this store.
 */
internal class OssCredentialStore(context: Context) {
    private val preferences = context.applicationContext
        .getSharedPreferences(FILE_NAME, Context.MODE_PRIVATE)

    fun load(): OssCredentials? {
        val id = preferences.getString(KEY_ID, null)?.trim().orEmpty()
        val secret = preferences.getString(KEY_SECRET, null)?.trim().orEmpty()
        return if (id.isNotEmpty() && secret.isNotEmpty()) OssCredentials(id, secret) else null
    }

    fun save(accessKeyId: String, accessKeySecret: String) {
        val id = accessKeyId.trim()
        val secret = accessKeySecret.trim()
        require(id.isNotEmpty() && secret.isNotEmpty()) { "OSS credentials are incomplete" }
        preferences.edit()
            .putString(KEY_ID, id)
            .putString(KEY_SECRET, secret)
            .apply()
    }

    fun clear() {
        preferences.edit().remove(KEY_ID).remove(KEY_SECRET).apply()
    }

    private companion object {
        const val FILE_NAME = "update_mirror_auth"
        const val KEY_ID = "access_key_id"
        const val KEY_SECRET = "access_key_secret"
    }
}
