package id.sunna.app.ui.tasbih

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.appwidget.updateAll
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import id.sunna.app.data.SettingsRepository
import id.sunna.app.data.Tasbih
import id.sunna.app.data.tasbih
import id.sunna.app.ui.tr
import id.sunna.app.ui.theme.Label
import id.sunna.app.ui.theme.Motion
import id.sunna.app.ui.theme.RollingText
import id.sunna.app.ui.theme.pressScale
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextStyle
import id.sunna.app.widget.vibrateOnce
import id.sunna.app.widget.TasbihWidget
import kotlinx.coroutines.launch

@Composable
fun TasbihScreen() {
    val context = LocalContext.current
    val repo = remember { SettingsRepository(context) }
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val t by repo.tasbih.collectAsState(Tasbih(0, 33, 0))
    var customOpen by remember { mutableStateOf(false) }
    var confirmReset by remember { mutableStateOf(false) }

    // Widgets that aren't running a session only pick up the new count on update.
    LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) { scope.launch { TasbihWidget().updateAll(context) } }

    Column(Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 16.dp)) {
        Text("TASBIH", style = MaterialTheme.typography.labelLarge.copy(letterSpacing = 6.sp))
        Spacer(Modifier.height(20.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(33, 99).forEach { target ->
                TargetChip("$target", selected = t.target == target) { scope.launch { repo.setTasbihTarget(target) } }
            }
            TargetChip(
                if (t.target != 33 && t.target != 99) "${t.target}" else tr("Lainnya", "Other"),
                selected = t.target != 33 && t.target != 99,
            ) { customOpen = true }
        }

        // The big area is the button: tap anywhere on it to count.
        Box(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    scope.launch {
                        val n = repo.incrementTasbih().tasbih()
                        if (n.count % n.target == 0) vibrateOnce(context)
                    }
                },
            contentAlignment = Alignment.Center,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                // Each tap: the number rolls up and gives a small spring bump.
                val bump = remember { Animatable(1f) }
                val seen = remember { booleanArrayOf(false) }
                LaunchedEffect(t.count) {
                    if (seen[0]) {
                        bump.snapTo(1.06f)
                        bump.animateTo(1f, Motion.snappy())
                    }
                    seen[0] = true
                }
                RollingText(
                    "${t.count}",
                    TextStyle(
                        fontSize = 120.sp,
                        fontWeight = FontWeight.ExtraLight,
                        fontFamily = id.sunna.app.ui.theme.Geist,
                        letterSpacing = (-2).sp,
                        color = MaterialTheme.colorScheme.onBackground,
                    ),
                    Modifier.graphicsLayer { scaleX = bump.value; scaleY = bump.value },
                )
                Label(
                    "${tr("putaran", "round")} ${t.count / t.target + 1} · ${t.count % t.target}/${t.target}",
                    color = MaterialTheme.colorScheme.tertiary,
                )
                Spacer(Modifier.height(24.dp))
                Text(
                    tr("Ketuk di mana saja untuk menghitung", "Tap anywhere to count"),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                "${tr("Hari ini", "Today")}: ${t.today}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )
            TextButton(onClick = { confirmReset = true }, enabled = t.count > 0) { Text("Reset") }
        }
    }

    if (customOpen) CustomTargetDialog(t.target, onDismiss = { customOpen = false }) {
        scope.launch { repo.setTasbihTarget(it) }
        customOpen = false
    }
    if (confirmReset) AlertDialog(
        onDismissRequest = { confirmReset = false },
        title = { Text(tr("Reset hitungan?", "Reset the count?")) },
        text = { Text(tr("Hitungan kembali ke 0. Total hari ini tetap tersimpan.", "The count goes back to 0. Today's total is kept.")) },
        confirmButton = {
            TextButton(onClick = { scope.launch { repo.resetTasbih() }; confirmReset = false }) { Text("Reset") }
        },
        dismissButton = { TextButton(onClick = { confirmReset = false }) { Text(tr("Batal", "Cancel")) } },
    )
}

@Composable
private fun TargetChip(label: String, selected: Boolean, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val border by animateColorAsState(if (selected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outline, label = "chip")
    val text by animateColorAsState(if (selected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant, label = "chipText")
    OutlinedButton(
        onClick = onClick,
        interactionSource = interaction,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
        border = BorderStroke(1.dp, border),
        modifier = Modifier.pressScale(interaction, 0.94f),
    ) {
        Text(label, color = text)
    }
}

@Composable
private fun CustomTargetDialog(current: Int, onDismiss: () -> Unit, onSave: (Int) -> Unit) {
    var text by remember { mutableStateOf("$current") }
    val value = text.toIntOrNull()?.takeIf { it in 1..9999 }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(tr("Target hitungan", "Count target")) },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { new -> text = new.filter(Char::isDigit).take(4) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                supportingText = { Text(tr("1 sampai 9999", "1 to 9999")) },
            )
        },
        confirmButton = { TextButton(onClick = { value?.let(onSave) }, enabled = value != null) { Text(tr("Simpan", "Save")) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(tr("Batal", "Cancel")) } },
    )
}
