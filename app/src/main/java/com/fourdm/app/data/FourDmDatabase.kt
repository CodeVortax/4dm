package com.fourdm.app.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(entities = [DownloadEntity::class], version = 2, exportSchema = false)
@TypeConverters(Converters::class)
abstract class FourDmDatabase : RoomDatabase() {
    abstract fun downloadDao(): DownloadDao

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

        fun create(context: Context): FourDmDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    FourDmDatabase::class.java,
                    "fourdm.db",
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                    .also { instance = it }
            }
    }
}
