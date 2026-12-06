package com.example.sonicdialer.ui.screens

import android.app.Activity
import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.sonicdialer.data.model.AiLanguageOption
import com.example.sonicdialer.data.model.ContactItem
import com.example.sonicdialer.data.model.SonicSettings
import com.example.sonicdialer.ui.components.ContactAvatar
import com.example.ui.theme.LocalSonicColors

data class AssistantChatMessage(
  val id: Long,
  val isUser: Boolean,
  val text: String,
  val modeBadge: String = ""
)

data class PendingAssistantCallConfirmation(
  val number: String,
  val displayName: String?
)

private val QUICK_PROMPTS = listOf(
  "Show missed calls",
  "Open Theme Studio",
  "Remind me in 15 min",
  "Missed calls kaattu",
  "Speaker on pannu"
)

@Composable
fun SonicAssistantScreen(
  messages: List<AssistantChatMessage>,
  pendingCallConfirmation: PendingAssistantCallConfirmation?,
  ambiguousCandidates: List<ContactItem>,
  isBusy: Boolean,
  settings: SonicSettings,
  hasAiKeyConfigured: Boolean,
  onSubmitPrompt: (String) -> Unit,
  onConfirmCall: (PendingAssistantCallConfirmation) -> Unit,
  onCancelCall: () -> Unit,
  onSelectAmbiguousContact: (ContactItem) -> Unit,
  onChangeLanguage: (AiLanguageOption) -> Unit,
  onOpenAiSettings: () -> Unit,
  onBack: () -> Unit,
  modifier: Modifier = Modifier
) {
  BackHandler(onBack = onBack)

  val sonic = LocalSonicColors.current
  var inputText by remember { mutableStateOf("") }
  var voiceError by remember { mutableStateOf<String?>(null) }

  val voiceLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.StartActivityForResult()
  ) { result ->
    if (result.resultCode == Activity.RESULT_OK) {
      val spoken = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
      if (!spoken.isNullOrBlank()) {
        voiceError = null
        onSubmitPrompt(spoken)
      }
    }
  }

  Column(
    modifier = modifier
      .fillMaxSize()
      .padding(horizontal = 16.dp)
  ) {
    // Header
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(top = 6.dp, bottom = 6.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween
    ) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onBack, modifier = Modifier.testTag("assistant_back_btn")) {
          Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
        }
        Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = sonic.callGreen, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(8.dp))
        Column {
          Text("Sonic AI Assistant", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
          Text(
            text = if (settings.aiEnabled && hasAiKeyConfigured) {
              "Hybrid: Offline NLU + ${settings.aiProvider.label}"
            } else {
              "Offline Mode (English / Tamil / Tanglish)"
            },
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
        }
      }
      IconButton(onClick = onOpenAiSettings, modifier = Modifier.testTag("assistant_open_settings_btn")) {
        Icon(Icons.Default.Settings, contentDescription = "AI Settings")
      }
    }

    // Language chips
    LazyRow(
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      contentPadding = PaddingValues(bottom = 8.dp)
    ) {
      items(AiLanguageOption.entries) { lang ->
        FilterChip(
          selected = settings.aiPreferredLanguage == lang,
          onClick = { onChangeLanguage(lang) },
          label = { Text(lang.label, maxLines = 1) }
        )
      }
    }

    // Quick suggestion pills
    LazyRow(
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      contentPadding = PaddingValues(bottom = 8.dp)
    ) {
      items(QUICK_PROMPTS) { prompt ->
        Surface(
          shape = RoundedCornerShape(50),
          color = MaterialTheme.colorScheme.surfaceVariant,
          modifier = Modifier.clickable { onSubmitPrompt(prompt) }
        ) {
          Text(
            text = prompt,
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
          )
        }
      }
    }

    // Ambiguous contact disambiguation chooser
    if (ambiguousCandidates.isNotEmpty()) {
      Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier
          .fillMaxWidth()
          .padding(bottom = 8.dp)
          .border(1.dp, sonic.warningAmber.copy(alpha = 0.6f), RoundedCornerShape(16.dp))
          .testTag("assistant_ambiguity_card")
      ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text(
            "Multiple matching contacts found — choose one:",
            style = MaterialTheme.typography.labelLarge,
            color = sonic.warningAmber
          )
          ambiguousCandidates.forEach { c ->
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .clickable { onSelectAmbiguousContact(c) }
                .padding(vertical = 4.dp),
              verticalAlignment = Alignment.CenterVertically
            ) {
              ContactAvatar(name = c.displayName, photoUri = c.photoUri, size = 34.dp)
              Spacer(Modifier.width(10.dp))
              Column(modifier = Modifier.weight(1f)) {
                Text(c.displayName, style = MaterialTheme.typography.titleSmall)
                Text(c.primaryNumber, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
              }
              Text("Select", color = sonic.callGreen, style = MaterialTheme.typography.labelLarge)
            }
          }
        }
      }
    }

    // Mandatory call confirmation card (never auto-dials silently)
    pendingCallConfirmation?.let { pending ->
      Surface(
        shape = RoundedCornerShape(18.dp),
        color = sonic.callGreen.copy(alpha = 0.14f),
        modifier = Modifier
          .fillMaxWidth()
          .padding(bottom = 8.dp)
          .border(1.5.dp, sonic.callGreen, RoundedCornerShape(18.dp))
          .testTag("assistant_call_confirm_card")
      ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text("Confirm Call Placement", style = MaterialTheme.typography.labelLarge, color = sonic.callGreen)
          Text(
            text = pending.displayName?.let { "$it (${pending.number})" } ?: pending.number,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold
          )
          Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(
              onClick = { onConfirmCall(pending) },
              colors = ButtonDefaults.buttonColors(containerColor = sonic.callGreen),
              modifier = Modifier
                .weight(1f)
                .testTag("assistant_confirm_call_btn")
            ) {
              Icon(Icons.Default.Call, contentDescription = null, tint = Color.Black, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(6.dp))
              Text("Call Now", color = Color.Black)
            }
            OutlinedButton(
              onClick = onCancelCall,
              modifier = Modifier.testTag("assistant_cancel_call_btn")
            ) {
              Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(Modifier.width(4.dp))
              Text("Cancel")
            }
          }
        }
      }
    }

    voiceError?.let { err ->
      Text(err, color = sonic.warningAmber, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(bottom = 6.dp))
    }

    // Chat messages
    LazyColumn(
      modifier = Modifier
        .weight(1f)
        .fillMaxWidth(),
      verticalArrangement = Arrangement.spacedBy(8.dp),
      contentPadding = PaddingValues(vertical = 8.dp)
    ) {
      items(messages, key = { it.id }) { msg ->
        Box(
          modifier = Modifier.fillMaxWidth(),
          contentAlignment = if (msg.isUser) Alignment.CenterEnd else Alignment.CenterStart
        ) {
          Surface(
            shape = RoundedCornerShape(16.dp),
            color = if (msg.isUser) {
              sonic.callGreen.copy(alpha = 0.18f)
            } else {
              MaterialTheme.colorScheme.surface
            },
            modifier = Modifier
              .fillMaxWidth(0.88f)
              .border(
                1.dp,
                if (msg.isUser) sonic.callGreen.copy(alpha = 0.45f) else sonic.dividerSubtle,
                RoundedCornerShape(16.dp)
              )
          ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
              if (!msg.isUser && msg.modeBadge.isNotBlank()) {
                Text(
                  text = msg.modeBadge,
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.primary
                )
              }
              Text(msg.text, style = MaterialTheme.typography.bodyMedium)
            }
          }
        }
      }
    }

    // Input bar + Voice recognizer
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(vertical = 8.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
      IconButton(
        onClick = {
          val speechLang = when (settings.aiPreferredLanguage) {
            AiLanguageOption.TAMIL -> "ta-IN"
            AiLanguageOption.ENGLISH -> "en-US"
            else -> "en-IN"
          }
          val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, speechLang)
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak in English, Tamil, or Tanglish")
          }
          runCatching { voiceLauncher.launch(intent) }.onFailure {
            voiceError = "Speech recognition service unavailable on this device. Use text commands below."
          }
        },
        modifier = Modifier
          .size(48.dp)
          .testTag("assistant_voice_btn")
      ) {
        Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.fillMaxSize()) {
          Box(contentAlignment = Alignment.Center) {
            Icon(Icons.Default.Mic, contentDescription = "Voice command", tint = sonic.callGreen)
          }
        }
      }

      OutlinedTextField(
        value = inputText,
        onValueChange = { inputText = it },
        placeholder = { Text("Ask Sonic AI (EN / தமிழ் / Tanglish)...") },
        singleLine = true,
        shape = RoundedCornerShape(24.dp),
        modifier = Modifier
          .weight(1f)
          .testTag("assistant_text_input")
      )

      IconButton(
        onClick = {
          val text = inputText.trim()
          if (text.isNotEmpty() && !isBusy) {
            inputText = ""
            onSubmitPrompt(text)
          }
        },
        enabled = inputText.isNotBlank() && !isBusy,
        modifier = Modifier
          .size(48.dp)
          .testTag("assistant_send_btn")
      ) {
        Surface(
          shape = CircleShape,
          color = if (inputText.isNotBlank()) sonic.callGreen else MaterialTheme.colorScheme.surfaceVariant,
          modifier = Modifier.fillMaxSize()
        ) {
          Box(contentAlignment = Alignment.Center) {
            Icon(
              Icons.AutoMirrored.Filled.Send,
              contentDescription = "Send",
              tint = if (inputText.isNotBlank()) Color.Black else MaterialTheme.colorScheme.onSurfaceVariant
            )
          }
        }
      }
    }
  }
}
