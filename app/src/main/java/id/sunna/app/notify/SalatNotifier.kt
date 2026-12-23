package id.sunna.app.notify

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.ContentResolver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import id.sunna.app.MainActivity
import id.sunna.app.R
import id.sunna.app.data.AppLang
import id.sunna.app.data.LocationRepository
import id.sunna.app.data.Prayer
import id.sunna.app.data.PrayerCalculator
import id.sunna.app.data.SalatSound
import id.sunna.app.data.SettingsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter

/**
 * One alarm at a time: the next salat. When it fires we post a short notification with the
 * chosen sound (res/raw/salat_*, made by tools/make_salat_sound.py) and arm the one after it.
 * Everything is computed on the phone; nothing is sent anywhere.
 */
object SalatNotifier {
    // A channel's sound can't change after creation, so every sound and volume has its own channel.
    // Bump the version if the sound files change.
    private const val CHANNEL_PREFIX = "salat_"
    private const val CHANNEL_VERSION = "v3"
    private const val REQUEST = 4100
    private const val NOTIF_ID = 4101
    const val EXTRA_PRAYER = "prayer"
    const val EXTRA_AT = "at"

    private fun channelId(sound: SalatSound, level: Int) =
        CHANNEL_PREFIX + CHANNEL_VERSION + "_" + if (sound == SalatSound.BIASA) "biasa" else level

    private fun soundUri(context: Context, sound: SalatSound, level: Int): Uri {
        if (sound == SalatSound.BIASA) return Settings.System.DEFAULT_NOTIFICATION_URI
        val file = when (level) {
            1 -> R.raw.salat_1
            2 -> R.raw.salat_2
            3 -> R.raw.salat_3
            4 -> R.raw.salat_4
            else -> R.raw.salat_5
        }
        return Uri.parse("${ContentResolver.SCHEME_ANDROID_RESOURCE}://${context.packageName}/$file")
    }

    /** Creates the channel for the chosen sound and removes the others, so Android's settings list just one. */
    fun ensureChannel(context: Context, lang: AppLang, sound: SalatSound, level: Int): String {
        val id = channelId(sound, level)
        val channel = NotificationChannel(id, lang.t("Waktu salat", "Prayer times"), NotificationManager.IMPORTANCE_HIGH).apply {
            description = lang.t("Pemberitahuan saat masuk waktu salat", "A notice when each prayer time begins")
            setSound(
                soundUri(context, sound, level),
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build(),
            )
            enableVibration(true)
        }
        context.getSystemService(NotificationManager::class.java).apply {
            createNotificationChannel(channel)
            notificationChannels.filter { it.id.startsWith(CHANNEL_PREFIX) && it.id != id }.forEach { deleteNotificationChannel(it.id) }
        }
        return id
    }

    fun canPost(context: Context) = Build.VERSION.SDK_INT < 33 ||
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    fun canBeExact(context: Context) = Build.VERSION.SDK_INT < 31 ||
        context.getSystemService(AlarmManager::class.java).canScheduleExactAlarms()

    /** One slot per prayer, so arming the next one never replaces an inexact alarm still waiting to be delivered. */
    private fun pending(context: Context, prayer: Prayer, at: Long = 0): PendingIntent {
        val intent = Intent(context, SalatAlarmReceiver::class.java)
            .putExtra(EXTRA_PRAYER, prayer.name)
            .putExtra(EXTRA_AT, at)
        return PendingIntent.getBroadcast(context, REQUEST + prayer.ordinal, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    }

    /** Arms (or clears) the alarm for the next salat. Safe to call often. */
    suspend fun scheduleNext(context: Context, now: ZonedDateTime = ZonedDateTime.now()) {
        val alarms = context.getSystemService(AlarmManager::class.java)
        val enabled = SettingsRepository(context).salatNotif.first()
        val loc = LocationRepository(context).location.first()
        if (!enabled || loc == null) {
            Prayer.entries.forEach { alarms.cancel(pending(context, it)) }
            return
        }
        val (current, next) = PrayerCalculator.currentAndNext(loc.lat, loc.lon, now)
        // The current prayer's alarm may still be on its way; leave it alone for a while.
        val waiting = current?.takeIf { it.time.isAfter(now.minusMinutes(20)) }?.prayer
        Prayer.entries.filter { it != waiting && it != next.prayer }.forEach { alarms.cancel(pending(context, it)) }
        val at = next.time.toInstant().toEpochMilli()
        val pi = pending(context, next.prayer, at)
        if (canBeExact(context)) {
            alarms.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
        } else {
            // Without the exact-alarm permission the system may deliver it a few minutes late.
            alarms.setWindow(AlarmManager.RTC_WAKEUP, at, 5 * 60_000L, pi)
        }
    }

    fun show(
        context: Context, prayer: Prayer, at: ZonedDateTime, place: String?, lang: AppLang,
        sound: SalatSound, level: Int, test: Boolean = false,
    ) {
        if (!canPost(context)) return
        val channel = ensureChannel(context, lang, sound, level)
        val open = PendingIntent.getActivity(
            context, NOTIF_ID,
            Intent(context, MainActivity::class.java)
                .putExtra(MainActivity.EXTRA_TAB, MainActivity.TAB_SALAT)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val name = prayer.label(lang)
        val time = at.format(DateTimeFormatter.ofPattern("HH:mm"))
        val title = if (test) lang.t("Contoh notifikasi", "Sample notification") else lang.t("Waktu $name", "$name time")
        val body = lang.t("Sudah masuk waktu salat $name", "It's time for $name prayer") + " · $time" +
            (place?.let { " · $it" } ?: "")
        val n = NotificationCompat.Builder(context, channel)
            .setSmallIcon(iconFor(prayer))
            .setContentTitle(title)
            .setContentText(body)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(open)
            .build()
        try {
            NotificationManagerCompat.from(context).notify(NOTIF_ID, n)
        } catch (_: SecurityException) {
            // Permission revoked between the check and the post.
        }
    }

    private fun iconFor(p: Prayer) = when (p) {
        Prayer.SUBUH, Prayer.IMSAK -> R.drawable.ic_prayer_subuh
        Prayer.DZUHUR, Prayer.TERBIT -> R.drawable.ic_prayer_dzuhur
        Prayer.ASHAR -> R.drawable.ic_prayer_ashar
        Prayer.MAGHRIB -> R.drawable.ic_prayer_maghrib
        Prayer.ISYA -> R.drawable.ic_prayer_isya
    }
}

class SalatAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val app = context.applicationContext
        val prayer = intent.getStringExtra(SalatNotifier.EXTRA_PRAYER)?.let { runCatching { Prayer.valueOf(it) }.getOrNull() }
        val at = intent.getLongExtra(SalatNotifier.EXTRA_AT, 0L)
        val done = goAsync()
        CoroutineScope(Dispatchers.Default).launch {
            try {
                val repo = SettingsRepository(app)
                // Skip stale alarms (e.g. delivered long after the phone was off).
                val fresh = at > 0 && System.currentTimeMillis() - at < 30 * 60_000L
                if (prayer != null && fresh && repo.salatNotif.first()) {
                    val loc = LocationRepository(app).location.first()
                    val time = java.time.Instant.ofEpochMilli(at).atZone(java.time.ZoneId.systemDefault())
                    SalatNotifier.show(app, prayer, time, loc?.name, repo.appLang.first(), repo.salatSound.first(), repo.salatLevel.first())
                }
                // A minute past this one so "next" is the following salat.
                SalatNotifier.scheduleNext(app, ZonedDateTime.now().plusMinutes(1))
            } finally {
                done.finish()
            }
        }
    }
}
