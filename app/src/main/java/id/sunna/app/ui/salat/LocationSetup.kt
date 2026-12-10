package id.sunna.app.ui.salat

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import id.sunna.app.data.Cities
import id.sunna.app.data.SavedLocation
import id.sunna.app.ui.tr

/** Asks for coarse location; if denied, the user picks a city instead. */
@Composable
fun LocationSetupCard(vm: PrayerViewModel, modifier: Modifier = Modifier) {
    var picking by remember { mutableStateOf(false) }
    val detecting by vm.detecting.collectAsState()
    val failed by vm.detectFailed.collectAsState()
    val askPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) vm.useDeviceLocation() else picking = true
    }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(tr("JADWAL SALAT", "PRAYER TIMES"), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
            Text(tr("Atur lokasi dulu", "Set your location first"), style = MaterialTheme.typography.titleMedium)
            Text(
                when {
                    detecting -> tr("Mencari lokasi...", "Finding your location...")
                    failed -> tr("Lokasi nggak ketemu. Nyalakan GPS atau pilih kota.", "Couldn't find your location. Turn on GPS or pick a city.")
                    else -> tr("Jadwal dihitung di HP dari lokasimu, tanpa dikirim ke mana pun.", "Times are calculated on your phone. Your location is never sent anywhere.")
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = { askPermission.launch(Manifest.permission.ACCESS_COARSE_LOCATION) },
                    enabled = !detecting,
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                ) { Text(tr("Pakai lokasi saat ini", "Use my location")) }
                OutlinedButton(onClick = { picking = true }) { Text(tr("Pilih kota", "Pick a city")) }
            }
        }
    }
    if (picking) CityPicker(onDismiss = { picking = false }) { vm.chooseCity(it); picking = false }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CityPicker(onDismiss: () -> Unit, onUseDevice: (() -> Unit)? = null, onPick: (SavedLocation) -> Unit) {
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = MaterialTheme.colorScheme.background) {
        Text(
            tr("Pilih kota", "Pick a city"),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
        )
        LazyColumn {
            if (onUseDevice != null) item {
                Text(
                    tr("Pakai lokasi saat ini", "Use my location"),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onUseDevice() }
                        .padding(horizontal = 24.dp, vertical = 16.dp),
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outline)
            }
            items(Cities) { city ->
                Text(
                    city.name,
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onPick(city) }
                        .padding(horizontal = 24.dp, vertical = 16.dp),
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outline)
            }
        }
    }
}
