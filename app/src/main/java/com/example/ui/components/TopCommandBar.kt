package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.domain.*
import com.example.ui.theme.*

@Composable
internal fun OrbitMark(modifier: Modifier) {
    Canvas(modifier) {
        val r = size.minDimension * 0.34f
        val gold = Brush.linearGradient(listOf(ChampagneBright, ChampagneGold, ChampagneMuted))
        drawCircle(gold, r, style = Stroke(r * 0.085f))
        rotate(-32f) {
            drawOval(gold, center - Offset(r*1.52f, r*0.36f), Size(3.04f*r, 0.72f*r), style = Stroke(0.085f*r))
            drawCircle(AstralCyanSoft, r * 0.16f, center + Offset(r*1.23f, -0.2f*r))
        }
        drawCircle(gold, r * 0.49f)
    }
}

@Composable
fun TopCommandBar(
    state: CosmosUiState,
    isWideScreen: Boolean,
    isCompactWidth: Boolean = false,
    onSelectMode: (CosmosMode) -> Unit,
    onToggleAudio8D: () -> Unit,
    onTakeSnapshot: () -> Unit,
    onToggleCinema: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier.fillMaxWidth().background(Brush.verticalGradient(
        listOf(Color(0xC902050C), Color.Transparent))).padding(horizontal = 12.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(if (isWideScreen) Modifier.width(188.dp) else Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically) {
                OrbitMark(Modifier.size(if (isCompactWidth) 35.dp else 40.dp))
                Spacer(Modifier.width(7.dp))
                Column {
                    Text(stringResource(R.string.brand_title), color = ChampagneBright, fontSize = 15.sp,
                        fontWeight = FontWeight.Bold, fontFamily = SpaceGroteskFontFamily, letterSpacing = 2.1.sp,
                        lineHeight = 18.sp, maxLines = 1)
                    Text(AstrophysicsEngine.formatUtcClock(state.simEpochMillis),
                        color = Color(0xFFC1CFE0), fontSize = 9.sp, lineHeight = 14.sp,
                        fontFamily = JetBrainsMonoFontFamily, maxLines = 1)
                    if (state.texturesLoadedCount < state.texturesTotalCount) {
                        LinearProgressIndicator(progress = {
                            (state.texturesLoadedCount.toFloat() / state.texturesTotalCount.coerceAtLeast(1)).coerceIn(0f,1f)
                        }, modifier = Modifier.padding(top = 3.dp).height(2.dp).width(92.dp),
                            color = AstralCyanSoft, trackColor = HairlineLight)
                    }
                }
            }
            if (isWideScreen) {
                ModeSelectorBar(state.mode, onSelectMode, true, Modifier.weight(1f))
            }
            ConsoleIcon(if (state.audio8DEnabled) Icons.Rounded.VolumeUp else Icons.Rounded.Headphones,
                stringResource(R.string.action_audio_8d), "audio_8d_button", onToggleAudio8D,
                active = state.audio8DEnabled, round = true)
            ConsoleIcon(Icons.Rounded.CameraAlt, stringResource(R.string.action_snapshot),
                "snapshot_button", onTakeSnapshot, round = true)
            ConsoleIcon(Icons.Rounded.Fullscreen, stringResource(R.string.action_cinema),
                "cinema_button", onToggleCinema, round = true)
        }
        if (!isWideScreen) ModeSelectorBar(state.mode, onSelectMode, false, Modifier.fillMaxWidth())
    }
}

@Composable
private fun ModeSelectorBar(current: CosmosMode, select: (CosmosMode) -> Unit, wide: Boolean, modifier: Modifier) {
    LuxuryGlassPanel(modifier, RoundedCornerShape(19.dp), contentPadding = PaddingValues(4.dp)) {
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val cell = maxOf((maxWidth - 12.dp) / 5f, 65.dp * LocalDensity.current.fontScale)
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                CosmosMode.entries.forEach { mode ->
                    val active = mode == current
                    val icon = when (mode) {
                        CosmosMode.SPACE -> Icons.Rounded.Public
                        CosmosMode.HELICAL -> Icons.Rounded.Waves
                        CosmosMode.EARTH_SKY -> Icons.Rounded.NightsStay
                        CosmosMode.GALAXY -> Icons.Rounded.Cyclone
                        CosmosMode.BLACK_HOLE -> Icons.Rounded.DonutLarge
                    }
                    val tint = if (active) ObsidianDeep else Color(0xFFD2DFEF)
                    Column(Modifier.width(cell).heightIn(min = if (wide) 48.dp else 52.dp)
                        .testTag("mode_${mode.name.lowercase()}")
                        .consoleKey(RoundedCornerShape(14.dp), if (active) Finish.GOLD else Finish.GLASS,
                            active = active, onClick = { select(mode) }).padding(vertical = 5.dp),
                        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                        if (!wide) {
                            Icon(icon, null, Modifier.size(19.dp), tint = if (active) tint else AstralCyanSoft)
                            Spacer(Modifier.height(3.dp))
                        }
                        Text(mode.labelAr, color = tint, style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium)
                    }
                }
            }
        }
    }
}
