package com.sentatsentut.mopo.domain.model

enum class FoodCategory {
    SOUPY,
    FRIED,
    BOILED,
    GRILLED,
    OTHER;

    companion object {
        val coreCategories: List<FoodCategory> = listOf(SOUPY, FRIED, BOILED, GRILLED)
        fun fromNameSafe(raw: String?): FoodCategory =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: OTHER
        fun fromNameOrNull(raw: String?): FoodCategory? =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) }
    }
}

enum class JogjaArea(
    val displayName: String,
    val centerLat: Double,
    val centerLng: Double
) {
    UGM_POGUNG("UGM / Pogung", -7.7628, 110.3736),
    GEJAYAN("Gejayan", -7.7720, 110.3895),
    JAKAL("Jakal", -7.7340, 110.3890),
    SETURAN("Seturan", -7.7705, 110.4100),
    UMY_KASIHAN("UMY / Kasihan", -7.8112, 110.3218),
    CONDONGCATUR("Condongcatur", -7.7560, 110.4025),
    MALIOBORO_KOTA("Malioboro / Kota", -7.7928, 110.3658);

    companion object {
        const val ALL_DIY_CODE = "ALL_DIY"

        fun fromCodeOrNull(code: String?): JogjaArea? {
            if (code.isNullOrBlank() || code == ALL_DIY_CODE) return null
            return entries.firstOrNull { it.name.equals(code, ignoreCase = true) }
        }

        fun fromNameSafe(raw: String?): JogjaArea =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: UGM_POGUNG
    }
}

enum class MealSlot {
    BREAKFAST,
    LUNCH,
    SNACK,
    DINNER,
    LATE_NIGHT;

    companion object {
        fun fromNameOrNull(raw: String?): MealSlot? =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) }
    }
}

enum class HabitEventType {
    SOLO_DECISION,
    GROUP_DECISION,
    EXPENSE_LOGGED,
    FAVORITE_ADDED
}

enum class BackendSyncStatus {
    OFFLINE_LOCAL,
    CONNECTED,
    SYNCING
}

enum class ReviewPlatform {
    TIKTOK,
    INSTAGRAM,
    YOUTUBE,
    GOOGLE_MAPS,
    OTHER;

    companion object {
        fun fromNameSafe(raw: String?): ReviewPlatform =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: OTHER
    }
}

enum class GroupSessionStatus {
    ONGOING,
    TIE_PENDING,
    COMPLETED,
    CANCELLED;

    companion object {
        fun fromNameSafe(raw: String?): GroupSessionStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: ONGOING
    }
}

enum class WinnerResolutionMethod {
    MAJORITY,
    TIE_RANDOM,
    TIE_HOST_PICK;

    companion object {
        fun fromNameSafeOrNull(raw: String?): WinnerResolutionMethod? =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) }
    }
}

enum class ExpenseSource {
    SOLO,
    GROUP,
    MANUAL;

    companion object {
        fun fromNameSafe(raw: String?): ExpenseSource =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: MANUAL
    }
}

enum class DecisionMode {
    SOLO,
    GROUP;

    companion object {
        fun fromNameSafe(raw: String?): DecisionMode =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: SOLO
    }
}

enum class AppLanguage(val code: String) {
    INDONESIAN("id"),
    ENGLISH("en");

    companion object {
        fun fromCode(code: String?): AppLanguage =
            if (code.equals("en", ignoreCase = true)) ENGLISH else INDONESIAN
    }
}

enum class ThemeMode(val code: String) {
    LIGHT("light"),
    DARK("dark"),
    SYSTEM("system");

    companion object {
        fun fromCode(code: String?): ThemeMode =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: LIGHT
    }
}

enum class ExpensePeriod {
    DAILY,
    WEEKLY,
    MONTHLY
}

enum class SoloSortMode {
    NEAREST,
    CHEAPEST
}
