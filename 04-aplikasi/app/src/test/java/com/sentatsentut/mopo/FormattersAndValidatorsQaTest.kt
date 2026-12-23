package com.sentatsentut.mopo

import com.sentatsentut.mopo.domain.model.AppLanguage
import com.sentatsentut.mopo.domain.model.ExpensePeriod
import com.sentatsentut.mopo.domain.model.ValidationError
import com.sentatsentut.mopo.domain.util.Formatters
import com.sentatsentut.mopo.domain.util.InputValidators
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/**
 * QA Unit Test — Pengujian batas & edge cases Formatters.kt serta InputValidators.kt (Rupiah Long).
 */
class FormattersAndValidatorsQaTest {

    @Test
    fun formatRupiahHandlesZeroNegativeSmallAndVeryLargeLongValuesInIdAndEn() {
        assertEquals("Rp 0", Formatters.formatRupiah(0L, AppLanguage.INDONESIAN))
        assertEquals("Rp 0", Formatters.formatRupiah(0L, AppLanguage.ENGLISH))
        assertEquals("Rp 500", Formatters.formatRupiah(500L, AppLanguage.INDONESIAN))
        assertEquals("Rp 15.000", Formatters.formatRupiah(15_000L, AppLanguage.INDONESIAN))
        assertEquals("Rp 15,000", Formatters.formatRupiah(15_000L, AppLanguage.ENGLISH))
        assertEquals("Rp 50.000.000", Formatters.formatRupiah(50_000_000L, AppLanguage.INDONESIAN))
        assertEquals("Rp 50,000,000", Formatters.formatRupiah(50_000_000L, AppLanguage.ENGLISH))
        assertEquals("Rp 500.000.000", Formatters.formatRupiah(500_000_000L, AppLanguage.INDONESIAN))
        assertEquals("-Rp 12.500", Formatters.formatRupiah(-12_500L, AppLanguage.INDONESIAN))
        assertEquals("-Rp 12,500", Formatters.formatRupiah(-12_500L, AppLanguage.ENGLISH))
    }

    @Test
    fun formatRupiahShortHandlesThousandsMillionsAndSmallValues() {
        assertEquals("Rp 0", Formatters.formatRupiahShort(0L, AppLanguage.INDONESIAN))
        assertEquals("Rp 999", Formatters.formatRupiahShort(999L, AppLanguage.INDONESIAN))
        assertEquals("Rp 15rb", Formatters.formatRupiahShort(15_000L, AppLanguage.INDONESIAN))
        assertEquals("Rp 15k", Formatters.formatRupiahShort(15_000L, AppLanguage.ENGLISH))
        assertEquals("Rp 1jt", Formatters.formatRupiahShort(1_000_000L, AppLanguage.INDONESIAN))
        assertEquals("Rp 1M", Formatters.formatRupiahShort(1_000_000L, AppLanguage.ENGLISH))
        assertEquals("Rp 1,5jt", Formatters.formatRupiahShort(1_500_000L, AppLanguage.INDONESIAN))
        assertEquals("Rp 1.5M", Formatters.formatRupiahShort(1_500_000L, AppLanguage.ENGLISH))
    }

    @Test
    fun formatDistanceAndDurationHandleZeroAndNegativeInputsSafely() {
        assertEquals("0,1 km", Formatters.formatDistanceKm(0.0, AppLanguage.INDONESIAN))
        assertEquals("0.1 km", Formatters.formatDistanceKm(-3.2, AppLanguage.ENGLISH))
        assertEquals("2,4 km", Formatters.formatDistanceKm(2.44, AppLanguage.INDONESIAN))
        assertEquals("00:00", Formatters.formatDurationMmSs(-5))
        assertEquals("00:00", Formatters.formatDurationMmSs(0))
        assertEquals("02:05", Formatters.formatDurationMmSs(125))
    }

    @Test
    fun periodRangeMillisComputesAccurateDailyWeeklyAndMonthlyBoundaries() {
        val zone = ZoneId.of("Asia/Jakarta")
        val wednesday = LocalDate.of(2026, 12, 16) // Rabu

        val (dayStart, dayEnd) = Formatters.periodRangeMillis(ExpensePeriod.DAILY, wednesday, zone)
        assertEquals(wednesday, Instant.ofEpochMilli(dayStart).atZone(zone).toLocalDate())
        assertEquals(wednesday, Instant.ofEpochMilli(dayEnd).atZone(zone).toLocalDate())
        assertEquals(86_400_000L - 1L, dayEnd - dayStart)

        val (weekStart, weekEnd) = Formatters.periodRangeMillis(ExpensePeriod.WEEKLY, wednesday, zone)
        assertEquals(LocalDate.of(2026, 12, 14), Instant.ofEpochMilli(weekStart).atZone(zone).toLocalDate())
        assertEquals(LocalDate.of(2026, 12, 20), Instant.ofEpochMilli(weekEnd).atZone(zone).toLocalDate())

        val leapFeb = LocalDate.of(2024, 2, 15)
        val (monthStart, monthEnd) = Formatters.periodRangeMillis(ExpensePeriod.MONTHLY, leapFeb, zone)
        assertEquals(LocalDate.of(2024, 2, 1), Instant.ofEpochMilli(monthStart).atZone(zone).toLocalDate())
        assertEquals(LocalDate.of(2024, 2, 29), Instant.ofEpochMilli(monthEnd).atZone(zone).toLocalDate())
    }

    @Test
    fun expenseValidationEnforcesExactBoundaryValuesAndRejectsBlankFoodName() {
        // Batas bawah & negatif
        assertEquals(ValidationError.AmountNotPositive, InputValidators.validateExpense(null, "Soto"))
        assertEquals(ValidationError.AmountNotPositive, InputValidators.validateExpense(0L, "Soto"))
        assertEquals(ValidationError.AmountNotPositive, InputValidators.validateExpense(-1L, "Soto"))
        assertEquals(ValidationError.AmountNotPositive, InputValidators.validateExpense(-50_000L, "Soto"))
        assertEquals(ValidationError.AmountNotPositive, InputValidators.validateExpense(Long.MIN_VALUE, "Soto"))

        // Tepat di batas valid minimum & maksimum (1..50_000_000)
        assertNull(InputValidators.validateExpense(1L, "Kerupuk"))
        assertNull(InputValidators.validateExpense(50_000_000L, "Catering Besar"))

        // Melebihi batas atas > 50_000_000L
        assertEquals(ValidationError.AmountTooLarge, InputValidators.validateExpense(50_000_001L, "Soto"))
        assertEquals(ValidationError.AmountTooLarge, InputValidators.validateExpense(Long.MAX_VALUE, "Soto"))

        // Nama makanan kosong / hanya spasi / tab / newline
        assertEquals(ValidationError.FoodNameEmpty, InputValidators.validateExpense(15_000L, ""))
        assertEquals(ValidationError.FoodNameEmpty, InputValidators.validateExpense(15_000L, "   \t\n "))
    }

    @Test
    fun parsePositiveRupiahHandlesBlankAndRejectsNegativeStrings() {
        assertNull(InputValidators.parsePositiveRupiah(""))
        assertNull(InputValidators.parsePositiveRupiah("   "))
        assertNull(InputValidators.parsePositiveRupiah("abc"))
        assertEquals(15_000L, InputValidators.parsePositiveRupiah("15000"))
        assertEquals(15_000L, InputValidators.parsePositiveRupiah("Rp 15.000"))

        // QA Bug Exposure (BUG-005): Input negatif tidak boleh diam-diam diubah menjadi angka positif!
        assertNull(
            "Input negatif '-15000' seharusnya ditolak (null), bukan dibersihkan menjadi +15000L",
            InputValidators.parsePositiveRupiah("-15000")
        )
    }

    @Test
    fun budgetValidationHandlesExactBoundsAndReportsAccurateErrorWhenAboveMaximum() {
        assertNull(InputValidators.validateBudgets(5_000L, 5_000L))
        assertNull(InputValidators.validateBudgets(50_000_000L, 500_000_000L))
        assertEquals(ValidationError.BudgetTooLow, InputValidators.validateBudgets(4_999L, 50_000L))
        assertEquals(ValidationError.MonthlyLessThanDaily, InputValidators.validateBudgets(50_000L, 49_999L))

        val overDailyErr = InputValidators.validateBudgets(50_000_001L, 100_000_000L)
        assertNotNull("Bujet harian > 50 juta harus ditolak", overDailyErr)
        // QA Bug Exposure (BUG-006): Bujet di atas 50 juta tidak boleh dilaporkan sebagai BudgetTooLow ('minimal Rp 5.000')
        assertNotEquals(
            "Bujet di atas maksimum (50.000.001) tidak boleh mengembalikan BudgetTooLow ('minimal Rp 5.000')",
            ValidationError.BudgetTooLow,
            overDailyErr
        )
    }

    @Test
    fun authAndGroupValidatorsEnforceReservedUsernamesAndMemberBounds() {
        // Reserved usernames & path-traversal dots ditolak
        listOf("local_default", "admin", "root", "system", "null", "undefined", "rina..ugm", "a", "ab")
            .forEach { bad ->
                assertEquals("Username '$bad' wajib ditolak", ValidationError.UsernameInvalid, InputValidators.validateUsername(bad))
            }
        assertNull(InputValidators.validateUsername("rina_ugm.01"))
        assertNull(InputValidators.validateUsername("a".repeat(30)))
        assertEquals(ValidationError.UsernameInvalid, InputValidators.validateUsername("a".repeat(31)))

        // Password batas 6..72 dan tidak boleh hanya spasi
        assertEquals(ValidationError.PasswordInvalid, InputValidators.validatePassword("      "))
        assertEquals(ValidationError.PasswordInvalid, InputValidators.validatePassword("12345"))
        assertNull(InputValidators.validatePassword("123456"))
        assertNull(InputValidators.validatePassword("x".repeat(72)))
        assertEquals(ValidationError.PasswordInvalid, InputValidators.validatePassword("x".repeat(73)))

        // Group members batas 2..12
        val twelve = (1..12).map { "Anggota $it" }
        val thirteen = (1..13).map { "Anggota $it" }
        assertNull(InputValidators.validateGroupMembers(twelve))
        assertEquals(ValidationError.GroupMaxMembers, InputValidators.validateGroupMembers(thirteen))
        assertEquals(ValidationError.GroupMinMembers, InputValidators.validateGroupMembers(listOf("Andi", "   ")))
        assertTrue(InputValidators.validateGroupCandidates(listOf("r1", "r1")) == ValidationError.GroupMinCandidates)
        assertNull(InputValidators.validateGroupCandidates(listOf("r1", "r2")))
    }
}
