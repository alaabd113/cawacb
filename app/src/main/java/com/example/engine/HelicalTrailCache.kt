package com.example.engine

import com.example.domain.AstrophysicsEngine
import com.example.domain.CelestialBodyId
import com.example.domain.Vec3
import kotlin.math.floor

/**
 * Timestamped samples for a window ending at the live planet. Rewinding walks the
 * same history in reverse, without changing the side of the Sun the wake is on.
 * A bucket owns one slot modulo the ring length, so a normal frame needs only
 * the newly exposed buckets, even when scrubbing backward or crossing J2000.
 */
class HelicalTrailCache(private val spanMs: Double = DAYS * 86_400_000.0) {
    companion object {
        const val DAYS = 920
        const val MAX_SEGMENTS = 640
    }

    private class BodyRing(val size: Int) {
        val epochs = DoubleArray(size) { Double.NaN }
        val positions = arrayOfNulls<Vec3>(size)
    }

    private val rings = HashMap<CelestialBodyId, BodyRing>()
    private var cachedTrueScale = false
    private var cachedRef = Double.NaN

    fun invalidate() = rings.clear()

    /** Packed xyz + normalized time, with interpolated tail and exact live head. */
    fun fillTrailPoints(
        id: CelestialBodyId,
        epochMs: Double,
        helicalRefEpochMs: Double,
        trueScale: Boolean,
        segments: Int,
        livePos: Vec3,
        outPoints4: FloatArray
    ): Int {
        if (cachedTrueScale != trueScale || cachedRef != helicalRefEpochMs) {
            invalidate()
            cachedTrueScale = trueScale
            cachedRef = helicalRefEpochMs
        }
        val n = segments.coerceIn(16, MAX_SEGMENTS)
        val ring = rings[id]?.takeIf { it.size == n + 1 }
            ?: BodyRing(n + 1).also { rings[id] = it }
        val step = spanMs / n
        val cursor = (epochMs - helicalRefEpochMs) / step
        val bucket = floor(cursor).toLong()
        val fraction = (cursor - bucket).toFloat()
        var slot = (((bucket - n) % ring.size + ring.size) % ring.size).toInt()
        for (k in 0..n) {
            val time = helicalRefEpochMs + (bucket - n + k) * step
            if (ring.epochs[slot] != time) {
                ring.positions[slot] = AstrophysicsEngine.scenePositionContinuous(
                    id, time, true, helicalRefEpochMs, trueScale
                )
                ring.epochs[slot] = time
            }
            val pos = checkNotNull(ring.positions[slot])
            val i = k * 4
            outPoints4[i] = pos.x
            outPoints4[i + 1] = pos.y
            outPoints4[i + 2] = pos.z
            outPoints4[i + 3] = if (k == 0) 0f else (k - fraction) / n
            if (++slot == ring.size) slot = 0
        }
        for (i in 0..2) outPoints4[i] += (outPoints4[i + 4] - outPoints4[i]) * fraction
        // Overwrite the last sample at a bucket boundary to avoid a degenerate strip end.
        val head = if (fraction == 0f) n else n + 1
        outPoints4[head * 4] = livePos.x
        outPoints4[head * 4 + 1] = livePos.y
        outPoints4[head * 4 + 2] = livePos.z
        outPoints4[head * 4 + 3] = 1f
        return head + 1
    }
}
