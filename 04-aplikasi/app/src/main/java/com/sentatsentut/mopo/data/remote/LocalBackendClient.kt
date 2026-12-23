package com.sentatsentut.mopo.data.remote

import com.sentatsentut.mopo.data.local.entity.AccountSettingsEntity
import com.sentatsentut.mopo.data.local.entity.UserHabitsEntity
import com.sentatsentut.mopo.domain.model.FoodCategory
import com.sentatsentut.mopo.domain.model.HabitEventType
import com.sentatsentut.mopo.domain.util.HabitsAggregator
import com.sentatsentut.mopo.domain.util.InputValidators
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL

data class RemoteAccountDto(
    val accountId: String,
    val username: String,
    val email: String?,
    val displayName: String,
    val createdAt: Long,
    val lastLoginAt: Long
)

data class RemoteSettingsDto(
    val languageCode: String,
    val themeMode: String,
    val defaultArea: String,
    val dailyBudgetIdr: Long,
    val monthlyBudgetIdr: Long,
    val useGps: Boolean,
    val onboardingCompleted: Boolean,
    val updatedAt: Long
)

data class RemoteHabitsDto(
    val topCategory: String?,
    val favoriteArea: String?,
    val avgMealSpendIdr: Long,
    val totalSoloDecisions: Int,
    val totalGroupDecisions: Int,
    val totalExpensesCount: Int,
    val peakMealSlot: String?,
    val categoryCountsJson: String,
    val topRestaurantId: String?,
    val topRestaurantName: String?,
    val updatedAt: Long
)

data class AuthRemotePayload(
    val token: String,
    val expiresAt: Long,
    val account: RemoteAccountDto,
    val settings: RemoteSettingsDto,
    val habits: RemoteHabitsDto
)

data class AccountMeRemotePayload(
    val account: RemoteAccountDto,
    val settings: RemoteSettingsDto,
    val habits: RemoteHabitsDto
)

data class SettingsRemotePayload(
    val account: RemoteAccountDto,
    val settings: RemoteSettingsDto
)

data class SyncRemotePayload(
    val account: RemoteAccountDto,
    val settings: RemoteSettingsDto,
    val habits: RemoteHabitsDto,
    val syncedAt: Long
)

data class HabitEventRequest(
    val clientEventId: String,
    val eventType: HabitEventType,
    val category: String?,
    val area: String?,
    val restaurantId: String?,
    val restaurantName: String?,
    val amountIdr: Long?,
    val mealSlot: String?,
    val occurredAt: Long
)

sealed class BackendCallResult<out T> {
    data class Success<T>(val data: T) : BackendCallResult<T>()
    data class ApiError(
        val httpCode: Int,
        val code: String,
        val messageId: String,
        val messageEn: String
    ) : BackendCallResult<Nothing>()
    data object Unreachable : BackendCallResult<Nothing>()
}

/**
 * Lightweight local REST client built exclusively with Android SDK HttpURLConnection + org.json.
 * ZERO Retrofit, ZERO OkHttp, ZERO Firebase, fast fail timeouts for seamless 100% offline fallback.
 */
class LocalBackendClient {

    companion object {
        private const val CONNECT_TIMEOUT_MS = 1_500
        private const val READ_TIMEOUT_MS = 2_500
    }

    suspend fun checkHealth(baseUrl: String): Boolean = withContext(Dispatchers.IO) {
        when (executeRequest(baseUrl, "GET", "/api/health", null, null)) {
            is BackendCallResult.Success -> true
            else -> false
        }
    }

    suspend fun register(
        baseUrl: String,
        username: String,
        password: String,
        displayName: String,
        email: String?,
        initialSettings: AccountSettingsEntity
    ): BackendCallResult<AuthRemotePayload> = withContext(Dispatchers.IO) {
        val body = JSONObject().apply {
            put("username", username)
            put("password", password)
            put("displayName", displayName)
            if (!email.isNullOrBlank()) put("email", email)
            put("deviceLabel", "android")
            put("initialSettings", settingsToJson(initialSettings))
        }
        mapResult(executeRequest(baseUrl, "POST", "/api/auth/register", null, body)) { data ->
            parseAuthPayload(data)
        }
    }

    suspend fun login(
        baseUrl: String,
        username: String,
        password: String
    ): BackendCallResult<AuthRemotePayload> = withContext(Dispatchers.IO) {
        val body = JSONObject().apply {
            put("username", username)
            put("password", password)
            put("deviceLabel", "android")
        }
        mapResult(executeRequest(baseUrl, "POST", "/api/auth/login", null, body)) { data ->
            parseAuthPayload(data)
        }
    }

    suspend fun logout(baseUrl: String, token: String): BackendCallResult<Boolean> =
        withContext(Dispatchers.IO) {
            mapResult(executeRequest(baseUrl, "POST", "/api/auth/logout", token, JSONObject())) { data ->
                data.optBoolean("loggedOut", true)
            }
        }

    suspend fun getMe(baseUrl: String, token: String): BackendCallResult<AccountMeRemotePayload> =
        withContext(Dispatchers.IO) {
            mapResult(executeRequest(baseUrl, "GET", "/api/account/me", token, null)) { data ->
                AccountMeRemotePayload(
                    account = parseAccount(data.getJSONObject("account")),
                    settings = parseSettings(data.getJSONObject("settings")),
                    habits = parseHabits(data.getJSONObject("habits"))
                )
            }
        }

    suspend fun updateSettings(
        baseUrl: String,
        token: String,
        displayName: String?,
        settings: AccountSettingsEntity
    ): BackendCallResult<SettingsRemotePayload> = withContext(Dispatchers.IO) {
        val body = settingsToJson(settings).apply {
            if (!displayName.isNullOrBlank()) put("displayName", displayName)
        }
        mapResult(executeRequest(baseUrl, "PUT", "/api/account/settings", token, body)) { data ->
            SettingsRemotePayload(
                account = parseAccount(data.getJSONObject("account")),
                settings = parseSettings(data.getJSONObject("settings"))
            )
        }
    }

    suspend fun postHabitEvent(
        baseUrl: String,
        token: String,
        event: HabitEventRequest
    ): BackendCallResult<RemoteHabitsDto> = withContext(Dispatchers.IO) {
        val body = JSONObject().apply {
            put("clientEventId", event.clientEventId)
            put("eventType", event.eventType.name)
            event.category?.let { put("category", it) }
            event.area?.let { put("area", it) }
            event.restaurantId?.let { put("restaurantId", it) }
            event.restaurantName?.let { put("restaurantName", it) }
            event.amountIdr?.let { put("amountIdr", it) }
            event.mealSlot?.let { put("mealSlot", it) }
            put("occurredAt", event.occurredAt)
        }
        mapResult(executeRequest(baseUrl, "POST", "/api/account/habits/event", token, body)) { data ->
            parseHabits(data.getJSONObject("habits"))
        }
    }

    suspend fun syncAccount(
        baseUrl: String,
        token: String,
        displayName: String,
        settings: AccountSettingsEntity,
        habits: UserHabitsEntity
    ): BackendCallResult<SyncRemotePayload> = withContext(Dispatchers.IO) {
        val body = JSONObject().apply {
            put("displayName", displayName)
            put("settings", settingsToJson(settings))
            put("habits", habitsToJson(habits))
            put("pendingEvents", JSONArray())
        }
        mapResult(executeRequest(baseUrl, "PUT", "/api/account/sync", token, body)) { data ->
            SyncRemotePayload(
                account = parseAccount(data.getJSONObject("account")),
                settings = parseSettings(data.getJSONObject("settings")),
                habits = parseHabits(data.getJSONObject("habits")),
                syncedAt = data.optLong("syncedAt", System.currentTimeMillis())
            )
        }
    }

    private fun executeRequest(
        baseUrl: String,
        method: String,
        path: String,
        bearerToken: String?,
        body: JSONObject?
    ): BackendCallResult<JSONObject> {
        val cleanBase = baseUrl.trim().trimEnd('/')
        if (!InputValidators.isSafeLocalBackendUrl(cleanBase)) {
            return BackendCallResult.Unreachable
        }

        var conn: HttpURLConnection? = null
        return try {
            val url = URL("$cleanBase$path")
            conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = method
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                useCaches = false
                setRequestProperty("Accept", "application/json")
                if (!bearerToken.isNullOrBlank()) {
                    setRequestProperty("Authorization", "Bearer $bearerToken")
                }
                if (body != null) {
                    doOutput = true
                    setRequestProperty("Content-Type", "application/json; charset=utf-8")
                    val bytes = body.toString().toByteArray(Charsets.UTF_8)
                    setFixedLengthStreamingMode(bytes.size)
                    outputStream.use { it.write(bytes) }
                }
            }

            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val responseText = stream?.use { input ->
                BufferedReader(InputStreamReader(input, Charsets.UTF_8)).readText()
            }.orEmpty()

            val root = runCatching { JSONObject(responseText) }.getOrNull()
                ?: return BackendCallResult.Unreachable

            if (code in 200..299 && root.optBoolean("ok", false)) {
                val dataObj = root.optJSONObject("data") ?: JSONObject()
                BackendCallResult.Success(dataObj)
            } else {
                val errObj = root.optJSONObject("error")
                BackendCallResult.ApiError(
                    httpCode = code,
                    code = errObj?.optString("code", "UNKNOWN_ERROR") ?: "UNKNOWN_ERROR",
                    messageId = errObj?.optString("messageId", "Permintaan gagal.") ?: "Permintaan gagal.",
                    messageEn = errObj?.optString("messageEn", "Request failed.") ?: "Request failed."
                )
            }
        } catch (_: Exception) {
            BackendCallResult.Unreachable
        } finally {
            conn?.disconnect()
        }
    }

    private inline fun <T> mapResult(
        raw: BackendCallResult<JSONObject>,
        transform: (JSONObject) -> T
    ): BackendCallResult<T> {
        return when (raw) {
            is BackendCallResult.Success -> runCatching {
                BackendCallResult.Success(transform(raw.data))
            }.getOrElse { BackendCallResult.Unreachable }
            is BackendCallResult.ApiError -> raw
            BackendCallResult.Unreachable -> BackendCallResult.Unreachable
        }
    }

    private fun settingsToJson(s: AccountSettingsEntity): JSONObject = JSONObject().apply {
        put("languageCode", s.languageCode)
        put("themeMode", s.themeMode)
        put("defaultArea", s.defaultArea)
        put("dailyBudgetIdr", s.dailyBudgetIdr)
        put("monthlyBudgetIdr", s.monthlyBudgetIdr)
        put("useGps", s.useGps)
        put("onboardingCompleted", s.onboardingCompleted)
        put("updatedAt", s.updatedAt)
    }

    private fun habitsToJson(h: UserHabitsEntity): JSONObject {
        val countsObj = JSONObject()
        val parsed = HabitsAggregator.parseCategoryCounts(h.categoryCountsJson)
        FoodCategory.entries.forEach { cat ->
            countsObj.put(cat.name, parsed[cat] ?: 0)
        }
        return JSONObject().apply {
            if (h.topCategory != null) put("topCategory", h.topCategory) else put("topCategory", JSONObject.NULL)
            if (h.favoriteArea != null) put("favoriteArea", h.favoriteArea) else put("favoriteArea", JSONObject.NULL)
            put("avgMealSpendIdr", h.avgMealSpendIdr)
            put("totalSoloDecisions", h.totalSoloDecisions)
            put("totalGroupDecisions", h.totalGroupDecisions)
            put("totalExpensesCount", h.totalExpensesCount)
            if (h.peakMealSlot != null) put("peakMealSlot", h.peakMealSlot) else put("peakMealSlot", JSONObject.NULL)
            put("categoryCounts", countsObj)
            if (h.topRestaurantId != null) put("topRestaurantId", h.topRestaurantId) else put("topRestaurantId", JSONObject.NULL)
            if (h.topRestaurantName != null) put("topRestaurantName", h.topRestaurantName) else put("topRestaurantName", JSONObject.NULL)
            put("updatedAt", h.updatedAt)
        }
    }

    private fun parseAuthPayload(data: JSONObject): AuthRemotePayload = AuthRemotePayload(
        token = data.getString("token"),
        expiresAt = data.optLong("expiresAt", 0L),
        account = parseAccount(data.getJSONObject("account")),
        settings = parseSettings(data.getJSONObject("settings")),
        habits = parseHabits(data.getJSONObject("habits"))
    )

    private fun parseAccount(obj: JSONObject): RemoteAccountDto = RemoteAccountDto(
        accountId = obj.getString("accountId"),
        username = obj.getString("username"),
        email = if (obj.isNull("email")) null else obj.optString("email", "").ifBlank { null },
        displayName = obj.optString("displayName", obj.getString("username")),
        createdAt = obj.optLong("createdAt", System.currentTimeMillis()),
        lastLoginAt = obj.optLong("lastLoginAt", System.currentTimeMillis())
    )

    private fun parseSettings(obj: JSONObject): RemoteSettingsDto = RemoteSettingsDto(
        languageCode = obj.optString("languageCode", "id"),
        themeMode = obj.optString("themeMode", "light"),
        defaultArea = obj.optString("defaultArea", "ALL_DIY"),
        dailyBudgetIdr = obj.optLong("dailyBudgetIdr", 50_000L),
        monthlyBudgetIdr = obj.optLong("monthlyBudgetIdr", 1_500_000L),
        useGps = obj.optBoolean("useGps", true),
        onboardingCompleted = obj.optBoolean("onboardingCompleted", false),
        updatedAt = obj.optLong("updatedAt", System.currentTimeMillis())
    )

    private fun parseHabits(obj: JSONObject): RemoteHabitsDto {
        val countsObj = obj.optJSONObject("categoryCounts")
        val countsMap = mutableMapOf<FoodCategory, Int>()
        if (countsObj != null) {
            FoodCategory.entries.forEach { cat ->
                countsMap[cat] = countsObj.optInt(cat.name, 0)
            }
        }
        return RemoteHabitsDto(
            topCategory = if (obj.isNull("topCategory")) null else obj.optString("topCategory", "").ifBlank { null },
            favoriteArea = if (obj.isNull("favoriteArea")) null else obj.optString("favoriteArea", "").ifBlank { null },
            avgMealSpendIdr = obj.optLong("avgMealSpendIdr", 0L),
            totalSoloDecisions = obj.optInt("totalSoloDecisions", 0),
            totalGroupDecisions = obj.optInt("totalGroupDecisions", 0),
            totalExpensesCount = obj.optInt("totalExpensesCount", 0),
            peakMealSlot = if (obj.isNull("peakMealSlot")) null else obj.optString("peakMealSlot", "").ifBlank { null },
            categoryCountsJson = HabitsAggregator.serializeCategoryCounts(countsMap),
            topRestaurantId = if (obj.isNull("topRestaurantId")) null else obj.optString("topRestaurantId", "").ifBlank { null },
            topRestaurantName = if (obj.isNull("topRestaurantName")) null else obj.optString("topRestaurantName", "").ifBlank { null },
            updatedAt = obj.optLong("updatedAt", System.currentTimeMillis())
        )
    }
}
