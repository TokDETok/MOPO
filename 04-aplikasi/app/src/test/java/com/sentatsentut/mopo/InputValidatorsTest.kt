package com.sentatsentut.mopo

import com.sentatsentut.mopo.domain.model.ValidationError
import com.sentatsentut.mopo.domain.util.InputValidators
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class InputValidatorsTest {

    @Test
    fun validateExpenseRejectsZeroAndHuge() {
        assertEquals(ValidationError.AmountNotPositive, InputValidators.validateExpense(0L, "Soto"))
        assertEquals(ValidationError.AmountNotPositive, InputValidators.validateExpense(null, "Soto"))
        assertEquals(ValidationError.AmountTooLarge, InputValidators.validateExpense(60_000_000L, "Soto"))
        assertEquals(ValidationError.FoodNameEmpty, InputValidators.validateExpense(15_000L, "   "))
        assertNull(InputValidators.validateExpense(15_000L, "Soto Ayam"))
    }

    @Test
    fun validateProfileChecksMinBudgetAndConsistency() {
        assertEquals(ValidationError.ProfileNameEmpty, InputValidators.validateProfile("", 50_000L, 1_500_000L))
        assertEquals(ValidationError.BudgetTooLow, InputValidators.validateProfile("Rina", 2_000L, 1_500_000L))
        assertEquals(ValidationError.MonthlyLessThanDaily, InputValidators.validateProfile("Rina", 50_000L, 30_000L))
        assertNull(InputValidators.validateProfile("Rina", 50_000L, 1_500_000L))
    }

    @Test
    fun validateGroupRulesWork() {
        assertEquals(ValidationError.GroupMinMembers, InputValidators.validateGroupMembers(listOf("Andi")))
        assertEquals(
            ValidationError.GroupDuplicateMember,
            InputValidators.validateGroupMembers(listOf("Andi", "andi"))
        )
        assertNull(InputValidators.validateGroupMembers(listOf("Andi", "Bela", "Candra")))
        assertEquals(ValidationError.GroupMinVotePick, InputValidators.validateVoterPicks(emptyList()))
        assertEquals(ValidationError.GroupMaxVotePick, InputValidators.validateVoterPicks(listOf("a", "b", "c")))
        assertNull(InputValidators.validateVoterPicks(listOf("a", "b")))
    }

    @Test
    fun httpsUrlValidationIsStrict() {
        assertTrue(InputValidators.isSafeHttpsUrl("https://www.tiktok.com/@foodandtraveljogja/photo/7634384151638035730"))
        assertFalse(InputValidators.isSafeHttpsUrl("http://example.com"))
        assertFalse(InputValidators.isSafeHttpsUrl("javascript:alert(1)"))
        assertFalse(InputValidators.isSafeHttpsUrl("file:///etc/passwd"))
    }

    @Test
    fun authAndLocalBackendUrlValidatorsEnforceRules() {
        assertEquals("rina_ugm", InputValidators.normalizeUsername("  Rina_UGM  "))
        assertEquals(ValidationError.UsernameInvalid, InputValidators.validateUsername("ab"))
        assertEquals(ValidationError.UsernameInvalid, InputValidators.validateUsername("bad user!"))
        assertNull(InputValidators.validateUsername("rina_ugm.2026"))

        assertEquals(ValidationError.PasswordInvalid, InputValidators.validatePassword("12345"))
        assertNull(InputValidators.validatePassword("rahasiaku123"))

        assertEquals(ValidationError.EmailInvalid, InputValidators.validateOptionalEmail("invalid-email"))
        assertNull(InputValidators.validateOptionalEmail(""))
        assertNull(InputValidators.validateOptionalEmail("rina@mopo.local"))

        assertTrue(InputValidators.isSafeLocalBackendUrl("http://10.0.2.2:8085"))
        assertTrue(InputValidators.isSafeLocalBackendUrl("http://127.0.0.1:8085"))
        assertTrue(InputValidators.isSafeLocalBackendUrl("http://localhost:8085"))
        assertTrue(InputValidators.isSafeLocalBackendUrl("https://mopo-local.lan:8443"))
        assertFalse(InputValidators.isSafeLocalBackendUrl("http://192.168.1.20:8085"))
        assertFalse(InputValidators.isSafeLocalBackendUrl("http://evil.example.com:8085"))
        assertFalse(InputValidators.isSafeLocalBackendUrl("https://evil.example.com"))
        assertFalse(InputValidators.isSafeLocalBackendUrl("https://evil.example.com:8443"))
        assertFalse(InputValidators.isSafeLocalBackendUrl("ftp://127.0.0.1:8085"))
    }

    @Test
    fun negativeRupiahAndBudgetAboveMaximumAreReportedAccurately() {
        assertNull(InputValidators.parsePositiveRupiah("-15000"))
        assertEquals(15_000L, InputValidators.parsePositiveRupiah("Rp 15.000"))
        assertEquals(ValidationError.BudgetTooHigh, InputValidators.validateBudgets(50_000_001L, 600_000_000L))
        assertEquals(ValidationError.BudgetTooHigh, InputValidators.validateBudgets(50_000L, 500_000_001L))
        assertNull(InputValidators.validateBudgets(50_000_000L, 500_000_000L))
    }
}
