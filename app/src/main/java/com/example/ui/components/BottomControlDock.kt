package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.Canvas
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.*
import com.example.ui.theme.*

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
    val hasBodies = state.mode == CosmosMode.SPACE || state.mode == CosmosMode.HELICAL
    Column(modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 10.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(7.dp)) {
        if (hasBodies && !short) BodyRail(state, onSelectBody)
        LuxuryGlassPanel(Modifier.widthIn(max = if (short) 980.dp else 600.dp).fillMaxWidth(),
            shape = RoundedCornerShape(24.dp), contentPadding = PaddingValues(7.dp)) {
            BoxWithConstraints(Modifier.fillMaxWidth()) {
                val single = short && maxWidth >= 650.dp
                val panelWidth = maxWidth
                val actions: @Composable RowScope.() -> Unit = {
                    if (short && hasBodies) PlanetSelector(state.selectedBody, onSelectBody)
                    DockActionButton(Modifier.weight(1f), Icons.Rounded.NightsStay, "مرصد الليلة",
                        "open_night", false, onNight)
                    DockActionButton(Modifier.weight(1f), Icons.Rounded.PlayCircle, "رحلة 60 ث",
                        "open_voyage", true, onVoyage)
                    ConsoleIcon(Icons.Rounded.Tune, stringResource(R.string.action_studio),
                        "open_studio_button", onOpenStudio)
                    ConsoleIcon(Icons.Rounded.Settings, stringResource(R.string.action_settings),
                        "open_settings_button", onOpenSettings)
                }
                val time: @Composable RowScope.() -> Unit = {
                    ConsoleIcon(if (state.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        stringResource(if (state.isPlaying) R.string.action_pause else R.string.action_play),
                        "play_pause_button", onTogglePlay, active = state.isPlaying, round = true)
                    ConsoleIcon(Icons.Rounded.FastRewind, stringResource(R.string.action_reverse),
                        "reverse_time_button", onToggleReverse, active = state.isReversed)
                    Box(Modifier.testTag("reset_now_button").width(48.dp).heightIn(min = 48.dp)
                        .consoleKey(onClick = onResetNow), contentAlignment = Alignment.Center) {
                        Text(stringResource(R.string.action_now), color = StarlightInk, style = MaterialTheme.typography.labelLarge)
                    }
                    SpeedSelector(Modifier.weight(1f), state.speedIndex, onSelectSpeed)
                    ConsoleIcon(Icons.Rounded.Place, stringResource(R.string.action_places), "open_places_button", onOpenPlaces)
                    ConsoleIcon(Icons.Rounded.GridOn, stringResource(R.string.action_spacetime),
                        "toggle_spacetime_button", onToggleSpacetime, active = state.settings.spacetimeGrid)
                }
                if (single) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically) {
                        actions()
                        Spacer(Modifier.width(1.dp).height(26.dp).background(HairlineLight))
                        time()
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        Row(Modifier.horizontalScroll(rememberScrollState())
                            .width(maxOf(panelWidth, if (short && hasBodies) 378.dp else 326.dp)),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically, content = actions)
                        Row(Modifier.horizontalScroll(rememberScrollState()).width(maxOf(panelWidth, 326.dp)),
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            verticalAlignment = Alignment.CenterVertically, content = time)
                    }
                }
            }
        }
    }
}

@Composable
internal fun BodyRail(state: CosmosUiState, select: (CelestialBodyId) -> Unit, modifier: Modifier = Modifier) {
    BoxWithConstraints(modifier.widthIn(max = 740.dp).fillMaxWidth()) {
        val density = LocalDensity.current
        val gap = with(density) { 6.dp.roundToPx() }
        val minWidth = with(density) { (56.dp * fontScale.coerceAtLeast(1f)).roundToPx() }
        val count = SolarCatalog.planets.size
        val visible = ((constraints.maxWidth + gap) / (minWidth + gap)).coerceIn(1, count)
        val cellPx = ((constraints.maxWidth + gap) / visible - gap).coerceAtLeast(1)
        val cell = with(density) { cellPx.toDp() }
        val scroll = rememberScrollState()
        val index = SolarCatalog.planets.indexOfFirst { it.id == state.selectedBody }
        LaunchedEffect(index, visible, cellPx) {
            val stride = cellPx + gap
            val first = (index - visible + 1).coerceAtLeast(0) * stride
            val last = index.coerceAtLeast(0) * stride
            scroll.scrollTo(scroll.value.coerceIn(first, last))
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Row(Modifier.horizontalScroll(scroll), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                SolarCatalog.planets.forEach { spec ->
                    val active = state.selectedBody == spec.id
                    Column(Modifier.width(cell).testTag("body_${spec.id.name.lowercase()}")
                        .consoleKey(RoundedCornerShape(18.dp), if (active) Finish.INSET else Finish.GLASS,
                            accent = spec.accentColor, active = active, onClick = { select(spec.id) })
                        .padding(vertical = 5.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        BodyGlyph(spec, Modifier.size(34.dp))
                        Text(spec.nameAr, color = if (active) AstralCyanSoft else StarlightInk,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                            style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
            if (visible < count) {
                Canvas(Modifier.padding(top = 5.dp).width(70.dp).height(2.dp)) {
                    val thumb = size.width * visible / count
                    val x = (size.width - thumb) * (1f - scroll.value.toFloat() / scroll.maxValue.coerceAtLeast(1))
                    val radius = CornerRadius(size.height / 2f)
                    drawRoundRect(HairlineLight, cornerRadius = radius)
                    drawRoundRect(ChampagneGold, Offset(x, 0f), Size(thumb, size.height), radius)
                }
            }
        }
    }
}

@Composable
private fun SpeedSelector(modifier: Modifier, index: Int, select: (Int) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    val labels = listOf("زمن حقيقي", "ساعة", "يوم", "أسبوع", "30 يومًا")
    val rates = listOf("1×", "ساعة/ث", "يوم/ث", "أسبوع/ث", "30 يوم/ث")
    Box(modifier) {
        Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("speed_selector")
            .consoleKey(material = Finish.INSET, accent = AstralCyanSoft, onClick = { expanded = true }),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
            BoxWithConstraints(Modifier.weight(1f, fill = false)) {
                val compact = maxWidth < 65.dp * LocalDensity.current.fontScale
                Text(if (compact) TimeSpeeds.options[index].label else rates[index],
                    style = MaterialTheme.typography.labelLarge, color = AstralCyanSoft)
            }
            Icon(Icons.Rounded.ExpandMore, "سرعة الزمن", Modifier.size(16.dp), tint = AstralCyanSoft)
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            TimeSpeeds.options.forEachIndexed { i, speed ->
                DropdownMenuItem(
                    modifier = Modifier.testTag("speed_${speed.id}"),
                    text = { Text(if (i == 0) labels[i] else "${labels[i]} في الثانية",
                        color = if (i == index) ChampagneGold else StarlightInk) },
                    leadingIcon = { if (i == index) Icon(Icons.Rounded.Check, null, tint = ChampagneGold) },
                    onClick = { expanded = false; select(i) })
            }
        }
    }
}

@Composable
private fun DockActionButton(modifier: Modifier, icon: ImageVector, label: String, tag: String,
                             gold: Boolean, onClick: () -> Unit) {
    val tint = if (gold) ObsidianDeep else AstralCyanSoft
    Row(modifier.heightIn(min = 48.dp).testTag(tag)
        .consoleKey(material = if (gold) Finish.GOLD else Finish.INSET, onClick = onClick)
        .padding(horizontal = 4.dp), horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, Modifier.size(19.dp), tint)
        Spacer(Modifier.width(5.dp))
        Text(label, style = MaterialTheme.typography.labelLarge, color = tint)
    }
}

@Composable
private fun PlanetSelector(selected: CelestialBodyId, select: (CelestialBodyId) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    val body = SolarCatalog.byId.getValue(selected)
    Box {
        Box(Modifier.size(48.dp).testTag("body_menu")
            .semantics { contentDescription = "اختيار جرم، ${body.nameAr}" }
            .consoleKey(material = Finish.INSET, accent = body.accentColor, onClick = { expanded = true }),
            contentAlignment = Alignment.Center) {
            BodyGlyph(body, Modifier.size(36.dp))
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            SolarCatalog.planets.forEach { spec ->
                DropdownMenuItem(modifier = Modifier.testTag("body_${spec.id.name.lowercase()}"),
                    text = { Text(spec.nameAr, color = if (selected == spec.id) ChampagneGold else StarlightInk) },
                    leadingIcon = { BodyGlyph(spec, Modifier.size(32.dp)) },
                    onClick = { expanded = false; select(spec.id) })
            }
        }
    }
}
