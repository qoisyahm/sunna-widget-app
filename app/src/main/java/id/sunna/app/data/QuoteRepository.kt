package id.sunna.app.data

import androidx.datastore.preferences.core.Preferences
import java.time.LocalDate

/**
 * Lines for the quote widget. They are written by the assistant in batches (see widget/QuoteWorker)
 * and kept on the phone, so the widget itself never needs a connection.
 */
object QuoteRepository {
    /** Shown only until the first batch arrives (new install with no connection). */
    private val starter = mapOf(
        AppLang.EN to listOf(
            "Have sabr, everything will come in the right time.",
            "Sabr can be a painful test, with a beautiful result.",
            "You may lose everything in this dunya, but never lose your connection with Allah.",
            "Prayer changes the one who prays.",
        ),
        AppLang.ID to listOf(
            "Sabar. Semua datang tepat waktunya.",
            "Sabar itu ujian yang pahit, dengan akhir yang indah.",
            "Dunia boleh hilang semua, asal jangan hubunganmu dengan Allah.",
            "Salat mengubah orang yang mengerjakannya.",
        ),
    )

    /** One line a day, in order from the day the batch was written, so nothing repeats before it is used up. */
    fun quoteFor(date: LocalDate, lang: AppLang, prefs: Preferences): String {
        val list = prefs.reminders(lang).ifEmpty { starter.getValue(lang) }
        return list[Math.floorMod(date.toEpochDay() - prefs.quotesDay(), list.size.toLong()).toInt()]
    }
}
