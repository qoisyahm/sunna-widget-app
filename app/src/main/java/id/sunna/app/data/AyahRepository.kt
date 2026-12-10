package id.sunna.app.data

import android.content.Context
import kotlinx.serialization.json.Json
import java.time.LocalDate

/** Reads the curated daily-ayah dataset from assets. Text is never edited in code. */
class AyahRepository(private val context: Context) {

    private val all: List<Ayah> by lazy {
        context.assets.open("ayat_harian.json").bufferedReader().use {
            Json.decodeFromString<List<Ayah>>(it.readText())
        }
    }

    fun ayahFor(date: LocalDate): Ayah = all[DailyAyah.indexFor(date.toEpochDay(), all.size)]
}
