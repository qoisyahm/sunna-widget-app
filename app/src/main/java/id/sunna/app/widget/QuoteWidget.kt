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
import androidx.glance.text.FontFamily
import androidx.glance.text.FontWeight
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
            val small = size.width < 200.dp || size.height < 100.dp
            val fontSize = when {
                small -> 15.sp
                quote.length <= 45 -> 22.sp
                quote.length <= 80 -> 19.sp
                else -> 17.sp
            }

            WidgetFrame(c, openApp(context)) {
                Column(GlanceModifier.fillMaxSize()) {
                    Text(
                        "DAILY REMINDER",
                        style = TextStyle(color = c.mutedP, fontSize = 10.sp, fontWeight = FontWeight.Medium),
                    )
                    Spacer(GlanceModifier.defaultWeight())
                    Text(
                        quote,
                        maxLines = 5,
                        style = TextStyle(color = c.textP, fontSize = fontSize, fontFamily = Light),
                    )
                    Spacer(GlanceModifier.defaultWeight())
                }
            }
        }
    }
}

class QuoteWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget = QuoteWidget()
    override fun onEnabled(context: Context) = WidgetUpdater.schedule(context)
}
