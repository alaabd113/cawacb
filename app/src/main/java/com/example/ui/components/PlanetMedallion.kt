package com.example.ui.components

import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import com.example.domain.CelestialBodyId.*
import com.example.domain.PlanetSpec
import kotlin.random.Random

/** Small offline illustrations. Geometry and lighting are cached at the actual icon size. */
@Composable
internal fun BodyGlyph(spec: PlanetSpec, modifier: Modifier) {
    Spacer(modifier.drawWithCache {
        val id = spec.id
        val c = size / 2f
        val origin = Offset(c.width, c.height)
        val ringed = id == SATURN || id == URANUS
        val r = size.minDimension * if (ringed) 0.285f else 0.424f
        fun at(x: Float, y: Float) = origin + Offset(x * r, y * r)
        val disc = Path().apply { addOval(Rect(origin, r)) }
        val base = when (id) {
            SUN -> Color(0xFFFF9B24)
            MERCURY -> Color(0xFFAA9184)
            VENUS -> Color(0xFFE9A85D)
            EARTH -> Color(0xFF1975C9)
            MOON -> Color(0xFFD0D1D4)
            MARS -> Color(0xFFE77447)
            JUPITER -> Color(0xFFE3C19E)
            SATURN -> Color(0xFFE8C88F)
            URANUS -> Color(0xFF82D9DD)
            NEPTUNE -> Color(0xFF4569DC)
        }
        val light = if (id == SUN) Brush.radialGradient(
            listOf(Color(0xC2FFFFAB), Color(0x60FFDD68), Color(0x39F53602)), origin, r
        ) else Brush.radialGradient(
            0f to Color(0x6AFFFFFF), 0.43f to Color.Transparent,
            0.73f to Color(0x66061021), 0.94f to Color(0xF1020813), 1f to Color(0xEB061021),
            center = at(-0.43f, -0.46f), radius = r * 1.63f
        )
        val rng = Random(31 + id.ordinal)
        val craters = id == MERCURY || id == MOON
        val flecks = Path().apply {
            repeat(if (craters) 18 else 54) {
                val p = at(rng.nextFloat() * 2 - 1, rng.nextFloat() * 2 - 1)
                val s = (0.022f + rng.nextFloat() * if (craters) 0.16f else 0.063f) * r
                addOval(Rect(p, s))
            }
        }
        val land = if (id != EARTH) null else Path().apply {
            at(-0.52f,-0.4f).also { moveTo(it.x,it.y) }
            fun edge(x: Float, y: Float) { val p = at(x, y); lineTo(p.x, p.y) }
            edge(-0.06f,-0.45f); edge(0.2f,-0.32f); edge(0.39f,0f); edge(0.53f,-0.02f)
            edge(0.29f,0.31f); edge(0.27f,0.54f); edge(0.03f,0.83f); edge(-0.13f,0.47f)
            edge(-0.12f,0.18f); edge(-0.29f,0.08f); edge(-0.61f,0.12f); edge(-0.77f,-0.12f); close()
            val p = at(-0.5f,-0.51f)
            moveTo(p.x,p.y); edge(-0.26f,-0.77f); edge(-0.33f,-0.94f); edge(0.64f,-1f)
            edge(1f,-0.19f); edge(0.86f,0.11f); edge(0.74f,-0.19f); edge(0.41f,-0.06f)
            edge(0.2f,-0.46f); edge(-0.08f,-0.58f); close()
        }
        fun DrawScope.rings(start: Float) = rotate(if (id == SATURN) -24f else 76f) {
            fun band(width: Float, radius: Float, color: Color) {
                drawArc(color, start, 180f, false, at(-radius,-radius*0.25f),
                    Size(2*r*radius, 0.5f*r*radius), style = Stroke(width*r))
            }
            if (id == SATURN) {
                band(0.13f, 1.33f, Color(0xCFA08468))
                band(0.14f, 1.49f, Color(0xFFFFE8B9))
            }
            band(0.055f, 1.65f, base)
        }
        onDrawBehind {
            if (ringed) rings(180f)
            drawCircle(base, r)
            clipPath(disc) {
                if (land != null) drawPath(land, Color(0xFFD3B87C))
                when (id) {
                    JUPITER, SATURN, VENUS, NEPTUNE, URANUS -> rotate(
                        when (id) { SATURN -> -24f; URANUS -> 76f; VENUS -> -32f; else -> 9f }
                    ) {
                        val alpha = if (id == JUPITER) 0.55f else 0.22f
                        for (i in -5..5) {
                            val dark = i % 2 != 0
                            val color = if (!dark) Color.White else if (id == JUPITER) Color(0xFFA7481D) else Color(0xFF19204A)
                            drawArc(color.copy(alpha = alpha), 40f, 100f, false,
                                at(-1.43f, i * 0.184f - 0.66f), Size(2.86f*r, 0.66f*r),
                                style = Stroke(if (dark) r * 0.13f else r * 0.055f))
                        }
                        if (id == JUPITER || id == NEPTUNE) {
                            drawOval(if (id == JUPITER) Color(0xFFB55226) else Color(0xFF1E388D),
                                at(-0.58f,0.2f), Size(0.5f*r,0.2f*r))
                        }
                    }
                    EARTH -> rotate(-22f) {
                        drawOval(Color(0xA6FFFFFF), at(-1f,-0.46f), Size(1.2f*r,0.12f*r))
                        drawOval(Color(0xABFFFFFF), at(-0.55f,0.35f), Size(1.18f*r,0.09f*r))
                        drawPath(flecks, Color(0x77FFFFFF))
                    }
                    MARS -> {
                        drawOval(Color.White, at(-0.55f,-1.07f), Size(1.1f*r,0.23f*r))
                        drawOval(Color(0x785E2718), at(-0.73f,0.08f), Size(1.15f*r,0.21f*r))
                        drawPath(flecks, Color(0x6065322C))
                    }
                    SUN -> drawPath(flecks, Color(0xABFFDC63))
                    else -> {
                        drawPath(flecks, Color(0x57272635))
                        drawPath(flecks, Color(0x62FFFFFF), style = Stroke(0.026f*r))
                    }
                }
                drawCircle(light, r)
            }
            drawCircle(spec.accentColor.copy(alpha = 0.77f), r, style = Stroke(0.045f*r))
            if (ringed) rings(0f)
        }
    })
}
