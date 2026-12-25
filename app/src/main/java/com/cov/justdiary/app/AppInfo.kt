package com.cov.justdiary.app

import android.content.Context

internal class AppInfo(private val context: Context) {
    fun appVersion(): String = runCatching {
        context.packageManager.getPackageInfo(context.packageName, 0).versionName.orEmpty()
    }.getOrDefault("")
}
