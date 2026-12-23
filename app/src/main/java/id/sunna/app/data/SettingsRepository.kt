package id.sunna.app.data

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.json.Json
import java.time.LocalDate
import java.time.YearMonth
import java.util.Locale

/** One DataStore for the whole app, shared by the app UI and the widgets. */
internal val Context.store by preferencesDataStore("settings")

/** App language. Indonesian is the default; [t] picks the string for the current language. */
enum class AppLang(val label: String, val locale: Locale) {
    ID("Indonesia", Locale.forLanguageTag("id-ID")),
    EN("English", Locale.ENGLISH);

    fun t(id: String, en: String): String = if (this == EN) en else id
}

enum class WidgetTheme(val label: String, val en: String) { TRANSPARAN("Transparan", "Clear"), TERANG("Terang", "Light"), GELAP("Gelap", "Dark") }
enum class AppTheme(val label: String, val en: String) { SISTEM("Ikut sistem", "System"), TERANG("Terang", "Light"), GELAP("Gelap", "Dark") }
enum class AyahSize(val label: String, val en: String, val scale: Float) { KECIL("Kecil", "Small", 0.85f), SEDANG("Sedang", "Medium", 1f), BESAR("Besar", "Large", 1.2f) }

/** What rings at prayer time: SUNNA's own sound or the phone's default notification sound. */
enum class SalatSound(val label: String, val en: String) { SUNNA("Suara SUNNA", "SUNNA sound"), BIASA("Notif biasa", "Phone default") }
/** Slider steps for [SalatSound.SUNNA]; each level is its own file (tools/make_salat_sound.py). */
val SALAT_LEVELS = 1..5
const val SALAT_LEVEL_DEFAULT = 4

/** Font for the Arabic ayah text. All are OFL; see the Sources screen. [complete] = has every Quran mark in the dataset. */
enum class ArabicFontChoice(val label: String, val complete: Boolean = true) {
    SCHEHERAZADE_NEW("Scheherazade New"),
    AMIRI_QURAN("Amiri Quran"),
    NOTO_NASKH("Noto Naskh Arabic"),
    NOTO_KUFI("Noto Kufi Arabic"),
    IBM_PLEX_SANS("IBM Plex Sans Arabic"),
    REEM_KUFI("Reem Kufi", complete = false),
}

/** Where the reader left off. [surah] is 0 when nothing has been read yet. */
data class ReadingProgress(val surah: Int, val ayah: Int)

/** Today's goals. Reading and dhikr fill on their own; salat is ticked by hand (0..5). */
data class DailyGoals(
    val readToday: Int,
    val readGoal: Int,
    val dhikrToday: Int,
    val dhikrGoal: Int,
    val salatDone: Int,
) {
    val readDone get() = readToday >= readGoal
    val dhikrDone get() = dhikrToday >= dhikrGoal
    val allSalat get() = salatDone >= 5
}

/** [today] counts every tap made today, across resets. */
data class Tasbih(val count: Int, val target: Int, val today: Int)

private object Keys {
    val widgetTheme = stringPreferencesKey("widget_theme")
    val appTheme = stringPreferencesKey("app_theme")
    val ayahSize = stringPreferencesKey("ayah_size")
    val onboarded = booleanPreferencesKey("onboarded")
    val salatNotif = booleanPreferencesKey("salat_notif")
    val salatSound = stringPreferencesKey("salat_sound")
    val salatLevel = intPreferencesKey("salat_level")
    val count = intPreferencesKey("tasbih_count")
    val target = intPreferencesKey("tasbih_target")
    val todayTotal = intPreferencesKey("tasbih_today")
    val todayDay = longPreferencesKey("tasbih_day")
    val tick = longPreferencesKey("widget_tick")
    val appLang = stringPreferencesKey("app_lang")
    val arabicFont = stringPreferencesKey("arabic_font")
    val lastSurah = intPreferencesKey("read_surah")
    val lastAyah = intPreferencesKey("read_ayah")
    val readToday = intPreferencesKey("read_today")
    val readDay = longPreferencesKey("read_day")
    val readGoal = intPreferencesKey("goal_read")
    val dhikrGoal = intPreferencesKey("goal_dhikr")
    val salatDone = intPreferencesKey("salat_done")
    val salatDay = longPreferencesKey("salat_day")
    val userName = stringPreferencesKey("user_name")
    val focus = stringPreferencesKey("focus")
    val focusNote = stringPreferencesKey("focus_note")
    val remindersId = stringPreferencesKey("reminders_id")
    val remindersEn = stringPreferencesKey("reminders_en")
    val quotesDay = longPreferencesKey("quotes_day")
    val quotesFocus = stringPreferencesKey("quotes_focus")
    val chatDay = longPreferencesKey("chat_day")
    val chatUsed = intPreferencesKey("chat_used")
    val streakRead = stringSetPreferencesKey("streak_read")
    val streakRestored = stringSetPreferencesKey("streak_restored")
    val restoreMonth = stringPreferencesKey("streak_restore_month")
    val restoreUsed = intPreferencesKey("streak_restore_used")
}

private inline fun <reified E : Enum<E>> Preferences.enumOr(key: Preferences.Key<String>, default: E): E =
    this[key]?.let { runCatching { enumValueOf<E>(it) }.getOrNull() } ?: default

class SettingsRepository(private val context: Context) {
    val widgetTheme: Flow<WidgetTheme> = context.store.data.map { it.widgetTheme() }
    val appTheme: Flow<AppTheme> = context.store.data.map { it.enumOr(Keys.appTheme, AppTheme.SISTEM) }
    val ayahSize: Flow<AyahSize> = context.store.data.map { it.enumOr(Keys.ayahSize, AyahSize.SEDANG) }
    val onboarded: Flow<Boolean> = context.store.data.map { it[Keys.onboarded] ?: false }
    val salatNotif: Flow<Boolean> = context.store.data.map { it[Keys.salatNotif] ?: false }
    val salatSound: Flow<SalatSound> = context.store.data.map { it.enumOr(Keys.salatSound, SalatSound.SUNNA) }
    val salatLevel: Flow<Int> = context.store.data.map { (it[Keys.salatLevel] ?: SALAT_LEVEL_DEFAULT).coerceIn(SALAT_LEVELS) }
    val tasbih: Flow<Tasbih> = context.store.data.map { it.tasbih() }
    val appLang: Flow<AppLang> = context.store.data.map { it.appLang() }
    val arabicFont: Flow<ArabicFontChoice> = context.store.data.map { it.enumOr(Keys.arabicFont, ArabicFontChoice.SCHEHERAZADE_NEW) }
    val reading: Flow<ReadingProgress> = context.store.data.map { it.reading() }
    val goals: Flow<DailyGoals> = context.store.data.map { it.goals() }
    /** What the user asked to be called during onboarding; empty if skipped. Stays on the phone. */
    val userName: Flow<String> = context.store.data.map { it[Keys.userName].orEmpty() }
    val focus: Flow<List<FocusTheme>> = context.store.data.map { it.focus() }
    val focusNote: Flow<String> = context.store.data.map { it[Keys.focusNote].orEmpty() }

    suspend fun setWidgetTheme(v: WidgetTheme) = context.store.edit { it[Keys.widgetTheme] = v.name }
    suspend fun setAppTheme(v: AppTheme) = context.store.edit { it[Keys.appTheme] = v.name }
    suspend fun setAyahSize(v: AyahSize) = context.store.edit { it[Keys.ayahSize] = v.name }
    suspend fun setAppLang(v: AppLang) = context.store.edit { it[Keys.appLang] = v.name }
    suspend fun setArabicFont(v: ArabicFontChoice) = context.store.edit { it[Keys.arabicFont] = v.name }
    suspend fun setOnboarded() = context.store.edit { it[Keys.onboarded] = true }
    suspend fun setSalatNotif(v: Boolean) = context.store.edit { it[Keys.salatNotif] = v }

    suspend fun setSalatSound(v: SalatSound) = context.store.edit { it[Keys.salatSound] = v.name }
    suspend fun setSalatLevel(v: Int) = context.store.edit { it[Keys.salatLevel] = v }

    suspend fun incrementTasbih() = context.store.edit {
        val today = LocalDate.now().toEpochDay()
        val sameDay = it[Keys.todayDay] == today
        it[Keys.count] = (it[Keys.count] ?: 0) + 1
        it[Keys.todayTotal] = (if (sameDay) it[Keys.todayTotal] ?: 0 else 0) + 1
        it[Keys.todayDay] = today
    }

    /**
     * The reader reached [ayah] of [surah]. Saves the spot for "continue reading" and, when it is
     * further on in the same surah, counts the ayahs passed toward today's reading goal.
     */
    suspend fun markRead(surah: Int, ayah: Int) = context.store.edit {
        val today = LocalDate.now().toEpochDay()
        val prevS = it[Keys.lastSurah] ?: 0
        val prevA = it[Keys.lastAyah] ?: 0
        val gained = if (surah == prevS && ayah > prevA) ayah - prevA else if (surah != prevS || prevA == 0) 1 else 0
        val base = if (it[Keys.readDay] == today) it[Keys.readToday] ?: 0 else 0
        it[Keys.readToday] = base + gained.coerceAtMost(50)
        it[Keys.readDay] = today
        it[Keys.lastSurah] = surah
        it[Keys.lastAyah] = ayah
    }

    val streak: Flow<Streak> = context.store.data.map { it.streak() }

    /** Today counts toward the reading streak. */
    suspend fun markStreak() = context.store.edit {
        it[Keys.streakRead] = it[Keys.streakRead].orEmpty() + LocalDate.now().toEpochDay().toString()
    }

    /** Fills the missed days behind the current run, using one restore for each. */
    suspend fun restoreStreak() = context.store.edit {
        val s = it.streak()
        if (s.cost == 0) return@edit
        it[Keys.streakRestored] = it[Keys.streakRestored].orEmpty() + s.missed.map(Long::toString)
        it[Keys.restoreMonth] = YearMonth.now().toString()
        it[Keys.restoreUsed] = RESTORES_PER_MONTH - s.restoresLeft + s.cost
    }

    suspend fun setUserName(v: String) = context.store.edit { it[Keys.userName] = v.trim().take(30) }

    /** Also bumps the widget tick, so the ayah and reminder widgets redraw with the new focus. */
    suspend fun setFocus(v: List<FocusTheme>) = context.store.edit {
        it[Keys.focus] = FocusTheme.encode(v)
        it[Keys.tick] = System.currentTimeMillis()
    }

    suspend fun quotesStale(): Boolean = context.store.data.first().quotesStale()
    suspend fun lastQuotes(): List<String> = context.store.data.first().reminders(AppLang.ID)

    suspend fun setFocusNote(v: String) = context.store.edit { it[Keys.focusNote] = v.trim().take(500) }

    /** Quote-widget lines written by the assistant for [focus], one list per language. Day 0 is today. */
    suspend fun setReminders(id: List<String>, en: List<String>, focus: List<FocusTheme>) = context.store.edit {
        it[Keys.remindersId] = Json.encodeToString(id)
        it[Keys.remindersEn] = Json.encodeToString(en)
        it[Keys.quotesDay] = LocalDate.now().toEpochDay()
        it[Keys.quotesFocus] = QUOTES_VERSION + FocusTheme.encode(focus)
        it[Keys.tick] = System.currentTimeMillis()
    }

    /** Questions left for SUNNA AI today. The no-cost quota is shared by every user, so each phone gets a few. */
    val questionsLeft: Flow<Int> = context.store.data.map {
        val used = if (it[Keys.chatDay] == LocalDate.now().toEpochDay()) it[Keys.chatUsed] ?: 0 else 0
        (DAILY_QUESTIONS - used).coerceAtLeast(0)
    }

    suspend fun countQuestion() = context.store.edit {
        val today = LocalDate.now().toEpochDay()
        it[Keys.chatUsed] = (if (it[Keys.chatDay] == today) it[Keys.chatUsed] ?: 0 else 0) + 1
        it[Keys.chatDay] = today
    }

    suspend fun setReadGoal(v: Int) = context.store.edit { it[Keys.readGoal] = v.coerceIn(1, 1000) }
    suspend fun setDhikrGoal(v: Int) = context.store.edit { it[Keys.dhikrGoal] = v.coerceIn(1, 10000) }

    /** One more salat done today, wrapping back to 0 after 5 so a mistaken tap can be undone. */
    suspend fun tickSalat() = context.store.edit {
        val today = LocalDate.now().toEpochDay()
        val done = if (it[Keys.salatDay] == today) it[Keys.salatDone] ?: 0 else 0
        it[Keys.salatDone] = if (done >= 5) 0 else done + 1
        it[Keys.salatDay] = today
    }

    suspend fun resetTasbih() = context.store.edit { it[Keys.count] = 0 }

    suspend fun setTasbihTarget(target: Int) = context.store.edit { it[Keys.target] = target.coerceIn(1, 9999) }

    /** Any write here recomposes running widget sessions, which re-read the clock. */
    suspend fun touchWidgets() = context.store.edit { it[Keys.tick] = System.currentTimeMillis() }
}

/** 100 people asking this many stays under the backup model's 500 requests a day. */
const val DAILY_QUESTIONS = 4

fun Preferences.widgetTheme(): WidgetTheme = enumOr(Keys.widgetTheme, WidgetTheme.TRANSPARAN)

fun Preferences.appLang(): AppLang = enumOr(Keys.appLang, AppLang.ID)

fun Preferences.focus(): List<FocusTheme> = FocusTheme.parse(this[Keys.focus])

fun Preferences.reminders(lang: AppLang): List<String> =
    runCatching { Json.decodeFromString<List<String>>(this[if (lang == AppLang.EN) Keys.remindersEn else Keys.remindersId] ?: "[]") }
        .getOrDefault(emptyList())

/** Bump when the writing rules change, so phones replace lines written under the old ones. */
private const val QUOTES_VERSION = "2:"

fun Preferences.quotesDay(): Long = this[Keys.quotesDay] ?: 0L

/** True when a new batch should be written: none yet, all lines used, or the focus themes changed (at most one batch a day). */
fun Preferences.quotesStale(): Boolean {
    if (this[Keys.onboarded] != true) return false
    val age = LocalDate.now().toEpochDay() - quotesDay()
    val size = minOf(reminders(AppLang.ID).size, reminders(AppLang.EN).size)
    if (size > 0 && age == 0L) return false
    return size == 0 || age < 0 || age >= size || this[Keys.quotesFocus] != QUOTES_VERSION + this[Keys.focus].orEmpty()
}

fun Preferences.tasbih(): Tasbih {
    val sameDay = this[Keys.todayDay] == LocalDate.now().toEpochDay()
    return Tasbih(this[Keys.count] ?: 0, this[Keys.target] ?: 33, if (sameDay) this[Keys.todayTotal] ?: 0 else 0)
}

fun Preferences.savedLocation(): SavedLocation? {
    val lat = this[doublePreferencesKey("lat")] ?: return null
    val lon = this[doublePreferencesKey("lon")] ?: return null
    return SavedLocation(lat, lon, this[stringPreferencesKey("city")] ?: "Lokasi tersimpan")
}

fun Preferences.streak(): Streak {
    fun days(key: Preferences.Key<Set<String>>) = this[key].orEmpty().mapNotNull(String::toLongOrNull).toSet()
    val used = if (this[Keys.restoreMonth] == YearMonth.now().toString()) this[Keys.restoreUsed] ?: 0 else 0
    return streakOn(LocalDate.now().toEpochDay(), days(Keys.streakRead), days(Keys.streakRestored), (RESTORES_PER_MONTH - used).coerceAtLeast(0))
}

fun Preferences.reading() = ReadingProgress(this[Keys.lastSurah] ?: 0, this[Keys.lastAyah] ?: 0)

fun Preferences.goals(): DailyGoals {
    val today = LocalDate.now().toEpochDay()
    return DailyGoals(
        readToday = if (this[Keys.readDay] == today) this[Keys.readToday] ?: 0 else 0,
        readGoal = this[Keys.readGoal] ?: 10,
        dhikrToday = tasbih().today,
        dhikrGoal = this[Keys.dhikrGoal] ?: 100,
        salatDone = if (this[Keys.salatDay] == today) this[Keys.salatDone] ?: 0 else 0,
    )
}
