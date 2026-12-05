package com.example.sonicdialer.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

@Database(
  entities = [
    BlockedRuleEntity::class,
    SpamReportEntity::class,
    CallerIdCacheEntity::class,
    CallRecordingEntity::class,
    ContactPreferenceEntity::class,
    CallReminderEntity::class
  ],
  version = 1,
  exportSchema = false
)
@TypeConverters(SonicTypeConverters::class)
abstract class SonicDatabase : RoomDatabase() {
  abstract fun blockedRuleDao(): BlockedRuleDao
  abstract fun spamReportDao(): SpamReportDao
  abstract fun callerIdCacheDao(): CallerIdCacheDao
  abstract fun callRecordingDao(): CallRecordingDao
  abstract fun contactPreferenceDao(): ContactPreferenceDao
  abstract fun callReminderDao(): CallReminderDao

  companion object {
    @Volatile
    private var INSTANCE: SonicDatabase? = null

    fun getInstance(context: Context): SonicDatabase {
      return INSTANCE ?: synchronized(this) {
        INSTANCE ?: Room.databaseBuilder(
          context.applicationContext,
          SonicDatabase::class.java,
          "sonic_dialer.db"
        )
          .fallbackToDestructiveMigration(dropAllTables = true)
          .build()
          .also { INSTANCE = it }
      }
    }
  }
}
