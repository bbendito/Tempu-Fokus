package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Policy
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.model.PermissionKind
import com.example.model.PermissionState
import com.example.ui.components.permissionIconFor
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusSuccessBg
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.StatusWarningBg

@Composable
fun PermissionsOnboardingScreen(
  permissions: PermissionState,
  activeDisclosure: PermissionKind?,
  onOpenDisclosure: (PermissionKind?) -> Unit,
  onOpenSystemSettings: (PermissionKind) -> Unit,
  onRefreshPermissions: () -> Unit,
  onContinueToAdmin: () -> Unit,
) {
  val s = LocalAppStrings.current
  val progress by
    animateFloatAsState(
      targetValue = if (permissions.accessibilityGranted) 1f else permissions.grantedCount / 2f,
      label = "permProgress",
    )

  Box(
    modifier =
      Modifier
        .fillMaxSize()
        .background(MaterialTheme.colorScheme.background)
        .windowInsetsPadding(WindowInsets.safeDrawing),
    contentAlignment = Alignment.TopCenter,
  ) {
    Column(
      modifier =
        Modifier
          .fillMaxSize()
          .widthIn(max = 600.dp)
          .padding(horizontal = 20.dp),
    ) {
      Column(
        modifier =
          Modifier
            .weight(1f)
            .verticalScroll(rememberScrollState())
            .padding(top = 18.dp, bottom = 16.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(
            modifier =
              Modifier
                .clip(RoundedCornerShape(50))
                .background(MaterialTheme.colorScheme.secondaryContainer)
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(
              imageVector = Icons.Rounded.Policy,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.secondary,
              modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = s.permissionHeaderBadge,
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onSecondaryContainer,
              fontWeight = FontWeight.SemiBold,
            )
          }
          IconButton(onClick = onRefreshPermissions) {
            Icon(
              imageVector = Icons.Rounded.Refresh,
              contentDescription = s.permissionRefreshCd,
              tint = MaterialTheme.colorScheme.primary,
            )
          }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Text(
          text = s.permissionsTitle,
          style = MaterialTheme.typography.headlineLarge,
          color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
          text = s.permissionsSubtitle,
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Spacer(modifier = Modifier.height(18.dp))

        Surface(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(20.dp),
          color = MaterialTheme.colorScheme.surface,
          tonalElevation = 1.dp,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
          Column(modifier = Modifier.padding(16.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = s.devicePermStatusTitle,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
              )
              Text(
                text =
                  if (permissions.accessibilityGranted) s.active
                  else s.activeCountFormat(permissions.grantedCount),
                style = MaterialTheme.typography.labelMedium,
                color =
                  if (permissions.accessibilityGranted) StatusSuccess
                  else MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold,
              )
            }
            Spacer(modifier = Modifier.height(10.dp))
            LinearProgressIndicator(
              progress = { progress },
              modifier =
                Modifier
                  .fillMaxWidth()
                  .height(8.dp)
                  .clip(RoundedCornerShape(50)),
              color = if (permissions.accessibilityGranted) StatusSuccess else MaterialTheme.colorScheme.secondary,
              trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
              strokeCap = StrokeCap.Round,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
              text =
                if (permissions.accessibilityGranted) {
                  s.permsReadyDesc
                } else {
                  s.permsPendingDesc
                },
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }

        Spacer(modifier = Modifier.height(18.dp))

        val orderedKinds =
          listOf(
            PermissionKind.ACCESSIBILITY,
            PermissionKind.OVERLAY,
          )
        orderedKinds.forEachIndexed { idx, kind ->
          val isGranted = permissions.isGranted(kind)
          PermissionDisclosureCard(
            kind = kind,
            isGranted = isGranted,
            isOptional = kind != PermissionKind.ACCESSIBILITY,
            onClick = { onOpenDisclosure(kind) },
            modifier = Modifier.testTag("permission_card_${kind.name.lowercase()}"),
          )
          if (idx < orderedKinds.lastIndex) {
            Spacer(modifier = Modifier.height(12.dp))
          }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Surface(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(16.dp),
          color = MaterialTheme.colorScheme.surfaceContainerLow,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
          Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.Top,
          ) {
            Icon(
              imageVector = Icons.Rounded.Info,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.tertiary,
              modifier = Modifier.size(18.dp).padding(top = 1.dp),
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
              text = s.permAutoCheckNotice,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }

      Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.background,
      ) {
        Column(modifier = Modifier.padding(top = 8.dp, bottom = 16.dp)) {
          Button(
            onClick = onContinueToAdmin,
            modifier =
              Modifier
                .fillMaxWidth()
                .height(54.dp)
                .testTag("continue_to_admin_button"),
            shape = RoundedCornerShape(16.dp),
            colors =
              ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
              ),
          ) {
            Text(
              text =
                if (permissions.accessibilityGranted) s.enterAdminBtn
                else s.continueAdminBtn(permissions.grantedCount),
              style = MaterialTheme.typography.labelLarge,
            )
            Spacer(modifier = Modifier.width(8.dp))
            Icon(
              imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )
          }
        }
      }
    }
  }

  if (activeDisclosure != null) {
    ProminentDisclosureDialog(
      kind = activeDisclosure,
      isAlreadyGranted = permissions.isGranted(activeDisclosure),
      onDismiss = { onOpenDisclosure(null) },
      onOpenSettings = { onOpenSystemSettings(activeDisclosure) },
    )
  }
}

@Composable
private fun PermissionDisclosureCard(
  kind: PermissionKind,
  isGranted: Boolean,
  isOptional: Boolean = false,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val s = LocalAppStrings.current
  val info = s.permissionText(kind)

  val iconBg by
    animateColorAsState(
      targetValue =
        if (isGranted) StatusSuccessBg else MaterialTheme.colorScheme.primaryContainer,
      label = "permIconBg",
    )
  val iconTint by
    animateColorAsState(
      targetValue = if (isGranted) StatusSuccess else MaterialTheme.colorScheme.primary,
      label = "permIconTint",
    )

  Surface(
    onClick = onClick,
    modifier = modifier.fillMaxWidth(),
    shape = RoundedCornerShape(20.dp),
    color = MaterialTheme.colorScheme.surface,
    tonalElevation = 1.dp,
    border =
      BorderStroke(
        width = 1.dp,
        color =
          if (isGranted) StatusSuccess.copy(alpha = 0.4f)
          else MaterialTheme.colorScheme.outlineVariant,
      ),
  ) {
    Column(modifier = Modifier.padding(16.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Box(
          modifier =
            Modifier
              .size(46.dp)
              .clip(RoundedCornerShape(14.dp))
              .background(iconBg),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = permissionIconFor(kind),
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier.size(24.dp),
          )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = info.title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Text(
            text =
              if (isOptional) "${info.shortLabel} • ${s.optionalWord}"
              else "${info.shortLabel} • ${s.requiredWord}",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Surface(
          shape = RoundedCornerShape(50),
          color =
            when {
              isGranted -> StatusSuccessBg
              isOptional -> MaterialTheme.colorScheme.surfaceContainerHigh
              else -> StatusWarningBg
            },
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            if (isGranted) {
              Icon(
                imageVector = Icons.Rounded.CheckCircle,
                contentDescription = null,
                tint = StatusSuccess,
                modifier = Modifier.size(14.dp),
              )
              Spacer(modifier = Modifier.width(4.dp))
            }
            Text(
              text =
                when {
                  isGranted -> s.active
                  isOptional -> s.optionalWord
                  else -> s.notActive
                },
              style = MaterialTheme.typography.labelMedium,
              color =
                when {
                  isGranted -> StatusSuccess
                  isOptional -> MaterialTheme.colorScheme.onSurfaceVariant
                  else -> StatusWarning
                },
              fontWeight = FontWeight.SemiBold,
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(10.dp))
      Text(
        text = info.summary,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Spacer(modifier = Modifier.height(8.dp))
      Text(
        text = if (isGranted) s.permCardActiveHint else s.permCardPendingHint,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.secondary,
        fontWeight = FontWeight.SemiBold,
      )
    }
  }
}

@Composable
private fun ProminentDisclosureDialog(
  kind: PermissionKind,
  isAlreadyGranted: Boolean,
  onDismiss: () -> Unit,
  onOpenSettings: () -> Unit,
) {
  val s = LocalAppStrings.current
  val info = s.permissionText(kind)

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Surface(
      modifier =
        Modifier
          .fillMaxWidth()
          .padding(horizontal = 18.dp),
      shape = RoundedCornerShape(28.dp),
      color = MaterialTheme.colorScheme.surface,
      tonalElevation = 6.dp,
      shadowElevation = 16.dp,
    ) {
      Column(
        modifier =
          Modifier
            .verticalScroll(rememberScrollState())
            .padding(22.dp),
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          modifier =
            Modifier
              .clip(RoundedCornerShape(50))
              .background(MaterialTheme.colorScheme.primaryContainer)
              .padding(horizontal = 12.dp, vertical = 6.dp),
        ) {
          Icon(
            imageVector = Icons.Rounded.VerifiedUser,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(16.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = s.disclosureDialogBadge,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
            fontWeight = FontWeight.Bold,
          )
        }

        Spacer(modifier = Modifier.height(14.dp))

        Row(verticalAlignment = Alignment.CenterVertically) {
          Box(
            modifier =
              Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.secondaryContainer),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = permissionIconFor(kind),
              contentDescription = null,
              tint = MaterialTheme.colorScheme.secondary,
              modifier = Modifier.size(24.dp),
            )
          }
          Spacer(modifier = Modifier.width(12.dp))
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = info.title,
              style = MaterialTheme.typography.titleLarge,
              color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
              text = info.androidSettingName,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }

        Spacer(modifier = Modifier.height(16.dp))
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Spacer(modifier = Modifier.height(14.dp))

        Text(
          text = s.whyNeededTitle,
          style = MaterialTheme.typography.titleSmall,
          color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
          text = info.whyNeeded,
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Spacer(modifier = Modifier.height(14.dp))

        Surface(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(16.dp),
          color = StatusSuccessBg,
          border = BorderStroke(1.dp, StatusSuccess.copy(alpha = 0.25f)),
        ) {
          Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.Top) {
            Icon(
              imageVector = Icons.Rounded.Lock,
              contentDescription = null,
              tint = StatusSuccess,
              modifier = Modifier.size(18.dp).padding(top = 1.dp),
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column {
              Text(
                text = s.privacyCommitmentTitle,
                style = MaterialTheme.typography.labelLarge,
                color = Color(0xFF065F46),
              )
              Spacer(modifier = Modifier.height(3.dp))
              Text(
                text = info.dataStatement,
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFF065F46),
              )
            }
          }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Text(
          text = info.playPolicyNote,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Spacer(modifier = Modifier.height(20.dp))

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          OutlinedButton(
            onClick = onDismiss,
            modifier =
              Modifier
                .weight(1f)
                .height(48.dp)
                .testTag("disclosure_deny_button"),
            shape = RoundedCornerShape(14.dp),
          ) {
            Text(text = s.close)
          }
          Button(
            onClick = onOpenSettings,
            modifier =
              Modifier
                .weight(1.4f)
                .height(48.dp)
                .testTag("disclosure_accept_button"),
            shape = RoundedCornerShape(14.dp),
            colors =
              ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.secondary,
                contentColor = MaterialTheme.colorScheme.onSecondary,
              ),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
              contentDescription = null,
              modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(text = if (isAlreadyGranted) s.managePermissionBtn else s.openSettingsBtn)
          }
        }
      }
    }
  }
}
