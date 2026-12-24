package com.example.ui.screens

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
import androidx.compose.foundation.layout.navigationBarsPadding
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
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.LockReset
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.ui.components.NumericPinKeypad
import com.example.ui.components.PinDotsRow
import com.example.ui.i18n.LocalAppStrings

@Composable
fun AdminLockGateScreen(
  expectedPinLength: Int,
  onVerifyPin: (String) -> Boolean,
  onOpenForgotPinRecovery: () -> Unit,
) {
  val s = LocalAppStrings.current
  var entered by remember { mutableStateOf("") }
  var isError by remember { mutableStateOf(false) }
  var errorText by remember { mutableStateOf<String?>(null) }
  var shakeTrigger by remember { mutableIntStateOf(0) }

  Box(
    modifier =
      Modifier
        .fillMaxSize()
        .background(MaterialTheme.colorScheme.background)
        .windowInsetsPadding(WindowInsets.safeDrawing),
    contentAlignment = Alignment.Center,
  ) {
    Column(
      modifier =
        Modifier
          .fillMaxSize()
          .widthIn(max = 480.dp)
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 24.dp, vertical = 20.dp)
          .navigationBarsPadding(),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.Center,
    ) {
      Surface(
        shape = RoundedCornerShape(50),
        color = MaterialTheme.colorScheme.primaryContainer,
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Icon(
            imageVector = Icons.Rounded.AdminPanelSettings,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(16.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = s.protectedAreaBadge,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
            fontWeight = FontWeight.SemiBold,
          )
        }
      }

      Spacer(modifier = Modifier.height(22.dp))

      Box(
        modifier =
          Modifier
            .size(72.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primary),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = Icons.Rounded.AdminPanelSettings,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.onPrimary,
          modifier = Modifier.size(36.dp),
        )
      }

      Spacer(modifier = Modifier.height(18.dp))

      Text(
        text = s.enterPinTitle,
        style = MaterialTheme.typography.headlineMedium,
        color = MaterialTheme.colorScheme.onSurface,
        textAlign = TextAlign.Center,
      )
      Spacer(modifier = Modifier.height(6.dp))
      Text(
        text = s.enterPinGateDesc(expectedPinLength),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
      )

      Spacer(modifier = Modifier.height(26.dp))

      PinDotsRow(
        length = expectedPinLength,
        filledCount = entered.length,
        isError = isError,
        shakeTrigger = shakeTrigger,
      )

      Spacer(modifier = Modifier.height(12.dp))

      Text(
        text = errorText ?: s.tapToUnlockHint,
        style = MaterialTheme.typography.bodySmall,
        color =
          if (isError) MaterialTheme.colorScheme.error
          else MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
      )

      Spacer(modifier = Modifier.height(28.dp))

      NumericPinKeypad(
        keySize = 70.dp,
        onDigit = { digit ->
          if (entered.length < expectedPinLength) {
            isError = false
            errorText = null
            val next = entered + digit
            entered = next
            if (next.length == expectedPinLength) {
              if (!onVerifyPin(next)) {
                isError = true
                errorText = s.wrongPinError
                shakeTrigger += 1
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

      Spacer(modifier = Modifier.height(20.dp))

      TextButton(
        onClick = onOpenForgotPinRecovery,
        modifier = Modifier.testTag("forgot_pin_recovery_button"),
      ) {
        Icon(
          imageVector = Icons.Rounded.LockReset,
          contentDescription = null,
          modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(text = s.forgotPinBtn)
      }
    }
  }
}
