package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Language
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.i18n.AppLanguage
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.TealSecondary

@Composable
fun LanguageSelectionScreen(
  initialLanguage: AppLanguage,
  onLanguageConfirmed: (AppLanguage) -> Unit,
) {
  var selected by remember { mutableStateOf(initialLanguage) }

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
          .padding(horizontal = 24.dp, vertical = 20.dp)
          .navigationBarsPadding(),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Spacer(modifier = Modifier.height(6.dp))

      Row(
        modifier =
          Modifier
            .clip(RoundedCornerShape(50))
            .background(MaterialTheme.colorScheme.secondaryContainer)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Icon(
          imageVector = Icons.Rounded.Language,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.secondary,
          modifier = Modifier.size(16.dp),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
          text = "Tempu Fokus",
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSecondaryContainer,
          fontWeight = FontWeight.Bold,
        )
      }

      Spacer(modifier = Modifier.height(18.dp))

      Surface(
        modifier =
          Modifier
            .fillMaxWidth()
            .height(168.dp),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        tonalElevation = 1.dp,
      ) {
        Image(
          painter = painterResource(id = R.drawable.img_kiosk_hero_1797905774754),
          contentDescription = "Tempu Fokus",
          contentScale = ContentScale.Crop,
          modifier = Modifier.fillMaxSize(),
        )
      }

      Spacer(modifier = Modifier.height(24.dp))

      Text(
        text = "Hili Lian / Pilih Bahasa / Language",
        style = MaterialTheme.typography.headlineSmall,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurface,
        textAlign = TextAlign.Center,
      )
      Spacer(modifier = Modifier.height(8.dp))
      Text(
        text =
          when (selected) {
            AppLanguage.TETUN ->
              "Hili lian ne'ebé ita hakarak uza iha Tempu Fokus. Ita bele troka fali iha Konfigurasaun."
            AppLanguage.INDONESIAN ->
              "Pilih bahasa yang ingin Anda gunakan di Tempu Fokus. Anda dapat mengubahnya lagi di Pengaturan."
            AppLanguage.ENGLISH ->
              "Choose the language you want to use in Tempu Fokus. You can change it anytime in Settings."
          },
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
      )

      Spacer(modifier = Modifier.height(24.dp))

      AppLanguage.entries.forEachIndexed { idx, lang ->
        val isSelected = selected == lang
        LanguageChoiceCard(
          language = lang,
          selected = isSelected,
          onClick = { selected = lang },
          modifier = Modifier.testTag("select_language_${lang.code}"),
        )
        if (idx < AppLanguage.entries.lastIndex) {
          Spacer(modifier = Modifier.height(12.dp))
        }
      }

      Spacer(modifier = Modifier.weight(1f, fill = true))
      Spacer(modifier = Modifier.height(24.dp))

      Button(
        onClick = { onLanguageConfirmed(selected) },
        modifier =
          Modifier
            .fillMaxWidth()
            .height(54.dp)
            .testTag("confirm_language_button"),
        shape = RoundedCornerShape(16.dp),
        colors =
          ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
          ),
      ) {
        Text(
          text =
            when (selected) {
              AppLanguage.TETUN -> "Kontinua"
              AppLanguage.INDONESIAN -> "Lanjutkan"
              AppLanguage.ENGLISH -> "Continue"
            },
          style = MaterialTheme.typography.labelLarge,
          fontWeight = FontWeight.Bold,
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

@Composable
private fun LanguageChoiceCard(
  language: AppLanguage,
  selected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val borderColor by
    animateColorAsState(
      targetValue = if (selected) TealSecondary else MaterialTheme.colorScheme.outlineVariant,
      label = "langBorder",
    )
  val badgeBg by
    animateColorAsState(
      targetValue =
        if (selected) TealSecondary else MaterialTheme.colorScheme.primaryContainer,
      label = "langBadgeBg",
    )
  val badgeFg by
    animateColorAsState(
      targetValue =
        if (selected) MaterialTheme.colorScheme.onSecondary else MaterialTheme.colorScheme.primary,
      label = "langBadgeFg",
    )

  Surface(
    onClick = onClick,
    modifier = modifier.fillMaxWidth(),
    shape = RoundedCornerShape(20.dp),
    color = MaterialTheme.colorScheme.surface,
    tonalElevation = if (selected) 2.dp else 0.dp,
    border = BorderStroke(if (selected) 2.dp else 1.dp, borderColor),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 18.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
        Box(
          modifier =
            Modifier
              .size(48.dp)
              .clip(RoundedCornerShape(14.dp))
              .background(badgeBg),
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text = language.badge,
            fontFamily = JetBrainsMono,
            fontWeight = FontWeight.Bold,
            color = badgeFg,
          )
        }
        Spacer(modifier = Modifier.width(14.dp))
        Column {
          Text(
            text = language.displayName,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Text(
            text = language.subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      if (selected) {
        Icon(
          imageVector = Icons.Rounded.CheckCircle,
          contentDescription = null,
          tint = TealSecondary,
          modifier = Modifier.size(26.dp),
        )
      } else {
        Box(
          modifier =
            Modifier
              .size(24.dp)
              .clip(CircleShape)
              .background(MaterialTheme.colorScheme.surfaceContainerHigh),
        )
      }
    }
  }
}
