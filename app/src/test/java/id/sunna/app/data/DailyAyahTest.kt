package id.sunna.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test
import java.time.LocalDate

class DailyAyahTest {

    private val size = 122

    @Test
    fun sameDayAlwaysGivesSameAyah() {
        val day = LocalDate.of(2026, 12, 11).toEpochDay()
        assertEquals(DailyAyah.indexFor(day, size), DailyAyah.indexFor(day, size))
    }

    @Test
    fun everyAyahAppearsOnceBeforeRepeating() {
        val start = LocalDate.of(2027, 1, 1).toEpochDay()
        val seen = (0 until size).map { DailyAyah.indexFor(start + it, size) }.toSet()
        assertEquals(size, seen.size)
    }

    @Test
    fun consecutiveDaysDiffer() {
        val day = LocalDate.of(2026, 12, 31).toEpochDay()
        assertNotEquals(DailyAyah.indexFor(day, size), DailyAyah.indexFor(day + 1, size))
    }

    @Test
    fun handlesDatesBeforeEpoch() {
        val index = DailyAyah.indexFor(LocalDate.of(1965, 5, 5).toEpochDay(), size)
        assert(index in 0 until size)
    }
}
