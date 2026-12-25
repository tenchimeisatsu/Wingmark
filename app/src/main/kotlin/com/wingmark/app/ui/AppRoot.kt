package com.wingmark.app.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wingmark.app.navigation.WingmarkNavHost
import com.wingmark.app.ui.components.CatalogLoadStatus
import com.wingmark.app.ui.onboarding.FirstRunWizardScreen

@Composable
fun AppRoot(
    modifier: Modifier = Modifier,
    viewModel: AppRootViewModel = hiltViewModel(),
) {
    val firstRunCompleted by viewModel.firstRunCompleted.collectAsStateWithLifecycle()
    val openCatalogAfterFirstRun by viewModel.openCatalogAfterFirstRun.collectAsStateWithLifecycle()

    when (firstRunCompleted) {
        null ->
            Box(
                modifier = modifier.fillMaxSize().padding(24.dp),
                contentAlignment = Alignment.Center,
            ) {
                CatalogLoadStatus(
                    stage = "Открываем справочник птиц",
                    detail = "",
                    progress = null,
                )
            }
        false ->
            FirstRunWizardScreen(
                modifier = modifier,
                onOpenCatalog = viewModel::markOpenCatalogAfterFirstRun,
            )
        true ->
            WingmarkNavHost(
                modifier = modifier,
                startOnCatalog = openCatalogAfterFirstRun,
                onStartOnCatalogConsumed = viewModel::consumeOpenCatalogAfterFirstRun,
            )
    }
}
