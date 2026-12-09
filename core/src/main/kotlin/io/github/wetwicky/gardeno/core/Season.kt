package io.github.wetwicky.gardeno.core

import java.time.LocalDate
import java.time.ZoneId

/** The season rolls over on 1 January in this zone (ADR 0007). */
val SEASON_ZONE: ZoneId = ZoneId.of("America/Toronto")

fun interface Clock {
    fun today(): LocalDate
}

class SystemClock(private val clock: java.time.Clock = java.time.Clock.systemUTC()) : Clock {
    override fun today(): LocalDate = LocalDate.now(clock.withZone(SEASON_ZONE))
}

fun currentSeason(clock: Clock): Int = clock.today().year
