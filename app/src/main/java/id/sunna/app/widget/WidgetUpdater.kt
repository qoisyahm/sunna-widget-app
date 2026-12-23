package id.sunna.app.widget

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.glance.appwidget.updateAll
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import id.sunna.app.data.LocationRepository
import id.sunna.app.data.PrayerCalculator
import id.sunna.app.data.SettingsRepository
import id.sunna.app.notify.SalatNotifier
import kotlinx.coroutines.flow.first
import java.time.Duration
import java.time.ZonedDateTime
import java.util.concurrent.TimeUnit

/**
 * One chained job: redraw every widget, then sleep until the next event,
 * which is either midnight (new ayah) or the next salat time (new countdown).
 */
object WidgetUpdater {
    private const val WORK = "widget-refresh"

    /** Redraw now and reschedule. Call after anything the widgets show changes (location, theme, clock). */
    fun refreshNow(context: Context) = enqueue(context, Duration.ZERO)

    /** Make sure the chain exists without redrawing early. */
    fun schedule(context: Context) = refreshNow(context)

    internal fun enqueue(context: Context, delay: Duration) {
        val request = OneTimeWorkRequestBuilder<WidgetRefreshWorker>()
            .setInitialDelay(delay.toMillis().coerceAtLeast(0), TimeUnit.MILLISECONDS)
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork(WORK, ExistingWorkPolicy.REPLACE, request)
    }

    suspend fun redrawAll(context: Context) {
        SettingsRepository(context).touchWidgets()
        AyahWidget().updateAll(context)
        NextPrayerWidget().updateAll(context)
        SchedulePrayerWidget().updateAll(context)
        TasbihWidget().updateAll(context)
        QuoteWidget().updateAll(context)
        GoalsWidget().updateAll(context)
    }

    suspend fun delayToNextEvent(context: Context, now: ZonedDateTime = ZonedDateTime.now()): Duration {
        val midnight = now.toLocalDate().plusDays(1).atStartOfDay(now.zone)
        val loc = LocationRepository(context).location.first()
        val nextSalat = loc?.let { PrayerCalculator.currentAndNext(it.lat, it.lon, now).second.time }
        val target = listOfNotNull(midnight, nextSalat).min()
        // A few seconds late so "now" is safely past the boundary when the worker runs.
        return Duration.between(now, target).plusSeconds(5)
    }
}

class WidgetRefreshWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        WidgetUpdater.redrawAll(applicationContext)
        // Same moments that move the widgets (salat times, midnight, location or clock change) re-arm the alarm.
        SalatNotifier.scheduleNext(applicationContext)
        QuoteWorker.enqueueIfNeeded(applicationContext)
        WidgetUpdater.enqueue(applicationContext, WidgetUpdater.delayToNextEvent(applicationContext))
        return Result.success()
    }
}

/** Manual clock or timezone change: the scheduled delay is now wrong, so redraw and reschedule. */
class TimeChangeReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        // Only the protected system broadcasts registered in the manifest. Alarms are cleared on reboot.
        if (intent.action == Intent.ACTION_TIME_CHANGED || intent.action == Intent.ACTION_TIMEZONE_CHANGED ||
            intent.action == Intent.ACTION_BOOT_COMPLETED || intent.action == Intent.ACTION_MY_PACKAGE_REPLACED ||
            intent.action == "android.app.action.SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED"
        ) {
            WidgetUpdater.refreshNow(context)
        }
    }
}
