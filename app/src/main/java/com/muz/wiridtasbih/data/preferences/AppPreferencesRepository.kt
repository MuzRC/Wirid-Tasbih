package com.muz.wiridtasbih.data.preferences

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Repositori storan offline ringan berasaskan SharedPreferences (MODE_PRIVATE).
 * Menyimpan tema, palet warna, tetapan bacaan wirid, rekod tasbih, dan cache lokasi GPS terakhir.
 * Tiada data rahsia atau kunci API disimpan di sini.
 */
class AppPreferencesRepository(context: Context) {

    private val prefs: SharedPreferences = context.applicationContext.getSharedPreferences(
        PREFS_NAME,
        Context.MODE_PRIVATE
    )

    private val _state = MutableStateFlow(loadInitialState())
    val state: StateFlow<AppSettingsState> = _state.asStateFlow()

    private fun todayKey(): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    private fun loadInitialState(): AppSettingsState {
        val today = todayKey()
        val savedDate = prefs.getString(KEY_TASBIH_DAILY_DATE, "").orEmpty()
        val dailyTotal = if (savedDate == today) {
            prefs.getInt(KEY_TASBIH_DAILY_TOTAL, 0).coerceAtLeast(0)
        } else {
            0
        }

        val cachedLocation = if (prefs.getBoolean(KEY_LOC_HAS_CACHE, false)) {
            val lat = Double.fromBits(prefs.getLong(KEY_LOC_LAT_BITS, 0L))
            val lon = Double.fromBits(prefs.getLong(KEY_LOC_LON_BITS, 0L))
            val alt = Double.fromBits(prefs.getLong(KEY_LOC_ALT_BITS, 0L))
            if (isValidCoordinate(lat, lon)) {
                CachedLocation(
                    latitude = lat,
                    longitude = lon,
                    altitude = alt,
                    accuracyMeters = prefs.getFloat(KEY_LOC_ACCURACY, 0f).coerceAtLeast(0f),
                    updatedAtMillis = prefs.getLong(KEY_LOC_UPDATED_AT, 0L).coerceAtLeast(0L),
                    label = prefs.getString(KEY_LOC_LABEL, "").orEmpty()
                )
            } else {
                null
            }
        } else {
            null
        }

        return AppSettingsState(
            themeMode = ThemeMode.fromId(prefs.getString(KEY_THEME_MODE, null)),
            accentPalette = AccentPalette.fromId(prefs.getString(KEY_ACCENT_PALETTE, null)),
            arabicFontSizeSp = prefs.getFloat(KEY_ARABIC_SIZE_SP, 26f).coerceIn(MIN_ARABIC_SP, MAX_ARABIC_SP),
            rumiFontSizeSp = prefs.getFloat(KEY_RUMI_SIZE_SP, 15f).coerceIn(MIN_RUMI_SP, MAX_RUMI_SP),
            translationFontSizeSp = prefs.getFloat(KEY_TRANSLATION_SIZE_SP, 14f).coerceIn(MIN_TRANS_SP, MAX_TRANS_SP),
            showArabic = prefs.getBoolean(KEY_SHOW_ARABIC, true),
            showRumi = prefs.getBoolean(KEY_SHOW_RUMI, true),
            showTranslation = prefs.getBoolean(KEY_SHOW_TRANSLATION, true),
            wiridFilterMode = WiridFilterMode.fromId(prefs.getString(KEY_WIRID_FILTER, null)),
            hapticEnabled = prefs.getBoolean(KEY_HAPTIC_ENABLED, true),
            soundClickEnabled = prefs.getBoolean(KEY_SOUND_CLICK_ENABLED, false),
            keepScreenOnTasbih = prefs.getBoolean(KEY_KEEP_SCREEN_ON_TASBIH, true),
            tasbihCount = prefs.getInt(KEY_TASBIH_COUNT, 0).coerceAtLeast(0),
            tasbihTarget = prefs.getInt(KEY_TASBIH_TARGET, 33).coerceIn(0, 10000),
            tasbihDailyTotal = dailyTotal,
            tasbihDailyDateKey = today,
            tasbihActiveZikirId = prefs.getString(KEY_TASBIH_ACTIVE_ZIKIR, "subhanallah")
                ?.takeIf { it.isNotBlank() } ?: "subhanallah",
            customZikirList = decodeCustomZikir(prefs.getString(KEY_CUSTOM_ZIKIR_JSON, null)),
            onboardingCompleted = prefs.getBoolean(KEY_ONBOARDING_COMPLETED, false),
            cachedLocation = cachedLocation
        )
    }

    fun setThemeMode(mode: ThemeMode) {
        prefs.edit().putString(KEY_THEME_MODE, mode.id).apply()
        _state.update { it.copy(themeMode = mode) }
    }

    fun setAccentPalette(palette: AccentPalette) {
        prefs.edit().putString(KEY_ACCENT_PALETTE, palette.id).apply()
        _state.update { it.copy(accentPalette = palette) }
    }

    fun setArabicFontSize(sizeSp: Float) {
        val clamped = sizeSp.coerceIn(MIN_ARABIC_SP, MAX_ARABIC_SP)
        prefs.edit().putFloat(KEY_ARABIC_SIZE_SP, clamped).apply()
        _state.update { it.copy(arabicFontSizeSp = clamped) }
    }

    fun setRumiFontSize(sizeSp: Float) {
        val clamped = sizeSp.coerceIn(MIN_RUMI_SP, MAX_RUMI_SP)
        prefs.edit().putFloat(KEY_RUMI_SIZE_SP, clamped).apply()
        _state.update { it.copy(rumiFontSizeSp = clamped) }
    }

    fun setTranslationFontSize(sizeSp: Float) {
        val clamped = sizeSp.coerceIn(MIN_TRANS_SP, MAX_TRANS_SP)
        prefs.edit().putFloat(KEY_TRANSLATION_SIZE_SP, clamped).apply()
        _state.update { it.copy(translationFontSizeSp = clamped) }
    }

    fun applyTextSizePreset(preset: TextSizePreset) {
        prefs.edit()
            .putFloat(KEY_ARABIC_SIZE_SP, preset.arabicSp)
            .putFloat(KEY_RUMI_SIZE_SP, preset.rumiSp)
            .putFloat(KEY_TRANSLATION_SIZE_SP, preset.translationSp)
            .apply()
        _state.update {
            it.copy(
                arabicFontSizeSp = preset.arabicSp,
                rumiFontSizeSp = preset.rumiSp,
                translationFontSizeSp = preset.translationSp
            )
        }
    }

    fun setShowArabic(show: Boolean) {
        prefs.edit().putBoolean(KEY_SHOW_ARABIC, show).apply()
        _state.update { it.copy(showArabic = show) }
    }

    fun setShowRumi(show: Boolean) {
        prefs.edit().putBoolean(KEY_SHOW_RUMI, show).apply()
        _state.update { it.copy(showRumi = show) }
    }

    fun setShowTranslation(show: Boolean) {
        prefs.edit().putBoolean(KEY_SHOW_TRANSLATION, show).apply()
        _state.update { it.copy(showTranslation = show) }
    }

    fun setWiridFilterMode(mode: WiridFilterMode) {
        prefs.edit().putString(KEY_WIRID_FILTER, mode.id).apply()
        _state.update { it.copy(wiridFilterMode = mode) }
    }

    fun setHapticEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_HAPTIC_ENABLED, enabled).apply()
        _state.update { it.copy(hapticEnabled = enabled) }
    }

    fun setSoundClickEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_SOUND_CLICK_ENABLED, enabled).apply()
        _state.update { it.copy(soundClickEnabled = enabled) }
    }

    fun setKeepScreenOnTasbih(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_KEEP_SCREEN_ON_TASBIH, enabled).apply()
        _state.update { it.copy(keepScreenOnTasbih = enabled) }
    }

    fun incrementTasbih(): Int {
        val today = todayKey()
        var newCount = 0
        _state.update { current ->
            val baseDaily = if (current.tasbihDailyDateKey == today) current.tasbihDailyTotal else 0
            val nextCount = (current.tasbihCount + 1).coerceAtLeast(0)
            val nextDaily = (baseDaily + 1).coerceAtLeast(0)
            newCount = nextCount
            prefs.edit()
                .putInt(KEY_TASBIH_COUNT, nextCount)
                .putInt(KEY_TASBIH_DAILY_TOTAL, nextDaily)
                .putString(KEY_TASBIH_DAILY_DATE, today)
                .apply()
            current.copy(
                tasbihCount = nextCount,
                tasbihDailyTotal = nextDaily,
                tasbihDailyDateKey = today
            )
        }
        return newCount
    }

    fun resetTasbihCount() {
        prefs.edit().putInt(KEY_TASBIH_COUNT, 0).apply()
        _state.update { it.copy(tasbihCount = 0) }
    }

    fun setTasbihTarget(target: Int) {
        val safeTarget = target.coerceIn(0, 10000)
        prefs.edit().putInt(KEY_TASBIH_TARGET, safeTarget).apply()
        _state.update { it.copy(tasbihTarget = safeTarget) }
    }

    fun selectTasbihZikir(zikirId: String, target: Int? = null, resetCount: Boolean = true) {
        val safeId = zikirId.takeIf { it.isNotBlank() } ?: "subhanallah"
        _state.update { current ->
            val nextTarget = target?.coerceIn(0, 10000) ?: current.tasbihTarget
            val nextCount = if (resetCount) 0 else current.tasbihCount
            prefs.edit()
                .putString(KEY_TASBIH_ACTIVE_ZIKIR, safeId)
                .putInt(KEY_TASBIH_TARGET, nextTarget)
                .putInt(KEY_TASBIH_COUNT, nextCount)
                .apply()
            current.copy(
                tasbihActiveZikirId = safeId,
                tasbihTarget = nextTarget,
                tasbihCount = nextCount
            )
        }
    }

    fun addCustomZikir(item: CustomZikirItem) {
        val cleanTitle = item.title.trim()
        if (cleanTitle.isEmpty()) return
        val sanitized = item.copy(
            title = cleanTitle.take(80),
            arabic = item.arabic.trim().take(240),
            rumi = item.rumi.trim().take(240),
            defaultTarget = item.defaultTarget.coerceIn(0, 10000)
        )
        _state.update { current ->
            val updated = (current.customZikirList.filterNot { it.id == sanitized.id } + sanitized)
                .takeLast(MAX_CUSTOM_ZIKIR)
            prefs.edit().putString(KEY_CUSTOM_ZIKIR_JSON, encodeCustomZikir(updated)).apply()
            current.copy(customZikirList = updated)
        }
    }

    fun removeCustomZikir(id: String) {
        _state.update { current ->
            val updated = current.customZikirList.filterNot { it.id == id }
            val nextActive = if (current.tasbihActiveZikirId == id) "subhanallah" else current.tasbihActiveZikirId
            prefs.edit()
                .putString(KEY_CUSTOM_ZIKIR_JSON, encodeCustomZikir(updated))
                .putString(KEY_TASBIH_ACTIVE_ZIKIR, nextActive)
                .apply()
            current.copy(
                customZikirList = updated,
                tasbihActiveZikirId = nextActive
            )
        }
    }

    fun setOnboardingCompleted(completed: Boolean) {
        prefs.edit().putBoolean(KEY_ONBOARDING_COMPLETED, completed).apply()
        _state.update { it.copy(onboardingCompleted = completed) }
    }

    fun saveCachedLocation(location: CachedLocation) {
        if (!isValidCoordinate(location.latitude, location.longitude)) return
        val cleanLabel = location.label.trim().take(100)
        val safeLoc = location.copy(
            accuracyMeters = location.accuracyMeters.coerceAtLeast(0f),
            updatedAtMillis = location.updatedAtMillis.coerceAtLeast(0L),
            label = cleanLabel
        )
        prefs.edit()
            .putBoolean(KEY_LOC_HAS_CACHE, true)
            .putLong(KEY_LOC_LAT_BITS, safeLoc.latitude.toRawBits())
            .putLong(KEY_LOC_LON_BITS, safeLoc.longitude.toRawBits())
            .putLong(KEY_LOC_ALT_BITS, safeLoc.altitude.toRawBits())
            .putFloat(KEY_LOC_ACCURACY, safeLoc.accuracyMeters)
            .putLong(KEY_LOC_UPDATED_AT, safeLoc.updatedAtMillis)
            .putString(KEY_LOC_LABEL, safeLoc.label)
            .apply()
        _state.update { it.copy(cachedLocation = safeLoc) }
    }

    fun clearCachedLocation() {
        prefs.edit()
            .remove(KEY_LOC_HAS_CACHE)
            .remove(KEY_LOC_LAT_BITS)
            .remove(KEY_LOC_LON_BITS)
            .remove(KEY_LOC_ALT_BITS)
            .remove(KEY_LOC_ACCURACY)
            .remove(KEY_LOC_UPDATED_AT)
            .remove(KEY_LOC_LABEL)
            .apply()
        _state.update { it.copy(cachedLocation = null) }
    }

    private fun isValidCoordinate(lat: Double, lon: Double): Boolean {
        if (lat.isNaN() || lon.isNaN() || lat.isInfinite() || lon.isInfinite()) return false
        if (lat == 0.0 && lon == 0.0) return false
        return lat in -90.0..90.0 && lon in -180.0..180.0
    }

    private fun encodeCustomZikir(list: List<CustomZikirItem>): String {
        val arr = JSONArray()
        for (item in list) {
            val obj = JSONObject()
                .put("id", item.id)
                .put("title", item.title)
                .put("arabic", item.arabic)
                .put("rumi", item.rumi)
                .put("defaultTarget", item.defaultTarget)
            arr.put(obj)
        }
        return arr.toString()
    }

    private fun decodeCustomZikir(raw: String?): List<CustomZikirItem> {
        if (raw.isNullOrBlank()) return emptyList()
        return try {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val id = obj.optString("id").trim()
                    val title = obj.optString("title").trim()
                    if (id.isEmpty() || title.isEmpty()) continue
                    add(
                        CustomZikirItem(
                            id = id,
                            title = title,
                            arabic = obj.optString("arabic").trim(),
                            rumi = obj.optString("rumi").trim(),
                            defaultTarget = obj.optInt("defaultTarget", 33).coerceIn(0, 10000)
                        )
                    )
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    companion object {
        private const val PREFS_NAME = "wirid_tasbih_prefs"

        private const val MIN_ARABIC_SP = 18f
        private const val MAX_ARABIC_SP = 44f
        private const val MIN_RUMI_SP = 12f
        private const val MAX_RUMI_SP = 26f
        private const val MIN_TRANS_SP = 12f
        private const val MAX_TRANS_SP = 24f
        private const val MAX_CUSTOM_ZIKIR = 30

        private const val KEY_THEME_MODE = "theme_mode"
        private const val KEY_ACCENT_PALETTE = "accent_palette"
        private const val KEY_ARABIC_SIZE_SP = "arabic_size_sp"
        private const val KEY_RUMI_SIZE_SP = "rumi_size_sp"
        private const val KEY_TRANSLATION_SIZE_SP = "translation_size_sp"
        private const val KEY_SHOW_ARABIC = "show_arabic"
        private const val KEY_SHOW_RUMI = "show_rumi"
        private const val KEY_SHOW_TRANSLATION = "show_translation"
        private const val KEY_WIRID_FILTER = "wirid_filter"
        private const val KEY_HAPTIC_ENABLED = "haptic_enabled"
        private const val KEY_SOUND_CLICK_ENABLED = "sound_click_enabled"
        private const val KEY_KEEP_SCREEN_ON_TASBIH = "keep_screen_on_tasbih"
        private const val KEY_TASBIH_COUNT = "tasbih_count"
        private const val KEY_TASBIH_TARGET = "tasbih_target"
        private const val KEY_TASBIH_DAILY_TOTAL = "tasbih_daily_total"
        private const val KEY_TASBIH_DAILY_DATE = "tasbih_daily_date"
        private const val KEY_TASBIH_ACTIVE_ZIKIR = "tasbih_active_zikir"
        private const val KEY_CUSTOM_ZIKIR_JSON = "custom_zikir_json"
        private const val KEY_ONBOARDING_COMPLETED = "onboarding_completed"

        private const val KEY_LOC_HAS_CACHE = "loc_has_cache"
        private const val KEY_LOC_LAT_BITS = "loc_lat_bits"
        private const val KEY_LOC_LON_BITS = "loc_lon_bits"
        private const val KEY_LOC_ALT_BITS = "loc_alt_bits"
        private const val KEY_LOC_ACCURACY = "loc_accuracy"
        private const val KEY_LOC_UPDATED_AT = "loc_updated_at"
        private const val KEY_LOC_LABEL = "loc_label"
    }
}
