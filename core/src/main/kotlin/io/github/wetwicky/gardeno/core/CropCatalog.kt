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

object CropCatalog {
    val crops: List<Crop> get() = TODO("US-APP-01")
}
