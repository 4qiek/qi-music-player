package com.qi.player.ui.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.qi.player.playback.TenBandEqualizer
import com.qi.player.ui.component.NeuToggle
import com.qi.player.ui.component.QiIconButton
import com.qi.player.ui.component.QiPillButton
import com.qi.player.ui.theme.QiTheme
import kotlin.math.roundToInt

private val EqPresets = listOf(
    "原声" to floatArrayOf(0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f),
    "流行" to floatArrayOf(-1f, 1f, 3f, 3f, 1f, -1f, -1f, -1f, 1f, 2f),
    "摇滚" to floatArrayOf(4f, 3f, 1f, -1f, -2f, 1f, 3f, 4f, 4f, 3f),
    "低音" to floatArrayOf(6f, 5f, 4f, 2f, 0f, -1f, 0f, 1f, 2f, 2f),
    "人声" to floatArrayOf(-2f, -2f, 0f, 3f, 5f, 5f, 4f, 2f, 0f, -1f),
    "电子" to floatArrayOf(4f, 4f, 2f, 0f, -2f, 1f, 2f, 2f, 3f, 3f),
)

@Composable
fun EqualizerPanel(
    gains: FloatArray,
    enabled: Boolean,
    onEnabledChange: (Boolean) -> Unit,
    onPreset: (FloatArray) -> Unit,
    onGainChange: (band: Int, gainDb: Float) -> Unit,
    onReset: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = QiTheme.colors
    Column(modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        Spacer(Modifier.height(16.dp))
        Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("十段均衡器", fontSize = 21.sp, fontWeight = FontWeight.Bold, color = colors.textMain)
                Text("31 Hz – 16 kHz · ±12 dB", style = QiTheme.colors.run { com.qi.player.ui.theme.QiType.monoSmall }, color = colors.textSub)
            }
            NeuToggle(enabled, onEnabledChange, width = 44.dp, height = 24.dp)
            Spacer(Modifier.width(8.dp))
            QiIconButton(Icons.Rounded.Close, "收起均衡器", onClose, size = 40.dp)
        }
        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            EqPresets.forEach { (name, curve) ->
                val selected = gains.size == curve.size && gains.indices.all { kotlin.math.abs(gains[it] - curve[it]) < 0.1f }
                QiPillButton(name, null, { onPreset(curve.copyOf()) }, active = selected)
            }
            QiPillButton("归零", null, onReset)
        }
        Spacer(Modifier.height(12.dp))

        BoxWithConstraints(Modifier.fillMaxWidth().weight(1f).padding(bottom = 8.dp)) {
            val trackHeight = (maxHeight - 28.dp).coerceAtLeast(80.dp)
            Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                for (band in gains.indices) {
                    BandFader(gains[band], frequencyLabel(TenBandEqualizer.CENTER_FREQUENCIES[band]), trackHeight, enabled) { onGainChange(band, it) }
                }
            }
        }
    }
}

@Composable
private fun BandFader(gainDb: Float, label: String, trackHeight: Dp, enabled: Boolean, onChange: (Float) -> Unit) {
    val colors = QiTheme.colors
    val normalized = ((gainDb - TenBandEqualizer.MIN_GAIN_DB) / 24f).coerceIn(0f, 1f)
    var heightPx by remember { mutableStateOf(0f) }
    val knobHeight = 20.dp
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier.width(27.dp).height(trackHeight)
                .onSizeChanged { heightPx = it.height.toFloat() }
                .pointerInput(heightPx, enabled) {
                    if (heightPx <= 0f || !enabled) return@pointerInput
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        onChange(gainFromY(down.position.y, heightPx)); down.consume()
                        drag(down.id) { change -> onChange(gainFromY(change.position.y, heightPx)); change.consume() }
                    }
                }, contentAlignment = Alignment.Center,
        ) {
            Box(Modifier.width(4.dp).fillMaxHeight().clip(RoundedCornerShape(2.dp)).background(colors.textSub.copy(alpha = 0.22f)))
            Box(Modifier.width(20.dp).height(1.dp).background(colors.textSub.copy(alpha = 0.2f)))
            Box(
                Modifier.align(Alignment.TopCenter).offset(y = (trackHeight - knobHeight) * (1f - normalized))
                    .width(24.dp).height(knobHeight).shadow(4.dp, RoundedCornerShape(5.dp)).clip(RoundedCornerShape(5.dp)).background(colors.surface),
            ) {
                Box(Modifier.align(Alignment.Center).fillMaxWidth().height(2.dp).background(if (gainDb != 0f && enabled) colors.accent else colors.textSub))
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(label, fontSize = 9.sp, color = colors.textSub)
    }
}

private fun gainFromY(y: Float, heightPx: Float): Float {
    val normalized = (1f - y / heightPx).coerceIn(0f, 1f)
    return ((TenBandEqualizer.MIN_GAIN_DB + normalized * 24f) * 2f).roundToInt() / 2f
}

private fun frequencyLabel(hz: Int): String = if (hz >= 1000) "${hz / 1000}K" else "$hz"
