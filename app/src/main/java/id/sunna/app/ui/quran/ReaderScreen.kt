package id.sunna.app.ui.quran

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.graphics.Color
import id.sunna.app.R
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.snapshotFlow
import id.sunna.app.data.ArabicFontChoice
import id.sunna.app.data.AyahSize
import id.sunna.app.data.QuranAyah
import id.sunna.app.data.QuranRepository
import id.sunna.app.data.SettingsRepository
import id.sunna.app.ui.LocalLang
import id.sunna.app.ui.theme.Label
import id.sunna.app.ui.theme.family
import id.sunna.app.ui.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.withContext

/**
 * One surah, ayah by ayah. The topmost visible ayah is saved as the "continue reading" spot,
 * and scrolling forward counts toward today's reading goal.
 */
@OptIn(FlowPreview::class)
@Composable
fun ReaderScreen(surahNo: Int, startAyah: Int, onBack: () -> Unit, openSurah: (Int) -> Unit) {
    val context = LocalContext.current
    val repo = remember { SettingsRepository(context) }
    val font by repo.arabicFont.collectAsState(ArabicFontChoice.SCHEHERAZADE_NEW)
    val size by repo.ayahSize.collectAsState(AyahSize.SEDANG)
    val surah = remember(surahNo) { QuranRepository.surah(context, surahNo) }
    val ayahs by produceState<List<QuranAyah>?>(null, surahNo) {
        value = withContext(Dispatchers.IO) { QuranRepository.ayahs(context, surahNo) }
    }
    val basmalah = remember { QuranRepository.basmalah(context) }
    // Item 0 is the surah header, so ayah n sits at index n.
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = if (startAyah <= 1) 0 else startAyah.coerceAtMost(surah.ayahs))
    val arabic = font.family()
    val player = remember { RecitationPlayer(context) }
    DisposableEffect(Unit) { onDispose { player.release() } }

    // While a whole surah plays, keep the verse being recited in view.
    LaunchedEffect(player.current, player.wholeSurah) {
        val now = player.current ?: return@LaunchedEffect
        if (player.wholeSurah) listState.animateScrollToItem(now)
    }

    LaunchedEffect(surahNo, ayahs) {
        if (ayahs == null) return@LaunchedEffect
        snapshotFlow { listState.firstVisibleItemIndex.coerceIn(1, surah.ayahs) }
            .distinctUntilChanged()
            .debounce(600)
            .collect { repo.markRead(surahNo, it) }
    }

    // Ten seconds with a surah open counts for the streak; repeats so reading past midnight counts for both days.
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(lifecycle) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            while (true) {
                delay(10_000)
                repo.markStreak()
            }
        }
    }

    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onBack) { Text("←  " + tr("Surah", "Surahs"), color = MaterialTheme.colorScheme.onSurface) }
            Spacer(Modifier.weight(1f))
            Text("${surah.n}. ${surah.latin}", style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(end = 16.dp))
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outline)
        val list = ayahs
        if (list == null) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(tr("Memuat…", "Loading…"), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            return@Column
        }
        Box(Modifier.weight(1f)) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        ) {
            item(key = "header") {
                SurahHeader(surah.latin, surah.name, surah.typeLabel(LocalLang.current), surah.ayahs, arabic, if (surahNo != 1 && surahNo != 9) basmalah else null) {
                    PlaySurahButton(player.wholeSurah) {
                        if (player.wholeSurah) player.toggle() else player.playSurah(surahNo, surah.ayahs)
                    }
                }
            }
            items(list, key = { it.ayah }) { a ->
                val active = player.current == a.ayah
                AyahItem(a, arabic, size.scale, active = active, playing = active && (player.playing || player.loading)) {
                    if (active) player.toggle() else player.playAyah(surahNo, a.ayah)
                }
            }
            item(key = "footer") {
                Spacer(Modifier.height(24.dp))
                if (surahNo < 114) {
                    OutlinedButton(
                        onClick = { openSurah(surahNo + 1) },
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(tr("Surah berikutnya: ", "Next surah: ") + QuranRepository.surah(context, surahNo + 1).latin, color = MaterialTheme.colorScheme.onSurface)
                    }
                }
                Spacer(Modifier.height(24.dp))
            }
        }
        }
        if (player.current != null || player.failed) {
            HorizontalDivider(color = MaterialTheme.colorScheme.outline)
            NowPlayingBar(player, surah.latin)
        }
    }
}

@Composable
private fun PlaySurahButton(active: Boolean, onClick: () -> Unit) {
    OutlinedButton(onClick = onClick, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
        Icon(painterResource(R.drawable.ic_play), null, tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(18.dp))
        Spacer(Modifier.size(8.dp))
        Text(if (active) tr("Lanjut / jeda", "Play / pause") else tr("Putar surah", "Play surah"), color = MaterialTheme.colorScheme.onSurface)
    }
}

@Composable
private fun NowPlayingBar(player: RecitationPlayer, surahName: String) {
    Row(
        Modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            if (player.failed) {
                Text(tr("Audio gagal diputar", "Couldn't play audio"), style = MaterialTheme.typography.labelLarge)
                Text(tr("Cek koneksi internet", "Check your internet connection"), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                Text("$surahName · " + tr("ayat ", "verse ") + player.current, style = MaterialTheme.typography.labelLarge)
                Text(
                    if (player.loading) tr("Memuat…", "Loading…") else "Mishary Alafasy",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        if (!player.failed) {
            IconButton(onClick = player::toggle) {
                Icon(painterResource(if (player.playing) R.drawable.ic_pause else R.drawable.ic_play), tr("Putar/jeda", "Play/pause"))
            }
        }
        IconButton(onClick = player::stop) {
            Icon(painterResource(R.drawable.ic_stop), tr("Berhenti", "Stop"))
        }
    }
}

@Composable
private fun SurahHeader(latin: String, name: String, type: String, count: Int, arabic: FontFamily, basmalah: String?, play: @Composable () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(bottom = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(name, style = TextStyle(fontFamily = arabic, fontSize = 34.sp, color = MaterialTheme.colorScheme.onSurface))
        Text(latin, style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(4.dp))
        Label("$type · ${tr("$count ayat", "$count verses")}")
        Spacer(Modifier.height(14.dp))
        play()
        if (basmalah != null) {
            Spacer(Modifier.height(20.dp))
            Text(
                basmalah,
                style = TextStyle(fontFamily = arabic, fontSize = 24.sp, lineHeight = 44.sp, textAlign = TextAlign.Center, textDirection = TextDirection.Rtl, color = MaterialTheme.colorScheme.onSurface),
            )
        }
        Spacer(Modifier.height(12.dp))
        HorizontalDivider(color = MaterialTheme.colorScheme.outline)
    }
}

@Composable
private fun AyahItem(a: QuranAyah, arabic: FontFamily, scale: Float, active: Boolean, playing: Boolean, onPlay: () -> Unit) {
    // Green marks "now": the verse being recited.
    val now = MaterialTheme.colorScheme.tertiary
    Column(Modifier.fillMaxWidth().padding(vertical = 16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(1.dp, if (active) now else MaterialTheme.colorScheme.outline),
                modifier = Modifier.size(32.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text("${a.ayah}", style = MaterialTheme.typography.labelMedium, color = if (active) now else Color.Unspecified)
                }
            }
            Spacer(Modifier.weight(1f))
            IconButton(onClick = onPlay) {
                Icon(
                    painterResource(if (playing) R.drawable.ic_pause else R.drawable.ic_play),
                    contentDescription = tr("Putar ayat ${a.ayah}", "Play verse ${a.ayah}"),
                    tint = if (active) now else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
        Text(
            a.arabic,
            style = TextStyle(
                fontFamily = arabic,
                fontSize = 26.sp * scale,
                lineHeight = 54.sp * scale,
                textDirection = TextDirection.Rtl,
                textAlign = TextAlign.Start,
                color = MaterialTheme.colorScheme.onSurface,
            ),
            modifier = Modifier.fillMaxWidth(),
        )
        Text(
            a.translation(LocalLang.current),
            style = MaterialTheme.typography.bodyLarge.let { it.copy(fontSize = it.fontSize * scale, lineHeight = it.lineHeight * scale) },
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    HorizontalDivider(color = MaterialTheme.colorScheme.outline)
}
