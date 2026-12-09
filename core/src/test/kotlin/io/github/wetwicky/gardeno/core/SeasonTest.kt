package io.github.wetwicky.gardeno.core

import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test
import java.time.Instant
import java.time.ZoneOffset

class SeasonTest {
    private fun seasonAt(instant: String): Int =
        currentSeason(SystemClock(java.time.Clock.fixed(Instant.parse(instant), ZoneOffset.UTC)))

    @Test
    fun `31 December 2026 in America-Toronto is still the 2026 season`() {
        seasonAt("2027-01-01T04:59:59Z") shouldBe 2026
    }

    @Test
    fun `1 January 2027 in America-Toronto starts the 2027 season`() {
        seasonAt("2027-01-01T05:00:00Z") shouldBe 2027
    }
}
