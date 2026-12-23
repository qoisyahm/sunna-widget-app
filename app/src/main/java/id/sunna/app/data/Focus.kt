package id.sunna.app.data

/**
 * What the user wants to work on. Picks which verses the daily ayah draws from
 * (assets/tema_ayat.json, built by tools/build_themes.py) and steers the reminder lines.
 * Keys are stored in DataStore and must match the theme keys in that file.
 */
enum class FocusTheme(val key: String, private val id: String, private val en: String) {
    SALAT("salat", "Salat", "Prayer"),
    SABAR("sabar", "Sabar", "Patience"),
    SYUKUR("syukur", "Syukur", "Gratitude"),
    TAUBAT("taubat", "Taubat", "Repentance"),
    DZIKIR("dzikir", "Dzikir", "Dhikr"),
    AKHLAK("akhlak", "Akhlak", "Character"),
    KELUARGA("keluarga", "Keluarga", "Family"),
    REZEKI("rezeki", "Rezeki", "Provision"),
    ILMU("ilmu", "Ilmu", "Knowledge"),
    TAWAKAL("tawakal", "Tawakal", "Trust in Allah");

    fun label(lang: AppLang) = lang.t(id, en)

    companion object {
        const val MAX = 3

        fun parse(raw: String?): List<FocusTheme> =
            raw.orEmpty().split(',').mapNotNull { k -> entries.firstOrNull { it.key == k.trim() } }.distinct().take(MAX)

        fun encode(list: List<FocusTheme>) = list.distinct().take(MAX).joinToString(",") { it.key }
    }
}
