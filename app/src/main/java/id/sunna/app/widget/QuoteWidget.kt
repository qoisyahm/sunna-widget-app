package id.sunna.app.widget

import android.content.Context
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.LocalSize
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.provideContent
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.text.FontFamily
import androidx.glance.text.TextAlign
import androidx.glance.layout.fillMaxSize
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import id.sunna.app.data.QuoteRepository
import id.sunna.app.data.appLang
import id.sunna.app.data.widgetTheme
import java.time.LocalDate

class QuoteWidget : GlanceAppWidget() {
    override val sizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val initial = initialPrefs(context)
        val repo = QuoteRepository(context)
        provideContent {
            val prefs = rememberPrefs(context, initial)
            val c = prefs.widgetTheme().colors()
            val quote = repo.quoteFor(LocalDate.now(), prefs.appLang())
            val size = LocalSize.current
            // Text grows with the widget and shrinks for long quotes, so the frame is never mostly empty.
            val lengthFactor = when {
                quote.length <= 45 -> 1f
                quote.length <= 80 -> 0.85f
                else -> 0.72f
            }
            val fontSize = (minOf(size.width.value * 0.068f, size.height.value * 0.17f) * lengthFactor).coerceIn(13f, 27f)

            WidgetFrame(c, openApp(context), padding = 18) {
                Column(
                    GlanceModifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        quote,
                        maxLines = 5,
                        style = TextStyle(color = c.textP, fontSize = fontSize.sp, fontFamily = FontFamily.Serif, textAlign = TextAlign.Center),
                    )
                }
            }
        }
    }
}

class QuoteWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget = QuoteWidget()
    override fun onEnabled(context: Context) = WidgetUpdater.schedule(context)
}
