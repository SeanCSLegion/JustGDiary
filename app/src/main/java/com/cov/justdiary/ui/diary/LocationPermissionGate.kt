package com.cov.justdiary.ui.diary

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.app.ActivityCompat
import com.cov.justdiary.app.AppContainer
import com.cov.justdiary.service.LocationCaptureResult
import kotlinx.coroutines.CancellableContinuation
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

internal class LocationPermissionGate(
    val checkLocationAccess: suspend () -> LocationCaptureResult?,
    val openAppSettings: () -> Unit,
    val openLocationSettings: () -> Unit,
)

/**
 * 插入地点时的权限申请：Android 必须从 Activity 的结果通道发起，因此放在宿主。
 * 编辑器调用 suspend 的 captureLocation 时，如果未授权就在这里挂起，等用户选择后继续。
 */
@Composable
internal fun rememberLocationPermissionGate(container: AppContainer): LocationPermissionGate {
    val context = LocalContext.current
    val locationPermissions = remember(container) { container.locationService.requiredPermissions() }
    var permissionContinuation by remember { mutableStateOf<CancellableContinuation<Boolean>?>(null) }
    var permissionDeniedPermanently by remember { mutableStateOf(false) }
    val activity = remember(context) { context.findActivity() }
    val locationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) { result ->
        val granted = result.values.any { it }
        permissionDeniedPermanently = !granted && activity != null &&
            !ActivityCompat.shouldShowRequestPermissionRationale(activity, Manifest.permission.ACCESS_FINE_LOCATION) &&
            !ActivityCompat.shouldShowRequestPermissionRationale(activity, Manifest.permission.ACCESS_COARSE_LOCATION)
        val continuation = permissionContinuation
        permissionContinuation = null
        if (continuation?.isActive == true) continuation.resume(granted)
    }
    suspend fun ensureLocationPermission(): Boolean {
        if (container.locationService.isAuthorized()) return true
        return suspendCancellableCoroutine { continuation ->
            permissionContinuation = continuation
            continuation.invokeOnCancellation {
                if (permissionContinuation === continuation) permissionContinuation = null
            }
            locationPermissionLauncher.launch(locationPermissions)
        }
    }
    // 权限检查通过（且定位服务已开）才让编辑器放临时「定位中」卡。
    val checkLocationAccess: suspend () -> LocationCaptureResult? = {
        if (!ensureLocationPermission()) {
            if (permissionDeniedPermanently) {
                LocationCaptureResult.PermissionPermanentlyDenied
            } else {
                LocationCaptureResult.PermissionDenied
            }
        } else if (!container.locationService.isLocationEnabled()) {
            LocationCaptureResult.ServicesOff
        } else {
            null
        }
    }
    val openAppSettings: () -> Unit = {
        context.startActivity(
            Intent(
                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.fromParts("package", context.packageName, null),
            ),
        )
    }
    val openLocationSettings: () -> Unit = {
        context.startActivity(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS))
    }
    return LocationPermissionGate(
        checkLocationAccess = checkLocationAccess,
        openAppSettings = openAppSettings,
        openLocationSettings = openLocationSettings,
    )
}

/** 从 Context 链里找 Activity（权限 rationale 需要它）。 */
private fun Context.findActivity(): Activity? {
    var current: Context? = this
    while (current is ContextWrapper) {
        if (current is Activity) return current
        current = current.baseContext
    }
    return current as? Activity
}
