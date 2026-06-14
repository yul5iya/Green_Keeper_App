package com.example.green_keeper_app.ui.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel

@Composable
fun GreenKeeperApp(viewModel: MainViewModel = viewModel()) {
    val state by viewModel.uiState.collectAsState()

    if (state.error != null) {
        AlertDialog(
            onDismissRequest = viewModel::clearError,
            confirmButton = {
                TextButton(onClick = viewModel::clearError) {
                    Text("OK")
                }
            },
            title = { Text("Помилка") },
            text = { Text(state.error.orEmpty()) }
        )
    }

    if (!state.isAuthorized || state.screen == AppScreen.LOGIN) {
        LoginScreen(
            isLoading = state.isLoading,
            onLogin = viewModel::login
        )
        return
    }

    GreenKeeperScaffold(
        state = state,
        onGreenhouses = viewModel::loadGreenhouses,
        onAlerts = viewModel::loadAlerts,
        onProfile = viewModel::openProfile,
        content = { padding ->
            Surface(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
            ) {
                when (state.screen) {
                    AppScreen.GREENHOUSES -> GreenhouseListScreen(
                        state = state,
                        onRefresh = viewModel::loadGreenhouses,
                        onOpen = viewModel::openGreenhouse
                    )

                    AppScreen.DETAILS -> GreenhouseDetailsScreen(
                        state = state,
                        onRefresh = viewModel::refreshSelectedGreenhouse,
                        onOpenHistory = viewModel::openHistory
                    )

                    AppScreen.ALERTS -> NotificationsScreen(
                        state = state,
                        onRefresh = viewModel::loadAlerts,
                        onMarkRead = viewModel::markAlertRead
                    )

                    AppScreen.HISTORY -> HistoryScreen(state = state, onBack = viewModel::backFromHistory)
                    AppScreen.PROFILE -> ProfileScreen(state = state, onLogout = viewModel::logout)
                    AppScreen.LOGIN -> Unit
                }
            }
        }
    )
}

@Composable
private fun LoginScreen(
    isLoading: Boolean,
    onLogin: (String, String) -> Unit
) {
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }

    Surface(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = "GreenKeeper",
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Контроль мікроклімату теплиць",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(28.dp))
            OutlinedTextField(
                value = email,
                onValueChange = { email = it },
                label = { Text("Email") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(12.dp))
            OutlinedTextField(
                value = password,
                onValueChange = { password = it },
                label = { Text("Пароль") },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(20.dp))
            Button(
                onClick = { onLogin(email, password) },
                enabled = !isLoading && email.isNotBlank() && password.isNotBlank(),
                modifier = Modifier.fillMaxWidth()
            ) {
                if (isLoading) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                } else {
                    Text("Увійти")
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun GreenKeeperScaffold(
    state: MainUiState,
    onGreenhouses: () -> Unit,
    onAlerts: () -> Unit,
    onProfile: () -> Unit,
    content: @Composable (PaddingValues) -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(titleFor(state.screen)) }
            )
        },
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    selected = state.screen == AppScreen.GREENHOUSES || state.screen == AppScreen.DETAILS,
                    onClick = onGreenhouses,
                    label = { Text("Теплиці") },
                    icon = { Icon(Icons.Default.Home, contentDescription = "Теплиці") }
                )
                NavigationBarItem(
                    selected = state.screen == AppScreen.ALERTS,
                    onClick = onAlerts,
                    label = { Text("Сповіщення") },
                    icon = { Icon(Icons.Default.Notifications, contentDescription = "Сповіщення") }
                )
                NavigationBarItem(
                    selected = state.screen == AppScreen.PROFILE,
                    onClick = onProfile,
                    label = { Text("Профіль") },
                    icon = { Icon(Icons.Default.Person, contentDescription = "Профіль") }
                )
            }
        },
        content = content
    )
}

@Composable
private fun GreenhouseListScreen(
    state: MainUiState,
    onRefresh: () -> Unit,
    onOpen: (Long) -> Unit
) {
    ScreenColumn {
        ToolbarRow(title = "Теплиці", isLoading = state.isLoading, onRefresh = onRefresh)
        LoadingLine(state.isLoading)
        if (state.greenhouses.isEmpty() && !state.isLoading) {
            EmptyGreenhousesState()
        }
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(state.greenhouses, key = { it.greenhouseId }) { greenhouse ->
                GreenhouseCard(greenhouse = greenhouse, onOpen = { onOpen(greenhouse.greenhouseId) })
            }
        }
    }
}

@Composable
private fun GreenhouseDetailsScreen(
    state: MainUiState,
    onRefresh: () -> Unit,
    onOpenHistory: (SensorDto) -> Unit
) {
    val greenhouse = state.selectedGreenhouse
    ScreenColumn {
        RefreshRow(isLoading = state.isLoading, onRefresh = onRefresh)
        LoadingLine(state.isLoading)
        if (greenhouse == null) {
            EmptyText("Теплицю не вибрано")
            return@ScreenColumn
        }
        GreenhouseHeader(greenhouse)
        Text("Останні показники датчиків", style = MaterialTheme.typography.titleMedium)
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(greenhouse.sensors, key = { it.sensorId }) { sensor ->
                SensorCard(sensor = sensor, onOpenHistory = { onOpenHistory(sensor) })
            }
        }
    }
}

@Composable
private fun NotificationsScreen(
    state: MainUiState,
    onRefresh: () -> Unit,
    onMarkRead: (Long) -> Unit
) {
    ScreenColumn {
        RefreshRow(isLoading = state.isLoading, onRefresh = onRefresh)
        LoadingLine(state.isLoading)
        if (state.alerts.isEmpty() && !state.isLoading) {
            EmptyText("Сповіщень немає")
        }
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(state.alerts, key = { it.alertId }) { alert ->
                AlertCard(
                    alert = alert,
                    sensor = state.alertSensors[alert.sensorId],
                    onMarkRead = { onMarkRead(alert.alertId) }
                )
            }
        }
    }
}

@Composable
private fun HistoryScreen(state: MainUiState, onBack: () -> Unit) {
    ScreenColumn {
        val sensor = state.selectedSensor
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onBack) {
                Text("Назад")
            }
            Text("Історія", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
        }
        LoadingLine(state.isLoading)
        if (sensor == null) {
            EmptyText("Відкрийте деталі теплиці та виберіть датчик")
            return@ScreenColumn
        }
        state.selectedGreenhouse?.let { greenhouse ->
            Text(greenhouse.name.toGreenhouseTitle(), style = MaterialTheme.typography.titleMedium)
        }
        Text(
            text = "${sensor.sensorFullName()} (${sensor.unit.displayUnit()})",
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (state.measurements.isEmpty() && !state.isLoading) {
            EmptyText("Історія вимірювань відсутня")
        }
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(state.measurements, key = { it.measurementId }) { measurement ->
                MeasurementRow(measurement, sensor.unit.displayUnit())
            }
        }
    }
}

@Composable
private fun ProfileScreen(
    state: MainUiState,
    onLogout: () -> Unit
) {
    val user = state.user
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("Дані користувача", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
        Spacer(modifier = Modifier.height(16.dp))
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(8.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = user?.fullName?.takeIf { it.isNotBlank() } ?: "Користувач",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                ProfileLine(label = "Email", value = user?.email ?: "немає даних")
                ProfileLine(label = "Мова", value = user?.language.toLanguageDisplay())
                ProfileLine(label = "Часовий пояс", value = user?.timeZone ?: "немає даних")
            }
        }
        Spacer(modifier = Modifier.weight(1f))
        Button(onClick = onLogout, modifier = Modifier.fillMaxWidth()) {
            Text("Вийти з акаунта")
        }
    }
}

@Composable
private fun ProfileLine(label: String, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(label, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun ToolbarRow(
    title: String,
    isLoading: Boolean,
    onRefresh: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
        OutlinedButton(onClick = onRefresh, enabled = !isLoading) {
            Text("Оновити")
        }
    }
}

@Composable
private fun RefreshRow(
    isLoading: Boolean,
    onRefresh: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.End,
        verticalAlignment = Alignment.CenterVertically
    ) {
        OutlinedButton(onClick = onRefresh, enabled = !isLoading) {
            Text("Оновити")
        }
    }
}

@Composable
private fun ScreenColumn(content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        content = content
    )
}

@Composable
private fun GreenhouseCard(greenhouse: DashboardGreenhouseDto, onOpen: () -> Unit) {
    Card(
        onClick = onOpen,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.cardColors(containerColor = greenhouseCardColor()),
        elevation = CardDefaults.cardElevation(
            defaultElevation = 1.dp,
            pressedElevation = 4.dp
        )
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    greenhouse.name.toGreenhouseTitle(),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f)
                )
                StatusText(greenhouse.status)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Text("Пристроїв: ${greenhouse.deviceCount}")
                Text("Непрочитаних: ${greenhouse.unreadAlerts}")
            }
        }
    }
}

@Composable
private fun GreenhouseHeader(greenhouse: GreenhouseStateDto) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    greenhouse.name.toGreenhouseTitle(),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                StatusText(greenhouse.status)
            }
            if (!greenhouse.description.isNullOrBlank()) {
                Text("Опис: ${greenhouse.description}")
            }
            HorizontalDivider()
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Text("Пристроїв: ${greenhouse.devices.size}")
                Text("Непрочитаних: ${greenhouse.unreadAlertsCount}")
            }
            Text("Оновлено: ${greenhouse.latestUpdateText()}")
        }
    }
}

@Composable
private fun SensorCard(sensor: SensorDto, onOpenHistory: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(sensor.sensorShortName(), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text(sensor.sensorFullName(), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                SensorStatusLabel(sensor.status)
            }
            Text(
                text = "${sensor.latestValue?.formatNumber() ?: "немає даних"} ${sensor.unit.displayUnit()}",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            Text("Поріг: ${sensor.thresholdMin?.formatNumber() ?: "-"}–${sensor.thresholdMax?.formatNumber() ?: "-"} ${sensor.unit.displayUnit()}")
            Text("Виміряно: ${sensor.measuredAt.toDisplayDate()}")
            OutlinedButton(onClick = onOpenHistory) {
                Text("Історія")
            }
        }
    }
}

@Composable
private fun AlertCard(
    alert: AlertDto,
    sensor: SensorDto?,
    onMarkRead: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.cardColors(containerColor = alertCardContainerColor(alert.status)),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Теплиця #${alert.greenhouseId}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text(
                    text = alert.status.statusLabel(),
                    color = if (alert.status == AlertStatus.NEW) Color(0xFFB3261E) else MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Text("Датчик #${alert.sensorId}: ${sensor?.alertTypeLabel() ?: "тип невідомий"}")
            Text("Значення: ${alert.value.formatNumber()}${sensor?.unit?.displayUnit()?.let { " $it" } ?: ""}")
            Text("Поріг: ${alert.thresholdMin?.formatNumber() ?: "-"}–${alert.thresholdMax?.formatNumber() ?: "-"}${sensor?.unit?.displayUnit()?.let { " $it" } ?: ""}")
            Text("Дата: ${alert.createdAt.toDisplayDate()}")
            if (alert.status == AlertStatus.NEW) {
                OutlinedButton(onClick = onMarkRead) {
                    Text("Позначити як прочитане")
                }
            }
        }
    }
}

@Composable
private fun MeasurementRow(measurement: MeasurementDto, unit: String) {
    Card(
        shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(measurement.measuredAt.toDisplayDate())
            Text("${measurement.value.formatNumber()} $unit", fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun StatusText(status: GreenhouseStatus) {
    val (label, color) = when (status) {
        GreenhouseStatus.OK -> "Норма" to Color(0xFF2E7D32)
        GreenhouseStatus.ALERT -> "Відхилення" to Color(0xFFB3261E)
        GreenhouseStatus.NO_DATA -> "Немає даних" to MaterialTheme.colorScheme.onSurfaceVariant
    }
    Text(label, color = color, fontWeight = FontWeight.SemiBold)
}

@Composable
private fun alertCardContainerColor(status: AlertStatus): Color {
    return when {
        status == AlertStatus.READ && isSystemInDarkTheme() -> Color(0xFF181818)
        status == AlertStatus.READ -> Color(0xFFF2F2F2)
        isSystemInDarkTheme() -> Color(0xFF211E14)
        else -> Color(0xFFFFFAEC)
    }
}

private fun AlertStatus.statusLabel(): String = when (this) {
    AlertStatus.NEW -> "Непрочитане"
    AlertStatus.READ -> "Прочитане"
}

@Composable
private fun SensorStatusLabel(status: SensorStatus) {
    val (label, color) = when (status) {
        SensorStatus.OK -> "Норма" to Color(0xFF2E7D32)
        SensorStatus.ALERT -> "Відхилення" to Color(0xFFB3261E)
        SensorStatus.NO_DATA -> "Немає даних" to MaterialTheme.colorScheme.onSurfaceVariant
    }
    Text(label, color = color, fontWeight = FontWeight.SemiBold)
}

private fun SensorDto.sensorShortName(): String = when (type) {
    SensorType.AIR_TEMPERATURE -> "Температура"
    SensorType.AIR_HUMIDITY -> "Вологість"
    SensorType.SOIL_MOISTURE -> "Вологість грунту"
    SensorType.SOIL_TEMPERATURE -> "Температура грунту"
    SensorType.LIGHT -> "Освітленість"
    SensorType.CO2 -> "CO₂"
}

private fun SensorDto.sensorFullName(): String = when (type) {
    SensorType.AIR_TEMPERATURE -> "Температура повітря"
    SensorType.AIR_HUMIDITY -> "Вологість повітря"
    SensorType.SOIL_MOISTURE -> "Вологість грунту"
    SensorType.SOIL_TEMPERATURE -> "Температура грунту"
    SensorType.LIGHT -> "Освітленість"
    SensorType.CO2 -> "Рівень CO₂"
}

private fun SensorDto.alertTypeLabel(): String = when (type) {
    SensorType.CO2 -> "CO₂"
    else -> sensorShortName().lowercase()
}

private fun String?.toLanguageDisplay(): String = when (this) {
    "uk" -> "Українська"
    "en" -> "English"
    "ru" -> "Російська"
    null, "" -> "немає даних"
    else -> this
}

private fun String.displayUnit(): String = when (this) {
    "C" -> "°C"
    "F" -> "°F"
    "lux" -> "лк"
    "fc" -> "fc"
    "ppm" -> "ppm"
    "%" -> "%"
    else -> this
}

@Composable
private fun greenhouseCardColor(): Color {
    return if (isSystemInDarkTheme()) Color(0xFF161F18) else Color(0xFFF4FAF4)
}

@Composable
private fun alertCardColor(): Color {
    return if (isSystemInDarkTheme()) Color(0xFF211E14) else Color(0xFFFFFAEC)
}

private fun AlertStatus.displayLabel(): String = when (this) {
    AlertStatus.NEW -> "непрочитане"
    AlertStatus.READ -> "прочитане"
}

@Composable
private fun SensorStatusText(status: SensorStatus) {
    val (label, color) = when (status) {
        SensorStatus.OK -> "OK" to Color(0xFF2E7D32)
        SensorStatus.ALERT -> "ALERT" to Color(0xFFB3261E)
        SensorStatus.NO_DATA -> "NO DATA" to MaterialTheme.colorScheme.onSurfaceVariant
    }
    Text(label, color = color, fontWeight = FontWeight.SemiBold)
}

@Composable
private fun LoadingLine(isLoading: Boolean) {
    if (isLoading) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
            Spacer(modifier = Modifier.width(8.dp))
            Text("Завантаження...")
        }
    }
}

@Composable
private fun EmptyText(text: String) {
    Text(text, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
private fun EmptyGreenhousesState() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text("Теплиці відсутні", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        Text("Додайте теплицю у web-застосунку", color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

private fun titleFor(screen: AppScreen): String = when (screen) {
    AppScreen.LOGIN -> "Вхід"
    AppScreen.GREENHOUSES -> "GreenKeeper"
    AppScreen.DETAILS -> "Деталі теплиці"
    AppScreen.ALERTS -> "Сповіщення"
    AppScreen.HISTORY -> "Історія"
    AppScreen.PROFILE -> "Профіль"
}

private fun GreenhouseStateDto.latestUpdateText(): String {
    return sensors.mapNotNull { it.measuredAt }.maxOrNull().toDisplayDate()
}

private fun String.toGreenhouseTitle(): String {
    return replace("Greenhouse", "Теплиця")
        .replace("Теплица", "Теплиця")
}

private fun SensorDto.shortDisplayName(): String = when (type.name) {
    "AIR_TEMPERATURE" -> "Температура"
    "AIR_HUMIDITY" -> "Вологість"
    "SOIL_MOISTURE" -> "Вологість грунту"
    "LIGHT", "ILLUMINANCE" -> "Освітленість"
    else -> name.localizedSensorName()
}

private fun SensorDto.displayName(): String = when (type.name) {
    "AIR_TEMPERATURE" -> "Температура повітря"
    "AIR_HUMIDITY" -> "Вологість повітря"
    "SOIL_MOISTURE" -> "Вологість грунту"
    "LIGHT", "ILLUMINANCE" -> "Освітленість"
    else -> name.localizedSensorName()
}

private fun String.localizedSensorName(): String = when (this) {
    "Air temperature" -> "Температура повітря"
    "Air humidity" -> "Вологість повітря"
    "Soil moisture" -> "Вологість грунту"
    "Light", "Illuminance" -> "Освітленість"
    else -> this
}

private fun String?.toDisplayDate(): String {
    if (this.isNullOrBlank()) return "немає даних"
    val value = this
    if (value.length >= 16 && value[4] == '-' && value[7] == '-') {
        return "${value.substring(8, 10)}.${value.substring(5, 7)}.${value.substring(0, 4)}, ${value.substring(11, 16)}"
    }
    return value
        .replace("T", " ")
        .replace(".000Z", "")
        .replace("Z", "")
}

private fun Double.formatNumber(): String {
    val asLong = toLong()
    return if (this == asLong.toDouble()) asLong.toString() else "%.1f".format(this)
}
