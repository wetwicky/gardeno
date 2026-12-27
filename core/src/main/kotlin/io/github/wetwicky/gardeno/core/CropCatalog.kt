package io.github.wetwicky.gardeno.core

/** Planting methods supported by the crop catalog. */
enum class PlantingMethod {
    INDOOR_START_TRANSPLANT,
    INDOOR_START_TRANSPLANT_AFTER_FROST,
    DIRECT_SOW,
    DIRECT_SOW_AFTER_FROST,
    PERENNIAL_PLANTS,
    PERENNIAL_CANES,
    PERENNIAL_CROWNS,
    FALL_CLOVES,
    SEED_TUBERS,
}

/**
 * Frozen persisted key (ADR 0004): lower-case, hyphenated ASCII identifier, never derived from a localized display name.
 */
@JvmInline
value class CropId(val value: String)

/** Action performed in a planting window. [tag] identifies the step in test tags and bar IDs. */
enum class Step {
    SOW,
    INDOOR_START,
    TRANSPLANT,
    PLANT,
    ;

    val tag: String get() = name.lowercase().replace('_', '-')
}

/** What a window is counted from. [TRANSPLANT] is this crop's own frost-anchored transplant date (ADR 0007). */
enum class Anchor { LAST_FROST, FIRST_FROST, TRANSPLANT }

/** One dated window, in days from its anchor (weeks × 7, ADR 0007). A single day has [fromDays] == [toDays]. */
data class WindowRule(val method: PlantingMethod, val step: Step, val anchor: Anchor, val fromDays: Int, val toDays: Int)

/**
 * One crop in the catalog. [sourceRow] holds the source research row citation. [windows] holds the planting date rules.
 */
data class Crop(
    val id: CropId,
    val methods: List<PlantingMethod>,
    val sourceRow: String,
    val windows: List<WindowRule> = emptyList(),
    val hasTip: Boolean = false,
    val hasSuccessionAdvice: Boolean = false,
)

/** The 30-crop catalog with planting methods and window rules. */
object CropCatalog {
    private val INDOOR = PlantingMethod.INDOOR_START_TRANSPLANT
    private val INDOOR_AFTER_FROST = PlantingMethod.INDOOR_START_TRANSPLANT_AFTER_FROST
    private val DIRECT = PlantingMethod.DIRECT_SOW
    private val DIRECT_AFTER_FROST = PlantingMethod.DIRECT_SOW_AFTER_FROST

    private fun weeks(n: Int) = n * 7
    private fun sow(method: PlantingMethod, fromWeeks: Int, toWeeks: Int) =
        WindowRule(method, Step.SOW, Anchor.LAST_FROST, weeks(fromWeeks), weeks(toWeeks))
    private fun plant(method: PlantingMethod, fromWeeks: Int, toWeeks: Int) =
        WindowRule(method, Step.PLANT, Anchor.LAST_FROST, weeks(fromWeeks), weeks(toWeeks))

    /** Indoor start [indoorWeeks] before the transplant, transplant from LF + [fromWeeks] to LF + [toWeeks]. */
    private fun indoorThenTransplant(method: PlantingMethod, indoorWeeks: Int, fromWeeks: Int, toWeeks: Int = fromWeeks) = listOf(
        WindowRule(method, Step.INDOOR_START, Anchor.TRANSPLANT, weeks(-indoorWeeks), weeks(-indoorWeeks)),
        WindowRule(method, Step.TRANSPLANT, Anchor.LAST_FROST, weeks(fromWeeks), weeks(toWeeks)),
    )

    /** Cucurbits: indoor start in pots at LF + 1 wk, then transplant or direct sowing on the same day, LF + 5 wk. */
    private val cucurbit = listOf(
        WindowRule(INDOOR_AFTER_FROST, Step.INDOOR_START, Anchor.LAST_FROST, weeks(1), weeks(1)),
        WindowRule(INDOOR_AFTER_FROST, Step.TRANSPLANT, Anchor.LAST_FROST, weeks(5), weeks(5)),
        sow(DIRECT_AFTER_FROST, 5, 5),
    )

    val crops: List<Crop> = listOf(
        Crop(
            CropId("garlic"), listOf(PlantingMethod.FALL_CLOVES), "Garlic",
            listOf(WindowRule(PlantingMethod.FALL_CLOVES, Step.PLANT, Anchor.FIRST_FROST, 0, weeks(3))),
        ),
        Crop(CropId("eggplants"), listOf(INDOOR_AFTER_FROST), "Eggplants", indoorThenTransplant(INDOOR_AFTER_FROST, 8, 5)),
        Crop(CropId("beets"), listOf(DIRECT), "Beets", listOf(sow(DIRECT, 0, 1))),
        Crop(CropId("broccoli"), listOf(INDOOR), "Broccoli", indoorThenTransplant(INDOOR, 4, 2)),
        Crop(CropId("carrots"), listOf(DIRECT), "Carrots", listOf(sow(DIRECT, -1, 1))),
        Crop(
            CropId("ground-cherries"), listOf(INDOOR_AFTER_FROST), "Ground cherries",
            indoorThenTransplant(INDOOR_AFTER_FROST, 6, 5),
        ),
        Crop(CropId("cauliflower"), listOf(INDOOR), "Cauliflower", indoorThenTransplant(INDOOR, 6, 2)),
        Crop(CropId("cabbage"), listOf(INDOOR), "Cabbage", indoorThenTransplant(INDOOR, 5, 2)),
        Crop(
            CropId("brussels-sprouts"), listOf(INDOOR), "Brussels sprouts",
            indoorThenTransplant(INDOOR, 6, 2),
        ),
        Crop(CropId("pumpkins"), listOf(INDOOR_AFTER_FROST, DIRECT_AFTER_FROST), "Pumpkins", cucurbit),
        Crop(CropId("cucumbers"), listOf(INDOOR_AFTER_FROST, DIRECT_AFTER_FROST), "Cucumbers", cucurbit),
        Crop(CropId("winter-squash"), listOf(INDOOR_AFTER_FROST, DIRECT_AFTER_FROST), "Winter squash", cucurbit),
        Crop(CropId("zucchini"), listOf(INDOOR_AFTER_FROST, DIRECT_AFTER_FROST), "Zucchini", cucurbit),
        Crop(
            CropId("spinach"), listOf(DIRECT), "Spinach", listOf(sow(DIRECT, -3, 1)),
            hasSuccessionAdvice = true,
        ),
        Crop(CropId("fava-beans"), listOf(DIRECT), "Fava beans (fèves/gourganes)", listOf(sow(DIRECT, -2, 0))),
        Crop(
            CropId("strawberries"), listOf(PlantingMethod.PERENNIAL_PLANTS), "Strawberries",
            listOf(WindowRule(PlantingMethod.PERENNIAL_PLANTS, Step.PLANT, Anchor.LAST_FROST, weeks(-4), weeks(-2))),
            hasTip = true,
        ),
        Crop(
            CropId("raspberries"), listOf(PlantingMethod.PERENNIAL_CANES), "Raspberries",
            listOf(plant(PlantingMethod.PERENNIAL_CANES, -4, -2)),
            hasTip = true,
        ),
        Crop(CropId("green-beans"), listOf(DIRECT_AFTER_FROST), "Green beans", listOf(sow(DIRECT_AFTER_FROST, 2, 4))),
        Crop(
            CropId("lettuce"), listOf(INDOOR, DIRECT), "Lettuce",
            listOf(
                WindowRule(INDOOR, Step.INDOOR_START, Anchor.LAST_FROST, weeks(-2), weeks(-2)),
                WindowRule(INDOOR, Step.TRANSPLANT, Anchor.LAST_FROST, weeks(3), weeks(3)),
                sow(DIRECT, 0, 1),
            ),
            hasSuccessionAdvice = true,
        ),
        Crop(CropId("corn"), listOf(DIRECT_AFTER_FROST), "Corn", listOf(sow(DIRECT_AFTER_FROST, 1, 4))),
        Crop(CropId("turnips"), listOf(DIRECT), "Turnips", listOf(sow(DIRECT, -2, 1))),
        Crop(CropId("onions"), listOf(INDOOR), "Onions", indoorThenTransplant(INDOOR, 8, 0, 1)),
        Crop(CropId("leeks"), listOf(INDOOR), "Leeks", indoorThenTransplant(INDOOR, 8, 0, 1)),
        Crop(CropId("peas"), listOf(DIRECT), "Peas", listOf(sow(DIRECT, -4, 0))),
        Crop(CropId("peppers"), listOf(INDOOR_AFTER_FROST), "Peppers", indoorThenTransplant(INDOOR_AFTER_FROST, 8, 5)),
        Crop(
            CropId("potatoes"), listOf(PlantingMethod.SEED_TUBERS), "Potatoes",
            listOf(plant(PlantingMethod.SEED_TUBERS, -2, 2)),
        ),
        Crop(
            CropId("radish"), listOf(DIRECT), "Radish", listOf(sow(DIRECT, 0, 1)),
            hasSuccessionAdvice = true,
        ),
        Crop(
            CropId("rhubarb"), listOf(PlantingMethod.PERENNIAL_CROWNS), "Rhubarb",
            listOf(plant(PlantingMethod.PERENNIAL_CROWNS, -4, -2)),
            hasTip = true,
        ),
        Crop(
            CropId("tomatoes"), listOf(INDOOR_AFTER_FROST), "Tomatoes",
            listOf(
                WindowRule(INDOOR_AFTER_FROST, Step.INDOOR_START, Anchor.TRANSPLANT, weeks(-6), weeks(-6)),
                WindowRule(INDOOR_AFTER_FROST, Step.TRANSPLANT, Anchor.LAST_FROST, weeks(5), weeks(5)),
            ),
        ),
        Crop(
            CropId("cherry-tomatoes"), listOf(INDOOR_AFTER_FROST), "Cherry tomatoes",
            indoorThenTransplant(INDOOR_AFTER_FROST, 6, 5),
        ),
    )
}
