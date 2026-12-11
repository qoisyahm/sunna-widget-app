package id.sunna.app.data

import android.content.Context
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class Surah(
    val n: Int,
    /** Arabic name. */
    val name: String,
    /** Transliterated name, e.g. "Al-Baqara". */
    val latin: String,
    /** English meaning, e.g. "The Cow". */
    val en: String,
    val ayahs: Int,
    /** "Meccan" or "Medinan". */
    val type: String,
) {
    fun typeLabel(lang: AppLang) = if (type == "Meccan") lang.t("Makkiyah", "Meccan") else lang.t("Madaniyah", "Medinan")
}

data class QuranAyah(val surah: Int, val ayah: Int, val arabic: String, val translationId: String, val translationEn: String) {
    fun translation(lang: AppLang) = if (lang == AppLang.EN) translationEn else translationId
}

/**
 * Full Quran from assets/quran (built by tools/build_quran.py from Tanzil, text verbatim).
 * Parsed once per process and kept in memory (~3 MB of text).
 */
object QuranRepository {
    @Volatile private var surahList: List<Surah>? = null
    @Volatile private var byS: Map<Int, List<QuranAyah>>? = null
    @Volatile private var basmalahText: String? = null

    fun surahs(context: Context): List<Surah> = surahList ?: synchronized(this) {
        surahList ?: context.assets.open("quran/surahs.json").bufferedReader().use {
            Json.decodeFromString<List<Surah>>(it.readText())
        }.also { surahList = it }
    }

    fun surah(context: Context, n: Int): Surah = surahs(context)[n - 1]

    /** Call off the main thread the first time; parsing takes a few hundred ms. */
    fun ayahs(context: Context, surah: Int): List<QuranAyah> = all(context)[surah].orEmpty()

    fun basmalah(context: Context): String = basmalahText ?: context.assets.open("quran/basmalah.txt")
        .bufferedReader().use { it.readText().trim() }.also { basmalahText = it }

    private fun all(context: Context): Map<Int, List<QuranAyah>> = byS ?: synchronized(this) {
        byS ?: context.assets.open("quran/quran.tsv").bufferedReader().useLines { lines ->
            lines.filter { it.isNotEmpty() }.map { line ->
                val c = line.split('\t')
                QuranAyah(c[0].toInt(), c[1].toInt(), c[2], c[3], c[4])
            }.toList()
        }.groupBy { it.surah }.also { byS = it }
    }
}
