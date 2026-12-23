package id.sunna.app.ui.focus

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import id.sunna.app.data.FocusTheme
import id.sunna.app.ui.LocalLang

/** Multi-select chips, up to [FocusTheme.MAX]. Tapping a picked theme removes it. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FocusPicker(selected: List<FocusTheme>, onChange: (List<FocusTheme>) -> Unit, modifier: Modifier = Modifier) {
    val lang = LocalLang.current
    FlowRow(modifier, horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        FocusTheme.entries.forEach { t ->
            val on = t in selected
            val full = selected.size >= FocusTheme.MAX
            OutlinedButton(
                onClick = { onChange(if (on) selected - t else if (full) selected.drop(1) + t else selected + t) },
                border = BorderStroke(1.dp, if (on) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.outline),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
            ) {
                Text(
                    t.label(lang),
                    style = MaterialTheme.typography.labelLarge,
                    color = if (on) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
