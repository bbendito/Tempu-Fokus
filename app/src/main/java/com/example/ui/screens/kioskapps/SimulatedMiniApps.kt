package com.example.ui.screens.kioskapps

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Article
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Cameraswitch
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.AppSchedule
import com.example.model.ChatMessage
import com.example.model.LocalNote
import com.example.ui.components.SimulatedAppBadge
import com.example.ui.theme.AppBrowserColor
import com.example.ui.theme.AppCalcColor
import com.example.ui.theme.AppNotesColor
import com.example.ui.theme.AppWhatsAppColor
import com.example.ui.theme.JetBrainsMono
import java.util.Locale
import java.util.UUID
import kotlinx.coroutines.delay

// =========================================================
// 1. KALKULATOR (Working Arithmetic Mini App)
// =========================================================
@Composable
fun SimulatedCalculatorApp() {
  var display by remember { mutableStateOf("0") }
  var expression by remember { mutableStateOf("") }
  var storedOperand by remember { mutableStateOf<Double?>(null) }
  var pendingOp by remember { mutableStateOf<String?>(null) }
  var resetOnNextDigit by remember { mutableStateOf(false) }

  fun formatResult(value: Double): String {
    if (value.isInfinite() || value.isNaN()) return "Error"
    return if (value % 1.0 == 0.0 && kotlin.math.abs(value) < 1e12) {
      value.toLong().toString()
    } else {
      String.format(Locale.US, "%.6f", value).trimEnd('0').trimEnd('.')
    }
  }

  fun compute(a: Double, b: Double, op: String): Double =
    when (op) {
      "+" -> a + b
      "−" -> a - b
      "×" -> a * b
      "÷" -> if (b == 0.0) Double.NaN else a / b
      else -> b
    }

  fun onButtonPress(key: String) {
    when (key) {
      "C" -> {
        display = "0"
        expression = ""
        storedOperand = null
        pendingOp = null
        resetOnNextDigit = false
      }
      "⌫" -> {
        display = if (display.length > 1) display.dropLast(1) else "0"
      }
      "%" -> {
        val current = display.toDoubleOrNull() ?: return
        display = formatResult(current / 100.0)
      }
      "+", "−", "×", "÷" -> {
        val current = display.toDoubleOrNull() ?: 0.0
        val result =
          if (storedOperand != null && pendingOp != null && !resetOnNextDigit) {
            compute(storedOperand!!, current, pendingOp!!)
          } else {
            current
          }
        storedOperand = result
        pendingOp = key
        display = formatResult(result)
        expression = "${formatResult(result)} $key"
        resetOnNextDigit = true
      }
      "=" -> {
        val a = storedOperand ?: return
        val op = pendingOp ?: return
        val b = display.toDoubleOrNull() ?: 0.0
        val result = compute(a, b, op)
        expression = "${formatResult(a)} $op ${formatResult(b)} ="
        display = formatResult(result)
        storedOperand = null
        pendingOp = null
        resetOnNextDigit = true
      }
      "." -> {
        if (resetOnNextDigit) {
          display = "0."
          resetOnNextDigit = false
        } else if (!display.contains(".")) {
          display += "."
        }
      }
      else -> {
        if (resetOnNextDigit || display == "0" || display == "Error") {
          display = key
          resetOnNextDigit = false
        } else if (display.length < 14) {
          display += key
        }
      }
    }
  }

  val keys =
    listOf(
      listOf("C", "⌫", "%", "÷"),
      listOf("7", "8", "9", "×"),
      listOf("4", "5", "6", "−"),
      listOf("1", "2", "3", "+"),
      listOf("0", ".", "="),
    )

  Column(
    modifier =
      Modifier
        .fillMaxSize()
        .background(MaterialTheme.colorScheme.background)
        .padding(18.dp),
    verticalArrangement = Arrangement.Bottom,
  ) {
    Surface(
      modifier = Modifier.fillMaxWidth(),
      shape = RoundedCornerShape(24.dp),
      color = MaterialTheme.colorScheme.surface,
      tonalElevation = 2.dp,
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
      Column(
        modifier = Modifier.fillMaxWidth().padding(22.dp),
        horizontalAlignment = Alignment.End,
      ) {
        Text(
          text = expression.ifBlank { "Kalkulator Fokus" },
          fontFamily = JetBrainsMono,
          fontSize = 15.sp,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Spacer(modifier = Modifier.height(10.dp))
        Text(
          text = display,
          fontFamily = JetBrainsMono,
          fontSize = 42.sp,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.onSurface,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.testTag("calc_display"),
        )
      }
    }

    Spacer(modifier = Modifier.height(20.dp))

    keys.forEach { row ->
      Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        row.forEach { key ->
          val isOperator = key in listOf("÷", "×", "−", "+")
          val isEquals = key == "="
          val isAction = key in listOf("C", "⌫", "%")
          val weight = if (key == "0") 2f else 1f
          val bgColor =
            when {
              isEquals -> AppCalcColor
              isOperator -> AppCalcColor.copy(alpha = 0.14f)
              isAction -> MaterialTheme.colorScheme.surfaceContainerHigh
              else -> MaterialTheme.colorScheme.surface
            }
          val fgColor =
            when {
              isEquals -> Color.White
              isOperator -> AppCalcColor
              else -> MaterialTheme.colorScheme.onSurface
            }

          Surface(
            onClick = { onButtonPress(key) },
            modifier =
              Modifier
                .weight(weight)
                .height(64.dp)
                .testTag("calc_key_$key"),
            shape = RoundedCornerShape(18.dp),
            color = bgColor,
            tonalElevation = if (!isEquals) 1.dp else 0.dp,
            border =
              if (!isEquals && !isOperator) {
                BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
              } else null,
          ) {
            Box(contentAlignment = Alignment.Center) {
              Text(
                text = key,
                fontFamily = JetBrainsMono,
                fontSize = 22.sp,
                fontWeight = FontWeight.SemiBold,
                color = fgColor,
              )
            }
          }
        }
      }
    }
    Spacer(modifier = Modifier.height(6.dp))
  }
}

// =========================================================
// 2. BROWSER (Safe Learning Browser Simulator)
// =========================================================
private data class SafeSite(
  val title: String,
  val url: String,
  val summary: String,
  val badge: String,
)

@Composable
fun SimulatedBrowserApp() {
  val safeSites =
    remember {
      listOf(
        SafeSite(
          title = "Portal Edukasi Nasional",
          url = "https://rumah.belajar.id",
          summary = "Modul ringkasan Matematika, Sains, Bahasa Indonesia, dan latihan interaktif yang disetujui sekolah.",
          badge = "DISETUJUI",
        ),
        SafeSite(
          title = "Ensiklopedia Sains Terbuka",
          url = "https://ensiklopedia-belajar.org",
          summary = "Artikel referensi terkurasi tentang tata surya, energi terbarukan, dan sejarah dunia.",
          badge = "EDUKASI",
        ),
        SafeSite(
          title = "Perpustakaan Digital",
          url = "https://buku.edu.local",
          summary = "Kumpulan e-book panduan belajar mandiri untuk sesi kiosk bebas gangguan media sosial.",
          badge = "OFFLINE",
        ),
      )
    }
  var selectedSite by remember { mutableStateOf(safeSites.first()) }

  Column(
    modifier =
      Modifier
        .fillMaxSize()
        .background(MaterialTheme.colorScheme.background)
        .padding(16.dp),
  ) {
    // Locked URL Bar
    Surface(
      modifier = Modifier.fillMaxWidth(),
      shape = RoundedCornerShape(16.dp),
      color = MaterialTheme.colorScheme.surface,
      border = BorderStroke(1.dp, AppBrowserColor.copy(alpha = 0.4f)),
    ) {
      Row(
        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Icon(
          imageVector = Icons.Rounded.Lock,
          contentDescription = null,
          tint = AppBrowserColor,
          modifier = Modifier.size(16.dp),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
          text = selectedSite.url,
          fontFamily = JetBrainsMono,
          fontSize = 12.sp,
          color = MaterialTheme.colorScheme.onSurface,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.weight(1f),
        )
        Surface(
          shape = RoundedCornerShape(50),
          color = AppBrowserColor.copy(alpha = 0.14f),
        ) {
          Text(
            text = "SAFE MODE",
            style = MaterialTheme.typography.labelSmall,
            fontSize = 9.sp,
            color = AppBrowserColor,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
          )
        }
      }
    }

    Spacer(modifier = Modifier.height(14.dp))

    // Active Article Preview Card
    Surface(
      modifier = Modifier.fillMaxWidth(),
      shape = RoundedCornerShape(22.dp),
      color = MaterialTheme.colorScheme.surface,
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
      Column(modifier = Modifier.padding(18.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Box(
            modifier =
              Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(AppBrowserColor.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector =
                when (selectedSite) {
                  safeSites[0] -> Icons.Rounded.School
                  safeSites[1] -> Icons.Rounded.Science
                  else -> Icons.Rounded.Article
                },
              contentDescription = null,
              tint = AppBrowserColor,
              modifier = Modifier.size(24.dp),
            )
          }
          Spacer(modifier = Modifier.width(12.dp))
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = selectedSite.title,
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
              text = "Daftar Putih Admin • Simulasi Browser",
              style = MaterialTheme.typography.bodySmall,
              color = AppBrowserColor,
            )
          }
        }
        Spacer(modifier = Modifier.height(12.dp))
        Text(
          text = selectedSite.summary,
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(14.dp))
        Box(
          modifier =
            Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(14.dp))
              .background(MaterialTheme.colorScheme.surfaceContainerLow)
              .padding(14.dp),
        ) {
          Text(
            text = "Akses ke situs di luar whitelist otomatis diblokir selama jadwal Browser aktif.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    }

    Spacer(modifier = Modifier.height(18.dp))

    Text(
      text = "Bookmark Diizinkan",
      style = MaterialTheme.typography.titleSmall,
      color = MaterialTheme.colorScheme.onSurface,
    )
    Spacer(modifier = Modifier.height(10.dp))

    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
      items(safeSites) { site ->
        val isCurrent = site == selectedSite
        Surface(
          onClick = { selectedSite = site },
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(16.dp),
          color = MaterialTheme.colorScheme.surface,
          border =
            BorderStroke(
              width = if (isCurrent) 1.5.dp else 1.dp,
              color = if (isCurrent) AppBrowserColor else MaterialTheme.colorScheme.outlineVariant,
            ),
        ) {
          Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(
              imageVector = if (isCurrent) Icons.Rounded.Public else Icons.Rounded.Bookmark,
              contentDescription = null,
              tint = AppBrowserColor,
              modifier = Modifier.size(20.dp),
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = site.title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
              )
              Text(
                text = site.url,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            Text(
              text = site.badge,
              style = MaterialTheme.typography.labelSmall,
              fontSize = 10.sp,
              color = AppBrowserColor,
              fontWeight = FontWeight.Bold,
            )
          }
        }
      }
    }
  }
}

// =========================================================
// 3. KAMERA (Safe Simulated Viewfinder - No Real Permission)
// =========================================================
@Composable
fun SimulatedCameraApp() {
  var photoCount by remember { mutableIntStateOf(0) }
  var flashTrigger by remember { mutableStateOf(false) }
  var lensLabel by remember { mutableStateOf("1x") }

  LaunchedEffect(flashTrigger) {
    if (flashTrigger) {
      delay(160L)
      flashTrigger = false
    }
  }

  Column(
    modifier =
      Modifier
        .fillMaxSize()
        .background(Color(0xFF0A0D14))
        .padding(16.dp),
  ) {
    // Viewfinder Area
    Box(
      modifier =
        Modifier
          .weight(1f)
          .fillMaxWidth()
          .clip(RoundedCornerShape(26.dp))
          .background(
            Brush.linearGradient(
              colors = listOf(Color(0xFF1E1B4B), Color(0xFF0F172A), Color(0xFF134E4A)),
            ),
          ),
    ) {
      // Subtle rule-of-thirds grid
      Canvas(modifier = Modifier.fillMaxSize()) {
        val gridColor = Color.White.copy(alpha = 0.14f)
        drawLine(gridColor, Offset(size.width / 3f, 0f), Offset(size.width / 3f, size.height), 1.5f)
        drawLine(gridColor, Offset(size.width * 2f / 3f, 0f), Offset(size.width * 2f / 3f, size.height), 1.5f)
        drawLine(gridColor, Offset(0f, size.height / 3f), Offset(size.width, size.height / 3f), 1.5f)
        drawLine(gridColor, Offset(0f, size.height * 2f / 3f), Offset(size.width, size.height * 2f / 3f), 1.5f)
      }

      // Top Viewfinder Status
      Row(
        modifier = Modifier.fillMaxWidth().padding(16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Surface(
          shape = RoundedCornerShape(50),
          color = Color.Black.copy(alpha = 0.45f),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(
              imageVector = Icons.Rounded.FlashOn,
              contentDescription = null,
              tint = Color(0xFFFBBF24),
              modifier = Modifier.size(14.dp),
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
              text = "SIMULASI VIEWFINDER",
              fontFamily = JetBrainsMono,
              fontSize = 10.sp,
              color = Color.White,
            )
          }
        }

        Surface(
          shape = RoundedCornerShape(50),
          color = Color.Black.copy(alpha = 0.45f),
        ) {
          Text(
            text = lensLabel,
            fontFamily = JetBrainsMono,
            fontSize = 11.sp,
            color = Color.White,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
          )
        }
      }

      // Center focus reticle
      Box(
        modifier =
          Modifier
            .size(120.dp)
            .align(Alignment.Center)
            .border(1.5.dp, Color.White.copy(alpha = 0.45f), RoundedCornerShape(20.dp)),
        contentAlignment = Alignment.Center,
      ) {
        Text(
          text = "Fokus Siap",
          style = MaterialTheme.typography.labelSmall,
          color = Color.White.copy(alpha = 0.72f),
        )
      }

      // Capture flash overlay
      androidx.compose.animation.AnimatedVisibility(
        visible = flashTrigger,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = Modifier.fillMaxSize(),
      ) {
        Box(modifier = Modifier.fillMaxSize().background(Color.White.copy(alpha = 0.75f)))
      }

      Text(
        text = "Mode dokumentasi aman tanpa izin kamera asli.",
        style = MaterialTheme.typography.bodySmall,
        color = Color.White.copy(alpha = 0.65f),
        modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 16.dp),
      )
    }

    Spacer(modifier = Modifier.height(22.dp))

    // Shutter controls
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 8.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Surface(
        modifier = Modifier.size(54.dp),
        shape = RoundedCornerShape(14.dp),
        color = Color.White.copy(alpha = 0.14f),
      ) {
        Box(contentAlignment = Alignment.Center) {
          Text(
            text = "$photoCount",
            fontFamily = JetBrainsMono,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            color = Color.White,
          )
        }
      }

      // Big Shutter Button
      Box(
        modifier =
          Modifier
            .size(74.dp)
            .clip(CircleShape)
            .border(4.dp, Color.White, CircleShape)
            .padding(6.dp)
            .clip(CircleShape)
            .background(Color.White)
            .clickable {
              photoCount += 1
              flashTrigger = true
            }
            .testTag("sim_camera_shutter"),
      )

      IconButton(
        onClick = { lensLabel = if (lensLabel == "1x") "0.5x" else "1x" },
        modifier =
          Modifier
            .size(54.dp)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.14f)),
      ) {
        Icon(
          imageVector = Icons.Rounded.Cameraswitch,
          contentDescription = "Ganti lensa simulasi",
          tint = Color.White,
        )
      }
    }
    Spacer(modifier = Modifier.height(10.dp))
  }
}

// =========================================================
// 4. WHATSAPP (Interactive Chat Simulator)
// =========================================================
@Composable
fun SimulatedWhatsAppApp(currentTimeLabel: String) {
  var messages by remember {
    mutableStateOf(
      listOf(
        ChatMessage(
          id = "m1",
          sender = "Koordinator Kelas",
          text = "Halo, jam komunikasi WhatsApp aktif sesuai jadwal. Silakan kirim laporan progres tugas.",
          time = "15:02",
          isOutgoing = false,
        ),
        ChatMessage(
          id = "m2",
          sender = "Anda",
          text = "Baik, latihan matematika selesai menggunakan Kalkulator fokus.",
          time = "15:04",
          isOutgoing = true,
        ),
      ),
    )
  }
  var draft by remember { mutableStateOf("") }

  Column(
    modifier =
      Modifier
        .fillMaxSize()
        .background(Color(0xFFECE5DD)),
  ) {
    Surface(
      modifier = Modifier.fillMaxWidth(),
      color = AppWhatsAppColor,
    ) {
      Row(
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Box(
          modifier =
            Modifier
              .size(38.dp)
              .clip(CircleShape)
              .background(Color.White.copy(alpha = 0.25f)),
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text = "KK",
            style = MaterialTheme.typography.titleSmall,
            color = Color.White,
            fontWeight = FontWeight.Bold,
          )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column {
          Text(
            text = "Koordinator Kelas (Simulasi)",
            style = MaterialTheme.typography.titleSmall,
            color = Color.White,
          )
          Text(
            text = "Hanya kontak terverifikasi • Aktif",
            style = MaterialTheme.typography.bodySmall,
            color = Color.White.copy(alpha = 0.85f),
          )
        }
      }
    }

    LazyColumn(
      modifier = Modifier.weight(1f).fillMaxWidth(),
      contentPadding = PaddingValues(14.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      items(messages, key = { it.id }) { msg ->
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = if (msg.isOutgoing) Arrangement.End else Arrangement.Start,
        ) {
          Surface(
            shape = RoundedCornerShape(16.dp),
            color = if (msg.isOutgoing) Color(0xFFDCF8C6) else Color.White,
            shadowElevation = 0.5.dp,
            modifier = Modifier.fillMaxWidth(0.8f),
          ) {
            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
              Text(
                text = msg.text,
                style = MaterialTheme.typography.bodyMedium,
                color = Color(0xFF111827),
              )
              Spacer(modifier = Modifier.height(3.dp))
              Text(
                text = msg.time,
                fontFamily = JetBrainsMono,
                fontSize = 10.sp,
                color = Color(0xFF6B7280),
                modifier = Modifier.align(Alignment.End),
              )
            }
          }
        }
      }
    }

    Row(
      modifier =
        Modifier
          .fillMaxWidth()
          .background(Color(0xFFF0F2F5))
          .padding(horizontal = 10.dp, vertical = 8.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      OutlinedTextField(
        value = draft,
        onValueChange = { draft = it },
        placeholder = { Text("Ketik pesan simulasi...") },
        singleLine = true,
        shape = RoundedCornerShape(24.dp),
        modifier = Modifier.weight(1f),
      )
      Spacer(modifier = Modifier.width(8.dp))
      Button(
        onClick = {
          if (draft.isNotBlank()) {
            messages =
              messages +
                ChatMessage(
                  id = UUID.randomUUID().toString(),
                  sender = "Anda",
                  text = draft.trim(),
                  time = currentTimeLabel,
                  isOutgoing = true,
                )
            draft = ""
          }
        },
        shape = CircleShape,
        contentPadding = PaddingValues(0.dp),
        colors = ButtonDefaults.buttonColors(containerColor = AppWhatsAppColor),
        modifier = Modifier.size(48.dp),
      ) {
        Icon(
          imageVector = Icons.AutoMirrored.Rounded.Send,
          contentDescription = "Kirim pesan simulasi",
          tint = Color.White,
        )
      }
    }
  }
}

// =========================================================
// 5. CATATAN (Persistent Local Notes Mini App)
// =========================================================
@Composable
fun SimulatedNotesApp(
  notes: List<LocalNote>,
  onAddNote: (String, String) -> Unit,
  onDeleteNote: (String) -> Unit,
) {
  var title by remember { mutableStateOf("") }
  var content by remember { mutableStateOf("") }

  Column(
    modifier =
      Modifier
        .fillMaxSize()
        .background(MaterialTheme.colorScheme.background)
        .padding(16.dp),
  ) {
    Surface(
      modifier = Modifier.fillMaxWidth(),
      shape = RoundedCornerShape(20.dp),
      color = MaterialTheme.colorScheme.surface,
      border = BorderStroke(1.dp, AppNotesColor.copy(alpha = 0.4f)),
    ) {
      Column(modifier = Modifier.padding(14.dp)) {
        Text(
          text = "Tambah Catatan Fokus",
          style = MaterialTheme.typography.titleSmall,
          color = AppNotesColor,
        )
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedTextField(
          value = title,
          onValueChange = { title = it },
          label = { Text("Judul") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedTextField(
          value = content,
          onValueChange = { content = it },
          label = { Text("Isi catatan") },
          maxLines = 3,
          modifier = Modifier.fillMaxWidth(),
        )
        Spacer(modifier = Modifier.height(10.dp))
        Button(
          onClick = {
            if (content.isNotBlank() || title.isNotBlank()) {
              onAddNote(title, content.ifBlank { title })
              title = ""
              content = ""
            }
          },
          modifier = Modifier.fillMaxWidth().height(48.dp),
          shape = RoundedCornerShape(14.dp),
          colors = ButtonDefaults.buttonColors(containerColor = AppNotesColor),
        ) {
          Icon(Icons.Rounded.Add, contentDescription = null)
          Spacer(modifier = Modifier.width(6.dp))
          Text("Simpan Catatan Lokal")
        }
      }
    }

    Spacer(modifier = Modifier.height(16.dp))
    Text(
      text = "Catatan Tersimpan (${notes.size})",
      style = MaterialTheme.typography.titleSmall,
      color = MaterialTheme.colorScheme.onSurface,
    )
    Spacer(modifier = Modifier.height(8.dp))

    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
      items(notes, key = { it.id }) { note ->
        Surface(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(16.dp),
          color = MaterialTheme.colorScheme.surface,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
          Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.Top,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = note.title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
              )
              Spacer(modifier = Modifier.height(4.dp))
              Text(
                text = note.content,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Spacer(modifier = Modifier.height(6.dp))
              Text(
                text = note.timestampLabel,
                style = MaterialTheme.typography.labelSmall,
                color = AppNotesColor,
              )
            }
            IconButton(onClick = { onDeleteNote(note.id) }) {
              Icon(
                imageVector = Icons.Rounded.DeleteOutline,
                contentDescription = "Hapus catatan",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
      }
    }
  }
}

// =========================================================
// 6. STANDBY (No App Scheduled Right Now)
// =========================================================
@Composable
fun SimulatedStandbyScreen(
  clockLabel: String,
  isSimulatedTime: Boolean,
  nextApp: AppSchedule?,
) {
  val s = com.example.ui.i18n.LocalAppStrings.current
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
    Surface(
      modifier = Modifier.fillMaxWidth().height(172.dp),
      shape = RoundedCornerShape(24.dp),
      color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
      Image(
        painter = painterResource(id = R.drawable.img_kiosk_hero_1797905774754),
        contentDescription = s.standbyFocusScreen,
        contentScale = ContentScale.Crop,
        modifier = Modifier.fillMaxSize(),
      )
    }

    Spacer(modifier = Modifier.height(22.dp))

    Text(
      text = clockLabel,
      fontFamily = JetBrainsMono,
      fontSize = 48.sp,
      fontWeight = FontWeight.Bold,
      color = MaterialTheme.colorScheme.primary,
    )
    Spacer(modifier = Modifier.height(4.dp))
    Text(
      text = if (isSimulatedTime) s.standbySimTime else s.standbyFocusScreen,
      style = MaterialTheme.typography.titleMedium,
      color = MaterialTheme.colorScheme.onSurface,
      textAlign = TextAlign.Center,
    )
    Spacer(modifier = Modifier.height(6.dp))
    Text(
      text = s.standbyDesc,
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      textAlign = TextAlign.Center,
    )

    if (nextApp != null) {
      Spacer(modifier = Modifier.height(22.dp))
      Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
      ) {
        Row(
          modifier = Modifier.padding(16.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          if (nextApp.isRealApp) {
            com.example.ui.components.RealAppIconBadge(
              packageName = nextApp.packageName,
              appName = nextApp.name,
              size = 48.dp,
            )
          } else {
            SimulatedAppBadge(
              appId = nextApp.simulatedAppId ?: com.example.model.SimulatedAppId.CALCULATOR,
              size = 48.dp,
            )
          }
          Spacer(modifier = Modifier.width(12.dp))
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = s.nextScheduleLabel,
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.secondary,
            )
            Text(
              text = nextApp.name,
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.onSurface,
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(
                imageVector = Icons.Rounded.Schedule,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(14.dp),
              )
              Spacer(modifier = Modifier.width(4.dp))
              Text(
                text = nextApp.formattedRange(),
                fontFamily = JetBrainsMono,
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
      }
    }

    Spacer(modifier = Modifier.height(18.dp))
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
    Spacer(modifier = Modifier.height(12.dp))
    Text(
      text = s.adminUnlockFooterHint,
      style = MaterialTheme.typography.bodySmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      textAlign = TextAlign.Center,
    )
  }
}
