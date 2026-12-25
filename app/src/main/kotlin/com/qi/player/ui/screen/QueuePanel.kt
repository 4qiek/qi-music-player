package com.qi.player.ui.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.qi.player.playback.PlayerUiState
import com.qi.player.ui.component.EmptyState
import com.qi.player.ui.component.PlayingBars
import com.qi.player.ui.component.QiIconButton
import com.qi.player.ui.theme.QiTheme

@Composable
fun QueuePanel(
    ui: PlayerUiState,
    onPlayIndex: (Int) -> Unit,
    onRemove: (Int) -> Unit,
    onMove: (Int, Int) -> Unit,
    onClearUpcoming: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = QiTheme.colors
    val listState = rememberLazyListState()
    Column(
        modifier.fillMaxWidth().fillMaxHeight(0.92f).clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)).background(colors.surface).padding(horizontal = 14.dp),
    ) {
        Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f).padding(start = 6.dp)) {
                Text("播放队列", fontSize = 21.sp, fontWeight = FontWeight.Bold, color = colors.textMain)
                Text("${ui.queue.size} 首 · ${ui.queue.sumOf { it.durationMs } / 60000} 分钟", fontSize = 12.sp, color = colors.textSub)
            }
            Text("清除待播", fontSize = 13.sp, color = colors.accent, modifier = Modifier.clip(RoundedCornerShape(10.dp)).clickable { onClearUpcoming() }.padding(12.dp))
            QiIconButton(Icons.Rounded.Close, "关闭队列", onClose)
        }
        if (ui.queue.isEmpty()) {
            EmptyState("队列是空的", "播放任意歌曲后会在这里显示顺序")
        } else {
            LazyColumn(state = listState, modifier = Modifier.fillMaxSize()) {
                itemsIndexed(ui.queue) { index, song ->
                    val current = index == ui.index
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                            .background(if (current) colors.accent.copy(alpha = 0.12f) else colors.surface)
                            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { onPlayIndex(index) }
                            .padding(horizontal = 8.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(Modifier.size(28.dp), contentAlignment = Alignment.Center) {
                            if (current) PlayingBars(ui.isPlaying) else Text("${index + 1}", fontSize = 11.sp, color = colors.textSub)
                        }
                        Spacer(Modifier.width(8.dp))
                        Column(Modifier.weight(1f)) {
                            Text(song.displayTitle, fontSize = 14.sp, fontWeight = if (current) FontWeight.SemiBold else FontWeight.Normal, color = if (current) colors.accent else colors.textMain, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(song.displayArtist, fontSize = 11.sp, color = colors.textSub, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        if (!current) {
                            QiIconButton(Icons.Rounded.KeyboardArrowUp, "上移歌曲", { if (index > 0) onMove(index, index - 1) }, size = 36.dp, modifier = Modifier.let { it })
                            QiIconButton(Icons.Rounded.KeyboardArrowDown, "下移歌曲", { if (index < ui.queue.lastIndex) onMove(index, index + 1) }, size = 36.dp)
                            QiIconButton(Icons.Rounded.Close, "从队列移除", { onRemove(index) }, size = 36.dp)
                        }
                    }
                }
            }
        }
    }
}
