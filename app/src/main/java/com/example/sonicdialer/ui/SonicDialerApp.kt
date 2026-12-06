package com.example.sonicdialer.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Dialpad
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.outlined.Dialpad
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.People
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.sonicdialer.data.model.NavLayoutOption
import com.example.sonicdialer.sonicdialer.ui.call.InCallActivity
import com.example.sonicdialer.telecom.SystemTelephonyHelper
import com.example.sonicdialer.ui.components.DynamicCallPill
import com.example.sonicdialer.ui.screens.ContactsScreen
import com.example.sonicdialer.ui.screens.DialerScreen
import com.example.sonicdialer.ui.screens.PhysicalButtonsScreen
import com.example.sonicdialer.ui.screens.RecentsScreen
import com.example.sonicdialer.ui.screens.SettingsScreen
import com.example.sonicdialer.ui.screens.ShieldAndRecordingsScreen
import com.example.sonicdialer.ui.viewmodel.DialerViewModel
import com.example.ui.theme.LocalSonicColors
import com.example.ui.theme.SonicDialerTheme

object SonicRoutes {
  const val DIALER = "dialer"
  const val RECENTS = "recents"
  const val CONTACTS = "contacts"
  const val SHIELD = "shield"
  const val SETTINGS = "settings"
  const val PHYSICAL_BUTTONS = "physical_buttons"
}

private data class NavTab(
  val route: String,
  val label: String,
  val selectedIcon: ImageVector,
  val unselectedIcon: ImageVector
)

private val TABS = listOf(
  NavTab(SonicRoutes.DIALER, "Keypad", Icons.Filled.Dialpad, Icons.Outlined.Dialpad),
  NavTab(SonicRoutes.RECENTS, "Recents", Icons.Filled.History, Icons.Outlined.History),
  NavTab(SonicRoutes.CONTACTS, "Contacts", Icons.Filled.People, Icons.Outlined.People),
  NavTab(SonicRoutes.SHIELD, "Shield", Icons.Filled.Shield, Icons.Outlined.Shield),
  NavTab(SonicRoutes.SETTINGS, "Settings", Icons.Filled.Settings, Icons.Outlined.Settings)
)

@Composable
fun SonicDialerApp(viewModel: DialerViewModel) {
  val context = LocalContext.current
  val settings by viewModel.settings.collectAsStateWithLifecycle()
  val callSession by viewModel.callSession.collectAsStateWithLifecycle()
  val dialedDigits by viewModel.dialedDigits.collectAsStateWithLifecycle()
  val contacts by viewModel.filteredContacts.collectAsStateWithLifecycle()
  val allContacts by viewModel.contacts.collectAsStateWithLifecycle()
  val contactsSearch by viewModel.contactsSearch.collectAsStateWithLifecycle()
  val t9Matches by viewModel.t9Matches.collectAsStateWithLifecycle()
  val allCallLogs by viewModel.callLog.collectAsStateWithLifecycle()
  val callLogs by viewModel.filteredCallLog.collectAsStateWithLifecycle()
  val callLogFilter by viewModel.callLogFilter.collectAsStateWithLifecycle()
  val callLogSearch by viewModel.callLogSearch.collectAsStateWithLifecycle()
  val sims by viewModel.sims.collectAsStateWithLifecycle()
  val selectedSim by viewModel.selectedSimSlot.collectAsStateWithLifecycle()
  val isDefaultDialer by viewModel.isDefaultDialer.collectAsStateWithLifecycle()
  val isCallScreeningHeld by viewModel.isCallScreeningHeld.collectAsStateWithLifecycle()
  val blockRules by viewModel.blockRules.collectAsStateWithLifecycle()
  val spamReports by viewModel.spamReports.collectAsStateWithLifecycle()
  val recordings by viewModel.recordings.collectAsStateWithLifecycle()
  val reminders by viewModel.reminders.collectAsStateWithLifecycle()
  val contactPrefs by viewModel.contactPreferences.collectAsStateWithLifecycle()
  val playbackState by viewModel.playbackState.collectAsStateWithLifecycle()
  val lookupResult by viewModel.lookupResult.collectAsStateWithLifecycle()
  val isLookingUp by viewModel.isLookingUp.collectAsStateWithLifecycle()
  val callFeedbackMessage by viewModel.callFeedbackMessage.collectAsStateWithLifecycle()
  val requestedRoute by viewModel.requestedRoute.collectAsStateWithLifecycle()
  val pendingDetailNumber by viewModel.pendingDetailNumber.collectAsStateWithLifecycle()
  val lastButtonTestResult by viewModel.lastButtonTestResult.collectAsStateWithLifecycle()
  val recordingCapability by viewModel.recordingCapability.collectAsStateWithLifecycle()
  val isCheckingRecordingCapability by viewModel.isCheckingRecordingCapability.collectAsStateWithLifecycle()

  var dismissDefaultBanner by remember { mutableStateOf(false) }
  val snackbarHostState = remember { SnackbarHostState() }

  val permissionsLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestMultiplePermissions()
  ) {
    viewModel.refreshSystemData()
  }

  val roleLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.StartActivityForResult()
  ) {
    viewModel.refreshSystemData()
  }

  val requestCorePermissions = {
    val perms = buildList {
      add(Manifest.permission.CALL_PHONE)
      add(Manifest.permission.READ_PHONE_STATE)
      add(Manifest.permission.READ_CALL_LOG)
      add(Manifest.permission.WRITE_CALL_LOG)
      add(Manifest.permission.READ_CONTACTS)
      add(Manifest.permission.WRITE_CONTACTS)
      add(Manifest.permission.ANSWER_PHONE_CALLS)
      add(Manifest.permission.READ_PHONE_NUMBERS)
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        add(Manifest.permission.BLUETOOTH_CONNECT)
      }
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        add(Manifest.permission.POST_NOTIFICATIONS)
      }
    }.toTypedArray()
    permissionsLauncher.launch(perms)
  }

  val hasContactsPerm = ContextCompat.checkSelfPermission(
    context, Manifest.permission.READ_CONTACTS
  ) == PackageManager.PERMISSION_GRANTED
  val hasCallLogPerm = ContextCompat.checkSelfPermission(
    context, Manifest.permission.READ_CALL_LOG
  ) == PackageManager.PERMISSION_GRANTED

  SonicDialerTheme(settings = settings) {
    val sonic = LocalSonicColors.current
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: SonicRoutes.DIALER

    LaunchedEffect(requestedRoute) {
      val target = requestedRoute ?: return@LaunchedEffect
      navController.navigate(target) {
        popUpTo(SonicRoutes.DIALER) { saveState = true }
        launchSingleTop = true
        restoreState = true
      }
      viewModel.consumeRequestedRoute()
    }

    LaunchedEffect(callFeedbackMessage) {
      val msg = callFeedbackMessage ?: return@LaunchedEffect
      snackbarHostState.showSnackbar(msg)
      viewModel.clearCallFeedback()
    }

    Scaffold(
      containerColor = MaterialTheme.colorScheme.background,
      contentWindowInsets = WindowInsets.safeDrawing,
      snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
      bottomBar = {
        if (settings.navLayout == NavLayoutOption.BOTTOM_BAR) {
          NavigationBar(
            containerColor = MaterialTheme.colorScheme.background,
            tonalElevation = 0.dp
          ) {
            TABS.forEach { tab ->
              val selected = currentRoute == tab.route
              NavigationBarItem(
                selected = selected,
                onClick = {
                  navController.navigate(tab.route) {
                    popUpTo(SonicRoutes.DIALER) { saveState = true }
                    launchSingleTop = true
                    restoreState = true
                  }
                },
                icon = {
                  Icon(
                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                    contentDescription = tab.label
                  )
                },
                label = { Text(tab.label, maxLines = 1) },
                colors = NavigationBarItemDefaults.colors(
                  selectedIconColor = sonic.callGreen,
                  selectedTextColor = sonic.callGreen,
                  indicatorColor = sonic.callGreen.copy(alpha = 0.14f),
                  unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                  unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                ),
                modifier = Modifier.testTag("nav_${tab.route}")
              )
            }
          }
        }
      }
    ) { innerPadding ->
      Column(
        modifier = Modifier
          .fillMaxSize()
          .padding(innerPadding),
        horizontalAlignment = Alignment.CenterHorizontally
      ) {
        if (settings.navLayout == NavLayoutOption.COMPACT_TOP_TABS) {
          val selectedIndex = TABS.indexOfFirst { it.route == currentRoute }.coerceAtLeast(0)
          TabRow(
            selectedTabIndex = selectedIndex,
            containerColor = MaterialTheme.colorScheme.background
          ) {
            TABS.forEach { tab ->
              Tab(
                selected = currentRoute == tab.route,
                onClick = {
                  navController.navigate(tab.route) {
                    popUpTo(SonicRoutes.DIALER) { saveState = true }
                    launchSingleTop = true
                    restoreState = true
                  }
                },
                text = { Text(tab.label, maxLines = 1) }
              )
            }
          }
        }

        // Dynamic Island-style active call indicator with expandable quick controls
        if (callSession.hasCalls) {
          DynamicCallPill(
            session = callSession,
            onOpenCallScreen = {
              context.startActivity(
                Intent(context, InCallActivity::class.java).apply {
                  addFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK or
                      Intent.FLAG_ACTIVITY_SINGLE_TOP
                  )
                }
              )
            },
            onToggleMute = viewModel::toggleCallMute,
            onToggleSpeaker = viewModel::toggleCallSpeaker,
            onEndCall = viewModel::endActiveCall,
            onAnswer = viewModel::answerIncomingCall,
            onDecline = viewModel::declineIncomingCall,
            desiredExpanded = callSession.isIslandExpanded,
            onExpandedChanged = viewModel::setIslandExpanded
          )
        }

        // Default Phone Role Banner
        if (!isDefaultDialer && !dismissDefaultBanner) {
          Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier
              .widthIn(max = 600.dp)
              .fillMaxWidth()
              .padding(horizontal = 16.dp, vertical = 6.dp)
              .border(1.dp, sonic.dividerSubtle, RoundedCornerShape(16.dp))
              .testTag("default_dialer_banner")
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text("Set Sonic Dialer as Default Phone", style = MaterialTheme.typography.labelLarge)
                Text(
                  "Enables game-friendly incoming call UI & call controls",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant
                )
              }
              TextButton(onClick = { dismissDefaultBanner = true }) { Text("Later") }
              TextButton(onClick = {
                roleLauncher.launch(SystemTelephonyHelper.createDefaultDialerIntent(context))
                requestCorePermissions()
              }) {
                Text("Set Default", color = sonic.callGreen)
              }
            }
          }
        }

        Box(
          modifier = Modifier
            .weight(1f)
            .widthIn(max = 840.dp)
            .fillMaxWidth()
        ) {
          NavHost(navController = navController, startDestination = SonicRoutes.DIALER) {
            composable(SonicRoutes.DIALER) {
              DialerScreen(
                dialedDigits = dialedDigits,
                contacts = allContacts,
                t9Matches = t9Matches,
                recentCalls = remember(allCallLogs) { allCallLogs.take(25) },
                contactPreferences = contactPrefs,
                sims = sims,
                selectedSimSlot = selectedSim,
                settings = settings,
                onAppendDigit = viewModel::appendDigit,
                onDeleteDigit = viewModel::deleteLastDigit,
                onClearDigits = viewModel::clearDigits,
                onSelectNumber = viewModel::setDialedNumber,
                onCycleSim = {
                  val next = when {
                    sims.size <= 1 -> null
                    selectedSim == null -> sims.first().slotIndex
                    else -> {
                      val idx = sims.indexOfFirst { it.slotIndex == selectedSim }
                      if (idx + 1 < sims.size) sims[idx + 1].slotIndex else null
                    }
                  }
                  viewModel.selectSimSlot(next)
                },
                onPlaceCall = { number, slot, isVideo, askSim ->
                  viewModel.placeCall(number, slot, isVideo, askSim)
                },
                onSpeedDial = viewModel::dialSpeedDial,
                onSaveContact = viewModel::saveNewContact
              )
            }

            composable(SonicRoutes.RECENTS) {
              RecentsScreen(
                callLogs = callLogs,
                selectedFilter = callLogFilter,
                searchQuery = callLogSearch,
                hasCallLogPermission = hasCallLogPerm,
                sims = sims,
                settings = settings,
                pendingDetailNumber = pendingDetailNumber,
                onConsumePendingDetailNumber = viewModel::consumePendingDetailNumber,
                onSelectFilter = viewModel::setCallLogFilter,
                onSearchChange = viewModel::setCallLogSearch,
                onRequestPermission = requestCorePermissions,
                onPlaceCall = { number, slot, isVideo, askSim ->
                  viewModel.placeCall(number, slot, isVideo, askSim)
                },
                onDeleteEntry = viewModel::deleteCallLogEntry,
                onClearAll = viewModel::clearAllCallLog,
                onBlockNumber = viewModel::addBlockRule,
                onReportSpam = { viewModel.reportSpam(it) },
                onScheduleReminder = viewModel::scheduleReminder,
                onSaveContact = viewModel::saveNewContact,
                recordings = recordings,
                playbackState = playbackState,
                onTogglePlayRecording = viewModel::togglePlayRecording,
                onRenameRecording = viewModel::renameRecording,
                onDeleteRecording = viewModel::deleteRecording,
                onStopPlayback = viewModel::stopPlayback,
                onSeekRecording = viewModel::seekRecordingTo,
                onForwardRecording10s = viewModel::forwardRecording10s,
                onBackwardRecording10s = viewModel::backwardRecording10s,
                onSelectPlaybackSpeed = viewModel::setRecordingPlaybackSpeed,
                onDismissPlaybackError = viewModel::clearPlaybackError
              )
            }

            composable(SonicRoutes.CONTACTS) {
              ContactsScreen(
                contacts = contacts,
                searchQuery = contactsSearch,
                contactPreferences = contactPrefs,
                hasContactsPermission = hasContactsPerm,
                sims = sims,
                settings = settings,
                onSearchChange = viewModel::setContactsSearch,
                onRequestPermission = requestCorePermissions,
                onPlaceCall = { number, slot, isVideo, askSim ->
                  viewModel.placeCall(number, slot, isVideo, askSim)
                },
                onToggleFavorite = viewModel::toggleFavorite,
                onSaveNewContact = viewModel::saveNewContact,
                onUpdateContact = viewModel::updateExistingContact,
                onDeleteContact = viewModel::deleteContact,
                onSaveContactPref = viewModel::saveContactPreferences
              )
            }

            composable(SonicRoutes.SHIELD) {
              ShieldAndRecordingsScreen(
                blockRules = blockRules,
                spamReports = spamReports,
                recordings = recordings,
                reminders = reminders,
                playbackState = playbackState,
                lookupResult = lookupResult,
                isLookingUp = isLookingUp,
                isCallScreeningHeld = isCallScreeningHeld,
                settings = settings,
                onRequestScreeningRole = {
                  SystemTelephonyHelper.createCallScreeningRoleIntent(context)?.let {
                    roleLauncher.launch(it)
                  }
                },
                onAddBlockRule = viewModel::addBlockRule,
                onToggleBlockRule = viewModel::toggleBlockRule,
                onDeleteBlockRule = viewModel::deleteBlockRule,
                onClearSpamReport = viewModel::clearSpamReport,
                onLookupNumber = viewModel::lookupCallerNumber,
                onTogglePlayRecording = viewModel::togglePlayRecording,
                onRenameRecording = viewModel::renameRecording,
                onDeleteRecording = viewModel::deleteRecording,
                onCompleteReminder = viewModel::completeReminder,
                onDeleteReminder = viewModel::deleteReminder,
                onCallNumber = { num -> viewModel.placeCall(num) },
                onUpdateSettings = viewModel::updateSettings,
                onStopPlayback = viewModel::stopPlayback,
                onSeekRecording = viewModel::seekRecordingTo,
                onForwardRecording10s = viewModel::forwardRecording10s,
                onBackwardRecording10s = viewModel::backwardRecording10s,
                onSelectPlaybackSpeed = viewModel::setRecordingPlaybackSpeed,
                onDismissPlaybackError = viewModel::clearPlaybackError,
                recordingCapability = recordingCapability,
                isCheckingRecordingCapability = isCheckingRecordingCapability,
                onCheckRecordingCapability = viewModel::checkRecordingCapability
              )
            }

            composable(SonicRoutes.SETTINGS) {
              SettingsScreen(
                settings = settings,
                isDefaultDialer = isDefaultDialer,
                isCallScreeningHeld = isCallScreeningHeld,
                onRequestDefaultDialer = {
                  roleLauncher.launch(SystemTelephonyHelper.createDefaultDialerIntent(context))
                  requestCorePermissions()
                },
                onRequestCallScreening = {
                  SystemTelephonyHelper.createCallScreeningRoleIntent(context)?.let {
                    roleLauncher.launch(it)
                  }
                },
                onUpdateSettings = viewModel::updateSettings,
                onResetAll = viewModel::resetAllSettings,
                onOpenPhysicalButtons = {
                  navController.navigate(SonicRoutes.PHYSICAL_BUTTONS) {
                    launchSingleTop = true
                  }
                },
                recordingCapability = recordingCapability,
                isCheckingRecordingCapability = isCheckingRecordingCapability,
                onCheckRecordingCapability = viewModel::checkRecordingCapability
              )
            }

            composable(SonicRoutes.PHYSICAL_BUTTONS) {
              PhysicalButtonsScreen(
                settings = settings,
                lastTestResult = lastButtonTestResult,
                onSetTestActive = viewModel::setPhysicalButtonTestActive,
                onTriggerTestAction = viewModel::triggerSimulatedButtonAction,
                onUpdateSettings = viewModel::updateSettings,
                onBack = { navController.popBackStack() }
              )
            }
          }
        }
      }
    }
  }
}
