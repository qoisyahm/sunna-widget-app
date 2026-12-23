package id.sunna.app

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.runtime.CompositionLocalProvider
import id.sunna.app.data.AppLang
import id.sunna.app.data.AppTheme
import id.sunna.app.ui.LocalLang
import id.sunna.app.ui.tr
import id.sunna.app.data.SettingsRepository
import id.sunna.app.ui.home.HomeScreen
import id.sunna.app.ui.onboarding.OnboardingScreen
import id.sunna.app.ui.salat.PrayerViewModel
import id.sunna.app.ui.salat.SalatScreen
import id.sunna.app.ui.settings.SettingsScreen
import id.sunna.app.ui.settings.SourcesScreen
import id.sunna.app.ui.tasbih.TasbihScreen
import id.sunna.app.ui.quran.QuranScreen
import id.sunna.app.ui.quran.ReaderScreen
import kotlinx.coroutines.flow.first
import id.sunna.app.ui.theme.SunnaTheme
import id.sunna.app.ui.theme.Motion
import id.sunna.app.ui.theme.pressScale
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.interaction.MutableInteractionSource
import id.sunna.app.widget.WidgetUpdater
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

private enum class Tab(val label: String, val en: String) { BERANDA("Beranda", "Home"), QURAN("Quran", "Quran"), SALAT("Salat", "Prayer"), TASBIH("Tasbih", "Tasbih") }
private enum class Page { TABS, READER, CHAT, SETTINGS, SOURCES }

class MainActivity : ComponentActivity() {
    // Tab asked for by a widget tap; the timestamp makes a repeated tap count again.
    private val requested = mutableStateOf<Pair<String, Long>?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (savedInstanceState == null) readTab(intent)
        WidgetUpdater.schedule(this)
        setContent { Root(requested.value) }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        readTab(intent)
    }

    private fun readTab(intent: Intent?) {
        intent?.getStringExtra(EXTRA_TAB)?.let { requested.value = it to System.nanoTime() }
    }

    companion object {
        const val EXTRA_TAB = "tab"
        const val TAB_BERANDA = "beranda"
        const val TAB_SALAT = "salat"
        const val TAB_TASBIH = "tasbih"
        const val TAB_QURAN = "quran"
        /** Opens the reader at the saved spot. */
        const val TAB_CONTINUE = "continue"
    }
}

@Composable
private fun Root(requested: Pair<String, Long>?) {
    val context = LocalContext.current
    val repo = remember { SettingsRepository(context) }
    val scope = rememberCoroutineScope()
    val appTheme by repo.appTheme.collectAsState(AppTheme.SISTEM)
    val lang by repo.appLang.collectAsState(AppLang.ID)
    // null while DataStore loads, so returning users never see onboarding flash by.
    val onboarded by remember { repo.onboarded.map<Boolean, Boolean?> { it } }.collectAsState(null)
    val dark = when (appTheme) {
        AppTheme.SISTEM -> isSystemInDarkTheme()
        AppTheme.TERANG -> false
        AppTheme.GELAP -> true
    }
    val prayerVm: PrayerViewModel = viewModel()
    val view = LocalView.current
    // The app theme can differ from the system one, so status/nav bar icons follow the app.
    SideEffect {
        val window = (view.context as Activity).window
        WindowCompat.getInsetsController(window, view).apply {
            isAppearanceLightStatusBars = !dark
            isAppearanceLightNavigationBars = !dark
        }
    }

    CompositionLocalProvider(LocalLang provides lang) {
        SunnaTheme(dark = dark) {
            Surface(color = MaterialTheme.colorScheme.background, modifier = Modifier.fillMaxSize()) {
                when (onboarded) {
                    null -> Unit
                    false -> OnboardingScreen(prayerVm) { scope.launch { repo.setOnboarded() } }
                    true -> App(requested, prayerVm)
                }
            }
        }
    }
}

@Composable
private fun App(requested: Pair<String, Long>?, prayerVm: PrayerViewModel) {
    var tab by rememberSaveable { mutableStateOf(Tab.BERANDA) }
    var page by rememberSaveable { mutableStateOf(Page.TABS) }
    var readerSurah by rememberSaveable { mutableStateOf(1) }
    var readerAyah by rememberSaveable { mutableStateOf(1) }
    val context = LocalContext.current
    // Where the reader's back goes: the chat when a verse card was tapped there, else the tabs.
    var readerFrom by rememberSaveable { mutableStateOf(Page.TABS) }
    val openReader: (Int, Int) -> Unit = { s, a -> readerFrom = if (page == Page.CHAT) Page.CHAT else Page.TABS; readerSurah = s; readerAyah = a; page = Page.READER }
    LaunchedEffect(requested) {
        val target = when (requested?.first) {
            MainActivity.TAB_SALAT -> Tab.SALAT
            MainActivity.TAB_TASBIH -> Tab.TASBIH
            MainActivity.TAB_BERANDA -> Tab.BERANDA
            MainActivity.TAB_QURAN -> Tab.QURAN
            MainActivity.TAB_CONTINUE -> {
                val r = SettingsRepository(context).reading.first()
                tab = Tab.QURAN
                if (r.surah > 0) openReader(r.surah, r.ayah) else page = Page.TABS
                return@LaunchedEffect
            }
            else -> return@LaunchedEffect
        }
        tab = target
        page = Page.TABS
    }
    BackHandler(enabled = page != Page.TABS) {
        page = when (page) { Page.SOURCES -> Page.SETTINGS; Page.READER -> readerFrom; else -> Page.TABS }
    }
    BackHandler(enabled = page == Page.TABS && tab != Tab.BERANDA) { tab = Tab.BERANDA }

    Column(Modifier.statusBarsPadding()) {
        // iOS-style push for pages (new one slides in from the right), soft cross-fade between tabs.
        // The bar below already covers the navigation inset, so imePadding inside must not add it again.
        Box(Modifier.weight(1f).consumeWindowInsets(WindowInsets.navigationBars)) {
        AnimatedContent(
            page,
            transitionSpec = {
                val forward = targetState.ordinal > initialState.ordinal
                val dir = if (forward) 1 else -1
                (slideInHorizontally(Motion.soft()) { w -> w * dir } + fadeIn(tween(220)))
                    .togetherWith(slideOutHorizontally(Motion.soft()) { w -> -w * dir / 4 } + fadeOut(tween(220)))
            },
            label = "page",
            modifier = Modifier.fillMaxSize(),
        ) { p ->
            when (p) {
                Page.SETTINGS -> SettingsScreen(prayerVm, onBack = { page = Page.TABS }, openSources = { page = Page.SOURCES })
                Page.SOURCES -> SourcesScreen(onBack = { page = Page.SETTINGS })
                Page.CHAT -> id.sunna.app.ui.chat.ChatScreen(openReader, onBack = { page = Page.TABS })
                Page.READER -> androidx.compose.runtime.key(readerSurah) {
                    ReaderScreen(readerSurah, readerAyah, onBack = { page = readerFrom }, openSurah = { readerSurah = it; readerAyah = 1 })
                }
                Page.TABS -> AnimatedContent(
                    tab,
                    transitionSpec = {
                        (fadeIn(tween(260, 60)) + scaleIn(tween(260, 60), initialScale = 0.985f))
                            .togetherWith(fadeOut(tween(120)))
                    },
                    label = "tab",
                ) { t ->
                    when (t) {
                        Tab.BERANDA -> HomeScreen(prayerVm, openSalat = { tab = Tab.SALAT }, openSettings = { page = Page.SETTINGS }, openReader = openReader)
                        Tab.QURAN -> QuranScreen(openReader)
                        Tab.SALAT -> SalatScreen(prayerVm)
                        Tab.TASBIH -> TasbihScreen()
                    }
                }
            }
        }
        // Assistant bubble. Hidden on Tasbih, where the whole screen is the counter.
        androidx.compose.animation.AnimatedVisibility(
            visible = page == Page.TABS && tab != Tab.TASBIH,
            enter = fadeIn(tween(200)) + scaleIn(tween(200), initialScale = 0.8f),
            exit = fadeOut(tween(120)) + scaleOut(tween(120), targetScale = 0.8f),
            modifier = Modifier.align(Alignment.BottomEnd).padding(end = 20.dp, bottom = 20.dp),
        ) { AssistantBubble { page = Page.CHAT } }
        }
        if (page == Page.TABS) BottomTabs(tab) { tab = it } else Spacer(Modifier.navigationBarsPadding())
    }
}

@Composable
private fun AssistantBubble(onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    Box(
        Modifier
            .size(56.dp)
            .pressScale(interaction, 0.9f)
            .background(MaterialTheme.colorScheme.onBackground, CircleShape)
            .clickable(interaction, indication = null, onClickLabel = tr("Tanya SUNNA AI", "Ask SUNNA AI"), onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        androidx.compose.material3.Icon(
            androidx.compose.ui.res.painterResource(R.drawable.ic_chat),
            contentDescription = tr("Tanya SUNNA AI", "Ask SUNNA AI"),
            tint = MaterialTheme.colorScheme.background,
            modifier = Modifier.size(26.dp),
        )
    }
}

@Composable
private fun BottomTabs(current: Tab, onSelect: (Tab) -> Unit) {
    HorizontalDivider(color = MaterialTheme.colorScheme.outline)
    Row(Modifier.navigationBarsPadding().fillMaxWidth()) {
        Tab.entries.forEach { t ->
            val selected = t == current
            val interaction = remember { MutableInteractionSource() }
            val dotWidth by animateDpAsState(if (selected) 14.dp else 4.dp, Motion.snappy(), label = "dot")
            val textColor by animateColorAsState(
                if (selected) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.onSurfaceVariant, label = "tabText",
            )
            Column(
                Modifier
                    .weight(1f)
                    .pressScale(interaction, 0.92f)
                    .clickable(interaction, indication = null) { onSelect(t) }
                    .padding(vertical = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    tr(t.label, t.en),
                    style = MaterialTheme.typography.labelLarge,
                    color = textColor,
                )
                Spacer(Modifier.height(6.dp))
                Box(
                    Modifier
                        .size(dotWidth, 4.dp)
                        .background(if (selected) MaterialTheme.colorScheme.tertiary else Color.Transparent, CircleShape),
                )
            }
        }
    }
}
