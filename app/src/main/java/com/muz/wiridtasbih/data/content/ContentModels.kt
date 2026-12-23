package com.muz.wiridtasbih.data.content

/**
 * Variasi bacaan khas untuk Imam (contohnya pada Wirid 20 Pembuka Tasbih).
 */
data class ImamVariant(
    val label: String,
    val arabic: String,
    val rumi: String,
    val translation: String
)

/**
 * Satu item bacaan dalam susunan Wirid Selepas Solat (01 hingga 26).
 */
data class WiridItem(
    val number: Int,
    val code: String,
    val title: String,
    val subtitle: String,
    val isShort: Boolean,
    val repeatLabel: String,
    val repeatCount: Int,
    val arabic: String,
    val rumi: String,
    val translation: String,
    val virtue: String,
    val note: String,
    val tasbihZikirId: String,
    val imamVariant: ImamVariant? = null
)

/**
 * Maklumat metadata kumpulan wirid.
 */
data class ContentMeta(
    val title: String,
    val edition: String,
    val author: String,
    val source: String,
    val shortDescription: String,
    val usageNote: String
)

/**
 * Keseluruhan kandungan fail wirid_selepas_solat.json.
 */
data class WiridCollection(
    val meta: ContentMeta,
    val items: List<WiridItem>
)

/**
 * Satu rangkap bacaan dalam Himpunan Doa Pilihan supaya teks Arab, Rumi, dan Maksud seiring.
 */
data class DoaStanza(
    val arabic: String,
    val rumi: String,
    val translation: String,
    val note: String = ""
)

/**
 * Satu doa lengkap (Doa 01 hingga 08, Doa Ringkas Tambahan, atau Doa Penutup).
 */
data class DoaItem(
    val id: String,
    val code: String,
    val title: String,
    val category: String,
    val sandaran: String,
    val stanzas: List<DoaStanza>
)

/**
 * Baris jadual Panduan Bacaan Rumi (huruf Arab -> simbol Rumi -> contoh).
 */
data class RumiGuideRow(
    val arabic: String,
    val rumi: String,
    val example: String
)

/**
 * Seksyen bacaan panduan (Adab Berdoa, Asal Usul Wirid, Nota Penulis, dll.).
 */
data class GuideSection(
    val id: String,
    val title: String,
    val paragraphs: List<String>
)

/**
 * Item Soalan Lazim (FAQ).
 */
data class FaqItem(
    val question: String,
    val answer: String
)

/**
 * Keseluruhan kandungan fail panduan_rujukan.json.
 */
data class PanduanCollection(
    val rumiTable: List<RumiGuideRow>,
    val rumiNotes: List<String>,
    val sections: List<GuideSection>,
    val faqs: List<FaqItem>,
    val credits: ContentMeta
)
