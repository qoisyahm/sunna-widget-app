package id.sunna.app.ui.settings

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
import id.sunna.app.data.SettingsRepository
import id.sunna.app.ui.home.WidgetSection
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

        Section(tr("TAMPILAN", "DISPLAY"))
        Options(tr("Bahasa", "Language"), AppLang.entries, lang, { it.label }) {
            scope.launch { repo.setAppLang(it); WidgetUpdater.refreshNow(context) }
        }
        Options(tr("Tema app", "App theme"), AppTheme.entries, appTheme, { lang.t(it.label, it.en) }) { scope.launch { repo.setAppTheme(it) } }
        Options(tr("Ukuran teks ayat", "Verse text size"), AyahSize.entries, ayahSize, { lang.t(it.label, it.en) }) { scope.launch { repo.setAyahSize(it) } }
        ArabicFontPicker(arabicFont) { scope.launch { repo.setArabicFont(it) } }

        Section(tr("TARGET HARIAN", "DAILY GOALS"))
        Options(tr("Baca Quran (ayat per hari)", "Quran reading (verses a day)"), listOf(5, 10, 20, 50), goals.readGoal, { "$it" }) {
            scope.launch { repo.setReadGoal(it); WidgetUpdater.refreshNow(context) }
        }
        Options(tr("Dzikir (hitungan tasbih per hari)", "Dhikr (tasbih count a day)"), listOf(33, 100, 300, 1000), goals.dhikrGoal, { "$it" }) {
            scope.launch { repo.setDhikrGoal(it); WidgetUpdater.refreshNow(context) }
        }

        Spacer(Modifier.height(8.dp))
        WidgetSection()

        Spacer(Modifier.height(8.dp))
        Section(tr("JADWAL SALAT", "PRAYER TIMES"))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(tr("Lokasi", "Location"), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(location?.name ?: tr("Belum diatur", "Not set"), style = MaterialTheme.typography.bodyLarge)
            }
            TextButton(onClick = { picking = true }) { Text(tr("Ganti", "Change"), color = MaterialTheme.colorScheme.secondary) }
        }
        Column {
            Text(tr("Metode hitung", "Calculation method"), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(PrayerCalculator.methodLabel(lang), style = MaterialTheme.typography.bodyLarge)
            Text(
                tr("Ashar mazhab Syafi'i, ihtiyat 2 menit, Imsak 10 menit sebelum Subuh.", "Asr per the Shafi'i school, 2-minute ihtiyat, Imsak 10 minutes before Fajr."),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        Spacer(Modifier.height(8.dp))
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
            "SUNNA ${BuildConfig.VERSION_NAME}. " + tr(
                "Tanpa akun, tanpa iklan, tanpa pelacakan. Semua dihitung di HP-mu.",
                "No account, no ads, no tracking. Everything is calculated on your phone.",
            ),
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
    val sample by produceState("") {
        value = withContext(Dispatchers.IO) { AyahRepository(context).ayahFor(LocalDate.now()).arabic }
    }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(tr("Font Arab", "Arabic font"), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        ArabicFontChoice.entries.forEach { f ->
            val on = f == selected
            val interaction = remember { MutableInteractionSource() }
            val border by animateColorAsState(if (on) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outline, label = "font")
            Surface(
                onClick = { onPick(f) },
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
                        AnimatedVisibility(on, enter = fadeIn() + scaleIn(Motion.snappy(), 0.6f), exit = fadeOut()) {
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

@Composable
private fun Section(title: String) {
    Text(title, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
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
