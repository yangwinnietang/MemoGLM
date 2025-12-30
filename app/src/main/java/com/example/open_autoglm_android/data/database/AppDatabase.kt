package com.example.open_autoglm_android.data.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * Room 数据库配置
 */
@Database(
    entities = [Conversation::class, SavedChatMessage::class, ModelConfig::class, MemoryAppEntity::class],
    version = 4,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun conversationDao(): ConversationDao
    abstract fun modelConfigDao(): ModelConfigDao
    abstract fun memoryAppDao(): MemoryAppDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `model_configs` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `name` TEXT NOT NULL,
                        `apiKey` TEXT NOT NULL,
                        `baseUrl` TEXT NOT NULL,
                        `modelName` TEXT NOT NULL,
                        `isSelected` INTEGER NOT NULL DEFAULT 0
                    )
                    """.trimIndent()
                )
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `memory_apps` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `appName` TEXT NOT NULL,
                        `pageIndex` INTEGER NOT NULL,
                        `source` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                database.execSQL(
                    "CREATE UNIQUE INDEX IF NOT EXISTS `index_memory_apps_appName` ON `memory_apps` (`appName`)"
                )
            }
        }
        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("ALTER TABLE `memory_apps` ADD COLUMN `alias` TEXT")
                database.execSQL("ALTER TABLE `memory_apps` ADD COLUMN `folder` TEXT")
                database.execSQL("ALTER TABLE `memory_apps` ADD COLUMN `row` INTEGER")
                database.execSQL("ALTER TABLE `memory_apps` ADD COLUMN `column` INTEGER")
                database.execSQL("ALTER TABLE `memory_apps` ADD COLUMN `tags` TEXT")
                database.execSQL("ALTER TABLE `memory_apps` ADD COLUMN `note` TEXT")
            }
        }

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "app_database"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
                    .fallbackToDestructiveMigration(false)
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
