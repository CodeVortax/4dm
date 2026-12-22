package com.fourdm.app.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [DownloadEntity::class, DownloadPartEntity::class],
    version = 4,
    exportSchema = false,
)
@TypeConverters(Converters::class)
abstract class FourDmDatabase : RoomDatabase() {
    abstract fun downloadDao(): DownloadDao
    abstract fun downloadPartDao(): DownloadPartDao

    companion object {
        @Volatile
        private var instance: FourDmDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE downloads ADD COLUMN cookie TEXT")
                db.execSQL("ALTER TABLE downloads ADD COLUMN userAgent TEXT")
                db.execSQL("ALTER TABLE downloads ADD COLUMN referer TEXT")
                db.execSQL("ALTER TABLE downloads ADD COLUMN mimeType TEXT")
                db.execSQL(
                    "ALTER TABLE downloads ADD COLUMN conflictPolicy TEXT NOT NULL DEFAULT 'RENAME'",
                )
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `download_parts` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `downloadId` INTEGER NOT NULL,
                        `partIndex` INTEGER NOT NULL,
                        `startByte` INTEGER NOT NULL,
                        `endByte` INTEGER NOT NULL,
                        `downloadedBytes` INTEGER NOT NULL,
                        `completed` INTEGER NOT NULL,
                        FOREIGN KEY(`downloadId`) REFERENCES `downloads`(`id`)
                            ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent(),
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_download_parts_downloadId` " +
                        "ON `download_parts` (`downloadId`)",
                )
            }
        }

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE downloads ADD COLUMN wifiOnly INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE downloads ADD COLUMN retryEnabled INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE downloads ADD COLUMN useProxy INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE downloads ADD COLUMN maxParts INTEGER NOT NULL DEFAULT 0")
                db.execSQL(
                    "ALTER TABLE downloads ADD COLUMN speedLimitBytesPerSec INTEGER NOT NULL DEFAULT 0",
                )
            }
        }

        fun create(context: Context): FourDmDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    FourDmDatabase::class.java,
                    "fourdm.db",
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
                    .build()
                    .also { instance = it }
            }
    }
}
