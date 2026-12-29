package com.wingmark.core.birdnet

import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.Paths
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * ≥95% of curated top-100 RU checklist species must map from BirdNET-style labels
 * when the full catalog index is loaded.
 */
class SpeciesLabelMapperTop100Test {
    @Test
    fun top100BirdnetLabels_mapAtLeast95Percent() {
        val root = locateRepoRoot()
        val catalogJson = Files.readString(root.resolve("app/src/main/assets/catalog/species_ru_v1.json"))
        val casesJson =
            javaClass.getResourceAsStream("/birdnet_top100_label_cases.json")!!
                .bufferedReader()
                .readText()

        val catalogSpecies = JSONObject(catalogJson).getJSONArray("species")
        val entries = ArrayList<CatalogSpeciesEntry>(catalogSpecies.length())
        for (i in 0 until catalogSpecies.length()) {
            val item = catalogSpecies.getJSONObject(i)
            entries.add(
                CatalogSpeciesEntry(
                    id = item.getString("id"),
                    scientificName = item.getString("scientific_name"),
                ),
            )
        }
        val index = CatalogSpeciesIndex.from(entries)
        val mapper = SpeciesLabelMapper()

        val cases = JSONArray(casesJson)
        var mapped = 0
        for (i in 0 until cases.length()) {
            val case = cases.getJSONObject(i)
            val expectedId = case.getString("catalog_id")
            val prediction =
                SoundPrediction(
                    label = case.getString("birdnet_label"),
                    scientificName = case.getString("scientific_name"),
                    confidence = 0.5f,
                )
            val result = mapper.mapPrediction(prediction, index)
            if (result.catalogSpeciesId == expectedId) {
                mapped++
            }
        }

        val rate = mapped.toDouble() / cases.length()
        assertTrue(
            "Expected ≥95% mapped, got $mapped/${cases.length()} (${"%.1f".format(rate * 100)}%)",
            rate >= 0.95,
        )
    }

    private fun locateRepoRoot(): Path {
        var dir: Path = Paths.get(System.getProperty("user.dir")!!).toAbsolutePath().normalize()
        var hops = 0
        while (hops < 6) {
            if (Files.isRegularFile(dir.resolve("settings.gradle.kts"))) {
                return dir
            }
            dir = dir.parent ?: break
            hops++
        }
        error("Could not find Wingmark repo root from user.dir")
    }
}
