package io.github.wetwicky.gardeno.acceptance

import io.cucumber.java.en.Given
import io.cucumber.java.en.Then
import io.cucumber.java.en.When
import io.github.wetwicky.gardeno.core.GardenService
import io.github.wetwicky.gardeno.core.IcsExport
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import io.kotest.matchers.string.shouldNotContain
import net.fortuna.ical4j.data.CalendarBuilder
import net.fortuna.ical4j.model.Component
import net.fortuna.ical4j.model.Property
import net.fortuna.ical4j.model.component.VEvent
import net.fortuna.ical4j.model.property.RRule
import net.fortuna.ical4j.model.property.Summary
import java.io.StringReader
import java.time.LocalDate
import java.time.MonthDay

class ExportSteps {
    private val garden = GardenService()
    private var exported: String? = null

    @Given("the export garden has Tomates and Ail with last frost 29 April and first frost 14 October")
    fun storyGarden() {
        listOf("Tomates", "Ail").forEach { name -> garden.select(AcceptanceTestLabels.idOf(name)) }
        garden.setManualFrost(MonthDay.of(4, 29), MonthDay.of(10, 14))
    }

    @Given("the export garden has no selected crops")
    fun emptyGarden() {
        garden.setManualFrost(MonthDay.of(4, 29), MonthDay.of(10, 14))
    }

    @When("the gardener exports the {int} season")
    fun export(year: Int) {
        exported = IcsExport.generate(garden.seasonCalendar(year), garden.gardenId, AcceptanceTestLabels.icsTextProvider)
    }

    @Then("the calendar file contains tomato dates 22 April and 3 June and garlic from 14 October to 4 November")
    fun containsStoryDates() {
        val text = requireNotNull(exported)
        text shouldContain "DTSTART;VALUE=DATE:20260422\r\n"
        text shouldContain "DTSTART;VALUE=DATE:20260603\r\n"
        text shouldContain "DTSTART;VALUE=DATE:20261014\r\nDTEND;VALUE=DATE:20261105\r\n"
    }

    @Then("the calendar file has no Pois or yearly recurrence")
    fun excludesOtherCropsAndRecurrence() {
        val text = requireNotNull(exported)
        text shouldNotContain "Pois"
        text shouldNotContain "RRULE"
        text.split("BEGIN:VEVENT").size - 1 shouldBe 3
    }

    @Then("exporting the {int} season uses the same event identifiers")
    fun stableIdentifiers(year: Int) {
        fun ids(text: String) = text.lineSequence().filter { it.startsWith("UID:") }.toList()
        ids(requireNotNull(exported)) shouldBe ids(requireNotNull(IcsExport.generate(garden.seasonCalendar(year), garden.gardenId, AcceptanceTestLabels.icsTextProvider)))
    }

    @Then("no calendar file is produced")
    fun noFile() {
        exported.shouldBeNull()
    }

    @Then("an iCalendar reader imports the tomato dates and garlic planting window")
    fun importsWithCalendarReader() {
        val calendar = CalendarBuilder().build(StringReader(requireNotNull(exported)))
        val events = calendar.getComponents<VEvent>(Component.VEVENT)

        events.size shouldBe 3
        events.none { it.getProperty<RRule<*>>(Property.RRULE).isPresent } shouldBe true
        events.none { it.getProperty<Summary>(Property.SUMMARY).orElseThrow().value.startsWith("Pois") } shouldBe true

        val tomatoWindows = events
            .filter { it.getProperty<Summary>(Property.SUMMARY).orElseThrow().value.startsWith("Tomates") }
            .map { event ->
                requireNotNull(event.getDateTimeStart<LocalDate>()).date.toString() to
                    requireNotNull(event.getDateTimeEnd<LocalDate>()).date.toString()
            }
            .toSet()
        tomatoWindows shouldBe setOf("2026-04-22" to "2026-04-23", "2026-06-03" to "2026-06-04")

        val garlic = events.single { it.getProperty<Summary>(Property.SUMMARY).orElseThrow().value.startsWith("Ail") }
        requireNotNull(garlic.getDateTimeStart<LocalDate>()).date.toString() shouldBe "2026-10-14"
        requireNotNull(garlic.getDateTimeEnd<LocalDate>()).date.toString() shouldBe "2026-11-05"
    }
}
