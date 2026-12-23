package com.sentatsentut.mopo.domain.util

import com.sentatsentut.mopo.data.local.entity.DecisionHistoryEntity
import com.sentatsentut.mopo.data.local.entity.FoodExpenseEntity
import com.sentatsentut.mopo.data.local.entity.UserHabitsEntity
import com.sentatsentut.mopo.domain.model.DecisionMode
import com.sentatsentut.mopo.domain.model.FoodCategory
import com.sentatsentut.mopo.domain.model.JogjaArea
import com.sentatsentut.mopo.domain.model.MealSlot
import com.sentatsentut.mopo.domain.model.UserHabitsSummary
import java.time.Instant
import java.time.ZoneId

/**
 * Pure local eating-habits aggregator per account.
 * Compatible with both Android runtime and JVM unit tests (zero external JSON library dependency).
 */
object HabitsAggregator {

    private val WIB_ZONE: ZoneId = ZoneId.of("Asia/Jakarta")

    fun inferMealSlot(epochMillis: Long, zoneId: ZoneId = WIB_ZONE): MealSlot {
        val hour = Instant.ofEpochMilli(epochMillis).atZone(zoneId).hour
        return when (hour) {
            in 5..10 -> MealSlot.BREAKFAST
            in 11..14 -> MealSlot.LUNCH
            in 15..17 -> MealSlot.SNACK
            in 18..21 -> MealSlot.DINNER
            else -> MealSlot.LATE_NIGHT
        }
    }

    fun computeHabits(
        accountId: String,
        expenses: List<FoodExpenseEntity>,
        decisions: List<DecisionHistoryEntity>,
        restaurantAreaLookup: Map<String, JogjaArea>,
        nowMillis: Long = System.currentTimeMillis()
    ): UserHabitsEntity {
        val catCounts = mutableMapOf<FoodCategory, Int>().apply {
            FoodCategory.entries.forEach { put(it, 0) }
        }
        val areaCounts = mutableMapOf<JogjaArea, Int>()
        val slotCounts = mutableMapOf<MealSlot, Int>()
        val restCounts = mutableMapOf<String, Int>()
        val restNames = mutableMapOf<String, String>()

        var soloCount = 0
        var groupCount = 0

        for (d in decisions) {
            when (d.mode) {
                DecisionMode.SOLO -> soloCount++
                DecisionMode.GROUP -> groupCount++
            }
            catCounts[d.categorySnapshot] = (catCounts[d.categorySnapshot] ?: 0) + 1
            JogjaArea.fromCodeOrNull(d.areaSnapshot)?.let { area ->
                areaCounts[area] = (areaCounts[area] ?: 0) + 1
            }
            val slot = inferMealSlot(d.decidedAt)
            slotCounts[slot] = (slotCounts[slot] ?: 0) + 1
            val rid = d.restaurantId
            if (!rid.isNullOrBlank()) {
                restCounts[rid] = (restCounts[rid] ?: 0) + 1
                if (d.restaurantNameSnapshot.isNotBlank()) {
                    restNames[rid] = d.restaurantNameSnapshot
                }
            }
        }

        var expenseSum = 0L
        var expenseCount = 0
        for (ex in expenses) {
            if (ex.amountIdr > 0L) {
                expenseSum += ex.amountIdr
                expenseCount++
            }
            catCounts[ex.category] = (catCounts[ex.category] ?: 0) + 1
            val slot = inferMealSlot(ex.eatenAt)
            slotCounts[slot] = (slotCounts[slot] ?: 0) + 1
            val rid = ex.restaurantId
            if (!rid.isNullOrBlank()) {
                restCounts[rid] = (restCounts[rid] ?: 0) + 1
                if (!ex.restaurantName.isNullOrBlank()) {
                    restNames[rid] = ex.restaurantName
                }
                restaurantAreaLookup[rid]?.let { area ->
                    areaCounts[area] = (areaCounts[area] ?: 0) + 1
                }
            }
        }

        val avgSpendIdr: Long = if (expenseCount > 0) expenseSum / expenseCount.toLong() else 0L

        val topCat = catCounts.entries
            .filter { it.value > 0 }
            .maxWithOrNull(compareBy<Map.Entry<FoodCategory, Int>> { it.value }.thenByDescending { it.key.ordinal })
            ?.key

        val favArea = areaCounts.entries
            .maxWithOrNull(compareBy<Map.Entry<JogjaArea, Int>> { it.value }.thenByDescending { it.key.ordinal })
            ?.key

        val peakSlot = slotCounts.entries
            .maxWithOrNull(compareBy<Map.Entry<MealSlot, Int>> { it.value }.thenByDescending { it.key.ordinal })
            ?.key

        val topRestId = restCounts.entries
            .maxByOrNull { it.value }
            ?.key

        return UserHabitsEntity(
            accountId = accountId,
            topCategory = topCat?.name,
            favoriteArea = favArea?.name,
            avgMealSpendIdr = avgSpendIdr,
            totalSoloDecisions = soloCount,
            totalGroupDecisions = groupCount,
            totalExpensesCount = expenseCount,
            peakMealSlot = peakSlot?.name,
            categoryCountsJson = serializeCategoryCounts(catCounts),
            topRestaurantId = topRestId,
            topRestaurantName = topRestId?.let { restNames[it] },
            updatedAt = nowMillis
        )
    }

    fun serializeCategoryCounts(counts: Map<FoodCategory, Int>): String {
        val entries = FoodCategory.entries.joinToString(",") { cat ->
            "\"${cat.name}\":${(counts[cat] ?: 0).coerceAtLeast(0)}"
        }
        return "{$entries}"
    }

    fun parseCategoryCounts(json: String?): Map<FoodCategory, Int> {
        if (json.isNullOrBlank()) return emptyMap()
        val result = mutableMapOf<FoodCategory, Int>()
        val pairRegex = Regex("\"([A-Z_]+)\"\\s*:\\s*(\\d+)")
        pairRegex.findAll(json).forEach { match ->
            val cat = FoodCategory.fromNameOrNull(match.groupValues[1])
            val count = match.groupValues[2].toIntOrNull() ?: 0
            if (cat != null && count > 0) {
                result[cat] = count
            }
        }
        return result
    }

    fun toSummary(entity: UserHabitsEntity?): UserHabitsSummary {
        if (entity == null) return UserHabitsSummary()
        return UserHabitsSummary(
            topCategory = FoodCategory.fromNameOrNull(entity.topCategory),
            favoriteArea = JogjaArea.fromCodeOrNull(entity.favoriteArea),
            avgMealSpendIdr = entity.avgMealSpendIdr,
            totalSoloDecisions = entity.totalSoloDecisions,
            totalGroupDecisions = entity.totalGroupDecisions,
            totalExpensesCount = entity.totalExpensesCount,
            peakMealSlot = MealSlot.fromNameOrNull(entity.peakMealSlot),
            categoryCounts = parseCategoryCounts(entity.categoryCountsJson),
            topRestaurantId = entity.topRestaurantId,
            topRestaurantName = entity.topRestaurantName,
            updatedAt = entity.updatedAt
        )
    }
}
