package com.example.data

import kotlin.math.PI
import kotlin.math.acos
import kotlin.math.atan2
import kotlin.math.roundToInt

/** One overlapping quarter-width crop of an equirectangular source. */
data class DetailTile(val key: PlanetTexKey, val column: Int, val row: Int) {
    val left get() = column / 16f
    val top get() = row / 8f

    companion object {
        /** Same handedness and north pole as GlGeometry.createSphere. */
        fun facing(key: PlanetTexKey, x: Float, y: Float, z: Float): DetailTile {
            val u = atan2(-z.toDouble(), x.toDouble()) / (2.0 * PI)
            val v = acos(y.coerceIn(-1f, 1f).toDouble()) / PI
            val col = ((u * 16).roundToInt() + 14) % 16
            return DetailTile(key, col, ((v * 8).roundToInt() - 2).coerceIn(0, 4))
        }
    }
}
