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

/** What the gardener does in a window, with the word the calendar shows. [tag] names it in test tags (architecture §13). */
enum class Step(val label: String) {
    SOW("Semis"),
    INDOOR_START("Semis à l'intérieur"),
    TRANSPLANT("Repiquage"),
    PLANT("Plantation"),
    ;

    val tag: String get() = name.lowercase().replace('_', '-')
}

/** What a window is counted from. [TRANSPLANT] is this crop's own frost-anchored transplant date (ADR 0007). */
enum class Anchor { LAST_FROST, FIRST_FROST, TRANSPLANT }

/** One dated window, in days from its anchor (weeks × 7, ADR 0007). A single day has [fromDays] == [toDays]. */
data class WindowRule(val method: PlantingMethod, val step: Step, val anchor: Anchor, val fromDays: Int, val toDays: Int)

/**
 * One row of Fouine §3. [fouineRow] is the row's crop name in the report, kept as the citation. [windows] holds the
 * date rules (US-APP-04: the official MVP examples and the PO table of 2026-12-10); a crop without them says so.
 */
data class Crop(
    val id: CropId,
    val name: String,
    val methods: List<PlantingMethod>,
    val fouineRow: String,
    val windows: List<WindowRule> = emptyList(),
    val tip: String? = null,
    val successionAdvice: String? = null,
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
    private fun plant(method: PlantingMethod, fromWeeks: Int, toWeeks: Int) =
        WindowRule(method, Step.PLANT, Anchor.LAST_FROST, weeks(fromWeeks), weeks(toWeeks))

    /** Indoor start [indoorWeeks] before the transplant, transplant from LF + [fromWeeks] to LF + [toWeeks]. */
    private fun indoorThenTransplant(method: PlantingMethod, indoorWeeks: Int, fromWeeks: Int, toWeeks: Int = fromWeeks) = listOf(
        WindowRule(method, Step.INDOOR_START, Anchor.TRANSPLANT, weeks(-indoorWeeks), weeks(-indoorWeeks)),
        WindowRule(method, Step.TRANSPLANT, Anchor.LAST_FROST, weeks(fromWeeks), weeks(toWeeks)),
    )

    /** Cucurbits (PO table): indoor start in pots at LF + 1 wk, then transplant or direct sowing on the same day, LF + 5 wk. */
    private val cucurbit = listOf(
        WindowRule(INDOOR_AFTER_FROST, Step.INDOOR_START, Anchor.LAST_FROST, weeks(1), weeks(1)),
        WindowRule(INDOOR_AFTER_FROST, Step.TRANSPLANT, Anchor.LAST_FROST, weeks(5), weeks(5)),
        sow(DIRECT_AFTER_FROST, 5, 5),
    )

    val crops: List<Crop> = listOf(
        Crop(
            CropId("garlic"), "Ail", listOf(PlantingMethod.FALL_CLOVES), "Garlic",
            listOf(WindowRule(PlantingMethod.FALL_CLOVES, Step.PLANT, Anchor.FIRST_FROST, 0, weeks(3))),
        ),
        Crop(CropId("eggplants"), "Aubergines", listOf(INDOOR_AFTER_FROST), "Eggplants", indoorThenTransplant(INDOOR_AFTER_FROST, 8, 5)),
        Crop(CropId("beets"), "Betteraves", listOf(DIRECT), "Beets", listOf(sow(DIRECT, 0, 1))),
        Crop(CropId("broccoli"), "Brocoli", listOf(INDOOR), "Broccoli", indoorThenTransplant(INDOOR, 4, 2)),
        Crop(CropId("carrots"), "Carottes", listOf(DIRECT), "Carrots", listOf(sow(DIRECT, -1, 1))),
        Crop(
            CropId("ground-cherries"), "Cerises de terre", listOf(INDOOR_AFTER_FROST), "Ground cherries",
            indoorThenTransplant(INDOOR_AFTER_FROST, 6, 5),
        ),
        Crop(CropId("cauliflower"), "Chou-fleur", listOf(INDOOR), "Cauliflower", indoorThenTransplant(INDOOR, 6, 2)),
        Crop(CropId("cabbage"), "Choux", listOf(INDOOR), "Cabbage", indoorThenTransplant(INDOOR, 5, 2)),
        Crop(
            CropId("brussels-sprouts"), "Choux de Bruxelles", listOf(INDOOR), "Brussels sprouts",
            indoorThenTransplant(INDOOR, 6, 2),
        ),
        Crop(CropId("pumpkins"), "Citrouilles", listOf(INDOOR_AFTER_FROST, DIRECT_AFTER_FROST), "Pumpkins", cucurbit),
        Crop(CropId("cucumbers"), "Concombres", listOf(INDOOR_AFTER_FROST, DIRECT_AFTER_FROST), "Cucumbers", cucurbit),
        Crop(CropId("winter-squash"), "Courges", listOf(INDOOR_AFTER_FROST, DIRECT_AFTER_FROST), "Winter squash", cucurbit),
        Crop(CropId("zucchini"), "Courgettes", listOf(INDOOR_AFTER_FROST, DIRECT_AFTER_FROST), "Zucchini", cucurbit),
        Crop(
            CropId("spinach"), "Épinards", listOf(DIRECT), "Spinach", listOf(sow(DIRECT, -3, 1)),
            successionAdvice = "Semer toutes les 2 à 3 semaines jusqu'à la mi-juin, puis de nouveau à la mi-août.",
        ),
        Crop(CropId("fava-beans"), "Fèves", listOf(DIRECT), "Fava beans (fèves/gourganes)", listOf(sow(DIRECT, -2, 0))),
        Crop(
            CropId("strawberries"), "Fraises", listOf(PlantingMethod.PERENNIAL_PLANTS), "Strawberries",
            listOf(WindowRule(PlantingMethod.PERENNIAL_PLANTS, Step.PLANT, Anchor.LAST_FROST, weeks(-4), weeks(-2))),
            tip = "Pour établir ou renouveler une fraisière, pas un semis annuel. La plantation d'automne n'est pas recommandée.",
        ),
        Crop(
            CropId("raspberries"), "Framboises", listOf(PlantingMethod.PERENNIAL_CANES), "Raspberries",
            listOf(plant(PlantingMethod.PERENNIAL_CANES, -4, -2)),
            tip = "Pour établir ou renouveler une plantation de framboisiers, pas un semis annuel.",
        ),
        Crop(CropId("green-beans"), "Haricots verts", listOf(DIRECT_AFTER_FROST), "Green beans", listOf(sow(DIRECT_AFTER_FROST, 2, 4))),
        Crop(
            CropId("lettuce"), "Laitue", listOf(INDOOR, DIRECT), "Lettuce",
            listOf(
                WindowRule(INDOOR, Step.INDOOR_START, Anchor.LAST_FROST, weeks(-2), weeks(-2)),
                WindowRule(INDOOR, Step.TRANSPLANT, Anchor.LAST_FROST, weeks(3), weeks(3)),
                sow(DIRECT, 0, 1),
            ),
            successionAdvice = "Semer toutes les 2 semaines.",
        ),
        Crop(CropId("corn"), "Maïs", listOf(DIRECT_AFTER_FROST), "Corn", listOf(sow(DIRECT_AFTER_FROST, 1, 4))),
        Crop(CropId("turnips"), "Navets", listOf(DIRECT), "Turnips", listOf(sow(DIRECT, -2, 1))),
        Crop(CropId("onions"), "Oignons", listOf(INDOOR), "Onions", indoorThenTransplant(INDOOR, 8, 0, 1)),
        Crop(CropId("leeks"), "Poireaux", listOf(INDOOR), "Leeks", indoorThenTransplant(INDOOR, 8, 0, 1)),
        Crop(CropId("peas"), "Pois", listOf(DIRECT), "Peas", listOf(sow(DIRECT, -4, 0))),
        Crop(CropId("peppers"), "Poivrons", listOf(INDOOR_AFTER_FROST), "Peppers", indoorThenTransplant(INDOOR_AFTER_FROST, 8, 5)),
        Crop(
            CropId("potatoes"), "Pommes de terre", listOf(PlantingMethod.SEED_TUBERS), "Potatoes",
            listOf(plant(PlantingMethod.SEED_TUBERS, -2, 2)),
        ),
        Crop(
            CropId("radish"), "Radis", listOf(DIRECT), "Radish", listOf(sow(DIRECT, 0, 1)),
            successionAdvice = "Semer toutes les 2 semaines jusqu'à la mi-juin, puis de nouveau de la fin août au début septembre.",
        ),
        Crop(
            CropId("rhubarb"), "Rhubarbe", listOf(PlantingMethod.PERENNIAL_CROWNS), "Rhubarb",
            listOf(plant(PlantingMethod.PERENNIAL_CROWNS, -4, -2)),
            tip = "Pour établir ou renouveler une plantation de rhubarbe à partir de couronnes ou de divisions, pas un semis annuel.",
        ),
        Crop(
            CropId("tomatoes"), "Tomates", listOf(INDOOR_AFTER_FROST), "Tomatoes",
            listOf(
                WindowRule(INDOOR_AFTER_FROST, Step.INDOOR_START, Anchor.TRANSPLANT, weeks(-6), weeks(-6)),
                WindowRule(INDOOR_AFTER_FROST, Step.TRANSPLANT, Anchor.LAST_FROST, weeks(5), weeks(5)),
            ),
        ),
        Crop(
            CropId("cherry-tomatoes"), "Tomates cerises", listOf(INDOOR_AFTER_FROST), "Cherry tomatoes",
            indoorThenTransplant(INDOOR_AFTER_FROST, 6, 5),
        ),
    )
}
