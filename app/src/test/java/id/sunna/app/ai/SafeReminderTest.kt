package id.sunna.app.ai

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Lines the model really wrote during testing. */
class SafeReminderTest {
    @Test
    fun dropsDoubtRulingsAndUnsourcedDalil() {
        listOf(
            "Keraguan adalah awal dari pencarian yang jujur.",
            "Tuhan mendengar meski kau ragu bicara.",
            "Sabr is your best companion in doubt.",
            "Satu rakaat lebih baik daripada meninggalkannya.",
            "A rushed prayer still beats no prayer.",
            "Salat adalah tiang agama yang kokoh.",
            "Perbaiki salatmu, maka Allah perbaiki hidupmu.",
            "Allah tidak membebani di luar batas kemampuan.",
            "Allah never burdens you beyond your limits.",
            "Setiap kesulitan pasti ada kemudahan.",
            "After every hardship comes relief.",
            "Allah bersama orang yang sabar berjuang.",
        ).forEach { assertFalse(it, Assistant.safeReminder(it)) }
    }

    @Test
    fun keepsPlainReminders() {
        listOf(
            "Mulailah lagi dari salat tepat waktu.",
            "Tenangkan hati, ambil air wudhu sekarang.",
            "Fokus pada proses, hasilnya milik Allah.",
            "The dunya is loud, draw closer to Allah.",
            "Do not delay your daily prayers.",
        ).forEach { assertTrue(it, Assistant.safeReminder(it)) }
    }
}
