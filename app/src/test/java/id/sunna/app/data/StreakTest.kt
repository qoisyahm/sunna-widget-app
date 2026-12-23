package id.sunna.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StreakTest {
    private val today = 1000L
    private fun on(vararg ago: Int, restored: Set<Int> = emptySet(), left: Int = 3) =
        streakOn(today, ago.map { today - it }.toSet(), restored.map { today - it }.toSet(), left)

    @Test fun nothingReadYet() = assertEquals(Streak(), on())

    @Test fun growsEveryDay() {
        assertEquals(1, on(0).count)
        assertEquals(4, on(0, 1, 2, 3).count)
    }

    @Test fun todayUnreadStillBurns() {
        val s = on(1, 2, 3)
        assertEquals(3, s.count); assertFalse(s.readToday); assertEquals(0, s.cost)
    }

    @Test fun oneMissedDayPutsItOut() {
        val s = on(2, 3, 4)
        assertFalse(s.alive); assertEquals(3, s.lost); assertEquals(setOf(today - 1), s.missed)
    }

    @Test fun restoredDayJoinsButDoesNotCount() {
        assertEquals(3, on(2, 3, 4, restored = setOf(1)).count)
        assertEquals(4, on(0, 2, 3, 4, restored = setOf(1)).count)
    }

    @Test fun canRestoreAfterReadingAgain() {
        val s = on(0, 2, 3)
        assertEquals(1, s.count); assertEquals(2, s.lost); assertEquals(1, s.cost)
    }

    @Test fun threeMissedDaysNeedThree() {
        assertEquals(3, on(4, 5).cost)
        assertEquals(0, on(4, 5, left = 2).cost)
    }

    @Test fun fourMissedDaysAreGone() = assertEquals(0, on(5, 6).lost)

    @Test fun noRestoresLeft() = assertEquals(0, on(2, 3, left = 0).lost)

    @Test fun oldGapIsNotOfferedForever() {
        assertTrue(on(0, 1, 3).lost > 0)
        assertEquals(0, on(0, 1, 2, 3, 5, 6).lost)
    }
}
