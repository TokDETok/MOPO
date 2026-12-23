package com.sentatsentut.mopo.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.PrimaryKey
import com.sentatsentut.mopo.domain.model.JogjaArea

@Entity(
    tableName = "account_settings",
    foreignKeys = [
        ForeignKey(
            entity = UserAccountEntity::class,
            parentColumns = ["account_id"],
            childColumns = ["account_id"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
data class AccountSettingsEntity(
    @PrimaryKey
    @ColumnInfo(name = "account_id")
    val accountId: String,

    @ColumnInfo(name = "language_code", defaultValue = "'id'")
    val languageCode: String = "id",

    @ColumnInfo(name = "theme_mode", defaultValue = "'light'")
    val themeMode: String = "light",

    @ColumnInfo(name = "default_area", defaultValue = "'ALL_DIY'")
    val defaultArea: String = JogjaArea.ALL_DIY_CODE,

    @ColumnInfo(name = "daily_budget_idr", defaultValue = "50000")
    val dailyBudgetIdr: Long = 50_000L,

    @ColumnInfo(name = "monthly_budget_idr", defaultValue = "1500000")
    val monthlyBudgetIdr: Long = 1_500_000L,

    @ColumnInfo(name = "use_gps", defaultValue = "1")
    val useGps: Boolean = true,

    @ColumnInfo(name = "onboarding_completed", defaultValue = "0")
    val onboardingCompleted: Boolean = false,

    @ColumnInfo(name = "updated_at")
    val updatedAt: Long
)
