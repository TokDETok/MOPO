package com.sentatsentut.mopo

import com.sentatsentut.mopo.ui.i18n.EnglishStrings
import com.sentatsentut.mopo.ui.i18n.IndonesianStrings
import com.sentatsentut.mopo.ui.i18n.MopoStrings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.lang.reflect.Modifier

/**
 * QA Unit Test (putaran 2) — Konsistensi dwibahasa MopoStrings (interface + object ID/EN),
 * regresi BUG-001 (batas 254 parameter konstruktor JVM / crash 0xC0000409),
 * dan audit 0 kata 'dummy' pada seluruh lapisan UI.
 */
class BilingualStringsQaTest {

    private fun resolveAppDir(): File {
        if (File("src/main/java/com/sentatsentut/mopo/ui/i18n/MopoStrings.kt").exists()) return File(".")
        if (File("app/src/main/java/com/sentatsentut/mopo/ui/i18n/MopoStrings.kt").exists()) return File("app")
        return File(".")
    }

    private fun readMopoStringsSource(): String {
        val file = File(resolveAppDir(), "src/main/java/com/sentatsentut/mopo/ui/i18n/MopoStrings.kt")
        assertTrue("MopoStrings.kt wajib ada", file.exists())
        return file.readText(Charsets.UTF_8)
    }

    /** Getter String publik (bernama getXxx, tanpa parameter) pada tipe tertentu -> nama properti. */
    private fun stringGetters(clazz: Class<*>): List<java.lang.reflect.Method> =
        clazz.methods.filter {
            it.name.startsWith("get") && it.parameterCount == 0 &&
                it.returnType == String::class.java && !Modifier.isStatic(it.modifiers)
        }.sortedBy { it.name }

    @Test
    fun mopoStringsIsInterfaceAndImplementationsLoadOnJvmWithoutCrash() {
        assertTrue("MopoStrings harus berupa interface (BUG-001)", MopoStrings::class.java.isInterface)
        // Pemuatan kelas + inisialisasi object di JVM tidak boleh crash/ClassFormatError.
        assertTrue(MopoStrings::class.java.isAssignableFrom(IndonesianStrings::class.java))
        assertTrue(MopoStrings::class.java.isAssignableFrom(EnglishStrings::class.java))
        assertFalse(IndonesianStrings::class.java.isInterface)
        assertFalse(EnglishStrings::class.java.isInterface)
        assertTrue(IndonesianStrings.appName.isNotBlank())
        assertTrue(EnglishStrings.appName.isNotBlank())
    }

    @Test
    fun noClassInMopoStringsFileDeclaresConstructorAbove254Parameters() {
        // JVM Specification §4.3.3: maks 255 slot (254 param + this). BUG-001: dulu 266 parameter -> crash 0xC0000409.
        listOf(MopoStrings::class.java, IndonesianStrings::class.java, EnglishStrings::class.java).forEach { c ->
            c.declaredConstructors.forEach { ctor ->
                assertTrue(
                    "BUG-001 regresi: ${c.simpleName} punya konstruktor ${ctor.parameterCount} parameter (>254)",
                    ctor.parameterCount <= 254
                )
            }
        }
        val source = readMopoStringsSource()
        assertFalse("BUG-001 regresi: 'data class MopoStrings(' kembali", source.contains("data class MopoStrings("))
    }

    @Test
    fun indonesianAndEnglishExposeIdenticalNonEmptyStringKeysWithZeroDummy() {
        val ifaceKeys = stringGetters(MopoStrings::class.java).map { it.name }
        assertTrue("Harus ada lebih dari 200 properti String dwibahasa, ditemukan ${ifaceKeys.size}", ifaceKeys.size > 200)

        val idKeys = stringGetters(IndonesianStrings::class.java).map { it.name }
        val enKeys = stringGetters(EnglishStrings::class.java).map { it.name }
        assertEquals("Kunci ID harus sama dengan antarmuka", ifaceKeys, idKeys)
        assertEquals("Kunci EN harus sama dengan antarmuka", ifaceKeys, enKeys)
        assertEquals("Kunci ID dan EN harus identik", idKeys, enKeys)

        ifaceKeys.forEach { name ->
            val idVal = IndonesianStrings::class.java.getMethod(name).invoke(IndonesianStrings) as String
            val enVal = EnglishStrings::class.java.getMethod(name).invoke(EnglishStrings) as String
            assertTrue("Field ID '$name' tidak boleh kosong", idVal.isNotBlank())
            assertTrue("Field EN '$name' tidak boleh kosong", enVal.isNotBlank())
            assertFalse("Field ID '$name' mengandung 'dummy': $idVal", idVal.contains("dummy", ignoreCase = true))
            assertFalse("Field EN '$name' mengandung 'dummy': $enVal", enVal.contains("dummy", ignoreCase = true))
        }
    }

    @Test
    fun languageFieldDiffersBetweenIndonesianAndEnglish() {
        assertTrue(IndonesianStrings.language != EnglishStrings.language)
    }

    @Test
    fun entireUiSourceTreeAndXmlResourcesContainZeroDummyText() {
        val appDir = resolveAppDir()
        val uiDir = File(appDir, "src/main/java/com/sentatsentut/mopo/ui")
        val resValuesFiles = listOf(
            File(appDir, "src/main/res/values/strings.xml"),
            File(appDir, "src/main/res/values-in/strings.xml")
        ).filter { it.exists() }
        assertTrue("Direktori ui/ harus ada", uiDir.isDirectory)

        val ktFiles = uiDir.walkTopDown().filter { it.isFile && it.extension == "kt" }.toList()
        assertTrue("Harus ada minimal 20 file Kotlin di ui/", ktFiles.size >= 20)

        (ktFiles + resValuesFiles).forEach { file ->
            val content = file.readText(Charsets.UTF_8)
            assertFalse(
                "File UI/resource ${file.name} tidak boleh mengandung kata 'dummy'",
                content.contains("dummy", ignoreCase = true)
            )
        }
    }
}
