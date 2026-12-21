package id.sunna.app.ui.quran

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer

/**
 * Streams Mishary Alafasy's recitation (everyayah.com, 128 kbps), one file per verse.
 * Playing a surah queues every verse so playback runs on to the end.
 * Lives only while the reader screen is open; audio stops when the user leaves.
 */
class RecitationPlayer(context: Context) {
    private val player = ExoPlayer.Builder(context).build()

    /** Verse currently loaded (playing or paused), or null when idle. */
    var current by mutableStateOf<Int?>(null)
        private set
    var playing by mutableStateOf(false)
        private set
    var loading by mutableStateOf(false)
        private set
    var failed by mutableStateOf(false)
        private set

    /** True when the whole surah is queued, false for a single verse. */
    var wholeSurah by mutableStateOf(false)
        private set

    init {
        player.addListener(object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                playing = isPlaying
            }

            override fun onPlaybackStateChanged(state: Int) {
                loading = state == Player.STATE_BUFFERING
                if (state == Player.STATE_ENDED) stop()
            }

            override fun onMediaItemTransition(item: MediaItem?, reason: Int) {
                current = item?.mediaId?.toIntOrNull()
            }

            override fun onPlayerError(error: PlaybackException) {
                stop()
                failed = true
            }
        })
    }

    fun playAyah(surah: Int, ayah: Int) = start(surah, listOf(ayah), whole = false)

    fun playSurah(surah: Int, ayahCount: Int, from: Int = 1) =
        start(surah, (from..ayahCount).toList(), whole = true)

    /** Pause/resume what is loaded. */
    fun toggle() {
        if (player.isPlaying) player.pause() else player.play()
    }

    fun stop() {
        player.stop()
        player.clearMediaItems()
        current = null
        failed = false
        playing = false
        loading = false
        wholeSurah = false
    }

    fun release() = player.release()

    private fun start(surah: Int, ayahs: List<Int>, whole: Boolean) {
        failed = false
        wholeSurah = whole
        player.setMediaItems(ayahs.map { item(surah, it) })
        player.prepare()
        player.play()
        current = ayahs.first()
    }

    private fun item(surah: Int, ayah: Int) = MediaItem.Builder()
        .setMediaId(ayah.toString())
        .setUri("https://everyayah.com/data/Alafasy_128kbps/%03d%03d.mp3".format(surah, ayah))
        .build()
}
