package com.example

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.telecom.Call
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.sonicdialer.data.local.BlockedRuleEntity
import com.example.sonicdialer.data.local.SonicDatabase
import com.example.sonicdialer.data.model.AnswerGestureMode
import com.example.sonicdialer.data.model.BlockRuleType
import com.example.sonicdialer.data.model.CallerIdSource
import com.example.sonicdialer.data.model.CallerIdentity
import com.example.sonicdialer.data.model.DeclineGestureMode
import com.example.sonicdialer.data.model.IncomingCallLayout
import com.example.sonicdialer.data.model.SonicSettings
import com.example.sonicdialer.data.model.SpamStatus
import com.example.sonicdialer.data.repository.CallerIdRepository
import com.example.sonicdialer.data.repository.ContactsRepository
import com.example.sonicdialer.data.repository.SpamBlockRepository
import com.example.sonicdialer.sonicdialer.ui.call.InCallScreen
import com.example.sonicdialer.telecom.CallEntryUi
import com.example.sonicdialer.telecom.CallSessionState
import com.example.sonicdialer.telecom.RecordingState
import com.example.sonicdialer.ui.screens.DialerScreen
import com.example.ui.theme.SonicDialerTheme
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @get:Rule
  val composeTestRule = createComposeRule()

  @Test
  fun appName_matchesSonicDialer() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    assertEquals("Sonic Dialer", context.getString(R.string.app_name))
  }

  @Test
  fun mainActivity_handlesActionDialTelUri() {
    val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:+919876543210"))
    val controller = Robolectric.buildActivity(MainActivity::class.java, intent).setup()
    composeTestRule.waitForIdle()
    assertTrue(!controller.get().isFinishing)
  }

  @Test
  fun callerIdRepository_neverFabricatesExternalResultsWhenUnavailable() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val db = Room.inMemoryDatabaseBuilder(context, SonicDatabase::class.java)
      .allowMainThreadQueries()
      .build()
    try {
      val contactsRepo = ContactsRepository(context)
      val spamRepo = SpamBlockRepository(context, db.blockedRuleDao(), db.spamReportDao())
      val callerIdRepo = CallerIdRepository(
        context,
        contactsRepo,
        db.spamReportDao(),
        db.callerIdCacheDao(),
        spamRepo
      )

      db.blockedRuleDao().insert(
        BlockedRuleEntity(ruleType = BlockRuleType.SERIES_PREFIX, pattern = "140")
      )

      val unknownResult = callerIdRepo.resolveCaller(
        "+919988776655",
        null,
        SonicSettings(externalLookupEnabled = true, externalLookupUrlTemplate = "")
      )
      assertNull(unknownResult.displayName)
      assertEquals(CallerIdSource.UNKNOWN, unknownResult.source)
      assertTrue(unknownResult.externalStatusNote?.contains("unavailable", ignoreCase = true) == true)

      val blockedResult = callerIdRepo.resolveCaller("140999888", null, SonicSettings())
      assertEquals(SpamStatus.BLOCKED, blockedResult.spamStatus)
    } finally {
      db.close()
    }
  }

  @Test
  fun dialerScreen_keypadInputWorks() {
    var digits = ""
    composeTestRule.setContent {
      SonicDialerTheme {
        DialerScreen(
          dialedDigits = digits,
          contacts = emptyList(),
          t9Matches = emptyList(),
          contactPreferences = emptyList(),
          sims = emptyList(),
          selectedSimSlot = null,
          settings = SonicSettings(),
          onAppendDigit = { digits += it },
          onDeleteDigit = { digits = digits.dropLast(1) },
          onClearDigits = { digits = "" },
          onSelectNumber = { digits = it },
          onCycleSim = {},
          onPlaceCall = { _, _, _, _ -> },
          onSpeedDial = { false },
          onSaveContact = { _, _ -> }
        )
      }
    }
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("dial_key_9").performClick()
    composeTestRule.onNodeWithTag("dial_key_1").performClick()
    assertEquals("91", digits)
  }

  @Test
  fun incomingCallCompactCard_rendersInGameModeWithProtectedControls() {
    var answered = false
    val incomingEntry = CallEntryUi(
      callId = "call_1",
      number = "+919876543210",
      state = Call.STATE_RINGING,
      simLabel = "SIM 1",
      identity = CallerIdentity(
        normalizedNumber = "+919876543210",
        displayName = "Rohan Sharma",
        businessCategory = null,
        source = CallerIdSource.CONTACTS,
        spamStatus = SpamStatus.CLEAN
      ),
      connectTimeMillis = 0L,
      canHold = true,
      canSwap = false,
      canMerge = false,
      isConference = false
    )

    composeTestRule.setContent {
      SonicDialerTheme {
        InCallScreen(
          session = CallSessionState(
            calls = listOf(incomingEntry),
            primaryCall = incomingEntry
          ),
          recordingState = RecordingState(),
          settings = SonicSettings(
            incomingCallLayout = IncomingCallLayout.COMPACT_FLOATING,
            answerGestureMode = AnswerGestureMode.DOUBLE_CONFIRM,
            declineGestureMode = DeclineGestureMode.TAP_CONFIRM
          ),
          onAnswer = { answered = true },
          onDecline = {},
          onSilence = {},
          onEndCall = {},
          onToggleMute = {},
          onToggleSpeaker = {},
          onSelectBluetooth = {},
          onToggleHold = {},
          onSwapCalls = {},
          onMergeCalls = {},
          onAddCall = {},
          onToggleRecord = {},
          onPlayDtmf = {},
          onStopDtmf = {},
          onReturnToGame = {}
        )
      }
    }

    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("compact_game_call_card").assertIsDisplayed()
    composeTestRule.onNodeWithText("Rohan Sharma").assertIsDisplayed()
    // Single tap only arms confirmation (accidental touch protection!)
    composeTestRule.onNodeWithTag("confirm_answer_button").performClick()
    composeTestRule.waitForIdle()
    assertEquals(false, answered)
    // Second deliberate tap triggers answer
    composeTestRule.onNodeWithTag("confirm_answer_button").performClick()
    composeTestRule.waitForIdle()
    assertEquals(true, answered)
  }
}
