package com.example.kiosk

import android.accessibilityservice.AccessibilityService
import android.annotation.SuppressLint
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.util.TypedValue
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import com.example.MainActivity
import com.example.data.FocusKioskRepository
import com.example.data.StoredKioskData
import com.example.model.TransitionWarning
import com.example.model.calendarDayOfWeekToIso
import com.example.model.computeTransitionWarning
import com.example.model.findPreKioskCandidate
import com.example.model.formatCountdownSeconds
import com.example.model.formatTime
import com.example.model.resolveActiveSchedule
import java.util.Calendar
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class FocusKioskAccessibilityService : AccessibilityService() {

  private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
  private val handler = Handler(Looper.getMainLooper())
  private var windowManager: WindowManager? = null
  private var overlayView: View? = null
  private var overlayLabel: TextView? = null
  private var overlayParams: WindowManager.LayoutParams? = null
  private var overlayWarningActive: Boolean = false
  private var lastRelaunchAtMs: Long = 0L
  private var lastSystemUiBlockAtMs: Long = 0L
  private var allowedPackages: Set<String> = emptySet()
  private var homeLauncherPackages: Set<String> = emptySet()
  @Volatile private var lastObservedPackage: String? = null
  @Volatile private var lastEscapeAtMs: Long = 0L
  @Volatile private var latestStoredData: StoredKioskData? = null
  @Volatile private var currentTransitionWarning: TransitionWarning? = null
  private var lastServiceLaunchedPkg: String? = null

  private var secretTapCount: Int = 0
  private val resetTapRunnable = Runnable { secretTapCount = 0 }

  private var backPressCount: Int = 0
  private val resetBackPressRunnable = Runnable { backPressCount = 0 }

  override fun onServiceConnected() {
    super.onServiceConnected()
    windowManager = getSystemService(WINDOW_SERVICE) as? WindowManager
    allowedPackages = KioskSystemHelper.getAllowedSystemPackages(this)
    homeLauncherPackages = KioskSystemHelper.getHomeLauncherPackages(this)

    // Hydrate persisted kiosk state in case process was restarted
    val repo = FocusKioskRepository(applicationContext)
    serviceScope.launch {
      repo.storedData.collectLatest { data ->
        latestStoredData = data
        if (!data.languageCode.isNullOrBlank()) {
          KioskRuntimeState.languageCode = data.languageCode
        }
        if (data.isKioskActive) {
          val resolved = resolveCurrentRealApp(data)
          val activePkg =
            if (data.lockedIsInstant && !data.lockedPackageName.isNullOrBlank()) {
              data.lockedPackageName
            } else {
              resolved?.packageName ?: data.lockedPackageName?.takeIf { it.isNotBlank() }
            }
          val activeName =
            if (data.lockedIsInstant && !data.lockedAppName.isNullOrBlank()) {
              data.lockedAppName
            } else {
              resolved?.name ?: data.lockedAppName ?: activePkg
            }
          // Avoid wiping a live lockedPackageName back to null while DataStore catches up
          val finalPkg = activePkg ?: KioskRuntimeState.lockedPackageName?.takeIf { resolved != null }
          val finalName = activeName ?: KioskRuntimeState.lockedAppName
          KioskRuntimeState.update(
            active = true,
            targetPackage = finalPkg?.takeIf { it.isNotBlank() },
            targetName = finalName ?: finalPkg,
          )
        } else {
          lastServiceLaunchedPkg = null
          lastObservedPackage = null
        }
        syncOverlayVisibility()
      }
    }

    // Background schedule watcher: opens the target app automatically the exact minute its schedule starts,
    // updates the 1-minute countdown pill before switching, and sends 5-minute pre-kiosk reminders.
    serviceScope.launch {
      while (true) {
        delay(1000L)
        val data = latestStoredData ?: continue
        val cal = Calendar.getInstance()
        val effectiveHour = if (data.useSimulatedTime) data.simulatedHour else cal.get(Calendar.HOUR_OF_DAY)
        val effectiveMinute = if (data.useSimulatedTime) data.simulatedMinute else cal.get(Calendar.MINUTE)
        val effectiveSecond = if (data.useSimulatedTime) 0 else cal.get(Calendar.SECOND)
        val effectiveDayIso =
          if (data.useSimulatedTime) data.simulatedDayOfWeek
          else calendarDayOfWeekToIso(cal.get(Calendar.DAY_OF_WEEK))

        // 5-minute pre-kiosk reminder notification
        if (data.preKioskNotificationEnabled && !data.lockedIsInstant) {
          val candidate =
            findPreKioskCandidate(
              schedules = data.schedules,
              hour = effectiveHour,
              minute = effectiveMinute,
              second = effectiveSecond,
              dayOfWeek = effectiveDayIso,
              leadMinutes = 5,
            )
          if (candidate != null) {
            val s = candidate.schedule
            val notifKey = "${s.scheduleKey}_${candidate.triggerDayIso}_${s.startHour}_${s.startMinute}"
            if (KioskRuntimeState.lastPreKioskNotifiedKey != notifKey) {
              KioskRuntimeState.lastPreKioskNotifiedKey = notifKey
              val minsLeft = ((candidate.secondsUntilStart + 59) / 60).coerceIn(1, 5)
              KioskNotificationHelper.showPreKioskNotification(
                context = applicationContext,
                appName = s.name,
                startTimeLabel = formatTime(s.startHour, s.startMinute),
                minutesUntil = minsLeft,
                languageCode = data.languageCode ?: KioskRuntimeState.languageCode,
              )
            }
          }
        }

        if (!data.isKioskActive) {
          currentTransitionWarning = null
          continue
        }
        if (KioskRuntimeState.isAdminUnlockDialogOpen || System.currentTimeMillis() < KioskRuntimeState.temporaryUnlockBypassUntilMs) {
          continue
        }

        // Foreground recovery guard: if the user escaped to Home/another app and the initial
        // relaunch was delayed by Android's transition animation, pull them back immediately.
        val observed = lastObservedPackage
        val lockedPkg = KioskRuntimeState.lockedPackageName
        val justLaunchedExternal =
          !KioskRuntimeState.lastExternalLaunchPkg.isNullOrBlank() &&
            observed == KioskRuntimeState.lastExternalLaunchPkg &&
            System.currentTimeMillis() - KioskRuntimeState.lastExternalLaunchAtMs < 5000L
        val escaped =
          !observed.isNullOrBlank() &&
            observed != lockedPkg &&
            observed != packageName &&
            !justLaunchedExternal &&
            (observed in homeLauncherPackages || (observed !in allowedPackages && observed != "com.android.systemui"))
        if (escaped) {
          relaunchLockedTarget(lockedPkg, System.currentTimeMillis(), withFollowUp = false)
        }

        if (data.lockedIsInstant) {
          currentTransitionWarning = null
          continue
        }

        val match = resolveActiveSchedule(data.schedules, effectiveHour, effectiveMinute, effectiveDayIso)
        val warning =
          computeTransitionWarning(
            schedules = data.schedules,
            hour = effectiveHour,
            minute = effectiveMinute,
            second = effectiveSecond,
            dayOfWeek = effectiveDayIso,
            warningMinutes = data.countdownWarningMinutes,
          )
        currentTransitionWarning = warning
        if (warning != null && overlayView != null) {
          showOrUpdateOverlay(KioskRuntimeState.lockedAppName ?: match?.name ?: "Kiosk")
          val toastKey = "${warning.currentAppName}_${warning.nextAppName}_${data.effectiveDayKey(effectiveDayIso)}"
          if (KioskRuntimeState.lastTransitionToastKey != toastKey) {
            KioskRuntimeState.lastTransitionToastKey = toastKey
            val lang = data.languageCode ?: KioskRuntimeState.languageCode
            val timeLeft = formatCountdownSeconds(warning.remainingSeconds)
            val toastMsg =
              when (lang) {
                "id" ->
                  if (warning.nextAppName != null) "⏳ $timeLeft lagi: ganti ke ${warning.nextAppName}"
                  else "⏳ $timeLeft lagi: jadwal ${warning.currentAppName} selesai"
                "en" ->
                  if (warning.nextAppName != null) "⏳ $timeLeft left: switching to ${warning.nextAppName}"
                  else "⏳ $timeLeft left: ${warning.currentAppName} ending soon"
                else ->
                  if (warning.nextAppName != null) "⏳ $timeLeft tan: troka ba ${warning.nextAppName}"
                  else "⏳ $timeLeft tan: ${warning.currentAppName} besik remata"
              }
            Toast.makeText(this@FocusKioskAccessibilityService, toastMsg, Toast.LENGTH_LONG).show()
          }
        } else if (overlayView != null && overlayWarningActive) {
          showOrUpdateOverlay(KioskRuntimeState.lockedAppName ?: match?.name ?: "Kiosk")
        }

        if (match != null && match.isRealApp) {
          if (KioskRuntimeState.lockedPackageName != match.packageName || lastServiceLaunchedPkg != match.packageName) {
            lastServiceLaunchedPkg = match.packageName
            KioskRuntimeState.update(
              active = true,
              targetPackage = match.packageName,
              targetName = match.name,
            )
            serviceScope.launch {
              repo.setKioskState(
                active = true,
                lockedPackage = match.packageName,
                lockedAppName = match.name,
                isInstantLock = false,
              )
            }
            if (data.autoSwitchApps) {
              KioskSystemHelper.launchExternalApp(
                context = this@FocusKioskAccessibilityService,
                packageName = match.packageName,
                userInitiated = false,
              )
            } else {
              removeOverlay()
              openFocusKiosk(openPasscode = false)
            }
          }
        } else if (KioskRuntimeState.lockedPackageName != null) {
          lastServiceLaunchedPkg = null
          currentTransitionWarning = null
          KioskRuntimeState.update(
            active = true,
            targetPackage = null,
            targetName = match?.name,
          )
          serviceScope.launch {
            repo.setKioskState(
              active = true,
              lockedPackage = null,
              lockedAppName = match?.name,
              isInstantLock = false,
            )
          }
          removeOverlay()
          openFocusKiosk(openPasscode = false)
        }
      }
    }

    serviceScope.launch {
      KioskRuntimeState.guardEvents.collectLatest {
        syncOverlayVisibility()
      }
    }
  }

  override fun onAccessibilityEvent(event: AccessibilityEvent?) {
    if (event == null) return
    val eventType = event.eventType
    if (
      eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED &&
      eventType != AccessibilityEvent.TYPE_WINDOWS_CHANGED
    ) {
      return
    }
    val pkg = event.packageName?.toString() ?: return

    val targetPkg = KioskRuntimeState.lockedPackageName
    val isActive = KioskRuntimeState.isKioskActive
    if (!isActive) {
      removeOverlay()
      return
    }

    // Always allow Admin unlock popup window briefly
    val now = System.currentTimeMillis()
    if (KioskRuntimeState.isAdminUnlockDialogOpen || now < KioskRuntimeState.temporaryUnlockBypassUntilMs) {
      return
    }

    val cls = event.className?.toString()?.lowercase() ?: ""
    val eventText = event.text.joinToString(" ").lowercase()

    // Intercept Notification Shade / Quick Settings / Recents inside SystemUI
    if (pkg == "com.android.systemui") {
      if (isSafeSystemUiOverlay(cls, eventText)) return
      if (now - lastSystemUiBlockAtMs < 250L) return

      when {
        isRecentsWindow(cls, eventText) -> {
          lastSystemUiBlockAtMs = now
          performGlobalAction(GLOBAL_ACTION_BACK)
          relaunchLockedTarget(targetPkg, now, withFollowUp = true)
        }
        isNotificationShadeWindow(cls, eventText) -> {
          lastSystemUiBlockAtMs = now
          dismissNotificationShade(fallbackBack = true)
        }
        else -> {
          // On OEM ROMs (e.g. Samsung/Xiaomi) shade windows often report generic class names.
          // GLOBAL_ACTION_DISMISS_NOTIFICATION_SHADE is a harmless no-op if no shade is open.
          if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            lastSystemUiBlockAtMs = now
            performGlobalAction(GLOBAL_ACTION_DISMISS_NOTIFICATION_SHADE)
          }
        }
      }
      return
    }

    // Ignore pure WINDOWS_CHANGED noise for non-window-state transitions unless it's a launcher
    val isHomeLauncher = pkg in homeLauncherPackages || pkg.contains("launcher") || pkg.contains("home")
    if (eventType == AccessibilityEvent.TYPE_WINDOWS_CHANGED && !isHomeLauncher) {
      return
    }

    lastObservedPackage = pkg

    // Show discreet 5-tap shield pill when external target app (or newly scheduled real app) is on screen
    val liveScheduledReal = latestStoredData?.let { resolveCurrentRealApp(it) }
    val effectiveTargetPkg = targetPkg?.takeIf { it.isNotBlank() } ?: liveScheduledReal?.packageName
    val isLaunchedGraceTarget =
      pkg == KioskRuntimeState.lastExternalLaunchPkg &&
        now - KioskRuntimeState.lastExternalLaunchAtMs < 5000L

    if (!effectiveTargetPkg.isNullOrBlank() && pkg == effectiveTargetPkg) {
      if (targetPkg != effectiveTargetPkg) {
        KioskRuntimeState.update(
          active = true,
          targetPackage = effectiveTargetPkg,
          targetName = liveScheduledReal?.name ?: KioskRuntimeState.lockedAppName ?: effectiveTargetPkg,
        )
      }
      showOrUpdateOverlay(KioskRuntimeState.lockedAppName ?: liveScheduledReal?.name ?: "Mode Kiosk")
      return
    }
    if (isLaunchedGraceTarget) {
      showOrUpdateOverlay(KioskRuntimeState.lockedAppName ?: "Mode Kiosk")
      return
    }

    // Hide overlay while inside our own app UI
    if (pkg == packageName) {
      removeOverlay()
      // If a real external target app is locked, snap back to it unless Admin dialog is open
      if (!effectiveTargetPkg.isNullOrBlank() && now - lastEscapeAtMs > 1200L) {
        return
      }
      return
    }

    // Allow system IME keyboards, permission controller, volume/power UI, emergency dialer
    if (pkg in allowedPackages && !isHomeLauncher) return

    // User pressed Home, Recents/Overview (OEM launcher), or opened another app -> block & snap back!
    lastEscapeAtMs = now
    if (isRecentsWindow(cls, eventText)) {
      performGlobalAction(GLOBAL_ACTION_BACK)
    }
    val forceBypass = eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED && isHomeLauncher
    relaunchLockedTarget(
      targetPkg = effectiveTargetPkg,
      now = now,
      withFollowUp = true,
      bypassDebounce = forceBypass,
    )
  }

  private fun dismissNotificationShade(fallbackBack: Boolean) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
      val dismissed = performGlobalAction(GLOBAL_ACTION_DISMISS_NOTIFICATION_SHADE)
      if (!dismissed && fallbackBack) {
        performGlobalAction(GLOBAL_ACTION_BACK)
      }
    } else if (fallbackBack) {
      performGlobalAction(GLOBAL_ACTION_BACK)
    }
  }

  private fun relaunchLockedTarget(
    targetPkg: String?,
    now: Long,
    withFollowUp: Boolean,
    bypassDebounce: Boolean = false,
  ) {
    if (!bypassDebounce && now - lastRelaunchAtMs <= 180L) return
    lastRelaunchAtMs = now
    val launchNow = {
      val nowMs = System.currentTimeMillis()
      val currentTarget = KioskRuntimeState.lockedPackageName ?: targetPkg
      if (
        !KioskRuntimeState.isKioskActive ||
        KioskRuntimeState.isAdminUnlockDialogOpen ||
        nowMs < KioskRuntimeState.temporaryUnlockBypassUntilMs
      ) {
        Unit
      } else if (nowMs < KioskRuntimeState.allowReturnToTempuFokusUntilMs) {
        openFocusKiosk(openPasscode = false)
      } else if (!currentTarget.isNullOrBlank()) {
        val launched = KioskSystemHelper.launchExternalApp(this, currentTarget)
        if (!launched) {
          openFocusKiosk(openPasscode = false)
        }
      } else {
        openFocusKiosk(openPasscode = false)
      }
    }
    handler.post(launchNow)
    if (withFollowUp) {
      // Retry across Android's Home transition animation window so the locked app snaps back reliably
      listOf(250L, 650L, 1300L).forEach { delayMs ->
        handler.postDelayed({
          val currentTarget = KioskRuntimeState.lockedPackageName ?: targetPkg
          if (lastObservedPackage != currentTarget && lastObservedPackage != packageName) {
            launchNow()
          }
        }, delayMs)
      }
    }
  }

  private fun resolveCurrentRealApp(data: StoredKioskData) =
    if (data.lockedIsInstant && !data.lockedPackageName.isNullOrBlank()) {
      data.schedules.firstOrNull { it.packageName == data.lockedPackageName && it.isRealApp }
    } else {
      val cal = Calendar.getInstance()
      val effectiveHour = if (data.useSimulatedTime) data.simulatedHour else cal.get(Calendar.HOUR_OF_DAY)
      val effectiveMinute = if (data.useSimulatedTime) data.simulatedMinute else cal.get(Calendar.MINUTE)
      val effectiveDayIso =
        if (data.useSimulatedTime) data.simulatedDayOfWeek
        else calendarDayOfWeekToIso(cal.get(Calendar.DAY_OF_WEEK))
      resolveActiveSchedule(data.schedules, effectiveHour, effectiveMinute, effectiveDayIso)
        ?.takeIf { it.isRealApp }
    }

  private fun isSafeSystemUiOverlay(cls: String, text: String): Boolean {
    val safeKeywords =
      listOf(
        "volume",
        "globalactions",
        "power",
        "shutdown",
        "keyguard",
        "bouncer",
        "biometric",
        "fingerprint",
        "faceauth",
        "screenshot",
        "toast",
        "caption",
        "pip",
        "emergency",
        "incall",
        "alertdialog",
      )
    return safeKeywords.any { cls.contains(it) || text.contains(it) }
  }

  private fun isRecentsWindow(cls: String, text: String): Boolean {
    val keywords =
      listOf(
        "recents",
        "recentapps",
        "overview",
        "multitask",
        "taskswitcher",
        "appswitcher",
        "quickstep",
      )
    return keywords.any { cls.contains(it) || text.contains(it) }
  }

  private fun isNotificationShadeWindow(cls: String, text: String): Boolean {
    val keywords =
      listOf(
        "shade",
        "statusbar",
        "notification",
        "quicksetting",
        "qs",
        "controlcenter",
        "panel",
        "expand",
        "notifikasi",
        "notifikasaun",
      )
    return keywords.any { cls.contains(it) || text.contains(it) }
  }

  override fun onKeyEvent(event: KeyEvent?): Boolean {
    if (event == null || event.keyCode != KeyEvent.KEYCODE_BACK) return false
    if (event.action != KeyEvent.ACTION_DOWN || event.repeatCount != 0) return false
    if (!KioskRuntimeState.isKioskActive || KioskRuntimeState.isAdminUnlockDialogOpen) return false
    val targetPkg = KioskRuntimeState.lockedPackageName
    if (targetPkg.isNullOrBlank()) return false
    val now = System.currentTimeMillis()
    if (now < KioskRuntimeState.temporaryUnlockBypassUntilMs) return false
    // Only count Back presses while outside Tempu Fokus (inside the locked external app)
    if (lastObservedPackage == packageName) {
      backPressCount = 0
      return false
    }

    backPressCount += 1
    handler.removeCallbacks(resetBackPressRunnable)

    if (backPressCount >= 5) {
      backPressCount = 0
      KioskRuntimeState.allowReturnToTempuFokusUntilMs = now + 10_000L
      removeOverlay()
      openFocusKiosk(openPasscode = false)
      return true
    }

    if (backPressCount >= 3) {
      val left = 5 - backPressCount
      val appName = KioskRuntimeState.lockedAppName ?: "aplikasaun"
      val msg =
        when (KioskRuntimeState.languageCode) {
          "id" -> "Tekan Kembali $left kali lagi untuk membuka menu '$appName'"
          "en" -> "Press Back $left more times to show the 'Open $appName' screen"
          else -> "Hanehan Back dala $left tan atu mosu opsaun 'Loke $appName'"
        }
      Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
    }
    handler.postDelayed(resetBackPressRunnable, 2500L)
    return false
  }

  override fun onInterrupt() {
    // Nothing required
  }

  override fun onDestroy() {
    super.onDestroy()
    handler.removeCallbacks(resetTapRunnable)
    handler.removeCallbacks(resetBackPressRunnable)
    removeOverlay()
    serviceScope.cancel()
  }

  private fun syncOverlayVisibility() {
    val active = KioskRuntimeState.isKioskActive
    val targetPkg = KioskRuntimeState.lockedPackageName
    val inReturnGrace =
      System.currentTimeMillis() < KioskRuntimeState.allowReturnToTempuFokusUntilMs ||
        lastObservedPackage == packageName
    if (active && !targetPkg.isNullOrBlank() && !KioskRuntimeState.isAdminUnlockDialogOpen && !inReturnGrace) {
      showOrUpdateOverlay(KioskRuntimeState.lockedAppName ?: "Terkunci")
    } else {
      removeOverlay()
    }
  }

  @SuppressLint("SetTextI18n")
  private fun showOrUpdateOverlay(appLabel: String) {
    val wm = windowManager ?: return
    val warning = currentTransitionWarning
    val isWarning = warning != null
    val pillText =
      if (warning != null) {
        "⏳ ${formatCountdownSeconds(warning.remainingSeconds)} • $appLabel"
      } else {
        ""
      }

    val existing = overlayView
    val existingParams = overlayParams
    if (existing != null && existingParams != null) {
      if (overlayWarningActive != isWarning) {
        overlayWarningActive = isWarning
        applyOverlayAppearance(existing, overlayLabel, existingParams, isWarning, pillText)
        try {
          wm.updateViewLayout(existing, existingParams)
        } catch (_: Exception) {
          // Ignore if window token unavailable
        }
      } else if (isWarning) {
        overlayLabel?.text = pillText
      }
      return
    }

    overlayWarningActive = isWarning
    val container =
      LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER
        isClickable = true
        setOnClickListener { onOverlaySecretTap() }
      }

    val label =
      TextView(this).apply {
        setTextColor(Color.WHITE)
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        maxLines = 1
      }
    overlayLabel = label
    container.addView(label)

    val params =
      WindowManager.LayoutParams(
        WindowManager.LayoutParams.WRAP_CONTENT,
        WindowManager.LayoutParams.WRAP_CONTENT,
        WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
          WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
        PixelFormat.TRANSLUCENT,
      ).apply {
        gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
      }

    applyOverlayAppearance(container, label, params, isWarning, pillText)

    try {
      wm.addView(container, params)
      overlayView = container
      overlayParams = params
    } catch (_: Exception) {
      // Ignore if window token unavailable
    }
  }

  private fun applyOverlayAppearance(
    container: View,
    label: TextView?,
    params: WindowManager.LayoutParams,
    isWarning: Boolean,
    pillText: String,
  ) {
    if (isWarning) {
      val padH = dp(12)
      val padV = dp(5)
      container.setPadding(padH, padV, padH, padV)
      container.background = buildWarningPillBackground()
      label?.text = pillText
      label?.visibility = View.VISIBLE
      params.width = WindowManager.LayoutParams.WRAP_CONTENT
      params.height = WindowManager.LayoutParams.WRAP_CONTENT
      params.y = dp(34)
    } else {
      // Invisible top-center 5-tap admin unlock zone: no app name or badge shown while running
      container.setPadding(0, 0, 0, 0)
      container.background = null
      label?.text = ""
      label?.visibility = View.GONE
      params.width = dp(120)
      params.height = dp(36)
      params.y = dp(28)
    }
  }

  private fun removeOverlay() {
    val wm = windowManager ?: return
    val view = overlayView ?: return
    try {
      wm.removeView(view)
    } catch (_: Exception) {
      // Ignore
    }
    overlayView = null
    overlayLabel = null
    overlayParams = null
    overlayWarningActive = false
  }

  private fun buildWarningPillBackground(): GradientDrawable =
    GradientDrawable().apply {
      shape = GradientDrawable.RECTANGLE
      cornerRadius = dp(50).toFloat()
      setColor(Color.argb(235, 146, 64, 14))
      setStroke(dp(1), Color.argb(220, 252, 211, 77))
    }

  private fun StoredKioskData.effectiveDayKey(dayIso: Int): String =
    if (useSimulatedTime) "sim_$dayIso" else "real_$dayIso"

  private fun onOverlaySecretTap() {
    secretTapCount += 1
    handler.removeCallbacks(resetTapRunnable)

    if (secretTapCount >= 5) {
      secretTapCount = 0
      KioskRuntimeState.requestAdminUnlockFromOverlay()
      removeOverlay()
      openFocusKiosk(openPasscode = true)
      return
    }

    if (secretTapCount >= 3) {
      val left = 5 - secretTapCount
      val msg =
        when (KioskRuntimeState.languageCode) {
          "id" -> "Ketuk $left kali lagi untuk membuka PIN Admin"
          "en" -> "Tap $left more times to open Admin PIN"
          else -> "Toku dala $left tan atu loke PIN Admin"
        }
      Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
    }
    handler.postDelayed(resetTapRunnable, 2400L)
  }

  private fun openFocusKiosk(openPasscode: Boolean) {
    val intent =
      Intent(this, MainActivity::class.java).apply {
        addFlags(
          Intent.FLAG_ACTIVITY_NEW_TASK or
            Intent.FLAG_ACTIVITY_SINGLE_TOP or
            Intent.FLAG_ACTIVITY_CLEAR_TOP,
        )
        putExtra(KioskSystemHelper.EXTRA_OPEN_PASSCODE_DIALOG, openPasscode)
      }
    try {
      startActivity(intent)
    } catch (_: Exception) {
      // Ignore
    }
  }

  private fun dp(value: Int): Int =
    TypedValue.applyDimension(
      TypedValue.COMPLEX_UNIT_DIP,
      value.toFloat(),
      resources.displayMetrics,
    ).toInt()
}
