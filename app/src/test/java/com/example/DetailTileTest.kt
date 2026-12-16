package com.example

import com.example.data.DetailTile
import com.example.data.PlanetTexKey
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

class DetailTileTest {
    @Test
    fun `detail source matches the base projection`() {
        assertEquals("https://www.solarsystemscope.com/textures/download/8k_earth_daymap.jpg",
            PlanetTexKey.EARTH_DAY.detailUrl)
        assertNull(PlanetTexKey.EARTH_WATER.detailUrl)
        assertNull(PlanetTexKey.NEPTUNE_MAP.detailUrl)
    }

    @Test
    fun `tile wraps at longitude zero and respects the north and south image edges`() {
        val key = PlanetTexKey.MARS_MAP
        assertEquals(DetailTile(key, 14, 2), DetailTile.facing(key, 1f, 0f, 0f))
        for (i in 0..72) for (j in 0..36) {
            val u = i / 72.0
            val v = j / 36.0
            val theta = u * 2 * PI
            val phi = v * PI
            val tile = DetailTile.facing(key, (cos(theta)*sin(phi)).toFloat(),
                cos(phi).toFloat(), (-sin(theta)*sin(phi)).toFloat())
            assertTrue(tile.column in 0..15 && tile.row in 0..4)
            assertTrue(v - tile.top in 0.0..0.5)
            if (j in 1..35) {
                val wrapped = (u - tile.left + 1.0) % 1.0
                assertTrue(wrapped in 0.09..0.16)
            }
        }
    }
}
