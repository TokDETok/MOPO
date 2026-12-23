package com.sentatsentut.mopo

import com.sentatsentut.mopo.domain.util.ExternalLinkResult
import com.sentatsentut.mopo.domain.util.InputValidators
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * QA Unit Test — Pengujian edge case ExternalLinkHelper & validasi URL https:// serta Local Backend URL.
 */
class ExternalLinkValidationQaTest {

    private fun resolveAppDir(): File {
        val direct = File("src/main/java/com/sentatsentut/mopo/domain/util/ExternalLinkHelper.kt")
        if (direct.exists()) return File(".")
        val nested = File("app/src/main/java/com/sentatsentut/mopo/domain/util/ExternalLinkHelper.kt")
        if (nested.exists()) return File("app")
        return File(".")
    }

    @Test
    fun isSafeHttpsUrlAcceptsValidHttpsAndRejectsUnsafeSchemes() {
        // Valid https:// URLs
        assertTrue(InputValidators.isSafeHttpsUrl("https://www.tiktok.com/@foodandtraveljogja/photo/7634384151638035730"))
        assertTrue(InputValidators.isSafeHttpsUrl("  HTTPS://notes.tiktok.com/@awliapra/7394388163982311952?region=id  "))
        assertTrue(InputValidators.isSafeHttpsUrl("https://vt.tiktok.com/ZSF123456/#section"))

        // Skema terlarang & input kosong wajib ditolak
        val unsafeUrls = listOf(
            "",
            "   ",
            "http://www.tiktok.com/@user/video/123",
            "http://127.0.0.1:8085/api/health",
            "javascript:alert(1)",
            "JAVASCRIPT:alert(document.cookie)",
            "file:///etc/passwd",
            "file:///data/data/com.sentatsentut.mopo/databases/mopo_local.db",
            "data:text/html,<script>alert(1)</script>",
            "intent://scan/#Intent;scheme=zxing;end",
            "tel:+628123456789",
            "ftp://example.com/file.zip",
            "https://localhost/test",
            "https://bad host.com/path",
            "https://"
        )
        unsafeUrls.forEach { url ->
            assertFalse("URL tidak aman seharusnya ditolak: '$url'", InputValidators.isSafeHttpsUrl(url))
        }
    }

    @Test
    fun isSafeHttpsUrlRejectsMalformedDotOnlyHostsAndControlChars() {
        // QA Bug Exposure (BUG-007): Host tidak valid seperti '..' / '.com' atau karakter kontrol '\n'
        assertFalse("Host '..' tidak valid dan wajib ditolak", InputValidators.isSafeHttpsUrl("https://.."))
        assertFalse("Host '.com' tidak valid dan wajib ditolak", InputValidators.isSafeHttpsUrl("https://.com/path"))
        assertFalse("URL dengan newline tidak valid dan wajib ditolak", InputValidators.isSafeHttpsUrl("https://example.com\njavascript:alert(1)"))
    }

    @Test
    fun externalLinkHelperEnforcesHttpsGuardAndSafeIntentErrorHandling() {
        val helperFile = File(resolveAppDir(), "src/main/java/com/sentatsentut/mopo/domain/util/ExternalLinkHelper.kt")
        assertTrue("ExternalLinkHelper.kt wajib ada", helperFile.exists())
        val code = helperFile.readText(Charsets.UTF_8)

        assertTrue("ExternalLinkHelper wajib memanggil InputValidators.isSafeHttpsUrl", code.contains("InputValidators.isSafeHttpsUrl"))
        assertTrue("ExternalLinkHelper wajib memverifikasi scheme == https", code.contains("uri.scheme.equals(\"https\", ignoreCase = true)"))
        assertTrue("ExternalLinkHelper wajib memakai Intent.ACTION_VIEW", code.contains("Intent(Intent.ACTION_VIEW, uri)"))
        assertTrue("ExternalLinkHelper wajib menangkap ActivityNotFoundException", code.contains("ActivityNotFoundException"))
        assertTrue("ExternalLinkHelper wajib menangkap SecurityException", code.contains("SecurityException"))
        assertEquals(
            setOf(ExternalLinkResult.OPENED, ExternalLinkResult.INVALID_URL, ExternalLinkResult.NO_BROWSER),
            ExternalLinkResult.entries.toSet()
        )
    }

    @Test
    fun localBackendUrlValidatorEnforcesLocalCleartextAllowlist() {
        assertTrue(InputValidators.isSafeLocalBackendUrl("http://10.0.2.2:8085"))
        assertTrue(InputValidators.isSafeLocalBackendUrl("http://127.0.0.1:8085"))
        assertTrue(InputValidators.isSafeLocalBackendUrl("http://localhost:8085/"))
        assertFalse(InputValidators.isSafeLocalBackendUrl(""))
        assertFalse(InputValidators.isSafeLocalBackendUrl("http://"))
        assertFalse(InputValidators.isSafeLocalBackendUrl("http://evil.example.com:8085"))
        assertFalse(InputValidators.isSafeLocalBackendUrl("javascript:alert(1)"))
        assertFalse(InputValidators.isSafeLocalBackendUrl("file:///tmp/mopo"))
    }
}
