package com.sentatsentut.mopo.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "user_accounts",
    indices = [
        Index(
            name = "idx_user_accounts_username",
            value = ["username"],
            unique = true
        ),
        Index(
            name = "idx_user_accounts_email",
            value = ["email"]
        )
    ]
)
data class UserAccountEntity(
    @PrimaryKey
    @ColumnInfo(name = "account_id")
    val accountId: String,

    @ColumnInfo(name = "username")
    val username: String,

    @ColumnInfo(name = "email")
    val email: String? = null,

    @ColumnInfo(name = "display_name", defaultValue = "'Pengguna MOPO'")
    val displayName: String = "Pengguna MOPO",

    @ColumnInfo(name = "password_hash")
    val passwordHash: String,

    @ColumnInfo(name = "password_salt")
    val passwordSalt: String,

    @ColumnInfo(name = "created_at")
    val createdAt: Long,

    @ColumnInfo(name = "last_login_at")
    val lastLoginAt: Long
) {
    companion object {
        const val LEGACY_DEFAULT_ACCOUNT_ID = "local_default"
    }
}
