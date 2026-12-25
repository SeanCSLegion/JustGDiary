package com.cov.justdiary.ui.settings

import com.cov.justdiary.app.AppContainer
import com.cov.justdiary.service.Log
import com.cov.justdiary.service.StorageUsage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal class SettingsStatusProbe(
    private val container: AppContainer,
    private val state: MutableStateFlow<SettingsUiState>,
    private val scope: () -> CoroutineScope,
) {
    /** 用户是否已经拒绝过一次定位权限（用于区分"未申请"与"永久拒绝"）。 */
    private var locationDeniedOnce: Boolean = container.settings.locationPermissionDenied

    suspend fun refreshStatus() {
        val locationService = container.locationService
        val permission = when {
            !locationService.isAuthorized() ->
                if (locationDeniedOnce) LocationPermissionState.DENIED else LocationPermissionState.NONE

            !locationService.isLocationEnabled() -> LocationPermissionState.SERVICES_OFF
            locationService.isPrecise() -> LocationPermissionState.EXACT
            else -> LocationPermissionState.FUZZY
        }
        if (locationService.isAuthorized()) {
            locationDeniedOnce = false
            container.settings.locationPermissionDenied = false
        }
        val granted = container.reminderScheduler.canPostNotifications()
        val storage = runCatching {
            withContext(Dispatchers.IO) {
                StorageUsage.measure(container.appContext, container.repository.imagesDir)
            }
        }.getOrDefault(StorageUsage())
        state.value = state.value.copy(
            locationPermission = permission,
            notificationsGranted = granted,
            storage = storage,
        )
    }

    fun onLocationPermissionResult(granted: Boolean) {
        locationDeniedOnce = !granted
        container.settings.locationPermissionDenied = !granted
        scope().launch {
            // 界面会在下一次 onResume 时用实时 rationale 再刷新一次；这里先按"还能再问"处理。
            refreshStatus()
            if (!granted) Log.location.w("用户未授予定位权限")
        }
    }

    fun onNotificationPermissionResult(granted: Boolean) {
        scope().launch {
            refreshStatus()
            if (granted) {
                container.reminderScheduler.rearm()
            }
        }
    }
}
