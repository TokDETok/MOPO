package com.sentatsentut.mopo

import androidx.sqlite.db.SupportSQLiteDatabase
import com.sentatsentut.mopo.data.local.MopoMigrations
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.lang.reflect.Proxy

/**
 * QA Unit Test — Validasi DDL MopoMigrations.MIGRATION_1_2 terhadap Room schema 1.json & 2.json
 * serta kompatibilitas SQLite 3.19 (Android 8.0 / minSdk = 26).
 */
class MopoMigrationsSchemaQaTest {

    private fun resolveAppDir(): File {
        val direct = File("schemas/com.sentatsentut.mopo.data.local.MopoDatabase/2.json")
        if (direct.exists()) return File(".")
        val nested = File("app/schemas/com.sentatsentut.mopo.data.local.MopoDatabase/2.json")
        if (nested.exists()) return File("app")
        return File(".")
    }

    private fun captureMigration1To2Statements(): List<String> {
        val executed = mutableListOf<String>()
        val proxyDb = Proxy.newProxyInstance(
            SupportSQLiteDatabase::class.java.classLoader,
            arrayOf(SupportSQLiteDatabase::class.java)
        ) { _, method, args ->
            if (method.name == "execSQL" && args != null && args.isNotEmpty()) {
                executed += (args[0] as String).trim()
            }
            when (method.returnType) {
                Boolean::class.javaPrimitiveType -> false
                Int::class.javaPrimitiveType -> 0
                Long::class.javaPrimitiveType -> 0L
                else -> null
            }
        } as SupportSQLiteDatabase

        MopoMigrations.MIGRATION_1_2.migrate(proxyDb)
        return executed
    }

    @Test
    fun exportedSchemasV1AndV2ExistWithExpectedTableCounts() {
        val appDir = resolveAppDir()
        val v1File = File(appDir, "schemas/com.sentatsentut.mopo.data.local.MopoDatabase/1.json")
        val v2File = File(appDir, "schemas/com.sentatsentut.mopo.data.local.MopoDatabase/2.json")
        assertTrue("Schema 1.json wajib ada", v1File.exists())
        assertTrue("Schema 2.json wajib ada", v2File.exists())

        val v1 = v1File.readText(Charsets.UTF_8)
        val v2 = v2File.readText(Charsets.UTF_8)

        val tableRegex = Regex("\"tableName\"\\s*:\\s*\"([^\"]+)\"")
        val v1Tables = tableRegex.findAll(v1).map { it.groupValues[1] }.toSet()
        val v2Tables = tableRegex.findAll(v2).map { it.groupValues[1] }.toSet()

        assertEquals("Skema v1 harus memiliki 9 tabel", 9, v1Tables.size)
        assertEquals("Skema v2 harus memiliki 12 tabel", 12, v2Tables.size)
        assertEquals(
            "3 tabel baru pada v2 harus persis user_accounts, account_settings, user_habits",
            setOf("user_accounts", "account_settings", "user_habits"),
            v2Tables - v1Tables
        )
    }

    @Test
    fun migration1To2AlignsWithSchemaV2TablesIndicesDefaultsAndCompositeFavoritesPk() {
        val appDir = resolveAppDir()
        val v2 = File(appDir, "schemas/com.sentatsentut.mopo.data.local.MopoDatabase/2.json")
            .readText(Charsets.UTF_8)

        val statements = captureMigration1To2Statements()
        assertTrue("MIGRATION_1_2 wajib mengeksekusi minimal 20 statement DDL/DML", statements.size >= 20)
        val joined = statements.joinToString("\n")

        // 1. Cek 3 tabel baru dibuat dengan PK dan FK sesuai 2.json
        assertTrue(joined.contains("CREATE TABLE IF NOT EXISTS `user_accounts`"))
        assertTrue(joined.contains("CREATE TABLE IF NOT EXISTS `account_settings`"))
        assertTrue(joined.contains("CREATE TABLE IF NOT EXISTS `user_habits`"))

        // 2. Cek seluruh kolom account_id + default 'local_default' pada 3 tabel eksisting
        assertTrue(joined.contains("ALTER TABLE `food_expenses` ADD COLUMN `account_id` TEXT NOT NULL DEFAULT 'local_default'"))
        assertTrue(joined.contains("ALTER TABLE `decision_history` ADD COLUMN `account_id` TEXT NOT NULL DEFAULT 'local_default'"))
        assertTrue(joined.contains("ALTER TABLE `group_sessions` ADD COLUMN `account_id` TEXT NOT NULL DEFAULT 'local_default'"))

        // 3. Cek pola 4-langkah rekonstruksi tabel favorites dengan PK komposit (account_id, restaurant_id)
        val favCreateIdx = statements.indexOfFirst { it.contains("CREATE TABLE IF NOT EXISTS `favorites_new`") }
        val favCopyIdx = statements.indexOfFirst { it.contains("INSERT INTO `favorites_new`") }
        val favDropIdx = statements.indexOfFirst { it.contains("DROP TABLE `favorites`") }
        val favRenameIdx = statements.indexOfFirst { it.contains("ALTER TABLE `favorites_new` RENAME TO `favorites`") }
        assertTrue("favorites_new harus dibuat terlebih dahulu", favCreateIdx >= 0)
        assertTrue("Data favorites v1 harus disalin ke favorites_new sebelum drop", favCopyIdx > favCreateIdx)
        assertTrue("favorites lama harus di-drop setelah copy", favDropIdx > favCopyIdx)
        assertTrue("favorites_new harus di-rename menjadi favorites setelah drop", favRenameIdx > favDropIdx)
        assertTrue(
            "favorites_new wajib memakai PRIMARY KEY(`account_id`, `restaurant_id`)",
            statements[favCreateIdx].contains("PRIMARY KEY(`account_id`, `restaurant_id`)")
        )
        assertTrue(
            "Schema 2.json wajib mendeklarasikan PK komposit favorites (account_id, restaurant_id)",
            v2.contains("PRIMARY KEY(`account_id`, `restaurant_id`)")
        )

        // 4. Cek seluruh indeks baru pada 2.json dibuat oleh MIGRATION_1_2
        val expectedNewIndices = listOf(
            "idx_user_accounts_username",
            "idx_user_accounts_email",
            "idx_food_expenses_account",
            "idx_food_expenses_account_eaten",
            "idx_decision_history_account",
            "idx_decision_history_account_decided",
            "idx_group_sessions_account",
            "idx_group_sessions_account_status_created",
            "idx_favorites_created_at",
            "idx_favorites_account",
            "idx_favorites_restaurant"
        )
        expectedNewIndices.forEach { idxName ->
            assertTrue("Schema 2.json harus mengandung indeks $idxName", v2.contains("`$idxName`"))
            assertTrue("MIGRATION_1_2 harus membuat indeks $idxName", joined.contains("`$idxName`"))
        }

        // 5. Cek backfill akun warisan 'local_default'
        assertTrue(joined.contains("INSERT OR IGNORE INTO `user_accounts`"))
        assertTrue(joined.contains("INSERT OR IGNORE INTO `account_settings`"))
        assertTrue(joined.contains("INSERT OR IGNORE INTO `user_habits`"))
    }

    @Test
    fun migration1To2UsesOnlySqlite319Api26SafeSqlAndNoDestructiveFallback() {
        val statements = captureMigration1To2Statements()
        val forbiddenPostApi26Features = listOf(
            "DROP COLUMN",        // SQLite 3.35.0+ (API 34+)
            "RENAME COLUMN",      // SQLite 3.25.0+ (API 30+)
            "DO UPDATE SET",      // UPSERT SQLite 3.24.0+ (API 30+)
            "DO NOTHING",         // UPSERT SQLite 3.24.0+ (API 30+)
            "RETURNING ",         // SQLite 3.35.0+ (API 34+)
            "GENERATED ALWAYS"    // SQLite 3.31.0+ (API 31+)
        )
        statements.forEach { sql ->
            val upper = sql.uppercase()
            forbiddenPostApi26Features.forEach { feature ->
                assertFalse(
                    "SQL migrasi tidak boleh memakai fitur pasca-SQLite 3.19 ($feature): $sql",
                    upper.contains(feature)
                )
            }
        }

        // Pastikan MopoDatabase.kt mendaftarkan MIGRATION_1_2 dan TIDAK memakai fallbackToDestructiveMigration
        val appDir = resolveAppDir()
        val dbSource = File(appDir, "src/main/java/com/sentatsentut/mopo/data/local/MopoDatabase.kt")
            .readText(Charsets.UTF_8)
        assertFalse(
            "MopoDatabase.kt dilarang memakai fallbackToDestructiveMigration",
            dbSource.contains("fallbackToDestructiveMigration")
        )
        assertTrue(
            "MopoDatabase.kt wajib memanggil addMigrations(*MopoMigrations.ALL_MIGRATIONS)",
            dbSource.contains("addMigrations(*MopoMigrations.ALL_MIGRATIONS)")
        )
        assertEquals(1, MopoMigrations.ALL_MIGRATIONS.size)
        assertEquals(1, MopoMigrations.MIGRATION_1_2.startVersion)
        assertEquals(2, MopoMigrations.MIGRATION_1_2.endVersion)
    }
}
