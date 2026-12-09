package io.github.wetwicky.gardeno.core

/** Single entry point for the ViewModels and the BDD steps (architecture §4). */
class GardenService(private val catalog: List<Crop> = CropCatalog.crops) {
    fun catalog(): List<Crop> = catalog
}
