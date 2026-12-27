package io.github.wetwicky.gardeno.acceptance

import io.github.wetwicky.gardeno.core.CalendarLines
import io.github.wetwicky.gardeno.core.Crop
import io.github.wetwicky.gardeno.core.CropId
import io.github.wetwicky.gardeno.core.FrostProvenance
import io.github.wetwicky.gardeno.core.IcsTextProvider
import io.github.wetwicky.gardeno.core.PlantingEvent
import io.github.wetwicky.gardeno.core.PlantingMethod
import io.github.wetwicky.gardeno.core.ProvenanceText
import io.github.wetwicky.gardeno.core.Step
import java.time.MonthDay
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Test-only French lookup and formatting tables bridging domain CropIds and existing Gherkin feature files. */
internal object AcceptanceTestLabels {
    private val idToName: Map<CropId, String> = mapOf(
        CropId("garlic") to "Ail",
        CropId("eggplants") to "Aubergines",
        CropId("beets") to "Betteraves",
        CropId("broccoli") to "Brocoli",
        CropId("carrots") to "Carottes",
        CropId("ground-cherries") to "Cerises de terre",
        CropId("cauliflower") to "Chou-fleur",
        CropId("cabbage") to "Choux",
        CropId("brussels-sprouts") to "Choux de Bruxelles",
        CropId("pumpkins") to "Citrouilles",
        CropId("cucumbers") to "Concombres",
        CropId("winter-squash") to "Courges",
        CropId("zucchini") to "Courgettes",
        CropId("spinach") to "Épinards",
        CropId("fava-beans") to "Fèves",
        CropId("strawberries") to "Fraises",
        CropId("raspberries") to "Framboises",
        CropId("green-beans") to "Haricots verts",
        CropId("lettuce") to "Laitue",
        CropId("corn") to "Maïs",
        CropId("turnips") to "Navets",
        CropId("onions") to "Oignons",
        CropId("leeks") to "Poireaux",
        CropId("peas") to "Pois",
        CropId("peppers") to "Poivrons",
        CropId("potatoes") to "Pommes de terre",
        CropId("radish") to "Radis",
        CropId("rhubarb") to "Rhubarbe",
        CropId("tomatoes") to "Tomates",
        CropId("cherry-tomatoes") to "Tomates cerises",
        CropId("crop-without-dates") to "Culture sans dates",
    )

    private val nameToId: Map<String, CropId> = idToName.entries.associate { (id, name) -> name to id }

    private val methodLabels: Map<PlantingMethod, String> = mapOf(
        PlantingMethod.INDOOR_START_TRANSPLANT to "Semis à l'intérieur, puis repiquage",
        PlantingMethod.INDOOR_START_TRANSPLANT_AFTER_FROST to "Semis à l'intérieur, puis repiquage après le gel",
        PlantingMethod.DIRECT_SOW to "Semis direct",
        PlantingMethod.DIRECT_SOW_AFTER_FROST to "Semis direct après le gel",
        PlantingMethod.PERENNIAL_PLANTS to "Vivace : plants achetés, plantés une fois",
        PlantingMethod.PERENNIAL_CANES to "Vivace : cannes, plantées une fois",
        PlantingMethod.PERENNIAL_CROWNS to "Vivace : couronnes ou divisions, plantées une fois",
        PlantingMethod.FALL_CLOVES to "Plantation d'automne des caïeux",
        PlantingMethod.SEED_TUBERS to "Plantation de tubercules (pommes de terre de semence)",
    )

    private val stepLabels: Map<Step, String> = mapOf(
        Step.SOW to "Semis",
        Step.INDOOR_START to "Semis à l'intérieur",
        Step.TRANSPLANT to "Repiquage",
        Step.PLANT to "Plantation",
    )

    private val frenchMonth = DateTimeFormatter.ofPattern("MMMM", Locale.CANADA_FRENCH)

    fun idOf(frenchName: String): CropId = nameToId.getValue(frenchName)
    fun nameOf(id: CropId): String = idToName.getValue(id)
    fun methodLabel(method: PlantingMethod): String = methodLabels.getValue(method)
    fun methodsLabel(crop: Crop): String = crop.methods.joinToString(" ou ") { methodLabel(it) }
    fun stepLabel(step: Step): String = stepLabels.getValue(step)

    fun formatFrenchMonthDay(date: MonthDay): String =
        "${if (date.dayOfMonth == 1) "1er" else date.dayOfMonth} ${frenchMonth.format(date)}"

    fun formatLine(event: PlantingEvent): String {
        val line = CalendarLines.of(event)
        val start = formatFrenchMonthDay(MonthDay.from(line.start))
        val dates = if (line.singleDay) {
            "le $start"
        } else {
            "du $start au ${formatFrenchMonthDay(MonthDay.from(line.endInclusive))}"
        }
        return "${stepLabel(line.step)} : $dates"
    }

    fun describe(crop: Crop, event: PlantingEvent): String =
        "${nameOf(crop.id)} — ${methodLabel(event.method)} — ${formatLine(event)}"

    fun provenanceText(provenance: FrostProvenance): String = when (val p = ProvenanceText.of(provenance)) {
        is ProvenanceText.Median -> "médiane ${p.firstYear}–${p.lastYear}"
        is ProvenanceText.Mean -> "moyenne ${p.firstYear}–${p.lastYear}"
        is ProvenanceText.MeanNormal1991To2020 -> "moyenne, normale ${p.firstYear}–${p.lastYear}"
    }

    val icsTextProvider = object : IcsTextProvider {
        override fun summary(crop: CropId, step: Step): String = "${nameOf(crop)} — ${stepLabel(step)}"
        override fun description(method: PlantingMethod): String = methodLabel(method)
        override val languageTag: String = "fr"
    }
}
