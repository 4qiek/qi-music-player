package com.qi.player.ui.screen

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.qi.player.data.LibraryStore
import com.qi.player.data.Song
import com.qi.player.ui.component.EmptyState
import com.qi.player.ui.component.QiIconButton
import com.qi.player.ui.component.QiPillButton
import com.qi.player.ui.component.SongActionCallbacks
import com.qi.player.ui.component.SongListItem
import com.qi.player.ui.theme.QiTheme

private data class PlaylistView(val key: String, val title: String, val subtitle: String, val icon: ImageVector, val songs: List<Song>, val customName: String? = null)

@Composable
fun PlaylistsScreen(
    store: LibraryStore.Data,
    allSongs: List<Song>,
    currentUri: String?,
    isPlaying: Boolean,
    favorites: Set<String>,
    onCreatePlaylist: (String) -> Boolean,
    onRenamePlaylist: (String, String) -> Boolean,
    onDeletePlaylist: (String) -> Unit,
    onRemoveFromPlaylist: (String, String) -> Unit,
    onPlaySongs: (List<Song>, Int) -> Unit,
    onPlayShuffled: (List<Song>) -> Unit,
    songActions: SongActionCallbacks,
    modifier: Modifier = Modifier,
) {
    val colors = QiTheme.colors
    var selectedKey by remember { mutableStateOf<String?>(null) }
    var showCreate by remember { mutableStateOf(false) }
    var renameTarget by remember { mutableStateOf<String?>(null) }
    var deleteTarget by remember { mutableStateOf<String?>(null) }
    var nameInput by remember { mutableStateOf("") }
    var formError by remember { mutableStateOf<String?>(null) }

    val byUri = allSongs.associateBy { it.uri }
    val items = buildList {
        val fav = store.favorites.mapNotNull { byUri[it] }
        add(PlaylistView("fav", "我喜欢的音乐", "${fav.size} 首", Icons.Rounded.Favorite, fav))
        val recent = store.recents.mapNotNull { byUri[it] }
        add(PlaylistView("recent", "最近播放", "${recent.size} 首", Icons.Rounded.History, recent))
        store.playlists.forEach { (name, uris) ->
            val list = uris.mapNotNull { byUri[it] }
            add(PlaylistView("pl:$name", name, "${list.size} 首", Icons.Rounded.MusicNote, list, name))
        }
    }
    val selected = items.firstOrNull { it.key == selectedKey }

    BackHandler(enabled = selected != null) { selectedKey = null }

    Column(modifier.fillMaxSize().padding(horizontal = 18.dp)) {
        if (selected != null) {
            Row(Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                QiIconButton(Icons.Rounded.ArrowBack, "返回歌单", { selectedKey = null })
                Spacer(Modifier.width(8.dp))
                Column(Modifier.weight(1f)) {
                    Text(selected.title, fontSize = 22.sp, fontWeight = FontWeight.Bold, color = colors.textMain, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(selected.subtitle, fontSize = 12.sp, color = colors.textSub)
                }
                if (selected.customName != null) {
                    QiIconButton(Icons.Rounded.Edit, "重命名歌单", { nameInput = selected.customName; renameTarget = selected.customName })
                    QiIconButton(Icons.Rounded.Delete, "删除歌单", { deleteTarget = selected.customName })
                }
            }
            Row(Modifier.fillMaxWidth().padding(bottom = 10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                QiPillButton("播放", Icons.Rounded.PlayArrow, { onPlaySongs(selected.songs, 0) }, Modifier.weight(1f), enabled = selected.songs.isNotEmpty())
                QiPillButton("随机播放", Icons.Rounded.Shuffle, { onPlayShuffled(selected.songs) }, Modifier.weight(1f), enabled = selected.songs.isNotEmpty())
            }
            if (selected.songs.isEmpty()) {
                EmptyState("歌单还是空的", "在任意歌曲右侧菜单选择「加入歌单」")
            } else {
                LazyColumn(Modifier.fillMaxSize()) {
                    itemsIndexed(selected.songs) { index, song ->
                        val remove: (() -> Unit)? = when {
                            selected.customName != null -> ({ onRemoveFromPlaylist(selected.customName, song.uri) })
                            selected.key == "fav" -> ({ songActions.toggleFavorite(song) })
                            else -> null
                        }
                        SongListItem(song, song.uri == currentUri, isPlaying, favorites.contains(song.uri),
                            onPlay = { onPlaySongs(selected.songs, index) },
                            onPlayNext = { songActions.playNext(song) }, onAddQueue = { songActions.addQueue(song) },
                            onToggleFavorite = { songActions.toggleFavorite(song) }, onAddToPlaylist = { songActions.addToPlaylist(song) }, onRemove = remove)
                    }
                }
            }
            return@Column
        }

        Row(Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 18.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("歌单", fontSize = 28.sp, fontWeight = FontWeight.Bold, color = colors.textMain)
                Text("收藏、历史与自建歌单", fontSize = 12.sp, color = colors.textSub)
            }
            QiIconButton(Icons.Rounded.Add, "新建歌单", { nameInput = ""; showCreate = true })
        }

        LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(items, key = { it.key }) { item ->
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(colors.surface)
                        .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { selectedKey = item.key }
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.size(44.dp).clip(RoundedCornerShape(12.dp)).background(colors.inset), contentAlignment = Alignment.Center) {
                        Icon(item.icon, contentDescription = null, tint = if (item.key.startsWith("pl:")) colors.accent else colors.textMain, modifier = Modifier.size(21.dp))
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(item.title, fontSize = 15.sp, fontWeight = FontWeight.Medium, color = colors.textMain, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(item.subtitle, fontSize = 12.sp, color = colors.textSub)
                    }
                    if (item.customName != null) Text("自建", fontSize = 11.sp, color = colors.textSub)
                }
            }
        }
    }

    if (showCreate) {
        NameDialog("新建歌单", nameInput, { nameInput = it; formError = null }, "创建", formError, {
            if (onCreatePlaylist(nameInput)) { showCreate = false; formError = null } else formError = "名称已存在或不可用"
        }) { showCreate = false }
    }
    renameTarget?.let { old ->
        NameDialog("重命名歌单", nameInput, { nameInput = it; formError = null }, "保存", formError, {
            if (onRenamePlaylist(old, nameInput)) { renameTarget = null; formError = null; selectedKey = "pl:${nameInput.trim().take(40)}" } else formError = "新名称已存在或不可用"
        }) { renameTarget = null }
    }
    deleteTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text("删除「$target」？") },
            text = { Text("只会删除这份歌单列表，不会删除音乐文件。") },
            confirmButton = { TextButton(onClick = { onDeletePlaylist(target); deleteTarget = null; selectedKey = null }) { Text("删除") } },
            dismissButton = { TextButton(onClick = { deleteTarget = null }) { Text("取消") } },
        )
    }
}

@Composable
private fun NameDialog(title: String, value: String, onValue: (String) -> Unit, confirmText: String, errorMessage: String?, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column {
                OutlinedTextField(value = value, onValueChange = onValue, singleLine = true, label = { Text("歌单名称") }, modifier = Modifier.fillMaxWidth())
                errorMessage?.let { Text(it, color = QiTheme.colors.accent, fontSize = 12.sp, modifier = Modifier.padding(top = 6.dp)) }
            }
        },
        confirmButton = { TextButton(onClick = onConfirm, enabled = value.isNotBlank()) { Text(confirmText) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } },
    )
}
