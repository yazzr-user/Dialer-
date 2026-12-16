package com.example.sonicdialer.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
  entities = [
    BlockedRuleEntity::class,
    SpamReportEntity::class,
    CallerIdCacheEntity::class,
    CallRecordingEntity::class,
    ContactPreferenceEntity::class,
    CallReminderEntity::class,
    CallNoteSummaryEntity::class,
    AutomationRuleEntity::class
  ],
  version = 3,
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
  abstract fun callNoteSummaryDao(): CallNoteSummaryDao
  abstract fun automationRuleDao(): AutomationRuleDao

  companion object {
    @Volatile
    private var INSTANCE: SonicDatabase? = null

    val MIGRATION_1_2: Migration = object : Migration(1, 2) {
      override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
          """
          CREATE TABLE IF NOT EXISTS `call_notes_summaries` (
            `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
            `callTimestampMillis` INTEGER NOT NULL,
            `phoneNumber` TEXT NOT NULL,
            `contactName` TEXT,
            `userNotes` TEXT NOT NULL,
            `userTranscript` TEXT NOT NULL,
            `hasUserConsent` INTEGER NOT NULL,
            `aiSummaryText` TEXT NOT NULL,
            `aiKeyPointsJson` TEXT NOT NULL,
            `createdAt` INTEGER NOT NULL
          )
          """.trimIndent()
        )
        db.execSQL(
          """
          CREATE TABLE IF NOT EXISTS `automation_rules` (
            `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
            `name` TEXT NOT NULL,
            `triggerType` TEXT NOT NULL,
            `triggerParam` TEXT NOT NULL,
            `actionType` TEXT NOT NULL,
            `actionParam` TEXT NOT NULL,
            `isEnabled` INTEGER NOT NULL,
            `lastTriggeredAt` INTEGER NOT NULL,
            `triggerCount` INTEGER NOT NULL,
            `createdAt` INTEGER NOT NULL
          )
          """.trimIndent()
        )
      }
    }

    val MIGRATION_2_3: Migration = object : Migration(2, 3) {
      override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `contact_preferences` ADD COLUMN `customPhotoPath` TEXT NOT NULL DEFAULT ''")
        db.execSQL("ALTER TABLE `contact_preferences` ADD COLUMN `customPhotoShape` TEXT NOT NULL DEFAULT 'CIRCLE'")
        db.execSQL("ALTER TABLE `contact_preferences` ADD COLUMN `customPhotoZoom` REAL NOT NULL DEFAULT 1.0")
        db.execSQL("ALTER TABLE `contact_preferences` ADD COLUMN `customPhotoOffsetX` REAL NOT NULL DEFAULT 0.0")
        db.execSQL("ALTER TABLE `contact_preferences` ADD COLUMN `customPhotoOffsetY` REAL NOT NULL DEFAULT 0.0")
        db.execSQL("ALTER TABLE `contact_preferences` ADD COLUMN `customPhotoCornerRadiusDp` INTEGER NOT NULL DEFAULT 14")
      }
    }

    fun getInstance(context: Context): SonicDatabase {
      return INSTANCE ?: synchronized(this) {
        INSTANCE ?: Room.databaseBuilder(
          context.applicationContext,
          SonicDatabase::class.java,
          "sonic_dialer.db"
        )
          .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
          .build()
          .also { INSTANCE = it }
      }
    }
  }
}
