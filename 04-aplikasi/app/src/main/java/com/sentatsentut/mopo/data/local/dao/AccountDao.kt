package com.sentatsentut.mopo.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import com.sentatsentut.mopo.data.local.entity.AccountSettingsEntity
import com.sentatsentut.mopo.data.local.entity.UserAccountEntity
import com.sentatsentut.mopo.data.local.entity.UserHabitsEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface AccountDao {

    @Query("SELECT * FROM user_accounts WHERE account_id = :accountId LIMIT 1")
    fun observeAccountById(accountId: String): Flow<UserAccountEntity?>

    @Query("SELECT * FROM user_accounts WHERE username = :username LIMIT 1")
    suspend fun getAccountByUsername(username: String): UserAccountEntity?

    @Query("SELECT * FROM user_accounts WHERE account_id = :accountId LIMIT 1")
    suspend fun getAccountById(accountId: String): UserAccountEntity?

    @Upsert
    suspend fun upsertAccount(account: UserAccountEntity)

    @Query("UPDATE user_accounts SET display_name = :displayName WHERE account_id = :accountId")
    suspend fun updateDisplayName(accountId: String, displayName: String)

    @Query("UPDATE user_accounts SET last_login_at = :lastLoginAt WHERE account_id = :accountId")
    suspend fun updateLastLogin(accountId: String, lastLoginAt: Long)

    @Query("SELECT * FROM account_settings WHERE account_id = :accountId LIMIT 1")
    fun observeSettings(accountId: String): Flow<AccountSettingsEntity?>

    @Query("SELECT * FROM account_settings WHERE account_id = :accountId LIMIT 1")
    suspend fun getSettingsOnce(accountId: String): AccountSettingsEntity?

    @Upsert
    suspend fun upsertSettings(settings: AccountSettingsEntity)

    @Query(
        """
        UPDATE account_settings
        SET daily_budget_idr = :dailyBudgetIdr,
            monthly_budget_idr = :monthlyBudgetIdr,
            updated_at = :updatedAt
        WHERE account_id = :accountId
        """
    )
    suspend fun updateBudgets(
        accountId: String,
        dailyBudgetIdr: Long,
        monthlyBudgetIdr: Long,
        updatedAt: Long
    )

    @Query("SELECT * FROM user_habits WHERE account_id = :accountId LIMIT 1")
    fun observeHabits(accountId: String): Flow<UserHabitsEntity?>

    @Query("SELECT * FROM user_habits WHERE account_id = :accountId LIMIT 1")
    suspend fun getHabitsOnce(accountId: String): UserHabitsEntity?

    @Upsert
    suspend fun upsertHabits(habits: UserHabitsEntity)

    // ---- Pemindahan kepemilikan data antar account_id (BUG-002 & BUG-003) ----

    @Query("UPDATE food_expenses SET account_id = :newId WHERE account_id = :oldId")
    suspend fun moveExpenses(oldId: String, newId: String)

    @Query("UPDATE decision_history SET account_id = :newId WHERE account_id = :oldId")
    suspend fun moveDecisionHistory(oldId: String, newId: String)

    @Query("UPDATE group_sessions SET account_id = :newId WHERE account_id = :oldId")
    suspend fun moveGroupSessions(oldId: String, newId: String)

    /** PK komposit (account_id, restaurant_id): baris yang bentrok dilewati, sisanya dihapus oleh [deleteFavorites]. */
    @Query(
        """
        INSERT OR IGNORE INTO favorites (account_id, restaurant_id, created_at)
        SELECT :newId, restaurant_id, created_at FROM favorites WHERE account_id = :oldId
        """
    )
    suspend fun copyFavorites(oldId: String, newId: String)

    @Query("DELETE FROM favorites WHERE account_id = :accountId")
    suspend fun deleteFavorites(accountId: String)

    @Query("DELETE FROM account_settings WHERE account_id = :accountId")
    suspend fun deleteSettings(accountId: String)

    @Query("DELETE FROM user_habits WHERE account_id = :accountId")
    suspend fun deleteHabits(accountId: String)

    @Query("DELETE FROM user_accounts WHERE account_id = :accountId")
    suspend fun deleteAccountRow(accountId: String)

    /**
     * Memindahkan seluruh data milik [oldId] ke [newId] lalu menghapus baris akun/pengaturan/kebiasaan lama,
     * sehingga tidak ada pelanggaran UNIQUE(username) saat akun baru di-upsert.
     */
    @Transaction
    suspend fun reassignAccountId(oldId: String, newId: String) {
        if (oldId == newId) return
        moveExpenses(oldId, newId)
        moveDecisionHistory(oldId, newId)
        moveGroupSessions(oldId, newId)
        copyFavorites(oldId, newId)
        deleteFavorites(oldId)
        deleteSettings(oldId)
        deleteHabits(oldId)
        deleteAccountRow(oldId)
    }

    /**
     * Klaim atomik data warisan Room v1 ('local_default') ke akun pertama yang register/login.
     * Setelah selesai, seluruh baris 'local_default' dihapus sehingga akun berikutnya tidak mewarisinya lagi.
     */
    @Transaction
    suspend fun claimLegacyData(accountId: String) {
        val legacyId = UserAccountEntity.LEGACY_DEFAULT_ACCOUNT_ID
        if (accountId.isBlank() || accountId == legacyId) return
        val legacySettings = getSettingsOnce(legacyId)
        val current = getSettingsOnce(accountId)
        if (legacySettings != null && legacySettings.onboardingCompleted &&
            current != null && !current.onboardingCompleted
        ) {
            upsertSettings(
                current.copy(
                    defaultArea = legacySettings.defaultArea,
                    dailyBudgetIdr = legacySettings.dailyBudgetIdr,
                    monthlyBudgetIdr = legacySettings.monthlyBudgetIdr,
                    onboardingCompleted = true,
                    updatedAt = System.currentTimeMillis()
                )
            )
        }
        reassignAccountId(legacyId, accountId)
    }

    @Transaction
    suspend fun registerAccountWithDefaults(
        account: UserAccountEntity,
        settings: AccountSettingsEntity,
        habits: UserHabitsEntity
    ) {
        val sameUsername = getAccountByUsername(account.username)
        if (sameUsername != null && sameUsername.accountId != account.accountId) {
            reassignAccountId(sameUsername.accountId, account.accountId)
        }
        upsertAccount(account)
        upsertSettings(settings)
        upsertHabits(habits)
        claimLegacyData(account.accountId)
    }
}
