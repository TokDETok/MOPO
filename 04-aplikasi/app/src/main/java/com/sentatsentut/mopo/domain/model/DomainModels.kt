package com.sentatsentut.mopo.domain.model

data class RestaurantCardModel(
    val id: String,
    val name: String,
    val primaryCategory: FoodCategory,
    val area: JogjaArea,
    val address: String,
    val latitude: Double,
    val longitude: Double,
    val minPriceIdr: Long,
    val maxPriceIdr: Long,
    val openingHours: String,
    val signatureMenuName: String,
    val signatureMenuPriceIdr: Long,
    val imageAssetName: String,
    val hasRealPriceBadge: Boolean,
    val isFavorite: Boolean,
    val reviewCount: Int,
    val firstReviewUrl: String?,
    val firstReviewHandle: String?,
    val firstReviewTitleId: String?,
    val firstReviewTitleEn: String?,
    val distanceKm: Double
)

data class MenuItemModel(
    val id: String,
    val restaurantId: String,
    val name: String,
    val category: FoodCategory,
    val priceIdr: Long,
    val descriptionId: String,
    val descriptionEn: String,
    val imageAssetName: String,
    val isSignature: Boolean,
    val sortOrder: Int
)

data class ReviewLinkModel(
    val id: String,
    val restaurantId: String,
    val platform: ReviewPlatform,
    val creatorHandle: String,
    val titleId: String,
    val titleEn: String,
    val url: String
)

data class RestaurantDetailModel(
    val restaurant: RestaurantCardModel,
    val descriptionId: String?,
    val descriptionEn: String?,
    val menus: List<MenuItemModel>,
    val reviews: List<ReviewLinkModel>
)

data class VoteTallyModel(
    val restaurantId: String,
    val restaurantName: String,
    val category: FoodCategory,
    val area: JogjaArea,
    val imageAssetName: String,
    val minPriceIdr: Long,
    val maxPriceIdr: Long,
    val voteCount: Int
)

data class CategorySpendingModel(
    val category: FoodCategory,
    val totalIdr: Long,
    val txCount: Int
)

data class ExpensePrefill(
    val editId: Long? = null,
    val foodName: String = "",
    val restaurantId: String? = null,
    val restaurantName: String? = null,
    val amountIdr: Long? = null,
    val category: FoodCategory = FoodCategory.SOUPY,
    val source: ExpenseSource = ExpenseSource.MANUAL,
    val decisionHistoryId: Long? = null,
    val notes: String = "",
    val eatenAt: Long = System.currentTimeMillis()
)

data class UserHabitsSummary(
    val topCategory: FoodCategory? = null,
    val favoriteArea: JogjaArea? = null,
    val avgMealSpendIdr: Long = 0L,
    val totalSoloDecisions: Int = 0,
    val totalGroupDecisions: Int = 0,
    val totalExpensesCount: Int = 0,
    val peakMealSlot: MealSlot? = null,
    val categoryCounts: Map<FoodCategory, Int> = emptyMap(),
    val topRestaurantId: String? = null,
    val topRestaurantName: String? = null,
    val updatedAt: Long = 0L
) {
    val hasActivity: Boolean
        get() = totalSoloDecisions > 0 || totalGroupDecisions > 0 || totalExpensesCount > 0
}

sealed class ValidationError {
    data object BudgetTooLow : ValidationError()
    data object BudgetTooHigh : ValidationError()
    data object MonthlyLessThanDaily : ValidationError()
    data object AmountNotPositive : ValidationError()
    data object AmountTooLarge : ValidationError()
    data object FoodNameEmpty : ValidationError()
    data object ProfileNameEmpty : ValidationError()
    data object GroupMinMembers : ValidationError()
    data object GroupMaxMembers : ValidationError()
    data object GroupDuplicateMember : ValidationError()
    data object GroupMinCandidates : ValidationError()
    data object GroupMinVotePick : ValidationError()
    data object GroupMaxVotePick : ValidationError()
    data object UsernameInvalid : ValidationError()
    data object PasswordInvalid : ValidationError()
    data object EmailInvalid : ValidationError()
    data object UsernameTaken : ValidationError()
    data object InvalidCredentials : ValidationError()
    data object BackendUrlInvalid : ValidationError()
}
