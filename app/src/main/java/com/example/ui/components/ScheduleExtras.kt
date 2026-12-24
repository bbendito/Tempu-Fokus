package com.example.ui.components

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Work
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.ALL_DAYS
import com.example.model.FocusProfile
import com.example.model.WEEKDAYS
import com.example.model.WEEKEND
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusSuccessBg
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.StatusWarningBg
import com.example.ui.theme.TealSecondary

fun profileIconFor(iconKey: String): ImageVector =
  when (iconKey) {
    "school" -> Icons.Rounded.School
    "work" -> Icons.Rounded.Work
    "study" -> Icons.Rounded.AutoStories
    else -> Icons.Rounded.Bookmark
  }

@Composable
fun DayOfWeekSelector(
  selectedDays: Set<Int>,
  onDaysChange: (Set<Int>) -> Unit,
  modifier: Modifier = Modifier,
) {
  val s = LocalAppStrings.current
  val current = if (selectedDays.isEmpty()) ALL_DAYS else selectedDays

  Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
    Text(
      text = s.activeDaysLabel,
      style = MaterialTheme.typography.labelMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      FilterChip(
        selected = current == ALL_DAYS,
        onClick = { onDaysChange(ALL_DAYS) },
        label = { Text(s.presetEveryDay, maxLines = 1, fontSize = 11.sp) },
        modifier = Modifier.weight(1f).testTag("days_preset_everyday"),
      )
      FilterChip(
        selected = current == WEEKDAYS,
        onClick = { onDaysChange(WEEKDAYS) },
        label = { Text(s.presetWeekdays, maxLines = 1, fontSize = 11.sp) },
        modifier = Modifier.weight(1f).testTag("days_preset_weekdays"),
      )
      FilterChip(
        selected = current == WEEKEND,
        onClick = { onDaysChange(WEEKEND) },
        label = { Text(s.presetWeekend, maxLines = 1, fontSize = 11.sp) },
        modifier = Modifier.weight(1f).testTag("days_preset_weekend"),
      )
    }

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      (1..7).forEach { isoDay ->
        val isSelected = isoDay in current
        val dayLabel = s.dayShortNames.getOrElse(isoDay - 1) { "$isoDay" }
        Box(
          modifier =
            Modifier
              .minimumInteractiveComponentSize()
              .size(40.dp)
              .clip(CircleShape)
              .background(
                if (isSelected) TealSecondary
                else MaterialTheme.colorScheme.surfaceContainerHigh,
              )
              .clickable(role = Role.Checkbox) {
                val next =
                  if (isSelected) {
                    if (current.size > 1) current - isoDay else current
                  } else {
                    current + isoDay
                  }
                onDaysChange(next)
              }
              .semantics { contentDescription = dayLabel }
              .testTag("day_chip_$isoDay"),
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text = dayLabel.take(2),
            style = MaterialTheme.typography.labelSmall,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    }
  }
}

@Composable
fun QuickProfilesSection(
  profiles: List<FocusProfile>,
  activeProfileId: String?,
  onActivateProfile: (FocusProfile) -> Unit,
  onDeleteProfile: (FocusProfile) -> Unit,
  onOpenCreateProfile: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val s = LocalAppStrings.current

  Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = s.quickProfilesTitle,
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
          text = s.quickProfilesHint,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      TextButton(
        onClick = onOpenCreateProfile,
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
        modifier = Modifier.testTag("create_profile_button"),
      ) {
        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
        Spacer(modifier = Modifier.width(4.dp))
        Text(s.newProfileBtn, style = MaterialTheme.typography.labelMedium)
      }
    }

    LazyRow(
      horizontalArrangement = Arrangement.spacedBy(10.dp),
      contentPadding = PaddingValues(end = 4.dp),
    ) {
      items(profiles, key = { it.id }) { profile ->
        val isActive = profile.id == activeProfileId
        val displayName = s.profileDisplayName(profile)
        val firstSchedule = profile.schedules.firstOrNull()
        val scheduleHint =
          if (firstSchedule != null) s.formatActiveDays(firstSchedule.activeDays)
          else s.profileAppCountFormat(0)

        Surface(
          onClick = { onActivateProfile(profile) },
          shape = RoundedCornerShape(16.dp),
          color =
            if (isActive) TealSecondary.copy(alpha = 0.14f)
            else MaterialTheme.colorScheme.surface,
          border =
            BorderStroke(
              width = if (isActive) 1.5.dp else 1.dp,
              color =
                if (isActive) TealSecondary
                else MaterialTheme.colorScheme.outlineVariant,
            ),
          modifier =
            Modifier
              .width(156.dp)
              .heightIn(min = 84.dp)
              .testTag("profile_card_${profile.id}"),
        ) {
          Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Box(
                modifier =
                  Modifier
                    .size(32.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(
                      if (isActive) TealSecondary
                      else MaterialTheme.colorScheme.primaryContainer,
                    ),
                contentAlignment = Alignment.Center,
              ) {
                Icon(
                  imageVector = profileIconFor(profile.iconKey),
                  contentDescription = null,
                  tint = if (isActive) Color.White else MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(18.dp),
                )
              }
              if (isActive) {
                Icon(
                  imageVector = Icons.Rounded.CheckCircle,
                  contentDescription = s.active,
                  tint = TealSecondary,
                  modifier = Modifier.size(18.dp),
                )
              } else if (!profile.isBuiltIn) {
                IconButton(
                  onClick = { onDeleteProfile(profile) },
                  modifier = Modifier.testTag("delete_profile_${profile.id}"),
                ) {
                  Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = s.deleteProfileCd,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                  )
                }
              }
            }
            Text(
              text = displayName,
              style = MaterialTheme.typography.labelLarge,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onSurface,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Text(
              text = "${s.profileAppCountFormat(profile.schedules.size)} • $scheduleHint",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
      }
    }
  }
}

@Composable
fun CreateProfileDialog(
  enabledCount: Int,
  onDismiss: () -> Unit,
  onSave: (name: String, iconKey: String) -> Unit,
) {
  val s = LocalAppStrings.current
  var name by remember { mutableStateOf("") }
  var selectedIcon by remember { mutableStateOf("study") }
  val iconOptions = listOf("school", "work", "study", "custom")

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(s.createProfileDialogTitle) },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
          text =
            if (enabledCount > 0) s.createProfileDialogDesc
            else s.noEnabledAppsForProfileHint,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        OutlinedTextField(
          value = name,
          onValueChange = { if (it.length <= 28) name = it },
          label = { Text(s.createProfileNameLabel) },
          placeholder = { Text(s.createProfileNamePlaceholder) },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("new_profile_name_input"),
        )
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          iconOptions.forEach { key ->
            val selected = selectedIcon == key
            FilterChip(
              selected = selected,
              onClick = { selectedIcon = key },
              label = {
                Icon(
                  imageVector = profileIconFor(key),
                  contentDescription = key,
                  modifier = Modifier.size(18.dp),
                )
              },
              colors =
                FilterChipDefaults.filterChipColors(
                  selectedContainerColor = TealSecondary,
                  selectedLabelColor = Color.White,
                ),
            )
          }
        }
      }
    },
    confirmButton = {
      Button(
        onClick = { onSave(name, selectedIcon) },
        enabled = name.trim().isNotEmpty() && enabledCount > 0,
        modifier = Modifier.testTag("confirm_save_profile_button"),
      ) {
        Text(s.saveProfileBtn)
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text(s.cancel)
      }
    },
  )
}

@Composable
fun AlertsAndNotificationsCard(
  countdownWarningMinutes: Int,
  preKioskNotificationEnabled: Boolean,
  hasNotificationPermission: Boolean,
  onSetCountdownMinutes: (Int) -> Unit,
  onSetPreKioskEnabled: (Boolean) -> Unit,
  onPermissionResult: () -> Unit,
  onTestNotification: () -> Unit,
) {
  val s = LocalAppStrings.current
  val notifPermissionLauncher =
    rememberLauncherForActivityResult(
      contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
      onPermissionResult()
      if (granted) {
        onSetPreKioskEnabled(true)
      }
    }

  Surface(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(20.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
  ) {
    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
          imageVector = Icons.Rounded.NotificationsActive,
          contentDescription = null,
          tint = TealSecondary,
        )
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = s.alertsCardTitle,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Text(
            text = s.alertsCardDesc,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(
            imageVector = Icons.Rounded.Timer,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(16.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = s.countdownWarningLabel,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
          )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          listOf(0, 1).forEach { mins ->
            FilterChip(
              selected = countdownWarningMinutes == mins,
              onClick = { onSetCountdownMinutes(mins) },
              label = {
                Text(if (mins == 0) s.countdownOff else s.countdownMinFormat(mins))
              },
              colors =
                FilterChipDefaults.filterChipColors(
                  selectedContainerColor = TealSecondary,
                  selectedLabelColor = Color.White,
                ),
              modifier = Modifier.testTag("countdown_warning_chip_$mins"),
            )
          }
        }
      }

      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = s.preKioskNotifTitle,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Text(
            text = s.preKioskNotifDesc,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Switch(
          checked = preKioskNotificationEnabled,
          onCheckedChange = { checked ->
            if (checked && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotificationPermission) {
              notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            } else {
              onSetPreKioskEnabled(checked)
            }
          },
          colors = SwitchDefaults.colors(checkedTrackColor = TealSecondary),
          modifier = Modifier.testTag("pre_kiosk_notif_switch"),
        )
      }

      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotificationPermission) {
        Surface(
          shape = RoundedCornerShape(12.dp),
          color = StatusWarningBg,
          border = BorderStroke(1.dp, StatusWarning.copy(alpha = 0.4f)),
        ) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Text(
              text = s.notifPermissionMissingHint,
              style = MaterialTheme.typography.bodySmall,
              color = Color(0xFF92400E),
            )
            Button(
              onClick = { notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) },
              modifier = Modifier.fillMaxWidth().height(48.dp).testTag("request_notif_perm_button"),
              shape = RoundedCornerShape(12.dp),
            ) {
              Text(s.enableNotifPermBtn)
            }
          }
        }
      } else if (preKioskNotificationEnabled) {
        OutlinedButton(
          onClick = onTestNotification,
          modifier = Modifier.fillMaxWidth().height(48.dp).testTag("test_pre_kiosk_notif_button"),
          shape = RoundedCornerShape(14.dp),
        ) {
          Icon(
            imageVector = Icons.Rounded.NotificationsActive,
            contentDescription = null,
            tint = StatusSuccess,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text(s.testNotificationBtn)
        }
      }
    }
  }
}

@Composable
fun AppSwitchModeCard(
  autoSwitchApps: Boolean,
  onSetAutoSwitchApps: (Boolean) -> Unit,
) {
  val s = LocalAppStrings.current

  Surface(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(20.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
  ) {
    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
          imageVector = Icons.Rounded.SwapHoriz,
          contentDescription = null,
          tint = TealSecondary,
        )
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = s.appSwitchModeTitle,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Text(
            text = s.appSwitchModeDesc,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        FilterChip(
          selected = autoSwitchApps,
          onClick = { onSetAutoSwitchApps(true) },
          leadingIcon = {
            Icon(
              imageVector = Icons.Rounded.SwapHoriz,
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )
          },
          label = { Text(s.appSwitchAutoLabel, maxLines = 1) },
          colors =
            FilterChipDefaults.filterChipColors(
              selectedContainerColor = TealSecondary,
              selectedLabelColor = Color.White,
              selectedLeadingIconColor = Color.White,
            ),
          modifier = Modifier.weight(1f).testTag("app_switch_auto_chip"),
        )
        FilterChip(
          selected = !autoSwitchApps,
          onClick = { onSetAutoSwitchApps(false) },
          leadingIcon = {
            Icon(
              imageVector = Icons.Rounded.TouchApp,
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )
          },
          label = { Text(s.appSwitchManualLabel, maxLines = 1) },
          colors =
            FilterChipDefaults.filterChipColors(
              selectedContainerColor = TealSecondary,
              selectedLabelColor = Color.White,
              selectedLeadingIconColor = Color.White,
            ),
          modifier = Modifier.weight(1f).testTag("app_switch_manual_chip"),
        )
      }

      Text(
        text = if (autoSwitchApps) s.appSwitchAutoHint else s.appSwitchManualHint,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}
