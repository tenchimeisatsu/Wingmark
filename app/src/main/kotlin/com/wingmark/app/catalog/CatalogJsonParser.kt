package com.wingmark.app.catalog

import com.wingmark.core.database.entity.SpeciesEntity
import com.wingmark.core.database.entity.SpeciesTraitEntity
import com.wingmark.core.model.BreedingStatus
import org.json.JSONObject
import java.io.File

object CatalogJsonParser {
    data class SpeciesCatalog(
        val catalogVersion: String,
        val species: List<SpeciesEntity>,
    )

    fun parseSpeciesCatalog(jsonText: String): SpeciesCatalog {
        val root = JSONObject(jsonText)
        val catalogVersion = root.getString("catalog_version")
        val speciesArray = root.getJSONArray("species")
        val result = ArrayList<SpeciesEntity>(speciesArray.length())
        for (index in 0 until speciesArray.length()) {
            val item = speciesArray.getJSONObject(index)
            result.add(parseSpeciesItem(item))
        }
        return SpeciesCatalog(catalogVersion = catalogVersion, species = result)
    }

    fun parseSpeciesCatalog(file: File): SpeciesCatalog = parseSpeciesCatalog(file.readText())

    fun parseTraitsCatalog(jsonText: String): List<SpeciesTraitEntity> {
        val root = JSONObject(jsonText)
        val entries = root.getJSONArray("species_traits")
        val result = ArrayList<SpeciesTraitEntity>()
        for (index in 0 until entries.length()) {
            val item = entries.getJSONObject(index)
            val speciesId = item.getString("species_id")
            val traits = item.getJSONObject("traits")
            val keys = traits.keys()
            while (keys.hasNext()) {
                val traitKey = keys.next()
                val values = traits.getJSONArray(traitKey)
                for (valueIndex in 0 until values.length()) {
                    result.add(
                        SpeciesTraitEntity(
                            speciesId = speciesId,
                            traitKey = traitKey,
                            traitValue = values.getString(valueIndex),
                        ),
                    )
                }
            }
        }
        return result
    }

    fun parsePackManifest(jsonText: String): PackManifest {
        val root = JSONObject(jsonText)
        return PackManifest(
            catalogVersion = root.getString("catalog_version"),
            speciesCount = root.optInt("species_count", -1),
            imageCount = root.optInt("image_count", 0),
        )
    }

    data class PackManifest(
        val catalogVersion: String,
        val speciesCount: Int,
        val imageCount: Int,
    )

    private fun parseSpeciesItem(item: JSONObject): SpeciesEntity =
        SpeciesEntity(
            id = item.getString("id"),
            scientificName = item.getString("scientific_name"),
            commonNameRu = item.getString("common_name_ru"),
            ebirdCode = item.optString("ebird_code").ifBlank { item.getString("id") },
            familyRu = item.getString("family_ru"),
            orderName = item.getString("order_name"),
            breedingStatus = parseBreedingStatus(item.getString("breeding_status")),
            descriptionShort = item.getString("description_short"),
            thumbnailAsset =
                if (item.isNull("thumbnail_asset")) {
                    null
                } else {
                    item.getString("thumbnail_asset").takeIf { it.isNotBlank() }
                },
        )

    private fun parseBreedingStatus(raw: String): BreedingStatus =
        when (raw.lowercase()) {
            "nesting" -> BreedingStatus.NESTING
            "migrant" -> BreedingStatus.MIGRANT
            "vagrant" -> BreedingStatus.VAGRANT
            "extinct_local" -> BreedingStatus.EXTINCT_LOCAL
            else -> throw IllegalArgumentException("Unknown breeding_status: $raw")
        }
}
