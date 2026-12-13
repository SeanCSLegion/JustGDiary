package com.cov.justdiary.service

/**
 * 反地理编码结果的文本侧视图（只保留拼地址用到的字段）。
 *
 * 与平台解耦：Android 侧由 `Geocoder` 的 `Address` 映射过来，测试里直接构造。
 */
data class PlacemarkText(
    val name: String = "",
    val thoroughfare: String = "",
    val subLocality: String = "",
    val locality: String = "",
    val subAdministrativeArea: String = "",
    val administrativeArea: String = "",
    val country: String = "",
    val isoCountryCode: String = "",
)
