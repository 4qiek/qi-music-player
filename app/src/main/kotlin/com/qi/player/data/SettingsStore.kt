package com.qi.player.data

import android.content.Context
import android.content.SharedPreferences
import androidx.media3.common.Player
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** 界面与播放引擎的可持久化设置。 */
data class AppSettings(
    val lightTheme: Boolean = false,
    val accentArgb: Int = 0xFF8A919E.toInt(),
    val crossfade: Boolean = false,
    val gapless: Boolean = true,
    val onlineLyrics: Boolean = false,
    val treeUri: String? = null,
    val repeatMode: Int = Player.REPEAT_MODE_OFF,
    val shuffle: Boolean = false,
    val playbackSpeed: Float = 1f,
    /** 0 表示未开启定时停止，其余为 epoch 毫秒 */
    val sleepTimerEndsAt: Long = 0L,
)

class SettingsStore(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("qi_settings", Context.MODE_PRIVATE)

    private val _state = MutableStateFlow(load())
    val state: StateFlow<AppSettings> = _state.asStateFlow()

    private fun load(): AppSettings = AppSettings(
        lightTheme = prefs.getBoolean(KEY_LIGHT, false),
        accentArgb = prefs.getInt(KEY_ACCENT, 0xFF8A919E.toInt()),
        crossfade = prefs.getBoolean(KEY_CROSSFADE, false),
        gapless = prefs.getBoolean(KEY_GAPLESS, true),
        onlineLyrics = prefs.getBoolean(KEY_ONLINE_LYRICS, false),
        treeUri = prefs.getString(KEY_TREE_URI, null),
        repeatMode = prefs.getInt(KEY_REPEAT, Player.REPEAT_MODE_OFF),
        shuffle = prefs.getBoolean(KEY_SHUFFLE, false),
        playbackSpeed = prefs.getFloat(KEY_SPEED, 1f).coerceIn(0.5f, 2f),
        sleepTimerEndsAt = prefs.getLong(KEY_SLEEP_END, 0L),
    )

    fun setLightTheme(value: Boolean) = update({ copy(lightTheme = value) }) { putBoolean(KEY_LIGHT, value) }
    fun setAccent(argb: Int) = update({ copy(accentArgb = argb) }) { putInt(KEY_ACCENT, argb) }
    fun setCrossfade(value: Boolean) = update({ copy(crossfade = value) }) { putBoolean(KEY_CROSSFADE, value) }
    fun setGapless(value: Boolean) = update({ copy(gapless = value) }) { putBoolean(KEY_GAPLESS, value) }
    fun setOnlineLyrics(value: Boolean) = update({ copy(onlineLyrics = value) }) { putBoolean(KEY_ONLINE_LYRICS, value) }
    fun setRepeatMode(value: Int) = update({ copy(repeatMode = value) }) { putInt(KEY_REPEAT, value) }
    fun setShuffle(value: Boolean) = update({ copy(shuffle = value) }) { putBoolean(KEY_SHUFFLE, value) }
    fun setPlaybackSpeed(value: Float) = update({ copy(playbackSpeed = value) }) { putFloat(KEY_SPEED, value) }
    fun setSleepTimerEndsAt(value: Long) = update({ copy(sleepTimerEndsAt = value) }) { putLong(KEY_SLEEP_END, value) }

    private fun update(transform: AppSettings.() -> AppSettings, write: SharedPreferences.Editor.() -> Unit) {
        prefs.edit().apply(write).apply()
        _state.value = _state.value.transform()
    }

    fun setTreeUri(uri: String?) {
        prefs.edit().apply {
            if (uri == null) remove(KEY_TREE_URI) else putString(KEY_TREE_URI, uri)
        }.apply()
        _state.value = _state.value.copy(treeUri = uri)
    }

    fun saveQueue(uris: List<String>, index: Int, positionMs: Long) {
        prefs.edit()
            .putString(KEY_QUEUE, org.json.JSONArray(uris).toString())
            .putInt(KEY_QUEUE_INDEX, index)
            .putLong(KEY_QUEUE_POS, positionMs)
            .apply()
    }

    fun savedQueue(): Triple<List<String>, Int, Long> {
        val uris = runCatching {
            val arr = org.json.JSONArray(prefs.getString(KEY_QUEUE, "[]") ?: "[]")
            (0 until arr.length()).map { arr.optString(it) }
        }.getOrDefault(emptyList())
        return Triple(
            uris,
            prefs.getInt(KEY_QUEUE_INDEX, 0),
            prefs.getLong(KEY_QUEUE_POS, 0L),
        )
    }

    private companion object {
        const val KEY_LIGHT = "light_theme"
        const val KEY_ACCENT = "accent"
        const val KEY_CROSSFADE = "crossfade"
        const val KEY_GAPLESS = "gapless"
        const val KEY_ONLINE_LYRICS = "online_lyrics"
        const val KEY_TREE_URI = "tree_uri"
        const val KEY_REPEAT = "repeat_mode"
        const val KEY_SHUFFLE = "shuffle"
        const val KEY_SPEED = "playback_speed"
        const val KEY_SLEEP_END = "sleep_end"
        const val KEY_QUEUE = "queue"
        const val KEY_QUEUE_INDEX = "queue_index"
        const val KEY_QUEUE_POS = "queue_pos"
    }
}
