package com.sentatsentut.mopo.data.local

import androidx.room.TypeConverter
import com.sentatsentut.mopo.domain.model.DecisionMode
import com.sentatsentut.mopo.domain.model.ExpenseSource
import com.sentatsentut.mopo.domain.model.FoodCategory
import com.sentatsentut.mopo.domain.model.GroupSessionStatus
import com.sentatsentut.mopo.domain.model.JogjaArea
import com.sentatsentut.mopo.domain.model.ReviewPlatform
import com.sentatsentut.mopo.domain.model.WinnerResolutionMethod
import org.json.JSONArray

class MopoTypeConverters {

    @TypeConverter
    fun fromFoodCategory(value: FoodCategory): String = value.name

    @TypeConverter
    fun toFoodCategory(value: String): FoodCategory = FoodCategory.fromNameSafe(value)

    @TypeConverter
    fun fromJogjaArea(value: JogjaArea): String = value.name

    @TypeConverter
    fun toJogjaArea(value: String): JogjaArea = JogjaArea.fromNameSafe(value)

    @TypeConverter
    fun fromReviewPlatform(value: ReviewPlatform): String = value.name

    @TypeConverter
    fun toReviewPlatform(value: String): ReviewPlatform = ReviewPlatform.fromNameSafe(value)

    @TypeConverter
    fun fromGroupSessionStatus(value: GroupSessionStatus): String = value.name

    @TypeConverter
    fun toGroupSessionStatus(value: String): GroupSessionStatus = GroupSessionStatus.fromNameSafe(value)

    @TypeConverter
    fun fromWinnerResolutionMethod(value: WinnerResolutionMethod?): String? = value?.name

    @TypeConverter
    fun toWinnerResolutionMethod(value: String?): WinnerResolutionMethod? =
        WinnerResolutionMethod.fromNameSafeOrNull(value)

    @TypeConverter
    fun fromExpenseSource(value: ExpenseSource): String = value.name

    @TypeConverter
    fun toExpenseSource(value: String): ExpenseSource = ExpenseSource.fromNameSafe(value)

    @TypeConverter
    fun fromDecisionMode(value: DecisionMode): String = value.name

    @TypeConverter
    fun toDecisionMode(value: String): DecisionMode = DecisionMode.fromNameSafe(value)

    @TypeConverter
    fun fromStringList(value: List<String>): String {
        val array = JSONArray()
        value.forEach { array.put(it) }
        return array.toString()
    }

    @TypeConverter
    fun toStringList(raw: String): List<String> {
        if (raw.isBlank()) return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            List(array.length()) { idx -> array.optString(idx, "") }
                .filter { it.isNotEmpty() }
        }.getOrDefault(emptyList())
    }

    @TypeConverter
    fun fromFoodCategoryList(value: List<FoodCategory>): String {
        val array = JSONArray()
        value.forEach { array.put(it.name) }
        return array.toString()
    }

    @TypeConverter
    fun toFoodCategoryList(raw: String): List<FoodCategory> {
        if (raw.isBlank()) return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            List(array.length()) { idx -> FoodCategory.fromNameSafe(array.optString(idx, "")) }
        }.getOrDefault(emptyList())
    }
}
