package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimeInput
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AppSchedule
import com.example.model.FocusProfile
import com.example.model.FocusUiState
import com.example.model.InstalledAppInfo
import com.example.model.ScheduleFilterMode
import com.example.model.SimulatedAppId
import com.example.model.formatClock
import com.example.model.formatTime
import com.example.model.resolveActiveSchedule
import com.example.model.schedulesOverlap
import com.example.ui.components.AlertsAndNotificationsCard
import com.example.ui.components.AppSwitchModeCard
import com.example.ui.components.CreateProfileDialog
import com.example.ui.components.DayOfWeekSelector
import com.example.ui.components.QuickProfilesSection
import com.example.ui.components.RealAppIconBadge
import com.example.ui.components.SimulatedAppBadge
import com.example.ui.components.appColorFor
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.StatusDanger
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusSuccessBg
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.StatusWarningBg
import com.example.ui.theme.TealSecondary
import kotlin.math.roundToInt

@Composable
fun ScheduleIconBadge(
  schedule: AppSchedule,
  size: Dp = 48.dp,
  modifier: Modifier = Modifier,
) {
  if (schedule.isRealApp) {
    RealAppIconBadge(
      packageName = schedule.packageName,
      appName = schedule.name,
      size = size,
      modifier = modifier,
    )
  } else {
    SimulatedAppBadge(
      appId = schedule.simulatedAppId ?: SimulatedAppId.CALCULATOR,
      size = size,
      modifier = modifier,
    )
  }
}

private fun localizedDuration(schedule: AppSchedule, format: (Int, Int) -> String): String {
  val total =
    if (schedule.startTotalMinutes == schedule.endTotalMinutes) 24 * 60
    else if (schedule.endTotalMinutes > schedule.startTotalMinutes) {
      schedule.endTotalMinutes - schedule.startTotalMinutes
    } else (24 * 60 - schedule.startTotalMinutes) + schedule.endTotalMinutes
  return format(total / 60, total % 60)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminDashboardScreen(
  state: FocusUiState,
  onSelectTab: (Int) -> Unit,
  onUpdateSearchQuery: (String) -> Unit,
  onSelectFilterMode: (ScheduleFilterMode) -> Unit,
  onRefreshInstalledApps: () -> Unit,
  onToggleSchedule: (AppSchedule, Boolean) -> Unit,
  onEditSchedule: (AppSchedule?) -> Unit,
  onEditRealApp: (InstalledAppInfo) -> Unit,
  onSaveSchedule: (AppSchedule) -> Unit,
  onRemoveRealSchedule: (AppSchedule) -> Unit,
  onLockAndLaunchNow: (String, String) -> Unit,
  onUpdateSimulatedClock: (Boolean, Int, Int, Int) -> Unit,
  onJumpToAppTime: (AppSchedule) -> Unit,
  onActivateProfile: (FocusProfile) -> Unit,
  onOpenCreateProfile: (Boolean) -> Unit,
  onSaveCurrentAsProfile: (String, String) -> Unit,
  onDeleteCustomProfile: (FocusProfile) -> Unit,
  onSetCountdownMinutes: (Int) -> Unit,
  onSetAutoSwitchApps: (Boolean) -> Unit,
  onSetPreKioskEnabled: (Boolean) -> Unit,
  onRefreshPermissions: () -> Unit,
  onTestNotification: () -> Unit,
  onActivateKiosk: () -> Unit,
  onReopenOnboarding: () -> Unit,
  onChangeLanguage: (AppLanguage) -> Unit,
  onOpenChangePin: () -> Unit,
  onGenerateRecoveryCode: () -> Unit,
  onConfirmRegenerateRecoveryCode: () -> Unit,
  onDismissRegenerateRecoveryConfirm: () -> Unit,
  onLockAdmin: () -> Unit,
  onExitToPhoneHome: () -> Unit,
  onOpenResetDialog: (Boolean) -> Unit,
  onConfirmReset: () -> Unit,
) {
  val s = LocalAppStrings.current

  Scaffold(
    modifier = Modifier.fillMaxSize(),
    containerColor = MaterialTheme.colorScheme.background,
    contentWindowInsets = WindowInsets.safeDrawing,
    bottomBar = {
      NavigationBar(
        containerColor = MaterialTheme.colorScheme.surface,
        tonalElevation = 4.dp,
      ) {
        NavigationBarItem(
          selected = state.activeAdminTab == 0,
          onClick = { onSelectTab(0) },
          icon = {
            Icon(
              imageVector = Icons.Rounded.Schedule,
              contentDescription = s.tabAppsSchedules,
            )
          },
          label = { Text(s.tabAppsSchedules, maxLines = 1, overflow = TextOverflow.Ellipsis) },
          modifier = Modifier.testTag("admin_tab_schedules"),
        )
        NavigationBarItem(
          selected = state.activeAdminTab == 1,
          onClick = { onSelectTab(1) },
          icon = {
            Icon(
              imageVector = Icons.Rounded.Tune,
              contentDescription = s.tabSettingsSystem,
            )
          },
          label = { Text(s.tabSettingsSystem, maxLines = 1, overflow = TextOverflow.Ellipsis) },
          modifier = Modifier.testTag("admin_tab_system"),
        )
      }
    },
  ) { innerPadding ->
    Box(
      modifier =
        Modifier
          .fillMaxSize()
          .padding(innerPadding),
      contentAlignment = Alignment.TopCenter,
    ) {
      if (state.activeAdminTab == 0) {
        SchedulesTabContent(
          state = state,
          onUpdateSearchQuery = onUpdateSearchQuery,
          onSelectFilterMode = onSelectFilterMode,
          onRefreshInstalledApps = onRefreshInstalledApps,
          onToggleSchedule = onToggleSchedule,
          onEditSchedule = onEditSchedule,
          onEditRealApp = onEditRealApp,
          onLockAndLaunchNow = onLockAndLaunchNow,
          onUpdateSimulatedClock = onUpdateSimulatedClock,
          onJumpToAppTime = onJumpToAppTime,
          onActivateProfile = onActivateProfile,
          onOpenCreateProfile = { onOpenCreateProfile(true) },
          onDeleteCustomProfile = onDeleteCustomProfile,
          onActivateKiosk = onActivateKiosk,
          onReopenOnboarding = onReopenOnboarding,
          onLockAdmin = onLockAdmin,
        )
      } else {
        SystemAndSimulationTabContent(
          state = state,
          onUpdateSimulatedClock = onUpdateSimulatedClock,
          onSetCountdownMinutes = onSetCountdownMinutes,
          onSetAutoSwitchApps = onSetAutoSwitchApps,
          onSetPreKioskEnabled = onSetPreKioskEnabled,
          onRefreshPermissions = onRefreshPermissions,
          onTestNotification = onTestNotification,
          onActivateKiosk = onActivateKiosk,
          onReopenOnboarding = onReopenOnboarding,
          onChangeLanguage = onChangeLanguage,
          onOpenChangePin = onOpenChangePin,
          onGenerateRecoveryCode = onGenerateRecoveryCode,
          onLockAdmin = onLockAdmin,
          onExitToPhoneHome = onExitToPhoneHome,
          onOpenResetDialog = { onOpenResetDialog(true) },
        )
      }
    }
  }

  val editing = state.editingSchedule
  if (editing != null) {
    ScheduleEditorSheet(
      schedule = editing,
      allSchedules = state.schedules,
      effectiveHour = state.effectiveHour,
      effectiveMinute = state.effectiveMinute,
      onDismiss = { onEditSchedule(null) },
      onSave = onSaveSchedule,
      onDelete = if (editing.isRealApp) { { onRemoveRealSchedule(editing) } } else null,
      onLockNow =
        if (editing.isRealApp) {
          { onLockAndLaunchNow(editing.packageName, editing.name) }
        } else null,
    )
  }

  if (state.showCreateProfileDialog) {
    CreateProfileDialog(
      enabledCount = state.schedules.count { it.enabled },
      onDismiss = { onOpenCreateProfile(false) },
      onSave = onSaveCurrentAsProfile,
    )
  }

  if (state.showRegenerateRecoveryConfirm) {
    AlertDialog(
      onDismissRequest = onDismissRegenerateRecoveryConfirm,
      icon = {
        Icon(
          imageVector = Icons.Rounded.Key,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
        )
      },
      title = { Text(s.recoveryRegenerateDialogTitle) },
      text = { Text(s.recoveryRegenerateDialogDesc) },
      confirmButton = {
        Button(
          onClick = onConfirmRegenerateRecoveryCode,
          modifier = Modifier.testTag("confirm_regenerate_recovery_button"),
        ) {
          Text(s.recoveryRegenerateConfirmBtn)
        }
      },
      dismissButton = {
        TextButton(onClick = onDismissRegenerateRecoveryConfirm) {
          Text(s.cancel)
        }
      },
    )
  }

  if (state.showResetConfirmDialog) {
    AlertDialog(
      onDismissRequest = { onOpenResetDialog(false) },
      icon = {
        Icon(
          imageVector = Icons.Rounded.DeleteForever,
          contentDescription = null,
          tint = StatusDanger,
        )
      },
      title = { Text(s.resetDialogTitle) },
      text = { Text(s.resetDialogDesc) },
      confirmButton = {
        Button(
          onClick = onConfirmReset,
          colors = ButtonDefaults.buttonColors(containerColor = StatusDanger),
          modifier = Modifier.testTag("confirm_reset_all_button"),
        ) {
          Text(s.yesReset)
        }
      },
      dismissButton = {
        TextButton(onClick = { onOpenResetDialog(false) }) {
          Text(s.cancel)
        }
      },
    )
  }
}

@Composable
private fun SchedulesTabContent(
  state: FocusUiState,
  onUpdateSearchQuery: (String) -> Unit,
  onSelectFilterMode: (ScheduleFilterMode) -> Unit,
  onRefreshInstalledApps: () -> Unit,
  onToggleSchedule: (AppSchedule, Boolean) -> Unit,
  onEditSchedule: (AppSchedule?) -> Unit,
  onEditRealApp: (InstalledAppInfo) -> Unit,
  onLockAndLaunchNow: (String, String) -> Unit,
  onUpdateSimulatedClock: (Boolean, Int, Int, Int) -> Unit,
  onJumpToAppTime: (AppSchedule) -> Unit,
  onActivateProfile: (FocusProfile) -> Unit,
  onOpenCreateProfile: () -> Unit,
  onDeleteCustomProfile: (FocusProfile) -> Unit,
  onActivateKiosk: () -> Unit,
  onReopenOnboarding: () -> Unit,
  onLockAdmin: () -> Unit,
) {
  val s = LocalAppStrings.current
  val activeApp = state.activeScheduledApp
  val effectiveClockLabel =
    if (state.useSimulatedTime) {
      formatTime(state.simulatedHour, state.simulatedMinute)
    } else {
      formatClock(state.realHour, state.realMinute, state.realSecond)
    }

  val schedulesByPackage =
    remember(state.schedules) {
      state.schedules.filter { it.isRealApp }.associateBy { it.packageName }
    }

  val normalizedQuery = state.appSearchQuery.trim().lowercase()
  val filteredDeviceApps =
    remember(state.installedApps, normalizedQuery) {
      if (normalizedQuery.isEmpty()) state.installedApps
      else state.installedApps.filter {
        it.name.lowercase().contains(normalizedQuery) ||
          it.packageName.lowercase().contains(normalizedQuery)
      }
    }

  val filteredScheduledApps =
    remember(state.schedules, normalizedQuery) {
      val list = state.schedules.filter { it.enabled }
      if (normalizedQuery.isEmpty()) list
      else list.filter {
        it.name.lowercase().contains(normalizedQuery) ||
          it.packageName.lowercase().contains(normalizedQuery)
      }
    }

  val filteredSimulatedApps =
    remember(state.schedules, normalizedQuery) {
      val list = state.schedules.filter { !it.isRealApp }
      if (normalizedQuery.isEmpty()) list
      else list.filter {
        it.name.lowercase().contains(normalizedQuery) ||
          it.packageName.lowercase().contains(normalizedQuery)
      }
    }

  LazyColumn(
    modifier =
      Modifier
        .fillMaxSize()
        .widthIn(max = 640.dp),
    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = s.appName,
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
              modifier =
                Modifier
                  .size(7.dp)
                  .clip(CircleShape)
                  .background(
                    if (state.permissions.accessibilityGranted) StatusSuccess
                    else StatusWarning,
                  ),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text =
                if (state.permissions.accessibilityGranted) {
                  s.guardActiveSubtitle(state.installedApps.size)
                } else {
                  s.guardInactiveSubtitle(state.installedApps.size)
                },
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
          IconButton(onClick = onRefreshInstalledApps) {
            Icon(
              imageVector = Icons.Rounded.Refresh,
              contentDescription = s.refreshAppsCd,
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          IconButton(
            onClick = onLockAdmin,
            modifier = Modifier.testTag("lock_admin_icon_button"),
          ) {
            Icon(
              imageVector = Icons.Rounded.Lock,
              contentDescription = s.lockAdminCd,
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
    }

    item {
      Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = NavyPrimary,
        shadowElevation = 4.dp,
      ) {
        Box(
          modifier =
            Modifier
              .fillMaxWidth()
              .background(
                Brush.linearGradient(
                  colors = listOf(NavyPrimary, Color(0xFF134E4A)),
                ),
              )
              .padding(18.dp),
        ) {
          Column(modifier = Modifier.fillMaxWidth()) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Surface(
                shape = RoundedCornerShape(50),
                color = Color.White.copy(alpha = 0.14f),
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Icon(
                    imageVector = Icons.Rounded.AccessTime,
                    contentDescription = null,
                    tint = Color(0xFF5EEAD4),
                    modifier = Modifier.size(14.dp),
                  )
                  Spacer(modifier = Modifier.width(5.dp))
                  Text(
                    text = if (state.useSimulatedTime) s.simulatedTimeBadge else s.realTimeBadge,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                  )
                }
              }

              Text(
                text = effectiveClockLabel,
                fontFamily = JetBrainsMono,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                color = Color(0xFF5EEAD4),
              )
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(
              verticalAlignment = Alignment.CenterVertically,
              modifier = Modifier.fillMaxWidth(),
            ) {
              if (activeApp != null) {
                ScheduleIconBadge(schedule = activeApp, size = 48.dp)
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = s.targetLabel(activeApp.name),
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                  Text(
                    text =
                      if (activeApp.isRealApp) "${s.realAppPrefix} • ${activeApp.formattedRange()}"
                      else "${s.demoPrefix} • ${activeApp.formattedRange()}",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.78f),
                  )
                }
              } else {
                Box(
                  modifier =
                    Modifier
                      .size(48.dp)
                      .clip(RoundedCornerShape(14.dp))
                      .background(Color.White.copy(alpha = 0.14f)),
                  contentAlignment = Alignment.Center,
                ) {
                  Icon(
                    imageVector = Icons.Rounded.Security,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(26.dp),
                  )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = s.chooseAppTitle,
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                  )
                  Text(
                    text = s.chooseAppDesc,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.78f),
                  )
                }
              }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Button(
              onClick = onActivateKiosk,
              modifier =
                Modifier
                  .fillMaxWidth()
                  .height(52.dp)
                  .testTag("activate_kiosk_button"),
              shape = RoundedCornerShape(14.dp),
              colors =
                ButtonDefaults.buttonColors(
                  containerColor = Color(0xFF2DD4BF),
                  contentColor = Color(0xFF042F2E),
                ),
            ) {
              Icon(
                imageVector = Icons.Rounded.PlayArrow,
                contentDescription = null,
                modifier = Modifier.size(22.dp),
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text =
                  if (activeApp?.isRealApp == true) s.openAndLockBtn(activeApp.name)
                  else s.activateKioskScheduleBtn,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        }
      }
    }

    if (!state.permissions.accessibilityGranted) {
      item {
        Surface(
          onClick = onReopenOnboarding,
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(16.dp),
          color = StatusWarningBg,
          border = BorderStroke(1.dp, StatusWarning.copy(alpha = 0.45f)),
        ) {
          Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(
              imageVector = Icons.Rounded.WarningAmber,
              contentDescription = null,
              tint = StatusWarning,
              modifier = Modifier.size(20.dp),
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = s.guardWarningTitle,
                style = MaterialTheme.typography.titleSmall,
                color = Color(0xFF92400E),
              )
              Text(
                text = s.guardWarningDesc,
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFF92400E),
              )
            }
          }
        }
      }
    }

    item {
      QuickProfilesSection(
        profiles = state.profiles,
        activeProfileId = state.activeProfileId,
        onActivateProfile = onActivateProfile,
        onDeleteProfile = onDeleteCustomProfile,
        onOpenCreateProfile = onOpenCreateProfile,
      )
    }

    item {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
          value = state.appSearchQuery,
          onValueChange = onUpdateSearchQuery,
          placeholder = { Text(s.searchPlaceholder) },
          leadingIcon = {
            Icon(
              imageVector = Icons.Rounded.Search,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          },
          trailingIcon = {
            if (state.appSearchQuery.isNotEmpty()) {
              IconButton(onClick = { onUpdateSearchQuery("") }) {
                Icon(
                  imageVector = Icons.Rounded.Close,
                  contentDescription = s.clearSearchCd,
                )
              }
            }
          },
          singleLine = true,
          shape = RoundedCornerShape(16.dp),
          modifier = Modifier.fillMaxWidth().testTag("search_installed_apps_input"),
        )

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          item {
            FilterChip(
              selected = state.filterMode == ScheduleFilterMode.ALL_DEVICE_APPS,
              onClick = { onSelectFilterMode(ScheduleFilterMode.ALL_DEVICE_APPS) },
              label = { Text(s.filterDeviceApps(state.installedApps.size)) },
              colors =
                FilterChipDefaults.filterChipColors(
                  selectedContainerColor = MaterialTheme.colorScheme.primary,
                  selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                ),
            )
          }
          item {
            FilterChip(
              selected = state.filterMode == ScheduleFilterMode.SCHEDULED,
              onClick = { onSelectFilterMode(ScheduleFilterMode.SCHEDULED) },
              label = { Text(s.filterScheduled(state.schedules.count { it.enabled })) },
              colors =
                FilterChipDefaults.filterChipColors(
                  selectedContainerColor = MaterialTheme.colorScheme.secondary,
                  selectedLabelColor = MaterialTheme.colorScheme.onSecondary,
                ),
            )
          }
          item {
            FilterChip(
              selected = state.filterMode == ScheduleFilterMode.SIMULATED,
              onClick = { onSelectFilterMode(ScheduleFilterMode.SIMULATED) },
              label = { Text(s.filterDemo) },
            )
          }
        }
      }
    }

    when (state.filterMode) {
      ScheduleFilterMode.ALL_DEVICE_APPS -> {
        if (state.isLoadingInstalledApps) {
          item {
            Box(
              modifier = Modifier.fillMaxWidth().padding(vertical = 36.dp),
              contentAlignment = Alignment.Center,
            ) {
              Column(horizontalAlignment = Alignment.CenterHorizontally) {
                CircularProgressIndicator(modifier = Modifier.size(32.dp))
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                  text = s.scanningApps,
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }
        } else if (filteredDeviceApps.isEmpty()) {
          item {
            EmptyStateCard(
              title = s.noAppsFoundTitle,
              subtitle =
                if (state.installedApps.isEmpty()) s.noAppsEmptyHint else s.noAppsSearchHint,
            )
          }
        } else {
          items(filteredDeviceApps, key = { it.packageName }) { app ->
            val existingSchedule = schedulesByPackage[app.packageName]
            val isMatchingNow =
              existingSchedule?.matches(
                state.effectiveHour,
                state.effectiveMinute,
                state.effectiveDayOfWeek,
              ) == true
            DeviceAppCard(
              app = app,
              schedule = existingSchedule,
              isMatchingNow = isMatchingNow,
              onTapEdit = { onEditRealApp(app) },
              onQuickLock = { onLockAndLaunchNow(app.packageName, app.name) },
              onToggleSchedule = { enabled ->
                if (existingSchedule != null) {
                  onToggleSchedule(existingSchedule, enabled)
                } else {
                  onEditRealApp(app)
                }
              },
            )
          }
        }
      }

      ScheduleFilterMode.SCHEDULED -> {
        item {
          QuickSimulatedClockCard(
            state = state,
            onUpdateSimulatedClock = onUpdateSimulatedClock,
          )
        }
        if (filteredScheduledApps.isEmpty()) {
          item {
            EmptyStateCard(
              title = s.noScheduledTitle,
              subtitle = s.noScheduledHint,
            )
          }
        } else {
          items(filteredScheduledApps, key = { it.scheduleKey }) { schedule ->
            val isMatchingNow =
              schedule.matches(
                state.effectiveHour,
                state.effectiveMinute,
                state.effectiveDayOfWeek,
              )
            val hasOverlap = state.schedules.any { other -> schedulesOverlap(schedule, other) }
            AppScheduleCard(
              schedule = schedule,
              isMatchingNow = isMatchingNow,
              hasOverlap = hasOverlap,
              onToggle = { enabled -> onToggleSchedule(schedule, enabled) },
              onEdit = { onEditSchedule(schedule) },
              onTestTime = { onJumpToAppTime(schedule) },
            )
          }
        }
      }

      ScheduleFilterMode.SIMULATED -> {
        item {
          QuickSimulatedClockCard(
            state = state,
            onUpdateSimulatedClock = onUpdateSimulatedClock,
          )
        }
        items(filteredSimulatedApps, key = { it.scheduleKey }) { schedule ->
          val isMatchingNow =
            schedule.matches(
              state.effectiveHour,
              state.effectiveMinute,
              state.effectiveDayOfWeek,
            )
          val hasOverlap = state.schedules.any { other -> schedulesOverlap(schedule, other) }
          AppScheduleCard(
            schedule = schedule,
            isMatchingNow = isMatchingNow,
            hasOverlap = hasOverlap,
            onToggle = { enabled -> onToggleSchedule(schedule, enabled) },
            onEdit = { onEditSchedule(schedule) },
            onTestTime = { onJumpToAppTime(schedule) },
          )
        }
      }
    }

    item { Spacer(modifier = Modifier.height(14.dp)) }
  }
}

@Composable
private fun DeviceAppCard(
  app: InstalledAppInfo,
  schedule: AppSchedule?,
  isMatchingNow: Boolean,
  onTapEdit: () -> Unit,
  onQuickLock: () -> Unit,
  onToggleSchedule: (Boolean) -> Unit,
) {
  val s = LocalAppStrings.current
  Surface(
    onClick = onTapEdit,
    modifier =
      Modifier
        .fillMaxWidth()
        .testTag("device_app_card_${app.packageName}"),
    shape = RoundedCornerShape(18.dp),
    color = MaterialTheme.colorScheme.surface,
    tonalElevation = if (isMatchingNow) 2.dp else 0.dp,
    border =
      BorderStroke(
        width = if (isMatchingNow) 1.5.dp else 1.dp,
        color =
          if (isMatchingNow) StatusSuccess.copy(alpha = 0.7f)
          else MaterialTheme.colorScheme.outlineVariant,
      ),
  ) {
    Column(modifier = Modifier.padding(14.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        RealAppIconBadge(
          packageName = app.packageName,
          appName = app.name,
          size = 46.dp,
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
              text = app.name,
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.onSurface,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.weight(1f, fill = false),
            )
            if (isMatchingNow) {
              Spacer(modifier = Modifier.width(6.dp))
              Surface(shape = RoundedCornerShape(50), color = StatusSuccessBg) {
                Text(
                  text = s.activeBadgeUpper,
                  style = MaterialTheme.typography.labelSmall,
                  fontSize = 9.sp,
                  color = StatusSuccess,
                  fontWeight = FontWeight.Bold,
                  modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                )
              }
            }
          }
          Text(
            text = app.packageName,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        Spacer(modifier = Modifier.width(6.dp))
        Switch(
          checked = schedule?.enabled == true,
          onCheckedChange = onToggleSchedule,
          colors = SwitchDefaults.colors(checkedTrackColor = TealSecondary),
        )
      }

      Spacer(modifier = Modifier.height(10.dp))
      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f))
      Spacer(modifier = Modifier.height(8.dp))

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier.weight(1f).padding(end = 8.dp),
        ) {
          Icon(
            imageVector = Icons.Rounded.Schedule,
            contentDescription = null,
            tint =
              if (schedule?.enabled == true) TealSecondary
              else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(15.dp),
          )
          Spacer(modifier = Modifier.width(5.dp))
          Text(
            text =
              if (schedule != null) "${schedule.formattedRange()} • ${s.formatActiveDays(schedule.activeDays)}"
              else s.notScheduledLabel,
            style = MaterialTheme.typography.labelMedium,
            fontFamily = if (schedule != null) JetBrainsMono else MaterialTheme.typography.labelMedium.fontFamily,
            color =
              if (schedule?.enabled == true) MaterialTheme.colorScheme.onSurface
              else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false),
          )
        }

        TextButton(
          onClick = onQuickLock,
          contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
          modifier = Modifier.testTag("quick_lock_${app.packageName}"),
        ) {
          Icon(
            imageVector = Icons.Rounded.Lock,
            contentDescription = null,
            modifier = Modifier.size(14.dp),
          )
          Spacer(modifier = Modifier.width(4.dp))
          Text(text = s.lockNowBtn, style = MaterialTheme.typography.labelMedium)
        }
      }
    }
  }
}

@Composable
private fun QuickSimulatedClockCard(
  state: FocusUiState,
  onUpdateSimulatedClock: (Boolean, Int, Int, Int) -> Unit,
) {
  val s = LocalAppStrings.current
  val activeApp = state.activeScheduledApp
  Surface(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(18.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
  ) {
    Column(modifier = Modifier.padding(14.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = s.useSimTimeTitle,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Text(
            text =
              if (state.useSimulatedTime) s.useSimTimeOnDesc
              else s.useSimTimeOffDesc(formatTime(state.realHour, state.realMinute)),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        Switch(
          checked = state.useSimulatedTime,
          onCheckedChange = { checked ->
            onUpdateSimulatedClock(
              checked,
              if (checked && !state.useSimulatedTime) state.effectiveHour else state.simulatedHour,
              if (checked && !state.useSimulatedTime) state.effectiveMinute else state.simulatedMinute,
              state.simulatedDayOfWeek,
            )
          },
          colors = SwitchDefaults.colors(checkedTrackColor = TealSecondary),
        )
      }
      AnimatedVisibility(visible = state.useSimulatedTime) {
        Column(modifier = Modifier.padding(top = 8.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text(
              text = s.testHourLabel(formatTime(state.simulatedHour, state.simulatedMinute)),
              fontFamily = JetBrainsMono,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.primary,
            )
            Text(
              text = activeApp?.name ?: s.standbyWord,
              style = MaterialTheme.typography.labelMedium,
              color = if (activeApp != null) StatusSuccess else MaterialTheme.colorScheme.onSurfaceVariant,
              fontWeight = FontWeight.SemiBold,
            )
          }
          Slider(
            value = (state.simulatedHour * 60 + state.simulatedMinute).toFloat(),
            onValueChange = { raw ->
              val total = raw.roundToInt().coerceIn(0, 1439)
              onUpdateSimulatedClock(true, total / 60, total % 60, state.simulatedDayOfWeek)
            },
            valueRange = 0f..1439f,
          )
          LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items((1..7).toList()) { isoDay ->
              val label = s.dayShortNames.getOrElse(isoDay - 1) { "$isoDay" }
              FilterChip(
                selected = state.simulatedDayOfWeek == isoDay,
                onClick = {
                  onUpdateSimulatedClock(true, state.simulatedHour, state.simulatedMinute, isoDay)
                },
                label = { Text(label, style = MaterialTheme.typography.labelSmall) },
              )
            }
          }
        }
      }
      Spacer(modifier = Modifier.height(6.dp))
      ScheduleTimelineBar(
        schedules = state.schedules,
        currentMinutes = state.effectiveHour * 60 + state.effectiveMinute,
      )
    }
  }
}

@Composable
private fun EmptyStateCard(title: String, subtitle: String) {
  Surface(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(18.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
  ) {
    Column(
      modifier = Modifier.padding(24.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Icon(
        imageVector = Icons.Rounded.Schedule,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.size(36.dp),
      )
      Spacer(modifier = Modifier.height(10.dp))
      Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurface,
      )
      Spacer(modifier = Modifier.height(4.dp))
      Text(
        text = subtitle,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}

@Composable
private fun AppScheduleCard(
  schedule: AppSchedule,
  isMatchingNow: Boolean,
  hasOverlap: Boolean,
  onToggle: (Boolean) -> Unit,
  onEdit: () -> Unit,
  onTestTime: () -> Unit,
) {
  val s = LocalAppStrings.current
  val accent =
    if (schedule.isRealApp) TealSecondary
    else appColorFor(schedule.simulatedAppId ?: SimulatedAppId.CALCULATOR)

  Surface(
    onClick = onEdit,
    modifier =
      Modifier
        .fillMaxWidth()
        .testTag("schedule_card_${schedule.scheduleKey}"),
    shape = RoundedCornerShape(20.dp),
    color = MaterialTheme.colorScheme.surface,
    tonalElevation = if (isMatchingNow) 2.dp else 0.dp,
    border =
      BorderStroke(
        width = if (isMatchingNow) 1.5.dp else 1.dp,
        color =
          if (isMatchingNow) StatusSuccess.copy(alpha = 0.65f)
          else MaterialTheme.colorScheme.outlineVariant,
      ),
  ) {
    Column(modifier = Modifier.padding(14.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        ScheduleIconBadge(schedule = schedule, size = 48.dp)
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
              text = schedule.name,
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.onSurface,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.weight(1f, fill = false),
            )
            if (isMatchingNow) {
              Spacer(modifier = Modifier.width(8.dp))
              Surface(shape = RoundedCornerShape(50), color = StatusSuccessBg) {
                Text(
                  text = s.activeBadgeUpper,
                  style = MaterialTheme.typography.labelSmall,
                  color = StatusSuccess,
                  fontWeight = FontWeight.Bold,
                  modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                )
              }
            }
          }
          Text(
            text = schedule.category,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        Switch(
          checked = schedule.enabled,
          onCheckedChange = onToggle,
          colors = SwitchDefaults.colors(checkedTrackColor = accent),
        )
      }

      Spacer(modifier = Modifier.height(10.dp))
      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
      Spacer(modifier = Modifier.height(10.dp))

      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier.weight(1f).padding(end = 8.dp),
        ) {
          Icon(
            imageVector = Icons.Rounded.Schedule,
            contentDescription = null,
            tint = if (schedule.enabled) accent else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(16.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = schedule.formattedRange(),
            fontFamily = JetBrainsMono,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            color =
              if (schedule.enabled) MaterialTheme.colorScheme.onSurface
              else MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = "(${localizedDuration(schedule, s.durationFormat)}) • ${s.formatActiveDays(schedule.activeDays)}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false),
          )
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
          TextButton(
            onClick = onTestTime,
            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
          ) {
            Text(text = s.testTimeBtn, style = MaterialTheme.typography.labelMedium)
          }
          Icon(
            imageVector = Icons.Rounded.Edit,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp),
          )
        }
      }

      if (hasOverlap && schedule.enabled) {
        Spacer(modifier = Modifier.height(6.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(
            imageVector = Icons.Rounded.WarningAmber,
            contentDescription = null,
            tint = StatusWarning,
            modifier = Modifier.size(14.dp),
          )
          Spacer(modifier = Modifier.width(5.dp))
          Text(
            text = s.overlapWarning,
            style = MaterialTheme.typography.bodySmall,
            color = StatusWarning,
          )
        }
      }
    }
  }
}

@Composable
private fun ScheduleTimelineBar(
  schedules: List<AppSchedule>,
  currentMinutes: Int,
) {
  val trackColor = MaterialTheme.colorScheme.surfaceContainerHigh
  val indicatorColor = MaterialTheme.colorScheme.onSurface
  val scheduleColors =
    schedules.associate { s ->
      s.scheduleKey to
        if (s.isRealApp) TealSecondary
        else appColorFor(s.simulatedAppId ?: SimulatedAppId.CALCULATOR)
    }

  Column(modifier = Modifier.fillMaxWidth()) {
    Canvas(
      modifier =
        Modifier
          .fillMaxWidth()
          .height(14.dp)
          .clip(RoundedCornerShape(50)),
    ) {
      drawRoundRect(
        color = trackColor,
        size = size,
        cornerRadius = CornerRadius(size.height / 2f, size.height / 2f),
      )

      schedules.filter { it.enabled }.forEach { s ->
        val color = scheduleColors[s.scheduleKey] ?: Color.Gray
        val total = 1440f
        if (s.startTotalMinutes == s.endTotalMinutes) {
          drawRect(color = color.copy(alpha = 0.85f), size = size)
        } else if (s.startTotalMinutes < s.endTotalMinutes) {
          val x = (s.startTotalMinutes / total) * size.width
          val w = ((s.endTotalMinutes - s.startTotalMinutes) / total) * size.width
          drawRect(
            color = color.copy(alpha = 0.88f),
            topLeft = Offset(x, 0f),
            size = Size(w.coerceAtLeast(3f), size.height),
          )
        } else {
          val x1 = (s.startTotalMinutes / total) * size.width
          drawRect(
            color = color.copy(alpha = 0.88f),
            topLeft = Offset(x1, 0f),
            size = Size((size.width - x1).coerceAtLeast(3f), size.height),
          )
          val w2 = (s.endTotalMinutes / total) * size.width
          drawRect(
            color = color.copy(alpha = 0.88f),
            topLeft = Offset(0f, 0f),
            size = Size(w2.coerceAtLeast(3f), size.height),
          )
        }
      }

      val markerX = (currentMinutes.coerceIn(0, 1439) / 1440f) * size.width
      drawLine(
        color = indicatorColor,
        start = Offset(markerX, 0f),
        end = Offset(markerX, size.height),
        strokeWidth = 5f,
      )
    }

    Spacer(modifier = Modifier.height(4.dp))
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      listOf("00:00", "06:00", "12:00", "18:00", "24:00").forEach { label ->
        Text(
          text = label,
          style = MaterialTheme.typography.labelSmall,
          fontSize = 10.sp,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ScheduleEditorSheet(
  schedule: AppSchedule,
  allSchedules: List<AppSchedule>,
  effectiveHour: Int,
  effectiveMinute: Int,
  onDismiss: () -> Unit,
  onSave: (AppSchedule) -> Unit,
  onDelete: (() -> Unit)?,
  onLockNow: (() -> Unit)?,
) {
  val s = LocalAppStrings.current
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  var startHour by remember(schedule) { mutableIntStateOf(schedule.startHour) }
  var startMinute by remember(schedule) { mutableIntStateOf(schedule.startMinute) }
  var endHour by remember(schedule) { mutableIntStateOf(schedule.endHour) }
  var endMinute by remember(schedule) { mutableIntStateOf(schedule.endMinute) }
  var enabled by remember(schedule) { mutableStateOf(schedule.enabled) }
  var activeDays by remember(schedule) { mutableStateOf(schedule.activeDays) }

  val draft =
    schedule.copy(
      startHour = startHour,
      startMinute = startMinute,
      endHour = endHour,
      endMinute = endMinute,
      enabled = enabled,
      activeDays = activeDays,
    )
  val overlappingApps =
    allSchedules.filter { other -> schedulesOverlap(draft, other) }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    containerColor = MaterialTheme.colorScheme.surface,
  ) {
    Column(
      modifier =
        Modifier
          .fillMaxWidth()
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 20.dp)
          .padding(bottom = 26.dp),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth(),
      ) {
        ScheduleIconBadge(schedule = schedule, size = 48.dp)
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = schedule.name,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text = schedule.packageName,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        Switch(
          checked = enabled,
          onCheckedChange = { enabled = it },
          colors = SwitchDefaults.colors(checkedTrackColor = TealSecondary),
        )
      }

      if (onLockNow != null) {
        Spacer(modifier = Modifier.height(14.dp))
        Button(
          onClick = {
            onSave(draft)
            onLockNow()
          },
          modifier = Modifier.fillMaxWidth().height(48.dp),
          shape = RoundedCornerShape(14.dp),
          colors =
            ButtonDefaults.buttonColors(
              containerColor = TealSecondary,
              contentColor = Color.White,
            ),
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text(text = s.lockThisAppNowBtn)
        }
      }

      Spacer(modifier = Modifier.height(14.dp))

      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilterChip(
          selected = false,
          onClick = {
            startHour = effectiveHour
            startMinute = effectiveMinute
            val endTotal = (effectiveHour * 60 + effectiveMinute + 60) % 1440
            endHour = endTotal / 60
            endMinute = endTotal % 60
            enabled = true
          },
          label = { Text(s.startNowPlusOneHour) },
        )
        FilterChip(
          selected = draft.isAllDay,
          onClick = {
            startHour = 0
            startMinute = 0
            endHour = 23
            endMinute = 59
            enabled = true
          },
          label = { Text(s.allDay) },
        )
      }

      Spacer(modifier = Modifier.height(12.dp))

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        TimeStepperCard(
          label = s.startTimeLabel,
          hour = startHour,
          minute = startMinute,
          onHourChange = { startHour = it },
          onMinuteChange = { startMinute = it },
          modifier = Modifier.weight(1f),
        )
        TimeStepperCard(
          label = s.endTimeLabel,
          hour = endHour,
          minute = endMinute,
          onHourChange = { endHour = it },
          onMinuteChange = { endMinute = it },
          modifier = Modifier.weight(1f),
        )
      }

      Spacer(modifier = Modifier.height(14.dp))

      DayOfWeekSelector(
        selectedDays = activeDays,
        onDaysChange = { activeDays = it },
      )

      Spacer(modifier = Modifier.height(12.dp))

      Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
      ) {
        Row(
          modifier = Modifier.padding(12.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = if (draft.isOvernight) s.overnightLabel else s.totalDurationLabel,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Text(
            text = "${draft.formattedRange()} • ${localizedDuration(draft, s.durationFormat)}",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
          )
        }
      }

      if (overlappingApps.isNotEmpty()) {
        Spacer(modifier = Modifier.height(8.dp))
        Text(
          text = s.overlapDetail(overlappingApps.joinToString { it.name }),
          style = MaterialTheme.typography.bodySmall,
          color = StatusWarning,
        )
      }

      Spacer(modifier = Modifier.height(16.dp))

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        if (onDelete != null && allSchedules.any { it.scheduleKey == schedule.scheduleKey }) {
          IconButton(onClick = onDelete) {
            Icon(
              imageVector = Icons.Rounded.DeleteOutline,
              contentDescription = s.deleteScheduleCd,
              tint = StatusDanger,
            )
          }
        }
        OutlinedButton(
          onClick = onDismiss,
          modifier = Modifier.weight(1f).height(50.dp),
          shape = RoundedCornerShape(14.dp),
        ) {
          Text(s.cancel)
        }
        Button(
          onClick = { onSave(draft) },
          modifier =
            Modifier
              .weight(1.4f)
              .height(50.dp)
              .testTag("save_schedule_button"),
          shape = RoundedCornerShape(14.dp),
        ) {
          Text(s.saveScheduleBtn)
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TimeStepperCard(
  label: String,
  hour: Int,
  minute: Int,
  onHourChange: (Int) -> Unit,
  onMinuteChange: (Int) -> Unit,
  modifier: Modifier = Modifier,
) {
  val s = LocalAppStrings.current
  var showExactPicker by remember { mutableStateOf(false) }

  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(18.dp),
    color = MaterialTheme.colorScheme.surfaceContainerLow,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
  ) {
    Column(
      modifier = Modifier.padding(12.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Spacer(modifier = Modifier.height(6.dp))
      Surface(
        onClick = { showExactPicker = true },
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)),
        modifier = Modifier.testTag("time_picker_badge_${label}"),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Text(
            text = formatTime(hour, minute),
            fontFamily = JetBrainsMono,
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
          )
          Icon(
            imageVector = Icons.Rounded.Edit,
            contentDescription = s.exactTimeDialogTitle,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(16.dp),
          )
        }
      }
      Spacer(modifier = Modifier.height(6.dp))
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
          IconButton(onClick = { onHourChange((hour + 1) % 24) }) {
            Icon(Icons.Rounded.Add, contentDescription = "${s.hourShort} +1")
          }
          Text(s.hourShort, style = MaterialTheme.typography.labelSmall)
          IconButton(onClick = { onHourChange((hour + 23) % 24) }) {
            Icon(Icons.Rounded.Remove, contentDescription = "${s.hourShort} -1")
          }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
          IconButton(onClick = { onMinuteChange((minute + 1) % 60) }) {
            Icon(Icons.Rounded.Add, contentDescription = "${s.minuteShort} +1")
          }
          Text(s.minuteShort, style = MaterialTheme.typography.labelSmall)
          IconButton(onClick = { onMinuteChange((minute + 59) % 60) }) {
            Icon(Icons.Rounded.Remove, contentDescription = "${s.minuteShort} -1")
          }
        }
      }
    }
  }

  if (showExactPicker) {
    var useKeyboardInput by remember { mutableStateOf(true) }
    val pickerState =
      rememberTimePickerState(
        initialHour = hour,
        initialMinute = minute,
        is24Hour = true,
      )
    AlertDialog(
      onDismissRequest = { showExactPicker = false },
      title = {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = "$label • ${s.exactTimeDialogTitle}",
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.weight(1f),
          )
          IconButton(
            onClick = { useKeyboardInput = !useKeyboardInput },
            modifier = Modifier.testTag("toggle_time_input_mode_button"),
          ) {
            Icon(
              imageVector = if (useKeyboardInput) Icons.Rounded.AccessTime else Icons.Rounded.Keyboard,
              contentDescription = s.toggleTimeInputModeCd,
            )
          }
        }
      },
      text = {
        Box(
          modifier = Modifier.fillMaxWidth(),
          contentAlignment = Alignment.Center,
        ) {
          if (useKeyboardInput) {
            TimeInput(state = pickerState)
          } else {
            TimePicker(state = pickerState)
          }
        }
      },
      confirmButton = {
        Button(
          onClick = {
            onHourChange(pickerState.hour)
            onMinuteChange(pickerState.minute)
            showExactPicker = false
          },
          modifier = Modifier.testTag("confirm_exact_time_button"),
        ) {
          Text(s.setTimeBtn)
        }
      },
      dismissButton = {
        TextButton(onClick = { showExactPicker = false }) {
          Text(s.cancel)
        }
      },
    )
  }
}

@Composable
private fun SystemAndSimulationTabContent(
  state: FocusUiState,
  onUpdateSimulatedClock: (Boolean, Int, Int, Int) -> Unit,
  onSetCountdownMinutes: (Int) -> Unit,
  onSetAutoSwitchApps: (Boolean) -> Unit,
  onSetPreKioskEnabled: (Boolean) -> Unit,
  onRefreshPermissions: () -> Unit,
  onTestNotification: () -> Unit,
  onActivateKiosk: () -> Unit,
  onReopenOnboarding: () -> Unit,
  onChangeLanguage: (AppLanguage) -> Unit,
  onOpenChangePin: () -> Unit,
  onGenerateRecoveryCode: () -> Unit,
  onLockAdmin: () -> Unit,
  onExitToPhoneHome: () -> Unit,
  onOpenResetDialog: () -> Unit,
) {
  val s = LocalAppStrings.current
  LazyColumn(
    modifier =
      Modifier
        .fillMaxSize()
        .widthIn(max = 640.dp),
    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    item {
      Text(
        text = s.tabSettingsSystem,
        style = MaterialTheme.typography.headlineMedium,
        color = MaterialTheme.colorScheme.onSurface,
      )
      Text(
        text = s.systemTabSubtitle,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }

    // Language Switcher Card (Tetun <-> Indonesia)
    item {
      Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
      ) {
        Column(modifier = Modifier.padding(16.dp)) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
              imageVector = Icons.Rounded.Language,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.secondary,
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
              text = s.languageCardTitle,
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.onSurface,
            )
          }
          Spacer(modifier = Modifier.height(4.dp))
          Text(
            text = s.languageCardDesc,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Spacer(modifier = Modifier.height(12.dp))
          Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            AppLanguage.entries.forEach { lang ->
              val selected = state.language == lang
              Surface(
                onClick = { onChangeLanguage(lang) },
                modifier =
                  Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("settings_language_${lang.code}"),
                shape = RoundedCornerShape(14.dp),
                color =
                  if (selected) MaterialTheme.colorScheme.secondary
                  else MaterialTheme.colorScheme.surfaceContainerLow,
                border =
                  BorderStroke(
                    width = if (selected) 0.dp else 1.dp,
                    color = MaterialTheme.colorScheme.outlineVariant,
                  ),
              ) {
                Row(
                  modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                  Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                      shape = RoundedCornerShape(8.dp),
                      color =
                        if (selected) Color.White.copy(alpha = 0.22f)
                        else MaterialTheme.colorScheme.primaryContainer,
                    ) {
                      Text(
                        text = lang.badge,
                        fontFamily = JetBrainsMono,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (selected) Color.White else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                      )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                      text = lang.displayName,
                      style = MaterialTheme.typography.labelLarge,
                      color =
                        if (selected) Color.White
                        else MaterialTheme.colorScheme.onSurface,
                      fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                  }
                  if (selected) {
                    Icon(
                      imageVector = Icons.Rounded.CheckCircle,
                      contentDescription = null,
                      tint = Color.White,
                      modifier = Modifier.size(18.dp),
                    )
                  }
                }
              }
            }
          }
        }
      }
    }

    item {
      Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
      ) {
        Column(modifier = Modifier.padding(16.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(
                imageVector = Icons.Rounded.VerifiedUser,
                contentDescription = null,
                tint = if (state.permissions.accessibilityGranted) StatusSuccess else StatusWarning,
              )
              Spacer(modifier = Modifier.width(10.dp))
              Text(
                text = s.homeProtectionTitle,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
              )
            }
            Text(
              text = if (state.permissions.accessibilityGranted) s.active else "${state.permissions.grantedCount}/2",
              fontFamily = JetBrainsMono,
              fontWeight = FontWeight.Bold,
              color = if (state.permissions.accessibilityGranted) StatusSuccess else StatusWarning,
            )
          }
          Spacer(modifier = Modifier.height(10.dp))
          StatusBulletRow(s.permAccessibilityLabel, state.permissions.accessibilityGranted)
          StatusBulletRow("${s.permOverlayLabel} (${s.optionalWord})", state.permissions.overlayGranted)
          Spacer(modifier = Modifier.height(12.dp))
          Button(
            onClick = onReopenOnboarding,
            modifier =
              Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("reopen_onboarding_button"),
            shape = RoundedCornerShape(14.dp),
          ) {
            Text(s.managePermsBtn)
          }
        }
      }
    }

    item {
      AppSwitchModeCard(
        autoSwitchApps = state.autoSwitchApps,
        onSetAutoSwitchApps = onSetAutoSwitchApps,
      )
    }

    item {
      AlertsAndNotificationsCard(
        countdownWarningMinutes = state.countdownWarningMinutes,
        preKioskNotificationEnabled = state.preKioskNotificationEnabled,
        hasNotificationPermission = state.hasNotificationPermission,
        onSetCountdownMinutes = onSetCountdownMinutes,
        onSetPreKioskEnabled = onSetPreKioskEnabled,
        onPermissionResult = onRefreshPermissions,
        onTestNotification = onTestNotification,
      )
    }

    item {
      val previewApp =
        resolveActiveSchedule(
          state.schedules,
          state.simulatedHour,
          state.simulatedMinute,
          state.simulatedDayOfWeek,
        )
      Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
      ) {
        Column(modifier = Modifier.padding(16.dp)) {
          Text(
            text = s.simLabTitle,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Spacer(modifier = Modifier.height(12.dp))
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              IconButton(
                onClick = {
                  val total = ((state.simulatedHour * 60 + state.simulatedMinute) + 1439) % 1440
                  onUpdateSimulatedClock(true, total / 60, total % 60, state.simulatedDayOfWeek)
                },
                modifier = Modifier.testTag("sim_time_minus_1m_button"),
              ) {
                Icon(Icons.Rounded.Remove, contentDescription = "-1 ${s.minuteShort}")
              }
              Text(
                text = formatTime(state.simulatedHour, state.simulatedMinute),
                fontFamily = JetBrainsMono,
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
              )
              IconButton(
                onClick = {
                  val total = ((state.simulatedHour * 60 + state.simulatedMinute) + 1) % 1440
                  onUpdateSimulatedClock(true, total / 60, total % 60, state.simulatedDayOfWeek)
                },
                modifier = Modifier.testTag("sim_time_plus_1m_button"),
              ) {
                Icon(Icons.Rounded.Add, contentDescription = "+1 ${s.minuteShort}")
              }
            }
            Surface(
              shape = RoundedCornerShape(50),
              color =
                if (previewApp != null) StatusSuccessBg
                else MaterialTheme.colorScheme.surfaceContainerHigh,
            ) {
              Text(
                text = previewApp?.name ?: s.standbyWord,
                style = MaterialTheme.typography.labelMedium,
                color =
                  if (previewApp != null) StatusSuccess
                  else MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
              )
            }
          }
          Slider(
            value = (state.simulatedHour * 60 + state.simulatedMinute).toFloat(),
            onValueChange = { raw ->
              val total = raw.roundToInt().coerceIn(0, 1439)
              onUpdateSimulatedClock(true, total / 60, total % 60, state.simulatedDayOfWeek)
            },
            valueRange = 0f..1439f,
          )
          Spacer(modifier = Modifier.height(4.dp))
          LazyRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            items((1..7).toList()) { isoDay ->
              val label = s.dayShortNames.getOrElse(isoDay - 1) { "$isoDay" }
              FilterChip(
                selected = state.simulatedDayOfWeek == isoDay,
                onClick = {
                  onUpdateSimulatedClock(true, state.simulatedHour, state.simulatedMinute, isoDay)
                },
                label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                modifier = Modifier.testTag("sim_lab_day_$isoDay"),
              )
            }
          }
          Spacer(modifier = Modifier.height(4.dp))
          LazyRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            items(listOf(9 to 0, 11 to 0, 14 to 0, 16 to 0, 20 to 0)) { (h, m) ->
              FilterChip(
                selected = state.useSimulatedTime && state.simulatedHour == h && state.simulatedMinute == m,
                onClick = { onUpdateSimulatedClock(true, h, m, state.simulatedDayOfWeek) },
                label = { Text(formatTime(h, m), style = MaterialTheme.typography.labelSmall) },
              )
            }
          }
          Spacer(modifier = Modifier.height(10.dp))
          OutlinedButton(
            onClick = onActivateKiosk,
            modifier = Modifier.fillMaxWidth().height(48.dp),
            shape = RoundedCornerShape(14.dp),
          ) {
            Icon(Icons.Rounded.PlayArrow, contentDescription = null)
            Spacer(modifier = Modifier.width(6.dp))
            Text(s.testKioskAtSimBtn)
          }
        }
      }
    }

    item {
      Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
      ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Text(
            text = s.adminSecurityTitle,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
          )
          OutlinedButton(
            onClick = onOpenChangePin,
            modifier = Modifier.fillMaxWidth().height(48.dp),
            shape = RoundedCornerShape(14.dp),
          ) {
            Icon(Icons.Rounded.Key, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(s.changePinBtn(state.savedPinLength))
          }
          Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
          ) {
            Column(
              modifier = Modifier.padding(14.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(
                  text = s.recoveryCardTitle,
                  style = MaterialTheme.typography.titleSmall,
                  color = MaterialTheme.colorScheme.onSurface,
                )
                Surface(
                  shape = RoundedCornerShape(50),
                  color = if (state.hasRecoveryCode) StatusSuccessBg else StatusWarningBg,
                ) {
                  Text(
                    text = if (state.hasRecoveryCode) s.recoveryStatusActive else s.recoveryStatusMissing,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (state.hasRecoveryCode) StatusSuccess else StatusWarning,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                  )
                }
              }
              Text(
                text = if (state.hasRecoveryCode) s.recoveryCardDescActive else s.recoveryCardDescEmpty,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              OutlinedButton(
                onClick = onGenerateRecoveryCode,
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("manage_recovery_code_button"),
                shape = RoundedCornerShape(12.dp),
              ) {
                Icon(Icons.Rounded.Key, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                  text = if (state.hasRecoveryCode) s.recoveryRegenerateBtn else s.recoveryCreateBtn,
                )
              }
            }
          }
          OutlinedButton(
            onClick = onLockAdmin,
            modifier = Modifier.fillMaxWidth().height(48.dp),
            shape = RoundedCornerShape(14.dp),
          ) {
            Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(s.lockAdminNowBtn)
          }
          OutlinedButton(
            onClick = onExitToPhoneHome,
            modifier =
              Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("exit_to_phone_home_button"),
            shape = RoundedCornerShape(14.dp),
          ) {
            Icon(Icons.Rounded.Home, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(s.exitToPhoneHomeBtn)
          }
          Button(
            onClick = onOpenResetDialog,
            modifier = Modifier.fillMaxWidth().height(48.dp),
            shape = RoundedCornerShape(14.dp),
            colors =
              ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.errorContainer,
                contentColor = MaterialTheme.colorScheme.error,
              ),
          ) {
            Icon(Icons.Rounded.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(s.resetAllBtn)
          }
        }
      }
    }

    item { Spacer(modifier = Modifier.height(12.dp)) }
  }
}

@Composable
private fun StatusBulletRow(label: String, active: Boolean) {
  val s = LocalAppStrings.current
  Row(
    modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Row(verticalAlignment = Alignment.CenterVertically) {
      Icon(
        imageVector = if (active) Icons.Rounded.CheckCircle else Icons.Rounded.WarningAmber,
        contentDescription = null,
        tint = if (active) StatusSuccess else StatusWarning,
        modifier = Modifier.size(16.dp),
      )
      Spacer(modifier = Modifier.width(5.dp))
      Text(
        text = if (active) s.active else s.notActive,
        style = MaterialTheme.typography.labelMedium,
        color = if (active) StatusSuccess else StatusWarning,
        fontWeight = FontWeight.SemiBold,
      )
    }
  }
}
