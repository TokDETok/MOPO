package com.sentatsentut.mopo.data.repository

import com.sentatsentut.mopo.data.local.dao.AccountDao
import com.sentatsentut.mopo.data.local.dao.DecisionHistoryDao
import com.sentatsentut.mopo.data.local.dao.FoodExpenseDao
import com.sentatsentut.mopo.data.local.dao.RestaurantDao
import com.sentatsentut.mopo.data.local.entity.AccountSettingsEntity
import com.sentatsentut.mopo.data.local.entity.UserAccountEntity
import com.sentatsentut.mopo.data.local.entity.UserHabitsEntity
import com.sentatsentut.mopo.data.local.prefs.MopoPreferences
import com.sentatsentut.mopo.data.local.prefs.MopoPreferencesDataStore
import com.sentatsentut.mopo.data.remote.BackendCallResult
import com.sentatsentut.mopo.data.remote.HabitEventRequest
import com.sentatsentut.mopo.data.remote.LocalBackendClient
import com.sentatsentut.mopo.data.remote.RemoteHabitsDto
import com.sentatsentut.mopo.data.remote.RemoteSettingsDto
import com.sentatsentut.mopo.data.security.PasswordHasher
import com.sentatsentut.mopo.data.security.SessionTokenCipher
import com.sentatsentut.mopo.domain.model.AppLanguage
import com.sentatsentut.mopo.domain.model.BackendSyncStatus
import com.sentatsentut.mopo.domain.model.HabitEventType
import com.sentatsentut.mopo.domain.model.JogjaArea
import com.sentatsentut.mopo.domain.model.ThemeMode
import com.sentatsentut.mopo.domain.model.UserHabitsSummary
import com.sentatsentut.mopo.domain.model.ValidationError
import com.sentatsentut.mopo.domain.util.HabitsAggregator
import com.sentatsentut.mopo.domain.util.InputValidators
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

sealed class AuthActionResult {
    data class Success(
        val accountId: String,
        val onboardingCompleted: Boolean,
        val syncedWithBackend: Boolean
    ) : AuthActionResult()

    data class Failure(val error: ValidationError) : AuthActionResult()
}

/** Hasil jujur sinkronisasi: SYNCED hanya bila PUT /api/account/sync benar-benar sukses. */
enum class SyncStatus { SYNCED, AUTH_REQUIRED, OFFLINE, FAILED }

data class SyncActionResult(
    val status: SyncStatus,
    val connected: Boolean,
    val syncedAt: Long
)

/**
 * Local-First, Sync-Second authentication, per-account settings, and eating habits repository.
 * Works 100% offline via Room v2 + PBKDF2-HMAC-SHA256 even when 04-backend-lokal is stopped.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class AuthRepository(
    private val accountDao: AccountDao,
    private val foodExpenseDao: FoodExpenseDao,
    private val decisionHistoryDao: DecisionHistoryDao,
    private val restaurantDao: RestaurantDao,
    private val preferences: MopoPreferencesDataStore,
    private val backendClient: LocalBackendClient
) {

    private val syncScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _backendStatus = MutableStateFlow(BackendSyncStatus.OFFLINE_LOCAL)
    val backendStatus: StateFlow<BackendSyncStatus> = _backendStatus.asStateFlow()

    val preferencesFlow: Flow<MopoPreferences> = preferences.preferencesFlow

    val activeAccountFlow: Flow<UserAccountEntity?> = preferences.activeAccountIdFlow.flatMapLatest { id ->
        if (id.isBlank()) flowOf(null) else accountDao.observeAccountById(id)
    }

    val activeSettingsFlow: Flow<AccountSettingsEntity?> = preferences.activeAccountIdFlow.flatMapLatest { id ->
        if (id.isBlank()) flowOf(null) else accountDao.observeSettings(id)
    }

    val activeHabitsFlow: Flow<UserHabitsSummary> = preferences.activeAccountIdFlow.flatMapLatest { id ->
        if (id.isBlank()) {
            flowOf(UserHabitsSummary())
        } else {
            accountDao.observeHabits(id).map { HabitsAggregator.toSummary(it) }
        }
    }

    suspend fun hasLocalAccount(accountId: String): Boolean {
        if (accountId.isBlank()) return false
        return accountDao.getAccountById(accountId) != null
    }

    suspend fun getActiveAccountIdOrLegacy(): String {
        val id = preferences.getSnapshot().activeAccountId
        return id.ifBlank { UserAccountEntity.LEGACY_DEFAULT_ACCOUNT_ID }
    }

    suspend fun checkBackendHealth(): Boolean {
        val baseUrl = preferences.getSnapshot().backendBaseUrl
        val healthy = backendClient.checkHealth(baseUrl)
        _backendStatus.value = if (healthy) BackendSyncStatus.CONNECTED else BackendSyncStatus.OFFLINE_LOCAL
        return healthy
    }

    suspend fun updateBackendBaseUrl(rawUrl: String): ValidationError? {
        val cleaned = rawUrl.trim().trimEnd('/')
        if (!InputValidators.isSafeLocalBackendUrl(cleaned)) {
            return ValidationError.BackendUrlInvalid
        }
        preferences.setBackendBaseUrl(cleaned)
        checkBackendHealth()
        return null
    }

    suspend fun register(
        rawUsername: String,
        password: String,
        rawDisplayName: String,
        rawEmail: String?
    ): AuthActionResult = withContext(Dispatchers.IO) {
        val username = InputValidators.normalizeUsername(rawUsername)
        val displayName = rawDisplayName.trim().ifEmpty { username }
        val email = rawEmail?.trim()?.lowercase()?.ifBlank { null }

        InputValidators.validateRegistration(username, password, displayName, email)?.let { err ->
            return@withContext AuthActionResult.Failure(err)
        }

        if (accountDao.getAccountByUsername(username) != null) {
            return@withContext AuthActionResult.Failure(ValidationError.UsernameTaken)
        }

        val prefsSnap = preferences.getSnapshot()
        val now = System.currentTimeMillis()
        val hashed = PasswordHasher.hashPassword(password)
        val defaultSettings = AccountSettingsEntity(
            accountId = "",
            languageCode = prefsSnap.language.code,
            themeMode = prefsSnap.themeMode.code,
            defaultArea = JogjaArea.ALL_DIY_CODE,
            dailyBudgetIdr = 50_000L,
            monthlyBudgetIdr = 1_500_000L,
            useGps = true,
            onboardingCompleted = false,
            updatedAt = now
        )

        val remote = backendClient.register(
            baseUrl = prefsSnap.backendBaseUrl,
            username = username,
            password = password,
            displayName = displayName,
            email = email,
            initialSettings = defaultSettings
        )

        when (remote) {
            is BackendCallResult.ApiError -> {
                if (remote.httpCode == 409 || remote.code == "USERNAME_TAKEN") {
                    return@withContext AuthActionResult.Failure(ValidationError.UsernameTaken)
                }
                return@withContext AuthActionResult.Failure(ValidationError.UsernameInvalid)
            }
            is BackendCallResult.Success -> {
                val payload = remote.data
                val accountEntity = UserAccountEntity(
                    accountId = payload.account.accountId,
                    username = payload.account.username,
                    email = payload.account.email,
                    displayName = payload.account.displayName,
                    passwordHash = hashed.hashHex,
                    passwordSalt = hashed.saltHex,
                    createdAt = payload.account.createdAt,
                    lastLoginAt = payload.account.lastLoginAt
                )
                val settingsEntity = payload.settings.toEntity(payload.account.accountId)
                val habitsEntity = payload.habits.toEntity(payload.account.accountId)
                // Atomik: simpan akun + klaim data warisan 'local_default' (BUG-003)
                accountDao.registerAccountWithDefaults(accountEntity, settingsEntity, habitsEntity)
                val finalSettings = accountDao.getSettingsOnce(accountEntity.accountId) ?: settingsEntity
                recomputeHabitsLocal(accountEntity.accountId)

                val enc = SessionTokenCipher.encrypt(payload.token)
                preferences.setActiveSession(
                    accountId = accountEntity.accountId,
                    username = accountEntity.username,
                    language = AppLanguage.fromCode(finalSettings.languageCode),
                    themeMode = ThemeMode.fromCode(finalSettings.themeMode),
                    useGps = finalSettings.useGps,
                    onboardingCompleted = finalSettings.onboardingCompleted,
                    encryptedToken = enc?.ciphertextBase64.orEmpty(),
                    encryptedIv = enc?.ivBase64.orEmpty(),
                    lastSyncAt = now
                )
                _backendStatus.value = BackendSyncStatus.CONNECTED
                AuthActionResult.Success(
                    accountId = accountEntity.accountId,
                    onboardingCompleted = finalSettings.onboardingCompleted,
                    syncedWithBackend = true
                )
            }
            BackendCallResult.Unreachable -> {
                val localAccountId = "acc_" + UUID.randomUUID().toString().replace("-", "").take(16)
                val accountEntity = UserAccountEntity(
                    accountId = localAccountId,
                    username = username,
                    email = email,
                    displayName = displayName,
                    passwordHash = hashed.hashHex,
                    passwordSalt = hashed.saltHex,
                    createdAt = now,
                    lastLoginAt = now
                )
                val settingsEntity = defaultSettings.copy(accountId = localAccountId)
                val habitsEntity = UserHabitsEntity(
                    accountId = localAccountId,
                    categoryCountsJson = "{}",
                    updatedAt = now
                )
                accountDao.registerAccountWithDefaults(accountEntity, settingsEntity, habitsEntity)
                val finalSettings = accountDao.getSettingsOnce(localAccountId) ?: settingsEntity
                recomputeHabitsLocal(localAccountId)
                preferences.setActiveSession(
                    accountId = localAccountId,
                    username = username,
                    language = AppLanguage.fromCode(finalSettings.languageCode),
                    themeMode = ThemeMode.fromCode(finalSettings.themeMode),
                    useGps = finalSettings.useGps,
                    onboardingCompleted = finalSettings.onboardingCompleted
                )
                _backendStatus.value = BackendSyncStatus.OFFLINE_LOCAL
                AuthActionResult.Success(
                    accountId = localAccountId,
                    onboardingCompleted = finalSettings.onboardingCompleted,
                    syncedWithBackend = false
                )
            }
        }
    }

    suspend fun login(rawUsername: String, password: String): AuthActionResult =
        withContext(Dispatchers.IO) {
            val username = InputValidators.normalizeUsername(rawUsername)
            InputValidators.validateLogin(username, password)?.let { err ->
                return@withContext AuthActionResult.Failure(err)
            }

            val prefsSnap = preferences.getSnapshot()
            val now = System.currentTimeMillis()
            val remote = backendClient.login(prefsSnap.backendBaseUrl, username, password)

            when (remote) {
                is BackendCallResult.Success -> {
                    val payload = remote.data
                    val localExisting = accountDao.getAccountByUsername(username)
                    val hashed = PasswordHasher.hashPassword(password)
                    val accountId = payload.account.accountId

                    val accountEntity = UserAccountEntity(
                        accountId = accountId,
                        username = payload.account.username,
                        email = payload.account.email,
                        displayName = payload.account.displayName,
                        passwordHash = hashed.hashHex,
                        passwordSalt = hashed.saltHex,
                        createdAt = localExisting?.createdAt ?: payload.account.createdAt,
                        lastLoginAt = now
                    )

                    // BUG-002: username sama tetapi account_id lokal berbeda -> data lokal ikut direkonsiliasi
                    // (dipindahkan atomik di registerAccountWithDefaults), pengaturan lokal yang lebih baru tetap menang.
                    val reconcileFromId = localExisting?.accountId?.takeIf { it != accountId }
                    val localSettings = accountDao.getSettingsOnce(accountId)
                        ?: reconcileFromId?.let { accountDao.getSettingsOnce(it)?.copy(accountId = accountId) }
                    val remoteSettings = payload.settings.toEntity(accountId)
                    val winningSettings = if (localSettings != null && localSettings.updatedAt > remoteSettings.updatedAt) {
                        localSettings
                    } else {
                        remoteSettings
                    }

                    val localHabits = accountDao.getHabitsOnce(accountId)
                        ?: reconcileFromId?.let { accountDao.getHabitsOnce(it)?.copy(accountId = accountId) }
                    val remoteHabits = payload.habits.toEntity(accountId)
                    val winningHabits = if (localHabits != null && localHabits.updatedAt > remoteHabits.updatedAt) {
                        localHabits
                    } else {
                        remoteHabits
                    }

                    accountDao.registerAccountWithDefaults(accountEntity, winningSettings, winningHabits)
                    val finalSettings = accountDao.getSettingsOnce(accountId) ?: winningSettings

                    val enc = SessionTokenCipher.encrypt(payload.token)
                    preferences.setActiveSession(
                        accountId = accountId,
                        username = accountEntity.username,
                        language = AppLanguage.fromCode(finalSettings.languageCode),
                        themeMode = ThemeMode.fromCode(finalSettings.themeMode),
                        useGps = finalSettings.useGps,
                        onboardingCompleted = finalSettings.onboardingCompleted,
                        encryptedToken = enc?.ciphertextBase64.orEmpty(),
                        encryptedIv = enc?.ivBase64.orEmpty(),
                        lastSyncAt = now
                    )
                    _backendStatus.value = BackendSyncStatus.CONNECTED

                    // Trigger background sync to push any newer local settings/habits
                    syncScope.launch { syncNow() }

                    AuthActionResult.Success(
                        accountId = accountId,
                        onboardingCompleted = finalSettings.onboardingCompleted,
                        syncedWithBackend = true
                    )
                }
                is BackendCallResult.ApiError -> {
                    // Fallback: if account was registered offline locally & not on backend yet, verify local PBKDF2
                    val localAccount = accountDao.getAccountByUsername(username)
                    if (localAccount != null && PasswordHasher.verifyPassword(password, localAccount.passwordHash, localAccount.passwordSalt)) {
                        return@withContext completeLocalLogin(localAccount, now, connected = false)
                    }
                    _backendStatus.value = BackendSyncStatus.CONNECTED
                    AuthActionResult.Failure(ValidationError.InvalidCredentials)
                }
                BackendCallResult.Unreachable -> {
                    _backendStatus.value = BackendSyncStatus.OFFLINE_LOCAL
                    val localAccount = accountDao.getAccountByUsername(username)
                        ?: return@withContext AuthActionResult.Failure(ValidationError.InvalidCredentials)
                    if (!PasswordHasher.verifyPassword(password, localAccount.passwordHash, localAccount.passwordSalt)) {
                        return@withContext AuthActionResult.Failure(ValidationError.InvalidCredentials)
                    }
                    completeLocalLogin(localAccount, now, connected = false)
                }
            }
        }

    private suspend fun completeLocalLogin(
        localAccount: UserAccountEntity,
        now: Long,
        connected: Boolean
    ): AuthActionResult {
        accountDao.updateLastLogin(localAccount.accountId, now)
        if (accountDao.getSettingsOnce(localAccount.accountId) == null) {
            accountDao.upsertSettings(AccountSettingsEntity(accountId = localAccount.accountId, updatedAt = now))
        }
        if (accountDao.getHabitsOnce(localAccount.accountId) == null) {
            accountDao.upsertHabits(UserHabitsEntity(accountId = localAccount.accountId, updatedAt = now))
        }
        // BUG-003: klaim data warisan 'local_default' bila belum ada akun yang mengklaimnya
        accountDao.claimLegacyData(localAccount.accountId)
        recomputeHabitsLocal(localAccount.accountId)
        val settings = accountDao.getSettingsOnce(localAccount.accountId)
            ?: AccountSettingsEntity(accountId = localAccount.accountId, updatedAt = now)
        preferences.setActiveSession(
            accountId = localAccount.accountId,
            username = localAccount.username,
            language = AppLanguage.fromCode(settings.languageCode),
            themeMode = ThemeMode.fromCode(settings.themeMode),
            useGps = settings.useGps,
            onboardingCompleted = settings.onboardingCompleted
        )
        return AuthActionResult.Success(
            accountId = localAccount.accountId,
            onboardingCompleted = settings.onboardingCompleted,
            syncedWithBackend = connected
        )
    }

    suspend fun logout() = withContext(Dispatchers.IO) {
        val prefsSnap = preferences.getSnapshot()
        val token = decryptSessionToken(prefsSnap)
        if (!token.isNullOrBlank()) {
            backendClient.logout(prefsSnap.backendBaseUrl, token)
        }
        preferences.clearActiveSession()
    }

    fun pushSettingsAsync(accountId: String, displayName: String?, settings: AccountSettingsEntity) {
        syncScope.launch {
            val prefsSnap = preferences.getSnapshot()
            if (prefsSnap.activeAccountId != accountId) return@launch
            val token = decryptSessionToken(prefsSnap) ?: return@launch
            val res = backendClient.updateSettings(
                baseUrl = prefsSnap.backendBaseUrl,
                token = token,
                displayName = displayName,
                settings = settings
            )
            when (res) {
                is BackendCallResult.Success -> {
                    _backendStatus.value = BackendSyncStatus.CONNECTED
                    preferences.setLastSyncAt(System.currentTimeMillis())
                }
                BackendCallResult.Unreachable -> {
                    _backendStatus.value = BackendSyncStatus.OFFLINE_LOCAL
                }
                is BackendCallResult.ApiError -> Unit
            }
        }
    }

    fun recomputeHabitsAndPostEventAsync(
        accountId: String,
        eventType: HabitEventType,
        category: String?,
        area: String?,
        restaurantId: String?,
        restaurantName: String?,
        amountIdr: Long?,
        occurredAt: Long
    ) {
        syncScope.launch {
            recomputeHabitsLocal(accountId, occurredAt)
            val prefsSnap = preferences.getSnapshot()
            if (prefsSnap.activeAccountId != accountId) return@launch
            val token = decryptSessionToken(prefsSnap) ?: return@launch
            val event = HabitEventRequest(
                clientEventId = "evt_${occurredAt}_${UUID.randomUUID().toString().take(8)}",
                eventType = eventType,
                category = category,
                area = area?.takeIf { it != JogjaArea.ALL_DIY_CODE },
                restaurantId = restaurantId,
                restaurantName = restaurantName,
                amountIdr = amountIdr,
                mealSlot = HabitsAggregator.inferMealSlot(occurredAt).name,
                occurredAt = occurredAt
            )
            when (backendClient.postHabitEvent(prefsSnap.backendBaseUrl, token, event)) {
                is BackendCallResult.Success -> {
                    _backendStatus.value = BackendSyncStatus.CONNECTED
                    preferences.setLastSyncAt(System.currentTimeMillis())
                }
                BackendCallResult.Unreachable -> {
                    _backendStatus.value = BackendSyncStatus.OFFLINE_LOCAL
                }
                is BackendCallResult.ApiError -> Unit
            }
        }
    }

    suspend fun recomputeHabitsLocal(
        accountId: String,
        nowMillis: Long = System.currentTimeMillis()
    ): UserHabitsEntity = withContext(Dispatchers.IO) {
        val expenses = foodExpenseDao.getAllByAccountOnce(accountId)
        val decisions = decisionHistoryDao.getAllByAccountOnce(accountId)
        val areaLookup = restaurantDao.getAllActiveOnce().associate { it.id to it.area }
        val computed = HabitsAggregator.computeHabits(
            accountId = accountId,
            expenses = expenses,
            decisions = decisions,
            restaurantAreaLookup = areaLookup,
            nowMillis = nowMillis
        )
        if (accountDao.getAccountById(accountId) != null) {
            accountDao.upsertHabits(computed)
        }
        computed
    }

    suspend fun syncNow(): SyncActionResult = withContext(Dispatchers.IO) {
        _backendStatus.value = BackendSyncStatus.SYNCING
        val prefsSnap = preferences.getSnapshot()
        val accountId = prefsSnap.activeAccountId
        if (accountId.isBlank()) {
            val healthy = checkBackendHealth()
            return@withContext SyncActionResult(
                status = if (healthy) SyncStatus.AUTH_REQUIRED else SyncStatus.OFFLINE,
                connected = healthy,
                syncedAt = prefsSnap.lastSyncAt
            )
        }

        val account = accountDao.getAccountById(accountId)
        val settings = accountDao.getSettingsOnce(accountId)
        val habits = recomputeHabitsLocal(accountId)
        val token = decryptSessionToken(prefsSnap)

        if (account == null || settings == null || token.isNullOrBlank()) {
            // Akun lokal tanpa token: tidak ada sinkronisasi nyata yang bisa dilakukan.
            val healthy = checkBackendHealth()
            return@withContext SyncActionResult(
                status = if (healthy) SyncStatus.AUTH_REQUIRED else SyncStatus.OFFLINE,
                connected = healthy,
                syncedAt = prefsSnap.lastSyncAt
            )
        }

        when (
            val res = backendClient.syncAccount(
                baseUrl = prefsSnap.backendBaseUrl,
                token = token,
                displayName = account.displayName,
                settings = settings,
                habits = habits
            )
        ) {
            is BackendCallResult.Success -> {
                val data = res.data
                val mergedSettings = data.settings.toEntity(accountId)
                val mergedHabits = data.habits.toEntity(accountId)
                accountDao.updateDisplayName(accountId, data.account.displayName)
                accountDao.upsertSettings(mergedSettings)
                accountDao.upsertHabits(mergedHabits)
                preferences.setLanguage(AppLanguage.fromCode(mergedSettings.languageCode))
                preferences.setThemeMode(ThemeMode.fromCode(mergedSettings.themeMode))
                preferences.setUseLocalGps(mergedSettings.useGps)
                preferences.setOnboardingCompleted(mergedSettings.onboardingCompleted)
                preferences.setLastSyncAt(data.syncedAt)
                _backendStatus.value = BackendSyncStatus.CONNECTED
                SyncActionResult(status = SyncStatus.SYNCED, connected = true, syncedAt = data.syncedAt)
            }
            is BackendCallResult.ApiError -> {
                _backendStatus.value = BackendSyncStatus.CONNECTED
                if (res.httpCode == 401 || res.code == "UNAUTHORIZED") {
                    preferences.clearSessionToken()
                    SyncActionResult(SyncStatus.AUTH_REQUIRED, connected = true, syncedAt = prefsSnap.lastSyncAt)
                } else {
                    SyncActionResult(SyncStatus.FAILED, connected = true, syncedAt = prefsSnap.lastSyncAt)
                }
            }
            BackendCallResult.Unreachable -> {
                _backendStatus.value = BackendSyncStatus.OFFLINE_LOCAL
                SyncActionResult(SyncStatus.OFFLINE, connected = false, syncedAt = prefsSnap.lastSyncAt)
            }
        }
    }

    private fun decryptSessionToken(prefs: MopoPreferences): String? {
        if (prefs.encryptedSessionToken.isBlank() || prefs.encryptedSessionIv.isBlank()) return null
        return SessionTokenCipher.decrypt(prefs.encryptedSessionToken, prefs.encryptedSessionIv)
    }

    private fun RemoteSettingsDto.toEntity(accountId: String) = AccountSettingsEntity(
        accountId = accountId,
        languageCode = languageCode,
        themeMode = themeMode,
        defaultArea = defaultArea,
        dailyBudgetIdr = dailyBudgetIdr,
        monthlyBudgetIdr = monthlyBudgetIdr,
        useGps = useGps,
        onboardingCompleted = onboardingCompleted,
        updatedAt = updatedAt
    )

    private fun RemoteHabitsDto.toEntity(accountId: String) = UserHabitsEntity(
        accountId = accountId,
        topCategory = topCategory,
        favoriteArea = favoriteArea,
        avgMealSpendIdr = avgMealSpendIdr,
        totalSoloDecisions = totalSoloDecisions,
        totalGroupDecisions = totalGroupDecisions,
        totalExpensesCount = totalExpensesCount,
        peakMealSlot = peakMealSlot,
        categoryCountsJson = categoryCountsJson,
        topRestaurantId = topRestaurantId,
        topRestaurantName = topRestaurantName,
        updatedAt = updatedAt
    )
}
