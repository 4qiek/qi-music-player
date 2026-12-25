package com.qi.player.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.qi.player.QiApplication
import com.qi.player.data.Song
import com.qi.player.data.StreamPlaylist
import com.qi.player.data.StreamSession
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

data class OnlineUiState(
    val loading: Boolean = false,
    val session: StreamSession? = null,
    val songs: List<Song> = emptyList(),
    val playlists: List<StreamPlaylist> = emptyList(),
    val activePlaylistId: String? = null,
    val activePlaylistName: String = "",
    val playlistSongs: List<Song> = emptyList(),
    val error: String? = null,
)

class OnlineLibraryViewModel(app: Application) : AndroidViewModel(app) {
    private val qi = app as QiApplication
    private val _state = MutableStateFlow(OnlineUiState(session = qi.onlineLibrary.session()))
    val state: StateFlow<OnlineUiState> = _state
    private var job: Job? = null
    private var autoSynced = false

    fun autoSyncOnce() {
        if (!autoSynced && _state.value.session != null && !_state.value.loading) {
            autoSynced = true
            refresh()
        }
    }

    fun login(server: String, username: String, password: String) {
        job?.cancel()
        job = viewModelScope.launch {
            _state.value = _state.value.copy(loading = true, error = null)
            runCatching { qi.onlineLibrary.login(server, username, password) }
                .onSuccess { session ->
                    _state.value = _state.value.copy(session = session)
                    loadAll(session)
                }
                .onFailure { e -> _state.value = _state.value.copy(loading = false, error = e.message ?: "登录失败") }
        }
    }

    fun refresh() {
        val session = _state.value.session ?: return
        job?.cancel()
        job = viewModelScope.launch {
            _state.value = _state.value.copy(loading = true, error = null)
            runCatching { loadAllChecked(session) }
                .onFailure { e -> _state.value = _state.value.copy(loading = false, error = e.message ?: "同步失败") }
        }
    }

    private suspend fun loadAll(session: StreamSession) {
        try { loadAllChecked(session) }
        catch (e: Exception) { _state.value = _state.value.copy(loading = false, error = e.message ?: "同步失败") }
    }

    private suspend fun loadAllChecked(session: StreamSession) {
        runCatching {
            val playlists = qi.onlineLibrary.playlists(session)
            val songs = qi.onlineLibrary.songs(session)
            _state.value = _state.value.copy(loading = false, session = session, songs = songs, playlists = playlists)
        }.onSuccess {
            _state.value.activePlaylistId?.let { id -> openPlaylist(id, _state.value.activePlaylistName) }
        }.getOrThrow()
    }

    fun openPlaylist(id: String?, name: String = "") {
        if (id == null) {
            _state.value = _state.value.copy(activePlaylistId = null, activePlaylistName = "")
            return
        }
        val session = _state.value.session ?: return
        viewModelScope.launch {
            runCatching { qi.onlineLibrary.playlistSongs(session, id) }
                .onSuccess { songs ->
                    _state.value = _state.value.copy(activePlaylistId = id, activePlaylistName = name, playlistSongs = songs)
                }
                .onFailure { e -> _state.value = _state.value.copy(error = e.message ?: "歌单读取失败") }
        }
    }

    fun clearError() { _state.value = _state.value.copy(error = null) }

    fun logout() {
        job?.cancel()
        qi.onlineLibrary.logout()
        autoSynced = false
        _state.value = OnlineUiState()
    }
}
