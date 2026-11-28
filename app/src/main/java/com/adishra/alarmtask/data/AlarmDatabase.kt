package com.adishra.alarmtask.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(entities = [AlarmEntity::class], version = 2, exportSchema = true)
@TypeConverters(Converters::class)
abstract class AlarmDatabase : RoomDatabase() {
    abstract fun alarmDao(): AlarmDao

    companion object {
        /** v1 -> v2: reference media and contact-notification fields. Existing alarms are kept. */
        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                listOf("referencePaths", "contactName", "contactPhone", "contactEmail", "senderName").forEach {
                    db.execSQL("ALTER TABLE alarms ADD COLUMN $it TEXT")
                }
            }
        }

        @Volatile private var instance: AlarmDatabase? = null

        fun get(context: Context): AlarmDatabase = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(
                context.applicationContext, AlarmDatabase::class.java, "alarms.db"
            ).addMigrations(MIGRATION_1_2).build().also { instance = it }
        }
    }
}
