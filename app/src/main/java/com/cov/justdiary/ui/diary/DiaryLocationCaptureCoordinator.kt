package com.cov.justdiary.ui.diary

import com.cov.justdiary.app.AppContainer
import com.cov.justdiary.service.LocationCaptureResult
import com.cov.justdiary.service.LocationCardRules
import com.cov.justdiary.service.LocationFix
import kotlinx.coroutines.withTimeoutOrNull

/**
 * 地点捕获：取点、反地理编码并构造地点卡。
 *
 * 从 [DiaryPageViewModel] 拆出；权限与系统定位开关仍由宿主编排，
 * 这里只负责 14 秒外包络与 [LocationCaptureResult] 的生成。
 */
internal class DiaryLocationCaptureCoordinator(
    private val container: AppContainer,
) {
    suspend fun captureLocationCard(): LocationCaptureResult =
        withTimeoutOrNull(DiaryPageViewModel.CAPTURE_TOTAL_TIMEOUT_MS) {
            if (!container.locationService.isAuthorized()) {
                return@withTimeoutOrNull LocationCaptureResult.PermissionDenied
            }
            if (!container.locationService.isLocationEnabled()) {
                return@withTimeoutOrNull LocationCaptureResult.ServicesOff
            }
            val settings = container.settings.load()
            val fix = container.locationService.currentLocation()
                ?: return@withTimeoutOrNull LocationCaptureResult.Failed
            val placemark = container.locationService.reverseGeocode(
                LocationFix(fix.latitude, fix.longitude),
                settings.appLanguage,
            ) ?: return@withTimeoutOrNull LocationCaptureResult.Failed
            val card = LocationCardRules.build(
                fix = fix,
                placemark = placemark,
                precise = container.locationService.isPrecise(),
                preferred = settings.defaultLocPrecision,
            ) ?: return@withTimeoutOrNull LocationCaptureResult.Failed
            LocationCaptureResult.Success(card)
        } ?: LocationCaptureResult.Failed
}
