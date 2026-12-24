package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AppSchedule
import com.example.model.FocusUiState
import com.example.model.PermissionState
import com.example.model.SimulatedAppId
import com.example.model.formatCountdownSeconds
import com.example.model.formatTime
import com.example.ui.components.PasscodeUnlockDialog
import com.example.ui.components.RealAppIconBadge
import com.example.ui.components.appColorFor
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.screens.kioskapps.SimulatedBrowserApp
import com.example.ui.screens.kioskapps.SimulatedCalculatorApp
import com.example.ui.screens.kioskapps.SimulatedCameraApp
import com.example.ui.screens.kioskapps.SimulatedNotesApp
import com.example.ui.screens.kioskapps.SimulatedStandbyScreen
import com.example.ui.screens.kioskapps.SimulatedWhatsAppApp
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.TealSecondary

@Composable
fun KioskSimulationScreen(
  state: FocusUiState,
  onSecretHeaderTap: () -> Unit,
  onBackBlocked: () -> Unit,
  onRelaunchRealApp: () -> Boolean,
  onDismissPasscodeDialog: () -> Unit,
  onVerifyUnlockPin: (String) -> Boolean,
  onForgotPin: () -> Unit,
  onAddNote: (String, String) -> Unit,
  onDeleteNote: (String) -> Unit,
) {
  val s = LocalAppStrings.current
  val haptic = LocalHapticFeedback.current
  val activeApp = state.activeScheduledApp
  val headerAccent =
    when {
      activeApp == null -> NavyPrimary
      activeApp.isRealApp -> TealSecondary
      else -> appColorFor(activeApp.simulatedAppId ?: SimulatedAppId.CALCULATOR)
    }

  BackHandler(enabled = true) {
    onBackBlocked()
  }

  Column(
    modifier =
      Modifier
        .fillMaxSize()
        .background(MaterialTheme.colorScheme.background)
        .windowInsetsPadding(WindowInsets.safeDrawing),
  ) {
    Surface(
      modifier =
        Modifier
          .fillMaxWidth()
          .clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
          ) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onSecretHeaderTap()
          }
          .testTag("kiosk_secret_header"),
      color = NavyPrimary,
      shadowElevation = 2.dp,
    ) {
      Row(
        modifier =
          Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier.weight(1f),
        ) {
          Box(
            modifier =
              Modifier
                .size(28.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(headerAccent),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = Icons.Rounded.Shield,
              contentDescription = s.appName,
              tint = Color.White,
              modifier = Modifier.size(16.dp),
            )
          }
          Spacer(modifier = Modifier.width(10.dp))
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = activeApp?.name ?: s.appName,
              style = MaterialTheme.typography.titleSmall,
              color = Color.White,
              fontWeight = FontWeight.Bold,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Text(
              text =
                if (activeApp != null) "${s.focusModePrefix} • ${activeApp.formattedRange()}"
                else s.singleAppLockedSubtitle,
              style = MaterialTheme.typography.labelSmall,
              fontSize = 10.sp,
              color = Color.White.copy(alpha = 0.72f),
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
          Text(
            text = formatTime(state.effectiveHour, state.effectiveMinute),
            fontFamily = JetBrainsMono,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            color = Color.White,
          )
          Spacer(modifier = Modifier.width(8.dp))
          Icon(
            imageVector = Icons.Rounded.Lock,
            contentDescription = null,
            tint = Color(0xFF5EEAD4),
            modifier = Modifier.size(16.dp),
          )
        }
      }
    }

    Box(
      modifier =
        Modifier
          .weight(1f)
          .fillMaxWidth(),
    ) {
      when {
        activeApp == null -> {
          SimulatedStandbyScreen(
            clockLabel = formatTime(state.effectiveHour, state.effectiveMinute),
            isSimulatedTime = state.useSimulatedTime,
            nextApp = state.nextScheduledApp,
          )
        }
        activeApp.isRealApp -> {
          RealAppLockedGuardScreen(
            schedule = activeApp,
            permissions = state.permissions,
            onOpenApp = onRelaunchRealApp,
          )
        }
        else -> {
          when (activeApp.simulatedAppId ?: SimulatedAppId.CALCULATOR) {
            SimulatedAppId.CALCULATOR -> SimulatedCalculatorApp()
            SimulatedAppId.BROWSER -> SimulatedBrowserApp()
            SimulatedAppId.CAMERA -> SimulatedCameraApp()
            SimulatedAppId.WHATSAPP -> SimulatedWhatsAppApp(
              currentTimeLabel = formatTime(state.effectiveHour, state.effectiveMinute),
            )
            SimulatedAppId.NOTES -> SimulatedNotesApp(
              notes = state.notes,
              onAddNote = onAddNote,
              onDeleteNote = onDeleteNote,
            )
          }
        }
      }

      val transitionWarning = state.activeTransitionWarning
      androidx.compose.animation.AnimatedVisibility(
        visible = transitionWarning != null && state.kioskBannerMessage == null,
        enter = fadeIn() + slideInVertically { -it },
        exit = fadeOut() + slideOutVertically { -it },
        modifier =
          Modifier
            .align(Alignment.TopCenter)
            .padding(top = 12.dp, start = 16.dp, end = 16.dp),
      ) {
        if (transitionWarning != null) {
          val countdownText = formatCountdownSeconds(transitionWarning.remainingSeconds)
          val bannerText =
            if (transitionWarning.nextAppName != null) {
              s.transitionSwitchingBanner(
                countdownText,
                transitionWarning.currentAppName,
                transitionWarning.nextAppName,
              )
            } else {
              s.transitionEndingBanner(countdownText, transitionWarning.currentAppName)
            }
          Surface(
            shape = RoundedCornerShape(50),
            color = Color(0xFF92400E).copy(alpha = 0.95f),
            border = BorderStroke(1.dp, Color(0xFFFCD34D)),
            shadowElevation = 6.dp,
            modifier = Modifier.testTag("kiosk_transition_warning_banner"),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Icon(
                imageVector = Icons.Rounded.Timer,
                contentDescription = null,
                tint = Color(0xFFFDE68A),
                modifier = Modifier.size(16.dp),
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = bannerText,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        }
      }

      androidx.compose.animation.AnimatedVisibility(
        visible = state.kioskBannerMessage != null,
        enter = fadeIn() + slideInVertically { -it },
        exit = fadeOut() + slideOutVertically { -it },
        modifier =
          Modifier
            .align(Alignment.TopCenter)
            .padding(top = 12.dp, start = 16.dp, end = 16.dp),
      ) {
        Surface(
          shape = RoundedCornerShape(50),
          color = Color(0xFF0F172A).copy(alpha = 0.92f),
          shadowElevation = 6.dp,
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Box(
              modifier =
                Modifier
                  .size(8.dp)
                  .clip(CircleShape)
                  .background(Color(0xFF2DD4BF)),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = state.kioskBannerMessage.orEmpty(),
              style = MaterialTheme.typography.labelMedium,
              color = Color.White,
            )
          }
        }
      }
    }

    Box(
      modifier =
        Modifier
          .fillMaxWidth()
          .background(Color(0xFF0F172A))
          .navigationBarsPadding()
          .padding(vertical = 8.dp),
      contentAlignment = Alignment.Center,
    ) {
      Box(
        modifier =
          Modifier
            .width(104.dp)
            .height(4.dp)
            .clip(RoundedCornerShape(50))
            .background(Color.White.copy(alpha = 0.28f)),
      )
    }
  }

  if (state.showKioskPasscodeDialog) {
    PasscodeUnlockDialog(
      title = s.unlockKioskDialogTitle,
      subtitle = s.unlockKioskDialogSubtitle,
      expectedLength = state.savedPinLength,
      badgeText = s.adminUnlockBadge,
      onVerify = onVerifyUnlockPin,
      onDismiss = onDismissPasscodeDialog,
      onForgotPin = onForgotPin,
    )
  }
}

@Composable
private fun RealAppLockedGuardScreen(
  schedule: AppSchedule,
  permissions: PermissionState,
  onOpenApp: () -> Boolean,
) {
  val s = LocalAppStrings.current
  var launchFailed by remember(schedule.packageName) { mutableStateOf(false) }

  Column(
    modifier =
      Modifier
        .fillMaxSize()
        .background(MaterialTheme.colorScheme.background)
        .verticalScroll(rememberScrollState())
        .padding(24.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.Center,
  ) {
    RealAppIconBadge(
      packageName = schedule.packageName,
      appName = schedule.name,
      size = 84.dp,
    )
    Spacer(modifier = Modifier.height(18.dp))

    Text(
      text = s.realAppLockedTitle(schedule.name),
      style = MaterialTheme.typography.headlineMedium,
      color = MaterialTheme.colorScheme.onSurface,
      textAlign = TextAlign.Center,
    )
    Spacer(modifier = Modifier.height(6.dp))
    Text(
      text = s.realAppLockedDesc(schedule.formattedRange()),
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      textAlign = TextAlign.Center,
    )

    Spacer(modifier = Modifier.height(22.dp))

    Button(
      onClick = { launchFailed = !onOpenApp() },
      modifier =
        Modifier
          .fillMaxWidth()
          .height(54.dp)
          .testTag("relaunch_locked_app_button"),
      shape = RoundedCornerShape(16.dp),
      colors =
        ButtonDefaults.buttonColors(
          containerColor = TealSecondary,
          contentColor = Color.White,
        ),
    ) {
      Icon(
        imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
        contentDescription = null,
        modifier = Modifier.size(20.dp),
      )
      Spacer(modifier = Modifier.width(8.dp))
      Text(
        text = s.reopenLockedAppBtn(schedule.name),
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.Bold,
      )
    }

    if (launchFailed) {
      Spacer(modifier = Modifier.height(10.dp))
      Text(
        text = s.appLaunchFailedHint,
        style = MaterialTheme.typography.bodySmall,
        color = StatusWarning,
        textAlign = TextAlign.Center,
      )
    }

    Spacer(modifier = Modifier.height(22.dp))

    Surface(
      modifier = Modifier.fillMaxWidth(),
      shape = RoundedCornerShape(18.dp),
      color = MaterialTheme.colorScheme.surface,
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
      Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
          text = s.homeLockStatusTitle,
          style = MaterialTheme.typography.titleSmall,
          color = MaterialTheme.colorScheme.onSurface,
        )
        GuardStatusRow(label = s.permAccessibilityLabel, active = permissions.accessibilityGranted)
        GuardStatusRow(label = s.blockShadeRecentsRowLabel, active = permissions.accessibilityGranted)
        GuardStatusRow(
          label = s.floatingPillRowLabel,
          active = permissions.accessibilityGranted || permissions.overlayGranted,
        )
      }
    }

    Spacer(modifier = Modifier.height(16.dp))
    Text(
      text = s.adminUnlockFooterHint,
      style = MaterialTheme.typography.bodySmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      textAlign = TextAlign.Center,
    )
  }
}

@Composable
private fun GuardStatusRow(label: String, active: Boolean) {
  val s = LocalAppStrings.current
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.bodySmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      modifier = Modifier.weight(1f),
    )
    Spacer(modifier = Modifier.width(8.dp))
    Row(verticalAlignment = Alignment.CenterVertically) {
      Icon(
        imageVector = if (active) Icons.Rounded.CheckCircle else Icons.Rounded.WarningAmber,
        contentDescription = null,
        tint = if (active) StatusSuccess else StatusWarning,
        modifier = Modifier.size(16.dp),
      )
      Spacer(modifier = Modifier.width(4.dp))
      Text(
        text = if (active) s.guardActiveShort else s.guardPendingShort,
        style = MaterialTheme.typography.labelSmall,
        color = if (active) StatusSuccess else StatusWarning,
        fontWeight = FontWeight.Bold,
      )
    }
  }
}
