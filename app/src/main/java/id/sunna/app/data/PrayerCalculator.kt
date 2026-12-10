package id.sunna.app.data

import com.batoulapps.adhan2.CalculationMethod
import com.batoulapps.adhan2.CalculationParameters
import com.batoulapps.adhan2.Coordinates
import com.batoulapps.adhan2.Madhab
import com.batoulapps.adhan2.PrayerAdjustments
import com.batoulapps.adhan2.PrayerTimes
import com.batoulapps.adhan2.data.DateComponents
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

enum class Prayer(private val id: String, private val en: String, val isSalat: Boolean) {
    IMSAK("Imsak", "Imsak", false),
    SUBUH("Subuh", "Fajr", true),
    TERBIT("Terbit", "Sunrise", false),
    DZUHUR("Dzuhur", "Dhuhr", true),
    ASHAR("Ashar", "Asr", true),
    MAGHRIB("Maghrib", "Maghrib", true),
    ISYA("Isya", "Isha", true);

    fun label(lang: AppLang) = lang.t(id, en)
}

data class PrayerTime(val prayer: Prayer, val time: ZonedDateTime)

/**
 * Kemenag RI parameters: Subuh 20°, Isya 18°, plus ~2 minutes ihtiyat.
 * Imsak = Subuh - 10 minutes.
 */
object PrayerCalculator {
    private const val IHTIYAT = 2
    const val METHOD_LABEL = "Kemenag RI · Subuh 20°, Isya 18°"
    fun methodLabel(lang: AppLang) = lang.t(METHOD_LABEL, "Kemenag RI · Fajr 20°, Isha 18°")

    private fun params(hanafi: Boolean) = CalculationParameters(
        fajrAngle = 20.0,
        ishaAngle = 18.0,
        method = CalculationMethod.OTHER,
        madhab = if (hanafi) Madhab.HANAFI else Madhab.SHAFI,
        prayerAdjustments = PrayerAdjustments(
            fajr = IHTIYAT, sunrise = -IHTIYAT, dhuhr = IHTIYAT,
            asr = IHTIYAT, maghrib = IHTIYAT, isha = IHTIYAT,
        ),
    )

    fun forDay(
        lat: Double,
        lon: Double,
        date: LocalDate,
        zone: ZoneId = ZoneId.systemDefault(),
        hanafi: Boolean = false,
    ): List<PrayerTime> {
        val t = PrayerTimes(
            Coordinates(lat, lon),
            DateComponents(date.year, date.monthValue, date.dayOfMonth),
            params(hanafi),
        )
        fun at(ms: Long) = Instant.ofEpochMilli(ms).atZone(zone)
        val subuh = at(t.fajr.toEpochMilliseconds())
        return listOf(
            PrayerTime(Prayer.IMSAK, subuh.minusMinutes(10)),
            PrayerTime(Prayer.SUBUH, subuh),
            PrayerTime(Prayer.TERBIT, at(t.sunrise.toEpochMilliseconds())),
            PrayerTime(Prayer.DZUHUR, at(t.dhuhr.toEpochMilliseconds())),
            PrayerTime(Prayer.ASHAR, at(t.asr.toEpochMilliseconds())),
            PrayerTime(Prayer.MAGHRIB, at(t.maghrib.toEpochMilliseconds())),
            PrayerTime(Prayer.ISYA, at(t.isha.toEpochMilliseconds())),
        )
    }

    /** The salat currently in progress (null before today's Subuh) and the next one, which may be tomorrow's Subuh. */
    fun currentAndNext(
        lat: Double,
        lon: Double,
        now: ZonedDateTime,
        hanafi: Boolean = false,
    ): Pair<PrayerTime?, PrayerTime> {
        val today = forDay(lat, lon, now.toLocalDate(), now.zone, hanafi).filter { it.prayer.isSalat }
        val current = today.lastOrNull { !it.time.isAfter(now) }
        val next = today.firstOrNull { it.time.isAfter(now) }
            ?: forDay(lat, lon, now.toLocalDate().plusDays(1), now.zone, hanafi).first { it.prayer == Prayer.SUBUH }
        return current to next
    }
}
