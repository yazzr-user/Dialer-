package com.example.sonicdialer.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.sonicdialer.data.model.BlockRuleType
import com.example.sonicdialer.data.model.CallerIdSource
import com.example.sonicdialer.data.model.SpamStatus

@Entity(tableName = "blocked_rules")
data class BlockedRuleEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val ruleType: BlockRuleType,
  val pattern: String,
  val label: String = "",
  val isEnabled: Boolean = true,
  val hitCount: Int = 0,
  val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "spam_reports")
data class SpamReportEntity(
  @PrimaryKey val normalizedNumber: String,
  val reportCount: Int = 1,
  val category: String = "SPAM",
  val status: SpamStatus = SpamStatus.REPORTED_SPAM,
  val source: String = "LOCAL",
  val notes: String = "",
  val lastReportedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "caller_id_cache")
data class CallerIdCacheEntity(
  @PrimaryKey val normalizedNumber: String,
  val displayName: String?,
  val businessCategory: String?,
  val source: CallerIdSource,
  val spamStatus: SpamStatus,
  val externalStatusNote: String? = null,
  val fetchedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "call_recordings")
data class CallRecordingEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val phoneNumber: String,
  val contactName: String?,
  val filePath: String,
  val fileName: String,
  val durationMs: Long,
  val fileSizeBytes: Long,
  val audioSourceInfo: String,
  val qualityLabel: String,
  val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "contact_preferences")
data class ContactPreferenceEntity(
  @PrimaryKey val contactLookupKey: String,
  val phoneNumber: String,
  val preferredSimSlot: Int = -1,
  val customRingtoneUri: String = "",
  val customRingtoneTitle: String = "",
  val speedDialDigit: Int? = null,
  val autoRecordAllowed: Boolean = false,
  val vipBypassProtection: Boolean = false
)

@Entity(tableName = "call_reminders")
data class CallReminderEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val phoneNumber: String,
  val contactName: String?,
  val note: String = "",
  val triggerAtMillis: Long,
  val isCompleted: Boolean = false,
  val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "call_notes_summaries")
data class CallNoteSummaryEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val callTimestampMillis: Long = System.currentTimeMillis(),
  val phoneNumber: String,
  val contactName: String?,
  val userNotes: String,
  val userTranscript: String = "",
  val hasUserConsent: Boolean = true,
  val aiSummaryText: String = "",
  val aiKeyPointsJson: String = "",
  val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "automation_rules")
data class AutomationRuleEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val name: String,
  val triggerType: String,
  val triggerParam: String = "",
  val actionType: String,
  val actionParam: String = "",
  val isEnabled: Boolean = true,
  val lastTriggeredAt: Long = 0L,
  val triggerCount: Int = 0,
  val createdAt: Long = System.currentTimeMillis()
)
