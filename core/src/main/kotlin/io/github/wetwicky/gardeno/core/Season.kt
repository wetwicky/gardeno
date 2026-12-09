package io.github.wetwicky.gardeno.core

import java.time.LocalDate

fun interface Clock {
    fun today(): LocalDate
}

class SystemClock(private val clock: java.time.Clock) : Clock {
    override fun today(): LocalDate = TODO()
}

fun currentSeason(clock: Clock): Int = TODO()
