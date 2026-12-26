package io.github.wetwicky.gardeno.core

import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import org.junit.jupiter.api.Test
import java.time.MonthDay

/** Frost date workflows through GardenService: accept a suggestion, or type dates, which always win. */
class GardenFrostTest {
    private val service = GardenService(frostSource = NearestStationFrostSource(Fixtures.stations()), places = Fixtures.places())

    @Test
    fun `no frost date is set until the gardener accepts or types one`() {
        service.state.lastFrost.shouldBeNull()
        service.state.firstFrost.shouldBeNull()
    }

    @Test
    fun `accepting the location suggestion sets both dates with their provenance`() {
        val suggestion = service.suggestAt(Fixtures.NEAR_DORVAL_LAT, Fixtures.NEAR_DORVAL_LON).shouldNotBeNull()
        service.acceptSuggestion(suggestion)

        service.state.lastFrost shouldBe suggestion.lastFrost
        service.state.firstFrost shouldBe suggestion.firstFrost
        service.state.lastFrost!!.date shouldBe MonthDay.of(4, 29)
    }

    @Test
    fun `confirming a place uses that place's station`() {
        val place = service.searchPlaces("L'Ancienne-Lorette").first()
        service.acceptSuggestion(service.suggestForPlace(place).shouldNotBeNull())

        service.state.lastFrost!!.date shouldBe MonthDay.of(5, 11)
        service.state.firstFrost!!.date shouldBe MonthDay.of(10, 5)
    }

    @Test
    fun `typed dates replace a suggestion and carry no station`() {
        service.acceptSuggestion(service.suggestAt(Fixtures.NEAR_DORVAL_LAT, Fixtures.NEAR_DORVAL_LON)!!)
        service.setManualFrost(MonthDay.of(5, 2), MonthDay.of(10, 1))

        service.state.lastFrost shouldBe FrostDate.Manual(MonthDay.of(5, 2))
        service.state.firstFrost.shouldBeInstanceOf<FrostDate.Manual>().date shouldBe MonthDay.of(10, 1)
    }

    @Test
    fun `frost dates and the crop selection are independent`() {
        val tomatoes = service.catalog().single { it.name == "Tomates" }.id
        service.select(tomatoes)
        service.setManualFrost(MonthDay.of(4, 29), MonthDay.of(10, 14))
        service.deselect(tomatoes)

        service.state.lastFrost shouldBe FrostDate.Manual(MonthDay.of(4, 29))
        service.select(tomatoes)
        service.state.selectedCropIds shouldBe setOf(tomatoes)
    }

    @Test
    fun `without bundled frost data there is no suggestion and no place, but typed dates work`() {
        val bare = GardenService()
        bare.hasFrostData shouldBe false
        bare.suggestAt(45.0, -73.0).shouldBeNull()
        bare.searchPlaces("Québec").size shouldBe 0
        bare.setManualFrost(MonthDay.of(4, 29), MonthDay.of(10, 14))
        bare.state.lastFrost shouldBe FrostDate.Manual(MonthDay.of(4, 29))
        service.hasFrostData shouldBe true
    }
}

class LocationAndFrenchDateTest {
    private val service = GardenService(frostSource = NearestStationFrostSource(Fixtures.stations()))

    @Test
    fun `a one-shot location becomes a suggestion`() {
        var result: FrostSuggestion? = null
        service.suggestFromLocation({ onResult -> onResult(Coordinates(Fixtures.NEAR_DORVAL_LAT, Fixtures.NEAR_DORVAL_LON)) }) { result = it }
        result.shouldNotBeNull().lastFrost.date shouldBe MonthDay.of(4, 29)
    }

    @Test
    fun `no location means no suggestion`() {
        var called = false
        service.suggestFromLocation({ onResult -> onResult(null) }) { called = true; it.shouldBeNull() }
        called shouldBe true
    }

    @Test
    fun `dates read the French way`() {
        FrenchDate.format(MonthDay.of(4, 29)) shouldBe "29 avril"
        FrenchDate.format(MonthDay.of(10, 1)) shouldBe "1er octobre"
        FrenchDate.parse("29/04") shouldBe MonthDay.of(4, 29)
        FrenchDate.parse(" 1/10 ") shouldBe MonthDay.of(10, 1)
        FrenchDate.parse("31/02").shouldBeNull()
        FrenchDate.parse("avril").shouldBeNull()
    }
}
