package com.sentatsentut.mopo.ui.preview

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.tooling.preview.Preview
import com.sentatsentut.mopo.data.local.entity.FoodExpenseEntity
import com.sentatsentut.mopo.data.local.entity.GroupSessionEntity
import com.sentatsentut.mopo.data.local.entity.RestaurantEntity
import com.sentatsentut.mopo.data.local.prefs.MopoPreferences
import com.sentatsentut.mopo.data.repository.GroupPollSessionView
import com.sentatsentut.mopo.domain.model.AppLanguage
import com.sentatsentut.mopo.domain.model.BackendSyncStatus
import com.sentatsentut.mopo.domain.model.CategorySpendingModel
import com.sentatsentut.mopo.domain.model.ExpensePeriod
import com.sentatsentut.mopo.domain.model.ExpenseSource
import com.sentatsentut.mopo.domain.model.FoodCategory
import com.sentatsentut.mopo.domain.model.GroupSessionStatus
import com.sentatsentut.mopo.domain.model.JogjaArea
import com.sentatsentut.mopo.domain.model.MealSlot
import com.sentatsentut.mopo.domain.model.MenuItemModel
import com.sentatsentut.mopo.domain.model.RestaurantCardModel
import com.sentatsentut.mopo.domain.model.RestaurantDetailModel
import com.sentatsentut.mopo.domain.model.ReviewLinkModel
import com.sentatsentut.mopo.domain.model.ReviewPlatform
import com.sentatsentut.mopo.domain.model.ThemeMode
import com.sentatsentut.mopo.domain.model.UserHabitsSummary
import com.sentatsentut.mopo.domain.model.VoteTallyModel
import com.sentatsentut.mopo.domain.model.WinnerResolutionMethod
import com.sentatsentut.mopo.ui.i18n.LocalMopoStrings
import com.sentatsentut.mopo.ui.i18n.stringsForLanguage
import com.sentatsentut.mopo.ui.screens.auth.AuthMode
import com.sentatsentut.mopo.ui.screens.auth.AuthScreenContent
import com.sentatsentut.mopo.ui.screens.auth.AuthUiState
import com.sentatsentut.mopo.ui.screens.detail.RestaurantDetailScreenContent
import com.sentatsentut.mopo.ui.screens.detail.RestaurantDetailUiState
import com.sentatsentut.mopo.ui.screens.expense.ExpenseTrackerScreenContent
import com.sentatsentut.mopo.ui.screens.expense.ExpenseTrackerUiState
import com.sentatsentut.mopo.ui.screens.group.GroupPollResultScreenContent
import com.sentatsentut.mopo.ui.screens.group.GroupPollSetupScreenContent
import com.sentatsentut.mopo.ui.screens.group.GroupSetupUiState
import com.sentatsentut.mopo.ui.screens.onboarding.OnboardingScreenContent
import com.sentatsentut.mopo.ui.screens.onboarding.OnboardingUiState
import com.sentatsentut.mopo.ui.screens.profile.ProfileDraftState
import com.sentatsentut.mopo.ui.screens.profile.ProfileSettingsScreenContent
import com.sentatsentut.mopo.ui.screens.profile.ProfileSettingsUiState
import com.sentatsentut.mopo.ui.screens.solo.SoloFilterState
import com.sentatsentut.mopo.ui.screens.solo.SoloHomeScreenContent
import com.sentatsentut.mopo.ui.screens.solo.SoloHomeUiState
import com.sentatsentut.mopo.ui.theme.MopoTheme
import java.time.LocalDate

@Composable
private fun MopoPreviewWrapper(
    language: AppLanguage = AppLanguage.INDONESIAN,
    themeMode: ThemeMode = ThemeMode.LIGHT,
    content: @Composable () -> Unit
) {
    MopoTheme(themeMode = themeMode) {
        CompositionLocalProvider(
            LocalMopoStrings provides stringsForLanguage(language),
            content = content
        )
    }
}

private object MopoPreviewSamples {
    val sampleTimestamp: Long = 1_797_310_800_000L

    val sotoCard = RestaurantCardModel(
        id = "jogja_ugm_001",
        name = "Warung Soto Pogung Sari",
        primaryCategory = FoodCategory.SOUPY,
        area = JogjaArea.UGM_POGUNG,
        address = "Jl. Pogung Baru Blok C, Sleman",
        latitude = -7.7605,
        longitude = 110.3732,
        minPriceIdr = 10_000L,
        maxPriceIdr = 17_000L,
        openingHours = "06:30 – 16:00 WIB",
        signatureMenuName = "Soto Ayam Kampung",
        signatureMenuPriceIdr = 12_000L,
        imageAssetName = "soto_ayam.jpg",
        hasRealPriceBadge = true,
        isFavorite = true,
        reviewCount = 2,
        firstReviewUrl = "https://www.tiktok.com/@foodandtraveljogja/photo/7634384151638035730",
        firstReviewHandle = "@foodandtraveljogja",
        firstReviewTitleId = "Review soto ayam kampung populer Jogja",
        firstReviewTitleEn = "Popular Jogja clear chicken soto review",
        distanceKm = 0.5
    )

    val penyetanCard = RestaurantCardModel(
        id = "jogja_ugm_005",
        name = "Penyetan Sambal Pogung",
        primaryCategory = FoodCategory.FRIED,
        area = JogjaArea.UGM_POGUNG,
        address = "Jl. Pogung Dalangan No. 18, Sleman",
        latitude = -7.7634,
        longitude = 110.3718,
        minPriceIdr = 12_000L,
        maxPriceIdr = 21_000L,
        openingHours = "10:00 – 22:00 WIB",
        signatureMenuName = "Ayam Geprek Sambal Bawang",
        signatureMenuPriceIdr = 16_000L,
        imageAssetName = "ayam_geprek.png",
        hasRealPriceBadge = true,
        isFavorite = false,
        reviewCount = 1,
        firstReviewUrl = "https://notes.tiktok.com/@awliapra/7394388163982311952?region=id",
        firstReviewHandle = "@awliapra",
        firstReviewTitleId = "Review ayam geprek & kuliner mahasiswa area Pogung",
        firstReviewTitleEn = "Pogung student favorite ayam geprek review",
        distanceKm = 0.7
    )

    val ayamBakarCard = RestaurantCardModel(
        id = "jogja_gejayan_016",
        name = "Ayam Bakar Madu Gejayan",
        primaryCategory = FoodCategory.GRILLED,
        area = JogjaArea.GEJAYAN,
        address = "Jl. Cenderawasih, Gejayan",
        latitude = -7.7704,
        longitude = 110.3881,
        minPriceIdr = 15_000L,
        maxPriceIdr = 25_000L,
        openingHours = "10:00 – 21:30 WIB",
        signatureMenuName = "Paket Ayam Bakar Madu + Nasi",
        signatureMenuPriceIdr = 19_000L,
        imageAssetName = "ayam_bakar_madu.jpg",
        hasRealPriceBadge = true,
        isFavorite = true,
        reviewCount = 1,
        firstReviewUrl = "https://www.tiktok.com/@jogjatreats/video/7372428613437550853",
        firstReviewHandle = "@jogjatreats",
        firstReviewTitleId = "Review ayam bakar gurih & bumbu meresap di Jogja",
        firstReviewTitleEn = "Savory marinated grilled chicken review in Jogja",
        distanceKm = 1.1
    )

    val soloUiState = SoloHomeUiState(
        userName = "Rina",
        dailyBudgetIdr = 50_000L,
        spentTodayIdr = 28_000L,
        favoriteCount = 2,
        filter = SoloFilterState(
            category = null,
            area = null,
            maxBudgetIdr = 25_000L
        ),
        restaurants = listOf(sotoCard, penyetanCard, ayamBakarCard)
    )

    val detailUiState = RestaurantDetailUiState(
        detail = RestaurantDetailModel(
            restaurant = sotoCard,
            descriptionId = "Soto kuah bening gurih dengan porsi pas untuk mahasiswa sekitar UGM.",
            descriptionEn = "Savory clear-broth chicken soto at student-friendly warung prices near UGM.",
            menus = listOf(
                MenuItemModel(
                    id = "menu_ugm_001_a",
                    restaurantId = "jogja_ugm_001",
                    name = "Soto Ayam Kampung",
                    category = FoodCategory.SOUPY,
                    priceIdr = 12_000L,
                    descriptionId = "Kuah bening hangat, porsi pas mahasiswa",
                    descriptionEn = "Warm clear broth, filling student portion",
                    imageAssetName = "soto_ayam.jpg",
                    isSignature = true,
                    sortOrder = 1
                ),
                MenuItemModel(
                    id = "menu_ugm_001_b",
                    restaurantId = "jogja_ugm_001",
                    name = "Soto Daging Sapi",
                    category = FoodCategory.SOUPY,
                    priceIdr = 16_000L,
                    descriptionId = "Potongan daging empuk dengan nasi hangat",
                    descriptionEn = "Tender beef slices served with warm steamed rice",
                    imageAssetName = "soto_daging.jpg",
                    isSignature = false,
                    sortOrder = 2
                ),
                MenuItemModel(
                    id = "menu_ugm_001_c",
                    restaurantId = "jogja_ugm_001",
                    name = "Tempe Mendoan + Es Teh Kampul",
                    category = FoodCategory.FRIED,
                    priceIdr = 5_000L,
                    descriptionId = "Pendamping hemat favorit sarapan pagi",
                    descriptionEn = "Affordable crispy side and fresh lime iced tea",
                    imageAssetName = "mendoan.jpg",
                    isSignature = false,
                    sortOrder = 3
                )
            ),
            reviews = listOf(
                ReviewLinkModel(
                    id = "rev_ugm_001_a",
                    restaurantId = "jogja_ugm_001",
                    platform = ReviewPlatform.TIKTOK,
                    creatorHandle = "@foodandtraveljogja",
                    titleId = "Review soto ayam kampung populer Jogja",
                    titleEn = "Popular Jogja clear chicken soto review",
                    url = "https://www.tiktok.com/@foodandtraveljogja/photo/7634384151638035730"
                ),
                ReviewLinkModel(
                    id = "rev_ugm_001_b",
                    restaurantId = "jogja_ugm_001",
                    platform = ReviewPlatform.TIKTOK,
                    creatorHandle = "@aasslliiinaa",
                    titleId = "Review sarapan soto segar khas Jogja",
                    titleEn = "Fresh morning soto breakfast review in Jogja",
                    url = "https://www.tiktok.com/@aasslliiinaa/photo/7690229449102494983"
                )
            )
        ),
        selectedMenuIds = setOf("menu_ugm_001_a", "menu_ugm_001_c"),
        isLoading = false
    )

    val sotoEntity = RestaurantEntity(
        id = "jogja_ugm_001",
        name = "Warung Soto Pogung Sari",
        primaryCategory = FoodCategory.SOUPY,
        area = JogjaArea.UGM_POGUNG,
        address = "Jl. Pogung Baru Blok C, Sleman",
        latitude = -7.7605,
        longitude = 110.3732,
        minPriceIdr = 10_000L,
        maxPriceIdr = 17_000L,
        openingHours = "06:30 – 16:00 WIB",
        signatureMenuName = "Soto Ayam Kampung",
        signatureMenuPriceIdr = 12_000L,
        imageAssetName = "soto_ayam.jpg",
        updatedAt = sampleTimestamp
    )

    val penyetanEntity = RestaurantEntity(
        id = "jogja_ugm_005",
        name = "Penyetan Sambal Pogung",
        primaryCategory = FoodCategory.FRIED,
        area = JogjaArea.UGM_POGUNG,
        address = "Jl. Pogung Dalangan No. 18, Sleman",
        latitude = -7.7634,
        longitude = 110.3718,
        minPriceIdr = 12_000L,
        maxPriceIdr = 21_000L,
        openingHours = "10:00 – 22:00 WIB",
        signatureMenuName = "Ayam Geprek Sambal Bawang",
        signatureMenuPriceIdr = 16_000L,
        imageAssetName = "ayam_geprek.png",
        updatedAt = sampleTimestamp
    )

    val groupResultView = GroupPollSessionView(
        session = GroupSessionEntity(
            id = 1L,
            sessionName = "Makan Siang Panitia",
            memberNames = listOf("Andi", "Bela", "Candra", "Dina"),
            memberCount = 4,
            maxBudgetIdr = 25_000L,
            selectedArea = JogjaArea.UGM_POGUNG.name,
            selectedCategories = FoodCategory.coreCategories,
            candidateRestaurantIds = listOf("jogja_ugm_001", "jogja_ugm_005", "jogja_gejayan_016"),
            status = GroupSessionStatus.COMPLETED,
            currentVoterIndex = 4,
            winnerRestaurantId = "jogja_ugm_001",
            winnerRestaurantNameSnapshot = "Warung Soto Pogung Sari",
            resolutionMethod = WinnerResolutionMethod.MAJORITY,
            durationSeconds = 125,
            createdAt = sampleTimestamp - 125_000L,
            completedAt = sampleTimestamp
        ),
        candidates = listOf(sotoEntity, penyetanEntity),
        tallies = listOf(
            VoteTallyModel(
                restaurantId = "jogja_ugm_001",
                restaurantName = "Warung Soto Pogung Sari",
                category = FoodCategory.SOUPY,
                area = JogjaArea.UGM_POGUNG,
                imageAssetName = "soto_ayam.jpg",
                minPriceIdr = 10_000L,
                maxPriceIdr = 17_000L,
                voteCount = 3
            ),
            VoteTallyModel(
                restaurantId = "jogja_ugm_005",
                restaurantName = "Penyetan Sambal Pogung",
                category = FoodCategory.FRIED,
                area = JogjaArea.UGM_POGUNG,
                imageAssetName = "ayam_geprek.png",
                minPriceIdr = 12_000L,
                maxPriceIdr = 21_000L,
                voteCount = 2
            ),
            VoteTallyModel(
                restaurantId = "jogja_gejayan_016",
                restaurantName = "Ayam Bakar Madu Gejayan",
                category = FoodCategory.GRILLED,
                area = JogjaArea.GEJAYAN,
                imageAssetName = "ayam_bakar_madu.jpg",
                minPriceIdr = 15_000L,
                maxPriceIdr = 25_000L,
                voteCount = 1
            )
        ),
        tiedCandidateIds = emptyList(),
        winner = sotoEntity
    )

    val expenseUiState = ExpenseTrackerUiState(
        period = ExpensePeriod.DAILY,
        anchorDate = LocalDate.of(2026, 12, 16),
        dailyBudgetIdr = 50_000L,
        monthlyBudgetIdr = 1_500_000L,
        totalSpentIdr = 40_000L,
        categoryBreakdown = listOf(
            CategorySpendingModel(FoodCategory.SOUPY, 12_000L, 1),
            CategorySpendingModel(FoodCategory.FRIED, 16_000L, 1),
            CategorySpendingModel(FoodCategory.BOILED, 12_000L, 1)
        ),
        expenses = listOf(
            FoodExpenseEntity(
                id = 1L,
                amountIdr = 16_000L,
                foodName = "Ayam Geprek Sambal Bawang",
                restaurantId = "jogja_ugm_005",
                restaurantName = "Penyetan Sambal Pogung",
                category = FoodCategory.FRIED,
                source = ExpenseSource.GROUP,
                notes = "Makan bareng panitia",
                eatenAt = sampleTimestamp,
                createdAt = sampleTimestamp,
                updatedAt = sampleTimestamp
            ),
            FoodExpenseEntity(
                id = 2L,
                amountIdr = 12_000L,
                foodName = "Soto Ayam Kampung",
                restaurantId = "jogja_ugm_001",
                restaurantName = "Warung Soto Pogung Sari",
                category = FoodCategory.SOUPY,
                source = ExpenseSource.SOLO,
                notes = "Tambah es teh kampul",
                eatenAt = sampleTimestamp - 18_000_000L,
                createdAt = sampleTimestamp - 18_000_000L,
                updatedAt = sampleTimestamp - 18_000_000L
            ),
            FoodExpenseEntity(
                id = 3L,
                amountIdr = 12_000L,
                foodName = "Mie Rebus Telur Sawi",
                restaurantId = "jogja_ugm_009",
                restaurantName = "Warmindo Rebusan Pogung",
                category = FoodCategory.BOILED,
                source = ExpenseSource.MANUAL,
                notes = "Sarapan cepat sebelum kelas",
                eatenAt = sampleTimestamp - 32_000_000L,
                createdAt = sampleTimestamp - 32_000_000L,
                updatedAt = sampleTimestamp - 32_000_000L
            )
        )
    )

    val authLoginUiState = AuthUiState(
        mode = AuthMode.LOGIN,
        username = "rina_ugm",
        password = "",
        backendStatus = BackendSyncStatus.CONNECTED
    )

    val authRegisterUiState = AuthUiState(
        mode = AuthMode.REGISTER,
        username = "bima_jogja",
        displayName = "Bima Pratama",
        email = "bima@mopo.local",
        password = "",
        backendStatus = BackendSyncStatus.OFFLINE_LOCAL
    )

    val profileUiState = ProfileSettingsUiState(
        activeAccountId = "acc_preview_rina",
        username = "rina_ugm",
        email = "rina@mopo.local",
        savedName = "Rina",
        savedAreaCode = JogjaArea.UGM_POGUNG.name,
        savedDailyBudgetIdr = 50_000L,
        savedMonthlyBudgetIdr = 1_500_000L,
        favoriteCount = 3,
        historyCount = 5,
        language = AppLanguage.INDONESIAN,
        themeMode = ThemeMode.LIGHT,
        useLocalGps = true,
        habits = UserHabitsSummary(
            topCategory = FoodCategory.SOUPY,
            categoryCounts = mapOf(
                FoodCategory.SOUPY to 5,
                FoodCategory.FRIED to 3,
                FoodCategory.BOILED to 2
            ),
            favoriteArea = JogjaArea.UGM_POGUNG,
            avgMealSpendIdr = 16_500L,
            totalSoloDecisions = 8,
            totalGroupDecisions = 2,
            totalExpensesCount = 10,
            peakMealSlot = MealSlot.LUNCH,
            topRestaurantId = "jogja_ugm_001",
            topRestaurantName = "Warung Soto Pogung Sari",
            updatedAt = sampleTimestamp
        ),
        backendStatus = BackendSyncStatus.CONNECTED,
        backendUrlText = MopoPreferences.DEFAULT_BACKEND_BASE_URL,
        lastSyncAt = sampleTimestamp,
        draft = ProfileDraftState(
            boundAccountId = "acc_preview_rina",
            displayName = "Rina",
            selectedAreaCode = JogjaArea.UGM_POGUNG.name,
            dailyBudgetText = "50000",
            monthlyBudgetText = "1500000"
        )
    )

    val onboardingUiState = OnboardingUiState(
        displayName = "Rina",
        selectedAreaCode = JogjaArea.UGM_POGUNG.name,
        dailyBudgetText = "50000",
        monthlyBudgetText = "1500000"
    )

    val groupSetupUiState = GroupSetupUiState(
        sessionName = "Makan Siang Panitia",
        members = listOf("Andi", "Bela", "Candra", "Dina"),
        maxBudgetIdr = 25_000L,
        eligibleRestaurants = listOf(sotoEntity, penyetanEntity),
        selectedCandidateIds = listOf("jogja_ugm_001", "jogja_ugm_005")
    )
}

@Preview(
    name = "SCR-00 Auth Login (Light • ID)",
    showSystemUi = true,
    showBackground = true
)
@Composable
fun PreviewAuthLogin() {
    MopoPreviewWrapper(
        language = AppLanguage.INDONESIAN,
        themeMode = ThemeMode.LIGHT
    ) {
        AuthScreenContent(uiState = MopoPreviewSamples.authLoginUiState)
    }
}

@Preview(
    name = "SCR-00 Auth Register (Light • ID)",
    showSystemUi = true,
    showBackground = true
)
@Composable
fun PreviewAuthRegister() {
    MopoPreviewWrapper(
        language = AppLanguage.INDONESIAN,
        themeMode = ThemeMode.LIGHT
    ) {
        AuthScreenContent(uiState = MopoPreviewSamples.authRegisterUiState)
    }
}

@Preview(
    name = "SCR-02 Solo Home (Light • ID)",
    showSystemUi = true,
    showBackground = true
)
@Composable
fun PreviewSoloHomeLightId() {
    MopoPreviewWrapper(
        language = AppLanguage.INDONESIAN,
        themeMode = ThemeMode.LIGHT
    ) {
        SoloHomeScreenContent(uiState = MopoPreviewSamples.soloUiState)
    }
}

@Preview(
    name = "SCR-02 Solo Home (Dark • EN)",
    showSystemUi = true,
    showBackground = true
)
@Composable
fun PreviewSoloHomeDarkEn() {
    MopoPreviewWrapper(
        language = AppLanguage.ENGLISH,
        themeMode = ThemeMode.DARK
    ) {
        SoloHomeScreenContent(uiState = MopoPreviewSamples.soloUiState)
    }
}

@Preview(
    name = "SCR-03 Restaurant Detail & TikTok",
    showSystemUi = true,
    showBackground = true
)
@Composable
fun PreviewRestaurantDetail() {
    MopoPreviewWrapper(
        language = AppLanguage.INDONESIAN,
        themeMode = ThemeMode.LIGHT
    ) {
        RestaurantDetailScreenContent(uiState = MopoPreviewSamples.detailUiState)
    }
}

@Preview(
    name = "SCR-04 Group Poll Setup",
    showSystemUi = true,
    showBackground = true
)
@Composable
fun PreviewGroupPollSetup() {
    MopoPreviewWrapper(
        language = AppLanguage.INDONESIAN,
        themeMode = ThemeMode.LIGHT
    ) {
        GroupPollSetupScreenContent(uiState = MopoPreviewSamples.groupSetupUiState)
    }
}

@Preview(
    name = "SCR-06 Group Poll Result",
    showSystemUi = true,
    showBackground = true
)
@Composable
fun PreviewGroupPollResult() {
    MopoPreviewWrapper(
        language = AppLanguage.INDONESIAN,
        themeMode = ThemeMode.LIGHT
    ) {
        GroupPollResultScreenContent(uiState = MopoPreviewSamples.groupResultView)
    }
}

@Preview(
    name = "SCR-07 Food Expense Tracker",
    showSystemUi = true,
    showBackground = true
)
@Composable
fun PreviewExpenseTracker() {
    MopoPreviewWrapper(
        language = AppLanguage.INDONESIAN,
        themeMode = ThemeMode.LIGHT
    ) {
        ExpenseTrackerScreenContent(uiState = MopoPreviewSamples.expenseUiState)
    }
}

@Preview(
    name = "SCR-09 Profile & Settings",
    showSystemUi = true,
    showBackground = true
)
@Composable
fun PreviewProfileSettings() {
    MopoPreviewWrapper(
        language = AppLanguage.INDONESIAN,
        themeMode = ThemeMode.LIGHT
    ) {
        ProfileSettingsScreenContent(uiState = MopoPreviewSamples.profileUiState)
    }
}

@Preview(
    name = "SCR-01 Onboarding Setup",
    showSystemUi = true,
    showBackground = true
)
@Composable
fun PreviewOnboarding() {
    MopoPreviewWrapper(
        language = AppLanguage.INDONESIAN,
        themeMode = ThemeMode.LIGHT
    ) {
        OnboardingScreenContent(
            uiState = MopoPreviewSamples.onboardingUiState,
            onLanguageSelected = {},
            onNameChanged = {},
            onDailyBudgetChanged = {},
            onMonthlyBudgetChanged = {},
            onSelectDailyPreset = {},
            onAreaSelected = {},
            onSaveAndContinue = {},
            onSkip = {}
        )
    }
}
