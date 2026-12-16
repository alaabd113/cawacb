package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.selection.toggleable
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.draw.alpha
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.AccretionGlow
import com.example.ui.theme.AstralCyan
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.HairlineLight
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NebulaSlate
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.StarlightInk

enum class PillTone { NEUTRAL, GOLD, CYAN, AMBER }

@Composable
fun LuxuryGlassPanel(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(20.dp),
    borderColor: Color = HairlineLight,
    sheetTone: Boolean = false,
    contentPadding: PaddingValues = PaddingValues(12.dp),
    content: @Composable () -> Unit
) {
    Box(modifier.finish(shape, Finish.GLASS, borderColor, opaque = sheetTone)
        .padding(contentPadding)) { content() }
}

@Composable
fun LuxuryPillButton(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tone: PillTone = PillTone.GOLD,
    minHeight: Dp = 42.dp,
    tag: String? = null
) {
    val accent = when (tone) {
        PillTone.GOLD -> ChampagneGold
        PillTone.CYAN -> AstralCyan
        PillTone.AMBER -> AccretionGlow
        PillTone.NEUTRAL -> StarlightInk
    }
    val gold = selected && tone == PillTone.GOLD
    val material = when { gold -> Finish.GOLD; selected -> Finish.INSET; else -> Finish.STEEL }
    Box(modifier.then(if (tag == null) Modifier else Modifier.testTag(tag))
        .heightIn(min = maxOf(minHeight, 48.dp))
        .consoleKey(RoundedCornerShape(14.dp), material, accent, selected, onClick = onClick)
        .padding(horizontal = if (minHeight < 36.dp) 4.dp else 12.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center) {
        Text(text, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis,
            color = when { gold -> ObsidianVoid; selected -> accent; else -> StarlightInk })
    }
}

@Composable
fun LuxurySectionHeader(title: String, modifier: Modifier = Modifier) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelSmall.copy(
            fontFamily = MaterialTheme.typography.labelMedium.fontFamily,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.sp, fontSize = 12.sp
        ),
        color = AstralCyan,
        modifier = modifier.padding(top = 12.dp, bottom = 6.dp)
    )
}

@Composable
fun LuxurySliderRow(
    title: String,
    subtitle: String? = null,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    valueLabel: String,
    onValueChange: (Float) -> Unit,
    accentColor: Color = ChampagneGold,
    tag: String? = null
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = StarlightInk
                )
                if (subtitle != null) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = NebulaSlate
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = accentColor.copy(alpha = 0.14f),
                border = BorderStroke(0.6.dp, accentColor.copy(alpha = 0.38f))
            ) {
                Text(
                    text = valueLabel,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = accentColor,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
        }
        // The system slider retains drag, keyboard and accessibility behaviour.
        val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
        val progress = ((value - valueRange.start) / (valueRange.endInclusive - valueRange.start)).coerceIn(0f, 1f)
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            Canvas(Modifier.fillMaxWidth().height(48.dp)) {
                val margin = 10.dp.toPx()
                val length = (size.width - 2 * margin).coerceAtLeast(0f)
                val start = if (rtl) size.width - margin else margin
                val end = size.width - start
                val x = start + progress * (end - start)
                val y = center.y
                for (i in 0..30) {
                    val px = margin + length * i / 30f
                    drawLine(NebulaSlate.copy(alpha = 0.55f), Offset(px, y - 6.dp.toPx()),
                        Offset(px, y - (if (i % 5 == 0) 12.dp else 8.dp).toPx()), 0.8.dp.toPx())
                }
                drawLine(ObsidianVoid, Offset(start, y), Offset(end, y), 6.dp.toPx(), StrokeCap.Round)
                drawLine(accentColor, Offset(start, y), Offset(x, y), 3.dp.toPx(), StrokeCap.Round)
                val at = Offset(x, y)
                val r = 9.dp.toPx()
                drawCircle(Brush.linearGradient(listOf(Color.White, accentColor, ObsidianVoid),
                    at - Offset(r, r), at + Offset(r, r)), r, at)
                drawCircle(ObsidianVoid, r * 0.58f, at)
                drawCircle(accentColor, r * 0.30f, at)
            }
            Slider(value, onValueChange, valueRange = valueRange,
                modifier = Modifier.fillMaxWidth().height(48.dp)
                    .then(if (tag == null) Modifier else Modifier.testTag(tag)),
                colors = SliderDefaults.colors(thumbColor = Color.Transparent, activeTrackColor = Color.Transparent,
                    inactiveTrackColor = Color.Transparent, inactiveTickColor = Color.Transparent,
                    activeTickColor = Color.Transparent))
        }
    }
}

@Composable
fun LuxuryToggleRow(
    title: String,
    subtitle: String? = null,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    accentColor: Color = AstralCyan,
    tag: String? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .then(if (tag != null) Modifier.testTag(tag) else Modifier)
            .toggleable(checked, role = Role.Switch, onValueChange = onCheckedChange)
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                color = StarlightInk
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = NebulaSlate
                )
            }
        }
        Spacer(Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = null,
            colors = SwitchDefaults.colors(
                checkedThumbColor = ObsidianVoid,
                checkedTrackColor = accentColor.copy(alpha = 0.85f),
                uncheckedThumbColor = NebulaSlate,
                uncheckedTrackColor = Color(0x22FFFFFF),
                uncheckedBorderColor = HairlineLight
            )
        )
    }
}
