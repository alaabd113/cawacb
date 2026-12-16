package com.example.engine

import com.example.domain.AstrophysicsEngine
import com.example.domain.Vec3
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

/** Camera space is relative to the solar trajectory, independent of world up. */
internal object HelixCamera {
    private val axis = AstrophysicsEngine.HELIX_DIR
    private val across = cross(axis, Vec3(0f, 0f, 1f)).normalized()
    private val around = cross(axis, across)
    private val span = (HelicalTrailCache.DAYS * AstrophysicsEngine.HELIX_UNITS_PER_YEAR / 365.25).toFloat()

    // Artistic axial compression applies only to history. The live tip never moves.
    private fun pitch(trueScale: Boolean) = if (trueScale) 1f else 0.48f

    fun packHistory(points: FloatArray, count: Int, trueScale: Boolean) {
        if (trueScale) return
        val delta = axis * (span * (1f - pitch(false)))
        for (i in 0 until count * 4 step 4) {
            val age = 1f - points[i + 3]
            points[i] += delta.x * age
            points[i + 1] += delta.y * age
            points[i + 2] += delta.z * age
        }
    }

    fun distance(aspect: Float, trueScale: Boolean): Float {
        val framing = max(445f, max(390f / aspect, 690f / max(1f, aspect)))
        return if (trueScale) max(framing, 1380f / max(1f, aspect)) else framing
    }

    fun focus(sun: Vec3, selected: Vec3, range: Float, flight: Float, trueScale: Boolean): Vec3 {
        val mid = sun - axis * (span * pitch(trueScale) * (0.39f - 0.10f * flight))
        val t = ((range - 80f) / 160f).coerceIn(0f, 1f)
        return selected + (mid - selected) * (t * t * (3f - 2f * t))
    }

    data class Pose(val offset: Vec3, val up: Vec3)

    fun pose(theta: Float, phi: Float, distance: Float, aspect: Float): Pose {
        val radial = across * cos(theta) + around * sin(theta)
        val back = radial * sin(phi) + axis * cos(phi)
        val right = cross(axis, back).normalized()
        val vertical = cross(back, right).normalized()
        val tilt = 0.22f + 1.04f * ((aspect - 0.82f) / 0.54f).coerceIn(0f, 1f)
        return Pose(back * distance, vertical * cos(tilt) - right * sin(tilt))
    }

    private fun cross(a: Vec3, b: Vec3) = Vec3(
        a.y * b.z - a.z * b.y, a.z * b.x - a.x * b.z, a.x * b.y - a.y * b.x
    )
}
