package com.example.green_keeper_app.ui.app

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class AppScreen {
    LOGIN,
    GREENHOUSES,
    DETAILS,
    ALERTS,
    HISTORY,
    PROFILE
}

data class MainUiState(
    val screen: AppScreen = AppScreen.LOGIN,
    val isAuthorized: Boolean = false,
    val isLoading: Boolean = false,
    val error: String? = null,
    val greenhouses: List<DashboardGreenhouseDto> = emptyList(),
    val selectedGreenhouse: GreenhouseStateDto? = null,
    val alerts: List<AlertDto> = emptyList(),
    val alertSensors: Map<Long, SensorDto> = emptyMap(),
    val selectedSensor: SensorDto? = null,
    val measurements: List<MeasurementDto> = emptyList(),
    val user: UserDto? = null
)

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val tokenStore = AuthTokenStore(application.applicationContext)
    private val repository = GreenKeeperRepository(ApiClient.create(tokenStore), tokenStore)

    private val _uiState = MutableStateFlow(MainUiState())
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            repository.token.collect { token ->
                val authorized = !token.isNullOrBlank()
                _uiState.update {
                    it.copy(
                        isAuthorized = authorized,
                        screen = if (authorized && it.screen == AppScreen.LOGIN) {
                            AppScreen.GREENHOUSES
                        } else if (!authorized) {
                            AppScreen.LOGIN
                        } else {
                            it.screen
                        }
                    )
                }
                if (authorized && _uiState.value.greenhouses.isEmpty()) {
                    loadGreenhouses()
                }
            }
        }
        viewModelScope.launch {
            repository.user.collect { user ->
                _uiState.update { it.copy(user = user) }
            }
        }
    }

    fun login(email: String, password: String) {
        launchRequest {
            val user = repository.login(email.trim(), password)
            loadGreenhousesInternal()
            _uiState.update { it.copy(screen = AppScreen.GREENHOUSES, user = user) }
        }
    }

    fun logout() {
        viewModelScope.launch {
            repository.logout()
            _uiState.value = MainUiState()
        }
    }

    fun loadGreenhouses() {
        launchRequest {
            loadGreenhousesInternal()
            _uiState.update { it.copy(screen = AppScreen.GREENHOUSES) }
        }
    }

    fun openGreenhouse(greenhouseId: Long) {
        launchRequest {
            val state = repository.loadGreenhouseState(greenhouseId)
            _uiState.update {
                it.copy(
                    screen = AppScreen.DETAILS,
                    selectedGreenhouse = state,
                    selectedSensor = state.sensors.firstOrNull()
                )
            }
        }
    }

    fun refreshSelectedGreenhouse() {
        val greenhouseId = _uiState.value.selectedGreenhouse?.greenhouseId ?: return
        openGreenhouse(greenhouseId)
    }

    fun loadAlerts() {
        launchRequest {
            val alerts = loadAlertsWithSensors()
            _uiState.update {
                it.copy(
                    screen = AppScreen.ALERTS,
                    alerts = alerts.first,
                    alertSensors = alerts.second
                )
            }
        }
    }

    fun openProfile() {
        _uiState.update { it.copy(screen = AppScreen.PROFILE) }
    }

    fun markAlertRead(alertId: Long) {
        launchRequest {
            repository.markAlertRead(alertId)
            val alerts = loadAlertsWithSensors()
            _uiState.update { it.copy(alerts = alerts.first, alertSensors = alerts.second) }
        }
    }

    fun openHistory(sensor: SensorDto? = _uiState.value.selectedSensor) {
        if (sensor == null) {
            _uiState.update {
                it.copy(screen = AppScreen.HISTORY, measurements = emptyList(), selectedSensor = null)
            }
            return
        }
        launchRequest {
            _uiState.update {
                it.copy(
                    screen = AppScreen.HISTORY,
                    selectedSensor = sensor,
                    measurements = repository.loadMeasurements(sensor.sensorId)
                        .sortedByDescending { measurement -> measurement.measuredAt }
                )
            }
        }
    }

    fun backFromHistory() {
        _uiState.update {
            it.copy(screen = if (it.selectedGreenhouse != null) AppScreen.DETAILS else AppScreen.GREENHOUSES)
        }
    }

    fun clearError() {
        _uiState.update { it.copy(error = null) }
    }

    private suspend fun loadGreenhousesInternal() {
        _uiState.update { it.copy(greenhouses = repository.loadGreenhouses()) }
    }

    private suspend fun loadAlertsWithSensors(): Pair<List<AlertDto>, Map<Long, SensorDto>> {
        val alerts = repository.loadAlerts()
            .sortedWith(
                compareBy<AlertDto> { if (it.status == AlertStatus.NEW) 0 else 1 }
                    .thenByDescending { it.createdAt }
            )

        val sensors = alerts
            .map { it.greenhouseId }
            .distinct()
            .mapNotNull { greenhouseId ->
                runCatching { repository.loadGreenhouseState(greenhouseId) }.getOrNull()
            }
            .flatMap { it.sensors }
            .associateBy { it.sensorId }

        return alerts to sensors
    }

    private fun launchRequest(block: suspend () -> Unit) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            runCatching { block() }
                .onFailure { throwable ->
                    _uiState.update { it.copy(error = throwable.message ?: "Request failed") }
                }
            _uiState.update { it.copy(isLoading = false) }
        }
    }
}
