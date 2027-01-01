package com.wingmark.app.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import androidx.navigation.navigation
import com.wingmark.app.ui.components.WingmarkAppScaffold
import com.wingmark.app.ui.components.WingmarkBottomBar
import com.wingmark.app.ui.components.WingmarkBottomBarDestination
import com.wingmark.app.ui.components.WingmarkIcons
import com.wingmark.app.ui.field.FieldScreen
import com.wingmark.app.ui.identify.SpeciesSearchScreen
import com.wingmark.app.ui.identify.manual.ManualWizardScreen
import com.wingmark.app.ui.identify.sound.SoundRecordScreen
import com.wingmark.app.ui.identify.sound.SoundResultsScreen
import com.wingmark.app.ui.library.JournalScreen
import com.wingmark.app.ui.library.SightingDetailScreen
import com.wingmark.app.ui.library.SpeciesDetailScreen
import com.wingmark.app.ui.more.AboutScreen
import com.wingmark.app.ui.more.AppUpdateScreen
import com.wingmark.app.ui.more.CatalogPackScreen
import com.wingmark.app.ui.more.ExportBackupScreen
import com.wingmark.app.ui.more.ImportBackupScreen
import com.wingmark.app.ui.more.MoreScreen
import com.wingmark.app.ui.more.SettingsScreen
import com.wingmark.app.ui.sighting.LogSightingScreen

private val topLevelDestinations =
    listOf(
        WingmarkBottomBarDestination(
            route = Routes.FIELD,
            title = "Определить",
            icon = WingmarkIcons.Field,
            selectedIcon = WingmarkIcons.FieldSelected,
        ),
        WingmarkBottomBarDestination(
            route = Routes.CATALOG,
            title = "Справочник",
            icon = WingmarkIcons.Catalog,
            selectedIcon = WingmarkIcons.CatalogSelected,
        ),
        WingmarkBottomBarDestination(
            route = Routes.JOURNAL,
            title = "Журнал",
            icon = WingmarkIcons.Journal,
            selectedIcon = WingmarkIcons.JournalSelected,
        ),
        WingmarkBottomBarDestination(
            route = Routes.MORE,
            title = "Ещё",
            icon = WingmarkIcons.More,
            selectedIcon = WingmarkIcons.MoreSelected,
        ),
    )

private val topLevelLeafRoutes =
    setOf(
        Routes.FIELD_HOME,
        Routes.CATALOG_LIST,
        Routes.JOURNAL_FEED,
        Routes.MORE,
    )

@Composable
fun WingmarkNavHost(
    modifier: Modifier = Modifier,
    startOnCatalog: Boolean = false,
    onStartOnCatalogConsumed: () -> Unit = {},
) {
    val navController = rememberNavController()
    androidx.compose.runtime.LaunchedEffect(startOnCatalog) {
        if (startOnCatalog) {
            navController.navigate(Routes.CATALOG) {
                popUpTo(navController.graph.findStartDestination().id) {
                    saveState = true
                }
                launchSingleTop = true
                restoreState = true
            }
            onStartOnCatalogConsumed()
        }
    }
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination
    val currentRoute = currentDestination?.route

    val selectedTopLevelRoute =
        topLevelDestinations
            .firstOrNull { destination ->
                currentDestination?.hierarchy?.any { it.route == destination.route } == true
            }
            ?.route

    val showBottomBar = currentRoute in topLevelLeafRoutes

    fun openSpecies(speciesId: String) {
        navController.navigate(Routes.speciesDetail(speciesId))
    }

    fun openCatalogTab() {
        navController.navigate(Routes.CATALOG) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    WingmarkAppScaffold(
        modifier = modifier,
        showBottomBar = showBottomBar,
        bottomBar = {
            WingmarkBottomBar(
                destinations = topLevelDestinations,
                selectedRoute = selectedTopLevelRoute ?: Routes.FIELD,
                onDestinationSelected = { route ->
                    navController.navigate(route) {
                        popUpTo(navController.graph.findStartDestination().id) {
                            saveState = true
                        }
                        launchSingleTop = true
                        restoreState = true
                    }
                },
            )
        },
    ) { contentModifier ->
        NavHost(
            navController = navController,
            startDestination = Routes.FIELD,
            modifier = contentModifier,
        ) {
            navigation(
                startDestination = Routes.FIELD_HOME,
                route = Routes.FIELD,
            ) {
                composable(Routes.FIELD_HOME) {
                    FieldScreen(
                        onNavigateToSoundRecord = {
                            navController.navigate(Routes.SOUND_RECORD)
                        },
                        onNavigateToManualWizard = {
                            navController.navigate(Routes.MANUAL_WIZARD)
                        },
                        onNavigateToCatalog = { openCatalogTab() },
                    )
                }
                composable(Routes.MANUAL_WIZARD) {
                    ManualWizardScreen(
                        onNavigateBack = { navController.popBackStack() },
                        onNavigateToNameSearch = { openCatalogTab() },
                        onSpeciesClick = { speciesId -> openSpecies(speciesId) },
                    )
                }
                composable(Routes.SOUND_RECORD) {
                    SoundRecordScreen(
                        onNavigateBack = { navController.popBackStack() },
                        onNavigateToResults = {
                            navController.navigate(Routes.SOUND_RESULTS)
                        },
                        onNavigateToManualSearch = { openCatalogTab() },
                    )
                }
                composable(Routes.SOUND_RESULTS) {
                    SoundResultsScreen(
                        onNavigateBack = { navController.popBackStack() },
                        onNavigateToSpeciesDetail = { speciesId -> openSpecies(speciesId) },
                        onNavigateToManualWizard = {
                            navController.navigate(Routes.MANUAL_WIZARD)
                        },
                        onNavigateToManualSearch = { openCatalogTab() },
                        onLogSighting = { speciesId, audio, confidence ->
                            navController.navigate(
                                Routes.logSighting(
                                    speciesId = speciesId,
                                    audioFilePath = audio,
                                    confidence = confidence,
                                    source = "birdnet",
                                ),
                            )
                        },
                    )
                }
            }
            navigation(
                startDestination = Routes.CATALOG_LIST,
                route = Routes.CATALOG,
            ) {
                composable(Routes.CATALOG_LIST) {
                    SpeciesSearchScreen(
                        onSpeciesClick = { speciesId -> openSpecies(speciesId) },
                    )
                }
            }
            navigation(
                startDestination = Routes.JOURNAL_FEED,
                route = Routes.JOURNAL,
            ) {
                composable(Routes.JOURNAL_FEED) {
                    JournalScreen(
                        onNavigateToCatalog = { openCatalogTab() },
                        onSpeciesClick = { speciesId -> openSpecies(speciesId) },
                        onSightingClick = { sightingId ->
                            navController.navigate(Routes.sightingDetail(sightingId))
                        },
                        onPhotoSightingsClick = { speciesId, sightingIds ->
                            if (sightingIds.size == 1) {
                                navController.navigate(Routes.sightingDetail(sightingIds.first()))
                            } else {
                                navController.navigate(
                                    Routes.speciesDetail(speciesId, photosOnly = true),
                                )
                            }
                        },
                    )
                }
            }
            composable(
                route = Routes.SPECIES_DETAIL,
                arguments =
                    listOf(
                        navArgument("speciesId") { type = NavType.StringType },
                        navArgument("photosOnly") {
                            type = NavType.BoolType
                            defaultValue = false
                        },
                    ),
            ) {
                SpeciesDetailScreen(
                    onNavigateBack = { navController.popBackStack() },
                    onSightingClick = { sightingId ->
                        navController.navigate(Routes.sightingDetail(sightingId))
                    },
                    onLogSighting = { speciesId ->
                        navController.navigate(Routes.logSighting(speciesId))
                    },
                )
            }
            composable(
                route = Routes.LOG_SIGHTING,
                arguments =
                    listOf(
                        navArgument("speciesId") { type = NavType.StringType },
                        navArgument("audio") {
                            type = NavType.StringType
                            defaultValue = ""
                        },
                        navArgument("confidence") {
                            type = NavType.StringType
                            defaultValue = ""
                        },
                        navArgument("source") {
                            type = NavType.StringType
                            defaultValue = "manual"
                        },
                    ),
            ) {
                LogSightingScreen(
                    onNavigateBack = { navController.popBackStack() },
                    onSaved = { navController.popBackStack() },
                    onOpenJournal = {
                        navController.navigate(Routes.JOURNAL_FEED) {
                            popUpTo(navController.graph.findStartDestination().id) {
                                inclusive = false
                            }
                            launchSingleTop = true
                        }
                    },
                    onOpenMapPicker = { navController.navigate(Routes.MAP_PICK) },
                )
            }
            composable(
                route = Routes.EDIT_SIGHTING,
                arguments =
                    listOf(
                        navArgument("sightingId") { type = NavType.StringType },
                    ),
            ) {
                LogSightingScreen(
                    onNavigateBack = { navController.popBackStack() },
                    onSaved = { navController.popBackStack() },
                    onOpenJournal = {
                        navController.navigate(Routes.JOURNAL_FEED) {
                            popUpTo(navController.graph.findStartDestination().id) {
                                inclusive = false
                            }
                            launchSingleTop = true
                        }
                    },
                    onOpenMapPicker = { navController.navigate(Routes.MAP_PICK) },
                )
            }
            composable(Routes.MAP_PICK) {
                val parentEntry = navController.previousBackStackEntry
                if (parentEntry == null) {
                    navController.popBackStack()
                } else {
                    val logViewModel: com.wingmark.app.ui.sighting.LogSightingViewModel =
                        hiltViewModel(parentEntry)
                    val saveViewModel: com.wingmark.app.ui.sighting.SaveSightingViewModel =
                        hiltViewModel(parentEntry)
                    val uiState by saveViewModel.uiState.collectAsStateWithLifecycle()
                    com.wingmark.app.ui.sighting.PlaceMapPickerScreen(
                        mapProvider = logViewModel.mapProvider,
                        latitude = uiState.latitude,
                        longitude = uiState.longitude,
                        onDismiss = { navController.popBackStack() },
                        onReadMyLocation = saveViewModel::readLocationForMapPicker,
                        onPick = { lat, lon ->
                            saveViewModel.applyMapPoint(lat, lon)
                            navController.popBackStack()
                        },
                    )
                }
            }
            composable(
                route = Routes.SIGHTING_DETAIL,
                arguments =
                    listOf(
                        navArgument("sightingId") { type = NavType.StringType },
                    ),
            ) {
                SightingDetailScreen(
                    onNavigateBack = { navController.popBackStack() },
                    onOpenSpecies = { speciesId -> openSpecies(speciesId) },
                    onEditSighting = { sightingId ->
                        navController.navigate(Routes.editSighting(sightingId))
                    },
                )
            }
            composable(Routes.MORE) {
                MoreScreen(
                    onNavigateToCatalog = {
                        navController.navigate(Routes.MORE_CATALOG)
                    },
                    onNavigateToSettings = {
                        navController.navigate(Routes.MORE_SETTINGS)
                    },
                    onNavigateToAbout = {
                        navController.navigate(Routes.MORE_ABOUT)
                    },
                    onNavigateToExport = {
                        navController.navigate(Routes.MORE_EXPORT)
                    },
                    onNavigateToImport = {
                        navController.navigate(Routes.MORE_IMPORT)
                    },
                    onNavigateToUpdate = {
                        navController.navigate(Routes.MORE_UPDATE)
                    },
                )
            }
            composable(Routes.MORE_UPDATE) {
                AppUpdateScreen(
                    onNavigateBack = { navController.popBackStack() },
                )
            }
            composable(Routes.MORE_SETTINGS) {
                SettingsScreen(
                    onNavigateBack = { navController.popBackStack() },
                )
            }
            composable(Routes.MORE_ABOUT) {
                AboutScreen(
                    onNavigateBack = { navController.popBackStack() },
                    onOpenPrivacy = { navController.navigate(Routes.MORE_PRIVACY) },
                )
            }
            composable(Routes.MORE_PRIVACY) {
                com.wingmark.app.ui.more.PrivacyScreen(
                    onNavigateBack = { navController.popBackStack() },
                )
            }
            composable(Routes.MORE_EXPORT) {
                ExportBackupScreen(
                    onNavigateBack = { navController.popBackStack() },
                )
            }
            composable(Routes.MORE_IMPORT) {
                ImportBackupScreen(
                    onNavigateBack = { navController.popBackStack() },
                )
            }
            composable(Routes.MORE_CATALOG) {
                CatalogPackScreen(
                    onNavigateBack = { navController.popBackStack() },
                )
            }
        }
    }
}
