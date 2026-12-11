package id.sunna.app.ui.home

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import id.sunna.app.data.SettingsRepository
import id.sunna.app.data.WidgetTheme
import id.sunna.app.ui.LocalLang
import id.sunna.app.ui.settings.Options
import id.sunna.app.ui.tr
import id.sunna.app.widget.AyahWidgetReceiver
import id.sunna.app.widget.GoalsWidgetReceiver
import id.sunna.app.widget.NextPrayerWidgetReceiver
import id.sunna.app.widget.QuoteWidgetReceiver
import id.sunna.app.widget.SchedulePrayerWidgetReceiver
import id.sunna.app.widget.TasbihWidgetReceiver
import id.sunna.app.widget.WidgetUpdater
import kotlinx.coroutines.launch

private val widgets = listOf(
    Triple("Ayat Harian" to "Daily Verse", "4×2", AyahWidgetReceiver::class.java),
    Triple("Salat Berikutnya" to "Next Prayer", "2×2", NextPrayerWidgetReceiver::class.java),
    Triple("Jadwal Salat" to "Prayer Times", "4×2", SchedulePrayerWidgetReceiver::class.java),
    Triple("Target Harian" to "Daily Goals", "4×2", GoalsWidgetReceiver::class.java),
    Triple("Tasbih" to "Tasbih", "2×2", TasbihWidgetReceiver::class.java),
    Triple("Daily Reminder" to "Daily Reminder", "4×2", QuoteWidgetReceiver::class.java),
)

/** Widget theme + pinning, shown in Settings. */
@Composable
fun WidgetSection() {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("WIDGET", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
            WidgetThemeOptions()
            HorizontalDivider(color = MaterialTheme.colorScheme.outline)
            WidgetPinList()
        }
    }
}

@Composable
fun WidgetThemeOptions() {
    val context = LocalContext.current
    val repo = remember { SettingsRepository(context) }
    val scope = rememberCoroutineScope()
    val theme by repo.widgetTheme.collectAsState(WidgetTheme.TRANSPARAN)
    val lang = LocalLang.current
    Options(tr("Tema widget", "Widget style"), WidgetTheme.entries, theme, { lang.t(it.label, it.en) }) {
        scope.launch {
            repo.setWidgetTheme(it)
            WidgetUpdater.refreshNow(context)
        }
    }
}

@Composable
fun WidgetPinList() {
    val context = LocalContext.current
    val canPin = remember { AppWidgetManager.getInstance(context).isRequestPinAppWidgetSupported }
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(tr("Pasang ke home screen", "Add to home screen"), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        widgets.forEach { (names, size, receiver) ->
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(tr(names.first, names.second), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                Text(size, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (canPin) TextButton(onClick = { pin(context, receiver) }) {
                    Text(tr("Pasang", "Add"), color = MaterialTheme.colorScheme.secondary)
                }
            }
        }
        Text(
            if (canPin) tr(
                "Bisa juga manual: tahan layar utama, pilih Widget, lalu cari SUNNA.",
                "Or do it yourself: long-press the home screen, choose Widgets, then find SUNNA.",
            ) else tr(
                "Launcher-mu belum mendukung pasang otomatis. Tahan layar utama, pilih Widget, lalu cari SUNNA.",
                "Your launcher can't add widgets for you. Long-press the home screen, choose Widgets, then find SUNNA.",
            ),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

private fun pin(context: Context, receiver: Class<*>) {
    AppWidgetManager.getInstance(context).requestPinAppWidget(ComponentName(context, receiver), null, null)
}
