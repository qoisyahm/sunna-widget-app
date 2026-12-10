package id.sunna.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Duration
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

class PrayerCalculatorTest {
    private val jakartaZone = ZoneId.of("Asia/Jakarta")

    // Cibiru, Bandung
    private val lat = -6.9275
    private val lon = 107.7180
    private val day = LocalDate.of(2026, 12, 11)

    private fun assertNear(expected: String, actual: ZonedDateTime, toleranceMin: Long = 2) {
        val diff = Duration.between(LocalTime.parse(expected), actual.toLocalTime()).toMinutes()
        assertTrue("expected $expected, got ${actual.toLocalTime()}", kotlin.math.abs(diff) <= toleranceMin)
    }

    /** Reference: another app's "Indonesia/Kemenag" schedule for Cibiru on 11 Dec 2026. */
    @Test
    fun matchesKemenagScheduleForCibiru() {
        val times = PrayerCalculator.forDay(lat, lon, day, jakartaZone).associate { it.prayer to it.time }
        assertNear("04:01", times.getValue(Prayer.SUBUH))
        assertNear("05:27", times.getValue(Prayer.TERBIT))
        assertNear("11:42", times.getValue(Prayer.DZUHUR))
        assertNear("15:09", times.getValue(Prayer.ASHAR))
        assertNear("17:58", times.getValue(Prayer.MAGHRIB))
        assertNear("19:14", times.getValue(Prayer.ISYA))
    }

    @Test
    fun imsakIsTenMinutesBeforeSubuh() {
        val times = PrayerCalculator.forDay(lat, lon, day, jakartaZone).associate { it.prayer to it.time }
        assertEquals(10, Duration.between(times.getValue(Prayer.IMSAK), times.getValue(Prayer.SUBUH)).toMinutes())
    }

    @Test
    fun afterIsyaNextIsTomorrowsSubuh() {
        val now = ZonedDateTime.of(day, LocalTime.of(22, 0), jakartaZone)
        val (current, next) = PrayerCalculator.currentAndNext(lat, lon, now)
        assertEquals(Prayer.ISYA, current?.prayer)
        assertEquals(Prayer.SUBUH, next.prayer)
        assertEquals(day.plusDays(1), next.time.toLocalDate())
    }

    @Test
    fun beforeSubuhHasNoCurrentSalat() {
        val now = ZonedDateTime.of(day, LocalTime.of(2, 0), jakartaZone)
        val (current, next) = PrayerCalculator.currentAndNext(lat, lon, now)
        assertEquals(null, current)
        assertEquals(Prayer.SUBUH, next.prayer)
    }

    @Test
    fun midDayNextIsAshar() {
        val now = ZonedDateTime.of(day, LocalTime.of(13, 0), jakartaZone)
        val (current, next) = PrayerCalculator.currentAndNext(lat, lon, now)
        assertEquals(Prayer.DZUHUR, current?.prayer)
        assertEquals(Prayer.ASHAR, next.prayer)
    }
}
