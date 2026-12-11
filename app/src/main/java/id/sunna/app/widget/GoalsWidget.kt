package id.sunna.app.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.ColorFilter
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalSize
import androidx.glance.action.Action
import androidx.glance.action.ActionParameters
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.LinearProgressIndicator
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.ColumnScope
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextDecoration
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import id.sunna.app.MainActivity
import id.sunna.app.R
import id.sunna.app.data.SettingsRepository
import id.sunna.app.data.appLang
import id.sunna.app.data.goals
import id.sunna.app.data.widgetTheme

/** Today's goals: Quran reading and dhikr fill on their own, salat is ticked by tapping its row. */
class GoalsWidget : GlanceAppWidget() {
    override val sizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val initial = initialPrefs(context)
        provideContent {
            val prefs = rememberPrefs(context, initial)
            val c = prefs.widgetTheme().colors()
            val g = prefs.goals()
            val lang = prefs.appLang()
            // Rows only show when they fit: three from about 4x2, two when shorter.
            val rows = if (LocalSize.current.height >= 170.dp) 3 else 2

            WidgetFrame(c, openApp(context, MainActivity.TAB_BERANDA), padding = 12) {
                Column(GlanceModifier.fillMaxSize()) {
                    Text(
                        lang.t("Target hari ini", "Today's goals"),
                        style = TextStyle(color = c.textP, fontSize = 15.sp, fontWeight = FontWeight.Medium),
                        modifier = GlanceModifier.padding(start = 4.dp, bottom = 8.dp),
                    )
                    GoalRow(
                        c, lang.t("Baca ${g.readGoal} ayat Quran", "Read ${g.readGoal} verses of Quran"),
                        g.readToday, g.readGoal, openApp(context, MainActivity.TAB_CONTINUE),
                    )
                    Spacer(GlanceModifier.height(6.dp))
                    GoalRow(
                        c, lang.t("Salat 5 waktu", "Five daily prayers"),
                        g.salatDone, 5, actionRunCallback<TickSalat>(),
                    )
                    if (rows == 3) {
                        Spacer(GlanceModifier.height(6.dp))
                        GoalRow(
                            c, lang.t("Dzikir ${g.dhikrGoal}×", "Dhikr ${g.dhikrGoal}×"),
                            g.dhikrToday, g.dhikrGoal, openApp(context, MainActivity.TAB_TASBIH),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ColumnScope.GoalRow(c: WidgetColors, title: String, value: Int, goal: Int, onClick: Action) {
    val done = value >= goal
    // A faint panel inside the widget, like the app's goal cards.
    val panel = c.text.copy(alpha = 0.07f)
    Row(
        GlanceModifier.fillMaxWidth().defaultWeight().cornerRadius(14.dp).background(panel)
            .padding(horizontal = 14.dp).clickable(onClick),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(GlanceModifier.defaultWeight()) {
            Text(
                title,
                maxLines = 1,
                style = TextStyle(
                    color = if (done) c.mutedP else c.textP,
                    fontSize = 14.sp,
                    textDecoration = if (done) TextDecoration.LineThrough else TextDecoration.None,
                ),
            )
            Spacer(GlanceModifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                LinearProgressIndicator(
                    progress = (value.toFloat() / goal).coerceIn(0f, 1f),
                    color = c.accentP,
                    backgroundColor = ColorProvider(c.text.copy(alpha = 0.15f)),
                    modifier = GlanceModifier.width(90.dp).height(5.dp).cornerRadius(3.dp),
                )
                Spacer(GlanceModifier.width(10.dp))
                Text("${value.coerceAtMost(goal)}/$goal", style = TextStyle(color = c.textP, fontSize = 12.sp))
            }
        }
        Image(
            ImageProvider(if (done) R.drawable.ic_check_on else R.drawable.ic_check_off),
            contentDescription = null,
            colorFilter = ColorFilter.tint(if (done) c.accentP else c.mutedP),
            modifier = GlanceModifier.size(24.dp),
        )
    }
}

class TickSalat : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        SettingsRepository(context).tickSalat()
        GoalsWidget().update(context, glanceId)
    }
}

class GoalsWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget = GoalsWidget()
    override fun onEnabled(context: Context) = WidgetUpdater.schedule(context)
}
