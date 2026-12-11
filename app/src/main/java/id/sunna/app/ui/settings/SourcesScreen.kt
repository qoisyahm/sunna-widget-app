package id.sunna.app.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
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
    val context = LocalContext.current
    fun asset(name: String) = context.assets.open(name).bufferedReader().use { it.readText() }
    val sources = remember { asset("SOURCES.txt") }
    val adhan = remember { asset("LICENSE-adhan.txt") }
    val ofl = remember {
        listOf("Geist", "scheherazadenew", "amiriquran", "notonaskharabic", "notokufiarabic", "ibmplexsansarabic", "reemkufi")
            .map { asset("OFL-$it.txt") }
    }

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
            tr("Teks Al-Qur'an", "Quran text"),
            tr(
                "Teks Arab Uthmani dari Tanzil Project, disalin tanpa perubahan. Lisensi Creative Commons Attribution 3.0.",
                "Uthmani Arabic text from the Tanzil Project, copied without changes. Creative Commons Attribution 3.0 license.",
            ),
            link = "https://tanzil.net",
        )
        Entry(
            tr("Terjemahan", "Translation"),
            tr(
                "Indonesia: terjemahan Kementerian Agama Republik Indonesia, dari Tanzil Project (id.indonesian). " +
                    "Inggris: The Meaning of the Glorious Koran oleh Mohammed Marmaduke Pickthall (1930), domain publik, dari Tanzil Project (en.pickthall).",
                "English: The Meaning of the Glorious Koran by Mohammed Marmaduke Pickthall (1930), public domain, from the Tanzil Project (en.pickthall). " +
                    "Indonesian: translation by the Ministry of Religious Affairs of Indonesia (Kemenag), from the Tanzil Project (id.indonesian).",
            ),
        )
        Entry(
            tr("Ayat harian", "Daily verse"),
            tr(
                "Daftar ayat dipilih per tema (sabar, syukur, doa, dan lainnya). Setiap ayat ditampilkan dengan rujukan surah dan nomor ayatnya.",
                "Verses are picked by theme (patience, gratitude, dua, and more). Each one is shown with its surah and verse number.",
            ),
        )
        Entry(
            tr("Jadwal salat", "Prayer times"),
            tr(
                "Dihitung di HP dengan library Adhan (Batoul Apps, lisensi MIT) memakai parameter Kementerian Agama RI: " +
                    "sudut Subuh 20°, Isya 18°, ihtiyat 2 menit. Hasil bisa berbeda 1–2 menit dari jadwal resmi.",
                "Calculated on your phone with the Adhan library (Batoul Apps, MIT license) using Kemenag RI parameters: " +
                    "Fajr angle 20°, Isha 18°, 2-minute ihtiyat. Times may differ by 1–2 minutes from the official schedule.",
            ),
        )
        Entry(
            tr("Tanggal Hijriah", "Hijri date"),
            tr(
                "Kalender Umm al-Qura bawaan Android. Bisa berbeda satu hari dari penetapan Kementerian Agama yang memakai rukyat.",
                "Android's built-in Umm al-Qura calendar. It may differ by one day from Kemenag, which uses moon sighting.",
            ),
        )
        Entry(
            tr("Font", "Fonts"),
            tr(
                "Geist (The Geist Project Authors). Font Arab: Scheherazade New (SIL Global), Amiri Quran (The Amiri Quran Project Authors), Noto Naskh Arabic dan Noto Kufi Arabic (The Noto Project Authors), IBM Plex Sans Arabic (IBM Corp.), Reem Kufi (The Reem Kufi Project Authors). Semua lisensi SIL Open Font License 1.1.",
                "Geist (The Geist Project Authors). Arabic: Scheherazade New (SIL Global), Amiri Quran (The Amiri Quran Project Authors), Noto Naskh Arabic and Noto Kufi Arabic (The Noto Project Authors), IBM Plex Sans Arabic (IBM Corp.), Reem Kufi (The Reem Kufi Project Authors). All under the SIL Open Font License 1.1.",
            ),
        )
        Entry(
            tr("Foto", "Photos"),
            tr(
                "Foto Masjidil Haram dan Masjid Nabawi dari Unsplash (Unsplash License), diolah jadi hitam-putih. Nama fotografer ada di teks lisensi di bawah.",
                "Photos of Masjid al-Haram and Masjid an-Nabawi from Unsplash (Unsplash License), edited to black and white. Photographers are listed in the license text below.",
            ),
            link = "https://unsplash.com/license",
        )

        HorizontalDivider(color = MaterialTheme.colorScheme.outline)
        Text(tr("TEKS LISENSI", "LICENSE TEXTS"), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
        License(sources)
        License(adhan)
        ofl.forEach { License(it) }
    }
}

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

@Composable
private fun License(text: String) {
    Text(
        text.trim(),
        fontFamily = FontFamily.Monospace,
        fontSize = 11.sp,
        lineHeight = 15.sp,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}
