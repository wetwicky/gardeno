package io.github.wetwicky.gardeno.core

import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test
import java.time.MonthDay

/** ADR 0010, confirmed by the product owner on 2026-12-09: the destination shown on a cold start. */
class StartDestinationTest {
    private val tomatoes = CropId("tomatoes")
    private val lf = FrostDate.Manual(MonthDay.of(4, 29))
    private val ff = FrostDate.Manual(MonthDay.of(10, 14))

    @Test
    fun `no crop selected starts on the Catalogue`() {
        StartDestination.of(GardenState()) shouldBe Destination.CATALOGUE
        StartDestination.of(GardenState(lastFrost = lf, firstFrost = ff)) shouldBe Destination.CATALOGUE
    }

    @Test
    fun `crops but a missing frost date start on Dates de gel`() {
        StartDestination.of(GardenState(setOf(tomatoes))) shouldBe Destination.FROST_DATES
        StartDestination.of(GardenState(setOf(tomatoes), lastFrost = lf)) shouldBe Destination.FROST_DATES
        StartDestination.of(GardenState(setOf(tomatoes), firstFrost = ff)) shouldBe Destination.FROST_DATES
    }

    @Test
    fun `crops and both frost dates start on the Calendrier`() {
        StartDestination.of(GardenState(setOf(tomatoes), lf, ff)) shouldBe Destination.CALENDAR
    }
}
