package io.github.wetwicky.gardeno.core

import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test
import java.time.LocalDate

/** US-APP-27: the bundled files say when their sources were consulted and updated; the credits read those dates. */
class DataSourcesTest {
    @Test
    fun `the frost file records when the ECCC normals were consulted`() {
        Fixtures.stations().sources shouldContainExactly listOf(
            SourceDates(DataSource.ECCC_NORMALS, consulted = LocalDate.of(2026, 1, 15), updated = null),
        )
    }

    @Test
    fun `the place file records the CTQ and the MAMH with their update dates`() {
        Fixtures.places().sources shouldContainExactly listOf(
            SourceDates(DataSource.CTQ_TOPONYMES, consulted = LocalDate.of(2026, 1, 15), updated = LocalDate.of(2025, 10, 1)),
            SourceDates(DataSource.MAMH_MUNICIPALITES, consulted = LocalDate.of(2026, 1, 15), updated = LocalDate.of(2026, 1, 10)),
        )
    }

    @Test
    fun `a data file without a provenance block is refused`() {
        shouldThrow<IllegalArgumentException> { PlaceDirectory.fromJson("""{"source":"x","places":[]}""") }
        shouldThrow<IllegalArgumentException> {
            FrostStationCatalog.fromJson("""{"source":"x","datasetVersion":"v","stations":[]}""")
        }
    }

    @Test
    fun `a source the app does not know is refused`() {
        val json = """{"source":"x","provenance":{"sources":[{"id":"unknown","consulted":"2026-01-15"}]},"places":[]}"""
        shouldThrow<IllegalArgumentException> { PlaceDirectory.fromJson(json) }
    }

    @Test
    fun `a CC BY source needs its update date and the ECCC normals have none`() {
        val day = LocalDate.of(2026, 1, 15)
        shouldThrow<IllegalArgumentException> { SourceDates(DataSource.CTQ_TOPONYMES, day, updated = null) }
        shouldThrow<IllegalArgumentException> { SourceDates(DataSource.ECCC_NORMALS, day, updated = day) }
    }

    @Test
    fun `French dates carry the year`() {
        FrenchDate.format(LocalDate.of(2026, 10, 1)) shouldBe "1er octobre 2026"
        FrenchDate.format(LocalDate.of(2026, 12, 13)) shouldBe "13 décembre 2026"
    }
}
