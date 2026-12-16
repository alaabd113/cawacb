package com.example

import com.example.domain.AstrophysicsEngine
import com.example.domain.CelestialBodyId
import com.example.domain.Vec3
import com.example.engine.HelicalTrailCache
import com.example.engine.HelixCamera
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class HelixTest {
    private val ref = 1_774_000_000_000.0

    @Test
    fun rewindAndSeekRetainPastSamplesAndExactTip() {
        val cache = HelicalTrailCache()
        val points = FloatArray(4 * 642)
        val id = CelestialBodyId.SUN
        for (day in listOf(0.0, 0.3, 3.2, 3.1, 0.3, -1.0, -990.0, 2.0)) {
            val t = ref + day * 86_400_000.0
            val live = AstrophysicsEngine.helicalSunOffsetDouble(t, ref, true)
            val count = cache.fillTrailPoints(id, t, ref, false, 640, live, points)
            for (i in 1 until count) assertTrue(points[4*i+3] > points[4*i-1])
            val original = points.copyOf()
            HelixCamera.packHistory(points, count, true)
            assertArrayEquals(original, points, 0f)
            fun at(i: Int) = Vec3(points[i*4], points[i*4+1], points[i*4+2])
            val span = (live - at(0)).length()
            assertEquals(920f * 438f / 365.25f, span, 0.001f)
            HelixCamera.packHistory(points, count, false)
            assertEquals(live, at(count - 1))
            assertEquals(span * 0.48f, (live - at(0)).length(), 0.001f)
        }
    }

    @Test
    fun bothShotsKeepTheSunInFrameAcrossOrientations() {
        val sun = Vec3(0f, 0f, 0f)
        fun dot(a: Vec3, b: Vec3) = a.x*b.x + a.y*b.y + a.z*b.z
        for (aspect in listOf(0.45f, 1f, 1.78f, 2.22f)) for (real in listOf(true, false)) {
            val range = HelixCamera.distance(aspect, real)
            for (step in 0..20) {
                val t = step / 20f
                val center = HelixCamera.focus(sun, sun, range, t, real)
                val pose = HelixCamera.pose(0.44f, 0.93f + 1.84f*t, range * (1f - 0.27f*t), aspect)
                val back = pose.offset.normalized()
                assertEquals(0f, dot(back, pose.up), 0.0001f)
                val halfHeight = (pose.offset.length() + dot(center, back)) * 0.48773f
                val y = abs(dot(center, pose.up))
                val x2 = dot(center, center) - dot(center, back) * dot(center, back) - y*y
                assertTrue(y < halfHeight)
                assertTrue(x2 < halfHeight * halfHeight * aspect * aspect)
            }
        }
    }
}
