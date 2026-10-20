package com.wingmark.app.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wingmark.app.navigation.WingmarkNavHost
import com.wingmark.app.ui.components.WingmarkLoadingIndicator
import com.wingmark.app.ui.onboarding.FirstRunWizardScreen

@Composable
fun AppRoot(
    modifier: Modifier = Modifier,
    viewModel: AppRootViewModel = hiltViewModel(),
) {
    val firstRunCompleted by viewModel.firstRunCompleted.collectAsStateWithLifecycle()

    when (firstRunCompleted) {
        null ->
            Box(
                modifier = modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                WingmarkLoadingIndicator()
            }
        false ->
            FirstRunWizardScreen(modifier = modifier)
        true ->
            WingmarkNavHost(modifier = modifier)
    }
}
