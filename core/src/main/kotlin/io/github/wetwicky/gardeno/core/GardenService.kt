package io.github.wetwicky.gardeno.core

/** What the gardener chose. Architecture §8: [selectedCropIds] holds the frozen crop ids (ADR 0004). */
data class GardenState(val selectedCropIds: Set<CropId> = emptySet())

/** Single entry point for the ViewModels and the BDD steps (architecture §4). */
class GardenService(private val catalog: List<Crop> = CropCatalog.crops) {
    var state: GardenState = GardenState()
        private set

    fun catalog(): List<Crop> = catalog

    /** Adds the crop to the garden. An id that is not in the catalog is ignored (architecture §8). */
    fun select(cropId: CropId) {
        if (catalog.any { it.id == cropId }) state = GardenState(state.selectedCropIds + cropId)
    }

    /** Removes the crop from the garden. A crop that is not selected is left as is. */
    fun deselect(cropId: CropId) {
        state = GardenState(state.selectedCropIds - cropId)
    }

    /** The selected crops, in catalog order. */
    fun garden(): List<Crop> = catalog.filter { it.id in state.selectedCropIds }
}
