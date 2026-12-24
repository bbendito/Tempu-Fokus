package com.example.model

import java.util.Calendar
import java.util.Locale

val ALL_DAYS: Set<Int> = setOf(1, 2, 3, 4, 5, 6, 7)
val WEEKDAYS: Set<Int> = setOf(1, 2, 3, 4, 5)
val WEEKEND: Set<Int> = setOf(6, 7)

fun calendarDayOfWeekToIso(calendarDay: Int): Int =
  when (calendarDay) {
    Calendar.MONDAY -> 1
    Calendar.TUESDAY -> 2
    Calendar.WEDNESDAY -> 3
    Calendar.THURSDAY -> 4
    Calendar.FRIDAY -> 5
    Calendar.SATURDAY -> 6
    Calendar.SUNDAY -> 7
    else -> 1
  }

fun previousIsoDay(isoDay: Int): Int = if (isoDay <= 1) 7 else isoDay - 1

fun nextIsoDay(isoDay: Int): Int = if (isoDay >= 7) 1 else isoDay + 1

fun currentIsoDayOfWeek(): Int = calendarDayOfWeekToIso(Calendar.getInstance().get(Calendar.DAY_OF_WEEK))

fun formatCountdownSeconds(totalSeconds: Int): String {
  val safe = totalSeconds.coerceAtLeast(0)
  val mins = safe / 60
  val secs = safe % 60
  return String.format(Locale.getDefault(), "%02d:%02d", mins, secs)
}

enum class SimulatedAppId(val storageKey: String) {
  CALCULATOR("calculator"),
  BROWSER("browser"),
  CAMERA("camera"),
  WHATSAPP("whatsapp"),
  NOTES("notes");

  companion object {
    fun fromKey(key: String): SimulatedAppId =
      entries.firstOrNull { it.storageKey == key } ?: CALCULATOR
  }
}

enum class ScheduleFilterMode(val label: String) {
  ALL_DEVICE_APPS("Aplikasi HP"),
  SCHEDULED("Terjadwal"),
  SIMULATED("Simulasi"),
}

data class InstalledAppInfo(
  val packageName: String,
  val name: String,
  val category: String,
)

data class AppSchedule(
  val scheduleKey: String,
  val name: String,
  val packageName: String,
  val category: String,
  val description: String,
  val startHour: Int,
  val startMinute: Int,
  val endHour: Int,
  val endMinute: Int,
  val enabled: Boolean = true,
  val isRealApp: Boolean = false,
  val simulatedAppId: SimulatedAppId? = null,
  val activeDays: Set<Int> = ALL_DAYS,
) {
  val startTotalMinutes: Int get() = startHour * 60 + startMinute
  val endTotalMinutes: Int get() = endHour * 60 + endMinute

  val isOvernight: Boolean get() = endTotalMinutes <= startTotalMinutes && (startTotalMinutes != endTotalMinutes)
  val isAllDay: Boolean get() = startHour == 0 && startMinute == 0 && endHour == 23 && endMinute == 59

  fun matches(hour: Int, minute: Int, dayOfWeek: Int? = null): Boolean {
    if (!enabled) return false
    val days = if (activeDays.isEmpty()) ALL_DAYS else activeDays
    val current = hour * 60 + minute
    return if (startTotalMinutes == endTotalMinutes) {
      dayOfWeek == null || dayOfWeek in days
    } else if (startTotalMinutes < endTotalMinutes) {
      val dayOk = dayOfWeek == null || dayOfWeek in days
      dayOk && current in startTotalMinutes..endTotalMinutes
    } else {
      when {
        current >= startTotalMinutes -> dayOfWeek == null || dayOfWeek in days
        current <= endTotalMinutes -> dayOfWeek == null || previousIsoDay(dayOfWeek) in days
        else -> false
      }
    }
  }

  fun formattedRange(): String =
    "${formatTime(startHour, startMinute)} – ${formatTime(endHour, endMinute)}"

  fun durationLabel(): String {
    val total =
      if (startTotalMinutes == endTotalMinutes) 24 * 60
      else if (endTotalMinutes > startTotalMinutes) endTotalMinutes - startTotalMinutes
      else (24 * 60 - startTotalMinutes) + endTotalMinutes
    val hours = total / 60
    val mins = total % 60
    return when {
      hours > 0 && mins > 0 -> "${hours}j ${mins}m"
      hours > 0 -> "$hours jam"
      else -> "$mins mnt"
    }
  }
}

data class FocusProfile(
  val id: String,
  val name: String,
  val iconKey: String,
  val schedules: List<AppSchedule>,
  val isBuiltIn: Boolean = false,
)

data class TransitionWarning(
  val currentAppName: String,
  val nextAppName: String?,
  val remainingSeconds: Int,
) {
  val isSwitchingToAnother: Boolean get() = !nextAppName.isNullOrBlank()
}

data class PreKioskCandidate(
  val schedule: AppSchedule,
  val secondsUntilStart: Int,
  val triggerDayIso: Int,
)

enum class PermissionKind(
  val title: String,
  val shortLabel: String,
  val androidSettingName: String,
  val summary: String,
  val disclosureHeadline: String,
  val whyNeeded: String,
  val dataStatement: String,
  val playPolicyNote: String,
) {
  ACCESSIBILITY(
    title = "Layanan Aksesibilitas",
    shortLabel = "Tempu Fokus",
    androidSettingName = "Setelan > Aksesibilitas > Layanan terinstal > Tempu Fokus",
    summary = "Wajib agar saat aplikasi target berjalan, pengguna tidak bisa keluar ke Home atau pindah aplikasi.",
    disclosureHeadline = "Prominent Disclosure: AccessibilityService API",
    whyNeeded =
      "Tempu Fokus menggunakan AccessibilityService API semata-mata untuk memantau nama paket aplikasi yang aktif di layar dan menampilkan pil kunci 5-ketukan di atas aplikasi target. Jika pengguna menekan Home atau berpindah aplikasi saat jadwal berjalan, layanan ini otomatis mengembalikan layar ke aplikasi target.",
    dataStatement =
      "canRetrieveWindowContent=false. FocusKiosk TIDAK membaca isi layar, TIDAK merekam ketikan/sandi, TIDAK mengakses pesan pribadi, dan TIDAK mengirim data ke pihak ketiga.",
    playPolicyNote = "Kepatuhan Google Play: Izin hanya aktif jika Anda menyalakannya secara manual di Setelan Aksesibilitas.",
  ),
  OVERLAY(
    title = "Tampilkan di Atas Aplikasi Lain",
    shortLabel = "Display Over Other Apps",
    androidSettingName = "Setelan > Aplikasi > Akses aplikasi khusus > Tampilkan di atas",
    summary = "Opsional tambahan untuk lapisan pengingat fokus saat menjalankan aplikasi eksternal.",
    disclosureHeadline = "Prominent Disclosure: Overlay Layar (SYSTEM_ALERT_WINDOW)",
    whyNeeded =
      "Izin overlay mendukung tampilan indikator fokus dan dialog pengingat ketika jadwal aplikasi berubah atau berakhir.",
    dataStatement =
      "Overlay tidak menangkap sentuhan dari aplikasi lain dan tidak merekam layar Anda.",
    playPolicyNote = "Dapat dinonaktifkan kapan saja di Setelan Akses Khusus Android.",
  ),
}

data class PermissionState(
  val accessibilityGranted: Boolean = false,
  val overlayGranted: Boolean = false,
) {
  val grantedCount: Int
    get() = listOf(accessibilityGranted, overlayGranted).count { it }

  val allGranted: Boolean get() = grantedCount == 2

  fun isGranted(kind: PermissionKind): Boolean =
    when (kind) {
      PermissionKind.ACCESSIBILITY -> accessibilityGranted
      PermissionKind.OVERLAY -> overlayGranted
    }
}

sealed interface AppScreen {
  data object Loading : AppScreen
  data object LanguageSelection : AppScreen
  data object PasscodeSetup : AppScreen
  data object PermissionsOnboarding : AppScreen
  data object AdminLockGate : AppScreen
  data object AdminDashboard : AppScreen
  data object KioskMode : AppScreen
}

data class LocalNote(
  val id: String,
  val title: String,
  val content: String,
  val timestampLabel: String,
)

data class ChatMessage(
  val id: String,
  val sender: String,
  val text: String,
  val time: String,
  val isOutgoing: Boolean,
)

data class FocusUiState(
  val screen: AppScreen = AppScreen.Loading,
  val language: com.example.ui.i18n.AppLanguage = com.example.ui.i18n.AppLanguage.TETUN,
  val hasSelectedLanguage: Boolean = false,
  val hasPasscode: Boolean = false,
  val hasRecoveryCode: Boolean = false,
  val savedPinLength: Int = 4,
  val onboardingCompleted: Boolean = false,
  val permissions: PermissionState = PermissionState(),
  val installedApps: List<InstalledAppInfo> = emptyList(),
  val isLoadingInstalledApps: Boolean = false,
  val appSearchQuery: String = "",
  val filterMode: ScheduleFilterMode = ScheduleFilterMode.ALL_DEVICE_APPS,
  val schedules: List<AppSchedule> = defaultSimulatedSchedules(),
  val profiles: List<FocusProfile> = defaultBuiltInProfiles(),
  val activeProfileId: String? = null,
  val useSimulatedTime: Boolean = false,
  val simulatedHour: Int = 9,
  val simulatedMinute: Int = 15,
  val simulatedDayOfWeek: Int = currentIsoDayOfWeek(),
  val realHour: Int = 9,
  val realMinute: Int = 0,
  val realSecond: Int = 0,
  val realDayOfWeek: Int = currentIsoDayOfWeek(),
  val countdownWarningMinutes: Int = 1,
  val autoSwitchApps: Boolean = false,
  val preKioskNotificationEnabled: Boolean = true,
  val hasNotificationPermission: Boolean = true,
  val isKioskActive: Boolean = false,
  val lockedPackageOverride: String? = null,
  val lockedAppNameOverride: String? = null,
  val activeAdminTab: Int = 0,
  val editingSchedule: AppSchedule? = null,
  val activeDisclosure: PermissionKind? = null,
  val showKioskPasscodeDialog: Boolean = false,
  val showChangePinDialog: Boolean = false,
  val showResetConfirmDialog: Boolean = false,
  val showForgotPinRecoveryDialog: Boolean = false,
  val showRegenerateRecoveryConfirm: Boolean = false,
  val showCreateProfileDialog: Boolean = false,
  val pendingRecoveryCode: String? = null,
  val pendingRecoveryFromInitialSetup: Boolean = false,
  val secretTapCount: Int = 0,
  val kioskBannerMessage: String? = null,
  val notes: List<LocalNote> = defaultNotes(),
  val toastMessage: String? = null,
) {
  val effectiveHour: Int get() = if (useSimulatedTime) simulatedHour else realHour
  val effectiveMinute: Int get() = if (useSimulatedTime) simulatedMinute else realMinute
  val effectiveSecond: Int get() = if (useSimulatedTime) 0 else realSecond
  val effectiveDayOfWeek: Int get() = if (useSimulatedTime) simulatedDayOfWeek else realDayOfWeek

  val activeScheduledApp: AppSchedule?
    get() {
      val overridePkg = lockedPackageOverride
      if (isKioskActive && !overridePkg.isNullOrBlank()) {
        schedules.firstOrNull { it.packageName == overridePkg }?.let { return it }
        return AppSchedule(
          scheduleKey = "pkg:$overridePkg",
          name = lockedAppNameOverride ?: overridePkg,
          packageName = overridePkg,
          category = "Kunci Instan • Aplikasi HP",
          description = "Aplikasi dikunci langsung oleh Admin tanpa batas jam.",
          startHour = 0,
          startMinute = 0,
          endHour = 23,
          endMinute = 59,
          enabled = true,
          isRealApp = true,
          activeDays = ALL_DAYS,
        )
      }
      return resolveActiveSchedule(schedules, effectiveHour, effectiveMinute, effectiveDayOfWeek)
    }

  val nextScheduledApp: AppSchedule?
    get() = findNextSchedule(schedules, effectiveHour, effectiveMinute, effectiveDayOfWeek)

  val activeTransitionWarning: TransitionWarning?
    get() {
      if (!isKioskActive || lockedPackageOverride != null || countdownWarningMinutes <= 0) return null
      return computeTransitionWarning(
        schedules = schedules,
        hour = effectiveHour,
        minute = effectiveMinute,
        second = effectiveSecond,
        dayOfWeek = effectiveDayOfWeek,
        warningMinutes = countdownWarningMinutes,
      )
    }

  val scheduledRealCount: Int
    get() = schedules.count { it.isRealApp && it.enabled }
}

fun formatTime(hour: Int, minute: Int): String =
  String.format(Locale.getDefault(), "%02d:%02d", hour.coerceIn(0, 23), minute.coerceIn(0, 59))

fun formatClock(hour: Int, minute: Int, second: Int): String =
  String.format(
    Locale.getDefault(),
    "%02d:%02d:%02d",
    hour.coerceIn(0, 23),
    minute.coerceIn(0, 59),
    second.coerceIn(0, 59),
  )

fun resolveActiveSchedule(
  schedules: List<AppSchedule>,
  hour: Int,
  minute: Int,
  dayOfWeek: Int? = null,
): AppSchedule? {
  // Prioritize real installed app schedules over built-in demo schedules
  val realMatch = schedules.firstOrNull { it.isRealApp && it.matches(hour, minute, dayOfWeek) }
  if (realMatch != null) return realMatch
  return schedules.firstOrNull { !it.isRealApp && it.matches(hour, minute, dayOfWeek) }
}

fun findNextSchedule(
  schedules: List<AppSchedule>,
  hour: Int,
  minute: Int,
  dayOfWeek: Int? = null,
): AppSchedule? {
  val enabled = schedules.filter { it.enabled }
  if (enabled.isEmpty()) return null
  val nowMin = hour * 60 + minute
  val baseDay = dayOfWeek ?: currentIsoDayOfWeek()
  var bestSchedule: AppSchedule? = null
  var bestDelta = Int.MAX_VALUE
  enabled.forEach { schedule ->
    val days = if (schedule.activeDays.isEmpty()) ALL_DAYS else schedule.activeDays
    for (dayOffset in 0..7) {
      val checkDay = ((baseDay - 1 + dayOffset) % 7) + 1
      if (dayOfWeek != null && checkDay !in days) continue
      val delta = dayOffset * 1440 + schedule.startTotalMinutes - nowMin
      if (delta > 0 && delta < bestDelta) {
        bestDelta = delta
        bestSchedule = schedule
        break
      }
    }
  }
  return bestSchedule
}

fun computeTransitionWarning(
  schedules: List<AppSchedule>,
  hour: Int,
  minute: Int,
  second: Int,
  dayOfWeek: Int,
  warningMinutes: Int,
): TransitionWarning? {
  if (warningMinutes <= 0) return null
  val active = resolveActiveSchedule(schedules, hour, minute, dayOfWeek) ?: return null
  // All-day (00:00–00:00) schedules never abruptly end unless the next day isn't active
  val nowMin = hour * 60 + minute
  val endDeltaMinutes =
    if (active.startTotalMinutes == active.endTotalMinutes) {
      return null
    } else if (active.endTotalMinutes >= nowMin) {
      active.endTotalMinutes - nowMin
    } else {
      (1440 - nowMin) + active.endTotalMinutes
    }
  // `matches` is inclusive of endMinute, so it ends at the end of endMinute (i.e. +1 minute boundary)
  val remainingSeconds = ((endDeltaMinutes + 1) * 60) - second.coerceIn(0, 59)
  if (remainingSeconds <= 0 || remainingSeconds > warningMinutes * 60) return null

  val nextTotalMin = (active.endTotalMinutes + 1) % 1440
  val nextDay = if (active.endTotalMinutes == 1439 || (active.isOvernight && nowMin >= active.startTotalMinutes)) {
    nextIsoDay(dayOfWeek)
  } else {
    dayOfWeek
  }
  val upcoming = resolveActiveSchedule(schedules, nextTotalMin / 60, nextTotalMin % 60, nextDay)
  val nextName = upcoming?.takeIf { it.scheduleKey != active.scheduleKey }?.name
  return TransitionWarning(
    currentAppName = active.name,
    nextAppName = nextName,
    remainingSeconds = remainingSeconds,
  )
}

fun findPreKioskCandidate(
  schedules: List<AppSchedule>,
  hour: Int,
  minute: Int,
  second: Int,
  dayOfWeek: Int,
  leadMinutes: Int = 5,
): PreKioskCandidate? {
  val enabled = schedules.filter { it.enabled }
  if (enabled.isEmpty()) return null
  val nowSec = (hour * 60 + minute) * 60 + second.coerceIn(0, 59)
  val leadSec = leadMinutes * 60
  var best: PreKioskCandidate? = null
  enabled.forEach { s ->
    val days = if (s.activeDays.isEmpty()) ALL_DAYS else s.activeDays
    // Check today and tomorrow (for starts like 00:02 checked at 23:57)
    for (dayOffset in 0..1) {
      val checkDay = ((dayOfWeek - 1 + dayOffset) % 7) + 1
      if (checkDay !in days) continue
      val startSec = dayOffset * 86400 + s.startTotalMinutes * 60
      val deltaSec = startSec - nowSec
      if (deltaSec in 1..leadSec) {
        if (best == null || deltaSec < best!!.secondsUntilStart) {
          best = PreKioskCandidate(
            schedule = s,
            secondsUntilStart = deltaSec,
            triggerDayIso = checkDay,
          )
        }
      }
    }
  }
  return best
}

fun schedulesOverlap(a: AppSchedule, b: AppSchedule): Boolean {
  if (!a.enabled || !b.enabled || a.scheduleKey == b.scheduleKey) return false
  val aDays = if (a.activeDays.isEmpty()) ALL_DAYS else a.activeDays
  val bDays = if (b.activeDays.isEmpty()) ALL_DAYS else b.activeDays
  if (aDays.intersect(bDays).isEmpty()) return false

  fun intervals(s: AppSchedule): List<IntRange> =
    if (s.startTotalMinutes == s.endTotalMinutes) listOf(0..1439)
    else if (s.startTotalMinutes < s.endTotalMinutes) listOf(s.startTotalMinutes..s.endTotalMinutes)
    else listOf(s.startTotalMinutes..1439, 0..s.endTotalMinutes)

  val aIntervals = intervals(a)
  val bIntervals = intervals(b)
  return aIntervals.any { ar ->
    bIntervals.any { br -> ar.first <= br.last && br.first <= ar.last }
  }
}

fun defaultBuiltInProfiles(): List<FocusProfile> =
  listOf(
    FocusProfile(
      id = "school",
      name = "School Hours",
      iconKey = "school",
      isBuiltIn = true,
      schedules =
        listOf(
          AppSchedule(
            scheduleKey = "sim:calculator",
            name = "Kalkulator (Simulasi)",
            packageName = "com.focuskiosk.sim.calculator",
            category = "Simulasi • Hitung",
            description = "Kalkulator fokus bawaan untuk sesi sekolah.",
            startHour = 7,
            startMinute = 30,
            endHour = 10,
            endMinute = 0,
            enabled = true,
            isRealApp = false,
            simulatedAppId = SimulatedAppId.CALCULATOR,
            activeDays = WEEKDAYS,
          ),
          AppSchedule(
            scheduleKey = "sim:notes",
            name = "Catatan (Simulasi)",
            packageName = "com.focuskiosk.sim.notes",
            category = "Simulasi • Jurnal",
            description = "Ruang catatan fokus selama kelas.",
            startHour = 10,
            startMinute = 1,
            endHour = 12,
            endMinute = 30,
            enabled = true,
            isRealApp = false,
            simulatedAppId = SimulatedAppId.NOTES,
            activeDays = WEEKDAYS,
          ),
        ),
    ),
    FocusProfile(
      id = "work",
      name = "Work Hours",
      iconKey = "work",
      isBuiltIn = true,
      schedules =
        listOf(
          AppSchedule(
            scheduleKey = "sim:browser",
            name = "Browser (Simulasi)",
            packageName = "com.focuskiosk.sim.browser",
            category = "Simulasi • Web Aman",
            description = "Peramban fokus untuk jam kerja.",
            startHour = 8,
            startMinute = 0,
            endHour = 12,
            endMinute = 0,
            enabled = true,
            isRealApp = false,
            simulatedAppId = SimulatedAppId.BROWSER,
            activeDays = WEEKDAYS,
          ),
          AppSchedule(
            scheduleKey = "sim:notes",
            name = "Catatan (Simulasi)",
            packageName = "com.focuskiosk.sim.notes",
            category = "Simulasi • Jurnal",
            description = "Catatan kerja harian.",
            startHour = 13,
            startMinute = 0,
            endHour = 17,
            endMinute = 0,
            enabled = true,
            isRealApp = false,
            simulatedAppId = SimulatedAppId.NOTES,
            activeDays = WEEKDAYS,
          ),
        ),
    ),
    FocusProfile(
      id = "study",
      name = "Study Time",
      iconKey = "study",
      isBuiltIn = true,
      schedules =
        listOf(
          AppSchedule(
            scheduleKey = "sim:notes",
            name = "Catatan (Simulasi)",
            packageName = "com.focuskiosk.sim.notes",
            category = "Simulasi • Jurnal",
            description = "Fokus belajar malam hari.",
            startHour = 19,
            startMinute = 0,
            endHour = 21,
            endMinute = 0,
            enabled = true,
            isRealApp = false,
            simulatedAppId = SimulatedAppId.NOTES,
            activeDays = ALL_DAYS,
          ),
        ),
    ),
  )

fun defaultSimulatedSchedules(): List<AppSchedule> =
  listOf(
    AppSchedule(
      scheduleKey = "sim:calculator",
      name = "Kalkulator (Simulasi)",
      packageName = "com.focuskiosk.sim.calculator",
      category = "Simulasi • Hitung",
      description = "Kalkulator fokus bawaan untuk demo di dalam FocusKiosk.",
      startHour = 8,
      startMinute = 0,
      endHour = 10,
      endMinute = 0,
      enabled = false,
      isRealApp = false,
      simulatedAppId = SimulatedAppId.CALCULATOR,
    ),
    AppSchedule(
      scheduleKey = "sim:browser",
      name = "Browser (Simulasi)",
      packageName = "com.focuskiosk.sim.browser",
      category = "Simulasi • Web Aman",
      description = "Peramban edukasi bawaan bebas distraksi.",
      startHour = 10,
      startMinute = 1,
      endHour = 12,
      endMinute = 0,
      enabled = false,
      isRealApp = false,
      simulatedAppId = SimulatedAppId.BROWSER,
    ),
    AppSchedule(
      scheduleKey = "sim:camera",
      name = "Kamera (Simulasi)",
      packageName = "com.focuskiosk.sim.camera",
      category = "Simulasi • Dokumentasi",
      description = "Viewfinder simulasi tanpa izin kamera asli.",
      startHour = 13,
      startMinute = 0,
      endHour = 15,
      endMinute = 0,
      enabled = false,
      isRealApp = false,
      simulatedAppId = SimulatedAppId.CAMERA,
    ),
    AppSchedule(
      scheduleKey = "sim:whatsapp",
      name = "WhatsApp (Simulasi)",
      packageName = "com.focuskiosk.sim.whatsapp",
      category = "Simulasi • Komunikasi",
      description = "Obrolan demo terjadwal di dalam aplikasi.",
      startHour = 15,
      startMinute = 1,
      endHour = 17,
      endMinute = 0,
      enabled = false,
      isRealApp = false,
      simulatedAppId = SimulatedAppId.WHATSAPP,
    ),
    AppSchedule(
      scheduleKey = "sim:notes",
      name = "Catatan (Simulasi)",
      packageName = "com.focuskiosk.sim.notes",
      category = "Simulasi • Jurnal",
      description = "Ruang catatan fokus lokal di dalam FocusKiosk.",
      startHour = 19,
      startMinute = 0,
      endHour = 21,
      endMinute = 0,
      enabled = false,
      isRealApp = false,
      simulatedAppId = SimulatedAppId.NOTES,
    ),
  )

fun defaultNotes(): List<LocalNote> =
  listOf(
    LocalNote(
      id = "note-1",
      title = "Checklist Sesi Fokus",
      content = "Pilih aplikasi asli di tab Aplikasi HP untuk menguncinya sesuai jam atau secara instan.",
      timestampLabel = "Panduan FocusKiosk",
    ),
    LocalNote(
      id = "note-2",
      title = "Cara Membuka Kunci Admin",
      content = "Saat aplikasi eksternal berjalan dan terkunci, ketuk pil kecil FocusKiosk di bagian atas layar sebanyak 5 kali berturut-turut untuk memunculkan PIN Admin.",
      timestampLabel = "Keamanan Admin",
    ),
  )
