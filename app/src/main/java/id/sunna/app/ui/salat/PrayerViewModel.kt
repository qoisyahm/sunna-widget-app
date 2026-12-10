package id.sunna.app.ui.salat

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import id.sunna.app.data.LocationRepository
import id.sunna.app.data.PrayerCalculator
import id.sunna.app.data.PrayerTime
import id.sunna.app.data.SavedLocation
import id.sunna.app.data.SettingsRepository
import id.sunna.app.data.hijriLabel
import id.sunna.app.widget.WidgetUpdater
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Duration
import java.time.ZonedDateTime

sealed interface PrayerState {
    data object Loading : PrayerState
    data object NeedsLocation : PrayerState
    data class Ready(
        val location: SavedLocation,
        val hijri: String,
        val today: List<PrayerTime>,
        val current: PrayerTime?,
        val next: PrayerTime,
        val remaining: Duration,
    ) : PrayerState
}

class PrayerViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = LocationRepository(app)
    val detecting = MutableStateFlow(false)
    val detectFailed = MutableStateFlow(false)

    private val clock = flow {
        while (true) {
            emit(ZonedDateTime.now())
            delay(1000 - System.currentTimeMillis() % 1000)
        }
    }

    val state: StateFlow<PrayerState> = combine(repo.location, clock, SettingsRepository(app).appLang) { loc, now, lang ->
        if (loc == null) return@combine PrayerState.NeedsLocation
        val (current, next) = PrayerCalculator.currentAndNext(loc.lat, loc.lon, now)
        PrayerState.Ready(
            location = loc,
            hijri = hijriLabel(now.toLocalDate(), lang),
            today = PrayerCalculator.forDay(loc.lat, loc.lon, now.toLocalDate(), now.zone),
            current = current,
            next = next,
            remaining = Duration.between(now, next.time),
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), PrayerState.Loading)

    fun useDeviceLocation() = viewModelScope.launch {
        detecting.value = true
        detectFailed.value = false
        val found = repo.detect()
        if (found != null) save(found) else detectFailed.value = true
        detecting.value = false
    }

    fun chooseCity(city: SavedLocation) = viewModelScope.launch { save(city) }

    private suspend fun save(location: SavedLocation) {
        repo.save(location)
        WidgetUpdater.refreshNow(getApplication())
    }
}
