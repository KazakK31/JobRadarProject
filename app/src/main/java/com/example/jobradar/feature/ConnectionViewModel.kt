package com.example.jobradar.feature

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.jobradar.data.network.NetworkMonitor
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

/** Есть ли сеть. Нужен навигации, чтобы показать полоску «Офлайн-режим». */
class ConnectionViewModel(monitor: NetworkMonitor) : ViewModel() {
    val isOnline: StateFlow<Boolean> =
        monitor.isOnline.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), true)
}
