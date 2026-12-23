package com.sentatsentut.mopo

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class CatalogSeedIntegrityTest {

    private fun resolveAppDir(): File {
        val direct = File("src/main/assets/seed/mopo_catalog_jogja.json")
        if (direct.exists()) return File(".")
        val nested = File("app/src/main/assets/seed/mopo_catalog_jogja.json")
        if (nested.exists()) return File("app")
        return File(".")
    }

    @Test
    fun catalogJsonHasAtLeast25EateriesAllLocalImagesExistAndZeroDummyText() {
        val appDir = resolveAppDir()
        val seedFile = File(appDir, "src/main/assets/seed/mopo_catalog_jogja.json")
        val imagesDir = File(appDir, "src/main/assets/images")
        assertTrue("Catalog seed JSON must exist at ${seedFile.absolutePath}", seedFile.exists())
        assertTrue("Local images directory must exist at ${imagesDir.absolutePath}", imagesDir.isDirectory)

        val content = seedFile.readText(Charsets.UTF_8)
        assertFalse("Catalog JSON must not contain the word 'dummy'", content.contains("dummy", ignoreCase = true))

        val restaurantIdMatches = Regex("\"id\"\\s*:\\s*\"jogja_[^\"]+\"").findAll(content).count()
        assertTrue("Expected 25..50 eateries in catalog, found $restaurantIdMatches", restaurantIdMatches in 25..50)

        val imageMatches = Regex("\"imageAssetName\"\\s*:\\s*\"([^\"]+)\"").findAll(content).map { it.groupValues[1] }.toSet()
        assertTrue("Catalog must reference local image assets", imageMatches.isNotEmpty())
        imageMatches.forEach { fileName ->
            val imgFile = File(imagesDir, fileName)
            assertTrue("Missing local image asset: $fileName", imgFile.exists() && imgFile.length() > 0L)
        }

        val urlMatches = Regex("\"url\"\\s*:\\s*\"([^\"]+)\"").findAll(content).map { it.groupValues[1] }.toList()
        assertTrue("Catalog must contain TikTok review URLs", urlMatches.size >= 25)
        urlMatches.forEach { url ->
            assertTrue("All review URLs must start with https://, found: $url", url.startsWith("https://"))
        }
    }

    @Test
    fun uiStringsContainZeroDummyWord() {
        val appDir = resolveAppDir()
        val filesToCheck = listOf(
            File(appDir, "src/main/res/values/strings.xml"),
            File(appDir, "src/main/res/values-in/strings.xml"),
            File(appDir, "src/main/java/com/sentatsentut/mopo/ui/i18n/MopoStrings.kt"),
            File(appDir, "src/main/java/com/sentatsentut/mopo/ui/screens/auth/AuthScreen.kt"),
            File(appDir, "src/main/java/com/sentatsentut/mopo/ui/screens/profile/ProfileSettingsScreen.kt"),
            File(appDir, "src/main/java/com/sentatsentut/mopo/ui/preview/MopoScreenPreviews.kt")
        )
        filesToCheck.forEach { file ->
            assertTrue("Expected file to exist: ${file.absolutePath}", file.exists())
            val text = file.readText(Charsets.UTF_8)
            assertFalse(
                "UI file ${file.name} must NOT contain 'dummy'",
                text.contains("dummy", ignoreCase = true)
            )
        }
    }

    @Test
    fun manifestEnforcesLocalNetworkSecurityAndDisablesBackup() {
        val appDir = resolveAppDir()
        val manifest = File(appDir, "src/main/AndroidManifest.xml")
        assertTrue("AndroidManifest.xml must exist", manifest.exists())
        val xml = manifest.readText(Charsets.UTF_8)
        assertTrue("Manifest must declare INTERNET for local backend sync", xml.contains("android.permission.INTERNET"))
        assertTrue("Manifest must disable cloud backup", xml.contains("android:allowBackup=\"false\""))
        assertTrue(
            "Manifest must reference @xml/network_security_config",
            xml.contains("android:networkSecurityConfig=\"@xml/network_security_config\"")
        )
        assertFalse("Manifest must NOT request external storage permissions", xml.contains("EXTERNAL_STORAGE"))

        val netConfigFile = File(appDir, "src/main/res/xml/network_security_config.xml")
        assertTrue("network_security_config.xml must exist", netConfigFile.exists())
        val netXml = netConfigFile.readText(Charsets.UTF_8)
        assertTrue(
            "base-config must forbid cleartext traffic by default",
            netXml.contains("<base-config cleartextTrafficPermitted=\"false\"")
        )
        assertTrue("Cleartext allowed for Android emulator loopback 10.0.2.2", netXml.contains(">10.0.2.2<"))
        assertTrue("Cleartext allowed for 127.0.0.1", netXml.contains(">127.0.0.1<"))
        assertTrue("Cleartext allowed for localhost", netXml.contains(">localhost<"))
    }
}
