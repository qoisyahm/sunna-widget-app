package id.sunna.app.ui.chat

import android.app.Application
import android.content.Intent
import android.net.Uri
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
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
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import id.sunna.app.AppCheckSetup
import id.sunna.app.ai.AiFailure
import id.sunna.app.ai.Assistant
import id.sunna.app.data.AnswerCache
import id.sunna.app.data.AppLang
import id.sunna.app.data.ArabicFontChoice
import id.sunna.app.data.DAILY_QUESTIONS
import id.sunna.app.data.QuranRepository
import id.sunna.app.data.SettingsRepository
import id.sunna.app.ui.LocalLang
import id.sunna.app.ui.theme.Label
import id.sunna.app.ui.theme.family
import id.sunna.app.ui.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Kept in memory only: the conversation is gone when the app process ends. */
class ChatViewModel(app: Application) : AndroidViewModel(app) {
    val turns = mutableStateListOf<Assistant.Turn>()
    var busy by mutableStateOf(false)
        private set
    var error by mutableStateOf<String?>(null)
        private set
    /** Firebase refused this install (App Check), as opposed to a connection problem. */
    var refused by mutableStateOf(false)
        private set
    private val settings = SettingsRepository(app)
    private val cache = AnswerCache(app)
    val questionsLeft = settings.questionsLeft

    fun ask(question: String, lang: AppLang, failText: (Throwable) -> String) {
        val q = question.trim()
        if (q.isEmpty() || busy) return
        val history = turns.toList()
        turns += Assistant.Turn(true, q)
        busy = true
        error = null
        refused = false
        viewModelScope.launch {
            // Follow-ups depend on the conversation, so only an opening question can reuse an old answer.
            val saved = if (history.isEmpty()) cache.find(q) else null
            if (saved == null && settings.questionsLeft.first() == 0) {
                error = lang.t("Jatah pertanyaan hari ini sudah habis. Besok bisa tanya lagi.", "You've used today's questions. You can ask again tomorrow.")
                busy = false
                return@launch
            }
            runCatching {
                saved ?: Assistant.reply(history, q, settings.focus.first(), settings.focusNote.first(), ::verseExists).also {
                    settings.countQuestion()
                    if (history.isEmpty() && it.kind == Assistant.Kind.ANSWER) cache.save(q, it)
                }
            }.onSuccess { r ->
                turns += when (r.kind) {
                    Assistant.Kind.ANSWER -> Assistant.Turn(false, r.text, r.books)
                    Assistant.Kind.GREETING -> Assistant.Turn(false, r.text, generated = false)
                    Assistant.Kind.OFF_TOPIC -> Assistant.Turn(
                        false,
                        lang.t("Aku cuma bisa bantu soal agama Islam. Coba tanya tentang ibadah, Al-Qur'an, atau akhlak.", "I can only help with Islam. Try asking about worship, the Quran or character."),
                        generated = false,
                    )
                    Assistant.Kind.NO_SOURCE -> Assistant.Turn(
                        false,
                        lang.t("Aku belum menemukan rujukan yang jelas untuk ini, jadi lebih baik tanyakan ke ustadz.", "I couldn't find a clear source for this, so it's better to ask a scholar."),
                        generated = false,
                    )
                }
            }
                .onFailure { android.util.Log.w("SunnaChat", "reply failed", it); refused = AiFailure.of(it) == AiFailure.REFUSED; error = failText(it) }
            busy = false
        }
    }

    private suspend fun verseExists(surah: Int, ayah: Int): Boolean = withContext(Dispatchers.IO) {
        surah in 1..114 && ayah in 1..QuranRepository.surah(getApplication<Application>(), surah).ayahs
    }

    fun clear() {
        turns.clear()
        error = null
    }
}


@Composable
fun ChatScreen(openReader: (Int, Int) -> Unit, onBack: () -> Unit) {
    val context = LocalContext.current
    val vm: ChatViewModel = viewModel()
    val lang = LocalLang.current
    var input by rememberSaveable { mutableStateOf("") }
    val list = rememberLazyListState()
    val ready = remember { Assistant.available(context) }
    val left by vm.questionsLeft.collectAsState(DAILY_QUESTIONS)

    LaunchedEffect(vm.turns.size, vm.busy) {
        val n = vm.turns.size + (if (vm.busy) 1 else 0)
        if (n > 0) list.animateScrollToItem(n)
    }

    Column(Modifier.fillMaxSize().imePadding()) {
        Row(Modifier.fillMaxWidth().padding(start = 4.dp, end = 12.dp, top = 12.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onBack) { Text("←", style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.onBackground) }
            Column(Modifier.weight(1f)) {
                Text("SUNNA AI", style = MaterialTheme.typography.headlineSmall)
                Text(
                    tr("Teman belajar seputar Islam. AI, bukan ustadz.", "Your study buddy for Islam. AI, not a scholar."),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (vm.turns.isNotEmpty()) TextButton(onClick = vm::clear) { Text(tr("Baru", "New"), color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outline)

        if (!ready) {
            Box(Modifier.weight(1f).fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                Text(
                    tr("Asisten belum aktif di versi ini.", "The assistant isn't set up in this build."),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            return@Column
        }

        LazyColumn(
            Modifier.weight(1f).fillMaxWidth(),
            state = list,
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item(key = "intro") { Intro { input = it } }
            itemsIndexed(vm.turns) { i, t ->
                if (t.fromUser) UserBubble(t.text)
                else AnswerBlock(t, openReader) { report(context, vm.turns.getOrNull(i - 1)?.text.orEmpty(), t.text) }
            }
            if (vm.busy) item(key = "busy") { Label(tr("Sedang menulis…", "Writing…")) }
            vm.error?.let { e -> item(key = "err") { Text(e, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium) } }
            if (vm.error != null && vm.refused) AppCheckSetup.testerToken(context)?.let { token -> item(key = "token") { TesterToken(token) } }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outline)
        Text(
            if (left > 0) tr("Sisa $left pertanyaan hari ini", "$left questions left today")
            else tr("Jatah hari ini habis. Besok bisa tanya lagi.", "No questions left today. Come back tomorrow."),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 20.dp, top = 8.dp),
        )
        Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = input,
                onValueChange = { input = it.take(1000) },
                placeholder = { Text(tr("Tulis pertanyaan…", "Ask a question…")) },
                modifier = Modifier.weight(1f),
                maxLines = 4,
                shape = RoundedCornerShape(14.dp),
            )
            Spacer(Modifier.padding(4.dp))
            OutlinedButton(
                onClick = {
                    vm.ask(input, lang) { e -> failMessage(e, lang) }
                    input = ""
                },
                enabled = input.isNotBlank() && !vm.busy,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            ) { Text(tr("Kirim", "Send"), color = MaterialTheme.colorScheme.onSurface) }
        }
    }
}

/** Test builds only: lets a tester copy the code that has to be registered before the AI works on their phone. */
@Composable
private fun TesterToken(token: String) {
    val context = LocalContext.current
    Column {
        Text(
            tr("Versi tes: kirim kode ini ke pembuat app supaya HP ini didaftarkan.", "Test build: send this code to the developer to register this phone."),
            style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        TextButton(onClick = {
            val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, token)
            runCatching { context.startActivity(Intent.createChooser(send, null)) }
        }) { Text(tr("Kirim kode", "Send code"), color = MaterialTheme.colorScheme.tertiary) }
    }
}

private fun failMessage(e: Throwable, lang: AppLang): String {
    val why = AiFailure.of(e)
    val text = when (why) {
        AiFailure.BUSY, AiFailure.QUOTA -> lang.t("SUNNA AI lagi ramai. Coba lagi beberapa menit lagi, jatahmu tidak berkurang.", "SUNNA AI is busy. Try again in a few minutes; this didn't use up a question.")
        AiFailure.REFUSED -> lang.t("SUNNA AI belum aktif untuk pemasangan ini. Pastikan SUNNA dipasang dari Play Store.", "SUNNA AI isn't active for this install. Make sure SUNNA was installed from the Play Store.")
        AiFailure.LOCATION -> lang.t("SUNNA AI tidak tersedia di lokasi jaringanmu. Kalau pakai VPN, matikan dulu.", "SUNNA AI isn't available from your network's location. If you use a VPN, turn it off.")
        AiFailure.BLOCKED -> lang.t("Jawabannya gagal dibuat. Coba tulis pertanyaannya dengan kalimat lain.", "The answer couldn't be written. Try wording your question differently.")
        AiFailure.TIMEOUT -> lang.t("Jawabannya terlalu lama. Coba lagi sebentar lagi.", "The answer took too long. Try again in a moment.")
        AiFailure.OFFLINE -> lang.t("Tidak bisa terhubung. Cek koneksi internet lalu coba lagi.", "Couldn't connect. Check your internet and try again.")
        AiFailure.OTHER -> lang.t("Gagal menjawab. Coba lagi nanti.", "Couldn't answer. Try again later.")
    }
    return "$text " + lang.t("(kode ${why.code})", "(code ${why.code})")
}

@Composable
private fun Intro(pick: (String) -> Unit) {
    val samples = listOf(
        tr("Bagaimana cara supaya salat lebih khusyuk?", "How can I focus better in prayer?"),
        tr("Apa saja yang membatalkan wudhu?", "What breaks wudu?"),
        tr("Ayat tentang sabar ada di mana saja?", "Which verses talk about patience?"),
    )
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            tr(
                "Khusus tanya agama. Jawaban dibuat AI dan bisa keliru, jadi cek rujukannya. Untuk masalah pribadi atau hukum, tanyakan ke ustadz. Pertanyaanmu dikirim ke Google untuk dijawab, jadi jangan tulis data pribadi.",
                "Questions about Islam only. Answers are written by AI and can be wrong, so check the sources. For personal or legal matters, ask a scholar. Your question is sent to Google to be answered, so leave out personal details.",
            ),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        samples.forEach { s ->
            Text(
                s,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.clickable { pick(s) }.padding(vertical = 4.dp),
            )
        }
    }
}

@Composable
private fun UserBubble(text: String) {
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceVariant,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier.widthIn(max = 300.dp),
        ) { Text(text, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) }
    }
}

@Composable
private fun AnswerBlock(turn: Assistant.Turn, openReader: (Int, Int) -> Unit, onReport: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        val text = turn.text
        var last = 0
        Assistant.verseTag.findAll(text).forEach { m ->
            Prose(text.substring(last, m.range.first))
            val s = m.groupValues[1].toInt()
            val a = m.groupValues[2].toInt()
            val b = m.groupValues[3].toIntOrNull()?.coerceIn(a, a + 2) ?: a
            VerseCard(s, a, b, openReader)
            last = m.range.last + 1
        }
        Prose(text.substring(last))
        if (!turn.generated) return@Column
        if (turn.books.isNotEmpty()) Sources(turn.books)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(tr("Dibuat AI · bisa keliru", "AI-generated · may be wrong"), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.weight(1f))
            TextButton(onClick = onReport) { Text(tr("Laporkan", "Report"), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
    }
}

/** Books behind an answer. The chapter is the model's pointer, so each row opens a web search to check it. */
@Composable
private fun Sources(books: List<Assistant.Book>) {
    val context = LocalContext.current
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Label(tr("Rujukan", "Sources"), color = MaterialTheme.colorScheme.tertiary)
        books.forEach { b ->
            Row(
                Modifier.fillMaxWidth().clickable {
                    val url = Uri.parse("https://www.google.com/search").buildUpon().appendQueryParameter("q", "${b.name} ${b.chapter}").build()
                    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, url)) }
                }.padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(b.name, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                    if (b.chapter.isNotBlank()) Text(b.chapter, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Text(tr("Cek ↗", "Check ↗"), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

/** Light cleanup of the model's markdown: bold markers dropped, list stars turned into bullets. */
@Composable
private fun Prose(raw: String) {
    val t = raw.replace("**", "").replace(Regex("(?m)^\\s*[*-]\\s+"), "• ").replace(Regex("(?m)^#+\\s*"), "")
        .trim().trimStart('.', ',', ';', ':', ')').trim()
    // Text that only led into a verse card ("…disebutkan dalam") reads fine; a lone "." left over does not.
    if (t.any { it.isLetterOrDigit() }) Text(t, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
}

/** Verse text always comes from assets/quran (Tanzil). A reference that doesn't exist is shown as nothing. */
@Composable
private fun VerseCard(surah: Int, from: Int, to: Int, openReader: (Int, Int) -> Unit) {
    val context = LocalContext.current
    val lang = LocalLang.current
    val font by remember { SettingsRepository(context).arabicFont }.collectAsState(ArabicFontChoice.SCHEHERAZADE_NEW)
    var verses by remember(surah, from, to) { mutableStateOf<List<id.sunna.app.data.QuranAyah>?>(null) }
    LaunchedEffect(surah, from, to) {
        verses = withContext(Dispatchers.IO) {
            if (surah !in 1..114) emptyList() else QuranRepository.ayahs(context, surah).filter { it.ayah in from..to }
        }
    }
    val v = verses ?: return
    if (v.isEmpty()) return
    val name = QuranRepository.surah(context, surah).latin
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth().clickable { openReader(surah, from) },
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Label("QS. $name $surah:$from" + (if (to > from) "-$to" else ""), color = MaterialTheme.colorScheme.tertiary)
            v.forEach { a ->
                Text(
                    a.arabic,
                    style = TextStyle(fontFamily = font.family(), fontSize = 22.sp, lineHeight = 42.sp, textDirection = TextDirection.Rtl, color = MaterialTheme.colorScheme.onSurface),
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(a.translation(lang), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text(tr("Buka di Quran →", "Open in Quran →"), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
    Spacer(Modifier.height(2.dp))
}

/** Report goes to the developer by email; nothing is sent until the user presses send in their mail app. */
private fun report(context: android.content.Context, question: String, answer: String) {
    val body = "Pertanyaan:\n$question\n\nJawaban AI:\n$answer\n\nMasalahnya:\n"
    val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:")).apply {
        putExtra(Intent.EXTRA_EMAIL, arrayOf("qoisyahmad.f@gmail.com"))
        putExtra(Intent.EXTRA_SUBJECT, "Laporan jawaban AI SUNNA")
        putExtra(Intent.EXTRA_TEXT, body)
    }
    runCatching { context.startActivity(intent) }
}
