package id.sunna.app.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import id.sunna.app.data.AppLang

/** The app language from Settings, provided once at the root. */
val LocalLang = staticCompositionLocalOf { AppLang.ID }

/** Indonesian and English side by side, so a missing translation is easy to spot. */
@Composable
@ReadOnlyComposable
fun tr(id: String, en: String): String = LocalLang.current.t(id, en)
