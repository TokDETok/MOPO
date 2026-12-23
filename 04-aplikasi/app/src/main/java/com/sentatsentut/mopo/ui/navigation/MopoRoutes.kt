package com.sentatsentut.mopo.ui.navigation

object MopoRoutes {
    const val AUTH = "auth"
    const val ONBOARDING = "onboarding"
    const val SOLO = "solo"
    const val GROUP_SETUP = "group_setup"
    const val EXPENSES = "expenses"
    const val PROFILE = "profile"

    const val DETAIL = "detail/{restaurantId}"
    fun detailRoute(restaurantId: String): String = "detail/$restaurantId"

    const val GROUP_VOTE = "group_vote/{sessionId}"
    fun groupVoteRoute(sessionId: Long): String = "group_vote/$sessionId"

    const val GROUP_RESULT = "group_result/{sessionId}"
    fun groupResultRoute(sessionId: Long): String = "group_result/$sessionId"

    const val FAV_HISTORY = "fav_history/{initialTab}"
    fun favHistoryRoute(initialTab: Int): String = "fav_history/$initialTab"

    val bottomNavRoutes: Set<String> = setOf(SOLO, GROUP_SETUP, EXPENSES, PROFILE)
}
