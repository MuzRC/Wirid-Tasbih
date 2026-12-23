package com.muz.wiridtasbih.ui.tasbih

import com.muz.wiridtasbih.data.preferences.CustomZikirItem

/**
 * Item zikir yang boleh dipilih dalam Tasbih Digital (bawaan atau tersuai pengguna).
 */
data class TasbihZikirOption(
    val id: String,
    val title: String,
    val arabic: String,
    val rumi: String,
    val defaultTarget: Int,
    val isCustom: Boolean = false
)

/**
 * Koleksi preset zikir yang selaras dengan ID pautan daripada Wirid Selepas Solat
 * (Wirid 01, 02, 03, 21, 23, 25) serta zikir harian tambahan.
 */
object TasbihPresets {

    val targetOptions: List<Pair<Int, String>> = listOf(
        33 to "33",
        99 to "99",
        100 to "100",
        0 to "Bebas"
    )

    val builtIn: List<TasbihZikirOption> = listOf(
        TasbihZikirOption(
            id = "subhanallah",
            title = "Tasbih (Subhanallah)",
            arabic = "سُبْحَانَ اللَّهِ",
            rumi = "Subḥānallāh.",
            defaultTarget = 33
        ),
        TasbihZikirOption(
            id = "alhamdulillah",
            title = "Tahmid (Alhamdulillah)",
            arabic = "الْحَمْدُ لِلَّهِ",
            rumi = "Al-ḥamdu lillāh.",
            defaultTarget = 33
        ),
        TasbihZikirOption(
            id = "allahuakbar",
            title = "Takbir (Allahu Akbar)",
            arabic = "اللَّهُ أَكْبَرُ",
            rumi = "Allāhu akbar.",
            defaultTarget = 33
        ),
        TasbihZikirOption(
            id = "istighfar",
            title = "Istighfar",
            arabic = "أَسْتَغْفِرُ اللَّهَ الْعَظِيمَ",
            rumi = "Astaghfirullāhal-‘aẓīm.",
            defaultTarget = 33
        ),
        TasbihZikirOption(
            id = "tahlil",
            title = "Tahlil & Tauhid",
            arabic = "لَا إِلَٰهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ، لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ وَهُوَ عَلَىٰ كُلِّ شَيْءٍ قَدِيرٌ",
            rumi = "Lā ilāha illallāhu waḥdahu lā syarīka lah, lahul-mulku wa lahul-ḥamdu wa huwa ‘alā kulli syai’in qadīr.",
            defaultTarget = 33
        ),
        TasbihZikirOption(
            id = "ajirna",
            title = "Perlindungan daripada Neraka",
            arabic = "اللَّهُمَّ أَجِرْنَا مِنَ النَّارِ",
            rumi = "Allāhumma ajirnā minan-nār.",
            defaultTarget = 7
        ),
        TasbihZikirOption(
            id = "subhanallah_wabihamdihi",
            title = "Tasbih Pujian",
            arabic = "سُبْحَانَ اللَّهِ وَبِحَمْدِهِ، سُبْحَانَ اللَّهِ الْعَظِيمِ",
            rumi = "Subḥānallāhi wa biḥamdihi, subḥānallāhil-‘aẓīm.",
            defaultTarget = 100
        ),
        TasbihZikirOption(
            id = "selawat",
            title = "Selawat ke atas Nabi SAW",
            arabic = "اللَّهُمَّ صَلِّ عَلَىٰ سَيِّدِنَا مُحَمَّدٍ وَعَلَىٰ آلِ سَيِّدِنَا مُحَمَّدٍ",
            rumi = "Allāhumma ṣalli ‘alā sayyidinā Muḥammadin wa ‘alā āli sayyidinā Muḥammad.",
            defaultTarget = 100
        ),
        TasbihZikirOption(
            id = "hauqalah",
            title = "Hauqalah",
            arabic = "لَا حَوْلَ وَلَا قُوَّةَ إِلَّا بِاللَّهِ الْعَلِيِّ الْعَظِيمِ",
            rumi = "Lā ḥaula wa lā quwwata illā billāhil-‘aliyyil-‘aẓīm.",
            defaultTarget = 33
        )
    )

    fun allOptions(customList: List<CustomZikirItem>): List<TasbihZikirOption> {
        val customMapped = customList.map { item ->
            TasbihZikirOption(
                id = item.id,
                title = item.title,
                arabic = item.arabic,
                rumi = item.rumi,
                defaultTarget = item.defaultTarget,
                isCustom = true
            )
        }
        return builtIn + customMapped
    }

    fun findById(id: String, customList: List<CustomZikirItem>): TasbihZikirOption {
        return allOptions(customList).firstOrNull { it.id == id } ?: builtIn.first()
    }

    /**
     * Urutan pantas zikir 33x selepas solat (Tasbih -> Tahmid -> Takbir).
     */
    fun nextAfterSolatZikirId(currentId: String): String? = when (currentId) {
        "subhanallah" -> "alhamdulillah"
        "alhamdulillah" -> "allahuakbar"
        else -> null
    }
}
