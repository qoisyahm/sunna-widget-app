package id.sunna.app.widget

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.datastore.preferences.core.Preferences
import androidx.glance.GlanceModifier
import androidx.glance.action.Action
import androidx.glance.action.clickable
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.background
import androidx.glance.layout.Box
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.padding
import androidx.glance.unit.ColorProvider
import id.sunna.app.MainActivity
import id.sunna.app.data.WidgetTheme
import id.sunna.app.data.store
import kotlinx.coroutines.flow.first

data class WidgetColors(val bg: Color, val text: Color, val muted: Color, val accent: Color) {
    val textP get() = ColorProvider(text)
    val mutedP get() = ColorProvider(muted)
    val accentP get() = ColorProvider(accent)
}

fun WidgetTheme.colors() = when (this) {
    // Transparent sits on the wallpaper, so it uses light text like the launcher's own labels.
    // Same charcoal palette as the app; emerald only marks "now" (today's ayah, next prayer, tasbih round).
    WidgetTheme.TRANSPARAN -> WidgetColors(Color.Transparent, Color(0xFFEDEEF0), Color(0xBFEDEEF0), Color(0xFF8CC2AC))
    WidgetTheme.TERANG -> WidgetColors(Color(0xFFFFFFFF), Color(0xFF08090B), Color(0xFF6B6E74), Color(0xFF1F5C4A))
    WidgetTheme.GELAP -> WidgetColors(Color(0xFF111214), Color(0xFFEDEEF0), Color(0xFF9A9DA3), Color(0xFF8CC2AC))
}

/** Reads the shared DataStore once for the first frame, then follows it, so any write recomposes the widget. */
/** System fonts only: Glance can't load bundled fonts, so these stand in for Geist's light/medium cuts. */
val Light = androidx.glance.text.FontFamily("sans-serif-light")
val Thin = androidx.glance.text.FontFamily("sans-serif-thin")

suspend fun initialPrefs(context: Context): Preferences = context.store.data.first()

@Composable
fun rememberPrefs(context: Context, initial: Preferences): Preferences {
    val prefs by context.store.data.collectAsState(initial)
    return prefs
}

fun openApp(context: Context, tab: String = MainActivity.TAB_BERANDA): Action =
    actionStartActivity(
        Intent(context, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            .putExtra(MainActivity.EXTRA_TAB, tab),
    )

@Composable
fun WidgetFrame(c: WidgetColors, onClick: Action?, padding: Int = 16, content: @Composable () -> Unit) {
    var m = GlanceModifier.fillMaxSize().cornerRadius(20.dp).background(c.bg).padding(padding.dp)
    if (onClick != null) m = m.clickable(onClick)
    Box(m) { content() }
}
