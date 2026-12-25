package com.qi.player.ui.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.Logout
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.qi.player.ui.OnlineUiState
import com.qi.player.ui.component.EmptyState
import com.qi.player.ui.component.QiIconButton
import com.qi.player.ui.component.QiPillButton
import com.qi.player.ui.component.QiSearchField
import com.qi.player.ui.component.SongActionCallbacks
import com.qi.player.ui.component.SongListItem
import com.qi.player.ui.theme.QiTheme

@Composable
fun OnlineScreen(
    state: OnlineUiState,
    currentUri: String?,
    isPlaying: Boolean,
    favorites: Set<String>,
    onLogin: (server: String, username: String, password: String) -> Unit,
    onRefresh: () -> Unit,
    onLogout: () -> Unit,
    onOpenPlaylist: (String?, String) -> Unit,
    onClearError: () -> Unit,
    onPlaySongs: (List<com.qi.player.data.Song>, Int) -> Unit,
    onPlayShuffled: (List<com.qi.player.data.Song>) -> Unit,
    songActions: SongActionCallbacks,
    modifier: Modifier = Modifier,
) {
    val colors = QiTheme.colors
    var server by remember { mutableStateOf(state.session?.server ?: "") }
    var username by remember { mutableStateOf(state.session?.username ?: "") }
    var password by remember { mutableStateOf("") }
    var query by remember { mutableStateOf("") }
    LaunchedEffect(state.session?.server) { password = "" }

    Column(modifier = modifier.fillMaxSize().padding(horizontal = 18.dp)) {
        Row(Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("在线", fontSize = 28.sp, fontWeight = FontWeight.Bold, color = colors.textMain)
                Text(state.session?.let { "已连接 · ${it.username}" } ?: "连接自己的流媒体音乐库", fontSize = 12.sp, color = colors.textSub, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            if (state.session != null) {
                if (state.loading) CircularProgressIndicator(Modifier.size(24.dp).padding(2.dp), color = colors.accent, strokeWidth = 2.dp)
                else QiIconButton(Icons.Rounded.Refresh, "同步在线曲库", onRefresh)
                QiIconButton(Icons.Rounded.Logout, "退出流媒体账号", onLogout)
            }
        }

        state.error?.let { errorText ->
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(colors.accent.copy(alpha = 0.12f)).padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(errorText, fontSize = 12.sp, color = colors.textMain, modifier = Modifier.weight(1f))
                QiIconButton(Icons.Rounded.Close, "关闭提示", onClearError, size = 36.dp)
            }
        }

        val session = state.session
        if (session == null) {
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(top = 8.dp, bottom = 28.dp)) {
                Box(Modifier.size(56.dp).clip(RoundedCornerShape(18.dp)).background(colors.surface), contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.Cloud, contentDescription = null, tint = colors.textMain, modifier = Modifier.size(28.dp))
                }
                Spacer(Modifier.height(20.dp))
                Text("你的音乐服务器", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = colors.textMain)
                Spacer(Modifier.height(8.dp))
                Text("兼容 Navidrome 和 Subsonic 服务。使用你自己的账号在线听歌，支持服务器歌单、搜索、封面、歌词与后台播放。", fontSize = 13.sp, lineHeight = 20.sp, color = colors.textSub)
                Spacer(Modifier.height(22.dp))
                OutlinedTextField(value = server, onValueChange = { server = it }, label = { Text("服务器地址") }, placeholder = { Text("https://music.example.com") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(value = username, onValueChange = { username = it }, label = { Text("用户名") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(value = password, onValueChange = { password = it }, label = { Text("密码") }, singleLine = true, visualTransformation = PasswordVisualTransformation(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password), modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(18.dp))
                QiPillButton(if (state.loading) "正在连接…" else "连接并同步曲库", Icons.Rounded.PlayArrow, { onLogin(server, username, password) }, Modifier.fillMaxWidth(), active = true, enabled = !state.loading && server.isNotBlank() && username.isNotBlank() && password.isNotEmpty())
                Spacer(Modifier.height(14.dp))
                Text("密码只用于本次登录换取会话令牌，不会写入应用存储。服务器若只提供 HTTP，请确认是你信任的内网地址。", fontSize = 11.sp, lineHeight = 17.sp, color = colors.textSub)
            }
            return@Column
        }

        QiSearchField(query, { query = it }, "搜索在线曲库")
        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            QiPillButton("全部", null, { onOpenPlaylist(null, "") }, active = state.activePlaylistId == null)
            state.playlists.forEach { pl -> QiPillButton(pl.name, null, { onOpenPlaylist(pl.id, pl.name) }, active = state.activePlaylistId == pl.id) }
        }
        Spacer(Modifier.height(10.dp))

        val base = if (state.activePlaylistId == null) state.songs else state.playlistSongs
        val needle = query.trim().lowercase()
        val visible = if (needle.isEmpty()) base else base.filter { it.displayTitle.lowercase().contains(needle) || it.displayArtist.lowercase().contains(needle) || it.album.lowercase().contains(needle) }
        Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            QiPillButton(if (state.activePlaylistId == null) "播放在线曲库" else "播放当前歌单", Icons.Rounded.PlayArrow, { onPlaySongs(visible, 0) }, Modifier.weight(1f), enabled = visible.isNotEmpty())
            QiPillButton("随机", Icons.Rounded.Shuffle, { onPlayShuffled(visible) }, Modifier.weight(1f), enabled = visible.isNotEmpty())
        }

        if (visible.isEmpty() && !state.loading) {
            EmptyState(if (state.songs.isEmpty()) "服务器曲库为空" else "没有匹配的歌曲", if (state.songs.isEmpty()) "先在 Navidrome 中添加音乐目录并扫描，再点右上角同步" else "换个关键词试试")
        } else {
            LazyColumn(Modifier.fillMaxSize()) {
                itemsIndexed(visible) { index, song ->
                    SongListItem(song, song.uri == currentUri, isPlaying, favorites.contains(song.uri),
                        onPlay = { onPlaySongs(visible, index) },
                        onPlayNext = { songActions.playNext(song) }, onAddQueue = { songActions.addQueue(song) },
                        onToggleFavorite = { songActions.toggleFavorite(song) }, onAddToPlaylist = { songActions.addToPlaylist(song) })
                }
            }
        }
    }
}
