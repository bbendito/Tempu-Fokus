package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Backspace
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.model.PermissionKind
import com.example.model.SimulatedAppId
import com.example.ui.theme.AppBrowserColor
import com.example.ui.theme.AppCalcColor
import com.example.ui.theme.AppCameraColor
import com.example.ui.theme.AppNotesColor
import com.example.ui.theme.AppWhatsAppColor
import com.example.ui.theme.JetBrainsMono
import kotlin.math.roundToInt

fun appColorFor(id: SimulatedAppId): Color =
  when (id) {
    SimulatedAppId.CALCULATOR -> AppCalcColor
    SimulatedAppId.BROWSER -> AppBrowserColor
    SimulatedAppId.CAMERA -> AppCameraColor
    SimulatedAppId.WHATSAPP -> AppWhatsAppColor
    SimulatedAppId.NOTES -> AppNotesColor
  }

fun appIconFor(id: SimulatedAppId): ImageVector =
  when (id) {
    SimulatedAppId.CALCULATOR -> Icons.Rounded.Calculate
    SimulatedAppId.BROWSER -> Icons.Rounded.Public
    SimulatedAppId.CAMERA -> Icons.Rounded.CameraAlt
    SimulatedAppId.WHATSAPP -> Icons.Rounded.ChatBubble
    SimulatedAppId.NOTES -> Icons.Rounded.EditNote
  }

fun permissionIconFor(kind: PermissionKind): ImageVector =
  when (kind) {
    PermissionKind.ACCESSIBILITY -> Icons.Rounded.TouchApp
    PermissionKind.OVERLAY -> Icons.Rounded.Layers
  }

@Composable
fun SimulatedAppBadge(
  appId: SimulatedAppId,
  size: Dp = 46.dp,
  modifier: Modifier = Modifier,
) {
  val baseColor = appColorFor(appId)
  val icon = appIconFor(appId)
  Box(
    modifier =
      modifier
        .size(size)
        .clip(RoundedCornerShape(size * 0.28f))
        .background(
          Brush.linearGradient(
            colors = listOf(baseColor, baseColor.copy(alpha = 0.78f)),
          ),
        ),
    contentAlignment = Alignment.Center,
  ) {
    Icon(
      imageVector = icon,
      contentDescription = null,
      tint = Color.White,
      modifier = Modifier.size(size * 0.54f),
    )
  }
}

@Composable
fun RealAppIconBadge(
  packageName: String,
  appName: String,
  size: Dp = 46.dp,
  modifier: Modifier = Modifier,
) {
  val context = androidx.compose.ui.platform.LocalContext.current
  var iconBitmap by remember(packageName) { mutableStateOf<androidx.compose.ui.graphics.ImageBitmap?>(null) }

  LaunchedEffect(packageName) {
    iconBitmap = com.example.data.DeviceAppsLoader.loadAppIcon(context, packageName)
  }

  val bmp = iconBitmap
  if (bmp != null) {
    androidx.compose.foundation.Image(
      bitmap = bmp,
      contentDescription = appName,
      modifier = modifier.size(size).clip(RoundedCornerShape(size * 0.24f)),
    )
  } else {
    Box(
      modifier =
        modifier
          .size(size)
          .clip(RoundedCornerShape(size * 0.24f))
          .background(MaterialTheme.colorScheme.primaryContainer),
      contentAlignment = Alignment.Center,
    ) {
      Text(
        text = appName.take(1).uppercase(),
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary,
      )
    }
  }
}

@Composable
fun PinDotsRow(
  length: Int,
  filledCount: Int,
  isError: Boolean,
  shakeTrigger: Int,
  modifier: Modifier = Modifier,
) {
  val shakeOffset = remember { Animatable(0f) }

  LaunchedEffect(shakeTrigger) {
    if (shakeTrigger > 0) {
      val sequence = listOf(18f, -18f, 12f, -12f, 6f, -6f, 0f)
      sequence.forEach { target ->
        shakeOffset.animateTo(
          targetValue = target,
          animationSpec = spring(stiffness = Spring.StiffnessHigh),
        )
      }
    }
  }

  Row(
    modifier = modifier.offset { IntOffset(shakeOffset.value.roundToInt(), 0) },
    horizontalArrangement = Arrangement.spacedBy(16.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    repeat(length) { index ->
      val filled = index < filledCount
      val dotSize by
        animateDpAsState(
          targetValue = if (filled) 18.dp else 14.dp,
          animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
          label = "dotSize",
        )
      val dotColor by
        animateColorAsState(
          targetValue =
            when {
              isError -> MaterialTheme.colorScheme.error
              filled -> MaterialTheme.colorScheme.primary
              else -> Color.Transparent
            },
          label = "dotColor",
        )
      val borderColor by
        animateColorAsState(
          targetValue =
            when {
              isError -> MaterialTheme.colorScheme.error
              filled -> MaterialTheme.colorScheme.primary
              else -> MaterialTheme.colorScheme.outline
            },
          label = "borderColor",
        )
      Box(
        modifier =
          Modifier
            .size(20.dp),
        contentAlignment = Alignment.Center,
      ) {
        Box(
          modifier =
            Modifier
              .size(dotSize)
              .clip(CircleShape)
              .background(dotColor)
              .border(width = 2.dp, color = borderColor, shape = CircleShape),
        )
      }
    }
  }
}

@Composable
fun NumericPinKeypad(
  onDigit: (String) -> Unit,
  onBackspace: () -> Unit,
  onClear: (() -> Unit)? = null,
  modifier: Modifier = Modifier,
  keySize: Dp = 68.dp,
) {
  val s = com.example.ui.i18n.LocalAppStrings.current
  val haptic = LocalHapticFeedback.current
  val rows =
    listOf(
      listOf("1", "2", "3"),
      listOf("4", "5", "6"),
      listOf("7", "8", "9"),
      listOf("C", "0", "DEL"),
    )

  Column(
    modifier = modifier,
    verticalArrangement = Arrangement.spacedBy(12.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    rows.forEach { row ->
      Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
        row.forEach { key ->
          when (key) {
            "C" -> {
              if (onClear != null) {
                Surface(
                  modifier =
                    Modifier
                      .size(keySize)
                      .clip(CircleShape)
                      .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = ripple(bounded = true),
                      ) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onClear()
                      }
                      .testTag("pin_key_clear"),
                  shape = CircleShape,
                  color = Color.Transparent,
                ) {
                  Box(contentAlignment = Alignment.Center) {
                    Text(
                      text = s.clear,
                      style = MaterialTheme.typography.labelLarge,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                }
              } else {
                Spacer(modifier = Modifier.size(keySize))
              }
            }
            "DEL" -> {
              Surface(
                modifier =
                  Modifier
                    .size(keySize)
                    .clip(CircleShape)
                    .clickable(
                      interactionSource = remember { MutableInteractionSource() },
                      indication = ripple(bounded = true),
                    ) {
                      haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                      onBackspace()
                    }
                    .testTag("pin_key_backspace"),
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceContainer,
              ) {
                Box(contentAlignment = Alignment.Center) {
                  Icon(
                    imageVector = Icons.AutoMirrored.Outlined.Backspace,
                    contentDescription = s.clear,
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(24.dp),
                  )
                }
              }
            }
            else -> {
              Surface(
                modifier =
                  Modifier
                    .size(keySize)
                    .clip(CircleShape)
                    .clickable(
                      interactionSource = remember { MutableInteractionSource() },
                      indication = ripple(bounded = true),
                    ) {
                      haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                      onDigit(key)
                    }
                    .testTag("pin_key_$key"),
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 1.dp,
                shadowElevation = 0.5.dp,
              ) {
                Box(contentAlignment = Alignment.Center) {
                  Text(
                    text = key,
                    fontFamily = JetBrainsMono,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                  )
                }
              }
            }
          }
        }
      }
    }
  }
}

@Composable
fun PasscodeUnlockDialog(
  title: String,
  subtitle: String,
  expectedLength: Int,
  onVerify: (String) -> Boolean,
  onDismiss: () -> Unit,
  badgeText: String? = null,
  onForgotPin: (() -> Unit)? = null,
) {
  val s = com.example.ui.i18n.LocalAppStrings.current
  var entered by remember { mutableStateOf("") }
  var isError by remember { mutableStateOf(false) }
  var shakeCount by remember { mutableStateOf(0) }
  var errorText by remember { mutableStateOf<String?>(null) }

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Surface(
      modifier =
        Modifier
          .fillMaxWidth()
          .padding(horizontal = 20.dp),
      shape = RoundedCornerShape(28.dp),
      color = MaterialTheme.colorScheme.surface,
      tonalElevation = 6.dp,
      shadowElevation = 12.dp,
    ) {
      Column(
        modifier = Modifier.padding(horizontal = 20.dp, vertical = 22.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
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
                .background(MaterialTheme.colorScheme.primaryContainer)
                .padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(
              imageVector = Icons.Rounded.Security,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(14.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = badgeText ?: s.adminVerifyBadge,
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onPrimaryContainer,
              fontWeight = FontWeight.Bold,
            )
          }
          IconButton(
            onClick = onDismiss,
            modifier = Modifier.testTag("close_passcode_dialog_button"),
          ) {
            Icon(
              imageVector = Icons.Rounded.Close,
              contentDescription = s.close,
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Box(
          modifier =
            Modifier
              .size(52.dp)
              .clip(CircleShape)
              .background(MaterialTheme.colorScheme.secondaryContainer),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.Rounded.Lock,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.secondary,
            modifier = Modifier.size(26.dp),
          )
        }

        Spacer(modifier = Modifier.height(12.dp))

        Text(
          text = title,
          style = MaterialTheme.typography.titleLarge,
          color = MaterialTheme.colorScheme.onSurface,
          textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
          text = subtitle,
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          textAlign = TextAlign.Center,
        )

        Spacer(modifier = Modifier.height(22.dp))

        PinDotsRow(
          length = expectedLength,
          filledCount = entered.length,
          isError = isError,
          shakeTrigger = shakeCount,
        )

        Spacer(modifier = Modifier.height(12.dp))

        Text(
          text = errorText ?: s.enterNDigitsHint(expectedLength),
          style = MaterialTheme.typography.bodySmall,
          color =
            if (isError) MaterialTheme.colorScheme.error
            else MaterialTheme.colorScheme.onSurfaceVariant,
          textAlign = TextAlign.Center,
        )

        Spacer(modifier = Modifier.height(20.dp))

        NumericPinKeypad(
          keySize = 62.dp,
          onDigit = { digit ->
            if (entered.length < expectedLength) {
              isError = false
              errorText = null
              val next = entered + digit
              entered = next
              if (next.length == expectedLength) {
                if (!onVerify(next)) {
                  isError = true
                  errorText = s.wrongPinError
                  shakeCount += 1
                  entered = ""
                }
              }
            }
          },
          onBackspace = {
            if (entered.isNotEmpty()) {
              isError = false
              errorText = null
              entered = entered.dropLast(1)
            }
          },
          onClear = {
            isError = false
            errorText = null
            entered = ""
          },
        )
        if (onForgotPin != null) {
          Spacer(modifier = Modifier.height(10.dp))
          androidx.compose.material3.TextButton(
            onClick = onForgotPin,
            modifier = Modifier.testTag("kiosk_forgot_pin_button"),
          ) {
            Text(
              text = s.forgotPinBtn,
              style = MaterialTheme.typography.bodySmall,
              fontWeight = FontWeight.SemiBold,
            )
          }
        }
      }
    }
  }
}
