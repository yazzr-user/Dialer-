package com.example.sonicdialer.ui.screens.stores

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Preview
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.sonicdialer.theme.RemoteThemeCatalogueItem
import com.example.sonicdialer.theme.RemoteThemeRepository
import com.example.sonicdialer.theme.SonicThemeConfig
import com.example.ui.theme.LocalSonicColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OnlineThemeStoreScreen(
  activeTheme: SonicThemeConfig,
  savedThemes: List<SonicThemeConfig>,
  remoteThemes: List<RemoteThemeCatalogueItem>,
  remoteUrl: String,
  isLoading: Boolean,
  statusMessage: String?,
  onRemoteUrlChange: (String) -> Unit,
  onFetchRemoteThemes: (String) -> Unit,
  onApplyAndSaveTheme: (SonicThemeConfig) -> Unit,
  onImportExternalJson: (String, String) -> Result<SonicThemeConfig>,
  onDeleteSavedTheme: (String) -> Unit,
  onClearRemoteCache: () -> Unit,
  onBack: () -> Unit
) {
  BackHandler(onBack = onBack)
  val sonic = LocalSonicColors.current
  val colors = MaterialTheme.colorScheme
  var urlInput by remember(remoteUrl) { mutableStateOf(remoteUrl) }
  var previewItem by remember { mutableStateOf<RemoteThemeCatalogueItem?>(null) }
  var showImportDialog by remember { mutableStateOf(false) }
  var importName by remember { mutableStateOf("") }
  var importJson by remember { mutableStateOf("") }
  var importFeedback by remember { mutableStateOf<String?>(null) }

  val curatedItems = remember { RemoteThemeRepository.CURATED_SHOWCASE_THEMES }

  Scaffold(
    containerColor = Color.Transparent,
    contentWindowInsets = WindowInsets.safeDrawing,
    topBar = {
      TopAppBar(
        title = {
          Column {
            Text("Online Theme Store", fontWeight = FontWeight.Bold)
            Text(
              "Curated themes, HTTPS catalogues & external JSON converter",
              style = MaterialTheme.typography.labelSmall,
              color = colors.onSurfaceVariant,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
          }
        },
        navigationIcon = {
          IconButton(onClick = onBack, modifier = Modifier.testTag("theme_store_back_btn")) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
          }
        },
        actions = {
          IconButton(
            onClick = { showImportDialog = true },
            modifier = Modifier.testTag("theme_store_import_btn")
          ) {
            Icon(Icons.Default.Code, contentDescription = "Import or convert JSON")
          }
        },
        colors = TopAppBarDefaults.topAppBarColors(
          containerColor = Color.Transparent,
          titleContentColor = colors.onBackground
        )
      )
    }
  ) { innerPadding ->
    LazyColumn(
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding)
        .padding(horizontal = 16.dp),
      contentPadding = PaddingValues(vertical = 12.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
      item {
        Surface(
          shape = RoundedCornerShape(22.dp),
          color = colors.surface,
          modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, sonic.dividerSubtle, RoundedCornerShape(22.dp))
        ) {
          Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
          ) {
            Text(
              "Remote HTTPS Theme Catalogue",
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
              color = colors.onSurface
            )
            OutlinedTextField(
              value = urlInput,
              onValueChange = { urlInput = it },
              label = { Text("HTTPS Theme JSON URL") },
              placeholder = { Text("https://example.com/sonic-themes.json") },
              singleLine = true,
              modifier = Modifier
                .fillMaxWidth()
                .testTag("theme_store_url_input")
            )
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              Button(
                onClick = {
                  onRemoteUrlChange(urlInput)
                  onFetchRemoteThemes(urlInput)
                },
                enabled = !isLoading,
                modifier = Modifier
                  .weight(1f)
                  .testTag("theme_store_fetch_btn")
              ) {
                if (isLoading) {
                  CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                  Spacer(Modifier.width(8.dp))
                } else {
                  Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                  Spacer(Modifier.width(6.dp))
                }
                Text("Fetch Catalogue")
              }
              OutlinedButton(
                onClick = { showImportDialog = true },
                modifier = Modifier.testTag("theme_store_convert_json_btn")
              ) {
                Icon(Icons.Default.Code, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text("Convert JSON")
              }
            }
            if (!statusMessage.isNullOrBlank()) {
              Text(
                text = statusMessage,
                style = MaterialTheme.typography.bodySmall,
                color = colors.primary
              )
            }
          }
        }
      }

      if (remoteThemes.isNotEmpty()) {
        item {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Text(
              "Downloaded / Cached Online Themes (${remoteThemes.size})",
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
              color = colors.onBackground
            )
            TextButton(onClick = onClearRemoteCache) {
              Text("Clear Cache")
            }
          }
        }
        items(remoteThemes, key = { "remote_${it.id}_${it.name}" }) { item ->
          ThemeStoreItemCard(
            item = item,
            isActive = activeTheme.id == item.id || activeTheme.name == item.name,
            onPreview = { previewItem = item },
            onApply = { onApplyAndSaveTheme(item.config) }
          )
        }
      }

      item {
        Text(
          "Curated Showcase (${curatedItems.size})",
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.Bold,
          color = colors.onBackground
        )
      }
      items(curatedItems, key = { "curated_${it.id}" }) { item ->
        ThemeStoreItemCard(
          item = item,
          isActive = activeTheme.name == item.name,
          onPreview = { previewItem = item },
          onApply = { onApplyAndSaveTheme(item.config) }
        )
      }

      if (savedThemes.isNotEmpty()) {
        item {
          Text(
            "Saved Custom & Store Library (${savedThemes.size})",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = colors.onBackground
          )
        }
        items(savedThemes, key = { "saved_${it.id}" }) { saved ->
          Surface(
            shape = RoundedCornerShape(18.dp),
            color = colors.surface,
            modifier = Modifier
              .fillMaxWidth()
              .border(1.dp, sonic.dividerSubtle, RoundedCornerShape(18.dp))
          ) {
            Row(
              modifier = Modifier.padding(14.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
              Box(
                modifier = Modifier
                  .size(38.dp)
                  .clip(CircleShape)
                  .background(
                    Brush.linearGradient(
                      listOf(Color(saved.primaryColorArgb), Color(saved.accentColorArgb))
                    )
                  )
              )
              Column(modifier = Modifier.weight(1f)) {
                Text(saved.name, color = colors.onSurface, fontWeight = FontWeight.SemiBold)
                Text(
                  "${saved.sourceLabel} • v${saved.version}",
                  style = MaterialTheme.typography.labelSmall,
                  color = colors.onSurfaceVariant
                )
              }
              FilledTonalButton(onClick = { onApplyAndSaveTheme(saved) }) {
                Text(if (activeTheme.id == saved.id) "Active" else "Apply")
              }
              IconButton(onClick = { onDeleteSavedTheme(saved.id) }) {
                Icon(Icons.Default.DeleteOutline, contentDescription = "Delete saved theme", tint = sonic.declineRed)
              }
            }
          }
        }
      }
    }
  }

  previewItem?.let { item ->
    val cfg = item.config
    AlertDialog(
      onDismissRequest = { previewItem = null },
      title = { Text("Preview: ${item.name}") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
          Text(
            "${item.sourceTag} • by ${item.author} • v${item.version}",
            style = MaterialTheme.typography.labelSmall
          )
          if (item.description.isNotBlank()) {
            Text(item.description, style = MaterialTheme.typography.bodySmall)
          }
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(cfg.cornerRadiusDp.coerceIn(8, 28).dp))
              .background(
                if (cfg.gradientEnabled) {
                  Brush.verticalGradient(listOf(Color(cfg.gradientStartArgb), Color(cfg.gradientEndArgb)))
                } else {
                  Brush.verticalGradient(listOf(Color(cfg.backgroundColorArgb), Color(cfg.backgroundColorArgb)))
                }
              )
              .border(1.dp, Color(cfg.accentColorArgb).copy(alpha = 0.5f), RoundedCornerShape(cfg.cornerRadiusDp.coerceIn(8, 28).dp))
              .padding(16.dp)
          ) {
            Column(
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(10.dp),
              modifier = Modifier.fillMaxWidth()
            ) {
              Surface(
                shape = RoundedCornerShape(16.dp),
                color = Color(cfg.dynamicIslandBgArgb)
              ) {
                Text(
                  "Incoming Call • Dynamic Pill",
                  color = Color(cfg.dynamicIslandAccentArgb),
                  style = MaterialTheme.typography.labelSmall,
                  modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                )
              }
              Text(
                "Aarav Sharma",
                color = Color(cfg.textPrimaryArgb),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
              )
              Text(
                "+91 98765 43210",
                color = Color(cfg.textSecondaryArgb),
                style = MaterialTheme.typography.bodySmall
              )
              Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Surface(
                  shape = CircleShape,
                  color = Color(cfg.declineButtonColorArgb),
                  modifier = Modifier.size(48.dp)
                ) {
                  Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.CallEnd, contentDescription = null, tint = Color.White)
                  }
                }
                Surface(
                  shape = CircleShape,
                  color = Color(cfg.callButtonColorArgb),
                  modifier = Modifier.size(48.dp)
                ) {
                  Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.Call, contentDescription = null, tint = Color.White)
                  }
                }
              }
            }
          }
        }
      },
      confirmButton = {
        Button(
          onClick = {
            onApplyAndSaveTheme(cfg)
            previewItem = null
          }
        ) {
          Text("Apply & Save")
        }
      },
      dismissButton = {
        TextButton(onClick = { previewItem = null }) {
          Text("Close")
        }
      }
    )
  }

  if (showImportDialog) {
    AlertDialog(
      onDismissRequest = { showImportDialog = false },
      title = { Text("Import / Convert External Theme JSON") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text(
            "Supports SONIC Theme JSON or external Material/flat color token JSON (max 128 KB).",
            style = MaterialTheme.typography.bodySmall
          )
          OutlinedTextField(
            value = importName,
            onValueChange = { importName = it },
            label = { Text("Optional Theme Name") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
          )
          OutlinedTextField(
            value = importJson,
            onValueChange = { importJson = it },
            label = { Text("Paste Theme JSON") },
            minLines = 5,
            maxLines = 8,
            modifier = Modifier.fillMaxWidth()
          )
          if (!importFeedback.isNullOrBlank()) {
            Text(importFeedback!!, style = MaterialTheme.typography.labelSmall, color = colors.primary)
          }
        }
      },
      confirmButton = {
        Button(
          onClick = {
            val res = onImportExternalJson(importJson, importName)
            res.onSuccess {
              importFeedback = "Converted & applied '${it.name}'."
              showImportDialog = false
              importJson = ""
              importName = ""
            }.onFailure { err ->
              importFeedback = err.message ?: "Invalid JSON format."
            }
          }
        ) {
          Text("Convert & Apply")
        }
      },
      dismissButton = {
        TextButton(onClick = { showImportDialog = false }) {
          Text("Cancel")
        }
      }
    )
  }
}

@Composable
private fun ThemeStoreItemCard(
  item: RemoteThemeCatalogueItem,
  isActive: Boolean,
  onPreview: () -> Unit,
  onApply: () -> Unit
) {
  val sonic = LocalSonicColors.current
  val colors = MaterialTheme.colorScheme
  val cfg = item.config
  Surface(
    shape = RoundedCornerShape(20.dp),
    color = colors.surface,
    modifier = Modifier
      .fillMaxWidth()
      .border(1.dp, sonic.dividerSubtle, RoundedCornerShape(20.dp))
  ) {
    Column(
      modifier = Modifier.padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
      ) {
        Box(
          modifier = Modifier
            .size(46.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(
              Brush.linearGradient(
                listOf(
                  Color(cfg.backgroundColorArgb),
                  Color(cfg.primaryColorArgb),
                  Color(cfg.accentColorArgb)
                )
              )
            ),
          contentAlignment = Alignment.Center
        ) {
          Icon(Icons.Default.Palette, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
          Text(item.name, color = colors.onSurface, fontWeight = FontWeight.Bold)
          Text(
            "${item.sourceTag} • ${item.author} • v${item.version}",
            style = MaterialTheme.typography.labelSmall,
            color = colors.primary
          )
          if (item.description.isNotBlank()) {
            Text(
              item.description,
              style = MaterialTheme.typography.bodySmall,
              color = colors.onSurfaceVariant,
              maxLines = 2,
              overflow = TextOverflow.Ellipsis
            )
          }
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        OutlinedButton(onClick = onPreview, modifier = Modifier.weight(1f)) {
          Icon(Icons.Default.Preview, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(6.dp))
          Text("Preview")
        }
        Button(
          onClick = onApply,
          colors = ButtonDefaults.buttonColors(
            containerColor = if (isActive) colors.primary else sonic.callGreen
          ),
          modifier = Modifier.weight(1f)
        ) {
          Icon(Icons.Default.CloudDownload, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(6.dp))
          Text(if (isActive) "Applied" else "Apply Theme")
        }
      }
    }
  }
}
