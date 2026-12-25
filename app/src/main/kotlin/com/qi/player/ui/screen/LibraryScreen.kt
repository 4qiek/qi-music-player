package com.qi.player.ui.screen

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.qi.player.data.Song
import com.qi.player.ui.Group
import com.qi.player.ui.component.EmptyState
import com.qi.player.ui.component.GroupRow
import com.qi.player.ui.component.QiIconButton
import com.qi.player.ui.component.QiPillButton
import com.qi.player.ui.component.QiSearchField
import com.qi.player.ui.component.SongActionCallbacks
import com.qi.player.ui.component.SongListItem
import com.qi.player.ui.theme.QiTheme

private enum class MusicMode(val label: String) { Songs("歌曲"), Albums("专辑"), Artists("歌手") }

@Composable
fun LibraryScreen(
    songs: List<Song>,
    scanning: Boolean,
    probing: Boolean,
    favorites: Set<String>,
    currentUri: String?,
    isPlaying: Boolean,
    onRefresh: () -> Unit,
    onImportFolder: () -> Unit,
    onPlaySongs: (List<Song>, Int) -> Unit,
    onPlayShuffled: (List<Song>) -> Unit,
    songActions: SongActionCallbacks,
    modifier: Modifier = Modifier,
) {
    val colors = QiTheme.colors
    var mode by remember { mutableStateOf(MusicMode.Songs) }
    var query by remember { mutableStateOf("") }
    var selectedGroup by remember { mutableStateOf<Group?>(null) }

    val albums = remember(songs) { songs.groupBy { "${it.album}\u0000${it.artist}" }.values.map { list ->
        Group(list.first().album.ifBlank { "未知专辑" }, list.first().album.ifBlank { "未知专辑" }, "${list.first().displayArtist} · ${list.size} 首", null, list)
    }.sortedBy { it.title.lowercase() } }
    val artists = remember(songs) { songs.groupBy { it.displayArtist }.entries.map { (name, list) -> Group(name, name, "${list.size} 首", null, list) }.sortedBy { it.title.lowercase() } }

    val needle = query.trim().lowercase()
    val filteredSongs = if (needle.isEmpty()) songs else songs.filter {
        it.displayTitle.lowercase().contains(needle) || it.displayArtist.lowercase().contains(needle) || it.album.lowercase().contains(needle)
    }

    BackHandler(enabled = selectedGroup != null) { selectedGroup = null }

    Column(modifier = modifier.fillMaxSize().padding(horizontal = 18.dp)) {
        val group = selectedGroup
        if (group != null) {
            Row(Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                QiIconButton(Icons.Rounded.ArrowBack, "返回", { selectedGroup = null })
                Spacer(Modifier.width(6.dp))
                Column(Modifier.weight(1f)) {
                    Text(group.title, fontSize = 22.sp, fontWeight = FontWeight.Bold, color = colors.textMain, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(group.subtitle, fontSize = 12.sp, color = colors.textSub)
                }
                QiIconButton(Icons.Rounded.Shuffle, "随机播放该列表", { onPlayShuffled(group.songs) })
            }
            Row(Modifier.fillMaxWidth().padding(bottom = 10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                QiPillButton("播放", Icons.Rounded.PlayArrow, { if (group.songs.isNotEmpty()) onPlaySongs(group.songs, 0) }, Modifier.weight(1f), enabled = group.songs.isNotEmpty())
                QiPillButton("随机播放", Icons.Rounded.Shuffle, { onPlayShuffled(group.songs) }, Modifier.weight(1f), enabled = group.songs.isNotEmpty())
            }
            LazyColumn(Modifier.fillMaxSize()) {
                itemsIndexed(group.songs) { index, song ->
                    SongListItem(song, song.uri == currentUri, isPlaying, favorites.contains(song.uri),
                        onPlay = { onPlaySongs(group.songs, index) },
                        onPlayNext = { songActions.playNext(song) }, onAddQueue = { songActions.addQueue(song) },
                        onToggleFavorite = { songActions.toggleFavorite(song) }, onAddToPlaylist = { songActions.addToPlaylist(song) })
                }
            }
            return@Column
        }

        Row(Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("音乐", fontSize = 28.sp, fontWeight = FontWeight.Bold, color = colors.textMain)
                Text(if (probing) "${songs.size} 首 · 正在补充音频参数" else "${songs.size} 首本地歌曲", fontSize = 12.sp, color = colors.textSub)
            }
            QiIconButton(Icons.Rounded.FolderOpen, "导入音乐文件夹", onImportFolder)
            QiIconButton(Icons.Rounded.Refresh, "重新扫描", onRefresh)
        }

        QiSearchField(query, { query = it })
        Spacer(Modifier.height(12.dp))

        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MusicMode.values().forEach { item -> QiPillButton(item.label, null, { mode = item; selectedGroup = null }, active = mode == item) }
        }
        Spacer(Modifier.height(10.dp))

        if (mode == MusicMode.Songs) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                QiPillButton(if (scanning) "扫描中…" else "播放全部", Icons.Rounded.PlayArrow, { onPlaySongs(filteredSongs, 0) }, Modifier.weight(1f), enabled = filteredSongs.isNotEmpty())
                QiPillButton("随机播放", Icons.Rounded.Shuffle, { onPlayShuffled(filteredSongs) }, Modifier.weight(1f), enabled = filteredSongs.isNotEmpty())
            }
        }

        if (filteredSongs.isEmpty() && songs.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    EmptyState(if (scanning) "正在扫描音乐…" else "还没有本地歌曲", "允许音乐权限自动读取系统曲库，或选择文件夹导入")
                    if (!scanning) QiPillButton("选择音乐文件夹", Icons.Rounded.Add, onImportFolder)
                }
            }
        } else {
            LazyColumn(Modifier.fillMaxSize()) {
                when (mode) {
                    MusicMode.Songs -> itemsIndexed(filteredSongs) { index, song ->
                        SongListItem(song, song.uri == currentUri, isPlaying, favorites.contains(song.uri),
                            onPlay = { onPlaySongs(filteredSongs, index) },
                            onPlayNext = { songActions.playNext(song) }, onAddQueue = { songActions.addQueue(song) },
                            onToggleFavorite = { songActions.toggleFavorite(song) }, onAddToPlaylist = { songActions.addToPlaylist(song) })
                    }
                    MusicMode.Albums -> itemsIndexed(albums) { _, group ->
                        GroupRow(group.title, group.subtitle, Icons.Rounded.Album, Modifier.padding(vertical = 3.dp)) { selectedGroup = group }
                    }
                    MusicMode.Artists -> itemsIndexed(artists) { _, group ->
                        GroupRow(group.title, group.subtitle, Icons.Rounded.Person, Modifier.padding(vertical = 3.dp)) { selectedGroup = group }
                    }
                }
            }
        }
    }
}
