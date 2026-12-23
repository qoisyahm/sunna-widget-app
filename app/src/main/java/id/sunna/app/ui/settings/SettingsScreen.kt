package id.sunna.app.ui.settings

import id.sunna.app.data.Prayer
import id.sunna.app.notify.SalatNotifier
import android.os.Build
import android.net.Uri
import android.content.Intent
import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.sunna.app.BuildConfig
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import kotlin.math.roundToInt
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.ui.semantics.Role
import androidx.compose.runtime.saveable.rememberSaveable
import id.sunna.app.data.AppTheme
import id.sunna.app.data.ArabicFontChoice
import id.sunna.app.data.AyahRepository
import id.sunna.app.ui.theme.family
import id.sunna.app.ui.theme.Motion
import id.sunna.app.ui.theme.pressScale
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.runtime.produceState
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDate
import id.sunna.app.data.AyahSize
import id.sunna.app.data.LocationRepository
import id.sunna.app.data.PrayerCalculator
import id.sunna.app.data.AppLang
import id.sunna.app.ui.LocalLang
import id.sunna.app.ui.tr
import id.sunna.app.data.SalatSound
import id.sunna.app.data.SALAT_LEVELS
import id.sunna.app.data.SALAT_LEVEL_DEFAULT
import id.sunna.app.data.SettingsRepository
import id.sunna.app.ui.home.WidgetSection
import id.sunna.app.ui.focus.FocusPicker
import id.sunna.app.ui.salat.CityPicker
import id.sunna.app.ui.salat.PrayerViewModel
import id.sunna.app.widget.WidgetUpdater
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(prayerVm: PrayerViewModel, onBack: () -> Unit, openSources: () -> Unit) {
    val context = LocalContext.current
    val repo = remember { SettingsRepository(context) }
    val scope = rememberCoroutineScope()
    val appTheme by repo.appTheme.collectAsState(AppTheme.SISTEM)
    val ayahSize by repo.ayahSize.collectAsState(AyahSize.SEDANG)
    val arabicFont by repo.arabicFont.collectAsState(ArabicFontChoice.SCHEHERAZADE_NEW)
    val goals by repo.goals.collectAsState(id.sunna.app.data.DailyGoals(0, 10, 0, 100, 0))
    val focus by repo.focus.collectAsState(emptyList())
    val lang = LocalLang.current
    val location by remember { LocationRepository(context).location }.collectAsState(null)
    var picking by remember { mutableStateOf(false) }
    val askPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) prayerVm.useDeviceLocation()
    }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(tr("PENGATURAN", "SETTINGS"), style = MaterialTheme.typography.labelLarge.copy(letterSpacing = 6.sp), modifier = Modifier.weight(1f))
            TextButton(onClick = onBack) { Text(tr("Tutup", "Close"), color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }

        WidgetSection()

        Section(tr("TAMPILAN", "DISPLAY"))
        Options(tr("Bahasa", "Language"), AppLang.entries, lang, { it.label }) {
            scope.launch { repo.setAppLang(it); WidgetUpdater.refreshNow(context) }
        }
        Options(tr("Tema app", "App theme"), AppTheme.entries, appTheme, { lang.t(it.label, it.en) }) { scope.launch { repo.setAppTheme(it) } }
        Options(tr("Ukuran teks ayat", "Verse text size"), AyahSize.entries, ayahSize, { lang.t(it.label, it.en) }) { scope.launch { repo.setAyahSize(it) } }
        ArabicFontPicker(arabicFont) { scope.launch { repo.setArabicFont(it) } }

        Section(tr("FOKUS AYAT · MAKS. 3", "VERSE FOCUS · UP TO 3"))
        FocusPicker(focus, { scope.launch { repo.setFocus(it); WidgetUpdater.refreshNow(context) } })

        Section(tr("TARGET HARIAN", "DAILY GOALS"))
        Options(tr("Baca Quran (ayat)", "Quran (verses)"), listOf(5, 10, 20, 50), goals.readGoal, { "$it" }) {
            scope.launch { repo.setReadGoal(it); WidgetUpdater.refreshNow(context) }
        }
        Options(tr("Dzikir (kali)", "Dhikr (count)"), listOf(33, 100, 300, 1000), goals.dhikrGoal, { "$it" }) {
            scope.launch { repo.setDhikrGoal(it); WidgetUpdater.refreshNow(context) }
        }

        Section(tr("JADWAL SALAT", "PRAYER TIMES"))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(tr("Lokasi", "Location"), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(location?.name ?: tr("Belum diatur", "Not set"), style = MaterialTheme.typography.bodyLarge)
            }
            TextButton(onClick = { picking = true }) { Text(tr("Ganti", "Change"), color = MaterialTheme.colorScheme.secondary) }
        }
        SalatNotifSetting(hasLocation = location != null)
        Column {
            Text(tr("Metode hitung", "Calculation method"), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(PrayerCalculator.methodLabel(lang), style = MaterialTheme.typography.bodyLarge)
        }

        Section(tr("TENTANG", "ABOUT"))
        Row(
            Modifier
                .fillMaxWidth()
                .clickable(onClick = openSources)
                .padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(tr("Sumber data dan lisensi", "Data sources and licenses"), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
            Text(tr("Lihat", "View"), color = MaterialTheme.colorScheme.secondary, style = MaterialTheme.typography.labelLarge)
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outline)
        Text(
            "SUNNA ${BuildConfig.VERSION_NAME}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(16.dp))
    }

    if (picking) CityPicker(
        onDismiss = { picking = false },
        onUseDevice = { picking = false; askPermission.launch(Manifest.permission.ACCESS_COARSE_LOCATION) },
    ) { prayerVm.chooseCity(it); picking = false }
}

/** Each font shows the start of today's ayah, so the choice is made on real dataset text. */
@Composable
private fun ArabicFontPicker(selected: ArabicFontChoice, onPick: (ArabicFontChoice) -> Unit) {
    val context = LocalContext.current
    var open by rememberSaveable { mutableStateOf(false) }
    val sample by produceState("") {
        value = withContext(Dispatchers.IO) { AyahRepository(context).ayahFor(LocalDate.now()).arabic }
    }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(tr("Font Arab", "Arabic font"), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
            TextButton(onClick = { open = !open }) {
                Text(if (open) tr("Tutup", "Close") else tr("Ganti", "Change"), color = MaterialTheme.colorScheme.secondary)
            }
        }
        // Closed, only the font in use is shown; six previews would push everything else off the screen.
        (if (open) ArabicFontChoice.entries else listOf(selected)).forEach { f ->
            val on = f == selected
            val interaction = remember { MutableInteractionSource() }
            val border by animateColorAsState(if (on) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outline, label = "font")
            Surface(
                onClick = { if (open) onPick(f); open = !open },
                interactionSource = interaction,
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(1.dp, border),
                modifier = Modifier.fillMaxWidth().pressScale(interaction),
            ) {
                Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            f.label,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (on) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f),
                        )
                        AnimatedVisibility(on && open, enter = fadeIn() + scaleIn(Motion.snappy(), 0.6f), exit = fadeOut()) {
                            Text(tr("Dipakai", "In use"), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.tertiary)
                        }
                    }
                    if (!f.complete) Text(
                        tr("Sebagian tanda waqaf tidak didukung", "Some Quran marks aren't supported"),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        sample,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = TextStyle(
                            fontFamily = f.family(),
                            fontSize = 22.sp,
                            textDirection = TextDirection.Rtl,
                            color = MaterialTheme.colorScheme.onSurface,
                        ),
                        modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                    )
                }
            }
        }
    }
}

/** On/off for the prayer-time chime, plus the two Android permissions it leans on. */
@Composable
private fun SalatNotifSetting(hasLocation: Boolean) {
    val context = LocalContext.current
    val repo = remember { SettingsRepository(context) }
    val scope = rememberCoroutineScope()
    val lang = LocalLang.current
    val on by repo.salatNotif.collectAsState(false)
    val sound by repo.salatSound.collectAsState(SalatSound.SUNNA)
    val level by repo.salatLevel.collectAsState(SALAT_LEVEL_DEFAULT)
    val play: (SalatSound, Int) -> Unit = { s, v ->
        SalatNotifier.show(context, Prayer.DZUHUR, java.time.ZonedDateTime.now(), null, lang, s, v, test = true)
    }
    // Re-read the permissions when coming back from the system screens.
    var resumed by remember { mutableStateOf(0) }
    androidx.lifecycle.compose.LifecycleEventEffect(androidx.lifecycle.Lifecycle.Event.ON_RESUME) { resumed++ }
    val exact = remember(resumed, on) { SalatNotifier.canBeExact(context) }
    val enable: () -> Unit = {
        scope.launch {
            repo.setSalatNotif(true)
            SalatNotifier.ensureChannel(context, lang, sound, level)
            WidgetUpdater.refreshNow(context)
        }
    }
    val askNotif = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted -> if (granted) enable() }

    val label = tr("Notifikasi waktu salat", "Prayer time notifications")
    val toggle: (Boolean) -> Unit = { want ->
        if (!want) scope.launch { repo.setSalatNotif(false); WidgetUpdater.refreshNow(context) }
        else if (SalatNotifier.canPost(context)) enable()
        else askNotif.launch(Manifest.permission.POST_NOTIFICATIONS)
    }
    Column {
        Row(
            Modifier.fillMaxWidth().toggleable(on, role = Role.Switch, onValueChange = toggle),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
            Switch(
                checked = on,
                onCheckedChange = null, // the whole row is the switch
                colors = SwitchDefaults.colors(
                    checkedThumbColor = MaterialTheme.colorScheme.background,
                    checkedTrackColor = MaterialTheme.colorScheme.secondary,
                    checkedBorderColor = MaterialTheme.colorScheme.secondary,
                    uncheckedThumbColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    uncheckedTrackColor = MaterialTheme.colorScheme.background,
                    uncheckedBorderColor = MaterialTheme.colorScheme.outline,
                ),
            )
        }
        AnimatedVisibility(on) {
            Column(Modifier.padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                if (!hasLocation) Text(
                    tr("Atur lokasi dulu supaya waktunya bisa dihitung.", "Set your location first so the times can be calculated."),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
                if (!exact && Build.VERSION.SDK_INT >= 31) Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        tr("Izinkan \"Alarm & pengingat\" supaya bunyinya tepat waktu.", "Allow \"Alarms & reminders\" so it rings on time."),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(onClick = {
                        context.startActivity(
                            Intent(android.provider.Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:${context.packageName}")),
                        )
                    }) { Text(tr("Izinkan", "Allow"), color = MaterialTheme.colorScheme.secondary) }
                }
                // Tapping an option plays it right away, also the one already chosen.
                Options(tr("Bunyi notifikasi", "Notification sound"), SalatSound.entries, sound, { lang.t(it.label, it.en) }) {
                    scope.launch { repo.setSalatSound(it) }
                    play(it, level)
                }
                if (sound == SalatSound.SUNNA) VolumeSlider(level) {
                    scope.launch { repo.setSalatLevel(it) }
                    play(sound, it)
                }
            }
        }
    }
}

/** Saves and plays only when the finger lifts, not at every step along the way. */
@Composable
private fun VolumeSlider(level: Int, onPick: (Int) -> Unit) {
    var drag by remember(level) { mutableFloatStateOf(level.toFloat()) }
    val label = tr("Volume", "Volume")
    Column {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Slider(
            value = drag,
            onValueChange = { drag = it },
            onValueChangeFinished = { onPick(drag.roundToInt()) },
            valueRange = SALAT_LEVELS.first.toFloat()..SALAT_LEVELS.last.toFloat(),
            steps = SALAT_LEVELS.count() - 2,
            colors = SliderDefaults.colors(
                thumbColor = MaterialTheme.colorScheme.secondary,
                activeTrackColor = MaterialTheme.colorScheme.secondary,
                inactiveTrackColor = MaterialTheme.colorScheme.outline,
                activeTickColor = MaterialTheme.colorScheme.background,
                inactiveTickColor = MaterialTheme.colorScheme.onSurfaceVariant,
            ),
            modifier = Modifier.semantics { contentDescription = label },
        )
        Row {
            Text(tr("Pelan", "Soft"), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
            Text(tr("Keras", "Loud"), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun Section(title: String) {
    Text(title, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary, modifier = Modifier.padding(top = 16.dp))
}

@Composable
fun <T> Options(label: String, items: List<T>, selected: T, name: (T) -> String, onPick: (T) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items.forEach { item ->
                val on = item == selected
                val interaction = remember { MutableInteractionSource() }
                val border by animateColorAsState(if (on) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outline, label = "opt")
                val text by animateColorAsState(if (on) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant, label = "optText")
                OutlinedButton(
                    onClick = { onPick(item) },
                    interactionSource = interaction,
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 8.dp),
                    border = BorderStroke(1.dp, border),
                    modifier = Modifier.weight(1f).pressScale(interaction, 0.94f),
                ) {
                    Text(
                        name(item),
                        maxLines = 1,
                        color = text,
                    )
                }
            }
        }
    }
}
