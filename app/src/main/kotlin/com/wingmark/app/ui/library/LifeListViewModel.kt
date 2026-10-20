package com.wingmark.app.ui.library

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wingmark.app.domain.usecase.GetLifeListUseCase
import com.wingmark.core.model.LifeListEntry
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

@HiltViewModel
class LifeListViewModel
    @Inject
    constructor(
        getLifeListUseCase: GetLifeListUseCase,
    ) : ViewModel() {
        val entries: StateFlow<List<LifeListEntry>> =
            getLifeListUseCase()
                .stateIn(
                    scope = viewModelScope,
                    started = SharingStarted.WhileSubscribed(5_000),
                    initialValue = emptyList(),
                )
    }
