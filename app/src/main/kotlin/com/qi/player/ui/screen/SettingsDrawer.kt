package com.qi.player.ui.screen

import android.graphics.Color as AndroidColor
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Refresh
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.qi.player.ui.component.NeuToggle
import com.qi.player.ui.component.QiIconButton
import com.qi.player.ui.component.QiPillButton
import com.qi.player.ui.theme.QiTheme
import java.util.Locale

/** 全页设置：基底永远黑白灰，强调色完全开放给用户。 */
@Composable
fun SettingsDrawer(
    lightTheme: Boolean,
    accentArgb: Int,
    crossfade: Boolean,
    gapless: Boolean,
    onlineLyrics: Boolean,
    treeUri: String?,
    onToggleTheme: (Boolean) -> Unit,
    onAccentChange: (Int) -> Unit,
    onCrossfadeChange: (Boolean) -> Unit,
    onGaplessChange: (Boolean) -> Unit,
    onOnlineLyricsChange: (Boolean) -> Unit,
    onImportFolder: () -> Unit,
    onRescan: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = QiTheme.colors
    Column(modifier.fillMaxSize().background(colors.bg).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
        Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            QiIconButton(Icons.Rounded.ArrowBack, "返回", onClose)
            Spacer(Modifier.width(10.dp))
            Column {
                Text("设置", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = colors.textMain)
                Text("QI 1.1.0", fontSize = 11.sp, color = colors.textSub)
            }
        }

        Section("外观")
        SettingSwitch("浅色外观", "冷白背景；关闭为纯黑灰外观", lightTheme, onToggleTheme)
        Spacer(Modifier.height(10.dp))
        AccentEditor(accentArgb, onAccentChange)

        Section("曲库与歌词")
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            QiPillButton(if (treeUri == null) "导入音乐文件夹" else "更换音乐文件夹", Icons.Rounded.FolderOpen, onImportFolder, Modifier.weight(1f))
            QiPillButton("重新扫描", Icons.Rounded.Refresh, onRescan, Modifier.weight(1f))
        }
        Spacer(Modifier.height(10.dp))
        SettingSwitch("联网补全歌词", "本地 .lrc 优先；本地无歌词时查询 LRCLIB", onlineLyrics, onOnlineLyricsChange)

        Section("播放引擎")
        SettingSwitch("切歌淡出淡入", "单播放器音量过渡，非双播放器叠加", crossfade, onCrossfadeChange)
        Spacer(Modifier.height(10.dp))
        SettingSwitch("无缝播放", "关闭后自动切歌之间留 0.4 秒间隙", gapless, onGaplessChange)

        Section("关于")
        Text("本地音乐使用 Media3 与独立后台媒体会话；在线音乐通过 Navidrome / Subsonic 官方接口串流。所有均衡器推子接入实时 PCM 音频链。", fontSize = 12.sp, lineHeight = 19.sp, color = colors.textSub)
        Spacer(Modifier.height(36.dp))
    }
}

@Composable
private fun Section(title: String) {
    val colors = QiTheme.colors
    Text(title, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = colors.textSub, modifier = Modifier.padding(top = 24.dp, bottom = 10.dp))
}

@Composable
private fun SettingSwitch(title: String, subtitle: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    val colors = QiTheme.colors
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(colors.surface).padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 14.sp, fontWeight = FontWeight.Medium, color = colors.textMain)
            Text(subtitle, fontSize = 11.sp, lineHeight = 16.sp, color = colors.textSub, modifier = Modifier.padding(top = 3.dp))
        }
        Spacer(Modifier.width(12.dp))
        NeuToggle(checked, onChange, width = 42.dp, height = 22.dp)
    }
}

@Composable
private fun AccentEditor(accentArgb: Int, onChange: (Int) -> Unit) {
    val colors = QiTheme.colors
    val hsv = remember(accentArgb) { FloatArray(3).also { AndroidColor.colorToHSV(accentArgb, it) } }
    var hue by remember { mutableStateOf(hsv[0]) }
    var saturation by remember { mutableStateOf(hsv[1]) }
    var value by remember { mutableStateOf(hsv[2]) }

    fun emit() { onChange(AndroidColor.HSVToColor(floatArrayOf(hue, saturation, value))) }

    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(colors.surface).padding(14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("强调色", fontSize = 14.sp, fontWeight = FontWeight.Medium, color = colors.textMain, modifier = Modifier.weight(1f))
            Text("#${"%06X".format(accentArgb and 0xFFFFFF)}", fontSize = 12.sp, fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace, color = colors.textSub)
            Box(Modifier.padding(start = 12.dp).size(24.dp).clip(CircleShape).background(Color(accentArgb)))
        }
        Spacer(Modifier.height(14.dp))
        val presets = listOf(0xFF8A919E.toInt(), 0xFFE5E7EB.toInt(), 0xFF4F6BFF.toInt(), 0xFF28A745.toInt(), 0xFFE5484D.toInt(), 0xFFF08C00.toInt(), 0xFF9C5CFF.toInt(), 0xFFE5478D.toInt())
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            presets.forEach { argb ->
                Box(Modifier.size(30.dp).clip(CircleShape).background(Color(argb)).clickable {
                    AndroidColor.colorToHSV(argb, hsv); hue = hsv[0]; saturation = hsv[1]; value = hsv[2]; onChange(argb)
                })
            }
        }
        Spacer(Modifier.height(14.dp))
        ColorSlider("色相", hue, 0f, 359f) { hue = it; emit() }
        ColorSlider("饱和度", saturation, 0f, 1f) { saturation = it; emit() }
        ColorSlider("明度", value, 0.2f, 1f) { value = it; emit() }
        Spacer(Modifier.height(8.dp))
        QiPillButton("恢复纯灰白", null, { onChange(0xFF8A919E.toInt()); hue = 220f; saturation = 0.12f; value = 0.62f }, Modifier.fillMaxWidth())
    }
}

@Composable
private fun ColorSlider(label: String, value: Float, min: Float, max: Float, onChange: (Float) -> Unit) {
    val colors = QiTheme.colors
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, fontSize = 12.sp, color = colors.textSub, modifier = Modifier.width(44.dp))
        Slider(value, onChange, valueRange = min..max, modifier = Modifier.weight(1f), colors = SliderDefaults.colors(thumbColor = colors.accent, activeTrackColor = colors.accent, inactiveTrackColor = colors.hairline))
    }
}
