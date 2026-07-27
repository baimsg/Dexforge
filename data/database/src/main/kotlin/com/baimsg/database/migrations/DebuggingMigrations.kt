package com.baimsg.database.migrations

import androidx.room.DeleteColumn
import androidx.room.migration.AutoMigrationSpec
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * Create by Baimsg on 2023/11/29
 *
 **/
public object DebuggingMigrations {

    public val MIGRATIONS: Array<Migration>
        get() = arrayOf(
            object : Migration(11, 12) {
                override fun migrate(db: SupportSQLiteDatabase) {
                    db.execSQL("DROP TABLE IF EXISTS `records`")
                    db.execSQL(
                        """
                        CREATE TABLE IF NOT EXISTS `records` (
                            `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                            `package_name` TEXT NOT NULL,
                            `process_name` TEXT NOT NULL,
                            `process_id` INTEGER,
                            `thread_name` TEXT NOT NULL,
                            `thread_id` INTEGER,
                            `action_type` TEXT NOT NULL,
                            `display_type` TEXT NOT NULL,
                            `status` TEXT NOT NULL,
                            `importance` INTEGER NOT NULL,
                            `title` TEXT NOT NULL,
                            `subtitle` TEXT NOT NULL,
                            `summary` TEXT NOT NULL,
                            `tags` TEXT NOT NULL,
                            `target` TEXT NOT NULL,
                            `target_type` TEXT,
                            `operation` TEXT NOT NULL,
                            `stage` TEXT,
                            `declaring_class` TEXT NOT NULL,
                            `member_name` TEXT NOT NULL,
                            `member_signature` TEXT NOT NULL,
                            `group_key` TEXT NOT NULL,
                            `object_key` TEXT NOT NULL,
                            `rule_id` INTEGER,
                            `rule_name` TEXT NOT NULL,
                            `args` TEXT NOT NULL,
                            `result` TEXT,
                            `before_value` TEXT,
                            `after_value` TEXT,
                            `extras_json` TEXT,
                            `message` TEXT NOT NULL,
                            `call_stacks` TEXT NOT NULL,
                            `read_time` INTEGER,
                            `last_updated_time` INTEGER NOT NULL,
                            `last_action_time` INTEGER NOT NULL
                        )
                        """.trimIndent()
                    )
                    db.execSQL("CREATE INDEX IF NOT EXISTS `index_records_package_name` ON `records` (`package_name`)")
                    db.execSQL("CREATE INDEX IF NOT EXISTS `index_records_action_type` ON `records` (`action_type`)")
                    db.execSQL("CREATE INDEX IF NOT EXISTS `index_records_display_type` ON `records` (`display_type`)")
                    db.execSQL("CREATE INDEX IF NOT EXISTS `index_records_status` ON `records` (`status`)")
                    db.execSQL("CREATE INDEX IF NOT EXISTS `index_records_last_action_time` ON `records` (`last_action_time`)")
                    db.execSQL("CREATE INDEX IF NOT EXISTS `index_records_package_name_last_action_time` ON `records` (`package_name`, `last_action_time`)")
                    db.execSQL("CREATE INDEX IF NOT EXISTS `index_records_package_name_action_type_last_action_time` ON `records` (`package_name`, `action_type`, `last_action_time`)")
                    db.execSQL("CREATE INDEX IF NOT EXISTS `index_records_group_key_last_action_time` ON `records` (`group_key`, `last_action_time`)")
                    db.execSQL("CREATE INDEX IF NOT EXISTS `index_records_object_key_last_action_time` ON `records` (`object_key`, `last_action_time`)")
                    db.execSQL("CREATE INDEX IF NOT EXISTS `index_records_rule_id` ON `records` (`rule_id`)")
                }
            },
            object : Migration(12, 13) {
                override fun migrate(db: SupportSQLiteDatabase) {
                    db.execSQL(
                        """
                        CREATE TABLE IF NOT EXISTS `app_settings_new` (
                            `package_name` TEXT NOT NULL,
                            `enabled` INTEGER NOT NULL,
                            `enabled_message_digest` INTEGER NOT NULL DEFAULT 0,
                            `enabled_hash_mac` INTEGER NOT NULL DEFAULT 0,
                            `enabled_encryption_cipher` INTEGER NOT NULL DEFAULT 0,
                            `hide_vpn` INTEGER NOT NULL DEFAULT 0,
                            `hide_wifi_proxy` INTEGER NOT NULL DEFAULT 0,
                            `disable_ssl` INTEGER NOT NULL DEFAULT 0,
                            `prevent_app_exit` INTEGER NOT NULL DEFAULT 0,
                            `prevent_app_crash` INTEGER NOT NULL DEFAULT 0,
                            `log_capture` INTEGER NOT NULL DEFAULT 0,
                            `file_capture` INTEGER NOT NULL DEFAULT 0,
                            `application_life_cycle` INTEGER NOT NULL DEFAULT 0,
                            `click_capture` INTEGER NOT NULL DEFAULT 0,
                            `package_manager_capture` INTEGER NOT NULL DEFAULT 0,
                            `shared_preferences_capture` INTEGER NOT NULL DEFAULT 0,
                            `sqlite_capture` INTEGER NOT NULL DEFAULT 0,
                            `ui_capture` INTEGER NOT NULL DEFAULT 0,
                            `web_view_capture` INTEGER NOT NULL DEFAULT 0,
                            `allowed_screenshots` INTEGER NOT NULL DEFAULT 0,
                            `custom_hook_enabled` INTEGER NOT NULL DEFAULT 0,
                            PRIMARY KEY(`package_name`)
                        )
                        """.trimIndent()
                    )
                    db.execSQL(
                        """
                        INSERT INTO `app_settings_new` (
                            `package_name`,
                            `enabled`,
                            `enabled_message_digest`,
                            `enabled_hash_mac`,
                            `enabled_encryption_cipher`,
                            `hide_vpn`,
                            `hide_wifi_proxy`,
                            `disable_ssl`,
                            `prevent_app_exit`,
                            `prevent_app_crash`,
                            `log_capture`,
                            `file_capture`,
                            `application_life_cycle`,
                            `click_capture`,
                            `package_manager_capture`,
                            `shared_preferences_capture`,
                            `sqlite_capture`,
                            `ui_capture`,
                            `web_view_capture`,
                            `allowed_screenshots`,
                            `custom_hook_enabled`
                        )
                        SELECT
                            `package_name`,
                            `enabled`,
                            `enabled_message_digest`,
                            `enabled_hash_mac`,
                            `enabled_encryption_cipher`,
                            `hide_vpn`,
                            `hide_wifi_proxy`,
                            `disable_ssl`,
                            `prevent_app_exit`,
                            `prevent_app_crash`,
                            `log_capture`,
                            `file_capture`,
                            `application_life_cycle`,
                            `click_capture`,
                            `package_manager_capture`,
                            `shared_preferences_capture`,
                            `sqlite_capture`,
                            `ui_capture`,
                            `web_view_capture`,
                            `allowed_screenshots`,
                            `custom_hook_enabled`
                        FROM `app_settings`
                        """.trimIndent()
                    )
                    db.execSQL("DROP TABLE `app_settings`")
                    db.execSQL("ALTER TABLE `app_settings_new` RENAME TO `app_settings`")
                }
            },
            object : Migration(13, 14) {
                override fun migrate(db: SupportSQLiteDatabase) {
                    db.execSQL(
                        """
                        CREATE TABLE IF NOT EXISTS `records_new` (
                            `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                            `package_name` TEXT NOT NULL,
                            `process_name` TEXT NOT NULL,
                            `process_id` INTEGER,
                            `thread_name` TEXT NOT NULL,
                            `thread_id` INTEGER,
                            `action_type` TEXT NOT NULL,
                            `status` TEXT NOT NULL,
                            `importance` INTEGER NOT NULL,
                            `target` TEXT NOT NULL,
                            `target_type` TEXT,
                            `operation` TEXT NOT NULL,
                            `stage` TEXT,
                            `declaring_class` TEXT NOT NULL,
                            `member_name` TEXT NOT NULL,
                            `member_signature` TEXT NOT NULL,
                            `group_key` TEXT NOT NULL,
                            `object_key` TEXT NOT NULL,
                            `rule_id` INTEGER,
                            `rule_name` TEXT NOT NULL,
                            `args` TEXT NOT NULL,
                            `result` TEXT,
                            `before_value` TEXT,
                            `after_value` TEXT,
                            `extras_json` TEXT,
                            `message` TEXT NOT NULL,
                            `call_stacks` TEXT NOT NULL,
                            `read_time` INTEGER DEFAULT NULL,
                            `last_updated_time` INTEGER NOT NULL,
                            `last_action_time` INTEGER NOT NULL
                        )
                        """.trimIndent()
                    )
                    db.execSQL(
                        """
                        INSERT INTO `records_new` (
                            `id`,
                            `package_name`,
                            `process_name`,
                            `process_id`,
                            `thread_name`,
                            `thread_id`,
                            `action_type`,
                            `status`,
                            `importance`,
                            `target`,
                            `target_type`,
                            `operation`,
                            `stage`,
                            `declaring_class`,
                            `member_name`,
                            `member_signature`,
                            `group_key`,
                            `object_key`,
                            `rule_id`,
                            `rule_name`,
                            `args`,
                            `result`,
                            `before_value`,
                            `after_value`,
                            `extras_json`,
                            `message`,
                            `call_stacks`,
                            `read_time`,
                            `last_updated_time`,
                            `last_action_time`
                        )
                        SELECT
                            `id`,
                            `package_name`,
                            `process_name`,
                            `process_id`,
                            `thread_name`,
                            `thread_id`,
                            `action_type`,
                            `status`,
                            `importance`,
                            `target`,
                            `target_type`,
                            `operation`,
                            `stage`,
                            `declaring_class`,
                            `member_name`,
                            `member_signature`,
                            `group_key`,
                            `object_key`,
                            `rule_id`,
                            `rule_name`,
                            `args`,
                            `result`,
                            `before_value`,
                            `after_value`,
                            `extras_json`,
                            `message`,
                            `call_stacks`,
                            `read_time`,
                            `last_updated_time`,
                            `last_action_time`
                        FROM `records`
                        """.trimIndent()
                    )
                    db.execSQL("DROP TABLE `records`")
                    db.execSQL("ALTER TABLE `records_new` RENAME TO `records`")
                    db.execSQL("CREATE INDEX IF NOT EXISTS `index_records_package_name` ON `records` (`package_name`)")
                    db.execSQL("CREATE INDEX IF NOT EXISTS `index_records_action_type` ON `records` (`action_type`)")
                    db.execSQL("CREATE INDEX IF NOT EXISTS `index_records_status` ON `records` (`status`)")
                    db.execSQL("CREATE INDEX IF NOT EXISTS `index_records_last_action_time` ON `records` (`last_action_time`)")
                    db.execSQL("CREATE INDEX IF NOT EXISTS `index_records_package_name_last_action_time` ON `records` (`package_name`, `last_action_time`)")
                    db.execSQL("CREATE INDEX IF NOT EXISTS `index_records_package_name_action_type_last_action_time` ON `records` (`package_name`, `action_type`, `last_action_time`)")
                    db.execSQL("CREATE INDEX IF NOT EXISTS `index_records_group_key_last_action_time` ON `records` (`group_key`, `last_action_time`)")
                    db.execSQL("CREATE INDEX IF NOT EXISTS `index_records_object_key_last_action_time` ON `records` (`object_key`, `last_action_time`)")
                    db.execSQL("CREATE INDEX IF NOT EXISTS `index_records_rule_id` ON `records` (`rule_id`)")
                }
            },
            object : Migration(14, 15) {
                override fun migrate(db: SupportSQLiteDatabase) {
                    db.execSQL(
                        """
                        CREATE TABLE IF NOT EXISTS `app_settings_new` (
                            `package_name` TEXT NOT NULL,
                            `enabled` INTEGER NOT NULL,
                            `enabled_message_digest` INTEGER NOT NULL DEFAULT 0,
                            `enabled_hash_mac` INTEGER NOT NULL DEFAULT 0,
                            `enabled_encryption_cipher` INTEGER NOT NULL DEFAULT 0,
                            `hide_vpn` INTEGER NOT NULL DEFAULT 0,
                            `hide_wifi_proxy` INTEGER NOT NULL DEFAULT 0,
                            `disable_ssl` INTEGER NOT NULL DEFAULT 0,
                            `prevent_app_exit` INTEGER NOT NULL DEFAULT 0,
                            `prevent_app_crash` INTEGER NOT NULL DEFAULT 0,
                            `log_capture` INTEGER NOT NULL DEFAULT 0,
                            `assets_capture` INTEGER NOT NULL DEFAULT 0,
                            `file_read_capture` INTEGER NOT NULL DEFAULT 0,
                            `file_write_capture` INTEGER NOT NULL DEFAULT 0,
                            `file_delete_capture` INTEGER NOT NULL DEFAULT 0,
                            `application_life_cycle` INTEGER NOT NULL DEFAULT 0,
                            `click_capture` INTEGER NOT NULL DEFAULT 0,
                            `package_manager_capture` INTEGER NOT NULL DEFAULT 0,
                            `shared_preferences_capture` INTEGER NOT NULL DEFAULT 0,
                            `sqlite_capture` INTEGER NOT NULL DEFAULT 0,
                            `ui_capture` INTEGER NOT NULL DEFAULT 0,
                            `web_view_capture` INTEGER NOT NULL DEFAULT 0,
                            `allowed_screenshots` INTEGER NOT NULL DEFAULT 0,
                            `custom_hook_enabled` INTEGER NOT NULL DEFAULT 0,
                            PRIMARY KEY(`package_name`)
                        )
                        """.trimIndent()
                    )
                    db.execSQL(
                        """
                        INSERT INTO `app_settings_new` (
                            `package_name`,
                            `enabled`,
                            `enabled_message_digest`,
                            `enabled_hash_mac`,
                            `enabled_encryption_cipher`,
                            `hide_vpn`,
                            `hide_wifi_proxy`,
                            `disable_ssl`,
                            `prevent_app_exit`,
                            `prevent_app_crash`,
                            `log_capture`,
                            `assets_capture`,
                            `file_read_capture`,
                            `file_write_capture`,
                            `file_delete_capture`,
                            `application_life_cycle`,
                            `click_capture`,
                            `package_manager_capture`,
                            `shared_preferences_capture`,
                            `sqlite_capture`,
                            `ui_capture`,
                            `web_view_capture`,
                            `allowed_screenshots`,
                            `custom_hook_enabled`
                        )
                        SELECT
                            `package_name`,
                            `enabled`,
                            `enabled_message_digest`,
                            `enabled_hash_mac`,
                            `enabled_encryption_cipher`,
                            `hide_vpn`,
                            `hide_wifi_proxy`,
                            `disable_ssl`,
                            `prevent_app_exit`,
                            `prevent_app_crash`,
                            `log_capture`,
                            `file_capture`,
                            `file_capture`,
                            `file_capture`,
                            `file_capture`,
                            `application_life_cycle`,
                            `click_capture`,
                            `package_manager_capture`,
                            `shared_preferences_capture`,
                            `sqlite_capture`,
                            `ui_capture`,
                            `web_view_capture`,
                            `allowed_screenshots`,
                            `custom_hook_enabled`
                        FROM `app_settings`
                        """.trimIndent()
                    )
                    db.execSQL("DROP TABLE `app_settings`")
                    db.execSQL("ALTER TABLE `app_settings_new` RENAME TO `app_settings`")
                }
            },
            object : Migration(15, 16) {
                override fun migrate(db: SupportSQLiteDatabase) {
                    db.execSQL(
                        """
                        CREATE TABLE IF NOT EXISTS `app_settings_new` (
                            `package_name` TEXT NOT NULL,
                            `enabled` INTEGER NOT NULL,
                            `enabled_message_digest` INTEGER NOT NULL DEFAULT 0,
                            `enabled_hash_mac` INTEGER NOT NULL DEFAULT 0,
                            `enabled_encryption_cipher` INTEGER NOT NULL DEFAULT 0,
                            `hide_vpn` INTEGER NOT NULL DEFAULT 0,
                            `hide_wifi_proxy` INTEGER NOT NULL DEFAULT 0,
                            `disable_ssl` INTEGER NOT NULL DEFAULT 0,
                            `prevent_app_exit` INTEGER NOT NULL DEFAULT 0,
                            `prevent_app_crash` INTEGER NOT NULL DEFAULT 0,
                            `log_capture_d` INTEGER NOT NULL DEFAULT 0,
                            `log_capture_i` INTEGER NOT NULL DEFAULT 0,
                            `log_capture_w` INTEGER NOT NULL DEFAULT 0,
                            `log_capture_e` INTEGER NOT NULL DEFAULT 0,
                            `assets_capture` INTEGER NOT NULL DEFAULT 0,
                            `file_read_capture` INTEGER NOT NULL DEFAULT 0,
                            `file_write_capture` INTEGER NOT NULL DEFAULT 0,
                            `file_delete_capture` INTEGER NOT NULL DEFAULT 0,
                            `application_life_cycle` INTEGER NOT NULL DEFAULT 0,
                            `click_capture` INTEGER NOT NULL DEFAULT 0,
                            `package_manager_capture` INTEGER NOT NULL DEFAULT 0,
                            `shared_preferences_capture` INTEGER NOT NULL DEFAULT 0,
                            `sqlite_capture` INTEGER NOT NULL DEFAULT 0,
                            `ui_capture` INTEGER NOT NULL DEFAULT 0,
                            `web_view_capture` INTEGER NOT NULL DEFAULT 0,
                            `allowed_screenshots` INTEGER NOT NULL DEFAULT 0,
                            `custom_hook_enabled` INTEGER NOT NULL DEFAULT 0,
                            PRIMARY KEY(`package_name`)
                        )
                        """.trimIndent()
                    )
                    db.execSQL(
                        """
                        INSERT INTO `app_settings_new` (
                            `package_name`,
                            `enabled`,
                            `enabled_message_digest`,
                            `enabled_hash_mac`,
                            `enabled_encryption_cipher`,
                            `hide_vpn`,
                            `hide_wifi_proxy`,
                            `disable_ssl`,
                            `prevent_app_exit`,
                            `prevent_app_crash`,
                            `log_capture_d`,
                            `log_capture_i`,
                            `log_capture_w`,
                            `log_capture_e`,
                            `assets_capture`,
                            `file_read_capture`,
                            `file_write_capture`,
                            `file_delete_capture`,
                            `application_life_cycle`,
                            `click_capture`,
                            `package_manager_capture`,
                            `shared_preferences_capture`,
                            `sqlite_capture`,
                            `ui_capture`,
                            `web_view_capture`,
                            `allowed_screenshots`,
                            `custom_hook_enabled`
                        )
                        SELECT
                            `package_name`,
                            `enabled`,
                            `enabled_message_digest`,
                            `enabled_hash_mac`,
                            `enabled_encryption_cipher`,
                            `hide_vpn`,
                            `hide_wifi_proxy`,
                            `disable_ssl`,
                            `prevent_app_exit`,
                            `prevent_app_crash`,
                            `log_capture`,
                            `log_capture`,
                            `log_capture`,
                            `log_capture`,
                            `assets_capture`,
                            `file_read_capture`,
                            `file_write_capture`,
                            `file_delete_capture`,
                            `application_life_cycle`,
                            `click_capture`,
                            `package_manager_capture`,
                            `shared_preferences_capture`,
                            `sqlite_capture`,
                            `ui_capture`,
                            `web_view_capture`,
                            `allowed_screenshots`,
                            `custom_hook_enabled`
                        FROM `app_settings`
                        """.trimIndent()
                    )
                    db.execSQL("DROP TABLE `app_settings`")
                    db.execSQL("ALTER TABLE `app_settings_new` RENAME TO `app_settings`")
                }
            },
            object : Migration(16, 17) {
                override fun migrate(db: SupportSQLiteDatabase) {
                    db.execSQL(
                        """
                        CREATE TABLE IF NOT EXISTS `app_settings_new` (
                            `package_name` TEXT NOT NULL,
                            `enabled` INTEGER NOT NULL,
                            `enabled_message_digest` INTEGER NOT NULL DEFAULT 0,
                            `enabled_hash_mac` INTEGER NOT NULL DEFAULT 0,
                            `enabled_encryption_cipher` INTEGER NOT NULL DEFAULT 0,
                            `hide_vpn` INTEGER NOT NULL DEFAULT 0,
                            `hide_wifi_proxy` INTEGER NOT NULL DEFAULT 0,
                            `disable_ssl` INTEGER NOT NULL DEFAULT 0,
                            `prevent_app_exit` INTEGER NOT NULL DEFAULT 0,
                            `prevent_app_crash` INTEGER NOT NULL DEFAULT 0,
                            `log_capture_d` INTEGER NOT NULL DEFAULT 0,
                            `log_capture_i` INTEGER NOT NULL DEFAULT 0,
                            `log_capture_w` INTEGER NOT NULL DEFAULT 0,
                            `log_capture_e` INTEGER NOT NULL DEFAULT 0,
                            `assets_capture` INTEGER NOT NULL DEFAULT 0,
                            `file_read_capture` INTEGER NOT NULL DEFAULT 0,
                            `file_write_capture` INTEGER NOT NULL DEFAULT 0,
                            `file_delete_capture` INTEGER NOT NULL DEFAULT 0,
                            `application_life_cycle` INTEGER NOT NULL DEFAULT 0,
                            `click_capture` INTEGER NOT NULL DEFAULT 0,
                            `package_manager_capture` INTEGER NOT NULL DEFAULT 0,
                            `sp_init_capture` INTEGER NOT NULL DEFAULT 0,
                            `sp_get_capture` INTEGER NOT NULL DEFAULT 0,
                            `sp_put_capture` INTEGER NOT NULL DEFAULT 0,
                            `sqlite_capture` INTEGER NOT NULL DEFAULT 0,
                            `ui_capture` INTEGER NOT NULL DEFAULT 0,
                            `web_view_capture` INTEGER NOT NULL DEFAULT 0,
                            `allowed_screenshots` INTEGER NOT NULL DEFAULT 0,
                            `custom_hook_enabled` INTEGER NOT NULL DEFAULT 0,
                            PRIMARY KEY(`package_name`)
                        )
                        """.trimIndent()
                    )
                    db.execSQL(
                        """
                        INSERT INTO `app_settings_new` (
                            `package_name`,
                            `enabled`,
                            `enabled_message_digest`,
                            `enabled_hash_mac`,
                            `enabled_encryption_cipher`,
                            `hide_vpn`,
                            `hide_wifi_proxy`,
                            `disable_ssl`,
                            `prevent_app_exit`,
                            `prevent_app_crash`,
                            `log_capture_d`,
                            `log_capture_i`,
                            `log_capture_w`,
                            `log_capture_e`,
                            `assets_capture`,
                            `file_read_capture`,
                            `file_write_capture`,
                            `file_delete_capture`,
                            `application_life_cycle`,
                            `click_capture`,
                            `package_manager_capture`,
                            `sp_init_capture`,
                            `sp_get_capture`,
                            `sp_put_capture`,
                            `sqlite_capture`,
                            `ui_capture`,
                            `web_view_capture`,
                            `allowed_screenshots`,
                            `custom_hook_enabled`
                        )
                        SELECT
                            `package_name`,
                            `enabled`,
                            `enabled_message_digest`,
                            `enabled_hash_mac`,
                            `enabled_encryption_cipher`,
                            `hide_vpn`,
                            `hide_wifi_proxy`,
                            `disable_ssl`,
                            `prevent_app_exit`,
                            `prevent_app_crash`,
                            `log_capture_d`,
                            `log_capture_i`,
                            `log_capture_w`,
                            `log_capture_e`,
                            `assets_capture`,
                            `file_read_capture`,
                            `file_write_capture`,
                            `file_delete_capture`,
                            `application_life_cycle`,
                            `click_capture`,
                            `package_manager_capture`,
                            `shared_preferences_capture`,
                            `shared_preferences_capture`,
                            `shared_preferences_capture`,
                            `sqlite_capture`,
                            `ui_capture`,
                            `web_view_capture`,
                            `allowed_screenshots`,
                            `custom_hook_enabled`
                        FROM `app_settings`
                        """.trimIndent()
                    )
                    db.execSQL("DROP TABLE `app_settings`")
                    db.execSQL("ALTER TABLE `app_settings_new` RENAME TO `app_settings`")
                }
            },
            object : Migration(17, 18) {
                override fun migrate(db: SupportSQLiteDatabase) {
                    db.execSQL(
                        """
                        CREATE TABLE IF NOT EXISTS `app_settings_new` (
                            `package_name` TEXT NOT NULL,
                            `enabled` INTEGER NOT NULL,
                            `enabled_message_digest` INTEGER NOT NULL DEFAULT 0,
                            `enabled_hash_mac` INTEGER NOT NULL DEFAULT 0,
                            `enabled_encryption_cipher` INTEGER NOT NULL DEFAULT 0,
                            `hide_vpn` INTEGER NOT NULL DEFAULT 0,
                            `hide_wifi_proxy` INTEGER NOT NULL DEFAULT 0,
                            `disable_ssl` INTEGER NOT NULL DEFAULT 0,
                            `prevent_app_exit` INTEGER NOT NULL DEFAULT 0,
                            `prevent_app_crash` INTEGER NOT NULL DEFAULT 0,
                            `log_capture_d` INTEGER NOT NULL DEFAULT 0,
                            `log_capture_i` INTEGER NOT NULL DEFAULT 0,
                            `log_capture_w` INTEGER NOT NULL DEFAULT 0,
                            `log_capture_e` INTEGER NOT NULL DEFAULT 0,
                            `assets_capture` INTEGER NOT NULL DEFAULT 0,
                            `file_read_capture` INTEGER NOT NULL DEFAULT 0,
                            `file_write_capture` INTEGER NOT NULL DEFAULT 0,
                            `file_delete_capture` INTEGER NOT NULL DEFAULT 0,
                            `application_life_cycle` INTEGER NOT NULL DEFAULT 0,
                            `click_capture` INTEGER NOT NULL DEFAULT 0,
                            `package_manager_capture` INTEGER NOT NULL DEFAULT 0,
                            `sp_init_capture` INTEGER NOT NULL DEFAULT 0,
                            `sp_get_capture` INTEGER NOT NULL DEFAULT 0,
                            `sp_put_capture` INTEGER NOT NULL DEFAULT 0,
                            `sqlite_open_capture` INTEGER NOT NULL DEFAULT 0,
                            `sqlite_insert_capture` INTEGER NOT NULL DEFAULT 0,
                            `sqlite_delete_capture` INTEGER NOT NULL DEFAULT 0,
                            `sqlite_update_capture` INTEGER NOT NULL DEFAULT 0,
                            `sqlite_query_capture` INTEGER NOT NULL DEFAULT 0,
                            `sqlite_execute_sql_capture` INTEGER NOT NULL DEFAULT 0,
                            `ui_capture` INTEGER NOT NULL DEFAULT 0,
                            `web_view_capture` INTEGER NOT NULL DEFAULT 0,
                            `allowed_screenshots` INTEGER NOT NULL DEFAULT 0,
                            `custom_hook_enabled` INTEGER NOT NULL DEFAULT 0,
                            PRIMARY KEY(`package_name`)
                        )
                        """.trimIndent()
                    )
                    db.execSQL(
                        """
                        INSERT INTO `app_settings_new` (
                            `package_name`,
                            `enabled`,
                            `enabled_message_digest`,
                            `enabled_hash_mac`,
                            `enabled_encryption_cipher`,
                            `hide_vpn`,
                            `hide_wifi_proxy`,
                            `disable_ssl`,
                            `prevent_app_exit`,
                            `prevent_app_crash`,
                            `log_capture_d`,
                            `log_capture_i`,
                            `log_capture_w`,
                            `log_capture_e`,
                            `assets_capture`,
                            `file_read_capture`,
                            `file_write_capture`,
                            `file_delete_capture`,
                            `application_life_cycle`,
                            `click_capture`,
                            `package_manager_capture`,
                            `sp_init_capture`,
                            `sp_get_capture`,
                            `sp_put_capture`,
                            `sqlite_open_capture`,
                            `sqlite_insert_capture`,
                            `sqlite_delete_capture`,
                            `sqlite_update_capture`,
                            `sqlite_query_capture`,
                            `sqlite_execute_sql_capture`,
                            `ui_capture`,
                            `web_view_capture`,
                            `allowed_screenshots`,
                            `custom_hook_enabled`
                        )
                        SELECT
                            `package_name`,
                            `enabled`,
                            `enabled_message_digest`,
                            `enabled_hash_mac`,
                            `enabled_encryption_cipher`,
                            `hide_vpn`,
                            `hide_wifi_proxy`,
                            `disable_ssl`,
                            `prevent_app_exit`,
                            `prevent_app_crash`,
                            `log_capture_d`,
                            `log_capture_i`,
                            `log_capture_w`,
                            `log_capture_e`,
                            `assets_capture`,
                            `file_read_capture`,
                            `file_write_capture`,
                            `file_delete_capture`,
                            `application_life_cycle`,
                            `click_capture`,
                            `package_manager_capture`,
                            `sp_init_capture`,
                            `sp_get_capture`,
                            `sp_put_capture`,
                            `sqlite_capture`,
                            `sqlite_capture`,
                            `sqlite_capture`,
                            `sqlite_capture`,
                            `sqlite_capture`,
                            `sqlite_capture`,
                            `ui_capture`,
                            `web_view_capture`,
                            `allowed_screenshots`,
                            `custom_hook_enabled`
                        FROM `app_settings`
                        """.trimIndent()
                    )
                    db.execSQL("DROP TABLE `app_settings`")
                    db.execSQL("ALTER TABLE `app_settings_new` RENAME TO `app_settings`")
                }
            },
            object : Migration(18, 19) {
                override fun migrate(db: SupportSQLiteDatabase) {
                    db.execSQL(
                        """
                        CREATE TABLE IF NOT EXISTS `app_settings_new` (
                            `package_name` TEXT NOT NULL,
                            `enabled` INTEGER NOT NULL,
                            `enabled_message_digest` INTEGER NOT NULL DEFAULT 0,
                            `enabled_hash_mac` INTEGER NOT NULL DEFAULT 0,
                            `enabled_encryption_cipher` INTEGER NOT NULL DEFAULT 0,
                            `hide_vpn` INTEGER NOT NULL DEFAULT 0,
                            `hide_wifi_proxy` INTEGER NOT NULL DEFAULT 0,
                            `disable_ssl` INTEGER NOT NULL DEFAULT 0,
                            `prevent_app_exit` INTEGER NOT NULL DEFAULT 0,
                            `prevent_app_crash` INTEGER NOT NULL DEFAULT 0,
                            `log_capture_d` INTEGER NOT NULL DEFAULT 0,
                            `log_capture_i` INTEGER NOT NULL DEFAULT 0,
                            `log_capture_w` INTEGER NOT NULL DEFAULT 0,
                            `log_capture_e` INTEGER NOT NULL DEFAULT 0,
                            `assets_capture` INTEGER NOT NULL DEFAULT 0,
                            `file_read_capture` INTEGER NOT NULL DEFAULT 0,
                            `file_write_capture` INTEGER NOT NULL DEFAULT 0,
                            `file_delete_capture` INTEGER NOT NULL DEFAULT 0,
                            `application_life_cycle` INTEGER NOT NULL DEFAULT 0,
                            `click_capture` INTEGER NOT NULL DEFAULT 0,
                            `package_manager_capture` INTEGER NOT NULL DEFAULT 0,
                            `sp_init_capture` INTEGER NOT NULL DEFAULT 0,
                            `sp_get_capture` INTEGER NOT NULL DEFAULT 0,
                            `sp_put_capture` INTEGER NOT NULL DEFAULT 0,
                            `sqlite_open_capture` INTEGER NOT NULL DEFAULT 0,
                            `sqlite_insert_capture` INTEGER NOT NULL DEFAULT 0,
                            `sqlite_delete_capture` INTEGER NOT NULL DEFAULT 0,
                            `sqlite_update_capture` INTEGER NOT NULL DEFAULT 0,
                            `sqlite_query_capture` INTEGER NOT NULL DEFAULT 0,
                            `sqlite_execute_sql_capture` INTEGER NOT NULL DEFAULT 0,
                            `ui_capture` INTEGER NOT NULL DEFAULT 0,
                            `web_view_load_capture` INTEGER NOT NULL DEFAULT 0,
                            `web_view_javascript_capture` INTEGER NOT NULL DEFAULT 0,
                            `allowed_screenshots` INTEGER NOT NULL DEFAULT 0,
                            `custom_hook_enabled` INTEGER NOT NULL DEFAULT 0,
                            PRIMARY KEY(`package_name`)
                        )
                        """.trimIndent()
                    )
                    db.execSQL(
                        """
                        INSERT INTO `app_settings_new` (
                            `package_name`,
                            `enabled`,
                            `enabled_message_digest`,
                            `enabled_hash_mac`,
                            `enabled_encryption_cipher`,
                            `hide_vpn`,
                            `hide_wifi_proxy`,
                            `disable_ssl`,
                            `prevent_app_exit`,
                            `prevent_app_crash`,
                            `log_capture_d`,
                            `log_capture_i`,
                            `log_capture_w`,
                            `log_capture_e`,
                            `assets_capture`,
                            `file_read_capture`,
                            `file_write_capture`,
                            `file_delete_capture`,
                            `application_life_cycle`,
                            `click_capture`,
                            `package_manager_capture`,
                            `sp_init_capture`,
                            `sp_get_capture`,
                            `sp_put_capture`,
                            `sqlite_open_capture`,
                            `sqlite_insert_capture`,
                            `sqlite_delete_capture`,
                            `sqlite_update_capture`,
                            `sqlite_query_capture`,
                            `sqlite_execute_sql_capture`,
                            `ui_capture`,
                            `web_view_load_capture`,
                            `web_view_javascript_capture`,
                            `allowed_screenshots`,
                            `custom_hook_enabled`
                        )
                        SELECT
                            `package_name`,
                            `enabled`,
                            `enabled_message_digest`,
                            `enabled_hash_mac`,
                            `enabled_encryption_cipher`,
                            `hide_vpn`,
                            `hide_wifi_proxy`,
                            `disable_ssl`,
                            `prevent_app_exit`,
                            `prevent_app_crash`,
                            `log_capture_d`,
                            `log_capture_i`,
                            `log_capture_w`,
                            `log_capture_e`,
                            `assets_capture`,
                            `file_read_capture`,
                            `file_write_capture`,
                            `file_delete_capture`,
                            `application_life_cycle`,
                            `click_capture`,
                            `package_manager_capture`,
                            `sp_init_capture`,
                            `sp_get_capture`,
                            `sp_put_capture`,
                            `sqlite_open_capture`,
                            `sqlite_insert_capture`,
                            `sqlite_delete_capture`,
                            `sqlite_update_capture`,
                            `sqlite_query_capture`,
                            `sqlite_execute_sql_capture`,
                            `ui_capture`,
                            `web_view_capture`,
                            `web_view_capture`,
                            `allowed_screenshots`,
                            `custom_hook_enabled`
                        FROM `app_settings`
                        """.trimIndent()
                    )
                    db.execSQL("DROP TABLE `app_settings`")
                    db.execSQL("ALTER TABLE `app_settings_new` RENAME TO `app_settings`")
                }
            },
            object : Migration(19, 20) {
                override fun migrate(db: SupportSQLiteDatabase) {
                    db.execSQL(
                        """
                        CREATE TABLE IF NOT EXISTS `app_settings_new` (
                            `package_name` TEXT NOT NULL,
                            `enabled` INTEGER NOT NULL,
                            `enabled_message_digest` INTEGER NOT NULL DEFAULT 0,
                            `enabled_hash_mac` INTEGER NOT NULL DEFAULT 0,
                            `enabled_encryption_cipher` INTEGER NOT NULL DEFAULT 0,
                            `hide_vpn` INTEGER NOT NULL DEFAULT 0,
                            `hide_wifi_proxy` INTEGER NOT NULL DEFAULT 0,
                            `disable_ssl` INTEGER NOT NULL DEFAULT 0,
                            `prevent_app_exit` INTEGER NOT NULL DEFAULT 0,
                            `prevent_app_crash` INTEGER NOT NULL DEFAULT 0,
                            `log_capture_d` INTEGER NOT NULL DEFAULT 0,
                            `log_capture_i` INTEGER NOT NULL DEFAULT 0,
                            `log_capture_w` INTEGER NOT NULL DEFAULT 0,
                            `log_capture_e` INTEGER NOT NULL DEFAULT 0,
                            `assets_capture` INTEGER NOT NULL DEFAULT 0,
                            `file_read_capture` INTEGER NOT NULL DEFAULT 0,
                            `file_write_capture` INTEGER NOT NULL DEFAULT 0,
                            `file_delete_capture` INTEGER NOT NULL DEFAULT 0,
                            `application_life_cycle` INTEGER NOT NULL DEFAULT 0,
                            `click_capture` INTEGER NOT NULL DEFAULT 0,
                            `package_manager_capture` INTEGER NOT NULL DEFAULT 0,
                            `sp_init_capture` INTEGER NOT NULL DEFAULT 0,
                            `sp_get_capture` INTEGER NOT NULL DEFAULT 0,
                            `sp_put_capture` INTEGER NOT NULL DEFAULT 0,
                            `sqlite_open_capture` INTEGER NOT NULL DEFAULT 0,
                            `sqlite_insert_capture` INTEGER NOT NULL DEFAULT 0,
                            `sqlite_delete_capture` INTEGER NOT NULL DEFAULT 0,
                            `sqlite_update_capture` INTEGER NOT NULL DEFAULT 0,
                            `sqlite_query_capture` INTEGER NOT NULL DEFAULT 0,
                            `sqlite_execute_sql_capture` INTEGER NOT NULL DEFAULT 0,
                            `text_view_capture` INTEGER NOT NULL DEFAULT 0,
                            `dialog_capture` INTEGER NOT NULL DEFAULT 0,
                            `dialog_interception_enabled` INTEGER NOT NULL DEFAULT 0,
                            `web_view_load_capture` INTEGER NOT NULL DEFAULT 0,
                            `web_view_javascript_capture` INTEGER NOT NULL DEFAULT 0,
                            `allowed_screenshots` INTEGER NOT NULL DEFAULT 0,
                            `custom_hook_enabled` INTEGER NOT NULL DEFAULT 0,
                            PRIMARY KEY(`package_name`)
                        )
                        """.trimIndent()
                    )
                    db.execSQL(
                        """
                        INSERT INTO `app_settings_new` (
                            `package_name`,
                            `enabled`,
                            `enabled_message_digest`,
                            `enabled_hash_mac`,
                            `enabled_encryption_cipher`,
                            `hide_vpn`,
                            `hide_wifi_proxy`,
                            `disable_ssl`,
                            `prevent_app_exit`,
                            `prevent_app_crash`,
                            `log_capture_d`,
                            `log_capture_i`,
                            `log_capture_w`,
                            `log_capture_e`,
                            `assets_capture`,
                            `file_read_capture`,
                            `file_write_capture`,
                            `file_delete_capture`,
                            `application_life_cycle`,
                            `click_capture`,
                            `package_manager_capture`,
                            `sp_init_capture`,
                            `sp_get_capture`,
                            `sp_put_capture`,
                            `sqlite_open_capture`,
                            `sqlite_insert_capture`,
                            `sqlite_delete_capture`,
                            `sqlite_update_capture`,
                            `sqlite_query_capture`,
                            `sqlite_execute_sql_capture`,
                            `text_view_capture`,
                            `dialog_capture`,
                            `dialog_interception_enabled`,
                            `web_view_load_capture`,
                            `web_view_javascript_capture`,
                            `allowed_screenshots`,
                            `custom_hook_enabled`
                        )
                        SELECT
                            `package_name`,
                            `enabled`,
                            `enabled_message_digest`,
                            `enabled_hash_mac`,
                            `enabled_encryption_cipher`,
                            `hide_vpn`,
                            `hide_wifi_proxy`,
                            `disable_ssl`,
                            `prevent_app_exit`,
                            `prevent_app_crash`,
                            `log_capture_d`,
                            `log_capture_i`,
                            `log_capture_w`,
                            `log_capture_e`,
                            `assets_capture`,
                            `file_read_capture`,
                            `file_write_capture`,
                            `file_delete_capture`,
                            `application_life_cycle`,
                            `click_capture`,
                            `package_manager_capture`,
                            `sp_init_capture`,
                            `sp_get_capture`,
                            `sp_put_capture`,
                            `sqlite_open_capture`,
                            `sqlite_insert_capture`,
                            `sqlite_delete_capture`,
                            `sqlite_update_capture`,
                            `sqlite_query_capture`,
                            `sqlite_execute_sql_capture`,
                            `ui_capture`,
                            `ui_capture`,
                            0,
                            `web_view_load_capture`,
                            `web_view_javascript_capture`,
                            `allowed_screenshots`,
                            `custom_hook_enabled`
                        FROM `app_settings`
                        """.trimIndent()
                    )
                    db.execSQL("DROP TABLE `app_settings`")
                    db.execSQL("ALTER TABLE `app_settings_new` RENAME TO `app_settings`")

                    db.execSQL(
                        """
                        CREATE TABLE IF NOT EXISTS `dialog_interception_rule` (
                            `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                            `package_name` TEXT NOT NULL,
                            `enabled` INTEGER NOT NULL DEFAULT 1,
                            `name` TEXT NOT NULL DEFAULT '""',
                            `keyword` TEXT NOT NULL DEFAULT '""',
                            `is_regex` INTEGER NOT NULL DEFAULT 0,
                            `notes` TEXT NOT NULL DEFAULT '""',
                            `created_at` INTEGER NOT NULL DEFAULT 0,
                            `updated_at` INTEGER NOT NULL DEFAULT 0
                        )
                        """.trimIndent()
                    )
                    db.execSQL("CREATE INDEX IF NOT EXISTS `index_dialog_interception_rule_package_name` ON `dialog_interception_rule` (`package_name`)")
                }
            }
        )

    @DeleteColumn(tableName = "records", columnName = "params_length")
    @DeleteColumn(tableName = "records", columnName = "result_length")
    public class AutoMigration5To6 : AutoMigrationSpec
}
