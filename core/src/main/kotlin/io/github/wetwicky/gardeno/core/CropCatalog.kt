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

/** One row of Fouine §3. [fouineRow] is the row's crop name in the report, kept as the citation. */
data class Crop(
    val id: CropId,
    val name: String,
    val methods: List<PlantingMethod>,
    val fouineRow: String,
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

    val crops: List<Crop> = listOf(
        Crop(CropId("garlic"), "Ail", listOf(PlantingMethod.FALL_CLOVES), "Garlic"),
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
        Crop(CropId("strawberries"), "Fraises", listOf(PlantingMethod.PERENNIAL_PLANTS), "Strawberries"),
        Crop(CropId("raspberries"), "Framboises", listOf(PlantingMethod.PERENNIAL_CANES), "Raspberries"),
        Crop(CropId("green-beans"), "Haricots verts", listOf(DIRECT_AFTER_FROST), "Green beans"),
        Crop(CropId("lettuce"), "Laitue", listOf(INDOOR, DIRECT), "Lettuce"),
        Crop(CropId("corn"), "Maïs", listOf(DIRECT_AFTER_FROST), "Corn"),
        Crop(CropId("turnips"), "Navets", listOf(DIRECT), "Turnips"),
        Crop(CropId("onions"), "Oignons", listOf(INDOOR), "Onions"),
        Crop(CropId("leeks"), "Poireaux", listOf(INDOOR), "Leeks"),
        Crop(CropId("peas"), "Pois", listOf(DIRECT), "Peas"),
        Crop(CropId("peppers"), "Poivrons", listOf(INDOOR_AFTER_FROST), "Peppers"),
        Crop(CropId("potatoes"), "Pommes de terre", listOf(PlantingMethod.SEED_TUBERS), "Potatoes"),
        Crop(CropId("radish"), "Radis", listOf(DIRECT), "Radish"),
        Crop(CropId("rhubarb"), "Rhubarbe", listOf(PlantingMethod.PERENNIAL_CROWNS), "Rhubarb"),
        Crop(CropId("tomatoes"), "Tomates", listOf(INDOOR_AFTER_FROST), "Tomatoes"),
        Crop(CropId("cherry-tomatoes"), "Tomates cerises", listOf(INDOOR_AFTER_FROST), "Cherry tomatoes"),
    )
}
