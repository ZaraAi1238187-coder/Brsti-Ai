package com.example.data

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Shared real-time state bus connecting Zara's voice commands to BOTH the in-app Orbit Launcher
 * and the real Android HOME Galaxy Launcher Activity.
 */
object ZaraOrbitStateBus {
    private val _isOrbitRotating = MutableStateFlow(true)
    val isOrbitRotating: StateFlow<Boolean> = _isOrbitRotating.asStateFlow()

    private val _areOrbitIconsVisible = MutableStateFlow(true)
    val areOrbitIconsVisible: StateFlow<Boolean> = _areOrbitIconsVisible.asStateFlow()

    private val _currentPage = MutableStateFlow(0)
    val currentPage: StateFlow<Int> = _currentPage.asStateFlow()

    fun setOrbitRotating(rotating: Boolean) {
        _isOrbitRotating.value = rotating
    }

    fun setOrbitIconsVisible(visible: Boolean) {
        _areOrbitIconsVisible.value = visible
    }

    fun setCurrentPage(page: Int) {
        _currentPage.value = page.coerceAtLeast(0)
    }

    fun nextPage(totalPages: Int) {
        if (totalPages <= 1) return
        _currentPage.value = (_currentPage.value + 1) % totalPages
    }

    fun previousPage(totalPages: Int) {
        if (totalPages <= 1) return
        _currentPage.value = (_currentPage.value - 1 + totalPages) % totalPages
    }
}
