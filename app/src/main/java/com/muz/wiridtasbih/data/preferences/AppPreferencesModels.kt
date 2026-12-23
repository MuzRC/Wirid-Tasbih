package com.muz.wiridtasbih.data.preferences

/**
 * Mod paparan aplikasi termasuk hitam pekat AMOLED untuk penjimatan bateri dan zikir malam.
 */
enum class ThemeMode(val id: String, val label: String) {
    SYSTEM("system", "Ikut Sistem"),
    LIGHT("light", "Cerah"),
    DARK("dark", "Gelap"),
    AMOLED("amoled", "Hitam AMOLED");

    companion object {
        fun fromId(id: String?): ThemeMode =
            entries.firstOrNull { it.id == id } ?: SYSTEM
    }
}

/**
 * Pilihan palet warna aksen yang boleh ditukar secara langsung di skrin Tetapan.
 */
enum class AccentPalette(
    val id: String,
    val label: String,
    val subtitle: String
) {
    EMERALD_GOLD(
        id = "emerald_gold",
        label = "Zamrud & Emas",
        subtitle = "Hijau zamrud tenang dengan aksen emas lembut"
    ),
    MIDNIGHT_TEAL(
        id = "midnight_teal",
        label = "Biru Malam",
        subtitle = "Biru laut dalam dengan aksen firus lembut"
    ),
    WARM_SAND(
        id = "warm_sand",
        label = "Pasir Gurun",
        subtitle = "Tona hangat dengan aksen gangsa keemasan"
    );

    companion object {
        fun fromId(id: String?): AccentPalette =
            entries.firstOrNull { it.id == id } ?: EMERALD_GOLD
    }
}

/**
 * Penapis paparan Wirid Selepas Solat (Penuh 26 bacaan atau Ringkas 17 bacaan).
 */
enum class WiridFilterMode(val id: String, val label: String) {
    ALL("all", "Penuh (26)"),
    SHORT("short", "Ringkas (17)");

    companion object {
        fun fromId(id: String?): WiridFilterMode =
            entries.firstOrNull { it.id == id } ?: ALL
    }
}

/**
 * Preset saiz teks pantas untuk bahagian Wirid dan Doa.
 */
enum class TextSizePreset(
    val label: String,
    val arabicSp: Float,
    val rumiSp: Float,
    val translationSp: Float
) {
    SMALL("Kecil", 22f, 13f, 13f),
    MEDIUM("Sederhana", 26f, 15f, 14f),
    LARGE("Besar", 31f, 17f, 16f),
    EXTRA_LARGE("Sangat Besar", 36f, 19f, 18f)
}

/**
 * Item zikir tersuai yang disimpan oleh pengguna secara offline untuk Tasbih Digital.
 */
data class CustomZikirItem(
    val id: String,
    val title: String,
    val arabic: String,
    val rumi: String,
    val defaultTarget: Int = 33
)

/**
 * Koordinat GPS terakhir yang disahkan dan disimpan secara cache untuk kompas kiblat.
 * Tidak mengandungi nilai bandar lalai (default) secara senyap bagi mengelakkan arah kiblat salah.
 */
data class CachedLocation(
    val latitude: Double,
    val longitude: Double,
    val altitude: Double = 0.0,
    val accuracyMeters: Float = 0f,
    val updatedAtMillis: Long = 0L,
    val label: String = ""
)

/**
 * Keadaan keseluruhan tetapan dan data offline pengguna.
 */
data class AppSettingsState(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val accentPalette: AccentPalette = AccentPalette.EMERALD_GOLD,
    val arabicFontSizeSp: Float = 26f,
    val rumiFontSizeSp: Float = 15f,
    val translationFontSizeSp: Float = 14f,
    val showArabic: Boolean = true,
    val showRumi: Boolean = true,
    val showTranslation: Boolean = true,
    val wiridFilterMode: WiridFilterMode = WiridFilterMode.ALL,
    val hapticEnabled: Boolean = true,
    val soundClickEnabled: Boolean = false,
    val keepScreenOnTasbih: Boolean = true,
    val tasbihCount: Int = 0,
    val tasbihTarget: Int = 33,
    val tasbihDailyTotal: Int = 0,
    val tasbihDailyDateKey: String = "",
    val tasbihActiveZikirId: String = "subhanallah",
    val customZikirList: List<CustomZikirItem> = emptyList(),
    val onboardingCompleted: Boolean = false,
    val cachedLocation: CachedLocation? = null
)
