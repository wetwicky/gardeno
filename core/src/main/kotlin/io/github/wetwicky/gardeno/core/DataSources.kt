package io.github.wetwicky.gardeno.core

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import java.time.LocalDate

/** The upstream sources whose credits the app shows (US-APP-27). The names are the ids in the files' provenance block. */
@Serializable
enum class DataSource(val publishesUpdateDate: Boolean) {
    @SerialName("eccc-normals")
    ECCC_NORMALS(false),

    @SerialName("aafc-frost-grid")
    AAFC_FROST_GRID(false),

    @SerialName("ctq-toponymes")
    CTQ_TOPONYMES(true),

    @SerialName("mamh-municipalites")
    MAMH_MUNICIPALITES(true),
}

/** When a bundled file's [source] was consulted, and updated where the source publishes that date (CC BY credits need it). */
data class SourceDates(val source: DataSource, val consulted: LocalDate, val updated: LocalDate?) {
    init {
        require((updated != null) == source.publishesUpdateDate) { "$source: update date is ${updated ?: "missing"}" }
    }
}

/** The provenance block that tools/frost-data writes into each bundled file (ADR 0002). Unlisted keys are ignored. */
@Serializable
internal class ProvenanceJson(private val sources: List<SourceJson>) {
    fun toSourceDates() = sources.map { SourceDates(it.id, LocalDate.parse(it.consulted), it.updated?.let(LocalDate::parse)) }
}

@Serializable
internal class SourceJson(val id: DataSource, val consulted: String, val updated: String? = null)
