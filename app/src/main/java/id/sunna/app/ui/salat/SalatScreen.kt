package id.sunna.app.ui.salat

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.ui.unit.Dp
import id.sunna.app.R
import id.sunna.app.ui.theme.Label
import id.sunna.app.ui.theme.Paper
import id.sunna.app.ui.theme.PhotoCard
import id.sunna.app.ui.theme.RollingText

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import id.sunna.app.data.PrayerCalculator
import id.sunna.app.data.PrayerTime
import java.time.Duration
import java.time.format.DateTimeFormatter
import id.sunna.app.ui.LocalLang
import id.sunna.app.ui.home.longDate
import id.sunna.app.ui.tr

private val clockFormat = DateTimeFormatter.ofPattern("HH.mm")

fun Duration.countdown(): String {
    val s = seconds.coerceAtLeast(0)
    return "%02d:%02d:%02d".format(s / 3600, s % 3600 / 60, s % 60)
}

@Composable
fun SalatScreen(vm: PrayerViewModel) {
    val state by vm.state.collectAsStateWithLifecycle()
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 16.dp),
    ) {
        Text(tr("SALAT", "PRAYER"), style = MaterialTheme.typography.labelLarge.copy(letterSpacing = 6.sp))
        Spacer(Modifier.height(28.dp))
        when (val s = state) {
            PrayerState.Loading -> Unit
            PrayerState.NeedsLocation -> LocationSetupCard(vm)
            is PrayerState.Ready -> Ready(s, vm)
        }
    }
}

@Composable
private fun Ready(s: PrayerState.Ready, vm: PrayerViewModel) {
    var changing by remember { mutableStateOf(false) }
    val askPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) vm.useDeviceLocation()
    }

    Text(s.hijri, style = MaterialTheme.typography.displaySmall)
    Spacer(Modifier.height(4.dp))
    Text(
        longDate(java.time.LocalDate.now()),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Spacer(Modifier.height(8.dp))
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(s.location.name, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.secondary)
        TextButton(onClick = { changing = true }) { Text(tr("Ganti", "Change"), color = MaterialTheme.colorScheme.onSurfaceVariant) }
    }
    Spacer(Modifier.height(20.dp))
    NextPrayerCard(s, R.drawable.hero_nabawi_dome)
    Spacer(Modifier.height(24.dp))
    s.today.forEachIndexed { i, p ->
        PrayerRow(p, active = p.prayer == s.current?.prayer)
        if (i < s.today.lastIndex) HorizontalDivider(color = MaterialTheme.colorScheme.outline)
    }
    Spacer(Modifier.height(20.dp))
    Text(
        PrayerCalculator.methodLabel(LocalLang.current),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )

    if (changing) {
        CityPicker(
            onDismiss = { changing = false },
            onUseDevice = {
                changing = false
                askPermission.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
            },
        ) { vm.chooseCity(it); changing = false }
    }
}

/** Countdown on a dark mosque photo. [header] sits above the countdown (Home puts the date there). */
@Composable
fun NextPrayerCard(
    s: PrayerState.Ready,
    @DrawableRes photo: Int,
    modifier: Modifier = Modifier,
    height: Dp = 300.dp,
    header: @Composable ColumnScope.() -> Unit = {},
) {
    PhotoCard(photo, modifier, height) {
        Column(Modifier.align(Alignment.BottomStart)) {
            header()
            Label(
                "${tr("Menuju", "Next")} ${s.next.prayer.label(LocalLang.current)} · ${clockFormat.format(s.next.time)}",
                color = Paper.copy(alpha = 0.7f),
            )
            Spacer(Modifier.height(6.dp))
            RollingText(s.remaining.countdown(), MaterialTheme.typography.displayMedium)
        }
    }
}

@Composable
private fun PrayerRow(p: PrayerTime, active: Boolean) {
    val accent = MaterialTheme.colorScheme.tertiary
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(6.dp)
                .background(if (active) accent else MaterialTheme.colorScheme.background, CircleShape),
        )
        Spacer(Modifier.width(12.dp))
        Text(
            p.prayer.label(LocalLang.current),
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
            color = when {
                active -> accent
                p.prayer.isSalat -> MaterialTheme.colorScheme.onBackground
                else -> MaterialTheme.colorScheme.onSurfaceVariant
            },
            modifier = Modifier.weight(1f),
        )
        Text(
            clockFormat.format(p.time),
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
            color = if (active) accent else MaterialTheme.colorScheme.onBackground,
        )
    }
}
