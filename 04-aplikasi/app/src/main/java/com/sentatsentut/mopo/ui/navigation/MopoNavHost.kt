package com.sentatsentut.mopo.ui.navigation

import android.content.Context
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.sentatsentut.mopo.di.MopoAppContainer
import com.sentatsentut.mopo.domain.model.ExpensePrefill
import com.sentatsentut.mopo.ui.i18n.LocalMopoStrings
import com.sentatsentut.mopo.ui.screens.auth.AuthScreen
import com.sentatsentut.mopo.ui.screens.auth.AuthViewModel
import com.sentatsentut.mopo.ui.screens.detail.RestaurantDetailScreen
import com.sentatsentut.mopo.ui.screens.detail.RestaurantDetailViewModel
import com.sentatsentut.mopo.ui.screens.expense.ExpenseTrackerScreen
import com.sentatsentut.mopo.ui.screens.expense.ExpenseViewModel
import com.sentatsentut.mopo.ui.screens.favhistory.FavoritesHistoryScreen
import com.sentatsentut.mopo.ui.screens.favhistory.FavoritesHistoryViewModel
import com.sentatsentut.mopo.ui.screens.group.GroupPollResultScreen
import com.sentatsentut.mopo.ui.screens.group.GroupPollSetupScreen
import com.sentatsentut.mopo.ui.screens.group.GroupPollViewModel
import com.sentatsentut.mopo.ui.screens.group.GroupPollVotingScreen
import com.sentatsentut.mopo.ui.screens.onboarding.OnboardingScreen
import com.sentatsentut.mopo.ui.screens.onboarding.OnboardingViewModel
import com.sentatsentut.mopo.ui.screens.profile.ProfileSettingsScreen
import com.sentatsentut.mopo.ui.screens.profile.ProfileSettingsViewModel
import com.sentatsentut.mopo.ui.screens.solo.SoloHomeScreen
import com.sentatsentut.mopo.ui.screens.solo.SoloHomeViewModel

private data class BottomTabItem(
    val route: String,
    val label: String,
    val icon: ImageVector
)

@Composable
fun MopoAppScaffold(
    appContext: Context,
    container: MopoAppContainer,
    startDestination: String
) {
    val navController = rememberNavController()
    val strings = LocalMopoStrings.current
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    // Shared ViewModel for Group Poll flow (SCR-04 -> SCR-05 -> SCR-06)
    val groupPollViewModel: GroupPollViewModel = viewModel(
        factory = GroupPollViewModel.Factory(container.groupPollRepository)
    )

    // Pending expense prefill handed off from SCR-02, SCR-03, SCR-06, or SCR-08 -> SCR-07
    var pendingExpensePrefill by remember { mutableStateOf<ExpensePrefill?>(null) }

    fun navigateToBottomTab(route: String) {
        navController.navigate(route) {
            popUpTo(MopoRoutes.SOLO) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    fun openExpenseWithPrefill(prefill: ExpensePrefill) {
        pendingExpensePrefill = prefill
        navigateToBottomTab(MopoRoutes.EXPENSES)
    }

    val bottomTabs = listOf(
        BottomTabItem(MopoRoutes.SOLO, strings.navSolo, Icons.Rounded.Restaurant),
        BottomTabItem(MopoRoutes.GROUP_SETUP, strings.navGroup, Icons.Rounded.Groups),
        BottomTabItem(MopoRoutes.EXPENSES, strings.navExpenses, Icons.Rounded.AccountBalanceWallet),
        BottomTabItem(MopoRoutes.PROFILE, strings.navProfile, Icons.Rounded.Person)
    )

    val showBottomBar = currentRoute in MopoRoutes.bottomNavRoutes

    Scaffold(
        bottomBar = {
            if (showBottomBar) {
                NavigationBar {
                    bottomTabs.forEach { tab ->
                        NavigationBarItem(
                            selected = currentRoute == tab.route,
                            onClick = { navigateToBottomTab(tab.route) },
                            icon = { Icon(imageVector = tab.icon, contentDescription = tab.label) },
                            label = { Text(tab.label, maxLines = 1) },
                            alwaysShowLabel = true
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = startDestination,
            modifier = Modifier.padding(bottom = innerPadding.calculateBottomPadding())
        ) {
            // SCR-00: Account Login & Register (Local-First + Optional Local Backend Sync)
            composable(MopoRoutes.AUTH) {
                val vm: AuthViewModel = viewModel(
                    factory = AuthViewModel.Factory(
                        authRepository = container.authRepository,
                        userRepository = container.userRepository
                    )
                )
                AuthScreen(
                    viewModel = vm,
                    onAuthenticated = { onboardingCompleted ->
                        groupPollViewModel.resetForAccountChange()
                        val target = if (onboardingCompleted) MopoRoutes.SOLO else MopoRoutes.ONBOARDING
                        navController.navigate(target) {
                            popUpTo(MopoRoutes.AUTH) { inclusive = true }
                            launchSingleTop = true
                        }
                    }
                )
            }

            // SCR-01: Onboarding & Initial Local Profile
            composable(MopoRoutes.ONBOARDING) {
                val vm: OnboardingViewModel = viewModel(
                    factory = OnboardingViewModel.Factory(container.userRepository)
                )
                OnboardingScreen(
                    viewModel = vm,
                    onComplete = {
                        navController.navigate(MopoRoutes.SOLO) {
                            popUpTo(MopoRoutes.ONBOARDING) { inclusive = true }
                            launchSingleTop = true
                        }
                    }
                )
            }

            // SCR-02: Solo Quick Decision (< 60s)
            composable(MopoRoutes.SOLO) {
                val vm: SoloHomeViewModel = viewModel(
                    factory = SoloHomeViewModel.Factory(
                        appContext = appContext,
                        catalogRepository = container.catalogRepository,
                        expenseRepository = container.expenseRepository,
                        userRepository = container.userRepository
                    )
                )
                SoloHomeScreen(
                    viewModel = vm,
                    onOpenDetail = { restaurantId ->
                        navController.navigate(MopoRoutes.detailRoute(restaurantId))
                    },
                    onOpenExpensesTab = { navigateToBottomTab(MopoRoutes.EXPENSES) },
                    onOpenFavoritesHistory = { tabIdx ->
                        navController.navigate(MopoRoutes.favHistoryRoute(tabIdx))
                    },
                    onLogExpensePrefill = ::openExpenseWithPrefill
                )
            }

            // SCR-03: Restaurant Detail, Menu Cards & TikTok Reviews
            composable(
                route = MopoRoutes.DETAIL,
                arguments = listOf(navArgument("restaurantId") { type = NavType.StringType })
            ) { entry ->
                val restaurantId = entry.arguments?.getString("restaurantId").orEmpty()
                val vm: RestaurantDetailViewModel = viewModel(
                    key = "detail_$restaurantId",
                    factory = RestaurantDetailViewModel.Factory(
                        restaurantId = restaurantId,
                        appContext = appContext,
                        catalogRepository = container.catalogRepository,
                        userRepository = container.userRepository
                    )
                )
                RestaurantDetailScreen(
                    viewModel = vm,
                    onBack = { navController.popBackStack() },
                    onLogExpensePrefill = ::openExpenseWithPrefill
                )
            }

            // SCR-04: Group Poll Setup (Pass-the-Phone)
            composable(MopoRoutes.GROUP_SETUP) {
                GroupPollSetupScreen(
                    viewModel = groupPollViewModel,
                    onStartVoting = { sessionId ->
                        navController.navigate(MopoRoutes.groupVoteRoute(sessionId))
                    },
                    onOpenPastResult = { sessionId ->
                        navController.navigate(MopoRoutes.groupResultRoute(sessionId))
                    }
                )
            }

            // SCR-05: Pass-the-Phone Voting Turn
            composable(
                route = MopoRoutes.GROUP_VOTE,
                arguments = listOf(navArgument("sessionId") { type = NavType.LongType })
            ) { entry ->
                val sessionId = entry.arguments?.getLong("sessionId") ?: 0L
                GroupPollVotingScreen(
                    sessionId = sessionId,
                    viewModel = groupPollViewModel,
                    onPollFinished = { finishedSessionId ->
                        navController.navigate(MopoRoutes.groupResultRoute(finishedSessionId)) {
                            popUpTo(MopoRoutes.GROUP_SETUP) { inclusive = false }
                            launchSingleTop = true
                        }
                    },
                    onCancelled = {
                        navController.popBackStack(MopoRoutes.GROUP_SETUP, inclusive = false)
                    }
                )
            }

            // SCR-06: Group Poll Result & Tie-Breaker
            composable(
                route = MopoRoutes.GROUP_RESULT,
                arguments = listOf(navArgument("sessionId") { type = NavType.LongType })
            ) { entry ->
                val sessionId = entry.arguments?.getLong("sessionId") ?: 0L
                GroupPollResultScreen(
                    sessionId = sessionId,
                    viewModel = groupPollViewModel,
                    onDone = {
                        navController.popBackStack(MopoRoutes.GROUP_SETUP, inclusive = false)
                    },
                    onOpenDetail = { restaurantId ->
                        navController.navigate(MopoRoutes.detailRoute(restaurantId))
                    },
                    onLogExpensePrefill = ::openExpenseWithPrefill
                )
            }

            // SCR-07: Food Expense Tracker
            composable(MopoRoutes.EXPENSES) {
                val vm: ExpenseViewModel = viewModel(
                    factory = ExpenseViewModel.Factory(
                        expenseRepository = container.expenseRepository,
                        userRepository = container.userRepository,
                        catalogRepository = container.catalogRepository
                    )
                )
                ExpenseTrackerScreen(
                    viewModel = vm,
                    pendingPrefill = pendingExpensePrefill,
                    onPrefillConsumed = { pendingExpensePrefill = null }
                )
            }

            // SCR-08: Favorites & Decision History
            composable(
                route = MopoRoutes.FAV_HISTORY,
                arguments = listOf(navArgument("initialTab") { type = NavType.IntType })
            ) { entry ->
                val initialTab = entry.arguments?.getInt("initialTab") ?: 0
                val vm: FavoritesHistoryViewModel = viewModel(
                    factory = FavoritesHistoryViewModel.Factory(
                        appContext = appContext,
                        userRepository = container.userRepository,
                        catalogRepository = container.catalogRepository
                    )
                )
                FavoritesHistoryScreen(
                    initialTab = initialTab,
                    viewModel = vm,
                    onBack = { navController.popBackStack() },
                    onOpenDetail = { restaurantId ->
                        navController.navigate(MopoRoutes.detailRoute(restaurantId))
                    },
                    onExploreSolo = { navigateToBottomTab(MopoRoutes.SOLO) },
                    onLogExpensePrefill = ::openExpenseWithPrefill
                )
            }

            // SCR-09: Local Profile, Eating Habits, Account & Backend Sync Settings
            composable(MopoRoutes.PROFILE) {
                val vm: ProfileSettingsViewModel = viewModel(
                    factory = ProfileSettingsViewModel.Factory(
                        userRepository = container.userRepository,
                        authRepository = container.authRepository
                    )
                )
                ProfileSettingsScreen(
                    viewModel = vm,
                    onOpenFavoritesHistory = { tabIdx ->
                        navController.navigate(MopoRoutes.favHistoryRoute(tabIdx))
                    },
                    onReopenOnboarding = {
                        navController.navigate(MopoRoutes.ONBOARDING)
                    },
                    onLoggedOut = {
                        pendingExpensePrefill = null
                        groupPollViewModel.resetForAccountChange()
                        navController.navigate(MopoRoutes.AUTH) {
                            popUpTo(0) { inclusive = true }
                            launchSingleTop = true
                        }
                    }
                )
            }
        }
    }
}
