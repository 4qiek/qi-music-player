package com.qi.player.ui.component

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.qi.player.data.Song
import com.qi.player.ui.theme.QiTheme
import com.qi.player.ui.theme.QiType

@Composable
fun QiIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    active: Boolean = false,
    tint: Color? = null,
) {
    val colors = QiTheme.colors
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(if (active) colors.accent.copy(alpha = 0.18f) else Color.Transparent)
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription, tint = tint ?: if (active) colors.accent else colors.textMain, modifier = Modifier.size(21.dp))
    }
}

@Composable
fun QiPillButton(
    text: String,
    icon: ImageVector? = null,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    active: Boolean = false,
    enabled: Boolean = true,
) {
    val colors = QiTheme.colors
    val bg = when {
        active -> colors.accent
        else -> colors.surface
    }
    val fg = when {
        !enabled -> colors.textSub.copy(alpha = 0.5f)
        active && !colors.isLight -> Color.White
        active -> Color.White
        else -> colors.textMain
    }
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(bg)
            .clickable(enabled = enabled, interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(17.dp))
            Spacer(Modifier.width(7.dp))
        }
        Text(text, fontSize = 13.sp, fontWeight = FontWeight.Medium, color = fg, maxLines = 1)
    }
}

@Composable
fun QiSearchField(query: String, onQueryChange: (String) -> Unit, hint: String = "搜索歌曲、歌手或专辑", modifier: Modifier = Modifier) {
    val colors = QiTheme.colors
    Row(
        modifier = modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(colors.surface)
            .padding(horizontal = 14.dp).height(48.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Rounded.Search, contentDescription = null, tint = colors.textSub, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(10.dp))
        BasicTextField(
            value = query,
            onValueChange = onQueryChange,
            singleLine = true,
            textStyle = QiType.body.copy(color = colors.textMain),
            cursorBrush = SolidColor(colors.accent),
            modifier = Modifier.weight(1f),
            decorationBox = { inner ->
                Box(contentAlignment = Alignment.CenterStart) {
                    if (query.isEmpty()) Text(hint, color = colors.textSub, fontSize = 14.sp)
                    inner()
                }
            },
        )
        if (query.isNotEmpty()) {
            Icon(Icons.Rounded.Close, contentDescription = "清空搜索", tint = colors.textSub, modifier = Modifier.size(20.dp).clickable { onQueryChange("") })
        }
    }
}

@Composable
fun PlayingBars(playing: Boolean, modifier: Modifier = Modifier, color: Color = QiTheme.colors.accent) {
    val transition = rememberInfiniteTransition(label = "bars")
    val a by transition.animateFloat(0.3f, 1f, infiniteRepeatable(tween(520), RepeatMode.Reverse), label = "a")
    val b by transition.animateFloat(1f, 0.25f, infiniteRepeatable(tween(680), RepeatMode.Reverse), label = "b")
    val c by transition.animateFloat(0.4f, 0.9f, infiniteRepeatable(tween(430), RepeatMode.Reverse), label = "c")
    Row(modifier = modifier, horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.Bottom) {
        listOf(if (playing) a else 0.25f, if (playing) b else 0.5f, if (playing) c else 0.35f).forEach { h ->
            Box(Modifier.width(2.dp).height((4 + 11 * h).dp).clip(RoundedCornerShape(2.dp)).background(color))
        }
    }
}

@Composable
fun QiProgressSlider(progress: Float, durationMs: Long, onSeek: (Float) -> Unit, modifier: Modifier = Modifier) {
    val colors = QiTheme.colors
    var dragging by remember { mutableStateOf(false) }
    var dragValue by remember { mutableStateOf(0f) }
    val value = if (dragging) dragValue else progress.coerceIn(0f, 1f)
    Slider(
        value = value,
        onValueChange = { dragging = true; dragValue = it },
        onValueChangeFinished = { onSeek(dragValue); dragging = false },
        enabled = durationMs > 0L,
        modifier = modifier.fillMaxWidth().height(24.dp),
        colors = SliderDefaults.colors(
            thumbColor = colors.accent,
            activeTrackColor = colors.accent,
            inactiveTrackColor = colors.textSub.copy(alpha = 0.24f),
            disabledThumbColor = colors.textSub.copy(alpha = 0.35f),
            disabledActiveTrackColor = colors.textSub.copy(alpha = 0.2f),
        ),
    )
}

@Composable
fun SongListItem(
    song: Song,
    current: Boolean,
    isPlaying: Boolean,
    favorite: Boolean,
    onPlay: () -> Unit,
    onPlayNext: () -> Unit,
    onAddQueue: () -> Unit,
    onToggleFavorite: () -> Unit,
    onAddToPlaylist: () -> Unit,
    modifier: Modifier = Modifier,
    onRemove: (() -> Unit)? = null,
) {
    val colors = QiTheme.colors
    var menu by remember { mutableStateOf(false) }
    Row(
        modifier = modifier.fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(if (current) colors.accent.copy(alpha = 0.11f) else Color.Transparent)
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onPlay)
            .padding(horizontal = 8.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box {
            AlbumArt(song, modifier = Modifier.size(46.dp), shape = RoundedCornerShape(10.dp), showPlaceholderGlyph = false)
            if (current) {
                Box(Modifier.size(46.dp).background(Color.Black.copy(alpha = 0.45f)), contentAlignment = Alignment.Center) {
                    PlayingBars(isPlaying)
                }
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(song.displayTitle, style = QiType.listTitle, color = if (current) colors.accent else colors.textMain, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                if (song.isHiRes) { Spacer(Modifier.width(6.dp)); HrBadge() }
                if (song.isRemote) { Spacer(Modifier.width(6.dp)); Text("在线", fontSize = 10.sp, color = colors.textSub) }
            }
            Spacer(Modifier.height(3.dp))
            Text(song.displayArtist, fontSize = 12.sp, color = colors.textSub, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Text(song.listTrailingText, style = QiType.monoSmall, color = if (song.isHiRes) colors.gold else colors.textSub)
        Box {
            Icon(
                Icons.Rounded.MoreVert, contentDescription = "歌曲菜单", tint = colors.textSub,
                modifier = Modifier.size(44.dp).padding(11.dp).clickable { menu = true },
            )
            DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                DropdownMenuItem(text = { Text("立即播放") }, onClick = { menu = false; onPlay() })
                DropdownMenuItem(text = { Text("下一首播放") }, onClick = { menu = false; onPlayNext() })
                DropdownMenuItem(text = { Text("加入队列") }, onClick = { menu = false; onAddQueue() })
                DropdownMenuItem(
                    text = { Text(if (favorite) "取消收藏" else "收藏") },
                    leadingIcon = { Icon(if (favorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder, null) },
                    onClick = { menu = false; onToggleFavorite() },
                )
                DropdownMenuItem(
                    text = { Text("加入歌单") },
                    leadingIcon = { Icon(Icons.Rounded.PlaylistAdd, null) },
                    onClick = { menu = false; onAddToPlaylist() },
                )
                if (onRemove != null) {
                    DropdownMenuItem(text = { Text("从当前列表移除") }, onClick = { menu = false; onRemove() })
                }
            }
        }
    }
}

@Composable
fun EmptyState(title: String, subtitle: String, modifier: Modifier = Modifier) {
    val colors = QiTheme.colors
    Column(modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 48.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(title, color = colors.textMain, fontSize = 16.sp, fontWeight = FontWeight.Medium)
        Spacer(Modifier.height(8.dp))
        Text(subtitle, color = colors.textSub, fontSize = 13.sp, lineHeight = 20.sp)
    }
}

/** 三处列表共用的歌曲动作，避免某个页面漏接功能。 */
data class SongActionCallbacks(
    val playNext: (Song) -> Unit,
    val addQueue: (Song) -> Unit,
    val toggleFavorite: (Song) -> Unit,
    val addToPlaylist: (Song) -> Unit,
)
