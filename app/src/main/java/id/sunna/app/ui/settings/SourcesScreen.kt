package id.sunna.app.ui.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.sunna.app.ui.tr

@Composable
fun SourcesScreen(onBack: () -> Unit) {
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(tr("SUMBER DATA", "SOURCES"), style = MaterialTheme.typography.labelLarge.copy(letterSpacing = 6.sp), modifier = Modifier.weight(1f))
            TextButton(onClick = onBack) { Text(tr("Kembali", "Back"), color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }

        Entry(
            tr("Al-Qur'an", "Quran"),
            tr(
                "Teks Uthmani dari Tanzil Project, tidak diubah (CC BY 3.0). Terjemahan Kementerian Agama RI dan Pickthall (1930). Murottal Mishary Alafasy dari EveryAyah.",
                "Uthmani text from the Tanzil Project, unchanged (CC BY 3.0). Translations by Pickthall (1930) and Kemenag RI. Recitation by Mishary Alafasy from EveryAyah.",
            ),
            link = "https://tanzil.net",
        )
        Entry(
            tr("Jadwal salat", "Prayer times"),
            tr(
                "Dihitung di HP dengan library Adhan, parameter Kemenag RI: Ashar mazhab Syafi'i, ihtiyat 2 menit, Imsak 10 menit sebelum Subuh. Bisa beda 1–2 menit dari jadwal resmi.",
                "Calculated on your phone with the Adhan library, using Kemenag RI parameters: Asr per the Shafi'i school, 2-minute ihtiyat, Imsak 10 minutes before Fajr. May differ by 1–2 minutes from the official schedule.",
            ),
        )
        Entry(
            tr("Tanggal Hijriah", "Hijri date"),
            tr("Kalender Umm al-Qura. Bisa beda satu hari dari penetapan Kemenag.", "Umm al-Qura calendar. May differ by one day from Kemenag."),
        )
        Entry(
            tr("Foto dan font", "Photos and fonts"),
            tr("Foto dari Unsplash, diolah jadi hitam-putih. Font berlisensi SIL Open Font License 1.1.", "Photos from Unsplash, edited to black and white. Fonts under the SIL Open Font License 1.1."),
        )

        Column {
            Text(
                tr("TEKS LISENSI", "LICENSE TEXTS"),
                style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.padding(top = 8.dp, bottom = 8.dp),
            )
            License(tr("Al-Qur'an, foto, dan audio", "Quran, photos and audio"), "SOURCES.txt")
            License("Adhan", "LICENSE-adhan.txt")
            fonts.forEach { (name, file) -> License(name, "OFL-$file.txt") }
        }
    }
}

private val fonts = listOf(
    "Geist" to "Geist",
    "Scheherazade New" to "scheherazadenew",
    "Amiri Quran" to "amiriquran",
    "Noto Naskh Arabic" to "notonaskharabic",
    "Noto Kufi Arabic" to "notokufiarabic",
    "IBM Plex Sans Arabic" to "ibmplexsansarabic",
    "Reem Kufi" to "reemkufi",
)

@Composable
private fun Entry(title: String, body: String, link: String? = null) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(title, style = MaterialTheme.typography.titleMedium)
        Text(body, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (link != null) Text(
            buildAnnotatedString {
                withLink(
                    LinkAnnotation.Url(
                        link,
                        TextLinkStyles(SpanStyle(color = MaterialTheme.colorScheme.secondary, textDecoration = TextDecoration.Underline)),
                    ),
                ) { append(link.removePrefix("https://")) }
            },
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

/** One line until tapped; the full text has to ship with the app, but few people want to read it. */
@Composable
private fun License(name: String, file: String) {
    val context = LocalContext.current
    var open by rememberSaveable(file) { mutableStateOf(false) }
    HorizontalDivider(color = MaterialTheme.colorScheme.outline)
    Row(
        Modifier.fillMaxWidth().clickable(role = Role.Button) { open = !open }.padding(vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(name, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        Text(if (open) tr("Tutup", "Close") else tr("Lihat", "View"), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
    if (open) {
        val text = remember(file) { context.assets.open(file).bufferedReader().use { it.readText() }.trim() }
        Text(
            text,
            fontFamily = FontFamily.Monospace,
            fontSize = 11.sp,
            lineHeight = 15.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 16.dp),
        )
    }
}
