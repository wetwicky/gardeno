package io.github.wetwicky.gardeno.core

/** Planting methods from the Method column of Fouine §3, with the French label shown in the app. */
enum class PlantingMethod(val label: String) {
    INDOOR_START_TRANSPLANT("Semis à l'intérieur, puis repiquage"),
    INDOOR_START_TRANSPLANT_AFTER_FROST("Semis à l'intérieur, puis repiquage après le gel"),
    DIRECT_SOW("Semis direct"),
    DIRECT_SOW_AFTER_FROST("Semis direct après le gel"),
    PERENNIAL_PLANTS("Vivace : plants achetés, plantés une fois"),
    PERENNIAL_CANES("Vivace : cannes, plantées une fois"),
    PERENNIAL_CROWNS("Vivace : couronnes ou divisions, plantées une fois"),
    FALL_CLOVES("Plantation d'automne des caïeux"),
    SEED_TUBERS("Plantation de tubercules (pommes de terre de semence)"),
}

/**
 * Frozen persisted key (ADR 0004): the lower-case, hyphenated English name of the Fouine §3 row, ASCII, without any
 * parenthesised part. Never derived from the French display name.
 */
@JvmInline
value class CropId(val value: String)

/** What the gardener does in a window, with the word the calendar shows. */
enum class Step(val label: String) {
    SOW("Semis"),
    INDOOR_START("Semis à l'intérieur"),
    TRANSPLANT("Repiquage"),
    PLANT("Plantation"),
}

/** What a window is counted from. [TRANSPLANT] is this crop's own frost-anchored transplant date (ADR 0007). */
enum class Anchor { LAST_FROST, FIRST_FROST, TRANSPLANT }

/** One dated window, in days from its anchor (weeks × 7, ADR 0007). A single day has [fromDays] == [toDays]. */
data class WindowRule(val method: PlantingMethod, val step: Step, val anchor: Anchor, val fromDays: Int, val toDays: Int)

/**
 * One row of Fouine §3. [fouineRow] is the row's crop name in the report, kept as the citation. [windows] holds the
 * date rules; only the crops of the official MVP examples have them so far (US-APP-04).
 */
data class Crop(
    val id: CropId,
    val name: String,
    val methods: List<PlantingMethod>,
    val fouineRow: String,
    val windows: List<WindowRule> = emptyList(),
    val tip: String? = null,
) {
    /** The planting methods as the catalog shows them: one line, joined by « ou » (backlog US-APP-01). */
    val methodsLabel: String get() = methods.joinToString(" ou ") { it.label }
}

/** The MVP catalog: the 30 rows of Fouine §3, in French alphabetical order. French names come from the old FR calendar. */
object CropCatalog {
    private val INDOOR = PlantingMethod.INDOOR_START_TRANSPLANT
    private val INDOOR_AFTER_FROST = PlantingMethod.INDOOR_START_TRANSPLANT_AFTER_FROST
    private val DIRECT = PlantingMethod.DIRECT_SOW
    private val DIRECT_AFTER_FROST = PlantingMethod.DIRECT_SOW_AFTER_FROST

    private fun weeks(n: Int) = n * 7
    private fun sow(method: PlantingMethod, fromWeeks: Int, toWeeks: Int) =
        WindowRule(method, Step.SOW, Anchor.LAST_FROST, weeks(fromWeeks), weeks(toWeeks))

    val crops: List<Crop> = listOf(
        Crop(
            CropId("garlic"), "Ail", listOf(PlantingMethod.FALL_CLOVES), "Garlic",
            listOf(WindowRule(PlantingMethod.FALL_CLOVES, Step.PLANT, Anchor.FIRST_FROST, 0, weeks(3))),
        ),
        Crop(CropId("eggplants"), "Aubergines", listOf(INDOOR_AFTER_FROST), "Eggplants"),
        Crop(CropId("beets"), "Betteraves", listOf(DIRECT), "Beets"),
        Crop(CropId("broccoli"), "Brocoli", listOf(INDOOR), "Broccoli"),
        Crop(CropId("carrots"), "Carottes", listOf(DIRECT), "Carrots"),
        Crop(CropId("ground-cherries"), "Cerises de terre", listOf(INDOOR_AFTER_FROST), "Ground cherries"),
        Crop(CropId("cauliflower"), "Chou-fleur", listOf(INDOOR), "Cauliflower"),
        Crop(CropId("cabbage"), "Choux", listOf(INDOOR), "Cabbage"),
        Crop(CropId("brussels-sprouts"), "Choux de Bruxelles", listOf(INDOOR), "Brussels sprouts"),
        Crop(CropId("pumpkins"), "Citrouilles", listOf(INDOOR_AFTER_FROST, DIRECT_AFTER_FROST), "Pumpkins"),
        Crop(CropId("cucumbers"), "Concombres", listOf(INDOOR_AFTER_FROST, DIRECT_AFTER_FROST), "Cucumbers"),
        Crop(CropId("winter-squash"), "Courges", listOf(INDOOR_AFTER_FROST, DIRECT_AFTER_FROST), "Winter squash"),
        Crop(CropId("zucchini"), "Courgettes", listOf(INDOOR_AFTER_FROST, DIRECT_AFTER_FROST), "Zucchini"),
        Crop(CropId("spinach"), "Épinards", listOf(DIRECT), "Spinach"),
        Crop(CropId("fava-beans"), "Fèves", listOf(DIRECT), "Fava beans (fèves/gourganes)"),
        Crop(
            CropId("strawberries"), "Fraises", listOf(PlantingMethod.PERENNIAL_PLANTS), "Strawberries",
            listOf(WindowRule(PlantingMethod.PERENNIAL_PLANTS, Step.PLANT, Anchor.LAST_FROST, weeks(-4), weeks(-2))),
            tip = "Pour établir ou renouveler une fraisière, pas un semis annuel. La plantation d'automne n'est pas recommandée.",
        ),
        Crop(CropId("raspberries"), "Framboises", listOf(PlantingMethod.PERENNIAL_CANES), "Raspberries"),
        Crop(CropId("green-beans"), "Haricots verts", listOf(DIRECT_AFTER_FROST), "Green beans", listOf(sow(DIRECT_AFTER_FROST, 2, 4))),
        Crop(CropId("lettuce"), "Laitue", listOf(INDOOR, DIRECT), "Lettuce"),
        Crop(CropId("corn"), "Maïs", listOf(DIRECT_AFTER_FROST), "Corn"),
        Crop(CropId("turnips"), "Navets", listOf(DIRECT), "Turnips"),
        Crop(CropId("onions"), "Oignons", listOf(INDOOR), "Onions"),
        Crop(CropId("leeks"), "Poireaux", listOf(INDOOR), "Leeks"),
        Crop(CropId("peas"), "Pois", listOf(DIRECT), "Peas", listOf(sow(DIRECT, -4, 0))),
        Crop(CropId("peppers"), "Poivrons", listOf(INDOOR_AFTER_FROST), "Peppers"),
        Crop(CropId("potatoes"), "Pommes de terre", listOf(PlantingMethod.SEED_TUBERS), "Potatoes"),
        Crop(CropId("radish"), "Radis", listOf(DIRECT), "Radish", listOf(sow(DIRECT, 0, 1))),
        Crop(CropId("rhubarb"), "Rhubarbe", listOf(PlantingMethod.PERENNIAL_CROWNS), "Rhubarb"),
        Crop(
            CropId("tomatoes"), "Tomates", listOf(INDOOR_AFTER_FROST), "Tomatoes",
            listOf(
                WindowRule(INDOOR_AFTER_FROST, Step.INDOOR_START, Anchor.TRANSPLANT, weeks(-6), weeks(-6)),
                WindowRule(INDOOR_AFTER_FROST, Step.TRANSPLANT, Anchor.LAST_FROST, weeks(5), weeks(5)),
            ),
        ),
        Crop(CropId("cherry-tomatoes"), "Tomates cerises", listOf(INDOOR_AFTER_FROST), "Cherry tomatoes"),
    )
}
