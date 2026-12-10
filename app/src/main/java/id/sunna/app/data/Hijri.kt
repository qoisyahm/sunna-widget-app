package id.sunna.app.data

import java.time.LocalDate
import java.time.chrono.HijrahDate
import java.time.temporal.ChronoField

private val months = listOf(
    "Muharram", "Safar", "Rabiul Awal", "Rabiul Akhir", "Jumadil Awal", "Jumadil Akhir",
    "Rajab", "Syaban", "Ramadhan", "Syawal", "Dzulqaidah", "Dzulhijjah",
)

private val monthsEn = listOf(
    "Muharram", "Safar", "Rabi al-Awwal", "Rabi al-Thani", "Jumada al-Ula", "Jumada al-Akhirah",
    "Rajab", "Sha'ban", "Ramadan", "Shawwal", "Dhu al-Qa'dah", "Dhu al-Hijjah",
)

/** Umm al-Qura calendar from java.time. May differ by a day from Kemenag's rukyat; manual adjust is a P1 feature. */
fun hijriLabel(date: LocalDate, lang: AppLang = AppLang.ID): String {
    val h = HijrahDate.from(date)
    val names = if (lang == AppLang.EN) monthsEn else months
    return "${h.get(ChronoField.DAY_OF_MONTH)} ${names[h.get(ChronoField.MONTH_OF_YEAR) - 1]} ${h.get(ChronoField.YEAR)} ${lang.t("H", "AH")}"
}
