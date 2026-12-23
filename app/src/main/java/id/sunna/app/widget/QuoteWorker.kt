package id.sunna.app.widget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.util.Log
import androidx.glance.appwidget.updateAll
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import id.sunna.app.ai.Assistant
import id.sunna.app.data.SettingsRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first
import java.util.concurrent.TimeUnit

/** Has the assistant write the next batch of lines for the quote widget, when online. Old lines stay until it succeeds. */
class QuoteWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val repo = SettingsRepository(applicationContext)
        if (!repo.quotesStale()) return Result.success()
        val focus = repo.focus.first()
        return try {
            val quotes = Assistant.writeQuotes(focus, repo.focusNote.first(), repo.lastQuotes())
            repo.setReminders(quotes.id, quotes.en, focus)
            QuoteWidget().updateAll(applicationContext)
            Result.success()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w("SunnaQuotes", "writing quotes failed", e)
            // The next widget refresh (at the latest the next salat) queues it again.
            if (runAttemptCount < 3) Result.retry() else Result.failure()
        }
    }

    companion object {
        /** Nothing is requested unless the quote widget is on the home screen. */
        suspend fun enqueueIfNeeded(context: Context) {
            val placed = AppWidgetManager.getInstance(context)
                .getAppWidgetIds(ComponentName(context, QuoteWidgetReceiver::class.java)).isNotEmpty()
            if (!placed || !Assistant.available(context) || !SettingsRepository(context).quotesStale()) return
            val request = OneTimeWorkRequestBuilder<QuoteWorker>()
                .setConstraints(Constraints(requiredNetworkType = NetworkType.CONNECTED))
                .setInitialDelay(10, TimeUnit.SECONDS) // lets a few focus taps in Settings settle into one request
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 1, TimeUnit.MINUTES)
                .build()
            WorkManager.getInstance(context).enqueueUniqueWork("quotes", ExistingWorkPolicy.KEEP, request)
        }
    }
}
