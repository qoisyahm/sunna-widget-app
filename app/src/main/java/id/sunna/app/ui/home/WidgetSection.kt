package id.sunna.app.ui.home

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.res.Configuration
import android.graphics.BitmapFactory
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import id.sunna.app.R
import id.sunna.app.data.AppLang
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
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale

private class WidgetInfo(val id: String, val en: String, val preview: Int, val receiver: Class<*>)

private val widgets = listOf(
    WidgetInfo("Ayat Harian", "Daily Verse", R.drawable.widget_preview_ayah, AyahWidgetReceiver::class.java),
    WidgetInfo("Daily Reminder", "Daily Reminder", R.drawable.widget_preview_quote, QuoteWidgetReceiver::class.java),
    WidgetInfo("Salat Berikutnya", "Next Prayer", R.drawable.widget_preview_next_prayer, NextPrayerWidgetReceiver::class.java),
    WidgetInfo("Jadwal Salat", "Prayer Times", R.drawable.widget_preview_schedule, SchedulePrayerWidgetReceiver::class.java),
    WidgetInfo("Target Harian", "Daily Goals", R.drawable.widget_preview_goals, GoalsWidgetReceiver::class.java),
    WidgetInfo("Tasbih", "Tasbih", R.drawable.widget_preview_tasbih, TasbihWidgetReceiver::class.java),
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
            WidgetGuide(steps = false)
            HorizontalDivider(color = MaterialTheme.colorScheme.outline)
            WidgetThemeOptions()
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

/** What each widget looks like and an add button. The manual [steps] always show where the launcher has no add button. */
@Composable
fun WidgetGuide(steps: Boolean = true) {
    val context = LocalContext.current
    val lang = LocalLang.current
    val canPin = remember { AppWidgetManager.getInstance(context).isRequestPinAppWidgetSupported }
    var placed by remember { mutableStateOf(emptyMap<WidgetInfo, Int>()) }
    // Widgets on the home screen when "Add" was tapped; the launcher never reports a refusal, so compare on return.
    var countBefore by rememberSaveable { mutableStateOf<Int?>(null) }
    var notAdded by rememberSaveable { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    LifecycleResumeEffect(Unit) {
        placed = countPlaced(context)
        val check = scope.launch {
            val before = countBefore ?: return@launch
            delay(1000) // some launchers bind the widget just after closing their dialog
            placed = countPlaced(context)
            notAdded = placed.values.sum() <= before
            countBefore = null
        }
        onPauseOrDispose { check.cancel() }
    }
    // The preview images follow the app's language, which can differ from the phone's.
    val res = remember(lang) {
        val config = Configuration(context.resources.configuration).apply { setLocale(Locale.forLanguageTag(if (lang == AppLang.EN) "en" else "id")) }
        context.createConfigurationContext(config).resources
    }
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            widgets.forEach { w ->
                val image = remember(res) { BitmapFactory.decodeResource(res, w.preview).asImageBitmap() }
                val name = lang.t(w.id, w.en)
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Image(image, contentDescription = name,
                        modifier = Modifier.height(120.dp).aspectRatio(image.width / image.height.toFloat())
                            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(14.dp)))
                    Spacer(Modifier.height(8.dp))
                    Text(name, style = MaterialTheme.typography.bodyMedium)
                    val n = placed[w] ?: 0
                    if (n > 0) Text(
                        tr("Terpasang", "Added") + if (n > 1) " ×$n" else "",
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.tertiary,
                    )
                    if (canPin) TextButton(onClick = {
                        notAdded = false
                        countBefore = countPlaced(context).values.sum()
                        pin(context, w.receiver)
                    }) {
                        Text(tr("Pasang", "Add"), color = MaterialTheme.colorScheme.secondary)
                    }
                }
            }
        }
        // Some launchers (seen on XOS) keep counting removed widgets until they restart, then refuse new ones.
        if (notAdded) Text(
            tr(
                "Belum terpasang. Kalau muncul \"batas jumlah widget\", restart HP lalu pasang lagi.",
                "Not added yet. If you saw a widget limit message, restart your phone and add it again.",
            ),
            style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.secondary,
        )
        if (steps || !canPin || notAdded) Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                if (canPin) tr("Atau pasang sendiri", "Or add it yourself") else tr("Cara pasang", "How to add"),
                style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            listOf(
                tr("Tahan layar utama", "Long-press the home screen"),
                tr("Pilih Widget, cari SUNNA", "Choose Widgets, find SUNNA"),
                tr("Tahan widgetnya, tarik ke layar", "Hold a widget, drag it out"),
            ).forEachIndexed { i, s ->
                Row {
                    Text("${i + 1}", style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.tertiary, modifier = Modifier.width(24.dp))
                    Text(s, style = MaterialTheme.typography.bodyLarge)
                }
            }
        }
    }
}

private fun countPlaced(context: Context): Map<WidgetInfo, Int> {
    val manager = AppWidgetManager.getInstance(context)
    return widgets.associateWith { manager.getAppWidgetIds(ComponentName(context, it.receiver)).size }
}

private fun pin(context: Context, receiver: Class<*>) {
    AppWidgetManager.getInstance(context).requestPinAppWidget(ComponentName(context, receiver), null, null)
}
