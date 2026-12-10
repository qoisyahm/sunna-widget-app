package id.sunna.app.widget

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.action.ActionParameters
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.provideContent
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.padding
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import id.sunna.app.data.SettingsRepository
import id.sunna.app.data.appLang
import id.sunna.app.data.tasbih
import id.sunna.app.data.widgetTheme

class TasbihWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val initial = initialPrefs(context)
        provideContent {
            val prefs = rememberPrefs(context, initial)
            val c = prefs.widgetTheme().colors()
            val t = prefs.tasbih()
            val lang = prefs.appLang()

            // The whole widget is the +1 button; long-press isn't available in widgets, so reset is a small text button.
            WidgetFrame(c, actionRunCallback<IncrementTasbih>(), padding = 14) {
                Column(GlanceModifier.fillMaxSize()) {
                    Row(GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "TASBIH",
                            style = TextStyle(color = c.mutedP, fontSize = 10.sp, fontWeight = FontWeight.Medium),
                            modifier = GlanceModifier.defaultWeight(),
                        )
                        Text(
                            "Reset",
                            style = TextStyle(color = c.mutedP, fontSize = 11.sp),
                            modifier = GlanceModifier.padding(start = 8.dp, bottom = 4.dp).clickable(actionRunCallback<ResetTasbih>()),
                        )
                    }
                    Spacer(GlanceModifier.defaultWeight())
                    Text(
                        "${t.count}",
                        style = TextStyle(color = c.textP, fontSize = 46.sp, fontFamily = Thin),
                    )
                    Text(
                        "${lang.t("putaran", "round")} ${t.count / t.target + 1} \u00B7 target ${t.target}",
                        style = TextStyle(color = c.accentP, fontSize = 11.sp, fontWeight = FontWeight.Medium),
                    )
                    Spacer(GlanceModifier.defaultWeight())
                    Text(
                        lang.t("Ketuk untuk +1", "Tap to +1"),
                        style = TextStyle(color = c.mutedP, fontSize = 10.sp),
                    )
                }
            }
        }
    }
}

class IncrementTasbih : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val t = SettingsRepository(context).incrementTasbih().tasbih()
        if (t.count % t.target == 0) vibrateOnce(context)
        TasbihWidget().update(context, glanceId)
    }
}

class ResetTasbih : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        SettingsRepository(context).resetTasbih()
        TasbihWidget().update(context, glanceId)
    }
}

fun vibrateOnce(context: Context) {
    val vibrator = if (Build.VERSION.SDK_INT >= 31) {
        context.getSystemService(VibratorManager::class.java).defaultVibrator
    } else {
        @Suppress("DEPRECATION") context.getSystemService(Vibrator::class.java)
    }
    vibrator.vibrate(VibrationEffect.createOneShot(120, VibrationEffect.DEFAULT_AMPLITUDE))
}

class TasbihWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget = TasbihWidget()
}
