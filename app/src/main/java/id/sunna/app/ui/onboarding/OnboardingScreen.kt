package id.sunna.app.ui.onboarding

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import id.sunna.app.data.AppLang
import id.sunna.app.data.SettingsRepository
import id.sunna.app.ui.LocalLang
import id.sunna.app.ui.tr
import id.sunna.app.ui.theme.HeroPhotos
import id.sunna.app.ui.theme.PhotoCard
import id.sunna.app.ui.home.WidgetPinList
import id.sunna.app.ui.home.WidgetThemeOptions
import id.sunna.app.ui.salat.LocationSetupCard
import id.sunna.app.ui.salat.PrayerState
import id.sunna.app.ui.salat.PrayerViewModel

private data class Slide(val title: Pair<String, String>, val body: Pair<String, String>)

private val slides = listOf(
    Slide(
        "Satu ayat untuk hari ini" to "One ayah for today",
        "Tiap pukul 00.00 ada ayat baru, lengkap dengan terjemahan dan rujukan surahnya." to
            "Every day at 00.00 there's a new ayah, with its translation and surah reference.",
    ),
    Slide(
        "Jadwal salat dari lokasimu" to "Prayer times for where you are",
        "Dihitung langsung di HP dengan metode Kemenag RI, plus hitung mundur ke waktu salat berikutnya." to
            "Calculated on your phone with the Kemenag RI method, plus a countdown to the next prayer.",
    ),
    Slide(
        "Cukup lihat layar utama" to "Just look at your home screen",
        "Pasang widget sekali. Setelah itu ayat, jadwal salat, dan tasbih ada di home screen tanpa perlu buka app." to
            "Add the widgets once. After that the ayah, prayer times and tasbih live on your home screen, no need to open the app.",
    ),
)

private const val STEPS = 6 // 3 slides, location, widget theme, pin widgets

@Composable
fun OnboardingScreen(prayerVm: PrayerViewModel, onDone: () -> Unit) {
    var step by rememberSaveable { mutableIntStateOf(0) }
    val prayer by prayerVm.state.collectAsStateWithLifecycle()
    val hasLocation = prayer is PrayerState.Ready

    Column(
        Modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .padding(horizontal = 24.dp, vertical = 16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("SUNNA", style = MaterialTheme.typography.labelLarge.copy(letterSpacing = 6.sp), modifier = Modifier.weight(1f))
            LangSwitch()
            Spacer(Modifier.width(8.dp))
            Dots(step)
        }

        AnimatedContent(step, label = "step", modifier = Modifier.weight(1f)) { s ->
            Column(
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.Center,
            ) {
                when (s) {
                    in slides.indices -> {
                        PhotoCard(HeroPhotos[s], height = 300.dp) {}
                        Spacer(Modifier.height(28.dp))
                        Title(tr(slides[s].title.first, slides[s].title.second), tr(slides[s].body.first, slides[s].body.second))
                    }
                    3 -> {
                        Title(
                            tr("Lokasi untuk jadwal salat", "Location for prayer times"),
                            tr("Lokasi cuma dipakai untuk menghitung jadwal di HP dan tidak dikirim ke mana pun.", "Your location is only used to calculate prayer times on your phone. It is never sent anywhere."),
                        )
                        Spacer(Modifier.height(24.dp))
                        val p = prayer
                        if (p is PrayerState.Ready) {
                            Text("${tr("Lokasi", "Location")}: ${p.location.name}", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.secondary)
                        } else {
                            LocationSetupCard(prayerVm)
                        }
                    }
                    4 -> {
                        Title(
                            tr("Gaya widget", "Widget style"),
                            tr("Transparan menyatu dengan wallpaper. Terang dan Gelap pakai latar polos. Bisa diganti kapan saja di Pengaturan.", "Clear blends into your wallpaper. Light and Dark use a plain background. You can change this any time in Settings."),
                        )
                        Spacer(Modifier.height(24.dp))
                        WidgetThemeOptions()
                    }
                    else -> {
                        Title(
                            tr("Pasang widget", "Add widgets"),
                            tr("Pilih widget yang mau ditaruh di home screen. Bisa ditambah nanti dari Pengaturan.", "Pick the widgets you want on your home screen. You can add more later from Settings."),
                        )
                        Spacer(Modifier.height(24.dp))
                        WidgetPinList()
                    }
                }
            }
        }

        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            if (step > 0) TextButton(onClick = { step-- }) { Text(tr("Kembali", "Back"), color = MaterialTheme.colorScheme.onSurfaceVariant) }
            Spacer(Modifier.weight(1f))
            if (step == 3 && !hasLocation) {
                TextButton(onClick = { step++ }) { Text(tr("Nanti saja", "Later"), color = MaterialTheme.colorScheme.onSurfaceVariant) }
                Spacer(Modifier.width(8.dp))
            }
            Button(
                onClick = { if (step == STEPS - 1) onDone() else step++ },
                enabled = step != 3 || hasLocation,
            ) { Text(if (step == STEPS - 1) tr("Mulai", "Start") else tr("Lanjut", "Next")) }
        }
    }
}

/** Shows the other language, so a new user can switch before reading anything. */
@Composable
private fun LangSwitch() {
    val context = LocalContext.current
    val repo = remember { SettingsRepository(context) }
    val scope = rememberCoroutineScope()
    val other = if (LocalLang.current == AppLang.EN) AppLang.ID else AppLang.EN
    TextButton(onClick = { scope.launch { repo.setAppLang(other) } }) {
        Text(other.label, color = MaterialTheme.colorScheme.secondary)
    }
}

@Composable
private fun Title(title: String, body: String) {
    Text(title, style = MaterialTheme.typography.displaySmall)
    Spacer(Modifier.height(16.dp))
    Text(body, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
private fun Dots(step: Int) {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        repeat(STEPS) { i ->
            Box(
                Modifier
                    .size(if (i == step) 8.dp else 6.dp)
                    .background(
                        if (i == step) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.outline,
                        CircleShape,
                    ),
            )
        }
    }
}
