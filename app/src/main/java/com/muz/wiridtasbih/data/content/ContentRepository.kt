package com.muz.wiridtasbih.data.content

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

/**
 * Pemuat aset JSON offline untuk Wirid Selepas Solat, Doa Pilihan, dan Panduan Rujukan.
 * Menggunakan org.json natif Android tanpa kebergantungan pihak ketiga untuk mengekalkan saiz APK ringan.
 */
class ContentRepository(context: Context) {

    private val appContext = context.applicationContext

    @Volatile
    private var cachedWirid: WiridCollection? = null

    @Volatile
    private var cachedDoa: List<DoaItem>? = null

    @Volatile
    private var cachedPanduan: PanduanCollection? = null

    suspend fun loadWiridSelepasSolat(): WiridCollection = withContext(Dispatchers.IO) {
        cachedWirid?.let { return@withContext it }

        val raw = readAssetOrNull(ASSET_WIRID) ?: return@withContext emptyWiridCollection()
        val parsed = runCatching { parseWiridCollection(JSONObject(raw)) }
            .getOrElse { emptyWiridCollection() }
        cachedWirid = parsed
        parsed
    }

    suspend fun loadDoaPilihan(): List<DoaItem> = withContext(Dispatchers.IO) {
        cachedDoa?.let { return@withContext it }

        val raw = readAssetOrNull(ASSET_DOA) ?: return@withContext emptyList()
        val parsed = runCatching { parseDoaList(JSONObject(raw)) }
            .getOrElse { emptyList() }
        cachedDoa = parsed
        parsed
    }

    suspend fun loadPanduanRujukan(): PanduanCollection = withContext(Dispatchers.IO) {
        cachedPanduan?.let { return@withContext it }

        val raw = readAssetOrNull(ASSET_PANDUAN) ?: return@withContext emptyPanduanCollection()
        val parsed = runCatching { parsePanduanCollection(JSONObject(raw)) }
            .getOrElse { emptyPanduanCollection() }
        cachedPanduan = parsed
        parsed
    }

    private fun readAssetOrNull(fileName: String): String? {
        return try {
            appContext.assets.open(fileName).bufferedReader(Charsets.UTF_8).use { it.readText() }
        } catch (_: Exception) {
            null
        }
    }

    private fun parseMeta(obj: JSONObject?): ContentMeta {
        if (obj == null) {
            return ContentMeta(
                title = "Wirid & Doa Selepas Solat",
                edition = "Edisi 2026",
                author = "Muhamad Naim Abd Manaf",
                source = "akuislam.com",
                shortDescription = "",
                usageNote = "Untuk kegunaan peribadi dan pendidikan sahaja."
            )
        }
        return ContentMeta(
            title = obj.optString("title", "Wirid & Doa Selepas Solat"),
            edition = obj.optString("edition", "Edisi 2026"),
            author = obj.optString("author", "Muhamad Naim Abd Manaf"),
            source = obj.optString("source", "akuislam.com"),
            shortDescription = obj.optString("shortDescription", ""),
            usageNote = obj.optString("usageNote", "")
        )
    }

    private fun parseWiridCollection(root: JSONObject): WiridCollection {
        val meta = parseMeta(root.optJSONObject("meta"))
        val arr = root.optJSONArray("items") ?: JSONArray()
        val items = buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val imamObj = obj.optJSONObject("imamVariant")
                val imamVariant = if (imamObj != null) {
                    ImamVariant(
                        label = imamObj.optString("label", "BACAAN UNTUK IMAM"),
                        arabic = imamObj.optString("arabic", ""),
                        rumi = imamObj.optString("rumi", ""),
                        translation = imamObj.optString("translation", "")
                    )
                } else {
                    null
                }
                add(
                    WiridItem(
                        number = obj.optInt("number", i + 1),
                        code = obj.optString("code", (i + 1).toString().padStart(2, '0')),
                        title = obj.optString("title", ""),
                        subtitle = obj.optString("subtitle", ""),
                        isShort = obj.optBoolean("isShort", false),
                        repeatLabel = obj.optString("repeatLabel", ""),
                        repeatCount = obj.optInt("repeatCount", 1).coerceAtLeast(1),
                        arabic = obj.optString("arabic", ""),
                        rumi = obj.optString("rumi", ""),
                        translation = obj.optString("translation", ""),
                        virtue = obj.optString("virtue", ""),
                        note = obj.optString("note", ""),
                        tasbihZikirId = obj.optString("tasbihZikirId", ""),
                        imamVariant = imamVariant
                    )
                )
            }
        }
        return WiridCollection(meta = meta, items = items)
    }

    private fun parseDoaList(root: JSONObject): List<DoaItem> {
        val arr = root.optJSONArray("items") ?: JSONArray()
        return buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val stanzasArr = obj.optJSONArray("stanzas") ?: JSONArray()
                val stanzas = buildList {
                    for (j in 0 until stanzasArr.length()) {
                        val sObj = stanzasArr.optJSONObject(j) ?: continue
                        add(
                            DoaStanza(
                                arabic = sObj.optString("arabic", ""),
                                rumi = sObj.optString("rumi", ""),
                                translation = sObj.optString("translation", ""),
                                note = sObj.optString("note", "")
                            )
                        )
                    }
                }
                add(
                    DoaItem(
                        id = obj.optString("id", "doa_${i + 1}"),
                        code = obj.optString("code", ""),
                        title = obj.optString("title", ""),
                        category = obj.optString("category", "Doa Pilihan"),
                        sandaran = obj.optString("sandaran", ""),
                        stanzas = stanzas
                    )
                )
            }
        }
    }

    private fun parsePanduanCollection(root: JSONObject): PanduanCollection {
        val tableArr = root.optJSONArray("rumiTable") ?: JSONArray()
        val rumiTable = buildList {
            for (i in 0 until tableArr.length()) {
                val obj = tableArr.optJSONObject(i) ?: continue
                add(
                    RumiGuideRow(
                        arabic = obj.optString("arabic", ""),
                        rumi = obj.optString("rumi", ""),
                        example = obj.optString("example", "")
                    )
                )
            }
        }

        val notesArr = root.optJSONArray("rumiNotes") ?: JSONArray()
        val rumiNotes = buildList {
            for (i in 0 until notesArr.length()) {
                val line = notesArr.optString(i, "").trim()
                if (line.isNotEmpty()) add(line)
            }
        }

        val secArr = root.optJSONArray("sections") ?: JSONArray()
        val sections = buildList {
            for (i in 0 until secArr.length()) {
                val obj = secArr.optJSONObject(i) ?: continue
                val pArr = obj.optJSONArray("paragraphs") ?: JSONArray()
                val paragraphs = buildList {
                    for (j in 0 until pArr.length()) {
                        val p = pArr.optString(j, "").trim()
                        if (p.isNotEmpty()) add(p)
                    }
                }
                add(
                    GuideSection(
                        id = obj.optString("id", "sec_$i"),
                        title = obj.optString("title", ""),
                        paragraphs = paragraphs
                    )
                )
            }
        }

        val faqArr = root.optJSONArray("faqs") ?: JSONArray()
        val faqs = buildList {
            for (i in 0 until faqArr.length()) {
                val obj = faqArr.optJSONObject(i) ?: continue
                add(
                    FaqItem(
                        question = obj.optString("question", ""),
                        answer = obj.optString("answer", "")
                    )
                )
            }
        }

        return PanduanCollection(
            rumiTable = rumiTable,
            rumiNotes = rumiNotes,
            sections = sections,
            faqs = faqs,
            credits = parseMeta(root.optJSONObject("credits"))
        )
    }

    private fun emptyWiridCollection(): WiridCollection = WiridCollection(
        meta = parseMeta(null),
        items = emptyList()
    )

    private fun emptyPanduanCollection(): PanduanCollection = PanduanCollection(
        rumiTable = emptyList(),
        rumiNotes = emptyList(),
        sections = emptyList(),
        faqs = emptyList(),
        credits = parseMeta(null)
    )

    companion object {
        private const val ASSET_WIRID = "wirid_selepas_solat.json"
        private const val ASSET_DOA = "doa_pilihan.json"
        private const val ASSET_PANDUAN = "panduan_rujukan.json"
    }
}
