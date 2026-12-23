package com.sentatsentut.mopo.data.local.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.sentatsentut.mopo.domain.model.AppLanguage
import com.sentatsentut.mopo.domain.model.JogjaArea
import com.sentatsentut.mopo.domain.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.mopoDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "mopo_user_prefs"
)

data class MopoPreferences(
    val language: AppLanguage = AppLanguage.INDONESIAN,
    val themeMode: ThemeMode = ThemeMode.LIGHT,
    val onboardingCompleted: Boolean = false,
    val useLocalGps: Boolean = true,
    val lastSelectedArea: String = JogjaArea.ALL_DIY_CODE,
    val catalogSeedVersion: Int = 0,
    val activeAccountId: String = "",
    val activeUsername: String = "",
    val backendBaseUrl: String = DEFAULT_BACKEND_BASE_URL,
    val lastSyncAt: Long = 0L,
    val encryptedSessionToken: String = "",
    val encryptedSessionIv: String = ""
) {
    companion object {
        const val DEFAULT_BACKEND_BASE_URL = "http://10.0.2.2:8085"
    }
}

class MopoPreferencesDataStore(context: Context) {

    private val dataStore = context.applicationContext.mopoDataStore

    private object Keys {
        val APP_LANGUAGE = stringPreferencesKey("app_language")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val USE_LOCAL_GPS = booleanPreferencesKey("use_local_gps")
        val LAST_SELECTED_AREA = stringPreferencesKey("last_selected_area")
        val CATALOG_SEED_VERSION = intPreferencesKey("catalog_seed_version")
        val ACTIVE_ACCOUNT_ID = stringPreferencesKey("active_account_id")
        val ACTIVE_USERNAME = stringPreferencesKey("active_username")
        val BACKEND_BASE_URL = stringPreferencesKey("backend_base_url")
        val LAST_SYNC_AT = longPreferencesKey("last_sync_at")
        val ENCRYPTED_SESSION_TOKEN = stringPreferencesKey("encrypted_session_token")
        val ENCRYPTED_SESSION_IV = stringPreferencesKey("encrypted_session_iv")
    }

    val preferencesFlow: Flow<MopoPreferences> = dataStore.data.map { prefs ->
        MopoPreferences(
            language = AppLanguage.fromCode(prefs[Keys.APP_LANGUAGE]),
            themeMode = ThemeMode.fromCode(prefs[Keys.THEME_MODE] ?: ThemeMode.LIGHT.code),
            onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false,
            useLocalGps = prefs[Keys.USE_LOCAL_GPS] ?: true,
            lastSelectedArea = prefs[Keys.LAST_SELECTED_AREA] ?: JogjaArea.ALL_DIY_CODE,
            catalogSeedVersion = prefs[Keys.CATALOG_SEED_VERSION] ?: 0,
            activeAccountId = prefs[Keys.ACTIVE_ACCOUNT_ID] ?: "",
            activeUsername = prefs[Keys.ACTIVE_USERNAME] ?: "",
            backendBaseUrl = prefs[Keys.BACKEND_BASE_URL]
                ?.takeIf { it.isNotBlank() }
                ?: MopoPreferences.DEFAULT_BACKEND_BASE_URL,
            lastSyncAt = prefs[Keys.LAST_SYNC_AT] ?: 0L,
            encryptedSessionToken = prefs[Keys.ENCRYPTED_SESSION_TOKEN] ?: "",
            encryptedSessionIv = prefs[Keys.ENCRYPTED_SESSION_IV] ?: ""
        )
    }

    val activeAccountIdFlow: Flow<String> = preferencesFlow.map { it.activeAccountId }

    suspend fun getSnapshot(): MopoPreferences = preferencesFlow.first()

    suspend fun setLanguage(language: AppLanguage) {
        dataStore.edit { it[Keys.APP_LANGUAGE] = language.code }
    }

    suspend fun setThemeMode(themeMode: ThemeMode) {
        dataStore.edit { it[Keys.THEME_MODE] = themeMode.code }
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        dataStore.edit { it[Keys.ONBOARDING_COMPLETED] = completed }
    }

    suspend fun setUseLocalGps(enabled: Boolean) {
        dataStore.edit { it[Keys.USE_LOCAL_GPS] = enabled }
    }

    suspend fun setLastSelectedArea(areaCode: String) {
        dataStore.edit { it[Keys.LAST_SELECTED_AREA] = areaCode }
    }

    suspend fun setCatalogSeedVersion(version: Int) {
        dataStore.edit { it[Keys.CATALOG_SEED_VERSION] = version }
    }

    suspend fun setBackendBaseUrl(url: String) {
        dataStore.edit { it[Keys.BACKEND_BASE_URL] = url.trim().trimEnd('/') }
    }

    suspend fun setLastSyncAt(epochMillis: Long) {
        dataStore.edit { it[Keys.LAST_SYNC_AT] = epochMillis }
    }

    suspend fun saveEncryptedSessionToken(ciphertextBase64: String, ivBase64: String) {
        dataStore.edit {
            it[Keys.ENCRYPTED_SESSION_TOKEN] = ciphertextBase64
            it[Keys.ENCRYPTED_SESSION_IV] = ivBase64
        }
    }

    suspend fun setActiveSession(
        accountId: String,
        username: String,
        language: AppLanguage,
        themeMode: ThemeMode,
        useGps: Boolean,
        onboardingCompleted: Boolean,
        encryptedToken: String = "",
        encryptedIv: String = "",
        lastSyncAt: Long? = null
    ) {
        dataStore.edit {
            it[Keys.ACTIVE_ACCOUNT_ID] = accountId
            it[Keys.ACTIVE_USERNAME] = username
            it[Keys.APP_LANGUAGE] = language.code
            it[Keys.THEME_MODE] = themeMode.code
            it[Keys.USE_LOCAL_GPS] = useGps
            it[Keys.ONBOARDING_COMPLETED] = onboardingCompleted
            it[Keys.ENCRYPTED_SESSION_TOKEN] = encryptedToken
            it[Keys.ENCRYPTED_SESSION_IV] = encryptedIv
            it[Keys.LAST_SYNC_AT] = lastSyncAt ?: 0L
        }
    }

    suspend fun clearActiveSession() {
        dataStore.edit {
            it[Keys.ACTIVE_ACCOUNT_ID] = ""
            it[Keys.ACTIVE_USERNAME] = ""
            it[Keys.ENCRYPTED_SESSION_TOKEN] = ""
            it[Keys.ENCRYPTED_SESSION_IV] = ""
            it[Keys.LAST_SYNC_AT] = 0L
            it[Keys.LAST_SELECTED_AREA] = JogjaArea.ALL_DIY_CODE
        }
    }

    /** Hapus token sesi yang ditolak server (HTTP 401) tanpa menutup sesi lokal. */
    suspend fun clearSessionToken() {
        dataStore.edit {
            it[Keys.ENCRYPTED_SESSION_TOKEN] = ""
            it[Keys.ENCRYPTED_SESSION_IV] = ""
        }
    }
}
