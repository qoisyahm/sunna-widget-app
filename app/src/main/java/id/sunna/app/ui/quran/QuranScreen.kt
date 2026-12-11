package id.sunna.app.ui.quran

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.sunna.app.data.ArabicFontChoice
import id.sunna.app.data.QuranRepository
import id.sunna.app.data.ReadingProgress
import id.sunna.app.data.SettingsRepository
import id.sunna.app.data.Surah
import id.sunna.app.ui.LocalLang
import id.sunna.app.ui.theme.Label
import id.sunna.app.ui.theme.Panel
import id.sunna.app.ui.theme.family
import id.sunna.app.ui.tr

/** Surah list with a "continue reading" card on top. */
@Composable
fun QuranScreen(openReader: (surah: Int, ayah: Int) -> Unit) {
    val context = LocalContext.current
    val repo = remember { SettingsRepository(context) }
    val reading by repo.reading.collectAsState(ReadingProgress(0, 0))
    val font by repo.arabicFont.collectAsState(ArabicFontChoice.SCHEHERAZADE_NEW)
    val surahs = remember { QuranRepository.surahs(context) }
    var query by rememberSaveable { mutableStateOf("") }
    val shown = remember(query) {
        val q = query.trim().lowercase().replace("-", "").replace("'", "")
        if (q.isEmpty()) surahs else surahs.filter {
            it.n.toString() == q || it.latin.lowercase().replace("-", "").replace("'", "").contains(q) || it.en.lowercase().contains(q)
        }
    }
    val arabic = font.family()

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(0.dp),
    ) {
        item {
            Text("Al-Qur'an", style = MaterialTheme.typography.displaySmall, modifier = Modifier.padding(start = 4.dp, top = 8.dp))
            Spacer(Modifier.height(16.dp))
            if (reading.surah > 0) {
                ContinueCard(surahs[reading.surah - 1], reading.ayah) { openReader(reading.surah, reading.ayah) }
            } else {
                ContinueCard(surahs[0], 0) { openReader(1, 1) }
            }
            Spacer(Modifier.height(16.dp))
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                singleLine = true,
                placeholder = { Text(tr("Cari surah atau nomor", "Search surah or number")) },
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                    focusedBorderColor = MaterialTheme.colorScheme.onSurfaceVariant,
                ),
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(8.dp))
        }
        items(shown, key = { it.n }) { s ->
            SurahRow(s, arabic) { openReader(s.n, 1) }
            HorizontalDivider(color = MaterialTheme.colorScheme.outline)
        }
    }
}

/** "Continue reading" when there is a saved spot, otherwise an invitation to start at Al-Fatihah. */
@Composable
fun ContinueCard(surah: Surah, ayah: Int, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Panel(modifier.clickable(onClick = onClick)) {
        Label(
            if (ayah > 0) tr("Lanjutkan membaca", "Continue reading") else tr("Mulai membaca", "Start reading"),
            color = MaterialTheme.colorScheme.tertiary,
        )
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(surah.latin, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
                Text(
                    if (ayah > 0) tr("Ayat $ayah dari ${surah.ayahs}", "Verse $ayah of ${surah.ayahs}")
                    else tr("${surah.ayahs} ayat", "${surah.ayahs} verses"),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text("→", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.tertiary)
        }
    }
}

@Composable
private fun SurahRow(s: Surah, arabic: androidx.compose.ui.text.font.FontFamily, onClick: () -> Unit) {
    val lang = LocalLang.current
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 14.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceVariant,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier.size(36.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text("${s.n}", style = MaterialTheme.typography.labelLarge)
            }
        }
        Spacer(Modifier.size(14.dp))
        Column(Modifier.weight(1f)) {
            Text(s.latin, style = MaterialTheme.typography.titleMedium)
            Text(
                "${if (lang == id.sunna.app.data.AppLang.EN) s.en + " · " else ""}${s.typeLabel(lang)} · ${tr("${s.ayahs} ayat", "${s.ayahs} verses")}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Text(
            s.name,
            style = TextStyle(fontFamily = arabic, fontSize = 22.sp, textDirection = TextDirection.Rtl, color = MaterialTheme.colorScheme.onSurface),
        )
    }
}
