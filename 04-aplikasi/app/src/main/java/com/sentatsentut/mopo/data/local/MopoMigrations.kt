package com.sentatsentut.mopo.data.local

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * Explicit Room Migration registry for MOPO.
 *
 * MANDATORY RULE:
 * Never use destructive schema fallback on production or debug APK builds.
 * All schema upgrades preserve 100% of existing user data and remain compatible
 * with SQLite 3.19 on Android 8.0 (minSdk = 26).
 */
object MopoMigrations {

    val MIGRATION_1_2: Migration = object : Migration(1, 2) {
        override fun migrate(db: SupportSQLiteDatabase) {
            // 1. Create user_accounts + indices
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `user_accounts` (
                    `account_id` TEXT NOT NULL,
                    `username` TEXT NOT NULL,
                    `email` TEXT,
                    `display_name` TEXT NOT NULL DEFAULT 'Pengguna MOPO',
                    `password_hash` TEXT NOT NULL,
                    `password_salt` TEXT NOT NULL,
                    `created_at` INTEGER NOT NULL,
                    `last_login_at` INTEGER NOT NULL,
                    PRIMARY KEY(`account_id`)
                )
                """.trimIndent()
            )
            db.execSQL(
                "CREATE UNIQUE INDEX IF NOT EXISTS `idx_user_accounts_username` ON `user_accounts` (`username`)"
            )
            db.execSQL(
                "CREATE INDEX IF NOT EXISTS `idx_user_accounts_email` ON `user_accounts` (`email`)"
            )

            // 2. Create account_settings
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `account_settings` (
                    `account_id` TEXT NOT NULL,
                    `language_code` TEXT NOT NULL DEFAULT 'id',
                    `theme_mode` TEXT NOT NULL DEFAULT 'light',
                    `default_area` TEXT NOT NULL DEFAULT 'ALL_DIY',
                    `daily_budget_idr` INTEGER NOT NULL DEFAULT 50000,
                    `monthly_budget_idr` INTEGER NOT NULL DEFAULT 1500000,
                    `use_gps` INTEGER NOT NULL DEFAULT 1,
                    `onboarding_completed` INTEGER NOT NULL DEFAULT 0,
                    `updated_at` INTEGER NOT NULL,
                    PRIMARY KEY(`account_id`),
                    FOREIGN KEY(`account_id`) REFERENCES `user_accounts`(`account_id`)
                        ON UPDATE NO ACTION ON DELETE CASCADE
                )
                """.trimIndent()
            )

            // 3. Create user_habits
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `user_habits` (
                    `account_id` TEXT NOT NULL,
                    `top_category` TEXT,
                    `favorite_area` TEXT,
                    `avg_meal_spend_idr` INTEGER NOT NULL DEFAULT 0,
                    `total_solo_decisions` INTEGER NOT NULL DEFAULT 0,
                    `total_group_decisions` INTEGER NOT NULL DEFAULT 0,
                    `total_expenses_count` INTEGER NOT NULL DEFAULT 0,
                    `peak_meal_slot` TEXT,
                    `category_counts_json` TEXT NOT NULL DEFAULT '{}',
                    `top_restaurant_id` TEXT,
                    `top_restaurant_name` TEXT,
                    `updated_at` INTEGER NOT NULL,
                    PRIMARY KEY(`account_id`),
                    FOREIGN KEY(`account_id`) REFERENCES `user_accounts`(`account_id`)
                        ON UPDATE NO ACTION ON DELETE CASCADE
                )
                """.trimIndent()
            )

            // 4. Add account_id + indices on food_expenses
            db.execSQL(
                "ALTER TABLE `food_expenses` ADD COLUMN `account_id` TEXT NOT NULL DEFAULT 'local_default'"
            )
            db.execSQL(
                "CREATE INDEX IF NOT EXISTS `idx_food_expenses_account` ON `food_expenses` (`account_id`)"
            )
            db.execSQL(
                "CREATE INDEX IF NOT EXISTS `idx_food_expenses_account_eaten` ON `food_expenses` (`account_id`, `eaten_at`)"
            )

            // 5. Add account_id + indices on decision_history
            db.execSQL(
                "ALTER TABLE `decision_history` ADD COLUMN `account_id` TEXT NOT NULL DEFAULT 'local_default'"
            )
            db.execSQL(
                "CREATE INDEX IF NOT EXISTS `idx_decision_history_account` ON `decision_history` (`account_id`)"
            )
            db.execSQL(
                "CREATE INDEX IF NOT EXISTS `idx_decision_history_account_decided` ON `decision_history` (`account_id`, `decided_at`)"
            )

            // 6. Add account_id + indices on group_sessions
            db.execSQL(
                "ALTER TABLE `group_sessions` ADD COLUMN `account_id` TEXT NOT NULL DEFAULT 'local_default'"
            )
            db.execSQL(
                "CREATE INDEX IF NOT EXISTS `idx_group_sessions_account` ON `group_sessions` (`account_id`)"
            )
            db.execSQL(
                "CREATE INDEX IF NOT EXISTS `idx_group_sessions_account_status_created` ON `group_sessions` (`account_id`, `status`, `created_at`)"
            )

            // 7. Upgrade favorites to composite PK (account_id, restaurant_id) via SQLite 3.19 4-step pattern
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `favorites_new` (
                    `account_id` TEXT NOT NULL DEFAULT 'local_default',
                    `restaurant_id` TEXT NOT NULL,
                    `created_at` INTEGER NOT NULL,
                    PRIMARY KEY(`account_id`, `restaurant_id`),
                    FOREIGN KEY(`restaurant_id`) REFERENCES `restaurants`(`id`)
                        ON UPDATE NO ACTION ON DELETE CASCADE
                )
                """.trimIndent()
            )
            db.execSQL(
                """
                INSERT INTO `favorites_new` (`account_id`, `restaurant_id`, `created_at`)
                SELECT 'local_default', `restaurant_id`, `created_at` FROM `favorites`
                """.trimIndent()
            )
            db.execSQL("DROP TABLE `favorites`")
            db.execSQL("ALTER TABLE `favorites_new` RENAME TO `favorites`")
            db.execSQL("CREATE INDEX IF NOT EXISTS `idx_favorites_created_at` ON `favorites` (`created_at`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `idx_favorites_account` ON `favorites` (`account_id`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `idx_favorites_restaurant` ON `favorites` (`restaurant_id`)")

            // 8. Backfill legacy 'local_default' account from v1 user_profile if present + safe fallback
            db.execSQL(
                """
                INSERT OR IGNORE INTO `user_accounts` (
                    `account_id`, `username`, `email`, `display_name`,
                    `password_hash`, `password_salt`, `created_at`, `last_login_at`
                )
                SELECT
                    'local_default', 'local_default', NULL, `display_name`,
                    '', '', `created_at`, `updated_at`
                FROM `user_profile`
                WHERE `id` = 1
                """.trimIndent()
            )
            db.execSQL(
                """
                INSERT OR IGNORE INTO `user_accounts` (
                    `account_id`, `username`, `email`, `display_name`,
                    `password_hash`, `password_salt`, `created_at`, `last_login_at`
                )
                VALUES (
                    'local_default', 'local_default', NULL, 'Pengguna MOPO',
                    '', '',
                    CAST(strftime('%s', 'now') AS INTEGER) * 1000,
                    CAST(strftime('%s', 'now') AS INTEGER) * 1000
                )
                """.trimIndent()
            )
            db.execSQL(
                """
                INSERT OR IGNORE INTO `account_settings` (
                    `account_id`, `language_code`, `theme_mode`, `default_area`,
                    `daily_budget_idr`, `monthly_budget_idr`, `use_gps`, `onboarding_completed`, `updated_at`
                )
                SELECT
                    'local_default', 'id', 'light', `default_area`,
                    `daily_budget_idr`, `monthly_budget_idr`, 1, 1, `updated_at`
                FROM `user_profile`
                WHERE `id` = 1
                """.trimIndent()
            )
            db.execSQL(
                """
                INSERT OR IGNORE INTO `account_settings` (
                    `account_id`, `language_code`, `theme_mode`, `default_area`,
                    `daily_budget_idr`, `monthly_budget_idr`, `use_gps`, `onboarding_completed`, `updated_at`
                )
                VALUES (
                    'local_default', 'id', 'light', 'ALL_DIY',
                    50000, 1500000, 1, 0,
                    CAST(strftime('%s', 'now') AS INTEGER) * 1000
                )
                """.trimIndent()
            )
            db.execSQL(
                """
                INSERT OR IGNORE INTO `user_habits` (
                    `account_id`, `top_category`, `favorite_area`, `avg_meal_spend_idr`,
                    `total_solo_decisions`, `total_group_decisions`, `total_expenses_count`,
                    `peak_meal_slot`, `category_counts_json`, `top_restaurant_id`, `top_restaurant_name`, `updated_at`
                )
                VALUES (
                    'local_default',
                    NULL,
                    NULL,
                    COALESCE(
                        (SELECT CASE WHEN COUNT(*) > 0 THEN SUM(`amount_idr`) / COUNT(*) ELSE 0 END
                         FROM `food_expenses` WHERE `account_id` = 'local_default'),
                        0
                    ),
                    (SELECT COUNT(*) FROM `decision_history` WHERE `account_id` = 'local_default' AND `mode` = 'SOLO'),
                    (SELECT COUNT(*) FROM `decision_history` WHERE `account_id` = 'local_default' AND `mode` = 'GROUP'),
                    (SELECT COUNT(*) FROM `food_expenses` WHERE `account_id` = 'local_default'),
                    NULL,
                    '{}',
                    NULL,
                    NULL,
                    CAST(strftime('%s', 'now') AS INTEGER) * 1000
                )
                """.trimIndent()
            )
        }
    }

    val ALL_MIGRATIONS: Array<Migration> = arrayOf(MIGRATION_1_2)
}
