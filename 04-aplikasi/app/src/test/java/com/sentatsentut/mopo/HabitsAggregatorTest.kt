package com.sentatsentut.mopo

import com.sentatsentut.mopo.data.local.entity.DecisionHistoryEntity
import com.sentatsentut.mopo.data.local.entity.FoodExpenseEntity
import com.sentatsentut.mopo.domain.model.DecisionMode
import com.sentatsentut.mopo.domain.model.ExpenseSource
import com.sentatsentut.mopo.domain.model.FoodCategory
import com.sentatsentut.mopo.domain.model.JogjaArea
import com.sentatsentut.mopo.domain.model.MealSlot
import com.sentatsentut.mopo.domain.util.HabitsAggregator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZoneId
import java.time.ZonedDateTime

class HabitsAggregatorTest {

    private val wib = ZoneId.of("Asia/Jakarta")

    private fun wibMillis(hour: Int, minute: Int = 0): Long {
        return ZonedDateTime.of(2026, 12, 16, hour, minute, 0, 0, wib)
            .toInstant()
            .toEpochMilli()
    }

    @Test
    fun inferMealSlotMapsAllFiveWibWindows() {
        assertEquals(MealSlot.BREAKFAST, HabitsAggregator.inferMealSlot(wibMillis(7, 30)))
        assertEquals(MealSlot.LUNCH, HabitsAggregator.inferMealSlot(wibMillis(12, 15)))
        assertEquals(MealSlot.SNACK, HabitsAggregator.inferMealSlot(wibMillis(16, 0)))
        assertEquals(MealSlot.DINNER, HabitsAggregator.inferMealSlot(wibMillis(19, 45)))
        assertEquals(MealSlot.LATE_NIGHT, HabitsAggregator.inferMealSlot(wibMillis(23, 10)))
        assertEquals(MealSlot.LATE_NIGHT, HabitsAggregator.inferMealSlot(wibMillis(2, 0)))
    }

    @Test
    fun computeHabitsAggregatesTopCategoryAreaAverageAndTopRestaurant() {
        val lunch1 = wibMillis(12, 0)
        val lunch2 = wibMillis(13, 0)
        val dinner1 = wibMillis(19, 30)

        val decisions = listOf(
            DecisionHistoryEntity(
                id = 1L,
                accountId = "acc_rina",
                mode = DecisionMode.SOLO,
                restaurantId = "jogja_ugm_001",
                restaurantNameSnapshot = "Warung Soto Pogung Sari",
                categorySnapshot = FoodCategory.SOUPY,
                areaSnapshot = JogjaArea.UGM_POGUNG.name,
                estimatedPriceIdr = 12_000L,
                decidedAt = lunch1
            ),
            DecisionHistoryEntity(
                id = 2L,
                accountId = "acc_rina",
                mode = DecisionMode.GROUP,
                restaurantId = "jogja_ugm_005",
                restaurantNameSnapshot = "Penyetan Sambal Pogung",
                categorySnapshot = FoodCategory.FRIED,
                areaSnapshot = JogjaArea.UGM_POGUNG.name,
                estimatedPriceIdr = 16_000L,
                decidedAt = dinner1
            )
        )

        val expenses = listOf(
            FoodExpenseEntity(
                id = 10L,
                accountId = "acc_rina",
                amountIdr = 12_000L,
                foodName = "Soto Ayam Kampung",
                restaurantId = "jogja_ugm_001",
                restaurantName = "Warung Soto Pogung Sari",
                category = FoodCategory.SOUPY,
                source = ExpenseSource.SOLO,
                eatenAt = lunch1,
                createdAt = lunch1,
                updatedAt = lunch1
            ),
            FoodExpenseEntity(
                id = 11L,
                accountId = "acc_rina",
                amountIdr = 18_000L,
                foodName = "Soto Daging Sapi",
                restaurantId = "jogja_ugm_001",
                restaurantName = "Warung Soto Pogung Sari",
                category = FoodCategory.SOUPY,
                source = ExpenseSource.SOLO,
                eatenAt = lunch2,
                createdAt = lunch2,
                updatedAt = lunch2
            ),
            FoodExpenseEntity(
                id = 12L,
                accountId = "acc_rina",
                amountIdr = 21_000L,
                foodName = "Ayam Geprek Sambal Bawang",
                restaurantId = "jogja_ugm_005",
                restaurantName = "Penyetan Sambal Pogung",
                category = FoodCategory.FRIED,
                source = ExpenseSource.GROUP,
                eatenAt = dinner1,
                createdAt = dinner1,
                updatedAt = dinner1
            )
        )

        val areaLookup = mapOf(
            "jogja_ugm_001" to JogjaArea.UGM_POGUNG,
            "jogja_ugm_005" to JogjaArea.UGM_POGUNG
        )

        val entity = HabitsAggregator.computeHabits(
            accountId = "acc_rina",
            expenses = expenses,
            decisions = decisions,
            restaurantAreaLookup = areaLookup,
            nowMillis = dinner1
        )
        val summary = HabitsAggregator.toSummary(entity)

        assertEquals("acc_rina", entity.accountId)
        assertEquals(FoodCategory.SOUPY, summary.topCategory)
        assertEquals(JogjaArea.UGM_POGUNG, summary.favoriteArea)
        assertEquals(17_000L, summary.avgMealSpendIdr)
        assertEquals(1, summary.totalSoloDecisions)
        assertEquals(1, summary.totalGroupDecisions)
        assertEquals(3, summary.totalExpensesCount)
        assertEquals(MealSlot.LUNCH, summary.peakMealSlot)
        assertEquals("jogja_ugm_001", summary.topRestaurantId)
        assertEquals("Warung Soto Pogung Sari", summary.topRestaurantName)
        assertEquals(3, summary.categoryCounts[FoodCategory.SOUPY])
        assertEquals(2, summary.categoryCounts[FoodCategory.FRIED])
        assertTrue(summary.hasActivity)
    }

    @Test
    fun emptyActivityProducesCleanEmptySummaryAndRoundTripSerialization() {
        val entity = HabitsAggregator.computeHabits(
            accountId = "acc_new",
            expenses = emptyList(),
            decisions = emptyList(),
            restaurantAreaLookup = emptyMap(),
            nowMillis = 1_797_310_800_000L
        )
        val summary = HabitsAggregator.toSummary(entity)

        assertNull(summary.topCategory)
        assertNull(summary.favoriteArea)
        assertNull(summary.peakMealSlot)
        assertEquals(0L, summary.avgMealSpendIdr)
        assertEquals(false, summary.hasActivity)

        val serialized = HabitsAggregator.serializeCategoryCounts(
            mapOf(FoodCategory.GRILLED to 4, FoodCategory.BOILED to 1)
        )
        val parsed = HabitsAggregator.parseCategoryCounts(serialized)
        assertEquals(4, parsed[FoodCategory.GRILLED])
        assertEquals(1, parsed[FoodCategory.BOILED])
        assertNull(parsed[FoodCategory.SOUPY])
    }
}
