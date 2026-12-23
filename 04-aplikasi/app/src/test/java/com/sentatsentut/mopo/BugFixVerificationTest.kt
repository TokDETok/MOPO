package com.sentatsentut.mopo

import com.sentatsentut.mopo.domain.model.AppLanguage
import com.sentatsentut.mopo.domain.model.ValidationError
import com.sentatsentut.mopo.ui.i18n.EnglishStrings
import com.sentatsentut.mopo.ui.i18n.IndonesianStrings
import com.sentatsentut.mopo.ui.i18n.MopoStrings
import com.sentatsentut.mopo.ui.i18n.stringsForLanguage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Verifikasi perbaikan BUG-001 (MopoStrings tidak lagi data class 266 parameter) dan pemetaan error baru. */
class BugFixVerificationTest {

    private fun stringValues(s: MopoStrings): Map<String, String> =
        MopoStrings::class.java.methods
            .filter { it.parameterCount == 0 && it.returnType == String::class.java && it.name.startsWith("get") }
            .associate { it.name to (it.invoke(s) as String) }

    @Test
    fun stringsObjectsLoadOnJvmWithoutCrash() {
        assertEquals(AppLanguage.INDONESIAN, IndonesianStrings.language)
        assertEquals(AppLanguage.ENGLISH, EnglishStrings.language)
        assertEquals(IndonesianStrings, stringsForLanguage(AppLanguage.INDONESIAN))
        assertEquals(EnglishStrings, stringsForLanguage(AppLanguage.ENGLISH))
    }

    @Test
    fun bothLanguagesFillEveryStringAndKeepSameKeys() {
        val id = stringValues(IndonesianStrings)
        val en = stringValues(EnglishStrings)
        assertTrue("Kamus harus berisi banyak string", id.size > 250)
        assertEquals(id.keys, en.keys)
        id.forEach { (k, v) -> assertTrue("ID $k kosong", v.isNotBlank()) }
        en.forEach { (k, v) -> assertTrue("EN $k kosong", v.isNotBlank()) }
    }

    @Test
    fun newKeysAreTranslatedAndBudgetTooHighIsMapped() {
        assertNotEquals(IndonesianStrings.syncAuthRequired, EnglishStrings.syncAuthRequired)
        assertNotEquals(IndonesianStrings.syncFailed, EnglishStrings.syncFailed)
        assertNotEquals(IndonesianStrings.syncOffline, EnglishStrings.syncOffline)
        assertEquals(IndonesianStrings.errBudgetTooHigh, IndonesianStrings.validationMessage(ValidationError.BudgetTooHigh))
        assertEquals(EnglishStrings.errBudgetTooHigh, EnglishStrings.validationMessage(ValidationError.BudgetTooHigh))
        assertNotEquals(IndonesianStrings.errBudgetMin, IndonesianStrings.errBudgetTooHigh)
    }
}
