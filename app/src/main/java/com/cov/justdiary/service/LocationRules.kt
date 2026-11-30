package com.cov.justdiary.service

import com.cov.justdiary.model.LocPrecision
import com.cov.justdiary.model.LocQuality
import com.cov.justdiary.model.LocRegion

/**
 * 位置的记录规则。移植自 `docs/location-recording.md` 与
 * iOS `ViewModels/DiaryViewModel.swift` 的位置相关分支。
 *
 * ## 为什么单独成一层
 *
 * 这些规则是**数据正确性**规则，不是 UI 细节（方案 §8.1）：
 *
 * 1. 位置是"写这条日记时人在哪"，属于当时的事实。事后重新获取会把它悄悄改成"现在在哪"，
 *    而日记的时间戳还是过去 —— 足迹页的三级聚合也会跟着漂移；
 * 2. 因此只有**新建片段**时获取一次并落库，之后只允许调整**显示精度**
 *    （精度只改 `loc_text` / `loc_precision`，不动经纬度与地区列）。
 *
 * 全部是纯函数，因此可以在 JVM 上把 5 条规则逐条断言。
 */
object LocationRules {

    /**
     * 一个片段已记录的位置快照（含"记录时的档位与原文"，用于回到记录档位时原样恢复）。
     */
    data class LocationSnapshot(
        val latitude: Double,
        val longitude: Double,
        val locText: String,
        val locPrecision: String,
        val region: LocRegion,
        /**
         * 兼容字段：现在等于 [recordedPrecision]。
         *
         * 新代码请用 [recordedPrecision] / [availableLevels]；保留它只是为了不破坏
         * 已存在的快照构造点与测试。
         */
        val maxPrecision: String,
        /**
         * 反向地理编码的原始结果；**只有"刚刚取到的"位置才有**。
         *
         * 它让新片段能在菜单里选到 `exact` / `street` 并真的拼出对应文案
         * （`textForPrecision`）；已有片段从库里重建，没有它，只能靠地区列，
         * 于是也**只有它**能区分"新取到的位置"与"从库里读出来的位置"。
         */
        val placemark: PlacemarkText? = null,
        /** 记录时的档位；`exact`/`street` 的完整文本只存在于 [locText] 里。 */
        val recordedPrecision: String = locPrecision,
        /** 记录时的原文；回到记录档位时原样恢复，避免一次来回丢掉地点名。 */
        val recordedText: String = locText,
    ) {
        /** 是否真的有位置（坐标与地址都算：地址为空视为没有位置）。 */
        val hasLocation: Boolean get() = locText.isNotEmpty() || region.hasAnyRegion()
    }

    /** 编辑器里位置行的状态。 */
    sealed interface EditorLocationState {
        /** 自动定位关闭：位置行整体不显示。 */
        data object Hidden : EditorLocationState

        /** 新建片段：正在获取（胶囊显示"位置获取中…"）。 */
        data object Locating : EditorLocationState

        /** 新建片段获取失败：胶囊变成"重新获取位置"。 */
        data object LocateFailed : EditorLocationState

        /** 编辑一个没有位置的片段：只读的"未记录地点"，**不提供任何获取入口**。 */
        data object NotRecorded : EditorLocationState

        /** 已有位置：显示该片段记录的位置，只允许调整精度。 */
        data class Recorded(val snapshot: LocationSnapshot) : EditorLocationState
    }

    /**
     * 打开编辑器时是否要获取位置。
     *
     * **只有新建片段**会获取一次；编辑已有片段永不重新获取（`DiaryViewModel.swift:390` 的
     * `guard editingIndex == nil`）。
     */
    fun shouldLocateOnOpen(isNewBlock: Boolean, autoLoc: Boolean, existingLocation: Boolean): Boolean =
        isNewBlock && autoLoc && !existingLocation

    /** 打开编辑器时的初始状态。 */
    fun initialState(
        isNewBlock: Boolean,
        autoLoc: Boolean,
        snapshot: LocationSnapshot?,
    ): EditorLocationState = when {
        snapshot != null && snapshot.hasLocation -> EditorLocationState.Recorded(snapshot)
        isNewBlock && autoLoc -> EditorLocationState.Locating
        // 编辑态（无论新建失败还是编辑无位置的片段）：只读，不给获取入口
        isNewBlock -> EditorLocationState.LocateFailed
        else -> EditorLocationState.NotRecorded
    }

    /**
     * 是否仍提供"重新获取位置"入口。
     *
     * 只有**新建片段**可以重试；编辑已有片段（含今天新写的）一律不提供。
     */
    fun canRefetchLocation(isNewBlock: Boolean, state: EditorLocationState): Boolean =
        isNewBlock && state !is EditorLocationState.Recorded

    /**
     * 保存时是否需要二次确认。
     *
     * 触发条件：新建片段 + 自动定位开启 + 还没有位置。确认后按无位置保存，
     * 此后该片段**不再支持添加位置**。
     */
    fun needsSaveConfirmation(isNewBlock: Boolean, autoLoc: Boolean, hasLocation: Boolean): Boolean =
        isNewBlock && autoLoc && !hasLocation

    /**
     * 保存之后还能不能再补位置。答案永远是"不能" —— 这是规则 1 的直接后果。
     * 保留成函数是为了让调用点读起来有意图，而不是散落的 `false`。
     */
    fun canAddLocationAfterSave(): Boolean = false

    // ------------------------------------------------------------------ 缓存点的可用性

    /**
     * "新鲜"缓存点的年龄上限：2 分钟。
     *
     * iOS 的 `CLLocationUpdate.liveUpdates()` 首帧给的就是系统缓存点，这是它"总是立刻有
     * 位置"的原因。取点频率很低（写日记时才取一次），2 分钟内的点足以代表"此刻在哪"。
     */
    const val FRESH_FIX_MAX_AGE_MS: Long = 2 * 60 * 1000

    /**
     * 兜底缓存点的年龄上限：30 分钟。
     *
     * 实时定位拿不到时（室内没有卫星信号）宁可用半小时内的点，也不要让整条日记没有位置；
     * 但**绝不用更旧的点** —— 那已经不是"我写这条日记时在哪"，而是另一个地方了
     * （真机上见过系统里存着好几天前、甚至另一个城市的缓存点）。
     */
    const val STALE_FIX_MAX_AGE_MS: Long = 30 * 60 * 1000

    /** 缓存点年龄（毫秒）。`elapsedRealtimeNanos` 是开机后的单调时钟，正好用来算年龄。 */
    fun ageMillisOf(elapsedRealtimeNanos: Long, nowNanos: Long): Long =
        ((nowNanos - elapsedRealtimeNanos) / 1_000_000L).coerceAtLeast(0L)

    /** 这个年龄的缓存点能不能直接当作"当前位置"。 */
    fun isFreshFix(ageMillis: Long): Boolean = ageMillis in 0..FRESH_FIX_MAX_AGE_MS

    /** 实时定位失败时，这个年龄的缓存点还能不能兜底。 */
    fun isUsableStaleFix(ageMillis: Long): Boolean = ageMillis in 0..STALE_FIX_MAX_AGE_MS

    /**
     * 回到前台时要不要补一次定位。
     *
     * 判据全部来自编辑器当下的状态：**正在新建片段**、`auto_loc` 开着、**还没有位置**、
     * 而且此刻没有正在跑的请求。任一不满足都不补 —— 尤其是"已经有位置"这条：
     * 补一次会把用户刚看到的地点悄悄换掉。
     */
    fun shouldRetryOnForeground(
        isRead: Boolean,
        isEditingExistingBlock: Boolean,
        autoLoc: Boolean,
        hasLocation: Boolean,
        locating: Boolean,
    ): Boolean = !isRead && !isEditingExistingBlock && autoLoc && !hasLocation && !locating

    /**
     * 坐标拿到了但反地理编码为空：**按没有位置处理**。
     *
     * 否则会存下一条"有坐标、没有地名、且再也补不上"的记录。
     */
    fun acceptsGeocodeResult(locText: String, region: LocRegion): Boolean =
        locText.isNotEmpty() || region.hasAnyRegion()

    /**
     * 编辑态可选的位置精度档。
     *
     * - **记录档为 exact**：始终提供精确位置（不能因为 Geocoder 没给街道/地点名就消失）；
     * - **记录档更粗**：只提供它实际能表达的级别；
     * - 具体由 [availableLevels] 按记录档 + 地区列 + 地点名计算。
     */
    fun precisionOptions(snapshot: LocationSnapshot): List<String> =
        availableLevels(snapshot.recordedPrecision, snapshot.region, snapshot.placemark)

    /**
     * 给定记录档、地区列与地点名，实际能显示的档位。
     *
     * - 记录档是 exact：**必须**有精确位置（不能因为 Geocoder 没给街道/地点名就消失）；
     * - 街道只在有真实 `thoroughfare` 时出现，避免拼出区县文案；
     * - 区县/城市/省份按地区列是否存在给。
     */
    fun availableLevels(
        recorded: String,
        region: LocRegion,
        placemark: PlacemarkText?,
    ): List<String> {
        val levels = mutableSetOf<String>()
        if (recorded == LocPrecision.exact) {
            levels += LocPrecision.exact
            if (placemark?.thoroughfare?.isNotEmpty() == true) levels += LocPrecision.street
        } else if (recorded == LocPrecision.street) {
            levels += LocPrecision.street
        }
        if (region.region3.isNotEmpty()) levels += LocPrecision.district
        if (region.region2.isNotEmpty()) levels += LocPrecision.city
        levels += LocPrecision.province
        // 显示不能比记录档更细：粗定位/旧记录不能因为 region3 存在就凭空给区县。
        return LocPrecision.all.filter {
            it in levels && LocPrecision.rank(it) >= LocPrecision.rank(recorded)
        }
    }

    /**
     * 给定精度档下位置胶囊应显示的文本。
     *
     * 回到**记录时的档位**时原样恢复原文（`recordedText`）；其余档位优先用
     * 反地理编码结果重新拼（新片段有完整 placemark；已有片段由 `place_name` /
     * `thoroughfare` + 地区列重建），缺字段时才退回地区列。
     */
    fun textForPrecision(snapshot: LocationSnapshot, precision: String): String = when {
        precision == snapshot.recordedPrecision && snapshot.recordedText.isNotEmpty() -> snapshot.recordedText
        snapshot.placemark != null -> LocationResolver.textFromPlacemark(snapshot.placemark, precision)
        else -> LocationResolver.textFromRegion(snapshot.region, precision)
    }

    /**
     * 由一次反地理编码结果构造快照（纯函数，便于 JVM 测试）。
     *
     * 核心规则：
     * - **记录精度**只由权限决定：精确授权 → `exact`，模糊授权 → `city`；
     *   它不受上一次显示选择、`accuracy`、菜单上限影响；
     * - **显示精度** = `coarser(默认显示, 记录精度)`，只能更粗、不能凭空更细；
     * - 记录原文与显示原文分别拼装，显示档位之后改变不会覆盖记录原文。
     */
    fun buildSnapshot(
        latitude: Double,
        longitude: Double,
        placemark: PlacemarkText?,
        region: LocRegion,
        precise: Boolean,
        preferredDisplay: String,
    ): LocationSnapshot? {
        val recordedPrecision = if (precise) LocPrecision.exact else LocPrecision.city
        val recordedText = textFor(placemark, region, recordedPrecision)
        // 默认显示档先夹到"不细于记录档"，再退到实际存在的最细一级：
        // 例如默认「区县」但 Geocoder 没有区县 → 显示城市，而不是显示一个空区县档。
        val cap = if (preferredDisplay in LocPrecision.all) {
            LocPrecision.coarser(preferredDisplay, recordedPrecision)
        } else {
            recordedPrecision
        }
        val available = availableLevels(recordedPrecision, region, placemark)
        val displayPrecision = available.firstOrNull { LocPrecision.rank(it) >= LocPrecision.rank(cap) }
            ?: available.lastOrNull()
            ?: recordedPrecision
        val displayText = if (displayPrecision == recordedPrecision) {
            recordedText
        } else {
            textFor(placemark, region, displayPrecision)
        }
        if (!acceptsGeocodeResult(displayText, region)) return null
        return LocationSnapshot(
            latitude = latitude,
            longitude = longitude,
            locText = displayText,
            locPrecision = displayPrecision,
            region = region,
            maxPrecision = recordedPrecision,
            placemark = placemark,
            recordedPrecision = recordedPrecision,
            recordedText = recordedText,
        )
    }

    /** 拼某一档文案：优先用反地理编码结果，缺字段时退回地区列。 */
    private fun textFor(placemark: PlacemarkText?, region: LocRegion, precision: String): String =
        LocationResolver.textFromPlacemark(placemark, precision)
            .ifEmpty { LocationResolver.textFromRegion(region, precision) }

    /**
     * 新建片段时的位置质量档：精确授权 → `precise`，否则 `coarse`。
     *
     * 质量档仍按权限记录（精确授权 → precise，模糊授权 → coarse），
     * 但**记录精度**不再由 accuracy 分档；精确授权一律保存 exact 的完整事实。
     */
    fun defaultQualityForNewLocation(precise: Boolean): String =
        if (precise) LocQuality.precise else LocQuality.coarse

    /** 地区列是否表达了任何地点信息。 */
    private fun LocRegion.hasAnyRegion(): Boolean =
        country.isNotEmpty() || region1.isNotEmpty() || region2.isNotEmpty() || region3.isNotEmpty()

    /**
     * 反地理编码 → 地区列（记录新位置与历史修复**共用**这一份）。
     *
     * Android 的 `subAdminArea` 既可能是市也可能是区县/郡，不能照搬 iOS 的
     * `subAdministrativeArea ?? locality`：`region2` 优先 `locality`（市），
     * `region3` 才从 `subLocality` / 与市不同的 `subAdminArea` 里取区县。
     */
    fun regionFromLivePlacemark(placemark: PlacemarkText?, locQuality: String): LocRegion {
        val admin = placemark?.administrativeArea.orEmpty()
        val locality = placemark?.locality.orEmpty()
        val subAdmin = placemark?.subAdministrativeArea.orEmpty()
        val subLocality = placemark?.subLocality.orEmpty()

        // Android Address 的字段与 iOS CLPlacemark 不是一一对应：
        // - subAdminArea 既可能是市（深圳市），也可能是区县/郡（南山区 / Santa Clara County）；
        // - 中国很多 Geocoder 不填 subLocality，把区县放在 subAdminArea；
        // - 直辖市 adminArea == locality。
        //
        // 因此 region2 必须优先 locality（城市），region3 才从 subLocality / subAdminArea 里找区县。
        val region1 = admin
        val region2 = locality.ifEmpty { subAdmin }
        val region3 = when {
            subLocality.isNotEmpty() && subLocality != region2 -> subLocality
            subAdmin.isNotEmpty() && subAdmin != region2 && subAdmin != region1 -> subAdmin
            else -> ""
        }
        return LocRegion(
            country = placemark?.country.orEmpty(),
            countryCode = placemark?.isoCountryCode.orEmpty(),
            region1 = region1,
            region2 = region2,
            region3 = region3,
            locQuality = locQuality,
        )
    }
}
