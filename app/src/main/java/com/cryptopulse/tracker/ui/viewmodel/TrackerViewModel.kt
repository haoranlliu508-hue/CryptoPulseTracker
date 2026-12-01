package com.cryptopulse.tracker.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cryptopulse.tracker.data.model.CoinDashboardState
import com.cryptopulse.tracker.data.repository.CryptoRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class TrackerViewModel(
    private val repository: CryptoRepository = CryptoRepository()
) : ViewModel() {

    private val _state = MutableStateFlow(CoinDashboardState(isLoading = true))
    val state: StateFlow<CoinDashboardState> = _state.asStateFlow()

    private val _pollingIntervalSec = MutableStateFlow(5)
    val pollingIntervalSec: StateFlow<Int> = _pollingIntervalSec.asStateFlow()

    private var pollingJob: Job? = null

    init {
        startPolling()
    }

    fun selectSymbol(symbol: String) {
        val clean = symbol.trim().uppercase()
        if (clean.isEmpty()) return
        _state.update { it.copy(symbol = clean, isLoading = true) }
        refreshNow()
    }

    fun selectPeriod(period: String) {
        _state.update { it.copy(period = period, isLoading = true) }
        refreshNow()
    }

    fun setPollingInterval(seconds: Int) {
        _pollingIntervalSec.value = seconds
        startPolling()
    }

    fun refreshNow() {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true) }
            val current = _state.value
            val result = repository.fetchCoinDashboard(current.symbol, current.period)
            _state.value = result
        }
    }

    private fun startPolling() {
        pollingJob?.cancel()
        pollingJob = viewModelScope.launch {
            while (isActive) {
                val current = _state.value
                val result = repository.fetchCoinDashboard(current.symbol, current.period)
                _state.value = result
                val interval = _pollingIntervalSec.value
                if (interval <= 0) break
                delay(interval * 1000L)
            }
        }
    }
}
