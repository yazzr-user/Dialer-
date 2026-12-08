package com.example.sonicdialer.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.NetworkCheck
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.sonicdialer.ai.AiCallResult
import com.example.sonicdialer.ai.VisionCapabilityResolver
import com.example.sonicdialer.data.model.AiLanguageOption
import com.example.sonicdialer.data.model.AiProviderOption
import com.example.sonicdialer.data.model.SonicSettings
import com.example.ui.theme.LocalSonicColors

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AiSettingsScreen(
  settings: SonicSettings,
  maskedKeyPreview: String,
  hasKeyConfigured: Boolean,
  isTestingConnection: Boolean,
  connectionTestResult: AiCallResult?,
  onUpdateSettings: ((SonicSettings) -> SonicSettings) -> Unit,
  onSaveApiKey: (AiProviderOption, String) -> Unit,
  onClearApiKey: (AiProviderOption) -> Unit,
  onTestConnection: () -> Unit,
  onBack: () -> Unit,
  modifier: Modifier = Modifier
) {
  BackHandler(onBack = onBack)

  val sonic = LocalSonicColors.current
  var apiKeyInput by remember(settings.aiProvider) { mutableStateOf("") }
  var showKeyPlain by remember { mutableStateOf(false) }
  var baseUrlDraft by remember(settings.aiProvider, settings.aiBaseUrl) { mutableStateOf(settings.aiBaseUrl) }
  var modelDraft by remember(settings.aiProvider, settings.aiModel) { mutableStateOf(settings.aiModel) }

  LazyColumn(
    modifier = modifier
      .fillMaxSize()
      .padding(horizontal = 16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
    contentPadding = PaddingValues(top = 6.dp, bottom = 28.dp)
  ) {
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
      ) {
        IconButton(onClick = onBack, modifier = Modifier.testTag("ai_settings_back_btn")) {
          Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
        }
        Column {
          Text("AI Settings & Keystore", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
          Text(
            "Bring-your-own-key HTTPS adapter • Encrypted via Android Keystore",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
        }
      }
    }

    item {
      AiSectionCard("Hybrid AI Controls") {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
            Text("Enable Online AI Features", style = MaterialTheme.typography.bodyLarge)
            Text(
              "Uses configured HTTPS endpoint only when enabled and within daily quota",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
          }
          Switch(
            checked = settings.aiEnabled,
            onCheckedChange = { onUpdateSettings { s -> s.copy(aiEnabled = it) } },
            modifier = Modifier.testTag("ai_enabled_switch")
          )
        }
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
            Text("Offline NLU Command Fallback", style = MaterialTheme.typography.bodyLarge)
            Text(
              "Handles EN / Tamil / Tanglish dialer actions completely offline",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
          }
          Switch(
            checked = settings.aiOfflineFallbackEnabled,
            onCheckedChange = { onUpdateSettings { s -> s.copy(aiOfflineFallbackEnabled = it) } }
          )
        }
        Text("Preferred Language", style = MaterialTheme.typography.labelLarge)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          AiLanguageOption.entries.forEach { lang ->
            FilterChip(
              selected = settings.aiPreferredLanguage == lang,
              onClick = { onUpdateSettings { s -> s.copy(aiPreferredLanguage = lang) } },
              label = { Text(lang.label) }
            )
          }
        }
      }
    }

    item {
      AiSectionCard("Provider & Endpoint Isolation") {
        Text(
          "Keys are isolated per provider and never sent to any other host.",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          AiProviderOption.entries.forEach { provider ->
            FilterChip(
              selected = settings.aiProvider == provider,
              onClick = {
                onUpdateSettings { s ->
                  s.copy(
                    aiProvider = provider,
                    aiBaseUrl = provider.defaultBaseUrl,
                    aiModel = provider.defaultModel
                  )
                }
              },
              label = { Text(provider.label) },
              modifier = Modifier.testTag("ai_provider_${provider.name.lowercase()}")
            )
          }
        }

        OutlinedTextField(
          value = baseUrlDraft,
          onValueChange = {
            baseUrlDraft = it
            onUpdateSettings { s -> s.copy(aiBaseUrl = it.trim()) }
          },
          label = { Text("HTTPS Base URL") },
          placeholder = { Text("https://...") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
          value = modelDraft,
          onValueChange = {
            modelDraft = it
            onUpdateSettings { s -> s.copy(aiModel = it.trim()) }
          },
          label = { Text("Model Identifier") },
          supportingText = { Text("Default: ${settings.aiProvider.defaultModel}") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth()
        )
        val visionCheck = remember(settings.aiProvider, modelDraft) {
          VisionCapabilityResolver.check(settings.aiProvider, modelDraft)
        }
        Surface(
          shape = RoundedCornerShape(12.dp),
          color = if (visionCheck.supported) sonic.callGreen.copy(alpha = 0.12f) else sonic.warningAmber.copy(alpha = 0.14f),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("ai_vision_status_chip")
        ) {
          Text(
            text = if (visionCheck.supported) {
              "Photo Vision Ready: ${visionCheck.reason}"
            } else {
              "Text-Only / Non-Vision Model: ${visionCheck.reason}"
            },
            style = MaterialTheme.typography.labelSmall,
            color = if (visionCheck.supported) sonic.callGreen else sonic.warningAmber,
            modifier = Modifier.padding(10.dp)
          )
        }
      }
    }

    item {
      AiSectionCard("Encrypted API Key (Android Keystore AES-GCM)") {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          Icon(
            Icons.Default.Security,
            contentDescription = null,
            tint = if (hasKeyConfigured) sonic.callGreen else sonic.warningAmber,
            modifier = Modifier.size(18.dp)
          )
          Text(
            text = if (hasKeyConfigured) {
              "${settings.aiProvider.label} Key Stored ($maskedKeyPreview)"
            } else {
              "No key stored for ${settings.aiProvider.label}"
            },
            style = MaterialTheme.typography.labelLarge
          )
        }

        OutlinedTextField(
          value = apiKeyInput,
          onValueChange = { apiKeyInput = it },
          label = { Text("Enter ${settings.aiProvider.label} API Key") },
          singleLine = true,
          visualTransformation = if (showKeyPlain) VisualTransformation.None else PasswordVisualTransformation(),
          trailingIcon = {
            IconButton(onClick = { showKeyPlain = !showKeyPlain }) {
              Icon(
                imageVector = if (showKeyPlain) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                contentDescription = "Toggle key visibility"
              )
            }
          },
          modifier = Modifier
            .fillMaxWidth()
            .testTag("ai_api_key_input")
        )

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
          Button(
            onClick = {
              if (apiKeyInput.isNotBlank()) {
                onSaveApiKey(settings.aiProvider, apiKeyInput)
                apiKeyInput = ""
              }
            },
            enabled = apiKeyInput.isNotBlank(),
            colors = ButtonDefaults.buttonColors(containerColor = sonic.callGreen),
            modifier = Modifier
              .weight(1f)
              .testTag("save_ai_key_btn")
          ) {
            Icon(Icons.Default.Key, contentDescription = null, tint = Color.Black, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text("Encrypt & Save", color = Color.Black)
          }
          if (hasKeyConfigured) {
            OutlinedButton(
              onClick = { onClearApiKey(settings.aiProvider) },
              modifier = Modifier.testTag("clear_ai_key_btn")
            ) {
              Text("Clear Key", color = sonic.declineRed)
            }
          }
        }

        Button(
          onClick = onTestConnection,
          enabled = !isTestingConnection && hasKeyConfigured,
          colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("test_ai_connection_btn")
        ) {
          Icon(Icons.Default.NetworkCheck, contentDescription = null)
          Spacer(Modifier.width(8.dp))
          Text(if (isTestingConnection) "Testing HTTPS Connection..." else "Test Provider Connection")
        }

        connectionTestResult?.let { result ->
          Surface(
            shape = RoundedCornerShape(12.dp),
            color = if (result.success) sonic.callGreen.copy(alpha = 0.14f) else sonic.declineRed.copy(alpha = 0.14f),
            modifier = Modifier.fillMaxWidth()
          ) {
            Text(
              text = if (result.success) {
                "Connected (HTTP ${result.httpStatus}, ${result.latencyMs} ms): ${result.text}"
              } else {
                result.errorMessage ?: "Connection failed"
              },
              style = MaterialTheme.typography.labelMedium,
              color = if (result.success) sonic.callGreen else sonic.declineRed,
              modifier = Modifier.padding(10.dp)
            )
          }
        }
      }
    }

    item {
      AiSectionCard("Parameters & Usage Limits") {
        Text("Temperature (${String.format("%.2f", settings.aiTemperature)})", style = MaterialTheme.typography.labelLarge)
        Slider(
          value = settings.aiTemperature,
          onValueChange = { v -> onUpdateSettings { it.copy(aiTemperature = v) } },
          valueRange = 0f..1.2f
        )
        Text("Max Output Tokens (${settings.aiMaxTokens})", style = MaterialTheme.typography.labelLarge)
        Slider(
          value = settings.aiMaxTokens.toFloat(),
          onValueChange = { v -> onUpdateSettings { it.copy(aiMaxTokens = v.toInt()) } },
          valueRange = 128f..2048f
        )
        Text("Daily Request Cap (${settings.aiDailyRequestLimit}/day)", style = MaterialTheme.typography.labelLarge)
        Slider(
          value = settings.aiDailyRequestLimit.toFloat(),
          onValueChange = { v -> onUpdateSettings { it.copy(aiDailyRequestLimit = v.toInt()) } },
          valueRange = 10f..250f
        )
        Text(
          "Today's Requests: ${settings.aiDailyRequestsCount} / ${settings.aiDailyRequestLimit} • Total Estimated Tokens: ${settings.aiTotalTokensEstimate}",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant
        )
      }
    }
  }
}

@Composable
private fun AiSectionCard(
  title: String,
  content: @Composable () -> Unit
) {
  val sonic = LocalSonicColors.current
  Surface(
    shape = RoundedCornerShape(18.dp),
    color = MaterialTheme.colorScheme.surface,
    modifier = Modifier
      .fillMaxWidth()
      .border(1.dp, sonic.dividerSubtle, RoundedCornerShape(18.dp))
  ) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
      Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
      content()
    }
  }
}
