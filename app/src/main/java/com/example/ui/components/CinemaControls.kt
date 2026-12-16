package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.CosmosMode
import com.example.domain.CosmosUiState
import com.example.ui.theme.*

/** Compose guides are separate from the GL surface captured by PixelCopy. */
@Composable
fun CinemaControls(
    state: CosmosUiState,
    detailReady: Boolean,
    saving: Boolean,
    onCapture: () -> Unit,
    onPlay: () -> Unit,
    onLens: () -> Unit,
    onOrbit: () -> Unit,
    onExposure: () -> Unit,
    onExit: () -> Unit
) {
    var guides by remember { mutableStateOf(false) }
    val space = state.mode == CosmosMode.SPACE
    val helix = state.mode == CosmosMode.HELICAL
    val canFrame = space || helix || state.mode == CosmosMode.BLACK_HOLE
    val shape = RoundedCornerShape(32.dp)
    Box(Modifier.fillMaxSize()) {
        if (guides) Canvas(Modifier.fillMaxSize()) {
            val line = Color.White.copy(alpha = 0.26f)
            for (i in 1..2) {
                val x = i * size.width / 3f
                val y = i * size.height / 3f
                drawLine(line, Offset(x, 0f), Offset(x, size.height))
                drawLine(line, Offset(0f, y), Offset(size.width, y))
            }
        }
        Row(
            Modifier.align(Alignment.TopEnd).safeDrawingPadding().padding(12.dp)
                .background(ObsidianGlass, shape).border(1.dp, HairlineGold, shape),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (space && detailReady) {
                Text("8K", Modifier.padding(start = 16.dp), color = EmeraldStatus,
                    style = MaterialTheme.typography.labelLarge)
            }
            IconButton(onClick = { guides = !guides }, modifier = Modifier.testTag("cinema_grid")) {
                Icon(Icons.Rounded.GridOn, "شبكة التكوين", tint = if (guides) ChampagneGold else NebulaSlate)
            }
            IconButton(onClick = onExit, modifier = Modifier.testTag("exit_cinema_button")) {
                Icon(Icons.Rounded.Visibility, stringResource(R.string.action_exit_cinema), tint = StarlightInk)
            }
        }
        Row(
            Modifier.align(Alignment.BottomCenter).safeDrawingPadding().padding(16.dp)
                .background(ObsidianGlass, shape).border(1.dp, HairlineGold, shape)
                .padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (space || helix) {
                IconButton(onClick = onPlay, modifier = Modifier.testTag("cinema_play")) {
                    Icon(if (state.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        stringResource(if (state.isPlaying) R.string.action_pause else R.string.action_play),
                        tint = StarlightInk)
                }
                IconButton(onClick = onOrbit, modifier = Modifier.testTag("cinema_orbit")) {
                    if (helix) Text(if (state.helixTunnel) "بانوراما" else "نفق", color = AstralCyan,
                        style = MaterialTheme.typography.labelMedium)
                    else Icon(Icons.Rounded.Refresh, "دوران الكاميرا حول الكوكب",
                        tint = if (state.cinemaOrbit) ChampagneGold else NebulaSlate)
                }
            }
            IconButton(
                onClick = onCapture,
                enabled = !saving,
                modifier = Modifier.testTag("cinema_capture").size(54.dp).border(2.dp, ChampagneGold, CircleShape)
            ) {
                Icon(Icons.Rounded.CameraAlt, stringResource(R.string.action_snapshot),
                    modifier = Modifier.size(44.dp).background(if (saving) NebulaSlate else ChampagneBright, CircleShape)
                        .padding(10.dp), tint = ObsidianVoid)
            }
            if (canFrame) {
                IconButton(onClick = onLens, modifier = Modifier.testTag("cinema_lens")) {
                    Text("${state.cinemaFovDeg}°", color = ChampagneGold, style = MaterialTheme.typography.labelLarge)
                }
            }
            IconButton(onClick = onExposure, modifier = Modifier.testTag("cinema_exposure")) {
                Text(when (state.cinemaExposure) {
                    1 -> "+½"
                    -1 -> "−½"
                    else -> "EV"
                }, color = StarlightInk, style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}
