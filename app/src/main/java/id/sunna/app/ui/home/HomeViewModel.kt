package id.sunna.app.ui.home

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import id.sunna.app.data.Ayah
import id.sunna.app.data.AyahRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import java.time.LocalDate

data class HomeState(val date: LocalDate, val ayah: Ayah?)

class HomeViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = AyahRepository(app)
    private val _state = MutableStateFlow(HomeState(LocalDate.now(), null))
    val state: StateFlow<HomeState> = _state

    /** Called on every resume, so the ayah flips after midnight without restarting the app. */
    fun refresh() {
        val today = LocalDate.now()
        if (_state.value.ayah != null && _state.value.date == today) return
        viewModelScope.launch(Dispatchers.IO) {
            _state.value = HomeState(today, repo.ayahFor(today))
        }
    }
}
