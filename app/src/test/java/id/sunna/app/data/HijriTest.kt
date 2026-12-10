package id.sunna.app.data

import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class HijriTest {
    @Test
    fun december11_2026IsEarlyRajab1448() {
        val label = hijriLabel(LocalDate.of(2026, 12, 11))
        assertTrue(label, label.endsWith("Rajab 1448 H") && label.first().digitToInt() in 1..2)
    }
}
