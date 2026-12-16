package com.example.ui.components

import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Shader
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.ui.theme.*
import kotlin.random.Random

internal enum class Finish { GLASS, STEEL, INSET, GOLD }

// One seamless 128 x 128 luminance tile shared by the entire console. It is
// generated once, never per frame or per key, and needs no offscreen blur pass.
private val satin by lazy {
    val rng = Random(920)
    val lines = IntArray(128) { rng.nextInt(-36, 37) }
    val pixels = IntArray(128 * 128) { n ->
        val v = (128 + lines[n / 128] + rng.nextInt(-70, 71)).coerceIn(0, 255)
        android.graphics.Color.rgb(v, v, v)
    }
    Bitmap.createBitmap(pixels, 128, 128, Bitmap.Config.ARGB_8888)
}

internal fun Modifier.finish(
    shape: Shape,
    material: Finish,
    accent: Color = StarlightInk,
    opaque: Boolean = false
): Modifier {
    val gold = material == Finish.GOLD
    val glass = material == Finish.GLASS
    val inset = material == Finish.INSET
    val rim = Brush.linearGradient(
        0f to if (gold) Color(0xFFFFF5CE) else Color(0x75E1EFFF),
        0.35f to if (inset) accent.copy(alpha = 0.72f) else if (gold) Color(0xFFE6B369) else Color(0x234D678D),
        0.74f to if (gold) Color(0xFF9E6C36) else Color(0x28385472),
        1f to if (gold) Color(0xFFFFDA93) else accent.copy(alpha = if (inset) 0.9f else 0.42f)
    )
    return clip(shape).border(if (inset) 1.dp else 0.8.dp, rim, shape).drawWithCache {
        val w = size.width
        val h = size.height
        val base = when (material) {
            Finish.GOLD -> Brush.linearGradient(
                0f to Color(0xFFC08949), 0.22f to Color(0xFFF4CF8E),
                0.43f to Color(0xFFFFEBC2), 0.74f to Color(0xFFE4B875), 1f to Color(0xFFFFE1A4),
                start = Offset.Zero, end = Offset(w, h * 0.42f)
            )
            Finish.GLASS -> Brush.linearGradient(
                listOf(Color(0xFF1A293D), Color(0xFF0B1320), Color(0xFF0C1523)), Offset.Zero, Offset(w * 0.74f, h))
            Finish.STEEL -> Brush.verticalGradient(
                0f to Color(0xFF344458), 0.13f to Color(0xFF253449),
                0.58f to Color(0xFF182438), 1f to Color(0xFF111B2B))
            Finish.INSET -> Brush.verticalGradient(listOf(
                Color(0xFF070F1B), lerp(Color(0xFF0C1523), accent, 0.13f),
                lerp(Color(0xFF0B1322), accent, 0.24f)))
        }
        val grain = if (glass || inset) null else ShaderBrush(
            BitmapShader(satin, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT))
        val bevel = Brush.verticalGradient(
            0f to when { gold -> Color(0xABFFFFFF); inset -> Color(0x88000000); else -> Color(0x29FFFFFF) },
            0.08f to Color.Transparent, 0.85f to Color.Transparent,
            1f to if (inset) accent.copy(alpha = 0.16f) else Color(0x40000000)
        )
        onDrawBehind {
            drawRect(base, alpha = if (glass && !opaque) 0.89f else 1f)
            if (grain != null) drawRect(grain, alpha = if (gold) 0.12f else 0.052f)
            drawRect(bevel)
        }
    }
}

/** Shared pressed, disabled and selected visuals. Keep the ripple and semantics on the touch target. */
@Composable
internal fun Modifier.consoleKey(
    shape: Shape = RoundedCornerShape(14.dp),
    material: Finish = Finish.STEEL,
    accent: Color = AstralCyanSoft,
    active: Boolean? = null,
    enabled: Boolean = true,
    onClick: () -> Unit
): Modifier {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val depth = animateFloatAsState(if (pressed) 1f else 0f,
        tween(if (pressed) 55 else 155), label = "key depth")
    return graphicsLayer {
        scaleX = 1f - 0.045f * depth.value
        scaleY = 1f - 0.065f * depth.value
        translationY = 1.2.dp.toPx() * depth.value
        alpha = if (enabled) 1f else 0.43f
    }.finish(shape, material, accent)
        .then(if (active == null) Modifier else Modifier.semantics { selected = active })
        .clickable(interactionSource = source, indication = LocalIndication.current,
            enabled = enabled, role = Role.Button, onClick = onClick)
}

@Composable
internal fun ConsoleIcon(
    icon: ImageVector, description: String, tag: String, onClick: () -> Unit,
    active: Boolean? = null, gold: Boolean = false, enabled: Boolean = true,
    modifier: Modifier = Modifier, round: Boolean = false
) {
    val material = when { gold -> Finish.GOLD; active == true -> Finish.INSET; else -> Finish.STEEL }
    Box(modifier.size(48.dp).testTag(tag).consoleKey(
        if (round) CircleShape else RoundedCornerShape(15.dp), material,
        active = active, enabled = enabled, onClick = onClick), contentAlignment = Alignment.Center) {
        Icon(icon, description, Modifier.size(21.dp),
            tint = when { gold -> ObsidianDeep; active == true -> AstralCyanSoft; else -> StarlightInk })
    }
}
