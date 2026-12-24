package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.LockReset
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusSuccessBg
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.StatusWarningBg

@Composable
fun RecoveryCodeSaveDialog(
  recoveryCode: String,
  isRotatedAfterReset: Boolean = false,
  onConfirmedSaved: () -> Unit,
) {
  val s = LocalAppStrings.current
  val context = LocalContext.current
  var copied by remember { mutableStateOf(false) }
  var acknowledged by remember { mutableStateOf(false) }

  Dialog(
    onDismissRequest = {},
    properties =
      DialogProperties(
        dismissOnBackPress = false,
        dismissOnClickOutside = false,
        usePlatformDefaultWidth = false,
      ),
  ) {
    Surface(
      modifier =
        Modifier
          .fillMaxWidth()
          .padding(horizontal = 20.dp),
      shape = RoundedCornerShape(28.dp),
      color = MaterialTheme.colorScheme.surface,
      tonalElevation = 6.dp,
      shadowElevation = 14.dp,
    ) {
      Column(
        modifier =
          Modifier
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 22.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        Row(
          modifier =
            Modifier
              .clip(RoundedCornerShape(50))
              .background(MaterialTheme.colorScheme.primaryContainer)
              .padding(horizontal = 12.dp, vertical = 5.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Icon(
            imageVector = Icons.Rounded.Key,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(14.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = s.recoveryBadge,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
            fontWeight = FontWeight.Bold,
          )
        }

        Spacer(modifier = Modifier.height(14.dp))

        Box(
          modifier =
            Modifier
              .size(56.dp)
              .clip(CircleShape)
              .background(MaterialTheme.colorScheme.secondaryContainer),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.Rounded.Shield,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.secondary,
            modifier = Modifier.size(28.dp),
          )
        }

        Spacer(modifier = Modifier.height(12.dp))

        Text(
          text = s.recoverySaveTitle,
          style = MaterialTheme.typography.titleLarge,
          color = MaterialTheme.colorScheme.onSurface,
          textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
          text = if (isRotatedAfterReset) s.recoveryNewRotatedDesc else s.recoverySaveDesc,
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          textAlign = TextAlign.Center,
        )

        Spacer(modifier = Modifier.height(18.dp))

        Surface(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(18.dp),
          color = MaterialTheme.colorScheme.surfaceContainerLow,
          border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
        ) {
          Column(
            modifier = Modifier.padding(vertical = 18.dp, horizontal = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
          ) {
            Text(
              text = recoveryCode,
              fontFamily = JetBrainsMono,
              fontSize = 24.sp,
              fontWeight = FontWeight.Bold,
              letterSpacing = 1.5.sp,
              color = MaterialTheme.colorScheme.primary,
              textAlign = TextAlign.Center,
              modifier = Modifier.testTag("recovery_code_value"),
            )
            Spacer(modifier = Modifier.height(12.dp))
            OutlinedButton(
              onClick = {
                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                cm?.setPrimaryClip(ClipData.newPlainText("Tempu Fokus Recovery Code", recoveryCode))
                copied = true
                Toast.makeText(context, s.recoveryCopiedToast, Toast.LENGTH_SHORT).show()
              },
              shape = RoundedCornerShape(12.dp),
              colors =
                if (copied) {
                  ButtonDefaults.outlinedButtonColors(
                    containerColor = StatusSuccessBg,
                    contentColor = StatusSuccess,
                  )
                } else {
                  ButtonDefaults.outlinedButtonColors()
                },
              modifier = Modifier.height(48.dp).testTag("copy_recovery_code_button"),
            ) {
              Icon(
                imageVector = if (copied) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = if (copied) s.recoveryCopiedToast else s.recoveryCopyBtn,
                style = MaterialTheme.typography.labelLarge,
              )
            }
          }
        }

        Spacer(modifier = Modifier.height(14.dp))

        Surface(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(14.dp),
          color = StatusWarningBg,
        ) {
          Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.Top,
          ) {
            Icon(
              imageVector = Icons.Rounded.WarningAmber,
              contentDescription = null,
              tint = StatusWarning,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = s.recoveryOneTimeWarning,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurface,
            )
          }
        }

        Spacer(modifier = Modifier.height(14.dp))

        Row(
          modifier =
            Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(12.dp))
              .clickable { acknowledged = !acknowledged }
              .padding(vertical = 4.dp, horizontal = 2.dp)
              .testTag("recovery_saved_checkbox_row"),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Checkbox(
            checked = acknowledged,
            onCheckedChange = { acknowledged = it },
            modifier = Modifier.testTag("recovery_saved_checkbox"),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = s.recoverySavedCheckbox,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
          )
        }

        Spacer(modifier = Modifier.height(16.dp))

        Button(
          onClick = onConfirmedSaved,
          enabled = acknowledged,
          modifier =
            Modifier
              .fillMaxWidth()
              .height(52.dp)
              .testTag("recovery_continue_button"),
          shape = RoundedCornerShape(16.dp),
        ) {
          Text(
            text = s.recoveryContinueBtn,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
          )
        }
      }
    }
  }
}

@Composable
fun ForgotPinRecoveryDialog(
  hasRecoveryCode: Boolean,
  onVerifyRecoveryCode: (String) -> Boolean,
  onCompletePinReset: (String) -> Unit,
  onDismiss: () -> Unit,
  onResetAllData: (() -> Unit)? = null,
) {
  val s = LocalAppStrings.current
  // 0 = enter recovery code, 1 = create new PIN, 2 = confirm new PIN
  var step by remember { mutableIntStateOf(0) }
  var codeInput by remember { mutableStateOf("") }
  var codeError by remember { mutableStateOf<String?>(null) }

  var newPinLength by remember { mutableIntStateOf(4) }
  var firstNewPin by remember { mutableStateOf("") }
  var currentPinInput by remember { mutableStateOf("") }
  var pinIsError by remember { mutableStateOf(false) }
  var pinErrorText by remember { mutableStateOf<String?>(null) }
  var shakeTrigger by remember { mutableIntStateOf(0) }

  val submitCode = {
    if (onVerifyRecoveryCode(codeInput)) {
      codeError = null
      step = 1
    } else {
      codeError = s.recoveryWrongError
    }
  }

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
        modifier =
          Modifier
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 20.dp),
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
              imageVector = Icons.Rounded.LockReset,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(14.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = s.recoveryBadge,
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onPrimaryContainer,
              fontWeight = FontWeight.Bold,
            )
          }
          IconButton(
            onClick = onDismiss,
            modifier = Modifier.testTag("close_recovery_dialog_button"),
          ) {
            Icon(
              imageVector = Icons.Rounded.Close,
              contentDescription = s.close,
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }

        Spacer(modifier = Modifier.height(10.dp))

        if (!hasRecoveryCode) {
          Text(
            text = s.recoveryNotSetTitle,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
          )
          Spacer(modifier = Modifier.height(8.dp))
          Text(
            text = s.recoveryNotSetDesc,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
          )
          Spacer(modifier = Modifier.height(18.dp))
          if (onResetAllData != null) {
            Button(
              onClick = {
                onDismiss()
                onResetAllData()
              },
              colors =
                ButtonDefaults.buttonColors(
                  containerColor = MaterialTheme.colorScheme.error,
                  contentColor = MaterialTheme.colorScheme.onError,
                ),
              modifier = Modifier.fillMaxWidth().height(48.dp),
              shape = RoundedCornerShape(14.dp),
            ) {
              Text(s.yesReset)
            }
            Spacer(modifier = Modifier.height(8.dp))
          }
          TextButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth().height(48.dp)) {
            Text(s.close)
          }
        } else {
          AnimatedContent(
            targetState = step,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "recoveryStep",
          ) { currentStep ->
            if (currentStep == 0) {
              Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
              ) {
                Text(
                  text = s.recoveryVerifyTitle,
                  style = MaterialTheme.typography.titleLarge,
                  color = MaterialTheme.colorScheme.onSurface,
                  textAlign = TextAlign.Center,
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                  text = s.recoveryVerifyDesc,
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  textAlign = TextAlign.Center,
                )
                Spacer(modifier = Modifier.height(18.dp))
                OutlinedTextField(
                  value = codeInput,
                  onValueChange = { raw ->
                    codeInput = raw.uppercase().take(16)
                    codeError = null
                  },
                  label = { Text(s.recoveryInputLabel) },
                  placeholder = { Text(s.recoveryInputPlaceholder) },
                  isError = codeError != null,
                  supportingText =
                    codeError?.let { msg -> { Text(msg, color = MaterialTheme.colorScheme.error) } },
                  singleLine = true,
                  keyboardOptions =
                    KeyboardOptions(
                      capitalization = KeyboardCapitalization.Characters,
                      imeAction = ImeAction.Done,
                    ),
                  keyboardActions = KeyboardActions(onDone = { submitCode() }),
                  textStyle =
                    MaterialTheme.typography.titleMedium.copy(
                      fontFamily = JetBrainsMono,
                      letterSpacing = 1.sp,
                      textAlign = TextAlign.Center,
                    ),
                  shape = RoundedCornerShape(14.dp),
                  modifier =
                    Modifier
                      .fillMaxWidth()
                      .testTag("recovery_code_input"),
                )
                Spacer(modifier = Modifier.height(14.dp))
                Button(
                  onClick = submitCode,
                  enabled = codeInput.trim().length >= 8,
                  modifier =
                    Modifier
                      .fillMaxWidth()
                      .height(50.dp)
                      .testTag("verify_recovery_code_button"),
                  shape = RoundedCornerShape(14.dp),
                ) {
                  Text(
                    text = s.recoveryVerifyBtn,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                  )
                }
                if (onResetAllData != null) {
                  Spacer(modifier = Modifier.height(6.dp))
                  TextButton(
                    onClick = {
                      onDismiss()
                      onResetAllData()
                    },
                    modifier = Modifier.testTag("recovery_fallback_reset_button"),
                  ) {
                    Text(
                      text = s.recoveryResetOrClearHint,
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.error,
                    )
                  }
                }
              }
            } else {
              Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
              ) {
                Text(
                  text =
                    if (currentStep == 1) s.recoveryResetNewPinTitle else s.confirmPinTitle,
                  style = MaterialTheme.typography.titleLarge,
                  color = MaterialTheme.colorScheme.onSurface,
                  textAlign = TextAlign.Center,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                  text =
                    if (currentStep == 1) s.recoveryResetNewPinDesc
                    else s.confirmPinDesc(newPinLength),
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  textAlign = TextAlign.Center,
                )

                Spacer(modifier = Modifier.height(12.dp))

                if (currentStep == 1) {
                  Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    listOf(4, 5, 6).forEach { len ->
                      FilterChip(
                        selected = newPinLength == len,
                        onClick = {
                          newPinLength = len
                          currentPinInput = ""
                          pinIsError = false
                          pinErrorText = null
                        },
                        label = {
                          Text(
                            text = s.digitsLabel(len),
                            style = MaterialTheme.typography.labelMedium,
                          )
                        },
                        colors =
                          FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                          ),
                      )
                    }
                  }
                } else {
                  Spacer(modifier = Modifier.height(36.dp))
                }

                Spacer(modifier = Modifier.height(16.dp))

                PinDotsRow(
                  length = newPinLength,
                  filledCount = currentPinInput.length,
                  isError = pinIsError,
                  shakeTrigger = shakeTrigger,
                )

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                  text = pinErrorText ?: s.pinSavedLocalHint,
                  style = MaterialTheme.typography.bodySmall,
                  color =
                    if (pinIsError) MaterialTheme.colorScheme.error
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                  textAlign = TextAlign.Center,
                )

                Spacer(modifier = Modifier.height(16.dp))

                NumericPinKeypad(
                  keySize = 60.dp,
                  onDigit = { digit ->
                    if (currentPinInput.length < newPinLength) {
                      pinIsError = false
                      pinErrorText = null
                      val next = currentPinInput + digit
                      currentPinInput = next
                      if (next.length == newPinLength) {
                        if (step == 1) {
                          firstNewPin = next
                          currentPinInput = ""
                          step = 2
                        } else {
                          if (next == firstNewPin) {
                            onCompletePinReset(next)
                          } else {
                            pinIsError = true
                            pinErrorText = s.pinMismatchError
                            shakeTrigger += 1
                            currentPinInput = ""
                          }
                        }
                      }
                    }
                  },
                  onBackspace = {
                    if (currentPinInput.isNotEmpty()) {
                      pinIsError = false
                      pinErrorText = null
                      currentPinInput = currentPinInput.dropLast(1)
                    }
                  },
                  onClear = {
                    pinIsError = false
                    pinErrorText = null
                    currentPinInput = ""
                  },
                )
              }
            }
          }
        }
      }
    }
  }
}
