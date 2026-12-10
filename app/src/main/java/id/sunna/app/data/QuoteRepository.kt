package id.sunna.app.data

import android.content.Context
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.time.LocalDate

@Serializable
private data class QuoteFile(val en: List<String>, val id: List<String>)

/**
 * "Daily Reminder" lines from assets/quotes.json. Written by the team, never attributed to anyone.
 * Same rotation rule as the daily ayah (different seed), so app and widget agree on the date.
 */
class QuoteRepository(private val context: Context) {

    private val file: QuoteFile by lazy {
        context.assets.open("quotes.json").bufferedReader().use {
            Json { ignoreUnknownKeys = true }.decodeFromString<QuoteFile>(it.readText())
        }
    }

    fun quoteFor(date: LocalDate, lang: AppLang): String {
        val list = if (lang == AppLang.EN) file.en else file.id
        return list[DailyAyah.shuffledOrder(list.size, SEED)[Math.floorMod(date.toEpochDay(), list.size.toLong()).toInt()]]
    }

    private companion object { const val SEED = 7_861_204L }
}
