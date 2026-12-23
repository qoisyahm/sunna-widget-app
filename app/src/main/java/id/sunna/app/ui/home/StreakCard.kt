package id.sunna.app.ui.home

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import id.sunna.app.R
import id.sunna.app.data.SettingsRepository
import id.sunna.app.data.Streak
import id.sunna.app.ui.theme.Panel
import id.sunna.app.ui.theme.PanelShape
import id.sunna.app.ui.tr
import kotlinx.coroutines.launch
import java.time.LocalDate

/** Quran reading streak: the flame burns while no day is missed, and a recent gap can be restored. */
@Composable
fun StreakCard(date: LocalDate, modifier: Modifier = Modifier, openReader: () -> Unit) {
    val context = LocalContext.current
    val repo = remember { SettingsRepository(context) }
    val scope = rememberCoroutineScope()
    // Keyed on the date so the flame goes out after midnight without a restart.
    val s by remember(date) { repo.streak }.collectAsState(null)
    val streak = s ?: Streak()
    val canRestore = streak.lost > 0
    Panel(modifier.clip(PanelShape).clickable(onClick = openReader)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Image(
                painterResource(R.drawable.ic_flame),
                contentDescription = if (streak.alive) tr("Api menyala", "Flame lit") else tr("Api padam", "Flame out"),
                colorFilter = if (streak.alive) null else ColorFilter.tint(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)),
                modifier = Modifier.size(44.dp),
            )
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    when {
                        streak.alive -> tr("${streak.count} hari beruntun", if (streak.count == 1) "1-day streak" else "${streak.count}-day streak")
                        canRestore -> tr("Apinya padam", "Your flame went out")
                        else -> tr("Nyalakan apimu", "Light your flame")
                    },
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    when {
                        canRestore -> tr(
                            "Pulihkan streak ${streak.lost} hari. Sisa ${streak.restoresLeft}× bulan ini.",
                            "Restore your ${streak.lost}-day streak. ${streak.restoresLeft} left this month.",
                        )
                        streak.readToday -> tr("Sudah baca Quran hari ini", "Quran read today")
                        streak.alive -> tr("Baca Quran hari ini biar tetap menyala", "Read Quran today to keep it lit")
                        else -> tr("Baca Quran setiap hari", "Read Quran every day")
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (canRestore) TextButton(onClick = { scope.launch { repo.restoreStreak() } }) {
                Text(
                    tr("Pulihkan", "Restore") + if (streak.cost > 1) " (${streak.cost}×)" else "",
                    color = MaterialTheme.colorScheme.secondary,
                )
            }
        }
    }
}
