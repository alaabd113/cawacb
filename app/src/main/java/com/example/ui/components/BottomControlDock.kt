package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.ui.text.font.FontWeight
import com.example.ui.theme.ChampagneBright
import com.example.ui.theme.AstralCyanSoft
import androidx.compose.material.icons.rounded.FastRewind
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.domain.ActiveDrawer
import com.example.domain.CelestialBodyId
import com.example.domain.CosmosMode
import com.example.domain.CosmosUiState
import com.example.domain.SolarCatalog
import com.example.domain.TimeSpeeds
import com.example.ui.theme.AccretionAmber
import com.example.ui.theme.AstralCyan
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.HairlineCyan
import com.example.ui.theme.HairlineGold
import com.example.ui.theme.HairlineLight
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NebulaSlate
import com.example.ui.theme.StarlightInk

@Composable
fun BottomControlDock(
    state: CosmosUiState,
    onSelectBody: (CelestialBodyId) -> Unit,
    onTogglePlay: () -> Unit,
    onToggleReverse: () -> Unit,
    onResetNow: () -> Unit,
    onSelectSpeed: (Int) -> Unit,
    onVoyage: () -> Unit,
    onNight: () -> Unit,
    onOpenStudio: () -> Unit,
    onToggleSpacetime: () -> Unit,
    onOpenPlaces: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val short = LocalConfiguration.current.screenHeightDp < 500
    Column(
        modifier = modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 12.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        if (!short && (state.mode == CosmosMode.SPACE || state.mode == CosmosMode.HELICAL)) {
            Row(Modifier.widthIn(max = 800.dp).horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                BodyRail(state, onSelectBody)
            }
        }
        LuxuryGlassPanel(
            modifier = Modifier.widthIn(max = 880.dp).fillMaxWidth(),
            shape = RoundedCornerShape(24.dp), borderColor = HairlineLight,
            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                    DockActionButton(Icons.Rounded.NightsStay, "مرصد الليلة", true, AstralCyanSoft, onNight, "open_night")
                    DockActionButton(Icons.Rounded.PlayCircle, "رحلة 60 ث", true, ChampagneBright, onVoyage, "open_voyage")
                    CompactIconChip(Icons.Rounded.AutoAwesome, stringResource(R.string.action_studio),
                        false, onOpenStudio, "open_studio_button")
                    CompactIconChip(Icons.Rounded.GridOn, stringResource(R.string.action_spacetime),
                        state.settings.spacetimeGrid, onToggleSpacetime, "toggle_spacetime_button")
                    CompactIconChip(Icons.Rounded.Place, stringResource(R.string.action_places),
                        false, onOpenPlaces, "open_places_button")
                    CompactIconChip(Icons.Rounded.Settings, stringResource(R.string.action_settings),
                        false, onOpenSettings, "open_settings_button")
                    if (short) BodyRail(state, onSelectBody)
                }
                // Row 2: Time Transport + Speed Chips
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CompactIconChip(
                        icon = if (state.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = stringResource(if (state.isPlaying) R.string.action_pause else R.string.action_play),
                        active = state.isPlaying,
                        onClick = onTogglePlay,
                        tag = "play_pause_button"
                    )
                    CompactIconChip(
                        icon = Icons.Rounded.FastRewind,
                        contentDescription = stringResource(R.string.action_reverse),
                        active = state.isReversed,
                        onClick = onToggleReverse,
                        tag = "reverse_time_button"
                    )
                    LuxuryPillButton(
                        text = stringResource(R.string.action_now),
                        selected = false,
                        onClick = onResetNow,
                        tone = PillTone.NEUTRAL,
                        minHeight = 36.dp,
                        tag = "reset_now_button"
                    )
                    Spacer(Modifier.width(2.dp))
                    TimeSpeeds.options.forEachIndexed { idx, opt ->
                        val active = state.speedIndex == idx
                        Box(
                            modifier = Modifier
                                .testTag("speed_${opt.id}")
                                .defaultMinSize(minHeight = 36.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (active) AstralCyan.copy(alpha = 0.22f) else Color(0x0DFFFFFF))
                                .border(
                                    0.8.dp,
                                    if (active) HairlineCyan else Color(0x14FFFFFF),
                                    RoundedCornerShape(10.dp)
                                )
                                .clickable { onSelectSpeed(idx) }
                                .padding(horizontal = 11.dp, vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = opt.label,
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 10.5.sp,
                                color = if (active) Color.White else NebulaSlate
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DockActionButton(
    icon: ImageVector,
    label: String,
    active: Boolean,
    accent: Color,
    onClick: () -> Unit,
    tag: String
) {
    Row(
        modifier = Modifier
            .testTag(tag)
            .defaultMinSize(minHeight = 46.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(
                if (active) accent.copy(alpha = 0.24f) else Color(0x10FFFFFF)
            )
            .border(
                0.85.dp,
                if (active) accent.copy(alpha = 0.72f) else HairlineLight,
                RoundedCornerShape(12.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 11.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (active) Color.White else accent,
            modifier = Modifier.size(16.dp)
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (active) Color.White else StarlightInk
        )
    }
}

@Composable
private fun CompactIconChip(
    icon: ImageVector,
    contentDescription: String,
    active: Boolean,
    onClick: () -> Unit,
    tag: String
) {
    Box(
        modifier = Modifier
            .testTag(tag)
            .size(44.dp)
            .clip(RoundedCornerShape(11.dp))
            .background(if (active) AstralCyan.copy(alpha = 0.24f) else Color(0x10FFFFFF))
            .border(0.85.dp, if (active) HairlineCyan else HairlineLight, RoundedCornerShape(11.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (active) Color.White else ChampagneGold,
            modifier = Modifier.size(19.dp)
        )
    }
}


@Composable
private fun BodyRail(state: CosmosUiState, select: (CelestialBodyId) -> Unit) {
    SolarCatalog.planets.forEach { spec ->
        val active = state.selectedBody == spec.id
        val shape = RoundedCornerShape(14.dp)
        Row(Modifier.clip(shape).background(if (active) Color(0xF018253A) else Color(0xC2080F20))
            .border(1.dp, if (active) spec.accentColor else HairlineLight, shape)
            .testTag("body_${spec.id.name.lowercase()}").clickable { select(spec.id) }
            .heightIn(min = 48.dp).padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically) {
            BodyGlyph(spec, Modifier.size(28.dp))
            Spacer(Modifier.width(5.dp))
            Text(spec.nameAr, color = if (active) Color.White else StarlightInk,
                fontWeight = if (active) FontWeight.Bold else FontWeight.Normal, style = MaterialTheme.typography.labelMedium)
        }
    }
}
