package id.sunna.app.widget

import android.content.Context
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.LocalSize
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.provideContent
import androidx.glance.layout.Column
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import id.sunna.app.data.AyahRepository
import id.sunna.app.data.focus
import id.sunna.app.data.appLang
import id.sunna.app.data.widgetTheme
import java.time.LocalDate

class AyahWidget : GlanceAppWidget() {
    override val sizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val initial = initialPrefs(context)
        val repo = AyahRepository(context)
        provideContent {
            val prefs = rememberPrefs(context, initial)
            val c = prefs.widgetTheme().colors()
            val lang = prefs.appLang()
            // Computed at render time, so a late worker still shows the right ayah.
            val ayah = repo.ayahFor(LocalDate.now(), prefs.focus())
            val size = LocalSize.current
            val showArabic = size.height >= 150.dp && ayah.arabic.length <= 160
            val compact = size.width < 200.dp
            val roomy = size.height >= 180.dp && !compact

            WidgetFrame(c, openApp(context)) {
                Column(GlanceModifier.fillMaxSize()) {
                    Text(
                        lang.t("AYAT HARI INI", "TODAY'S VERSE"),
                        style = TextStyle(color = c.accentP, fontSize = 10.sp, fontWeight = FontWeight.Medium),
                    )
                    Spacer(GlanceModifier.defaultWeight())
                    if (showArabic) {
                        Text(
                            ayah.arabic,
                            maxLines = 2,
                            style = TextStyle(color = c.textP, fontSize = if (roomy) 24.sp else 19.sp, textAlign = TextAlign.End),
                            modifier = GlanceModifier.fillMaxWidth(),
                        )
                        Spacer(GlanceModifier.height(10.dp))
                    }
                    Text(
                        ayah.translation(lang),
                        maxLines = if (compact) 4 else 5,
                        style = TextStyle(
                            color = c.textP,
                            fontSize = when { compact -> 13.sp; roomy -> 18.sp; else -> 15.sp },
                            fontFamily = Light,
                        ),
                    )
                    Spacer(GlanceModifier.defaultWeight())
                    Text(
                        "QS. ${ayah.surahName} ${ayah.surah}:${ayah.ayah}",
                        style = TextStyle(color = c.mutedP, fontSize = 11.sp, fontWeight = FontWeight.Medium),
                    )
                }
            }
        }
    }
}

class AyahWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget = AyahWidget()
    override fun onEnabled(context: Context) = WidgetUpdater.schedule(context)
}
