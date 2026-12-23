package id.sunna.app.ui.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import id.sunna.app.R
import id.sunna.app.data.AyahSize
import id.sunna.app.data.SettingsRepository
import id.sunna.app.data.ReadingProgress
import id.sunna.app.data.QuranRepository
import id.sunna.app.ui.quran.ContinueCard
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import id.sunna.app.data.Ayah
import id.sunna.app.ui.salat.LocationSetupCard
import id.sunna.app.ui.salat.NextPrayerCard
import id.sunna.app.ui.salat.PrayerState
import id.sunna.app.ui.salat.PrayerViewModel
import id.sunna.app.data.ArabicFontChoice
import id.sunna.app.ui.theme.family
import androidx.compose.ui.text.font.FontFamily
import id.sunna.app.ui.theme.Label
import id.sunna.app.ui.theme.Panel
import id.sunna.app.ui.theme.Paper
import id.sunna.app.ui.theme.PhotoCard
import id.sunna.app.ui.theme.heroFor
import id.sunna.app.ui.theme.enter
import id.sunna.app.ui.theme.pressScale
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.wrapContentWidth
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import id.sunna.app.ui.LocalLang
import id.sunna.app.ui.tr

/** Long date in the app language, e.g. "Jumat, 11 Desember 2026". */
@Composable
fun longDate(date: LocalDate): String =
    DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", LocalLang.current.locale).format(date)

@Composable
fun HomeScreen(
    prayerVm: PrayerViewModel,
    openSalat: () -> Unit,
    openSettings: () -> Unit,
    openReader: (Int, Int) -> Unit,
    vm: HomeViewModel = viewModel(),
) {
    val context = LocalContext.current
    val ayahSize by remember { SettingsRepository(context).ayahSize }.collectAsState(AyahSize.SEDANG)
    val arabicFont by remember { SettingsRepository(context).arabicFont }.collectAsState(ArabicFontChoice.SCHEHERAZADE_NEW)
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { vm.refresh() }
    val state by vm.state.collectAsStateWithLifecycle()
    val prayer by prayerVm.state.collectAsStateWithLifecycle()
    val reading by remember { SettingsRepository(context).reading }.collectAsState(ReadingProgress(0, 0))

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp),
    ) {
        val userName by remember { SettingsRepository(context).userName }.collectAsState("")
        Header(openSettings, userName)
        Spacer(Modifier.height(16.dp))
        val photo = heroFor(state.date)
        val heroPress = remember { MutableInteractionSource() }
        when (val p = prayer) {
            is PrayerState.Ready -> NextPrayerCard(
                p, photo,
                Modifier
                    .enter()
                    .pressScale(heroPress)
                    .clickable(heroPress, indication = null, onClick = openSalat),
                height = 460.dp,
            ) {
                DateBlock(state.date, p.hijri)
            }
            else -> {
                PhotoCard(photo, Modifier.enter(), height = 360.dp) {
                    Column(Modifier.align(Alignment.BottomStart)) { DateBlock(state.date, null) }
                }
                if (p == PrayerState.NeedsLocation) {
                    Spacer(Modifier.height(12.dp))
                    LocationSetupCard(prayerVm)
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        val s = if (reading.surah > 0) reading.surah else 1
        StreakCard(state.date, Modifier.enter(80)) { openReader(s, reading.ayah.coerceAtLeast(1)) }
        Spacer(Modifier.height(12.dp))
        state.ayah?.let { Box(Modifier.enter(110)) { AyahCard(it, ayahSize.scale, arabicFont.family()) } }
        Spacer(Modifier.height(12.dp))
        ContinueCard(remember(s) { QuranRepository.surah(context, s) }, reading.ayah, Modifier.enter(160)) {
            openReader(s, reading.ayah.coerceAtLeast(1))
        }
        Spacer(Modifier.height(12.dp))
        GoalsCard(Modifier.enter(200))
        Spacer(Modifier.height(20.dp))
        Label(
            tr("Ayat berganti setiap pukul 00.00", "A new verse every day at 00.00"),
            modifier = Modifier.fillMaxWidth().wrapContentWidth(Alignment.CenterHorizontally).enter(220),
        )
        Spacer(Modifier.height(12.dp))
    }
}

@Composable
private fun Header(openSettings: () -> Unit, userName: String) {
    Row(Modifier.fillMaxWidth().padding(start = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text("SUNNA", style = MaterialTheme.typography.labelLarge.copy(letterSpacing = 6.sp))
            if (userName.isNotBlank()) {
                Text(
                    "Assalamu'alaikum, $userName",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        IconButton(onClick = openSettings) {
            Icon(painterResource(R.drawable.ic_settings), contentDescription = tr("Pengaturan", "Settings"))
        }
    }
}

/** Date over the photo; hijri as a small label when prayer data is ready. */
@Composable
private fun DateBlock(date: LocalDate, hijri: String?) {
    hijri?.let { Label(it, color = Paper.copy(alpha = 0.7f)) }
    Spacer(Modifier.height(6.dp))
    Text(longDate(date), style = MaterialTheme.typography.displaySmall)
    Spacer(Modifier.height(20.dp))
    HorizontalDivider(color = Paper.copy(alpha = 0.18f))
    Spacer(Modifier.height(16.dp))
}

@Composable
private fun AyahCard(ayah: Ayah, scale: Float, arabicFont: FontFamily) {
    Panel {
        Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Label(tr("Ayat hari ini", "Today's verse"), Modifier.weight(1f), color = MaterialTheme.colorScheme.tertiary)
                Text(
                    ayah.themeLabel(LocalLang.current),
                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.5.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                ayah.arabic,
                style = TextStyle(
                    fontFamily = arabicFont,
                    fontSize = 25.sp * scale,
                    lineHeight = 52.sp * scale,
                    textDirection = TextDirection.Rtl,
                    textAlign = TextAlign.Start,
                    color = MaterialTheme.colorScheme.onSurface,
                ),
                modifier = Modifier.fillMaxWidth(),
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outline)
            Text(
                ayah.translation(LocalLang.current),
                style = MaterialTheme.typography.titleMedium.let { it.copy(fontSize = it.fontSize * scale, lineHeight = it.lineHeight * scale) },
            )
            Text(
                ayah.reference,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
