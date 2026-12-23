package com.sentatsentut.mopo.di

import android.content.Context
import com.sentatsentut.mopo.data.local.MopoDatabase
import com.sentatsentut.mopo.data.local.prefs.MopoPreferencesDataStore
import com.sentatsentut.mopo.data.local.seed.CatalogSeedManager
import com.sentatsentut.mopo.data.remote.LocalBackendClient
import com.sentatsentut.mopo.data.repository.AuthRepository
import com.sentatsentut.mopo.data.repository.CatalogRepository
import com.sentatsentut.mopo.data.repository.ExpenseRepository
import com.sentatsentut.mopo.data.repository.GroupPollRepository
import com.sentatsentut.mopo.data.repository.UserRepository

class MopoAppContainer(context: Context) {

    private val appContext = context.applicationContext

    val database: MopoDatabase by lazy {
        MopoDatabase.build(appContext)
    }

    val preferences: MopoPreferencesDataStore by lazy {
        MopoPreferencesDataStore(appContext)
    }

    val backendClient: LocalBackendClient by lazy {
        LocalBackendClient()
    }

    val catalogSeedManager: CatalogSeedManager by lazy {
        CatalogSeedManager(
            context = appContext,
            database = database,
            preferences = preferences
        )
    }

    val authRepository: AuthRepository by lazy {
        AuthRepository(
            accountDao = database.accountDao(),
            foodExpenseDao = database.foodExpenseDao(),
            decisionHistoryDao = database.decisionHistoryDao(),
            restaurantDao = database.restaurantDao(),
            preferences = preferences,
            backendClient = backendClient
        )
    }

    val catalogRepository: CatalogRepository by lazy {
        CatalogRepository(
            restaurantDao = database.restaurantDao(),
            menuItemDao = database.menuItemDao(),
            reviewLinkDao = database.reviewLinkDao(),
            favoriteDao = database.favoriteDao(),
            decisionHistoryDao = database.decisionHistoryDao(),
            preferences = preferences,
            authRepository = authRepository
        )
    }

    val groupPollRepository: GroupPollRepository by lazy {
        GroupPollRepository(
            database = database,
            groupPollDao = database.groupPollDao(),
            restaurantDao = database.restaurantDao(),
            decisionHistoryDao = database.decisionHistoryDao(),
            preferences = preferences,
            authRepository = authRepository
        )
    }

    val expenseRepository: ExpenseRepository by lazy {
        ExpenseRepository(
            foodExpenseDao = database.foodExpenseDao(),
            restaurantDao = database.restaurantDao(),
            preferences = preferences,
            authRepository = authRepository
        )
    }

    val userRepository: UserRepository by lazy {
        UserRepository(
            userProfileDao = database.userProfileDao(),
            accountDao = database.accountDao(),
            favoriteDao = database.favoriteDao(),
            decisionHistoryDao = database.decisionHistoryDao(),
            preferences = preferences,
            authRepository = authRepository
        )
    }
}
