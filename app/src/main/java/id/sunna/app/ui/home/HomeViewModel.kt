package id.sunna.app.ui.home

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import id.sunna.app.data.Ayah
import id.sunna.app.data.AyahRepository
import id.sunna.app.data.FocusTheme
import id.sunna.app.data.SettingsRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import java.time.LocalDate

data class HomeState(val date: LocalDate, val ayah: Ayah?, val focus: List<FocusTheme> = emptyList())

class HomeViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = AyahRepository(app)
    private val settings = SettingsRepository(app)
    private val _state = MutableStateFlow(HomeState(LocalDate.now(), null))
    val state: StateFlow<HomeState> = _state

    /** Called on every resume, so the ayah flips after midnight (or a focus change) without restarting the app. */
    fun refresh() {
        viewModelScope.launch(Dispatchers.IO) {
            val today = LocalDate.now()
            val focus = settings.focus.first()
            val s = _state.value
            if (s.ayah != null && s.date == today && s.focus == focus) return@launch
            _state.value = HomeState(today, repo.ayahFor(today, focus), focus)
        }
    }
}
