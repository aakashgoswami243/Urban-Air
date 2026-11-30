package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        FamilyProfileEntity::class,
        DailyActionEntity::class,
        CommuteLogEntity::class,
        AlertPreferenceEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun familyProfileDao(): FamilyProfileDao
    abstract fun dailyActionDao(): DailyActionDao
    abstract fun commuteLogDao(): CommuteLogDao
    abstract fun alertPreferenceDao(): AlertPreferenceDao

    companion object {
        @Volatile
        private var instance: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "urban_air_assistant.db"
                ).build().also { instance = it }
            }
        }
    }
}
