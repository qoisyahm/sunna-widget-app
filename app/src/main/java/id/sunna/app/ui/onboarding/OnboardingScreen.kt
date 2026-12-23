package id.sunna.app.ui.onboarding

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import id.sunna.app.R
import id.sunna.app.data.AppLang
import id.sunna.app.data.ArabicFontChoice
import id.sunna.app.data.AyahRepository
import id.sunna.app.data.FocusTheme
import id.sunna.app.ai.Assistant
import id.sunna.app.ui.focus.FocusPicker
import id.sunna.app.data.Prayer
import id.sunna.app.data.SettingsRepository
import id.sunna.app.ui.LocalLang
import id.sunna.app.ui.home.WidgetGuide
import id.sunna.app.ui.home.WidgetThemeOptions
import id.sunna.app.ui.salat.LocationSetupCard
import id.sunna.app.ui.salat.PrayerState
import id.sunna.app.ui.salat.PrayerViewModel
import id.sunna.app.ui.theme.Ink
import id.sunna.app.ui.theme.Paper
import id.sunna.app.ui.theme.family
import id.sunna.app.ui.tr
import id.sunna.app.widget.icon
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter

private const val PRIVACY_URL = "https://qoisyahm.github.io/sunna-privacy/"

private enum class Step { WELCOME, LOCATION, NAME, FOCUS, READ_GOAL, DHIKR_GOAL, WIDGETS, READY }

/**
 * First-run flow: welcome, location, a short "get to know you" (name and two daily goals),
 * widgets, then a closing screen. Everything stays on the phone.
 */
@Composable
fun OnboardingScreen(prayerVm: PrayerViewModel, onDone: () -> Unit) {
    val context = LocalContext.current
    val repo = remember { SettingsRepository(context) }
    val scope = rememberCoroutineScope()
    var step by rememberSaveable { mutableStateOf(Step.WELCOME) }
    val name by repo.userName.collectAsState("")
    val goals by repo.goals.collectAsState(id.sunna.app.data.DailyGoals(0, 10, 0, 100, 0))
    fun next() { step = Step.entries[(step.ordinal + 1).coerceAtMost(Step.entries.lastIndex)] }

    AnimatedContent(
        step,
        transitionSpec = { fadeIn(tween(350, 80)) togetherWith fadeOut(tween(180)) },
        label = "onboarding",
        modifier = Modifier.fillMaxSize(),
    ) { s ->
        when (s) {
            Step.WELCOME -> Welcome(::next)
            Step.LOCATION -> LocationStep(prayerVm, ::next)
            Step.NAME -> NameStep { scope.launch { repo.setUserName(it); next() } }
            Step.FOCUS -> FocusStep(name) { focus, note, plan ->
                scope.launch {
                    repo.setFocus(focus)
                    repo.setFocusNote(note)
                    if (plan != null) repo.setReminders(plan.remindersId, plan.remindersEn, focus)
                    next()
                }
            }
            Step.READ_GOAL -> QuestionStep(
                progress = 1, total = 2,
                question = tr("Berapa ayat Quran yang ingin kamu baca tiap hari?", "How many verses of Quran do you want to read each day?"),
                hint = tr("Bisa diubah kapan saja di Pengaturan.", "You can change this any time in Settings."),
                options = listOf(5, 10, 20, 50), label = { tr("$it ayat", "$it verses") },
                selected = goals.readGoal,
            ) { scope.launch { repo.setReadGoal(it); delay(250); next() } }
            Step.DHIKR_GOAL -> QuestionStep(
                progress = 2, total = 2,
                question = tr("Berapa hitungan dzikir yang ingin kamu capai tiap hari?", "How much dhikr do you want to count each day?"),
                hint = tr("Dihitung dari tasbih di app dan widget.", "Counted from the tasbih in the app and widget."),
                options = listOf(33, 100, 300, 1000), label = { "$it×" },
                selected = goals.dhikrGoal,
            ) { scope.launch { repo.setDhikrGoal(it); delay(250); next() } }
            Step.WIDGETS -> WidgetsStep(::next)
            Step.READY -> ReadyStep(name, goals.readGoal, goals.dhikrGoal, onDone)
        }
    }
}

// ---------------------------------------------------------------- welcome

@Composable
private fun Welcome(onNext: () -> Unit) {
    val context = LocalContext.current
    Box(Modifier.fillMaxSize().background(Ink)) {
        Image(
            painterResource(R.drawable.hero_haram_night),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0f to Ink.copy(alpha = 0.55f), 0.5f to Ink.copy(alpha = 0.35f), 1f to Ink.copy(alpha = 0.95f))))
        Column(
            Modifier.fillMaxSize().safeDrawingPadding().padding(horizontal = 24.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("SUNNA", style = MaterialTheme.typography.labelLarge.copy(letterSpacing = 6.sp), color = Paper, modifier = Modifier.weight(1f))
                LangSwitch(Paper)
            }
            Spacer(Modifier.height(20.dp))
            Text(
                tr("Selamat datang di SUNNA", "Welcome to SUNNA"),
                style = MaterialTheme.typography.displaySmall,
                color = Paper,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                tr("Ayat harian, jadwal salat, dan tasbih, langsung di layar utama.", "Daily verse, prayer times and tasbih, right on your home screen."),
                style = MaterialTheme.typography.bodyLarge,
                color = Paper.copy(alpha = 0.75f),
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(24.dp))
            Box(Modifier.weight(1f), contentAlignment = Alignment.Center) { PhoneMock() }
            Spacer(Modifier.height(24.dp))
            Button(
                onClick = onNext,
                colors = ButtonDefaults.buttonColors(containerColor = Paper, contentColor = Ink),
                modifier = Modifier.fillMaxWidth().height(54.dp),
            ) { Text(tr("Lanjut", "Continue"), style = MaterialTheme.typography.titleMedium) }
            Spacer(Modifier.height(10.dp))
            Text(
                tr("Dengan melanjutkan, kamu menyetujui Kebijakan Privasi", "By continuing, you agree to the Privacy Policy"),
                style = MaterialTheme.typography.bodySmall,
                color = Paper.copy(alpha = 0.7f),
                textAlign = TextAlign.Center,
                modifier = Modifier.clickable {
                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(PRIVACY_URL)))
                },
            )
        }
    }
}

/** A small, dark "phone" with today's real ayah and sample prayer row, so new users see what SUNNA looks like. */
@Composable
private fun PhoneMock() {
    val context = LocalContext.current
    val lang = LocalLang.current
    val ayah = remember { AyahRepository(context).ayahFor(LocalDate.now()) }
    val arabic = ArabicFontChoice.SCHEHERAZADE_NEW.family()
    Surface(
        shape = RoundedCornerShape(34.dp),
        color = Color(0xFF111214),
        border = BorderStroke(6.dp, Color(0xFF26272B)),
        modifier = Modifier.width(250.dp).fillMaxHeight(),
    ) {
        Column(Modifier.padding(horizontal = 14.dp, vertical = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(Modifier.align(Alignment.CenterHorizontally).size(60.dp, 6.dp).clip(CircleShape).background(Color(0xFF26272B)))
            Text("SUNNA", style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 4.sp), color = Paper, modifier = Modifier.align(Alignment.CenterHorizontally))
            MiniPanel {
                Text(tr("JADWAL SALAT", "PRAYER TIMES"), style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp), color = Paper.copy(alpha = 0.6f))
                Spacer(Modifier.height(6.dp))
                PrayerRow(highlight = Prayer.ASHAR, iconSize = 14, textSize = 9)
            }
            MiniPanel {
                Text(tr("AYAT HARI INI", "TODAY'S VERSE"), style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp), color = MaterialTheme.colorScheme.tertiary)
                Spacer(Modifier.height(6.dp))
                Text(
                    ayah.arabic,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    style = TextStyle(fontFamily = arabic, fontSize = 14.sp, lineHeight = 26.sp, textDirection = TextDirection.Rtl, color = Paper),
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(
                    ayah.translation(lang),
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 10.sp, lineHeight = 14.sp),
                    color = Paper.copy(alpha = 0.8f),
                )
            }
            MiniPanel {
                Text(tr("TARGET HARI INI", "TODAY'S GOALS"), style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp), color = Paper.copy(alpha = 0.6f))
                Spacer(Modifier.height(6.dp))
                MiniGoal(tr("Baca 10 ayat", "Read 10 verses"), 0.7f)
                Spacer(Modifier.height(4.dp))
                MiniGoal(tr("Salat 5 waktu", "Five prayers"), 0.6f)
            }
        }
    }
}

@Composable
private fun MiniPanel(content: @Composable () -> Unit) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Color(0xFF08090B))
            .border(1.dp, Color(0xFF1F2023), RoundedCornerShape(12.dp)).padding(10.dp),
    ) { content() }
}

@Composable
private fun MiniGoal(title: String, fraction: Float) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(title, style = MaterialTheme.typography.bodySmall.copy(fontSize = 10.sp), color = Paper, modifier = Modifier.weight(1f))
        Box(Modifier.width(60.dp).height(4.dp).clip(CircleShape).background(Color(0xFF26272B))) {
            Box(Modifier.fillMaxHeight().fillMaxWidth(fraction).clip(CircleShape).background(MaterialTheme.colorScheme.tertiary))
        }
    }
}

/** Five salat with their icons; times come from [times] or show the name only. */
@Composable
private fun PrayerRow(highlight: Prayer?, iconSize: Int, textSize: Int, times: Map<Prayer, String> = emptyMap()) {
    val lang = LocalLang.current
    Row(Modifier.fillMaxWidth()) {
        listOf(Prayer.SUBUH, Prayer.DZUHUR, Prayer.ASHAR, Prayer.MAGHRIB, Prayer.ISYA).forEach { p ->
            val on = p == highlight
            Column(
                Modifier.weight(1f).clip(RoundedCornerShape(10.dp))
                    .background(if (on) MaterialTheme.colorScheme.tertiary.copy(alpha = 0.22f) else Color.Transparent)
                    .padding(vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Icon(painterResource(p.icon()), null, tint = if (on) MaterialTheme.colorScheme.tertiary else Paper.copy(alpha = 0.6f), modifier = Modifier.size(iconSize.dp))
                Spacer(Modifier.height(3.dp))
                Text(p.label(lang), style = TextStyle(fontSize = textSize.sp, color = Paper), maxLines = 1)
                times[p]?.let { Text(it, style = TextStyle(fontSize = (textSize + 3).sp, color = Paper)) }
            }
        }
    }
}

// ---------------------------------------------------------------- location

@Composable
private fun LocationStep(prayerVm: PrayerViewModel, onNext: () -> Unit) {
    val prayer by prayerVm.state.collectAsStateWithLifecycle()
    val ready = prayer as? PrayerState.Ready
    val clock = remember { DateTimeFormatter.ofPattern("HH.mm") }
    StepScaffold(
        primary = if (ready != null) tr("Lanjut", "Continue") else null,
        onPrimary = onNext,
        secondary = if (ready == null) tr("Nanti saja", "Later") else null,
        onSecondary = onNext,
    ) {
        Title(
            tr("Aktifkan lokasi supaya jadwal salat tepat", "Turn on location for accurate prayer times"),
            tr("Lokasi hanya dipakai untuk menghitung jadwal di HP. Tidak ada yang dikirim ke server SUNNA.", "Location is only used to calculate times on your phone. Nothing is sent to a SUNNA server."),
        )
        Spacer(Modifier.height(24.dp))
        Text(tr("Widget jadwal salat", "Prayer times widget"), style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(10.dp))
        Surface(shape = RoundedCornerShape(20.dp), color = Color(0xFF111214), border = BorderStroke(1.dp, Color(0xFF1F2023))) {
            Box(Modifier.padding(8.dp)) {
                PrayerRow(
                    highlight = ready?.let { (it.current ?: it.next).prayer } ?: Prayer.ASHAR,
                    iconSize = 22, textSize = 12,
                    times = ready?.today?.filter { it.prayer.isSalat }?.associate { it.prayer to clock.format(it.time) } ?: emptyMap(),
                )
            }
        }
        Spacer(Modifier.height(24.dp))
        if (ready != null) {
            Text("${tr("Lokasi", "Location")}: ${ready.location.name}", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.tertiary)
        } else {
            LocationSetupCard(prayerVm)
        }
    }
}

// ---------------------------------------------------------------- name (chat style)

@Composable
private fun NameStep(onSubmit: (String) -> Unit) {
    var text by rememberSaveable { mutableStateOf("") }
    val greeting = tr(
        "Assalamu'alaikum! Aku SUNNA, teman harianmu untuk ayat, salat, dan dzikir.\n\nSebelum mulai, kamu mau dipanggil siapa?",
        "Assalamu'alaikum! I'm SUNNA, your daily companion for verses, prayer and dhikr.\n\nBefore we start, what should I call you?",
    )
    Column(Modifier.fillMaxSize().safeDrawingPadding().imePadding().padding(horizontal = 24.dp, vertical = 16.dp)) {
        Crescent(Modifier.align(Alignment.CenterHorizontally))
        Spacer(Modifier.height(28.dp))
        Typewriter(greeting, MaterialTheme.typography.headlineSmall)
        Spacer(Modifier.weight(1f))
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it.take(30) },
                singleLine = true,
                placeholder = { Text(tr("Nama panggilan", "Your first name")) },
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = { if (text.isNotBlank()) onSubmit(text) }),
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                    focusedBorderColor = MaterialTheme.colorScheme.tertiary,
                ),
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(10.dp))
            SendButton(enabled = text.isNotBlank()) { onSubmit(text) }
        }
        TextButton(onClick = { onSubmit("") }, modifier = Modifier.align(Alignment.End)) {
            Text(tr("Lewati", "Skip"), color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun SendButton(enabled: Boolean, onClick: () -> Unit) {
    Box(
        Modifier.size(52.dp).clip(CircleShape)
            .background(if (enabled) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.outline)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text("→", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.background)
    }
}

/** Text that types itself out, like a message being written. */
@Composable
private fun Typewriter(text: String, style: TextStyle) {
    var shown by remember(text) { mutableIntStateOf(0) }
    LaunchedEffect(text) {
        while (shown < text.length) {
            delay(if (text[shown] == '\n') 160 else 18)
            shown++
        }
    }
    Text(text.take(shown), style = style)
}

// ---------------------------------------------------------------- focus (what to improve)

/**
 * The user writes what they want to work on. With the assistant set up, Gemini picks the themes
 * and writes personal reminder lines (filtered in Assistant.safeReminder); otherwise, or if the
 * call fails, the user just picks themes by hand. Verses always come from the curated dataset.
 */
@Composable
private fun FocusStep(name: String, onDone: (List<FocusTheme>, String, Assistant.FocusPlan?) -> Unit) {
    val context = LocalContext.current
    val lang = LocalLang.current
    var text by rememberSaveable { mutableStateOf("") }
    var phase by rememberSaveable { mutableIntStateOf(0) } // 0 write, 1 thinking, 2 review
    var plan by remember { mutableStateOf<Assistant.FocusPlan?>(null) }
    var picked by remember { mutableStateOf(listOf<FocusTheme>()) }
    var failed by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val canAi = remember { Assistant.available(context) }

    fun submit() {
        if (!canAi || text.isBlank()) { failed = canAi && text.isNotBlank(); phase = 2; return }
        phase = 1
        scope.launch {
            runCatching { Assistant.planFocus(text) }
                .onSuccess { plan = it; picked = it.themes }
                .onFailure { failed = true }
            phase = 2
        }
    }

    Column(Modifier.fillMaxSize().safeDrawingPadding().imePadding().padding(horizontal = 24.dp, vertical = 16.dp)) {
        Crescent(Modifier.align(Alignment.CenterHorizontally))
        Spacer(Modifier.height(28.dp))
        when (phase) {
            0 -> {
                val hi = if (name.isBlank()) "" else "$name, "
                Typewriter(
                    lang.t(
                        "${hi}apa yang ingin kamu perbaiki atau perdalam dari dirimu?\n\nCeritakan singkat saja, misalnya: salatku masih sering bolong dan aku gampang marah.",
                        "${hi}what would you like to improve or grow in?\n\nKeep it short, for example: I often miss prayers and I lose my temper easily.",
                    ).replaceFirstChar { it.uppercase() },
                    MaterialTheme.typography.headlineSmall,
                )
                Spacer(Modifier.weight(1f))
                Row(verticalAlignment = Alignment.Bottom) {
                    OutlinedTextField(
                        value = text,
                        onValueChange = { text = it.take(500) },
                        placeholder = { Text(tr("Tulis di sini…", "Write here…")) },
                        maxLines = 5,
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                            focusedBorderColor = MaterialTheme.colorScheme.tertiary,
                        ),
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(Modifier.width(10.dp))
                    SendButton(enabled = text.isNotBlank()) { submit() }
                }
                Text(
                    tr("Tulisanmu dikirim ke Google AI untuk memilih tema dan menulis pengingat. Jangan tulis data pribadi.", "Your note is sent to Google AI to pick themes and write reminders. Leave out personal details."),
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 10.dp),
                )
                TextButton(onClick = { text = ""; phase = 2 }, modifier = Modifier.align(Alignment.End)) {
                    Text(tr("Pilih sendiri", "Pick myself"), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            1 -> {
                Typewriter(tr("Sebentar, SUNNA lagi menyiapkan pengingat buat kamu…", "One moment, SUNNA is preparing your reminders…"), MaterialTheme.typography.headlineSmall)
                Spacer(Modifier.weight(1f))
            }
            else -> {
                val p = plan
                Typewriter(
                    when {
                        p != null -> tr("Ini fokusmu. Ayat harian dan pengingat di widget akan mengarah ke sini. Boleh diubah.", "Here's your focus. Your daily verse and widget reminders will lean this way. Feel free to change it.")
                        failed -> tr("Maaf, SUNNA belum bisa membaca ceritamu sekarang. Pilih sendiri fokusmu, maksimal 3.", "Sorry, SUNNA couldn't read that right now. Pick your focus yourself, up to 3.")
                        else -> tr("Pilih fokusmu, maksimal 3. Ayat harian akan diambil dari tema ini.", "Pick your focus, up to 3. Your daily verse will be drawn from these themes.")
                    },
                    MaterialTheme.typography.titleLarge,
                )
                Spacer(Modifier.height(20.dp))
                FocusPicker(picked, { picked = it })
                if (p != null && p.remindersId.isNotEmpty()) {
                    Spacer(Modifier.height(24.dp))
                    Text(tr("CONTOH PENGINGAT", "SAMPLE REMINDERS"), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                    Spacer(Modifier.height(8.dp))
                    (if (lang == AppLang.EN) p.remindersEn else p.remindersId).ifEmpty { p.remindersId }.take(2).forEach {
                        Text("“$it”", style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(vertical = 4.dp))
                    }
                }
                Spacer(Modifier.weight(1f))
                Button(
                    onClick = { onDone(picked, text, plan) },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.onBackground, contentColor = MaterialTheme.colorScheme.background),
                    modifier = Modifier.fillMaxWidth().height(54.dp),
                ) { Text(tr("Lanjut", "Continue"), style = MaterialTheme.typography.titleMedium) }
            }
        }
    }
}

// ---------------------------------------------------------------- questions

@Composable
private fun <T> QuestionStep(
    progress: Int,
    total: Int,
    question: String,
    hint: String,
    options: List<T>,
    label: @Composable (T) -> String,
    selected: T,
    onPick: (T) -> Unit,
) {
    var picked by remember { mutableStateOf<T?>(null) }
    val bar by animateFloatAsState(progress / total.toFloat(), tween(600), label = "progress")
    Column(Modifier.fillMaxSize().safeDrawingPadding().padding(horizontal = 24.dp, vertical = 16.dp)) {
        Crescent(Modifier.align(Alignment.CenterHorizontally))
        Spacer(Modifier.height(16.dp))
        Box(Modifier.fillMaxWidth().height(6.dp).clip(CircleShape).background(MaterialTheme.colorScheme.outline)) {
            Box(Modifier.fillMaxHeight().fillMaxWidth(bar).clip(CircleShape).background(MaterialTheme.colorScheme.tertiary))
        }
        Spacer(Modifier.height(28.dp))
        Typewriter(question, MaterialTheme.typography.headlineSmall)
        Spacer(Modifier.height(8.dp))
        Text(hint, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(28.dp))
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            options.forEach { o ->
                val on = (picked ?: selected) == o
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (on) MaterialTheme.colorScheme.tertiary.copy(alpha = 0.15f) else MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, if (on) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth().clickable { picked = o; onPick(o) },
                ) {
                    Row(Modifier.padding(horizontal = 20.dp, vertical = 18.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(label(o), style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                        if (on) Text("✓", color = MaterialTheme.colorScheme.tertiary, style = MaterialTheme.typography.titleMedium)
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------- widgets

@Composable
private fun WidgetsStep(onNext: () -> Unit) {
    StepScaffold(primary = tr("Lanjut", "Continue"), onPrimary = onNext) {
        Title(
            tr("Fitur utama SUNNA ada di widget", "SUNNA lives in its widgets"),
            tr("Geser, pilih, pasang. Bisa ditambah nanti dari Pengaturan.", "Swipe, pick, add. You can add more later from Settings."),
        )
        Spacer(Modifier.height(24.dp))
        WidgetGuide()
        Spacer(Modifier.height(24.dp))
        WidgetThemeOptions()
    }
}

// ---------------------------------------------------------------- ready

@Composable
private fun ReadyStep(name: String, readGoal: Int, dhikrGoal: Int, onDone: () -> Unit) {
    val pulse = rememberInfiniteTransition(label = "rings")
    val grow by pulse.animateFloat(0f, 1f, infiniteRepeatable(tween(2600, easing = LinearEasing), RepeatMode.Restart), label = "grow")
    val ring = MaterialTheme.colorScheme.tertiary
    Box(Modifier.fillMaxSize().safeDrawingPadding()) {
        Canvas(Modifier.fillMaxWidth().height(420.dp).align(Alignment.TopCenter)) {
            val c = center.copy(y = size.height * 0.42f)
            for (i in 0 until 3) {
                val t = (grow + i / 3f) % 1f
                drawCircle(ring.copy(alpha = (1f - t) * 0.35f), radius = 60.dp.toPx() + t * size.width * 0.55f, center = c, style = Stroke(3.dp.toPx()))
            }
        }
        Column(
            Modifier.fillMaxSize().padding(horizontal = 28.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(130.dp))
            Crescent(size = 72)
            Spacer(Modifier.height(28.dp))
            Text(
                if (name.isNotBlank()) tr("$name, semuanya sudah siap.", "$name, you're all set.") else tr("Semuanya sudah siap.", "You're all set."),
                style = MaterialTheme.typography.headlineSmall,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(14.dp))
            Text(
                tr(
                    "Target harianmu: baca $readGoal ayat dan dzikir $dhikrGoal×. Pantau di Beranda atau widget Target Harian.",
                    "Your daily goals: read $readGoal verses and $dhikrGoal× dhikr. Track them on Home or with the Daily Goals widget.",
                ),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.weight(1f))
            Button(
                onClick = onDone,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.tertiary, contentColor = MaterialTheme.colorScheme.background),
                modifier = Modifier.fillMaxWidth().height(54.dp),
            ) { Text(tr("Mulai", "Start"), style = MaterialTheme.typography.titleMedium) }
        }
    }
}

// ---------------------------------------------------------------- shared bits

/** The app's own crescent mark, in a soft emerald circle. */
@Composable
private fun Crescent(modifier: Modifier = Modifier, size: Int = 56) {
    Box(
        modifier.size(size.dp).clip(CircleShape).background(MaterialTheme.colorScheme.tertiary.copy(alpha = 0.18f)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painterResource(R.drawable.ic_launcher_monochrome),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.tertiary,
            modifier = Modifier.size((size * 1.6f).dp),
        )
    }
}

@Composable
private fun StepScaffold(
    primary: String?,
    onPrimary: () -> Unit,
    secondary: String? = null,
    onSecondary: () -> Unit = {},
    content: @Composable () -> Unit,
) {
    Column(Modifier.fillMaxSize().safeDrawingPadding().padding(horizontal = 24.dp, vertical = 16.dp)) {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            Spacer(Modifier.height(16.dp))
            content()
        }
        Spacer(Modifier.height(12.dp))
        if (primary != null) {
            Button(onClick = onPrimary, modifier = Modifier.fillMaxWidth().height(54.dp)) {
                Text(primary, style = MaterialTheme.typography.titleMedium)
            }
        }
        if (secondary != null) {
            TextButton(onClick = onSecondary, modifier = Modifier.fillMaxWidth()) {
                Text(secondary, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun Title(title: String, body: String) {
    Text(title, style = MaterialTheme.typography.headlineMedium)
    Spacer(Modifier.height(12.dp))
    Text(body, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

/** Shows the other language, so a new user can switch before reading anything. */
@Composable
private fun LangSwitch(color: Color) {
    val context = LocalContext.current
    val repo = remember { SettingsRepository(context) }
    val scope = rememberCoroutineScope()
    val other = if (LocalLang.current == AppLang.EN) AppLang.ID else AppLang.EN
    TextButton(onClick = { scope.launch { repo.setAppLang(other) } }) {
        Text(other.label, color = color)
    }
}
