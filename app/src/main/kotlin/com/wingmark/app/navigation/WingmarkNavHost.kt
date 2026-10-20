package com.wingmark.app.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.Search
import com.wingmark.app.ui.components.WingmarkAppScaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import com.wingmark.app.ui.components.WingmarkBottomBar
import com.wingmark.app.ui.components.WingmarkBottomBarDestination
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import androidx.navigation.navigation
import com.wingmark.app.ui.more.AboutScreen
import com.wingmark.app.ui.more.CatalogPackScreen
import com.wingmark.app.ui.more.ExportBackupScreen
import com.wingmark.app.ui.more.ImportBackupScreen
import com.wingmark.app.ui.more.MoreScreen
import com.wingmark.app.ui.more.SettingsScreen
import com.wingmark.app.ui.identify.SpeciesSearchScreen
import com.wingmark.app.ui.identify.manual.ManualWizardScreen
import com.wingmark.app.ui.identify.sound.SoundRecordScreen
import com.wingmark.app.ui.identify.sound.SoundResultsScreen
import com.wingmark.app.ui.library.LifeListScreen
import com.wingmark.app.ui.library.SightingDetailScreen
import com.wingmark.app.ui.library.SpeciesDetailScreen
import com.wingmark.app.ui.sighting.LogSightingScreen

private val topLevelDestinations =
    listOf(
        WingmarkBottomBarDestination(
            route = Routes.IDENTIFY,
            title = "Найти",
            icon = Icons.Outlined.Search,
            selectedIcon = Icons.Filled.Search,
        ),
        WingmarkBottomBarDestination(
            route = Routes.LIBRARY,
            title = "Журнал",
            icon = Icons.Outlined.MenuBook,
            selectedIcon = Icons.Filled.MenuBook,
        ),
        WingmarkBottomBarDestination(
            route = Routes.MORE,
            title = "Ещё",
            icon = Icons.Outlined.MoreHoriz,
            selectedIcon = Icons.Filled.MoreHoriz,
        ),
    )

@Composable
fun WingmarkNavHost(modifier: Modifier = Modifier) {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination

    val selectedTopLevelRoute =
        topLevelDestinations
            .firstOrNull { destination ->
                currentDestination?.hierarchy?.any { it.route == destination.route } == true
            }
            ?.route

    WingmarkAppScaffold(
        modifier = modifier,
        showBottomBar = selectedTopLevelRoute != null,
        bottomBar = {
            WingmarkBottomBar(
                destinations = topLevelDestinations,
                selectedRoute = selectedTopLevelRoute ?: Routes.IDENTIFY,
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
            startDestination = Routes.IDENTIFY,
            modifier = contentModifier,
        ) {
            navigation(
                startDestination = Routes.IDENTIFY_SEARCH,
                route = Routes.IDENTIFY,
            ) {
                composable(Routes.IDENTIFY_SEARCH) {
                    SpeciesSearchScreen(
                        onNavigateToSoundRecord = {
                            navController.navigate(Routes.SOUND_RECORD)
                        },
                        onNavigateToManualWizard = {
                            navController.navigate(Routes.MANUAL_WIZARD)
                        },
                        onSpeciesClick = { speciesId ->
                            navController.navigate(Routes.identifyLogSighting(speciesId))
                        },
                    )
                }
                composable(
                    route = Routes.IDENTIFY_LOG_SIGHTING,
                    arguments =
                        listOf(
                            navArgument("speciesId") { type = NavType.StringType },
                        ),
                ) {
                    LogSightingScreen(
                        onNavigateBack = { navController.popBackStack() },
                        onSaved = { navController.popBackStack() },
                    )
                }
                composable(Routes.MANUAL_WIZARD) {
                    ManualWizardScreen(
                        onNavigateBack = { navController.popBackStack() },
                        onNavigateToNameSearch = {
                            navController.popBackStack(
                                route = Routes.IDENTIFY_SEARCH,
                                inclusive = false,
                            )
                        },
                        onSpeciesClick = { speciesId ->
                            navController.navigate(Routes.identifyLogSighting(speciesId))
                        },
                    )
                }
                composable(Routes.SOUND_RECORD) {
                    SoundRecordScreen(
                        onNavigateBack = { navController.popBackStack() },
                        onNavigateToResults = {
                            navController.navigate(Routes.SOUND_RESULTS)
                        },
                        onNavigateToManualSearch = {
                            navController.popBackStack(
                                route = Routes.IDENTIFY_SEARCH,
                                inclusive = false,
                            )
                        },
                    )
                }
                composable(Routes.SOUND_RESULTS) {
                    SoundResultsScreen(
                        onNavigateBack = { navController.popBackStack() },
                        onNavigateToSpeciesDetail = { speciesId ->
                            navController.navigate(Routes.speciesDetail(speciesId))
                        },
                        onNavigateToManualWizard = {
                            navController.navigate(Routes.MANUAL_WIZARD)
                        },
                        onNavigateToManualSearch = {
                            navController.popBackStack(
                                route = Routes.IDENTIFY_SEARCH,
                                inclusive = false,
                            )
                        },
                        onSavedToJournal = {
                            navController.popBackStack(
                                route = Routes.IDENTIFY_SEARCH,
                                inclusive = false,
                            )
                        },
                    )
                }
            }
            composable(Routes.LIBRARY) {
                LifeListScreen(
                    onNavigateToIdentify = {
                        navController.navigate(Routes.IDENTIFY) {
                            popUpTo(navController.graph.findStartDestination().id) {
                                saveState = true
                            }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                    onSpeciesClick = { speciesId ->
                        navController.navigate(Routes.speciesDetail(speciesId))
                    },
                )
            }
            composable(
                route = Routes.SPECIES_DETAIL,
                arguments =
                    listOf(
                        navArgument("speciesId") { type = NavType.StringType },
                    ),
            ) {
                SpeciesDetailScreen(
                    onNavigateBack = { navController.popBackStack() },
                    onSightingClick = { sightingId ->
                        navController.navigate(Routes.sightingDetail(sightingId))
                    },
                )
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
