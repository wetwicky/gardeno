package io.github.wetwicky.gardeno.core

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.text.Normalizer

/** A municipality or locality from the CTQ Toponymes officiels, with its MAMH region when known (ADR 0003). */
@Serializable
data class Place(
    val id: String,
    val name: String,
    val type: String,
    val municipality: String,
    val region: String? = null,
    val lat: Double,
    val lon: Double,
) {
    /** « Nom — type, municipalité (région) », which tells homonyms apart. */
    val label: String
        get() = "$name — ${type.lowercase()}, $municipality" + (region?.let { " ($it)" } ?: "")
}

/** Offline search over the bundled places (ADR 0003). Nothing leaves the device. [sources] credits the CTQ and the MAMH (US-APP-27). */
class PlaceDirectory(private val places: List<Place>, val sources: List<SourceDates> = emptyList()) {
    private val index = places.map { it to tokens(it.name) }

    fun search(query: String, limit: Int = 20): List<Place> {
        val wanted = tokens(query)
        if (wanted.isEmpty()) return emptyList()
        return index
            .filter { (_, nameTokens) -> matches(wanted, nameTokens) }
            .sortedWith(
                compareBy<Pair<Place, List<String>>>(
                    { (place, _) -> if (place.type in MUNICIPAL_TYPES) 0 else 1 },
                    { (_, nameTokens) -> if (nameTokens == wanted) 0 else 1 },
                    { (place, _) -> place.label },
                ),
            )
            .take(limit)
            .map { it.first }
    }

    companion object {
        private val json = Json { ignoreUnknownKeys = true }

        fun fromJson(text: String): PlaceDirectory {
            val file = json.decodeFromString<PlacesFile>(text)
            return PlaceDirectory(file.places, file.provenance.toSourceDates())
        }

        /** [Fouine-GAZ §4]: the municipal types, ranked before localities. */
        val MUNICIPAL_TYPES = setOf(
            "Ville", "Municipalité", "Municipalité de canton", "Municipalité de cantons unis", "Municipalité de paroisse",
            "Municipalité de village", "Municipalité de village cri", "Municipalité de village naskapi",
            "Municipalité de village nordique", "Réserve indienne", "Établissement amérindien", "Village cri", "Village naskapi",
        )

        private val SEPARATORS = Regex("""[\s\-'’.]+""")
        private val EXPANSIONS = mapOf("st" to "saint", "ste" to "sainte")

        /** Lowercase, fold accents, split on spaces, hyphens, apostrophes and dots, expand st and ste. */
        fun tokens(text: String): List<String> =
            Normalizer.normalize(text.lowercase(), Normalizer.Form.NFD)
                .replace(Regex("""\p{Mn}+"""), "")
                .split(SEPARATORS)
                .filter { it.isNotEmpty() }
                .map { EXPANSIONS[it] ?: it }

        /** Each query token is a prefix of the name token at the same position, so « ste f » finds Sainte-Foy. */
        private fun matches(wanted: List<String>, nameTokens: List<String>): Boolean =
            (0..nameTokens.size - wanted.size).any { start ->
                wanted.indices.all { i -> nameTokens[start + i].startsWith(wanted[i]) }
            }
    }
}

@Serializable
private class PlacesFile(val provenance: ProvenanceJson, val places: List<Place>)
