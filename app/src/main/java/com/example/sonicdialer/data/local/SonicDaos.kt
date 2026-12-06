package com.example.sonicdialer.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.TypeConverter
import com.example.sonicdialer.data.model.BlockRuleType
import com.example.sonicdialer.data.model.CallerIdSource
import com.example.sonicdialer.data.model.SpamStatus
import kotlinx.coroutines.flow.Flow

class SonicTypeConverters {
  @TypeConverter fun fromRuleType(value: BlockRuleType): String = value.name
  @TypeConverter fun toRuleType(value: String): BlockRuleType =
    runCatching { BlockRuleType.valueOf(value) }.getOrDefault(BlockRuleType.EXACT_NUMBER)

  @TypeConverter fun fromSpamStatus(value: SpamStatus): String = value.name
  @TypeConverter fun toSpamStatus(value: String): SpamStatus =
    runCatching { SpamStatus.valueOf(value) }.getOrDefault(SpamStatus.UNKNOWN)

  @TypeConverter fun fromCallerSource(value: CallerIdSource): String = value.name
  @TypeConverter fun toCallerSource(value: String): CallerIdSource =
    runCatching { CallerIdSource.valueOf(value) }.getOrDefault(CallerIdSource.UNKNOWN)
}

@Dao
interface BlockedRuleDao {
  @Query("SELECT * FROM blocked_rules ORDER BY createdAt DESC")
  fun observeAll(): Flow<List<BlockedRuleEntity>>

  @Query("SELECT * FROM blocked_rules WHERE isEnabled = 1")
  suspend fun getEnabledRules(): List<BlockedRuleEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insert(rule: BlockedRuleEntity): Long

  @Query("UPDATE blocked_rules SET isEnabled = :enabled WHERE id = :id")
  suspend fun setEnabled(id: Long, enabled: Boolean)

  @Query("UPDATE blocked_rules SET hitCount = hitCount + 1 WHERE id = :id")
  suspend fun incrementHit(id: Long)

  @Query("DELETE FROM blocked_rules WHERE id = :id")
  suspend fun deleteById(id: Long)
}

@Dao
interface SpamReportDao {
  @Query("SELECT * FROM spam_reports ORDER BY lastReportedAt DESC")
  fun observeAll(): Flow<List<SpamReportEntity>>

  @Query("SELECT * FROM spam_reports WHERE normalizedNumber = :normalized LIMIT 1")
  suspend fun findByNumber(normalized: String): SpamReportEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsert(report: SpamReportEntity)

  @Query("DELETE FROM spam_reports WHERE normalizedNumber = :normalized")
  suspend fun deleteByNumber(normalized: String)
}

@Dao
interface CallerIdCacheDao {
  @Query("SELECT * FROM caller_id_cache WHERE normalizedNumber = :normalized LIMIT 1")
  suspend fun findByNumber(normalized: String): CallerIdCacheEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsert(entry: CallerIdCacheEntity)

  @Query("DELETE FROM caller_id_cache WHERE fetchedAt < :olderThanMillis")
  suspend fun pruneOlderThan(olderThanMillis: Long)
}

@Dao
interface CallRecordingDao {
  @Query("SELECT * FROM call_recordings ORDER BY createdAt DESC")
  fun observeAll(): Flow<List<CallRecordingEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insert(recording: CallRecordingEntity): Long

  @Query("UPDATE call_recordings SET fileName = :newName, filePath = :newPath WHERE id = :id")
  suspend fun rename(id: Long, newName: String, newPath: String)

  @Query("DELETE FROM call_recordings WHERE id = :id")
  suspend fun deleteById(id: Long)
}

@Dao
interface ContactPreferenceDao {
  @Query("SELECT * FROM contact_preferences")
  fun observeAll(): Flow<List<ContactPreferenceEntity>>

  @Query("SELECT * FROM contact_preferences WHERE speedDialDigit IS NOT NULL ORDER BY speedDialDigit ASC")
  fun observeSpeedDials(): Flow<List<ContactPreferenceEntity>>

  @Query("SELECT * FROM contact_preferences WHERE contactLookupKey = :lookupKey LIMIT 1")
  suspend fun findByLookupKey(lookupKey: String): ContactPreferenceEntity?

  @Query("SELECT * FROM contact_preferences WHERE phoneNumber = :phoneNumber LIMIT 1")
  suspend fun findByNumber(phoneNumber: String): ContactPreferenceEntity?

  @Query("SELECT * FROM contact_preferences WHERE speedDialDigit = :digit LIMIT 1")
  suspend fun findBySpeedDial(digit: Int): ContactPreferenceEntity?

  @Query("UPDATE contact_preferences SET speedDialDigit = NULL WHERE speedDialDigit = :digit")
  suspend fun clearSpeedDialSlot(digit: Int)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsert(pref: ContactPreferenceEntity)
}

@Dao
interface CallReminderDao {
  @Query("SELECT * FROM call_reminders ORDER BY isCompleted ASC, triggerAtMillis ASC")
  fun observeAll(): Flow<List<CallReminderEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insert(reminder: CallReminderEntity): Long

  @Query(
    "UPDATE call_reminders SET phoneNumber = :phoneNumber, contactName = :contactName, note = :note, triggerAtMillis = :triggerAtMillis WHERE id = :id"
  )
  suspend fun updateReminder(
    id: Long,
    phoneNumber: String,
    contactName: String?,
    note: String,
    triggerAtMillis: Long
  )

  @Query("UPDATE call_reminders SET isCompleted = :completed WHERE id = :id")
  suspend fun setCompleted(id: Long, completed: Boolean)

  @Query("DELETE FROM call_reminders WHERE id = :id")
  suspend fun deleteById(id: Long)
}

@Dao
interface CallNoteSummaryDao {
  @Query("SELECT * FROM call_notes_summaries ORDER BY createdAt DESC")
  fun observeAll(): Flow<List<CallNoteSummaryEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsert(entry: CallNoteSummaryEntity): Long

  @Query("DELETE FROM call_notes_summaries WHERE id = :id")
  suspend fun deleteById(id: Long)
}

@Dao
interface AutomationRuleDao {
  @Query("SELECT * FROM automation_rules ORDER BY createdAt DESC")
  fun observeAll(): Flow<List<AutomationRuleEntity>>

  @Query("SELECT * FROM automation_rules WHERE isEnabled = 1")
  suspend fun getEnabledRules(): List<AutomationRuleEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsert(rule: AutomationRuleEntity): Long

  @Query("UPDATE automation_rules SET isEnabled = :enabled WHERE id = :id")
  suspend fun setEnabled(id: Long, enabled: Boolean)

  @Query("UPDATE automation_rules SET lastTriggeredAt = :triggeredAt, triggerCount = triggerCount + 1 WHERE id = :id")
  suspend fun markTriggered(id: Long, triggeredAt: Long)

  @Query("DELETE FROM automation_rules WHERE id = :id")
  suspend fun deleteById(id: Long)
}
