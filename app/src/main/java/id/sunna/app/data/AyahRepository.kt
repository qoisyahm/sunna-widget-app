package id.sunna.app.data

import android.content.Context
import kotlinx.serialization.json.Json
import java.time.LocalDate

/**
 * Reads the curated verse datasets from assets. Text is never edited in code.
 * With no focus the daily ayah comes from ayat_harian.json; with a focus it comes from the
 * matching themes in tema_ayat.json. Same rotation rule either way, so app and widgets agree.
 */
class AyahRepository(private val context: Context) {

    private val all: List<Ayah> by lazy { load("ayat_harian.json") }
    private val themed: List<Ayah> by lazy { load("tema_ayat.json") }

    fun ayahFor(date: LocalDate, focus: List<FocusTheme> = emptyList()): Ayah {
        val keys = focus.map { it.key }.toSet()
        val pool = if (keys.isEmpty()) all else themed.filter { it.theme in keys }.distinctBy { it.id }.ifEmpty { all }
        return pool[DailyAyah.indexFor(date.toEpochDay(), pool.size)]
    }

    private fun load(name: String): List<Ayah> = context.assets.open(name).bufferedReader().use {
        Json.decodeFromString<List<Ayah>>(it.readText())
    }
}
