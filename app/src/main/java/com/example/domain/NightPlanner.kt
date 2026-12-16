package com.example.domain

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

data class Observation(val city: CityLocation, val body: CelestialBodyId, val epoch: Long) {
    val key get() = "${city.id}|${body.name}|$epoch"
    val localTime: String get() = SimpleDateFormat("dd/MM/yyyy  HH:mm", Locale.US).run {
        timeZone = TimeZone.getTimeZone(city.tzId)
        format(Date(epoch))
    }

    companion object {
        fun parse(value: String): Observation? {
            val parts = value.split('|')
            if (parts.size != 3) return null
            val city = CityCatalog.cities.find { it.id == parts[0] } ?: return null
            val body = NightPlanner.targets.find { it.name == parts[1] } ?: return null
            val epoch = parts[2].toLongOrNull()?.takeIf { it in 0L..4_102_444_800_000L } ?: return null
            return Observation(city, body, epoch)
        }
    }
}

data class NightSample(val epoch: Long, val sunAltitude: Double, val position: HorizontalCoords) {
    val altitude get() = position.altitudeDeg
    val suitable get() = sunAltitude <= -6.0 && altitude >= 10.0
}

data class NightTrack(val body: CelestialBodyId, val points: List<NightSample>) {
    fun bestAfter(epoch: Long) = points.indices.filter { points[it].epoch >= epoch && points[it].suitable }
        .maxByOrNull { points[it].altitude }
    val best = bestAfter(Long.MIN_VALUE)
    val highest = points.indices.maxBy { points[it].altitude }
}

object NightPlanner {
    val targets = listOf(CelestialBodyId.MOON, CelestialBodyId.MERCURY, CelestialBodyId.VENUS,
        CelestialBodyId.MARS, CelestialBodyId.JUPITER, CelestialBodyId.SATURN)

    // Anchor the observing night to the local afternoon, even when opened after midnight.
    // Advance civil days in the target zone so a DST night can have 23 or 25 hours.
    fun window(city: CityLocation, now: Long, day: Int): LongRange {
        val calendar = Calendar.getInstance(TimeZone.getTimeZone(city.tzId))
        calendar.timeInMillis = now
        if (calendar.get(Calendar.HOUR_OF_DAY) < 9) calendar.add(Calendar.DATE, -1)
        calendar.add(Calendar.DATE, day)
        calendar.set(Calendar.HOUR_OF_DAY, 15)
        calendar.set(Calendar.MINUTE, 0)
        calendar.set(Calendar.SECOND, 0)
        calendar.set(Calendar.MILLISECOND, 0)
        val start = calendar.timeInMillis
        calendar.add(Calendar.DATE, 1)
        calendar.set(Calendar.HOUR_OF_DAY, 9)
        return start..calendar.timeInMillis
    }

    suspend fun compute(city: CityLocation, window: LongRange): List<NightTrack> {
        val times = window.step(10L * 60_000).toList()
        val context = currentCoroutineContext()
        val sun = times.map {
            context.ensureActive()
            AstrophysicsEngine.sunHorizontalAtCity(city, it).altitudeDeg
        }
        return targets.map { body ->
            NightTrack(body, times.mapIndexed { i, time ->
                context.ensureActive()
                NightSample(time, sun[i], AstrophysicsEngine.bodyHorizontalAtCity(body, city, time))
            })
        }.sortedByDescending { track -> track.best?.let { track.points[it].altitude } ?: -90.0 }
    }
}
