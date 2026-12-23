package id.sunna.app.data

import kotlinx.serialization.Serializable

@Serializable
data class Ayah(
    val id: Int,
    val surah: Int,
    val surahName: String,
    val ayah: Int,
    val arabic: String,
    val translationId: String,
    /** Pickthall (1930), public domain. Shown when the app is in English. */
    val translationEn: String = "",
    val theme: String,
) {
    val reference: String get() = "QS. $surahName $surah:$ayah"

    fun translation(lang: AppLang): String =
        if (lang == AppLang.EN && translationEn.isNotEmpty()) translationEn else translationId

    fun themeLabel(lang: AppLang): String =
        (if (lang == AppLang.EN) themesEn[theme] else null) ?: theme.replaceFirstChar { it.uppercase() }
}

private val themesEn = mapOf(
    "akhlak" to "Character", "amal" to "Deeds", "ampunan" to "Forgiveness", "doa" to "Dua",
    "dzikir" to "Dhikr", "harapan" to "Hope", "ibadah" to "Worship", "ilmu" to "Knowledge",
    "jiwa" to "Soul", "rezeki" to "Provision", "sabar" to "Patience", "syukur" to "Gratitude",
    "takwa" to "Taqwa", "tauhid" to "Tawhid", "tawakal" to "Tawakkul",
    "salat" to "Prayer", "taubat" to "Repentance", "keluarga" to "Family",
)
