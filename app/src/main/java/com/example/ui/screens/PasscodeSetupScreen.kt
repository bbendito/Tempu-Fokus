package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.components.NumericPinKeypad
import com.example.ui.components.PinDotsRow
import com.example.ui.i18n.LocalAppStrings

@Composable
fun PasscodeSetupScreen(
  onPinConfirmed: (String) -> Unit,
  isChangingExisting: Boolean = false,
  onCancel: (() -> Unit)? = null,
) {
  val s = LocalAppStrings.current
  var pinLength by remember { mutableIntStateOf(4) }
  var step by remember { mutableIntStateOf(1) }
  var firstPin by remember { mutableStateOf("") }
  var currentInput by remember { mutableStateOf("") }
  var isError by remember { mutableStateOf(false) }
  var errorMessage by remember { mutableStateOf<String?>(null) }
  var shakeTrigger by remember { mutableIntStateOf(0) }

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
          .widthIn(max = 520.dp)
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 24.dp, vertical = 16.dp)
          .navigationBarsPadding(),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        if (step == 2 || isChangingExisting) {
          TextButton(
            onClick = {
              if (step == 2) {
                step = 1
                firstPin = ""
                currentInput = ""
                isError = false
                errorMessage = null
              } else {
                onCancel?.invoke()
              }
            },
            modifier = Modifier.testTag("pin_setup_back_button"),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(text = if (step == 2) s.changePinBack else s.cancel)
          }
        } else {
          Row(
            modifier =
              Modifier
                .clip(RoundedCornerShape(50))
                .background(MaterialTheme.colorScheme.primaryContainer)
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(
              imageVector = Icons.Rounded.Shield,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(15.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = s.firstLaunchBadge,
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onPrimaryContainer,
              fontWeight = FontWeight.SemiBold,
            )
          }
        }

        Surface(
          shape = RoundedCornerShape(50),
          color = MaterialTheme.colorScheme.surfaceContainerHigh,
        ) {
          Text(
            text = if (isChangingExisting) s.securityBadge else s.stepLabel(step),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
          )
        }
      }

      Spacer(modifier = Modifier.height(14.dp))

      if (!isChangingExisting) {
        Surface(
          modifier =
            Modifier
              .fillMaxWidth()
              .height(148.dp),
          shape = RoundedCornerShape(24.dp),
          color = MaterialTheme.colorScheme.surfaceContainerLow,
          tonalElevation = 1.dp,
        ) {
          Image(
            painter = painterResource(id = R.drawable.img_kiosk_hero_1797905774754),
            contentDescription = s.appName,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
          )
        }
        Spacer(modifier = Modifier.height(16.dp))
      } else {
        Spacer(modifier = Modifier.height(12.dp))
      }

      Text(
        text = s.appName,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.secondary,
        fontWeight = FontWeight.Bold,
      )

      Spacer(modifier = Modifier.height(4.dp))

      AnimatedContent(
        targetState = step,
        transitionSpec = { fadeIn() togetherWith fadeOut() },
        label = "pinStepHeader",
      ) { currentStep ->
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
          Text(
            text =
              if (currentStep == 1) {
                if (isChangingExisting) s.createNewPinTitle else s.createPinTitle
              } else {
                s.confirmPinTitle
              },
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
          )
          Spacer(modifier = Modifier.height(6.dp))
          Text(
            text =
              if (currentStep == 1) s.createPinDesc
              else s.confirmPinDesc(pinLength),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
          )
        }
      }

      Spacer(modifier = Modifier.height(16.dp))

      if (step == 1) {
        Row(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          listOf(4, 5, 6).forEach { len ->
            val selected = pinLength == len
            FilterChip(
              selected = selected,
              onClick = {
                pinLength = len
                currentInput = ""
                isError = false
                errorMessage = null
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
              modifier = Modifier.testTag("pin_length_chip_$len"),
            )
          }
        }
      } else {
        Spacer(modifier = Modifier.height(40.dp))
      }

      Spacer(modifier = Modifier.height(18.dp))

      PinDotsRow(
        length = pinLength,
        filledCount = currentInput.length,
        isError = isError,
        shakeTrigger = shakeTrigger,
      )

      Spacer(modifier = Modifier.height(10.dp))

      Text(
        text = errorMessage ?: s.pinSavedLocalHint,
        style = MaterialTheme.typography.bodySmall,
        color =
          if (isError) MaterialTheme.colorScheme.error
          else MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
      )

      Spacer(modifier = Modifier.height(22.dp))

      NumericPinKeypad(
        keySize = 68.dp,
        onDigit = { digit ->
          if (currentInput.length < pinLength) {
            isError = false
            errorMessage = null
            val next = currentInput + digit
            currentInput = next
            if (next.length == pinLength) {
              if (step == 1) {
                firstPin = next
                currentInput = ""
                step = 2
              } else {
                if (next == firstPin) {
                  onPinConfirmed(next)
                } else {
                  isError = true
                  errorMessage = s.pinMismatchError
                  shakeTrigger += 1
                  currentInput = ""
                }
              }
            }
          }
        },
        onBackspace = {
          if (currentInput.isNotEmpty()) {
            isError = false
            errorMessage = null
            currentInput = currentInput.dropLast(1)
          }
        },
        onClear = {
          isError = false
          errorMessage = null
          currentInput = ""
        },
      )

      Spacer(modifier = Modifier.height(18.dp))
    }
  }
}
