package id.sunna.app.widget

import android.content.Context
import android.os.SystemClock
import android.widget.RemoteViews
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.LocalSize
import androidx.glance.appwidget.AndroidRemoteViews
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.provideContent
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxHeight
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import id.sunna.app.MainActivity
import id.sunna.app.R
import id.sunna.app.data.AppLang
import id.sunna.app.data.PrayerCalculator
import id.sunna.app.data.appLang
import id.sunna.app.data.PrayerTime
import id.sunna.app.data.savedLocation
import id.sunna.app.data.widgetTheme
import java.time.Duration
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter

private val clock = DateTimeFormatter.ofPattern("HH.mm")

@androidx.compose.runtime.Composable
private fun NoLocation(c: WidgetColors, lang: AppLang) {
    Column(GlanceModifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
        Text(lang.t("JADWAL SALAT", "PRAYER TIMES"), style = TextStyle(color = c.mutedP, fontSize = 10.sp, fontWeight = FontWeight.Medium))
        Spacer(GlanceModifier.height(4.dp))
        Text(lang.t("Ketuk untuk atur lokasi", "Tap to set your location"), style = TextStyle(color = c.textP, fontSize = 13.sp))
    }
}

class NextPrayerWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val initial = initialPrefs(context)
        provideContent {
            val prefs = rememberPrefs(context, initial)
            val c = prefs.widgetTheme().colors()
            val loc = prefs.savedLocation()
            val lang = prefs.appLang()
            WidgetFrame(c, openApp(context, MainActivity.TAB_SALAT)) {
                if (loc == null) return@WidgetFrame NoLocation(c, lang)
                val now = ZonedDateTime.now()
                val next = PrayerCalculator.currentAndNext(loc.lat, loc.lon, now).second
                Column(GlanceModifier.fillMaxSize()) {
                    Text(lang.t("MENUJU", "NEXT"), style = TextStyle(color = c.mutedP, fontSize = 10.sp, fontWeight = FontWeight.Medium))
                    Text(next.prayer.label(lang), style = TextStyle(color = c.accentP, fontSize = 20.sp, fontWeight = FontWeight.Medium))
                    Spacer(GlanceModifier.defaultWeight())
                    AndroidRemoteViews(countdownViews(context, next, now, c), modifier = GlanceModifier.fillMaxWidth().height(40.dp))
                    Text(
                        "${clock.format(next.time)} \u00B7 ${loc.name}",
                        maxLines = 1,
                        style = TextStyle(color = c.mutedP, fontSize = 11.sp),
                    )
                }
            }
        }
    }

    private fun countdownViews(context: Context, next: PrayerTime, now: ZonedDateTime, c: WidgetColors) =
        RemoteViews(context.packageName, R.layout.widget_countdown).apply {
            val base = SystemClock.elapsedRealtime() + Duration.between(now, next.time).toMillis()
            setChronometer(R.id.countdown, base, null, true)
            setChronometerCountDown(R.id.countdown, true)
            setTextColor(R.id.countdown, c.text.toArgb())
        }
}

class SchedulePrayerWidget : GlanceAppWidget() {
    override val sizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val initial = initialPrefs(context)
        provideContent {
            val prefs = rememberPrefs(context, initial)
            val c = prefs.widgetTheme().colors()
            val loc = prefs.savedLocation()
            val lang = prefs.appLang()
            WidgetFrame(c, openApp(context, MainActivity.TAB_SALAT), padding = 12) {
                if (loc == null) return@WidgetFrame NoLocation(c, lang)
                val now = ZonedDateTime.now()
                val (_, next) = PrayerCalculator.currentAndNext(loc.lat, loc.lon, now)
                val wide = LocalSize.current.width >= 300.dp
                // Wide: all five salat of today. Narrow: the next three, rolling into tomorrow.
                val today = PrayerCalculator.forDay(loc.lat, loc.lon, now.toLocalDate(), now.zone).filter { it.prayer.isSalat }
                val tomorrow = PrayerCalculator.forDay(loc.lat, loc.lon, now.toLocalDate().plusDays(1), now.zone).filter { it.prayer.isSalat }
                val shown = if (wide) today else (today + tomorrow).filter { !it.time.isBefore(next.time) }.take(3)

                Row(GlanceModifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                    shown.forEach { p ->
                        val isNext = p.prayer == next.prayer && p.time == next.time
                        Column(
                            GlanceModifier.defaultWeight().fillMaxHeight(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                p.prayer.label(lang),
                                style = TextStyle(color = if (isNext) c.accentP else c.mutedP, fontSize = 11.sp, fontWeight = FontWeight.Medium),
                            )
                            Text(
                                clock.format(p.time),
                                style = TextStyle(
                                    color = if (isNext) c.accentP else c.textP,
                                    fontSize = 18.sp,
                                    fontWeight = if (isNext) FontWeight.Medium else FontWeight.Normal,
                                    fontFamily = if (isNext) null else Light,
                                ),
                            )
                        }
                    }
                }
            }
        }
    }
}

class NextPrayerWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget = NextPrayerWidget()
    override fun onEnabled(context: Context) = WidgetUpdater.schedule(context)
}

class SchedulePrayerWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget = SchedulePrayerWidget()
    override fun onEnabled(context: Context) = WidgetUpdater.schedule(context)
}
