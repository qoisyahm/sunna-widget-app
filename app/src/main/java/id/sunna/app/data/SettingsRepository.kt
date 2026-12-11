package id.sunna.app.data

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate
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
}

private inline fun <reified E : Enum<E>> Preferences.enumOr(key: Preferences.Key<String>, default: E): E =
    this[key]?.let { runCatching { enumValueOf<E>(it) }.getOrNull() } ?: default

class SettingsRepository(private val context: Context) {
    val widgetTheme: Flow<WidgetTheme> = context.store.data.map { it.widgetTheme() }
    val appTheme: Flow<AppTheme> = context.store.data.map { it.enumOr(Keys.appTheme, AppTheme.SISTEM) }
    val ayahSize: Flow<AyahSize> = context.store.data.map { it.enumOr(Keys.ayahSize, AyahSize.SEDANG) }
    val onboarded: Flow<Boolean> = context.store.data.map { it[Keys.onboarded] ?: false }
    val tasbih: Flow<Tasbih> = context.store.data.map { it.tasbih() }
    val appLang: Flow<AppLang> = context.store.data.map { it.appLang() }
    val arabicFont: Flow<ArabicFontChoice> = context.store.data.map { it.enumOr(Keys.arabicFont, ArabicFontChoice.SCHEHERAZADE_NEW) }
    val reading: Flow<ReadingProgress> = context.store.data.map { it.reading() }
    val goals: Flow<DailyGoals> = context.store.data.map { it.goals() }
    /** What the user asked to be called during onboarding; empty if skipped. Stays on the phone. */
    val userName: Flow<String> = context.store.data.map { it[Keys.userName].orEmpty() }

    suspend fun setWidgetTheme(v: WidgetTheme) = context.store.edit { it[Keys.widgetTheme] = v.name }
    suspend fun setAppTheme(v: AppTheme) = context.store.edit { it[Keys.appTheme] = v.name }
    suspend fun setAyahSize(v: AyahSize) = context.store.edit { it[Keys.ayahSize] = v.name }
    suspend fun setAppLang(v: AppLang) = context.store.edit { it[Keys.appLang] = v.name }
    suspend fun setArabicFont(v: ArabicFontChoice) = context.store.edit { it[Keys.arabicFont] = v.name }
    suspend fun setOnboarded() = context.store.edit { it[Keys.onboarded] = true }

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

    suspend fun setUserName(v: String) = context.store.edit { it[Keys.userName] = v.trim().take(30) }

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

fun Preferences.widgetTheme(): WidgetTheme = enumOr(Keys.widgetTheme, WidgetTheme.TRANSPARAN)

fun Preferences.appLang(): AppLang = enumOr(Keys.appLang, AppLang.ID)

fun Preferences.tasbih(): Tasbih {
    val sameDay = this[Keys.todayDay] == LocalDate.now().toEpochDay()
    return Tasbih(this[Keys.count] ?: 0, this[Keys.target] ?: 33, if (sameDay) this[Keys.todayTotal] ?: 0 else 0)
}

fun Preferences.savedLocation(): SavedLocation? {
    val lat = this[doublePreferencesKey("lat")] ?: return null
    val lon = this[doublePreferencesKey("lon")] ?: return null
    return SavedLocation(lat, lon, this[stringPreferencesKey("city")] ?: "Lokasi tersimpan")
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
