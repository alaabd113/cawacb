package com.example

import com.example.engine.framingDistance
import org.junit.Assert.assertEquals
import org.junit.Test
import kotlin.math.PI
import kotlin.math.asin
import kotlin.math.tan

class CameraFramingTest {
    @Test
    fun `silhouette fits portrait landscape and square with each lens`() {
        for ((width, height) in listOf(1080 to 2400, 1920 to 1080, 1024 to 1024)) {
            for (fov in listOf(30, 48, 65)) {
                for (radius in listOf(0.42f, 1.38f, 2.5f * 2.327f)) {
                    val distance = framingDistance(radius, width, height, fov)
                    val halfAngle = asin(radius.toDouble() / distance)
                    val pixels = height * tan(halfAngle) / tan(fov * PI / 360.0)
                    assertEquals(0.78 * minOf(width, height), pixels, 0.001)
                }
            }
        }
    }
}
