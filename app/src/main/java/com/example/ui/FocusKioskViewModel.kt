package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.DeviceAppsLoader
import com.example.data.FocusKioskRepository
import com.example.kiosk.KioskNotificationHelper
import com.example.kiosk.KioskRuntimeState
import com.example.kiosk.KioskSystemHelper
import com.example.model.ALL_DAYS
import com.example.model.AppSchedule
import com.example.model.AppScreen
import com.example.model.FocusProfile
import com.example.model.FocusUiState
import com.example.model.InstalledAppInfo
import com.example.model.LocalNote
import com.example.model.PermissionKind
import com.example.model.ScheduleFilterMode
import com.example.model.calendarDayOfWeekToIso
import com.example.model.findPreKioskCandidate
import com.example.model.formatTime
import java.util.Calendar
import java.util.UUID
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class FocusKioskViewModel(application: Application) : AndroidViewModel(application) {
  private val appContext = application.applicationContext
  private val repository = FocusKioskRepository(appContext)

  private val _uiState = MutableStateFlow(FocusUiState())
  val uiState: StateFlow<FocusUiState> = _uiState.asStateFlow()

  private var storedPinHash: String? = null
  private var storedRecoveryCodeHash: String? = null
  private var lastAutoLaunchedPackage: String? = null
  private var tapResetJob: Job? = null
  private var bannerClearJob: Job? = null

  init {
    refreshClock()
    refreshRealPermissions()
    startClockTicker()
    hydrateFromStorage()
    loadInstalledApps()
    observeOverlayUnlockRequests()
  }

  private fun hydrateFromStorage() {
    viewModelScope.launch {
      val data = repository.storedData.first()
      storedPinHash = data.pinHash
      storedRecoveryCodeHash = data.recoveryCodeHash
      val realPerms = KioskSystemHelper.readRealPermissions(appContext)

      val hasLang = !data.languageCode.isNullOrBlank()
      val selectedLang = com.example.ui.i18n.AppLanguage.fromCode(data.languageCode)
      KioskRuntimeState.languageCode = selectedLang.code

      val initialScreen =
        when {
          !hasLang -> AppScreen.LanguageSelection
          data.pinHash == null -> AppScreen.PasscodeSetup
          data.isKioskActive -> AppScreen.KioskMode
          !data.onboardingCompleted -> AppScreen.PermissionsOnboarding
          else -> AppScreen.AdminLockGate
        }

      _uiState.update {
        it.copy(
          screen = initialScreen,
          language = selectedLang,
          hasSelectedLanguage = hasLang,
          hasPasscode = data.pinHash != null,
          hasRecoveryCode = data.recoveryCodeHash != null,
          savedPinLength = data.pinLength,
          onboardingCompleted = data.onboardingCompleted,
          permissions = realPerms,
          schedules = data.schedules,
          profiles = data.profiles,
          activeProfileId = data.activeProfileId,
          useSimulatedTime = data.useSimulatedTime,
          simulatedHour = data.simulatedHour,
          simulatedMinute = data.simulatedMinute,
          simulatedDayOfWeek = data.simulatedDayOfWeek,
          countdownWarningMinutes = data.countdownWarningMinutes,
          autoSwitchApps = data.autoSwitchApps,
          preKioskNotificationEnabled = data.preKioskNotificationEnabled,
          hasNotificationPermission = KioskNotificationHelper.hasNotificationPermission(appContext),
          isKioskActive = data.isKioskActive,
          lockedPackageOverride = if (data.lockedIsInstant) data.lockedPackageName else null,
          lockedAppNameOverride = if (data.lockedIsInstant) data.lockedAppName else null,
          notes = data.notes,
        )
      }

      reschedulePreKioskAlarm()
      syncRuntimeGuardState()
      maybeAutoLaunchActiveRealApp(force = false)
    }
  }

  private fun currentStrings() = com.example.ui.i18n.stringsFor(_uiState.value.language)

  fun confirmInitialLanguage(language: com.example.ui.i18n.AppLanguage) {
    KioskRuntimeState.languageCode = language.code
    viewModelScope.launch {
      repository.saveLanguageCode(language.code)
      val nextScreen =
        if (_uiState.value.hasPasscode) {
          if (_uiState.value.onboardingCompleted) AppScreen.AdminLockGate
          else AppScreen.PermissionsOnboarding
        } else {
          AppScreen.PasscodeSetup
        }
      _uiState.update {
        it.copy(
          language = language,
          hasSelectedLanguage = true,
          screen = nextScreen,
        )
      }
    }
  }

  fun changeLanguage(language: com.example.ui.i18n.AppLanguage) {
    KioskRuntimeState.languageCode = language.code
    val newStrings = com.example.ui.i18n.stringsFor(language)
    viewModelScope.launch {
      repository.saveLanguageCode(language.code)
      _uiState.update {
        it.copy(
          language = language,
          hasSelectedLanguage = true,
          toastMessage = newStrings.languageChangedToast(language.displayName),
        )
      }
    }
  }

  private fun observeOverlayUnlockRequests() {
    viewModelScope.launch {
      KioskRuntimeState.adminUnlockRequestCount.collectLatest { count ->
        if (count > 0 && _uiState.value.isKioskActive) {
          _uiState.update {
            it.copy(
              screen = AppScreen.KioskMode,
              showKioskPasscodeDialog = true,
              secretTapCount = 0,
              kioskBannerMessage = null,
            )
          }
        }
      }
    }
  }

  fun onOpenPasscodeFromIntent() {
    if (_uiState.value.isKioskActive) {
      KioskRuntimeState.isAdminUnlockDialogOpen = true
      _uiState.update {
        it.copy(
          screen = AppScreen.KioskMode,
          showKioskPasscodeDialog = true,
          secretTapCount = 0,
        )
      }
    }
  }

  fun refreshRealPermissions() {
    val perms = KioskSystemHelper.readRealPermissions(appContext)
    val notifGranted = KioskNotificationHelper.hasNotificationPermission(appContext)
    _uiState.update { it.copy(permissions = perms, hasNotificationPermission = notifGranted) }
  }

  fun loadInstalledApps() {
    viewModelScope.launch {
      _uiState.update { it.copy(isLoadingInstalledApps = true) }
      val apps = DeviceAppsLoader.loadLaunchableApps(appContext)
      _uiState.update {
        it.copy(
          installedApps = apps,
          isLoadingInstalledApps = false,
        )
      }
    }
  }

  private fun startClockTicker() {
    viewModelScope.launch {
      while (true) {
        delay(1000L)
        refreshClock()
        checkPreKioskNotification()
        if (_uiState.value.isKioskActive && _uiState.value.lockedPackageOverride == null) {
          syncRuntimeGuardState()
          maybeAutoLaunchActiveRealApp(force = false)
        }
      }
    }
  }

  private fun refreshClock() {
    val cal = Calendar.getInstance()
    _uiState.update {
      it.copy(
        realHour = cal.get(Calendar.HOUR_OF_DAY),
        realMinute = cal.get(Calendar.MINUTE),
        realSecond = cal.get(Calendar.SECOND),
        realDayOfWeek = calendarDayOfWeekToIso(cal.get(Calendar.DAY_OF_WEEK)),
      )
    }
  }

  private fun checkPreKioskNotification() {
    val st = _uiState.value
    if (!st.preKioskNotificationEnabled || !st.hasNotificationPermission || st.lockedPackageOverride != null) return
    val candidate =
      findPreKioskCandidate(
        schedules = st.schedules,
        hour = st.effectiveHour,
        minute = st.effectiveMinute,
        second = st.effectiveSecond,
        dayOfWeek = st.effectiveDayOfWeek,
        leadMinutes = 5,
      ) ?: return
    val s = candidate.schedule
    val notifKey = "${s.scheduleKey}_${candidate.triggerDayIso}_${s.startHour}_${s.startMinute}"
    if (KioskRuntimeState.lastPreKioskNotifiedKey == notifKey) return
    KioskRuntimeState.lastPreKioskNotifiedKey = notifKey
    val minsLeft = ((candidate.secondsUntilStart + 59) / 60).coerceIn(1, 5)
    KioskNotificationHelper.showPreKioskNotification(
      context = appContext,
      appName = s.name,
      startTimeLabel = formatTime(s.startHour, s.startMinute),
      minutesUntil = minsLeft,
      languageCode = st.language.code,
    )
  }

  private fun reschedulePreKioskAlarm() {
    val st = _uiState.value
    KioskNotificationHelper.scheduleNextPreKioskAlarm(
      context = appContext,
      schedules = st.schedules,
      enabled = st.preKioskNotificationEnabled && st.hasNotificationPermission,
      languageCode = st.language.code,
      leadMinutes = 5,
    )
  }

  private fun syncRuntimeGuardState() {
    val st = _uiState.value
    val activeApp = st.activeScheduledApp
    if (st.isKioskActive && activeApp != null && activeApp.isRealApp) {
      KioskRuntimeState.update(
        active = true,
        targetPackage = activeApp.packageName,
        targetName = activeApp.name,
      )
    } else if (st.isKioskActive) {
      KioskRuntimeState.update(
        active = true,
        targetPackage = null,
        targetName = activeApp?.name,
      )
    } else {
      KioskRuntimeState.update(
        active = false,
        targetPackage = null,
        targetName = null,
      )
    }
  }

  private fun maybeAutoLaunchActiveRealApp(force: Boolean = false) {
    val st = _uiState.value
    if (!st.isKioskActive || st.screen != AppScreen.KioskMode) return
    if (
      st.showKioskPasscodeDialog ||
      st.showForgotPinRecoveryDialog ||
      st.pendingRecoveryCode != null ||
      KioskRuntimeState.isAdminUnlockDialogOpen ||
      System.currentTimeMillis() < KioskRuntimeState.allowReturnToTempuFokusUntilMs
    ) {
      return
    }
    val activeApp = st.activeScheduledApp
    if (activeApp != null && activeApp.isRealApp) {
      if (force || lastAutoLaunchedPackage != activeApp.packageName) {
        lastAutoLaunchedPackage = activeApp.packageName
        val isInstant = st.lockedPackageOverride != null
        viewModelScope.launch {
          repository.setKioskState(
            active = true,
            lockedPackage = activeApp.packageName,
            lockedAppName = activeApp.name,
            isInstantLock = isInstant,
          )
        }
        KioskRuntimeState.update(
          active = true,
          targetPackage = activeApp.packageName,
          targetName = activeApp.name,
        )
        if (force || st.autoSwitchApps) {
          KioskSystemHelper.launchExternalApp(
            context = appContext,
            packageName = activeApp.packageName,
            userInitiated = false,
          )
        }
      }
    } else if (lastAutoLaunchedPackage != null) {
      lastAutoLaunchedPackage = null
      viewModelScope.launch {
        repository.setKioskState(
          active = true,
          lockedPackage = null,
          lockedAppName = activeApp?.name,
          isInstantLock = false,
        )
      }
    }
  }

  fun ensureActiveRealAppLaunchedOnResume() {
    maybeAutoLaunchActiveRealApp(force = false)
  }

  // --- PIN Setup & Verification ---

  fun completeInitialPinSetup(pin: String) {
    viewModelScope.launch {
      val recoveryCode = repository.generateRecoveryCode()
      repository.savePinAndRecoveryCode(pin, recoveryCode)
      storedPinHash = repository.hashPin(pin)
      storedRecoveryCodeHash = repository.hashRecoveryCode(recoveryCode)
      _uiState.update {
        it.copy(
          hasPasscode = true,
          hasRecoveryCode = true,
          savedPinLength = pin.length,
          pendingRecoveryCode = recoveryCode,
          pendingRecoveryFromInitialSetup = true,
          toastMessage = currentStrings().pinSavedToast(pin.length),
        )
      }
    }
  }

  fun dismissPendingRecoveryCodeDialog() {
    val goToOnboarding = _uiState.value.pendingRecoveryFromInitialSetup
    _uiState.update {
      it.copy(
        pendingRecoveryCode = null,
        pendingRecoveryFromInitialSetup = false,
        screen = if (goToOnboarding) AppScreen.PermissionsOnboarding else it.screen,
      )
    }
  }

  fun verifyRecoveryCode(rawCode: String): Boolean {
    val target = storedRecoveryCodeHash ?: return false
    if (repository.normalizeRecoveryCode(rawCode).length < 8) return false
    return repository.hashRecoveryCode(rawCode) == target
  }

  fun openForgotPinRecoveryDialog(show: Boolean) {
    _uiState.update { it.copy(showForgotPinRecoveryDialog = show) }
  }

  fun resetPinWithRecoveryCode(newPin: String) {
    val wasInKiosk = _uiState.value.isKioskActive
    if (wasInKiosk) {
      lastAutoLaunchedPackage = null
      KioskRuntimeState.update(active = false, targetPackage = null, targetName = null)
    }
    viewModelScope.launch {
      val newRecoveryCode = repository.generateRecoveryCode()
      repository.savePinAndRecoveryCode(newPin, newRecoveryCode)
      if (wasInKiosk) {
        repository.setKioskState(active = false, lockedPackage = null, lockedAppName = null, isInstantLock = false)
      }
      storedPinHash = repository.hashPin(newPin)
      storedRecoveryCodeHash = repository.hashRecoveryCode(newRecoveryCode)
      _uiState.update {
        it.copy(
          hasPasscode = true,
          hasRecoveryCode = true,
          savedPinLength = newPin.length,
          isKioskActive = false,
          lockedPackageOverride = null,
          lockedAppNameOverride = null,
          showKioskPasscodeDialog = false,
          showForgotPinRecoveryDialog = false,
          secretTapCount = 0,
          pendingRecoveryCode = newRecoveryCode,
          pendingRecoveryFromInitialSetup = false,
          screen = if (it.onboardingCompleted) AppScreen.AdminDashboard else AppScreen.PermissionsOnboarding,
          toastMessage = currentStrings().recoveryResetSuccessToast,
        )
      }
    }
  }

  fun openRegenerateRecoveryConfirm(show: Boolean) {
    _uiState.update { it.copy(showRegenerateRecoveryConfirm = show) }
  }

  fun generateNewRecoveryCodeFromSettings() {
    viewModelScope.launch {
      val code = repository.generateRecoveryCode()
      repository.saveRecoveryCode(code)
      storedRecoveryCodeHash = repository.hashRecoveryCode(code)
      _uiState.update {
        it.copy(
          hasRecoveryCode = true,
          showRegenerateRecoveryConfirm = false,
          pendingRecoveryCode = code,
          pendingRecoveryFromInitialSetup = false,
        )
      }
    }
  }

  fun verifyPin(pin: String): Boolean {
    val target = storedPinHash ?: return false
    return repository.hashPin(pin) == target
  }

  fun unlockAdminGate(pin: String): Boolean {
    val ok = verifyPin(pin)
    if (ok) {
      _uiState.update {
        it.copy(
          screen = AppScreen.AdminDashboard,
          toastMessage = currentStrings().adminUnlockedToast,
        )
      }
    }
    return ok
  }

  fun changePin(newPin: String) {
    viewModelScope.launch {
      repository.savePin(newPin)
      storedPinHash = repository.hashPin(newPin)
      _uiState.update {
        it.copy(
          savedPinLength = newPin.length,
          showChangePinDialog = false,
          toastMessage = currentStrings().pinUpdatedToast(newPin.length),
        )
      }
    }
  }

  fun openChangePinDialog(show: Boolean) {
    _uiState.update { it.copy(showChangePinDialog = show) }
  }

  fun lockAdminNow() {
    _uiState.update {
      it.copy(
        screen = AppScreen.AdminLockGate,
        editingSchedule = null,
        activeDisclosure = null,
      )
    }
  }

  // --- Onboarding & Real Android Permission Settings ---

  fun openDisclosure(kind: PermissionKind?) {
    _uiState.update { it.copy(activeDisclosure = kind) }
  }

  fun openSystemPermissionSetting(kind: PermissionKind) {
    _uiState.update { it.copy(activeDisclosure = null) }
    when (kind) {
      PermissionKind.ACCESSIBILITY -> KioskSystemHelper.openAccessibilitySettings(appContext)
      PermissionKind.OVERLAY -> KioskSystemHelper.openOverlaySettings(appContext)
    }
  }

  fun completeOnboardingToAdmin() {
    viewModelScope.launch {
      repository.setOnboardingCompleted(true)
      _uiState.update {
        it.copy(
          onboardingCompleted = true,
          screen = AppScreen.AdminDashboard,
        )
      }
    }
  }

  fun reopenOnboardingFromAdmin() {
    refreshRealPermissions()
    _uiState.update { it.copy(screen = AppScreen.PermissionsOnboarding) }
  }

  // --- Admin Dashboard, Search & Real App Schedules ---

  fun selectAdminTab(index: Int) {
    _uiState.update { it.copy(activeAdminTab = index) }
  }

  fun updateSearchQuery(query: String) {
    _uiState.update { it.copy(appSearchQuery = query) }
  }

  fun selectFilterMode(mode: ScheduleFilterMode) {
    _uiState.update { it.copy(filterMode = mode) }
  }

  fun openScheduleEditor(schedule: AppSchedule?) {
    _uiState.update { it.copy(editingSchedule = schedule) }
  }

  fun openRealAppEditor(app: InstalledAppInfo) {
    val existing = _uiState.value.schedules.firstOrNull { it.packageName == app.packageName }
    val draft =
      existing
        ?: AppSchedule(
          scheduleKey = "pkg:${app.packageName}",
          name = app.name,
          packageName = app.packageName,
          category = app.category,
          description = "Aplikasi asli di perangkat Anda (${app.packageName}).",
          startHour = _uiState.value.effectiveHour,
          startMinute = _uiState.value.effectiveMinute,
          endHour = (_uiState.value.effectiveHour + 2) % 24,
          endMinute = _uiState.value.effectiveMinute,
          enabled = true,
          isRealApp = true,
        )
    _uiState.update { it.copy(editingSchedule = draft) }
  }

  fun toggleScheduleEnabled(schedule: AppSchedule, enabled: Boolean) {
    val exists = _uiState.value.schedules.any { it.scheduleKey == schedule.scheduleKey }
    val updated =
      if (exists) {
        _uiState.value.schedules.map {
          if (it.scheduleKey == schedule.scheduleKey) it.copy(enabled = enabled) else it
        }
      } else {
        _uiState.value.schedules + schedule.copy(enabled = enabled)
      }
    _uiState.update {
      it.copy(
        schedules = updated,
        activeProfileId = null,
        toastMessage =
          if (enabled) currentStrings().scheduleEnabledToast(schedule.name)
          else currentStrings().schedulePausedToast(schedule.name),
      )
    }
    reschedulePreKioskAlarm()
    viewModelScope.launch {
      repository.saveSchedules(updated)
      repository.saveActiveProfileId(null)
    }
  }

  fun saveSchedule(updatedSchedule: AppSchedule) {
    val current = _uiState.value.schedules
    val exists = current.any { it.scheduleKey == updatedSchedule.scheduleKey }
    val normalized =
      if (updatedSchedule.activeDays.isEmpty()) updatedSchedule.copy(activeDays = ALL_DAYS)
      else updatedSchedule
    val updatedList =
      if (exists) {
        current.map {
          if (it.scheduleKey == normalized.scheduleKey) normalized else it
        }
      } else {
        listOf(normalized) + current
      }
    _uiState.update {
      it.copy(
        schedules = updatedList,
        activeProfileId = null,
        editingSchedule = null,
        toastMessage =
          currentStrings().scheduleSavedToast(normalized.name, normalized.formattedRange()),
      )
    }
    reschedulePreKioskAlarm()
    viewModelScope.launch {
      repository.saveSchedules(updatedList)
      repository.saveActiveProfileId(null)
    }
  }

  fun removeRealAppSchedule(schedule: AppSchedule) {
    if (!schedule.isRealApp) return
    val updatedList = _uiState.value.schedules.filterNot { it.scheduleKey == schedule.scheduleKey }
    _uiState.update {
      it.copy(
        schedules = updatedList,
        activeProfileId = null,
        editingSchedule = null,
        toastMessage = currentStrings().scheduleRemovedToast(schedule.name),
      )
    }
    reschedulePreKioskAlarm()
    viewModelScope.launch {
      repository.saveSchedules(updatedList)
      repository.saveActiveProfileId(null)
    }
  }

  // --- Quick Focus Profiles ---

  fun openCreateProfileDialog(show: Boolean) {
    _uiState.update { it.copy(showCreateProfileDialog = show) }
  }

  fun activateProfile(profile: FocusProfile) {
    val current = _uiState.value.schedules
    val profileByKey = profile.schedules.associateBy { it.scheduleKey }
    val updated =
      current.map { existing ->
        val match = profileByKey[existing.scheduleKey]
        if (match != null) match else existing.copy(enabled = false)
      }
    val existingKeys = current.map { it.scheduleKey }.toSet()
    val newOnes = profile.schedules.filter { it.scheduleKey !in existingKeys }
    val merged = newOnes + updated
    val displayName = currentStrings().profileDisplayName(profile)
    _uiState.update {
      it.copy(
        schedules = merged,
        activeProfileId = profile.id,
        toastMessage = currentStrings().profileActivatedToast(displayName),
      )
    }
    reschedulePreKioskAlarm()
    viewModelScope.launch {
      repository.saveSchedules(merged)
      repository.saveActiveProfileId(profile.id)
    }
  }

  fun saveCurrentAsProfile(rawName: String, iconKey: String = "custom") {
    val name = rawName.trim()
    if (name.isEmpty()) return
    val enabledSchedules = _uiState.value.schedules.filter { it.enabled }
    val newProfile =
      FocusProfile(
        id = "custom:${UUID.randomUUID()}",
        name = name,
        iconKey = iconKey,
        schedules = enabledSchedules,
        isBuiltIn = false,
      )
    val updatedProfiles = _uiState.value.profiles + newProfile
    _uiState.update {
      it.copy(
        profiles = updatedProfiles,
        activeProfileId = newProfile.id,
        showCreateProfileDialog = false,
        toastMessage = currentStrings().profileSavedToast(name),
      )
    }
    viewModelScope.launch {
      repository.saveProfiles(updatedProfiles)
      repository.saveActiveProfileId(newProfile.id)
    }
  }

  fun deleteCustomProfile(profile: FocusProfile) {
    if (profile.isBuiltIn) return
    val updatedProfiles = _uiState.value.profiles.filterNot { it.id == profile.id }
    val newActive = if (_uiState.value.activeProfileId == profile.id) null else _uiState.value.activeProfileId
    _uiState.update {
      it.copy(
        profiles = updatedProfiles,
        activeProfileId = newActive,
        toastMessage = currentStrings().profileDeletedToast(profile.name),
      )
    }
    viewModelScope.launch {
      repository.saveProfiles(updatedProfiles)
      repository.saveActiveProfileId(newActive)
    }
  }

  // --- Transition Countdown & Pre-Kiosk Notification Settings ---

  fun setCountdownWarningMinutes(minutes: Int) {
    val clamped = minutes.coerceIn(0, 1)
    _uiState.update { it.copy(countdownWarningMinutes = clamped) }
    viewModelScope.launch { repository.saveCountdownWarningMinutes(clamped) }
  }

  fun setAutoSwitchApps(enabled: Boolean) {
    _uiState.update { it.copy(autoSwitchApps = enabled) }
    viewModelScope.launch { repository.saveAutoSwitchApps(enabled) }
  }

  fun setPreKioskNotificationEnabled(enabled: Boolean) {
    val hasPerm = KioskNotificationHelper.hasNotificationPermission(appContext)
    _uiState.update {
      it.copy(
        preKioskNotificationEnabled = enabled,
        hasNotificationPermission = hasPerm,
      )
    }
    reschedulePreKioskAlarm()
    viewModelScope.launch { repository.savePreKioskNotificationEnabled(enabled) }
  }

  fun sendTestPreKioskNotification() {
    val st = _uiState.value
    val next = st.nextScheduledApp
    val appName = next?.name ?: st.activeScheduledApp?.name ?: "Tempu Fokus"
    val startTime =
      if (next != null) formatTime(next.startHour, next.startMinute)
      else formatTime((st.effectiveHour * 60 + st.effectiveMinute + 5) / 60 % 24, (st.effectiveMinute + 5) % 60)
    KioskNotificationHelper.showPreKioskNotification(
      context = appContext,
      appName = appName,
      startTimeLabel = startTime,
      minutesUntil = 5,
      languageCode = st.language.code,
    )
    _uiState.update { it.copy(toastMessage = currentStrings().testNotificationSentToast) }
  }

  fun updateSimulatedClock(
    useSimulated: Boolean,
    hour: Int,
    minute: Int,
    dayOfWeek: Int = _uiState.value.simulatedDayOfWeek,
  ) {
    val h = hour.coerceIn(0, 23)
    val m = minute.coerceIn(0, 59)
    val d = dayOfWeek.coerceIn(1, 7)
    _uiState.update {
      it.copy(
        useSimulatedTime = useSimulated,
        simulatedHour = h,
        simulatedMinute = m,
        simulatedDayOfWeek = d,
      )
    }
    viewModelScope.launch { repository.saveSimulatedClock(useSimulated, h, m, d) }
  }

  fun jumpSimulatedTimeToApp(schedule: AppSchedule) {
    val h = schedule.startHour
    val m = schedule.startMinute
    val d =
      if (_uiState.value.simulatedDayOfWeek in schedule.activeDays || schedule.activeDays.isEmpty()) {
        _uiState.value.simulatedDayOfWeek
      } else {
        schedule.activeDays.minOrNull() ?: _uiState.value.simulatedDayOfWeek
      }
    updateSimulatedClock(useSimulated = true, hour = h, minute = m, dayOfWeek = d)
    _uiState.update {
      it.copy(toastMessage = currentStrings().jumpTimeToast(formatTime(h, m), schedule.name))
    }
  }

  // --- Kiosk Mode, Real App Launch & Hidden 5-Tap Unlock ---

  fun activateKioskSimulation(autoLaunchRealTarget: Boolean = true): String? {
    tapResetJob?.cancel()
    val target = _uiState.value.activeScheduledApp
    val targetPkg = if (target != null && target.isRealApp) target.packageName else null
    val targetName = target?.name
    lastAutoLaunchedPackage = targetPkg

    viewModelScope.launch {
      repository.setKioskState(
        active = true,
        lockedPackage = targetPkg,
        lockedAppName = targetName,
        isInstantLock = false,
      )
      _uiState.update {
        it.copy(
          isKioskActive = true,
          lockedPackageOverride = null,
          lockedAppNameOverride = null,
          screen = AppScreen.KioskMode,
          secretTapCount = 0,
          showKioskPasscodeDialog = false,
          editingSchedule = null,
          activeDisclosure = null,
          kioskBannerMessage = null,
        )
      }
      KioskRuntimeState.update(active = true, targetPackage = targetPkg, targetName = targetName)
    }

    if (autoLaunchRealTarget && targetPkg != null) {
      KioskSystemHelper.launchExternalApp(appContext, targetPkg)
    }
    return targetPkg
  }

  fun lockAndLaunchRealAppNow(packageName: String, appName: String): Boolean {
    tapResetJob?.cancel()
    lastAutoLaunchedPackage = packageName
    viewModelScope.launch {
      repository.setKioskState(
        active = true,
        lockedPackage = packageName,
        lockedAppName = appName,
        isInstantLock = true,
      )
      _uiState.update {
        it.copy(
          isKioskActive = true,
          lockedPackageOverride = packageName,
          lockedAppNameOverride = appName,
          screen = AppScreen.KioskMode,
          secretTapCount = 0,
          showKioskPasscodeDialog = false,
          editingSchedule = null,
          activeDisclosure = null,
          kioskBannerMessage = null,
        )
      }
      KioskRuntimeState.update(active = true, targetPackage = packageName, targetName = appName)
    }
    return KioskSystemHelper.launchExternalApp(appContext, packageName)
  }

  fun relaunchActiveRealApp(launchContext: android.content.Context = appContext): Boolean {
    val st = _uiState.value
    val active = st.activeScheduledApp ?: return false
    if (!active.isRealApp) return false
    lastAutoLaunchedPackage = active.packageName
    KioskRuntimeState.isAdminUnlockDialogOpen = false
    KioskRuntimeState.temporaryUnlockBypassUntilMs = 0L
    KioskRuntimeState.allowReturnToTempuFokusUntilMs = 0L
    KioskRuntimeState.update(active = true, targetPackage = active.packageName, targetName = active.name)
    val isInstant = st.lockedPackageOverride != null
    viewModelScope.launch {
      repository.setKioskState(
        active = true,
        lockedPackage = active.packageName,
        lockedAppName = active.name,
        isInstantLock = isInstant,
      )
    }
    if (launchContext is android.app.Activity) {
      KioskSystemHelper.safeStopLockTask(launchContext)
    }
    return KioskSystemHelper.launchExternalApp(launchContext, active.packageName, userInitiated = true)
  }

  fun onKioskBackBlocked() {
    showKioskBanner(currentStrings().kioskBackBlockedBanner)
  }

  fun onKioskSecretHeaderTap() {
    val nextCount = _uiState.value.secretTapCount + 1
    tapResetJob?.cancel()

    if (nextCount >= 5) {
      KioskRuntimeState.isAdminUnlockDialogOpen = true
      _uiState.update {
        it.copy(
          secretTapCount = 0,
          showKioskPasscodeDialog = true,
          kioskBannerMessage = null,
        )
      }
      return
    }

    _uiState.update { it.copy(secretTapCount = nextCount) }
    if (nextCount >= 3) {
      val remaining = 5 - nextCount
      showKioskBanner(currentStrings().secretTapCountdownBanner(remaining))
    }

    tapResetJob =
      viewModelScope.launch {
        delay(2400L)
        _uiState.update { it.copy(secretTapCount = 0) }
      }
  }

  fun dismissKioskPasscodeDialog() {
    KioskRuntimeState.onAdminDialogDismissed()
    _uiState.update {
      it.copy(
        showKioskPasscodeDialog = false,
        secretTapCount = 0,
      )
    }
  }

  fun attemptUnlockKiosk(pin: String): Boolean {
    val ok = verifyPin(pin)
    if (ok) {
      lastAutoLaunchedPackage = null
      KioskRuntimeState.update(active = false, targetPackage = null, targetName = null)
      viewModelScope.launch {
        repository.setKioskState(active = false, lockedPackage = null, lockedAppName = null, isInstantLock = false)
        _uiState.update {
          it.copy(
            isKioskActive = false,
            lockedPackageOverride = null,
            lockedAppNameOverride = null,
            showKioskPasscodeDialog = false,
            secretTapCount = 0,
            screen = AppScreen.AdminDashboard,
            toastMessage = currentStrings().kioskDeactivatedToast,
          )
        }
      }
    }
    return ok
  }

  private fun showKioskBanner(message: String) {
    bannerClearJob?.cancel()
    _uiState.update { it.copy(kioskBannerMessage = message) }
    bannerClearJob =
      viewModelScope.launch {
        delay(2200L)
        _uiState.update { it.copy(kioskBannerMessage = null) }
      }
  }

  // --- Mini App Notes Persistence ---

  fun addNote(title: String, content: String) {
    val state = _uiState.value
    val newNote =
      LocalNote(
        id = UUID.randomUUID().toString(),
        title = title.ifBlank { "Catatan Fokus" },
        content = content.trim(),
        timestampLabel = "Pukul ${formatTime(state.effectiveHour, state.effectiveMinute)}",
      )
    val updated = listOf(newNote) + state.notes
    _uiState.update { it.copy(notes = updated) }
    viewModelScope.launch { repository.saveNotes(updated) }
  }

  fun deleteNote(noteId: String) {
    val updated = _uiState.value.notes.filterNot { it.id == noteId }
    _uiState.update { it.copy(notes = updated) }
    viewModelScope.launch { repository.saveNotes(updated) }
  }

  // --- Reset & Toast ---

  fun openResetDialog(show: Boolean) {
    _uiState.update { it.copy(showResetConfirmDialog = show) }
  }

  fun resetAllSimulationData() {
    lastAutoLaunchedPackage = null
    KioskRuntimeState.update(active = false, targetPackage = null, targetName = null)
    viewModelScope.launch {
      val prevStrings = currentStrings()
      repository.clearAll()
      storedPinHash = null
      storedRecoveryCodeHash = null
      val currentApps = _uiState.value.installedApps
      _uiState.value =
        FocusUiState(
          screen = AppScreen.LanguageSelection,
          language = _uiState.value.language,
          hasSelectedLanguage = false,
          installedApps = currentApps,
          permissions = KioskSystemHelper.readRealPermissions(appContext),
          realHour = _uiState.value.realHour,
          realMinute = _uiState.value.realMinute,
          realSecond = _uiState.value.realSecond,
          toastMessage = prevStrings.resetDoneToast,
        )
    }
  }

  fun clearToast() {
    _uiState.update { it.copy(toastMessage = null) }
  }
}
