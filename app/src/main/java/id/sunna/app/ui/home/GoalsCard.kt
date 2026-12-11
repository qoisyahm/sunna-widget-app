package id.sunna.app.ui.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import id.sunna.app.data.DailyGoals
import id.sunna.app.data.SettingsRepository
import id.sunna.app.ui.theme.Label
import id.sunna.app.ui.theme.Panel
import id.sunna.app.ui.tr
import id.sunna.app.widget.WidgetUpdater
import kotlinx.coroutines.launch

/** Today's goals: reading and dhikr fill on their own, salat is ticked here or on the widget. */
@Composable
fun GoalsCard(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val repo = remember { SettingsRepository(context) }
    val scope = rememberCoroutineScope()
    val g by repo.goals.collectAsState(DailyGoals(0, 10, 0, 100, 0))
    Panel(modifier) {
        Label(tr("Target hari ini", "Today's goals"), color = MaterialTheme.colorScheme.tertiary)
        Spacer(Modifier.height(14.dp))
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            GoalRow(tr("Baca ${g.readGoal} ayat", "Read ${g.readGoal} verses"), g.readToday, g.readGoal, g.readDone)
            GoalRow(tr("Dzikir ${g.dhikrGoal}×", "Dhikr ${g.dhikrGoal}×"), g.dhikrToday, g.dhikrGoal, g.dhikrDone)
            GoalRow(tr("Salat 5 waktu", "Five daily prayers"), g.salatDone, 5, g.allSalat, hint = tr("ketuk untuk centang", "tap to tick")) {
                scope.launch {
                    repo.tickSalat()
                    WidgetUpdater.refreshNow(context)
                }
            }
        }
    }
}

@Composable
private fun GoalRow(title: String, value: Int, goal: Int, done: Boolean, hint: String? = null, onTick: (() -> Unit)? = null) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.background,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth().let { if (onTick != null) it.clickable(onClick = onTick) else it },
    ) {
        Row(Modifier.padding(horizontal = 16.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    title,
                    style = MaterialTheme.typography.titleMedium,
                    textDecoration = if (done) TextDecoration.LineThrough else null,
                    color = if (done) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                )
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    ProgressBar(value.toFloat() / goal, Modifier.width(120.dp))
                    Spacer(Modifier.width(10.dp))
                    Text("${value.coerceAtMost(goal)}/$goal", style = MaterialTheme.typography.bodyMedium)
                    if (hint != null && !done) {
                        Spacer(Modifier.width(8.dp))
                        Text(hint, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            CheckDot(done)
        }
    }
}

@Composable
fun ProgressBar(fraction: Float, modifier: Modifier = Modifier) {
    Box(modifier.height(6.dp).clip(CircleShape).background(MaterialTheme.colorScheme.outline)) {
        Box(Modifier.fillMaxHeight().fillMaxWidth(fraction.coerceIn(0f, 1f)).clip(CircleShape).background(MaterialTheme.colorScheme.tertiary))
    }
}

@Composable
private fun CheckDot(done: Boolean) {
    Box(
        Modifier
            .size(28.dp)
            .clip(CircleShape)
            .background(if (done) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.Center,
    ) {
        if (done) Text("✓", color = MaterialTheme.colorScheme.background, style = MaterialTheme.typography.labelLarge)
        else Surface(shape = CircleShape, color = MaterialTheme.colorScheme.background, border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline), modifier = Modifier.size(28.dp)) {}
    }
}
