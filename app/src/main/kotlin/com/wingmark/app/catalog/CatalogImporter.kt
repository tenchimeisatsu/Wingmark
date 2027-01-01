package com.wingmark.app.catalog

import android.content.Context
import android.util.Log
import com.wingmark.app.birdnet.RoomCatalogSpeciesIndexSource
import com.wingmark.app.data.AppPreferences
import com.wingmark.core.database.dao.SpeciesDao
import com.wingmark.core.database.dao.SpeciesTraitDao
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class CatalogImporter
    @Inject
    constructor(
        @ApplicationContext private val context: Context,
        private val speciesDao: SpeciesDao,
        private val speciesTraitDao: SpeciesTraitDao,
        private val appPreferences: AppPreferences,
        private val catalogSpeciesIndexSource: RoomCatalogSpeciesIndexSource,
        private val importProgress: CatalogImportProgress,
    ) {
        suspend fun importIfNeeded() {
            val assetVersion = readAssetCatalogVersion()
            val storedVersion = appPreferences.getCatalogVersionOrNull()
            val packInstalled = appPreferences.isCatalogDownloadCompleted()
            if (appPreferences.isCatalogImported() && (packInstalled || storedVersion == assetVersion)) {
                importProgress.start("Проверяем справочник", "Сверяем признаки птиц")
                if (packInstalled && storedVersion != assetVersion) {
                    // Пакет мог принести старые признаки: для определителя берём актуальные из приложения.
                    importTraitsFromAssets()
                    appPreferences.setCatalogVersion(assetVersion)
                } else {
                    importTraitsFromAssetsIfEmpty()
                }
                importProgress.finish()
                return
            }
            reimportFromAssets(markImported = true)
        }

        private fun readAssetCatalogVersion(): String =
            try {
                val json =
                    context.assets
                        .open(SPECIES_ASSET_PATH)
                        .bufferedReader()
                        .use { it.readText() }
                CatalogJsonParser.parseSpeciesCatalog(json).catalogVersion
            } catch (_: Exception) {
                ""
            }

        suspend fun reimportFromAssets(markImported: Boolean = false) {
            importProgress.start("Открываем справочник", "Читаем список видов из приложения")
            try {
                val json =
                    context.assets
                        .open(SPECIES_ASSET_PATH)
                        .bufferedReader()
                        .use { it.readText() }
                val parsed = CatalogJsonParser.parseSpeciesCatalog(json)
                importProgress.update(
                    stage = "Записываем виды",
                    detail = "В справочник войдут ${parsed.species.size} видов птиц России",
                    progress = 0.45f,
                )
                speciesDao.importCatalog(parsed.species)
                importProgress.update(
                    stage = "Записываем признаки",
                    detail = "Размер, места, окраска, клюв и ноги",
                    progress = 0.8f,
                )
                importTraitsFromAssets()
                catalogSpeciesIndexSource.invalidate()
                appPreferences.setCatalogVersion(parsed.catalogVersion)
                if (markImported) {
                    appPreferences.setCatalogImported(true)
                }
                Log.i(
                    TAG,
                    "Catalog import complete: ${parsed.species.size} species, version=${parsed.catalogVersion}",
                )
            } catch (e: Exception) {
                Log.e(TAG, "Catalog import failed", e)
                importProgress.finish()
                throw e
            }
            importProgress.finish()
        }

        private suspend fun importTraitsFromAssetsIfEmpty() {
            if (speciesTraitDao.count() > 0) {
                return
            }
            importTraitsFromAssets()
        }

        private suspend fun importTraitsFromAssets() {
            try {
                val json =
                    context.assets
                        .open(TRAITS_ASSET_PATH)
                        .bufferedReader()
                        .use { it.readText() }
                val traits = CatalogJsonParser.parseTraitsCatalog(json)
                speciesTraitDao.replaceAll(traits)
                Log.i(TAG, "Traits import complete: ${traits.size} rows")
            } catch (e: Exception) {
                Log.e(TAG, "Traits import failed", e)
                throw e
            }
        }

        companion object {
            private const val TAG = "CatalogImporter"
            const val SPECIES_ASSET_PATH = "catalog/species_ru_v1.json"
            const val TRAITS_ASSET_PATH = "catalog/traits_ru_v1.json"
        }
    }
