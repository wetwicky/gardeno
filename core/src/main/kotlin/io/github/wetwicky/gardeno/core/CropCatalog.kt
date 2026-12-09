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

/** One row of Fouine §3. [fouineRow] is the row's crop name in the report, kept as the citation. */
data class Crop(
    val id: String,
    val name: String,
    val methods: List<PlantingMethod>,
    val fouineRow: String,
)

/** The MVP catalog: the 30 rows of Fouine §3, in French alphabetical order. French names come from the old FR calendar. */
object CropCatalog {
    private val INDOOR = PlantingMethod.INDOOR_START_TRANSPLANT
    private val INDOOR_AFTER_FROST = PlantingMethod.INDOOR_START_TRANSPLANT_AFTER_FROST
    private val DIRECT = PlantingMethod.DIRECT_SOW
    private val DIRECT_AFTER_FROST = PlantingMethod.DIRECT_SOW_AFTER_FROST

    val crops: List<Crop> = listOf(
        Crop("garlic", "Ail", listOf(PlantingMethod.FALL_CLOVES), "Garlic"),
        Crop("eggplants", "Aubergines", listOf(INDOOR_AFTER_FROST), "Eggplants"),
        Crop("beets", "Betteraves", listOf(DIRECT), "Beets"),
        Crop("broccoli", "Brocoli", listOf(INDOOR), "Broccoli"),
        Crop("carrots", "Carottes", listOf(DIRECT), "Carrots"),
        Crop("ground-cherries", "Cerises de terre", listOf(INDOOR_AFTER_FROST), "Ground cherries"),
        Crop("cauliflower", "Chou-fleur", listOf(INDOOR), "Cauliflower"),
        Crop("cabbage", "Choux", listOf(INDOOR), "Cabbage"),
        Crop("brussels-sprouts", "Choux de Bruxelles", listOf(INDOOR), "Brussels sprouts"),
        Crop("pumpkins", "Citrouilles", listOf(INDOOR_AFTER_FROST, DIRECT_AFTER_FROST), "Pumpkins"),
        Crop("cucumbers", "Concombres", listOf(INDOOR_AFTER_FROST, DIRECT_AFTER_FROST), "Cucumbers"),
        Crop("winter-squash", "Courges", listOf(INDOOR_AFTER_FROST, DIRECT_AFTER_FROST), "Winter squash"),
        Crop("zucchini", "Courgettes", listOf(INDOOR_AFTER_FROST, DIRECT_AFTER_FROST), "Zucchini"),
        Crop("spinach", "Épinards", listOf(DIRECT), "Spinach"),
        Crop("fava-beans", "Fèves", listOf(DIRECT), "Fava beans (fèves/gourganes)"),
        Crop("strawberries", "Fraises", listOf(PlantingMethod.PERENNIAL_PLANTS), "Strawberries"),
        Crop("raspberries", "Framboises", listOf(PlantingMethod.PERENNIAL_CANES), "Raspberries"),
        Crop("green-beans", "Haricots verts", listOf(DIRECT_AFTER_FROST), "Green beans"),
        Crop("lettuce", "Laitue", listOf(INDOOR, DIRECT), "Lettuce"),
        Crop("corn", "Maïs", listOf(DIRECT_AFTER_FROST), "Corn"),
        Crop("turnips", "Navets", listOf(DIRECT), "Turnips"),
        Crop("onions", "Oignons", listOf(INDOOR), "Onions"),
        Crop("leeks", "Poireaux", listOf(INDOOR), "Leeks"),
        Crop("peas", "Pois", listOf(DIRECT), "Peas"),
        Crop("peppers", "Poivrons", listOf(INDOOR_AFTER_FROST), "Peppers"),
        Crop("potatoes", "Pommes de terre", listOf(PlantingMethod.SEED_TUBERS), "Potatoes"),
        Crop("radish", "Radis", listOf(DIRECT), "Radish"),
        Crop("rhubarb", "Rhubarbe", listOf(PlantingMethod.PERENNIAL_CROWNS), "Rhubarb"),
        Crop("tomatoes", "Tomates", listOf(INDOOR_AFTER_FROST), "Tomatoes"),
        Crop("cherry-tomatoes", "Tomates cerises", listOf(INDOOR_AFTER_FROST), "Cherry tomatoes"),
    )
}
