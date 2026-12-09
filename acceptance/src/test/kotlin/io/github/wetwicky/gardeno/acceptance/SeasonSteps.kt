package io.github.wetwicky.gardeno.acceptance

import io.cucumber.java.en.Given
import io.cucumber.java.en.Then
import io.cucumber.java.en.When
import io.github.wetwicky.gardeno.core.Clock
import io.github.wetwicky.gardeno.core.currentSeason
import io.kotest.matchers.shouldBe
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

class SeasonSteps {
    private lateinit var clock: Clock
    private var season = 0

    @Given("^today is (\\d{1,2} \\w+ \\d{4}) in America/Toronto$")
    fun todayIs(date: String) {
        val today = LocalDate.parse(date, DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.ENGLISH))
        clock = Clock { today }
    }

    @When("the app picks the current season")
    fun pickSeason() {
        season = currentSeason(clock)
    }

    @Then("the season is {int}")
    fun theSeasonIs(expected: Int) {
        season shouldBe expected
    }
}
