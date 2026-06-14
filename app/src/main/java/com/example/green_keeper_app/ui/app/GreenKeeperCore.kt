package com.example.green_keeper_app.ui.app

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.green_keeper_app.BuildConfig
import com.google.gson.annotations.SerializedName
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

data class LoginRequest(
    val email: String,
    val password: String
)

data class LoginResponse(
    val token: String,
    val user: UserDto
)

data class UserDto(
    val userId: Long,
    val email: String,
    val fullName: String?,
    val role: String?,
    val language: String?,
    val timeZone: String?
)

data class DashboardGreenhouseDto(
    val greenhouseId: Long,
    val name: String,
    val createdAt: String?,
    val deviceCount: Int,
    val sensorCount: Int,
    val unreadAlerts: Int,
    val status: GreenhouseStatus
)

data class GreenhouseStateDto(
    val greenhouseId: Long,
    val name: String,
    val description: String?,
    val status: GreenhouseStatus,
    val createdAt: String?,
    val devices: List<DeviceDto> = emptyList(),
    val sensors: List<SensorDto> = emptyList(),
    val unreadAlertsCount: Int = 0
)

data class DeviceDto(
    val deviceId: Long,
    val deviceIdentifier: String,
    val isActive: Boolean
)

data class SensorDto(
    val sensorId: Long,
    val deviceId: Long,
    val name: String,
    val type: SensorType,
    val unit: String,
    val latestValue: Double?,
    val measuredAt: String?,
    val thresholdMin: Double?,
    val thresholdMax: Double?,
    val status: SensorStatus
)

data class AlertDto(
    @SerializedName("alert_id") val alertId: Long,
    @SerializedName("sensor_id") val sensorId: Long,
    @SerializedName("greenhouse_id") val greenhouseId: Long,
    @SerializedName("user_id") val userId: Long,
    val value: Double,
    @SerializedName("threshold_min") val thresholdMin: Double?,
    @SerializedName("threshold_max") val thresholdMax: Double?,
    val status: AlertStatus,
    @SerializedName("created_at") val createdAt: String
)

data class MeasurementDto(
    @SerializedName("measurement_id") val measurementId: Long,
    @SerializedName("sensor_id") val sensorId: Long,
    val value: Double,
    @SerializedName("measured_at") val measuredAt: String
)

enum class GreenhouseStatus {
    OK,
    ALERT,
    NO_DATA
}

enum class SensorStatus {
    OK,
    ALERT,
    NO_DATA
}

enum class AlertStatus {
    NEW,
    READ
}

enum class SensorType {
    AIR_TEMPERATURE,
    AIR_HUMIDITY,
    SOIL_MOISTURE,
    SOIL_TEMPERATURE,
    LIGHT,
    CO2
}

private val Context.authDataStore by preferencesDataStore(name = "auth")

class AuthTokenStore(context: Context) {
    private val dataStore = context.authDataStore

    val token: Flow<String?> = dataStore.data.map { preferences ->
        preferences[TOKEN_KEY]
    }

    val user: Flow<UserDto?> = dataStore.data.map { preferences ->
        val email = preferences[USER_EMAIL_KEY] ?: return@map null
        UserDto(
            userId = preferences[USER_ID_KEY]?.toLongOrNull() ?: 0L,
            email = email,
            fullName = preferences[USER_FULL_NAME_KEY],
            role = preferences[USER_ROLE_KEY],
            language = preferences[USER_LANGUAGE_KEY],
            timeZone = preferences[USER_TIME_ZONE_KEY]
        )
    }

    suspend fun saveAuth(token: String, user: UserDto) {
        dataStore.edit { preferences ->
            preferences[TOKEN_KEY] = token
            preferences[USER_ID_KEY] = user.userId.toString()
            preferences[USER_EMAIL_KEY] = user.email
            user.fullName?.let { preferences[USER_FULL_NAME_KEY] = it }
            user.role?.let { preferences[USER_ROLE_KEY] = it }
            user.language?.let { preferences[USER_LANGUAGE_KEY] = it }
            user.timeZone?.let { preferences[USER_TIME_ZONE_KEY] = it }
        }
    }

    suspend fun clearToken() {
        dataStore.edit { preferences ->
            preferences.remove(TOKEN_KEY)
            preferences.remove(USER_ID_KEY)
            preferences.remove(USER_EMAIL_KEY)
            preferences.remove(USER_FULL_NAME_KEY)
            preferences.remove(USER_ROLE_KEY)
            preferences.remove(USER_LANGUAGE_KEY)
            preferences.remove(USER_TIME_ZONE_KEY)
        }
    }

    private companion object {
        val TOKEN_KEY = stringPreferencesKey("jwt_token")
        val USER_ID_KEY = stringPreferencesKey("user_id")
        val USER_EMAIL_KEY = stringPreferencesKey("user_email")
        val USER_FULL_NAME_KEY = stringPreferencesKey("user_full_name")
        val USER_ROLE_KEY = stringPreferencesKey("user_role")
        val USER_LANGUAGE_KEY = stringPreferencesKey("user_language")
        val USER_TIME_ZONE_KEY = stringPreferencesKey("user_time_zone")
    }
}

interface GreenKeeperApi {
    @POST("api/auth/login")
    suspend fun login(@Body request: LoginRequest): LoginResponse

    @GET("api/dashboard")
    suspend fun getDashboard(): List<DashboardGreenhouseDto>

    @GET("api/greenhouses/{id}/state")
    suspend fun getGreenhouseState(@Path("id") greenhouseId: Long): GreenhouseStateDto

    @GET("api/alerts")
    suspend fun getAlerts(
        @Query("status") status: AlertStatus? = null,
        @Query("greenhouseId") greenhouseId: Long? = null,
        @Query("sensorId") sensorId: Long? = null
    ): List<AlertDto>

    @PATCH("api/alerts/{id}/read")
    suspend fun markAlertRead(@Path("id") alertId: Long): AlertDto

    @GET("api/sensors/{id}/measurements")
    suspend fun getSensorMeasurements(
        @Path("id") sensorId: Long,
        @Query("from") from: String? = null,
        @Query("to") to: String? = null
    ): List<MeasurementDto>
}

object ApiClient {
    fun create(tokenStore: AuthTokenStore): GreenKeeperApi {
        val logging = HttpLoggingInterceptor().apply {
            level = if (BuildConfig.DEBUG) {
                HttpLoggingInterceptor.Level.BASIC
            } else {
                HttpLoggingInterceptor.Level.NONE
            }
        }

        val okHttp = OkHttpClient.Builder()
            .addInterceptor { chain ->
                val token = runBlocking { tokenStore.token.first() }
                val requestBuilder = chain.request().newBuilder()
                if (!token.isNullOrBlank()) {
                    requestBuilder.header("Authorization", "Bearer $token")
                }
                chain.proceed(requestBuilder.build())
            }
            .addInterceptor(logging)
            .build()

        return Retrofit.Builder()
            .baseUrl(BuildConfig.API_BASE_URL)
            .client(okHttp)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(GreenKeeperApi::class.java)
    }
}

class GreenKeeperRepository(
    private val api: GreenKeeperApi,
    private val tokenStore: AuthTokenStore
) {
    val token = tokenStore.token
    val user = tokenStore.user

    suspend fun login(email: String, password: String): UserDto {
        val response = api.login(LoginRequest(email = email, password = password))
        tokenStore.saveAuth(response.token, response.user)
        return response.user
    }

    suspend fun logout() {
        tokenStore.clearToken()
    }

    suspend fun loadGreenhouses() = api.getDashboard()

    suspend fun loadGreenhouseState(greenhouseId: Long) = api.getGreenhouseState(greenhouseId)

    suspend fun loadAlerts(status: AlertStatus? = null) = api.getAlerts(status = status)

    suspend fun markAlertRead(alertId: Long) = api.markAlertRead(alertId)

    suspend fun loadMeasurements(sensorId: Long) = api.getSensorMeasurements(sensorId)
}
