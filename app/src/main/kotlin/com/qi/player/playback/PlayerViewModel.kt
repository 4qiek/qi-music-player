package com.qi.player.playback

import android.app.Application
import android.content.ComponentName
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.qi.player.QiApplication
import com.qi.player.data.Song
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.abs

/** 播放页与迷你播放条共用的完整状态。 */
data class PlayerUiState(
    val ready: Boolean = false,
    val current: Song? = null,
    val queue: List<Song> = emptyList(),
    val index: Int = 0,
    val isPlaying: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val shuffleEnabled: Boolean = false,
    val repeatMode: Int = Player.REPEAT_MODE_OFF,
    val playbackSpeed: Float = 1f,
    val sleepTimerEndsAt: Long = 0L,
    val canGoNext: Boolean = false,
    val canGoPrevious: Boolean = false,
    val error: String? = null,
)

/**
 * UI 侧的 MediaController 封装。播放实例留在 PlaybackService，Activity 重建不会打断音乐。
 */
class PlayerViewModel(app: Application) : AndroidViewModel(app) {
    private val qi = app as QiApplication
    val settings = qi.settings
    val libraryStore = qi.libraryStore

    private val _ui = MutableStateFlow(PlayerUiState())
    val ui: StateFlow<PlayerUiState> = _ui.asStateFlow()

    private var controller: MediaController? = null
    private var ticker: Job? = null
    private var fadeJob: Job? = null
    private var sleepJob: Job? = null
    private var lastVolume = 1f
    private var queue: List<Song> = emptyList()
    private var restored = false
    private var pendingPlay: Pair<List<Song>, Int>? = null

    private val listener = object : Player.Listener {
        override fun onEvents(player: Player, events: Player.Events) = syncFromController()
        override fun onIsPlayingChanged(isPlaying: Boolean) = syncFromController()
        override fun onPlaybackStateChanged(playbackState: Int) = syncFromController()
        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            syncFromController()
            _ui.value.current?.let { qi.libraryStore.markPlayed(it.uri) }
            val c = controller
            if (c != null && settings.state.value.crossfade) fadeIn(c)
        }
        override fun onPlayerError(error: PlaybackException) {
            val c = controller
            _ui.value = _ui.value.copy(error = error.message ?: "当前音频无法播放")
            if (c != null && c.mediaItemCount > 1) c.seekToNextMediaItem()
        }
    }

    init {
        connect()
        val sleepAt = settings.state.value.sleepTimerEndsAt
        if (sleepAt > System.currentTimeMillis()) scheduleSleep(sleepAt) else settings.setSleepTimerEndsAt(0L)
    }

    private fun connect() {
        val token = SessionToken(getApplication(), ComponentName(getApplication(), PlaybackService::class.java))
        val future = MediaController.Builder(getApplication(), token).buildAsync()
        future.addListener({
            runCatching { future.get() }.onSuccess { c ->
                controller = c
                c.addListener(listener)
                c.repeatMode = settings.state.value.repeatMode
                c.shuffleModeEnabled = settings.state.value.shuffle
                c.setPlaybackParameters(PlaybackParameters(settings.state.value.playbackSpeed))
                pendingPlay?.let { (songs, index) ->
                    c.setMediaItems(songs.map { it.toMediaItem() }, index, 0L)
                    c.prepare()
                    c.play()
                    qi.libraryStore.markPlayed(songs[index].uri)
                    pendingPlay = null
                }
                syncFromController()
                _ui.value = _ui.value.copy(ready = true)
                startTicker()
            }.onFailure {
                _ui.value = _ui.value.copy(error = "播放服务连接失败")
            }
        }, ContextCompat.getMainExecutor(getApplication()))
    }

    private fun syncFromController() {
        val c = controller ?: return
        val count = c.mediaItemCount
        val previousByUri = queue.associateBy { it.uri }
        queue = (0 until count).map { i ->
            val item = c.getMediaItemAt(i)
            previousByUri[item.mediaId] ?: item.toFallbackSong()
        }
        val idx = c.currentMediaItemIndex.coerceIn(0, count.coerceAtLeast(1) - 1)
        val current = if (count > 0) queue.getOrNull(idx) else null
        val duration = c.duration.takeIf { it != C.TIME_UNSET }?.coerceAtLeast(0L) ?: current?.durationMs ?: 0L
        _ui.value = _ui.value.copy(
            current = current,
            queue = queue,
            index = idx,
            isPlaying = c.isPlaying,
            positionMs = c.currentPosition.coerceAtLeast(0L),
            durationMs = duration,
            shuffleEnabled = c.shuffleModeEnabled,
            repeatMode = c.repeatMode,
            playbackSpeed = c.playbackParameters.speed,
            canGoNext = c.hasNextMediaItem(),
            canGoPrevious = c.hasPreviousMediaItem() || c.currentPosition > 3_000L,
        )
    }

    private fun MediaItem.toFallbackSong(): Song = Song(
        id = mediaId.hashCode().toLong(),
        uri = mediaId,
        title = mediaMetadata.title?.toString().orEmpty(),
        artist = mediaMetadata.artist?.toString().orEmpty(),
        album = mediaMetadata.albumTitle?.toString().orEmpty(),
        albumId = 0L,
        durationMs = 0L,
        folder = "",
        mimeType = "audio/*",
    )

    // ---------------------------------------------------------------- 队列

    fun playSongs(songs: List<Song>, startIndex: Int) {
        if (songs.isEmpty()) return
        val index = startIndex.coerceIn(0, songs.lastIndex)
        val c = controller
        queue = songs.toList()
        _ui.value = _ui.value.copy(current = songs[index], queue = queue, index = index, positionMs = 0L, durationMs = songs[index].durationMs)
        if (c == null) { pendingPlay = songs to index; return }
        c.setMediaItems(queue.map { it.toMediaItem() }, index, 0L)
        c.prepare()
        c.play()
        qi.libraryStore.markPlayed(songs[index].uri)
        saveSession()
    }

    fun playUri(uri: String, title: String? = null) {
        val song = Song(
            id = uri.hashCode().toLong(), uri = uri,
            title = title ?: uri.substringAfterLast('/').substringBeforeLast('.'),
            artist = "", album = "", albumId = 0L, durationMs = 0L, folder = "", mimeType = "audio/*",
        )
        playSongs(listOf(song), 0)
    }

    fun playNext(song: Song) {
        val c = controller ?: return
        if (queue.isEmpty()) { playSongs(listOf(song), 0); return }
        val insertAt = (c.currentMediaItemIndex + 1).coerceIn(0, c.mediaItemCount)
        c.addMediaItem(insertAt, song.toMediaItem())
        queue = queue.toMutableList().apply { add(insertAt, song) }
        syncFromController()
    }

    fun addToQueue(song: Song) {
        val c = controller ?: return
        if (queue.isEmpty()) { playSongs(listOf(song), 0); return }
        c.addMediaItem(song.toMediaItem())
        queue = queue + song
        syncFromController()
    }

    fun skipToQueueItem(index: Int) {
        val c = controller ?: return
        if (index !in queue.indices) return
        c.seekTo(index, 0L)
        c.play()
    }

    fun removeQueueItem(index: Int) {
        val c = controller ?: return
        if (index !in queue.indices || queue.size <= 1) return
        c.removeMediaItem(index)
        queue = queue.toMutableList().also { it.removeAt(index) }
        syncFromController()
        saveSession()
    }

    fun moveQueueItem(from: Int, to: Int) {
        val c = controller ?: return
        if (from !in queue.indices || to !in queue.indices || from == to) return
        c.moveMediaItem(from, to)
        queue = queue.toMutableList().apply { add(to, removeAt(from)) }
        syncFromController()
    }

    fun clearUpcoming() {
        val c = controller ?: return
        val start = (c.currentMediaItemIndex + 1).coerceAtMost(queue.size)
        if (start >= queue.size) return
        c.removeMediaItems(start, queue.size)
        queue = queue.subList(0, start).toList()
        syncFromController()
        saveSession()
    }

    // ---------------------------------------------------------------- 播放控制

    fun togglePlay() {
        val c = controller
        if (c == null) {
            pendingPlay?.let { (songs, index) -> playSongs(songs, index) }
            return
        }
        if (c.mediaItemCount == 0) return
        if (c.isPlaying) { c.pause(); saveSession() } else c.play()
    }

    fun next() { controller?.takeIf { it.hasNextMediaItem() }?.seekToNextMediaItem() }

    fun previous() {
        val c = controller ?: return
        if (c.currentPosition > 3_000L || !c.hasPreviousMediaItem()) c.seekTo(0L)
        else c.seekToPreviousMediaItem()
    }

    fun seekToFraction(fraction: Float) {
        val c = controller ?: return
        val duration = c.duration
        if (duration <= 0L) return
        val target = (duration * fraction.coerceIn(0f, 1f)).toLong()
        c.seekTo(target)
        _ui.value = _ui.value.copy(positionMs = target)
    }

    fun seekToMs(ms: Long) { controller?.seekTo(ms.coerceAtLeast(0L)) }

    fun toggleShuffle() {
        val c = controller ?: return
        val enabled = !c.shuffleModeEnabled
        c.shuffleModeEnabled = enabled
        settings.setShuffle(enabled)
        syncFromController()
    }

    fun cycleRepeat() {
        val c = controller ?: return
        val next = when (c.repeatMode) {
            Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
            Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
            else -> Player.REPEAT_MODE_OFF
        }
        c.repeatMode = next
        settings.setRepeatMode(next)
        syncFromController()
    }

    fun cycleSpeed() {
        val speeds = listOf(1f, 1.25f, 1.5f, 2f, 0.75f)
        val current = settings.state.value.playbackSpeed
        val next = speeds.firstOrNull { abs(it - current) > 0.01f } ?: 1f
        setSpeed(next)
    }

    fun setSpeed(speed: Float) {
        val safe = speed.coerceIn(0.5f, 2f)
        controller?.setPlaybackParameters(PlaybackParameters(speed))
        settings.setPlaybackSpeed(safe)
        _ui.value = _ui.value.copy(playbackSpeed = safe)
    }

    fun setSleepTimer(minutes: Int) {
        sleepJob?.cancel()
        if (minutes <= 0) {
            settings.setSleepTimerEndsAt(0L)
            _ui.value = _ui.value.copy(sleepTimerEndsAt = 0L)
            return
        }
        scheduleSleep(System.currentTimeMillis() + minutes * 60_000L)
    }

    private fun scheduleSleep(deadline: Long) {
        sleepJob?.cancel()
        settings.setSleepTimerEndsAt(deadline)
        _ui.value = _ui.value.copy(sleepTimerEndsAt = deadline)
        sleepJob = viewModelScope.launch {
            val wait = (deadline - System.currentTimeMillis()).coerceAtLeast(0L)
            delay(wait)
            controller?.pause()
            settings.setSleepTimerEndsAt(0L)
            _ui.value = _ui.value.copy(sleepTimerEndsAt = 0L)
        }
    }

    // ---------------------------------------------------------------- 进度、淡入淡出与会话

    private fun startTicker() {
        if (ticker?.isActive == true) return
        ticker = viewModelScope.launch {
            var ticks = 0
            while (isActive) {
                val c = controller
                if (c != null) {
                    if (c.isPlaying) {
                        _ui.value = _ui.value.copy(
                            positionMs = c.currentPosition.coerceAtLeast(0L),
                            durationMs = c.duration.takeIf { it != C.TIME_UNSET }?.coerceAtLeast(0L) ?: _ui.value.durationMs,
                        )
                        applyCrossfade(c)
                    }
                    if (!settings.state.value.crossfade) setVolume(c, 1f)
                    ticks++
                    if (ticks >= 20) { ticks = 0; saveSession() }
                }
                delay(250L)
            }
        }
    }

    private fun applyCrossfade(c: MediaController) {
        val duration = c.duration
        if (duration <= 0L) return
        val remaining = duration - c.currentPosition
        if (remaining in 1..FADE_OUT_MS) setVolume(c, (remaining.toFloat() / FADE_OUT_MS).coerceIn(0f, 1f))
    }

    private fun fadeIn(c: MediaController) {
        fadeJob?.cancel()
        fadeJob = viewModelScope.launch {
            for (i in 1..12) {
                setVolume(c, i / 12f)
                delay(FADE_IN_MS / 12)
            }
            setVolume(c, 1f)
        }
    }

    private fun setVolume(c: MediaController, volume: Float) {
        if (abs(volume - lastVolume) < 0.01f) return
        lastVolume = volume
        c.volume = volume
    }

    fun saveSession() {
        qi.settings.saveQueue(queue.map { it.uri }, _ui.value.index, _ui.value.positionMs)
    }

    fun restoreSession(allSongs: List<Song>) {
        val c = controller ?: return
        if (restored || c.mediaItemCount > 0 || _ui.value.current != null) return
        restored = true
        val byUri = allSongs.associateBy { it.uri }
        val (uris, savedIndex, position) = qi.settings.savedQueue()
        if (uris.isEmpty()) return
        val pairs = uris.mapIndexedNotNull { i, uri -> byUri[uri]?.let { i to it } }
        if (pairs.isEmpty()) return
        val restored = pairs.map { it.second }
        val mappedIndex = pairs.indexOfFirst { it.first == savedIndex }.coerceAtLeast(0).coerceAtMost(restored.lastIndex)
        queue = restored
        c.setMediaItems(restored.map { it.toMediaItem() }, mappedIndex, position.coerceAtLeast(0L))
        c.prepare()
        c.pause()
        syncFromController()
        _ui.value = _ui.value.copy(positionMs = position.coerceAtLeast(0L))
    }

    // ---------------------------------------------------------------- 音效与歌词

    fun equalizer(): TenBandEqualizer? = EqualizerBridge.processor
    fun saveEqualizer() { EqualizerBridge.processor?.let { EqualizerPrefs.save(getApplication(), it.gainsSnapshot()) } }
    suspend fun lyricsFor(song: Song): com.qi.player.data.LyricsResult =
        qi.lyrics.lyricsFor(song, settings.state.value.onlineLyrics)

    fun clearError() { _ui.value = _ui.value.copy(error = null) }

    override fun onCleared() {
        saveSession()
        ticker?.cancel()
        fadeJob?.cancel()
        controller?.let { setVolume(it, 1f); it.removeListener(listener); it.release() }
        controller = null
        super.onCleared()
    }

    private companion object {
        const val FADE_OUT_MS = 1_500L
        const val FADE_IN_MS = 700L
    }
}
