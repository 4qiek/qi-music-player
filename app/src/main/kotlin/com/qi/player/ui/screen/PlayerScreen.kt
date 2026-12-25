package com.qi.player.ui.screen

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Subject
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.Player
import com.qi.player.data.LyricsResult
import com.qi.player.data.Song
import com.qi.player.playback.PlayerUiState
import com.qi.player.ui.component.AlbumArt
import com.qi.player.ui.component.HrBadge
import com.qi.player.ui.component.LyricView
import com.qi.player.ui.component.QiIconButton
import com.qi.player.ui.component.QiProgressSlider
import com.qi.player.ui.theme.QiTheme
import com.qi.player.ui.theme.QiType

/** 简洁黑白灰主播放页。所有按钮都有真实动作，不使用隐藏手势。 */
@Composable
fun PlayerScreen(
    ui: PlayerUiState,
    lyrics: LyricsResult,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenEqualizer: () -> Unit,
    onOpenQueue: () -> Unit,
    onOpenSleep: () -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onCycleSpeed: () -> Unit,
    onSeek: (Float) -> Unit,
    onSeekToMs: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = QiTheme.colors
    var showLyrics by remember { mutableStateOf(false) }

    Column(modifier = modifier.fillMaxSize().padding(horizontal = 22.dp)) {
        Row(Modifier.fillMaxWidth().padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("QI", style = QiType.brand, color = colors.textMain)
                Text(if (ui.current?.isRemote == true) "STREAMING · 在线播放" else "NOW PLAYING", style = QiType.sectionLabel, color = colors.textSub)
            }
            QiIconButton(Icons.Rounded.GraphicEq, "十段均衡器", onOpenEqualizer)
            QiIconButton(Icons.Rounded.Settings, "设置", onOpenSettings)
        }

        BoxWithConstraints(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
            val stageSize = minOf(maxWidth * 0.78f, maxHeight * 0.92f)
            FlipStage(stageSize, showLyrics, { showLyrics = !showLyrics }, ui, lyrics, onSeekToMs)
        }

        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(ui.current?.displayTitle ?: "未在播放", style = QiType.songTitle, color = colors.textMain, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                    if (ui.current?.isHiRes == true) { Spacer(Modifier.width(8.dp)); HrBadge() }
                }
                Spacer(Modifier.height(5.dp))
                Text(ui.current?.let { "${it.displayArtist} · ${it.album.ifBlank { "单曲" }}" } ?: "从音乐或在线页选择歌曲", style = QiType.artist, color = colors.textSub, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            QiIconButton(
                if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                if (isFavorite) "取消收藏" else "收藏", onToggleFavorite,
                active = isFavorite, tint = if (isFavorite) colors.accent else null,
            )
            QiIconButton(Icons.Rounded.QueueMusic, "播放队列", onOpenQueue)
        }

        Spacer(Modifier.height(12.dp))
        val progress = if (ui.durationMs > 0L) ui.positionMs.toFloat() / ui.durationMs else 0f
        QiProgressSlider(progress, ui.durationMs, onSeek)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(Song.formatDuration(ui.positionMs), style = QiType.monoSmall, color = colors.textSub)
            Text(Song.formatDuration(ui.durationMs), style = QiType.monoSmall, color = colors.textSub)
        }

        Spacer(Modifier.height(4.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
            QiIconButton(Icons.Rounded.SkipPrevious, "上一首", onPrevious, size = 52.dp)
            Box(
                Modifier.size(78.dp).clip(CircleShape).background(colors.accent)
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onPlayPause),
                contentAlignment = Alignment.Center,
            ) {
                Icon(if (ui.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, if (ui.isPlaying) "暂停" else "播放", tint = Color.White, modifier = Modifier.size(36.dp))
            }
            QiIconButton(Icons.Rounded.SkipNext, "下一首", onNext, size = 52.dp)
        }

        Row(Modifier.fillMaxWidth().padding(bottom = 6.dp), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
            QiIconButton(Icons.Rounded.Shuffle, "随机播放${if (ui.shuffleEnabled) "已开启" else "已关闭"}", onToggleShuffle, size = 44.dp, active = ui.shuffleEnabled)
            QiIconButton(
                when (ui.repeatMode) { Player.REPEAT_MODE_ONE -> Icons.Rounded.RepeatOne; else -> Icons.Rounded.Repeat },
                "循环模式：${when (ui.repeatMode) { Player.REPEAT_MODE_ONE -> "单曲循环"; Player.REPEAT_MODE_ALL -> "列表循环"; else -> "顺序播放" }}",
                onCycleRepeat, size = 44.dp, active = ui.repeatMode != Player.REPEAT_MODE_OFF,
            )
            Box(Modifier.size(44.dp).clip(CircleShape).clickable { onCycleSpeed() }, contentAlignment = Alignment.Center) {
                Text(String.format(java.util.Locale.US, "%.2f", ui.playbackSpeed).trimEnd('0').trimEnd('.') + "×", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = if (ui.playbackSpeed != 1f) colors.accent else colors.textMain)
            }
            val timerActive = ui.sleepTimerEndsAt > System.currentTimeMillis()
            QiIconButton(Icons.Rounded.Timer, if (timerActive) "定时停止已开启" else "定时停止", onOpenSleep, size = 44.dp, active = timerActive)
        }

        ui.error?.let {
            Text(it, fontSize = 11.sp, color = colors.accent, maxLines = 1, modifier = Modifier.fillMaxWidth().padding(bottom = 2.dp))
        }
    }
}

@Composable
private fun FlipStage(
    size: Dp,
    showLyrics: Boolean,
    onFlip: () -> Unit,
    ui: PlayerUiState,
    lyrics: LyricsResult,
    onSeekToMs: (Long) -> Unit,
) {
    val colors = QiTheme.colors
    val rotation by animateFloatAsState(if (showLyrics) 180f else 0f, tween(480, easing = FastOutSlowInEasing), label = "flip")
    val scale by animateFloatAsState(if (ui.isPlaying) 1f else 0.955f, spring(dampingRatio = 0.78f), label = "coverScale")

    val pulseTransition = rememberInfiniteTransition(label = "ambient")
    val pulse by pulseTransition.animateFloat(0.82f, 1.12f, infiniteRepeatable(tween(2100), RepeatMode.Reverse), label = "pulse")

    Box(Modifier.size(size), contentAlignment = Alignment.Center) {
        // 自定义强调色只做很轻的呼吸光晕，背景仍严格黑白灰。
        Box(
            Modifier.size(size * (if (ui.isPlaying) pulse else 0.9f))
                .background(Brush.radialGradient(listOf(colors.accent.copy(alpha = if (ui.isPlaying) 0.24f else 0.06f), Color.Transparent))),
        )
        // 黑胶底纹只做轮廓，颜色仍保持黑白灰。
        Box(
            Modifier.size(size * 0.94f).clip(CircleShape).background(colors.inset)
                .border(1.dp, colors.textSub.copy(alpha = 0.16f), CircleShape)
                .graphicsLayer { rotationZ = if (ui.isPlaying) rotation / 3f else 0f },
        ) {
            Box(Modifier.align(Alignment.Center).size(size * 0.36f).clip(CircleShape).border(1.dp, colors.textSub.copy(alpha = 0.12f), CircleShape))
        }

        AlbumArt(
            song = ui.current,
            modifier = Modifier.size(size * 0.92f)
                .graphicsLayer { scaleX = scale; scaleY = scale; rotationY = rotation; cameraDistance = 14f * density }
                .alpha(if (rotation <= 90f) 1f else 0f)
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onFlip),
            shape = RoundedCornerShape(26.dp),
            elevation = 18.dp,
        )

        Box(
            Modifier.size(size).graphicsLayer { rotationY = rotation - 180f; cameraDistance = 14f * density }
                .alpha(if (rotation > 90f) 1f else 0f)
                .clip(RoundedCornerShape(26.dp)).background(colors.surface)
                .border(1.dp, colors.hairline, RoundedCornerShape(26.dp)),
        ) {
            LyricView(lyrics, ui.positionMs, onSeekToMs, Modifier.fillMaxSize().padding(horizontal = 8.dp, vertical = 34.dp))
            Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp).align(Alignment.TopCenter), verticalAlignment = Alignment.CenterVertically) {
                Text("歌词", style = QiType.sectionLabel, color = colors.textSub, modifier = Modifier.weight(1f))
                QiIconButton(Icons.Rounded.Subject, "返回封面", onFlip, size = 36.dp)
            }
        }
    }
}
