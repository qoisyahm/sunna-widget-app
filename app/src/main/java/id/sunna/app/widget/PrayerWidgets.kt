package id.sunna.app.widget

import android.content.Context
import android.os.SystemClock
import android.util.TypedValue
import android.widget.RemoteViews
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.glance.ColorFilter
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.appwidget.cornerRadius
import androidx.glance.background
import androidx.glance.layout.Box
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.unit.ColorProvider
import id.sunna.app.data.Prayer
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

/** Stroke icons drawn for SUNNA (res/drawable/ic_prayer_*). */
fun Prayer.icon(): Int = when (this) {
    Prayer.IMSAK, Prayer.SUBUH, Prayer.TERBIT -> R.drawable.ic_prayer_subuh
    Prayer.DZUHUR -> R.drawable.ic_prayer_dzuhur
    Prayer.ASHAR -> R.drawable.ic_prayer_ashar
    Prayer.MAGHRIB -> R.drawable.ic_prayer_maghrib
    Prayer.ISYA -> R.drawable.ic_prayer_isya
}

@Composable
private fun PrayerIcon(p: Prayer, color: Color, size: Dp) {
    Image(
        ImageProvider(p.icon()),
        contentDescription = null,
        colorFilter = ColorFilter.tint(ColorProvider(color)),
        modifier = GlanceModifier.size(size),
    )
}

/** Soft emerald block behind the salat that is "now", like the app's accent marker. */
private fun WidgetColors.highlight() = accent.copy(alpha = 0.22f)

class NextPrayerWidget : GlanceAppWidget() {
    override val sizeMode = SizeMode.Exact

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
                val size = LocalSize.current
                // Everything grows with the widget and sits as one centered block, so a 2x2 isn't half empty.
                val wide = size.width >= 230.dp
                val leftWidth = if (wide) size.width.value * 0.55f else size.width.value
                val digits = minOf(size.height.value * 0.3f, (leftWidth - 32f) * 0.26f).coerceIn(30f, 72f)
                val nameSize = (digits * 0.7f).coerceIn(22f, 40f)
                // Leftover height is spread between the lines, so a taller widget pushes the header up and the footer down.
                val used = 18f + nameSize * 1.3f + digits * 1.3f + 18f + 32f
                val gap = ((size.height.value - used) / 3.5f).coerceIn(4f, 22f).dp

                Row(GlanceModifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                    Column(GlanceModifier.defaultWeight().fillMaxHeight(), verticalAlignment = Alignment.CenterVertically) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            PrayerIcon(next.prayer, c.accent, 18.dp)
                            Spacer(GlanceModifier.width(6.dp))
                            Text(lang.t("MENUJU", "NEXT"), style = TextStyle(color = c.mutedP, fontSize = 12.sp, fontWeight = FontWeight.Medium))
                        }
                        Spacer(GlanceModifier.height(gap / 2))
                        Text(
                            next.prayer.label(lang),
                            style = TextStyle(color = c.accentP, fontSize = nameSize.sp, fontWeight = FontWeight.Medium),
                        )
                        Spacer(GlanceModifier.height(gap))
                        AndroidRemoteViews(
                            countdownViews(context, next, now, c, digits),
                            modifier = GlanceModifier.fillMaxWidth().height((digits * 1.3f).dp),
                        )
                        Spacer(GlanceModifier.height(gap))
                        Text(
                            "${clock.format(next.time)} \u00B7 ${loc.name}",
                            maxLines = 1,
                            style = TextStyle(color = c.mutedP, fontSize = 13.sp),
                        )
                    }
                    if (wide) {
                        Spacer(GlanceModifier.width(14.dp))
                        TodayList(loc.lat, loc.lon, now, next, c, lang, GlanceModifier.width((size.width.value * 0.42f).dp).fillMaxHeight())
                    }
                }
            }
        }
    }

    private fun countdownViews(context: Context, next: PrayerTime, now: ZonedDateTime, c: WidgetColors, sizeSp: Float) =
        RemoteViews(context.packageName, R.layout.widget_countdown).apply {
            val base = SystemClock.elapsedRealtime() + Duration.between(now, next.time).toMillis()
            setChronometer(R.id.countdown, base, null, true)
            setChronometerCountDown(R.id.countdown, true)
            setTextColor(R.id.countdown, c.text.toArgb())
            setTextViewTextSize(R.id.countdown, TypedValue.COMPLEX_UNIT_SP, sizeSp)
        }
}

/** Today's five salat, the next one marked. Fills the right side of a wide next-prayer widget. */
@Composable
private fun TodayList(lat: Double, lon: Double, now: ZonedDateTime, next: PrayerTime, c: WidgetColors, lang: AppLang, modifier: GlanceModifier) {
    val today = PrayerCalculator.forDay(lat, lon, now.toLocalDate(), now.zone).filter { it.prayer.isSalat }
    Column(modifier, verticalAlignment = Alignment.CenterVertically) {
        today.forEach { p ->
            val isNext = p.prayer == next.prayer && p.time == next.time
            Row(
                GlanceModifier.fillMaxWidth().defaultWeight().cornerRadius(10.dp)
                    .background(if (isNext) c.highlight() else Color.Transparent)
                    .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                PrayerIcon(p.prayer, if (isNext) c.accent else c.muted, 14.dp)
                Spacer(GlanceModifier.width(8.dp))
                Text(
                    p.prayer.label(lang),
                    maxLines = 1,
                    style = TextStyle(color = if (isNext) c.textP else c.mutedP, fontSize = 12.sp, fontWeight = if (isNext) FontWeight.Medium else FontWeight.Normal),
                    modifier = GlanceModifier.defaultWeight(),
                )
                Text(
                    clock.format(p.time),
                    style = TextStyle(color = if (isNext) c.textP else c.mutedP, fontSize = 12.sp, fontWeight = if (isNext) FontWeight.Medium else FontWeight.Normal),
                )
            }
        }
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
            WidgetFrame(c, openApp(context, MainActivity.TAB_SALAT), padding = 6) {
                if (loc == null) return@WidgetFrame Box(GlanceModifier.padding(8.dp)) { NoLocation(c, lang) }
                val now = ZonedDateTime.now()
                val (current, next) = PrayerCalculator.currentAndNext(loc.lat, loc.lon, now)
                val size = LocalSize.current
                val wide = size.width >= 300.dp
                val showIcons = size.height >= 76.dp
                // Wide: all five salat of today. Narrow: the next three, rolling into tomorrow.
                val today = PrayerCalculator.forDay(loc.lat, loc.lon, now.toLocalDate(), now.zone).filter { it.prayer.isSalat }
                val tomorrow = PrayerCalculator.forDay(loc.lat, loc.lon, now.toLocalDate().plusDays(1), now.zone).filter { it.prayer.isSalat }
                val shown = if (wide) today else (today + tomorrow).filter { !it.time.isBefore(current?.time ?: next.time) }.take(3)
                // "Now" is the salat in progress; before today's Subuh it is the coming Subuh.
                val marked = current ?: next
                val timeSize = (size.height.value * 0.2f).coerceIn(15f, 24f)

                Row(GlanceModifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                    shown.forEach { p ->
                        val isNow = p.prayer == marked.prayer && p.time == marked.time
                        Column(
                            GlanceModifier.defaultWeight().fillMaxHeight().cornerRadius(16.dp)
                                .background(if (isNow) c.highlight() else Color.Transparent),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (showIcons) {
                                PrayerIcon(p.prayer, if (isNow) c.accent else c.muted, 22.dp)
                                Spacer(GlanceModifier.height(6.dp))
                            }
                            Text(
                                p.prayer.label(lang),
                                maxLines = 1,
                                style = TextStyle(color = if (isNow) c.textP else c.mutedP, fontSize = 12.sp, fontWeight = FontWeight.Medium),
                            )
                            Text(
                                clock.format(p.time),
                                style = TextStyle(
                                    color = c.textP,
                                    fontSize = timeSize.sp,
                                    fontWeight = if (isNow) FontWeight.Medium else FontWeight.Normal,
                                    fontFamily = if (isNow) null else Light,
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
