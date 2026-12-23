package com.sentatsentut.mopo.domain.util

import com.sentatsentut.mopo.domain.model.ValidationError
import java.net.URI

object InputValidators {
    const val MIN_BUDGET_IDR = 5_000L
    const val MAX_DAILY_BUDGET_IDR = 50_000_000L
    const val MAX_MONTHLY_BUDGET_IDR = 500_000_000L
    const val MAX_EXPENSE_IDR = 50_000_000L
    const val MAX_FOOD_NAME_LEN = 80
    const val MAX_RESTAURANT_NAME_LEN = 80
    const val MAX_NOTES_LEN = 120
    const val MAX_PROFILE_NAME_LEN = 30
    const val MIN_GROUP_MEMBERS = 2
    const val MAX_GROUP_MEMBERS = 12
    const val MIN_GROUP_CANDIDATES = 2
    const val MAX_GROUP_CANDIDATES = 6

    private val USERNAME_REGEX = Regex("^[a-z0-9_.]{3,30}$")
    private val EMAIL_REGEX = Regex("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")
    private val RESERVED_USERNAMES = setOf("local_default", "admin", "root", "system", "null", "undefined")
    private val LOOPBACK_HOSTS = setOf("10.0.2.2", "127.0.0.1", "localhost")
    private val DNS_LABEL_REGEX = Regex("^[A-Za-z0-9](?:[A-Za-z0-9-]{0,61}[A-Za-z0-9])?$")
    private val TLD_ALPHA_REGEX = Regex("^[A-Za-z]{2,}$")

    fun normalizeUsername(raw: String): String = raw.trim().lowercase()

    fun validateUsername(raw: String): ValidationError? {
        val u = normalizeUsername(raw)
        if (!USERNAME_REGEX.matches(u) || u.contains("..") || u in RESERVED_USERNAMES) {
            return ValidationError.UsernameInvalid
        }
        return null
    }

    fun validatePassword(raw: String): ValidationError? {
        if (raw.length < 6 || raw.length > 72 || raw.isBlank()) {
            return ValidationError.PasswordInvalid
        }
        return null
    }

    fun validateOptionalEmail(raw: String?): ValidationError? {
        val cleaned = raw?.trim()?.lowercase().orEmpty()
        if (cleaned.isEmpty()) return null
        if (cleaned.length > 100 || !EMAIL_REGEX.matches(cleaned)) {
            return ValidationError.EmailInvalid
        }
        return null
    }

    fun validateRegistration(
        username: String,
        password: String,
        displayName: String,
        email: String?
    ): ValidationError? {
        validateUsername(username)?.let { return it }
        validatePassword(password)?.let { return it }
        if (displayName.trim().isEmpty() || displayName.trim().length > MAX_PROFILE_NAME_LEN) {
            return ValidationError.ProfileNameEmpty
        }
        validateOptionalEmail(email)?.let { return it }
        return null
    }

    fun validateLogin(username: String, password: String): ValidationError? {
        if (normalizeUsername(username).isEmpty()) return ValidationError.UsernameInvalid
        if (password.isEmpty()) return ValidationError.PasswordInvalid
        return null
    }

    private fun hasWhitespaceOrControlChar(value: String): Boolean =
        value.any { ch -> ch.isWhitespace() || ch.code < 0x20 || ch.code == 0x7F }

    private fun isPrivateRfc1918Ipv4(host: String): Boolean {
        val parts = host.split('.')
        if (parts.size != 4) return false
        val octets = parts.map { part ->
            if (part.isEmpty() || part.length > 3 || !part.all { it.isDigit() }) return false
            if (part.length > 1 && part.startsWith('0')) return false
            part.toIntOrNull() ?: return false
        }
        if (octets.any { it !in 0..255 }) return false
        val a = octets[0]
        val b = octets[1]
        return a == 10 ||
            (a == 172 && b in 16..31) ||
            (a == 192 && b == 168)
    }

    private fun isLocalPrivateHttpsHost(host: String): Boolean {
        if (host in LOOPBACK_HOSTS) return true
        if (isPrivateRfc1918Ipv4(host)) return true
        if (host.endsWith(".local") || host.endsWith(".lan")) {
            if (host.startsWith('.') || host.contains("..")) return false
            val labels = host.split('.')
            if (labels.size < 2) return false
            return labels.all { DNS_LABEL_REGEX.matches(it) }
        }
        return false
    }

    private fun isValidPublicDnsHost(host: String): Boolean {
        if (host.isBlank() || host.length > 253) return false
        if (host.startsWith('.') || host.endsWith('.') || host.contains("..")) return false
        val labels = host.split('.')
        if (labels.size < 2) return false
        if (labels.any { !DNS_LABEL_REGEX.matches(it) }) return false
        return TLD_ALPHA_REGEX.matches(labels.last())
    }

    fun isSafeLocalBackendUrl(rawUrl: String): Boolean {
        val trimmed = rawUrl.trim()
        if (trimmed.isEmpty() || hasWhitespaceOrControlChar(trimmed)) return false

        val uri = runCatching { URI(trimmed) }.getOrNull() ?: return false
        val scheme = uri.scheme?.lowercase() ?: return false
        if (scheme != "http" && scheme != "https") return false
        if (!uri.userInfo.isNullOrEmpty()) return false
        if (uri.port != -1 && uri.port !in 1..65535) return false

        val host = uri.host?.lowercase() ?: return false
        if (host.isBlank()) return false

        return when (scheme) {
            "http" -> host in LOOPBACK_HOSTS
            "https" -> isLocalPrivateHttpsHost(host)
            else -> false
        }
    }

    fun parsePositiveRupiah(rawInput: String): Long? {
        val trimmed = rawInput.trim()
        if (trimmed.isEmpty()) return null
        val firstDigitIdx = trimmed.indexOfFirst { it.isDigit() }
        if (firstDigitIdx < 0) return null
        val prefixBeforeDigits = trimmed.substring(0, firstDigitIdx)
        if (trimmed.startsWith('-') || trimmed.startsWith('\u2212') ||
            prefixBeforeDigits.contains('-') || prefixBeforeDigits.contains('\u2212')
        ) {
            return null
        }
        val cleaned = trimmed.filter { it.isDigit() }
        if (cleaned.isEmpty()) return null
        return cleaned.toLongOrNull()
    }

    fun validateExpense(
        amountIdr: Long?,
        foodName: String
    ): ValidationError? {
        if (amountIdr == null || amountIdr <= 0L) return ValidationError.AmountNotPositive
        if (amountIdr > MAX_EXPENSE_IDR) return ValidationError.AmountTooLarge
        if (foodName.trim().isEmpty()) return ValidationError.FoodNameEmpty
        return null
    }

    fun validateProfile(
        displayName: String,
        dailyBudgetIdr: Long?,
        monthlyBudgetIdr: Long?
    ): ValidationError? {
        if (displayName.trim().isEmpty()) return ValidationError.ProfileNameEmpty
        return validateBudgets(dailyBudgetIdr, monthlyBudgetIdr)
    }

    fun validateBudgets(
        dailyBudgetIdr: Long?,
        monthlyBudgetIdr: Long?
    ): ValidationError? {
        if (dailyBudgetIdr == null || dailyBudgetIdr < MIN_BUDGET_IDR) {
            return ValidationError.BudgetTooLow
        }
        if (dailyBudgetIdr > MAX_DAILY_BUDGET_IDR) {
            return ValidationError.BudgetTooHigh
        }
        if (monthlyBudgetIdr == null || monthlyBudgetIdr < MIN_BUDGET_IDR) {
            return ValidationError.BudgetTooLow
        }
        if (monthlyBudgetIdr > MAX_MONTHLY_BUDGET_IDR) {
            return ValidationError.BudgetTooHigh
        }
        if (monthlyBudgetIdr < dailyBudgetIdr) {
            return ValidationError.MonthlyLessThanDaily
        }
        return null
    }

    fun validateGroupMembers(members: List<String>): ValidationError? {
        val trimmed = members.map { it.trim() }.filter { it.isNotEmpty() }
        if (trimmed.size < MIN_GROUP_MEMBERS) return ValidationError.GroupMinMembers
        if (trimmed.size > MAX_GROUP_MEMBERS) return ValidationError.GroupMaxMembers
        val unique = trimmed.map { it.lowercase() }.toSet()
        if (unique.size != trimmed.size) return ValidationError.GroupDuplicateMember
        return null
    }

    fun validateMemberAddition(currentMembers: List<String>, newMemberRaw: String): ValidationError? {
        val clean = newMemberRaw.trim()
        if (clean.isEmpty()) return null
        if (currentMembers.size >= MAX_GROUP_MEMBERS) return ValidationError.GroupMaxMembers
        if (currentMembers.any { it.equals(clean, ignoreCase = true) }) {
            return ValidationError.GroupDuplicateMember
        }
        return null
    }

    fun validateGroupCandidates(candidateIds: List<String>): ValidationError? {
        val distinct = candidateIds.distinct()
        if (distinct.size < MIN_GROUP_CANDIDATES) return ValidationError.GroupMinCandidates
        return null
    }

    fun validateVoterPicks(picks: List<String>): ValidationError? {
        if (picks.isEmpty()) return ValidationError.GroupMinVotePick
        if (picks.size > 2) return ValidationError.GroupMaxVotePick
        return null
    }

    fun isSafeHttpsUrl(rawUrl: String): Boolean {
        val trimmed = rawUrl.trim()
        if (trimmed.isEmpty() || hasWhitespaceOrControlChar(trimmed)) return false
        if (!trimmed.startsWith("https://", ignoreCase = true)) return false

        val uri = runCatching { URI(trimmed) }.getOrNull() ?: return false
        if (!uri.scheme.equals("https", ignoreCase = true)) return false
        if (!uri.userInfo.isNullOrEmpty()) return false
        if (uri.port != -1 && uri.port !in 1..65535) return false

        val host = uri.host?.lowercase() ?: return false
        return isValidPublicDnsHost(host)
    }
}
