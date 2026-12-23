package id.sunna.app.data

import android.content.Context
import id.sunna.app.ai.Assistant
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File
import java.time.LocalDate

/**
 * Recent SUNNA AI answers, so asking the same thing again costs no quota.
 * Kept on the phone only (outside Android's backup), at most [MAX] for [DAYS] days.
 */
class AnswerCache(context: Context) {
    @Serializable
    private data class SavedBook(val name: String, val chapter: String)

    @Serializable
    private data class Saved(val key: String, val text: String, val books: List<SavedBook>, val day: Long)

    private val file = File(context.noBackupFilesDir, "answers.json")

    private fun load(): List<Saved> = runCatching { Json.decodeFromString<List<Saved>>(file.readText()) }.getOrDefault(emptyList())
        .filter { LocalDate.now().toEpochDay() - it.day in 0 until DAYS }

    suspend fun find(question: String): Assistant.Reply? = withContext(Dispatchers.IO) {
        val key = key(question)
        load().firstOrNull { it.key == key }
            ?.let { s -> Assistant.Reply(Assistant.Kind.ANSWER, s.text, s.books.map { Assistant.Book(it.name, it.chapter) }) }
    }

    suspend fun save(question: String, reply: Assistant.Reply) = withContext(Dispatchers.IO) {
        val key = key(question)
        val saved = Saved(key, reply.text, reply.books.map { SavedBook(it.name, it.chapter) }, LocalDate.now().toEpochDay())
        runCatching { file.writeText(Json.encodeToString((listOf(saved) + load().filter { it.key != key }).take(MAX))) }
        Unit
    }

    /** Case, punctuation and spacing don't make it a different question. */
    private fun key(q: String) = q.lowercase().replace(Regex("[^\\p{L}\\p{N}]+"), " ").trim()

    private companion object {
        const val MAX = 20
        const val DAYS = 30L
    }
}
