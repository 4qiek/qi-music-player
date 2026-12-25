package com.qi.player.ui

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlaylistPlay
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.qi.player.data.LyricsResult
import com.qi.player.data.Song
import com.qi.player.playback.EqualizerPrefs
import com.qi.player.playback.PlayerViewModel
import com.qi.player.ui.component.AlbumArt
import com.qi.player.ui.component.SongActionCallbacks
import com.qi.player.ui.screen.EqualizerPanel
import com.qi.player.ui.screen.LibraryScreen
import com.qi.player.ui.screen.OnlineScreen
import com.qi.player.ui.screen.PlayerScreen
import com.qi.player.ui.screen.PlaylistsScreen
import com.qi.player.ui.screen.QueuePanel
import com.qi.player.ui.screen.SettingsDrawer
import com.qi.player.ui.theme.QiTheme

private enum class Destination { Player, Music, Online, Playlists }
private enum class Overlay { Equalizer, Settings, Queue }

@Composable
fun QiApp(
    player: PlayerViewModel,
    library: LibraryViewModel,
    online: OnlineLibraryViewModel,
) {
    val context = LocalContext.current
    val settings by player.settings.state.collectAsStateWithLifecycle()
    val ui by player.ui.collectAsStateWithLifecycle()
    val songs by library.songs.collectAsStateWithLifecycle()
    val scanning by library.scanning.collectAsStateWithLifecycle()
    val probing by library.probing.collectAsStateWithLifecycle()
    val libraryData by player.libraryStore.state.collectAsStateWithLifecycle()
    val onlineState by online.state.collectAsStateWithLifecycle()

    var destination by remember { mutableStateOf(Destination.Player) }
    var overlay by remember { mutableStateOf<Overlay?>(null) }
    var lyrics by remember { mutableStateOf<LyricsResult>(LyricsResult.Empty) }
    var gains by remember { mutableStateOf(EqualizerPrefs.load(context)) }
    var eqEnabled by remember { mutableStateOf(EqualizerPrefs.loadEnabled(context)) }

    var pendingPlaylistSong by remember { mutableStateOf<Song?>(null) }
    var newPlaylistForSong by remember { mutableStateOf("") }
    var sleepDialog by remember { mutableStateOf(false) }

    fun toast(message: String) { Toast.makeText(context, message, Toast.LENGTH_SHORT).show() }

    LaunchedEffect(ui.current?.uri, settings.onlineLyrics) {
        lyrics = ui.current?.let { player.lyricsFor(it) } ?: LyricsResult.Empty
    }

    val folderLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri: Uri? ->
        if (uri != null) {
            runCatching { context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
            player.settings.setTreeUri(uri.toString())
            library.refresh()
        }
    }

    fun playShuffled(list: List<Song>) { if (list.isNotEmpty()) player.playSongs(list.shuffled(), 0) }
    fun playOrResume() {
        when {
            ui.current != null -> player.togglePlay()
            songs.isNotEmpty() -> player.playSongs(songs, 0)
            onlineState.songs.isNotEmpty() -> player.playSongs(onlineState.songs, 0)
            else -> { destination = Destination.Music; toast("先导入音乐，或在「在线」连接服务器") }
        }
    }

    val allSongs = remember(songs, onlineState.songs) { (songs + onlineState.songs).distinctBy { it.uri } }
    val songActions = remember(player) {
        SongActionCallbacks(
            playNext = { player.playNext(it); toast("已插到下一首") },
            addQueue = { player.addToQueue(it); toast("已加入队列") },
            toggleFavorite = { player.libraryStore.toggleFavorite(it.uri) },
            addToPlaylist = { pendingPlaylistSong = it; newPlaylistForSong = "" },
        )
    }

    BackHandler(enabled = overlay != null) { overlay = null }

    Box(Modifier.fillMaxSize().background(QiTheme.colors.bg)) {
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
            Box(Modifier.fillMaxWidth().weight(1f)) {
                AnimatedContent(
                    targetState = destination,
                    transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(150)) },
                    label = "mainPage",
                ) { target ->
                    when (target) {
                        Destination.Player -> PlayerScreen(
                            ui = ui,
                            lyrics = lyrics,
                            isFavorite = ui.current?.uri?.let { libraryData.favorites.contains(it) } == true,
                            onToggleFavorite = { ui.current?.let { player.libraryStore.toggleFavorite(it.uri) } },
                            onOpenSettings = { overlay = Overlay.Settings },
                            onOpenEqualizer = { overlay = Overlay.Equalizer },
                            onOpenQueue = { overlay = Overlay.Queue },
                            onOpenSleep = { sleepDialog = true },
                            onPlayPause = { playOrResume() },
                            onNext = player::next,
                            onPrevious = player::previous,
                            onToggleShuffle = player::toggleShuffle,
                            onCycleRepeat = player::cycleRepeat,
                            onCycleSpeed = player::cycleSpeed,
                            onSeek = player::seekToFraction,
                            onSeekToMs = player::seekToMs,
                        )
                        Destination.Music -> LibraryScreen(
                            songs = songs, scanning = scanning, probing = probing,
                            favorites = libraryData.favorites, currentUri = ui.current?.uri, isPlaying = ui.isPlaying,
                            onRefresh = { library.refresh() }, onImportFolder = { folderLauncher.launch(null) },
                            onPlaySongs = { list, index -> player.playSongs(list, index); destination = Destination.Player },
                            onPlayShuffled = { playShuffled(it); destination = Destination.Player },
                            songActions = songActions,
                        )
                        Destination.Online -> OnlineScreen(
                            state = onlineState, currentUri = ui.current?.uri, isPlaying = ui.isPlaying,
                            favorites = libraryData.favorites,
                            onLogin = { server, user, password -> online.login(server, user, password) },
                            onRefresh = { online.refresh() }, onLogout = { online.logout() },
                            onOpenPlaylist = { id, name -> online.openPlaylist(id, name) }, onClearError = { online.clearError() },
                            onPlaySongs = { list, index -> player.playSongs(list, index); destination = Destination.Player },
                            onPlayShuffled = { playShuffled(it); destination = Destination.Player },
                            songActions = songActions,
                        )
                        Destination.Playlists -> PlaylistsScreen(
                            store = libraryData, allSongs = allSongs, currentUri = ui.current?.uri, isPlaying = ui.isPlaying,
                            favorites = libraryData.favorites,
                            onCreatePlaylist = player.libraryStore::createPlaylist,
                            onRenamePlaylist = player.libraryStore::renamePlaylist,
                            onDeletePlaylist = player.libraryStore::deletePlaylist,
                            onRemoveFromPlaylist = player.libraryStore::removeFromPlaylist,
                            onPlaySongs = { list, index -> player.playSongs(list, index); destination = Destination.Player },
                            onPlayShuffled = { playShuffled(it); destination = Destination.Player },
                            songActions = songActions,
                        )
                    }
                }
            }

            if (destination != Destination.Player && ui.current != null) {
                MiniPlayer(ui, player, onOpen = { destination = Destination.Player })
            }
            BottomBar(destination) { destination = it }
        }

        if (overlay != null) {
            Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = if (overlay == Overlay.Settings) 0f else 0.62f)).pointerInput(Unit) { detectTapGestures { if (overlay != Overlay.Settings) overlay = null } })
        }

        when (overlay) {
            Overlay.Equalizer -> Box(Modifier.fillMaxSize().navigationBarsPadding(), contentAlignment = Alignment.BottomCenter) {
                Box(Modifier.fillMaxWidth().fillMaxHeight(0.7f).clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)).background(QiTheme.colors.surface)) {
                    EqualizerPanel(
                        gains = gains, enabled = eqEnabled,
                        onEnabledChange = { enabled -> eqEnabled = enabled; player.equalizer()?.setEnabled(enabled); EqualizerPrefs.saveEnabled(context, enabled) },
                        onPreset = { curve -> gains = curve; player.equalizer()?.setGains(curve); EqualizerPrefs.save(context, curve) },
                        onGainChange = { band, value ->
                            gains = gains.copyOf().also { it[band] = value }
                            player.equalizer()?.setGain(band, value)
                        },
                        onReset = { gains = FloatArray(10); player.equalizer()?.resetGains(); EqualizerPrefs.save(context, gains) },
                        onClose = { EqualizerPrefs.save(context, gains); player.saveEqualizer(); overlay = null },
                    )
                }
            }
            Overlay.Queue -> Box(Modifier.fillMaxSize().navigationBarsPadding(), contentAlignment = Alignment.BottomCenter) {
                QueuePanel(
                    ui = ui,
                    onPlayIndex = player::skipToQueueItem,
                    onRemove = player::removeQueueItem,
                    onMove = player::moveQueueItem,
                    onClearUpcoming = player::clearUpcoming,
                    onClose = { overlay = null },
                )
            }
            Overlay.Settings -> Box(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().background(QiTheme.colors.bg)) {
                SettingsDrawer(
                    lightTheme = settings.lightTheme, accentArgb = settings.accentArgb,
                    crossfade = settings.crossfade, gapless = settings.gapless, onlineLyrics = settings.onlineLyrics,
                    treeUri = settings.treeUri,
                    onToggleTheme = player.settings::setLightTheme, onAccentChange = player.settings::setAccent,
                    onCrossfadeChange = player.settings::setCrossfade, onGaplessChange = player.settings::setGapless,
                    onOnlineLyricsChange = player.settings::setOnlineLyrics,
                    onImportFolder = { folderLauncher.launch(null) }, onRescan = { library.refresh() },
                    onClose = { overlay = null },
                )
            }
            null -> Unit
        }
    }

    if (pendingPlaylistSong != null) {
        val song = pendingPlaylistSong!!
        AlertDialog(
            onDismissRequest = { pendingPlaylistSong = null },
            title = { Text("把「${song.displayTitle}」加入歌单") },
            text = {
                Column {
                    if (libraryData.playlists.isEmpty()) Text("还没有自建歌单，可在下方直接新建。", fontSize = 13.sp, color = QiTheme.colors.textSub)
                    LazyColumn(Modifier.fillMaxWidth().heightIn(max = 220.dp)) {
                        items(libraryData.playlists.keys.toList()) { name ->
                            Text(
                                "$name  (${libraryData.playlists[name]?.size ?: 0})", fontSize = 14.sp,
                                modifier = Modifier.fillMaxWidth().clickable {
                                    player.libraryStore.addToPlaylist(name, song.uri); pendingPlaylistSong = null; toast("已加入「$name」")
                                }.padding(vertical = 12.dp),
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(value = newPlaylistForSong, onValueChange = { newPlaylistForSong = it }, label = { Text("或输入新歌单名称") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                TextButton(
                    enabled = newPlaylistForSong.isNotBlank(),
                    onClick = {
                        val name = newPlaylistForSong.trim().take(40)
                        val created = player.libraryStore.createPlaylist(name)
                        if (created) {
                            player.libraryStore.addToPlaylist(name, song.uri); pendingPlaylistSong = null; toast("已加入「$name」")
                        } else toast("歌单名称已存在或不可用")
                    },
                ) { Text("新建并加入") }
            },
            dismissButton = { TextButton(onClick = { pendingPlaylistSong = null }) { Text("关闭") } },
        )
    }

    if (sleepDialog) {
        AlertDialog(
            onDismissRequest = { sleepDialog = false },
            title = { Text("定时停止") },
            text = {
                Column {
                    listOf(0 to "关闭定时", 15 to "15 分钟后", 30 to "30 分钟后", 45 to "45 分钟后", 60 to "60 分钟后").forEach { (minutes, label) ->
                        Text(label, modifier = Modifier.fillMaxWidth().clickable {
                            player.setSleepTimer(minutes); sleepDialog = false; toast(if (minutes == 0) "已关闭定时停止" else "已设置 $label")
                        }.padding(vertical = 12.dp), fontSize = 14.sp, color = QiTheme.colors.textMain)
                    }
                }
            },
            confirmButton = {},
            dismissButton = { TextButton(onClick = { sleepDialog = false }) { Text("取消") } },
        )
    }
}

@Composable
private fun MiniPlayer(ui: com.qi.player.playback.PlayerUiState, player: PlayerViewModel, onOpen: () -> Unit) {
    val colors = QiTheme.colors
    Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp).clip(RoundedCornerShape(16.dp)).background(colors.surface).clickable { onOpen() }) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
            AlbumArt(ui.current, Modifier.size(40.dp), RoundedCornerShape(9.dp), showPlaceholderGlyph = false)
            Spacer(Modifier.width(11.dp))
            Column(Modifier.weight(1f)) {
                Text(ui.current?.displayTitle ?: "", fontSize = 13.sp, fontWeight = FontWeight.Medium, color = colors.textMain, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(ui.current?.displayArtist ?: "", fontSize = 11.sp, color = colors.textSub, maxLines = 1)
            }
            Icon(
                if (ui.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                contentDescription = if (ui.isPlaying) "暂停" else "播放", tint = colors.textMain,
                modifier = Modifier.size(44.dp).padding(10.dp).clickable { player.togglePlay() },
            )
            Icon(Icons.Rounded.SkipNext, contentDescription = "下一首", tint = colors.textMain, modifier = Modifier.size(40.dp).padding(9.dp).clickable { player.next() })
        }
        val progress = if (ui.durationMs > 0) (ui.positionMs.toFloat() / ui.durationMs).coerceIn(0f, 1f) else 0f
        LinearProgressIndicator(progress = progress, modifier = Modifier.fillMaxWidth().height(2.dp), color = colors.accent, trackColor = Color.Transparent)
    }
}

@Composable
private fun BottomBar(current: Destination, onSelect: (Destination) -> Unit) {
    val colors = QiTheme.colors
    val items = listOf(
        Triple(Destination.Player, "播放", Icons.Rounded.PlayArrow),
        Triple(Destination.Music, "音乐", Icons.Rounded.LibraryMusic),
        Triple(Destination.Online, "在线", Icons.Rounded.Cloud),
        Triple(Destination.Playlists, "歌单", Icons.Rounded.PlaylistPlay),
    )
    Row(Modifier.fillMaxWidth().background(colors.bg).padding(horizontal = 8.dp, vertical = 6.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
        items.forEach { (destination, label, icon) ->
            val active = destination == current
            Column(
                Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { onSelect(destination) }.padding(vertical = 5.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Icon(icon, contentDescription = label, tint = if (active) colors.accent else colors.textSub, modifier = Modifier.size(21.dp))
                Spacer(Modifier.height(2.dp))
                Text(label, fontSize = 10.sp, fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal, color = if (active) colors.accent else colors.textSub)
            }
        }
    }
}
