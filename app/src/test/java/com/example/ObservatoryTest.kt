package com.example

import com.example.domain.*
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class ObservatoryTest {
    private val damascus = CityCatalog.cities.first { it.id == "damascus" }
    private val night = 1_774_000_000_000L

    @Test fun plannerUsesLocalDaysAndPhysicalCoordinates() = runBlocking {
        val window = NightPlanner.window(damascus, night, 0)
        assertEquals("15:00", AstrophysicsEngine.formatLocalTime(window.first, damascus.tzId))
        assertEquals("09:00", AstrophysicsEngine.formatLocalTime(window.last, damascus.tzId))
        assertEquals(window, NightPlanner.window(damascus, window.last - 60_000, 0))
        val tracks = NightPlanner.compute(damascus, window)
        assertEquals(6, tracks.size)
        assertNotNull(tracks.first().best)
        for (track in tracks) {
            assertEquals(109, track.points.size)
            assertNull(track.bestAfter(window.last + 1))
            val point = track.best?.let { track.points[it] }
            if (point != null) {
                assertTrue(point.altitude >= 10 && point.sunAltitude <= -6)
                assertTrue(track.points.none { it.suitable && it.altitude > point.altitude })
                assertEquals(AstrophysicsEngine.bodyHorizontalAtCity(track.body, damascus, point.epoch), point.position)
                val saved = Observation(damascus, track.body, point.epoch)
                assertEquals(saved, Observation.parse(saved.key))
            }
        }
        assertNull(Observation.parse("damascus|SUN|0"))
        assertNull(Observation.parse("missing|MARS|NaN"))
    }

    @Test fun dstAndWeatherDoNotLeakIntoOtherDates() {
        val london = CityCatalog.cities.first { it.id == "london" }
        val spring = NightPlanner.window(london, 1_743_264_000_000L, 0) // 2025-03-29 16:00 UTC
        assertEquals(17L, (spring.last - spring.first) / 3_600_000L)
        val current = WeatherInfo(isLive = true, measuredAt = night)
        assertTrue(current.appliesAt(night, night))
        assertFalse(current.appliesAt(night + 86_400_000, night))
        assertFalse(current.appliesAt(night, night + 86_400_000))
        assertFalse(WeatherInfo().appliesAt(night, night))
    }

    @Test fun tourPausesSeeksStopsAndReplays() {
        val film = Voyage(500)
        val still = film.pause(13_500)
        assertEquals(Chapter.RINGS, Voyage.chapter(still.position(100_000)))
        assertEquals(13_000L, still.position(100_000))
        val moved = still.seek(3, 101_000)
        assertFalse(moved.playing)
        assertEquals(Chapter.SPIRAL, Voyage.chapter(moved.position(150_000)))
        val end = moved.toggle(150_000)
        assertEquals(Voyage.duration, end.position(180_000))
        assertEquals(1f, Voyage.phase(Voyage.duration), 0.00001f)
        assertEquals(0, end.toggle(180_000).position(180_000).toInt())
    }
}
