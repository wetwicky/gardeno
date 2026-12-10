package io.github.wetwicky.gardeno

import androidx.lifecycle.ViewModel
import io.github.wetwicky.gardeno.core.Crop
import io.github.wetwicky.gardeno.core.CropId
import io.github.wetwicky.gardeno.core.GardenService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** What the Catalogue screen shows: the crops in catalog order and which of them are in the garden (ADR 0010). */
data class GardenUiState(val crops: List<Crop>, val selectedCropIds: Set<CropId>)

/** One per Activity. Screens are stateless: they read [state] and call [onCropToggled]. */
class GardenViewModel(private val service: GardenService) : ViewModel() {
    private val _state = MutableStateFlow(snapshot())
    val state: StateFlow<GardenUiState> = _state

    fun onCropToggled(id: CropId) {
        if (id in service.state.selectedCropIds) service.deselect(id) else service.select(id)
        _state.value = snapshot()
    }

    private fun snapshot() = GardenUiState(service.catalog(), service.state.selectedCropIds)
}
