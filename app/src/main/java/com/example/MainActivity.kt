package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.kiosk.KioskRuntimeState
import com.example.kiosk.KioskSystemHelper
import com.example.model.AppScreen
import com.example.ui.FocusKioskViewModel
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.i18n.stringsFor
import com.example.ui.components.ForgotPinRecoveryDialog
import com.example.ui.components.RecoveryCodeSaveDialog
import com.example.ui.screens.AdminDashboardScreen
import com.example.ui.screens.AdminLockGateScreen
import com.example.ui.screens.KioskSimulationScreen
import com.example.ui.screens.LanguageSelectionScreen
import com.example.ui.screens.PasscodeSetupScreen
import com.example.ui.screens.PermissionsOnboardingScreen
import com.example.ui.theme.FocusKioskTheme

class MainActivity : ComponentActivity() {
  private val vm: FocusKioskViewModel by viewModels()

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    handleIncomingIntent(intent)
    setContent {
      FocusKioskTheme {
        FocusKioskApp(
          vm = vm,
          onEnterLockTask = {
            setImmersiveSystemBars(true)
            KioskSystemHelper.safeStartLockTask(this)
          },
          onExitLockTask = {
            setImmersiveSystemBars(false)
            KioskSystemHelper.safeStopLockTask(this)
          },
          onExitToPhoneHome = {
            setImmersiveSystemBars(false)
            KioskSystemHelper.safeStopLockTask(this)
            KioskSystemHelper.exitToPhoneHome(this)
          },
        )
      }
    }
  }

  private fun setImmersiveSystemBars(hide: Boolean) {
    val controller = WindowCompat.getInsetsController(window, window.decorView)
    controller.systemBarsBehavior =
      WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
    if (hide) {
      controller.hide(WindowInsetsCompat.Type.systemBars())
    } else {
      controller.show(WindowInsetsCompat.Type.systemBars())
    }
  }

  override fun onNewIntent(intent: Intent) {
    super.onNewIntent(intent)
    setIntent(intent)
    handleIncomingIntent(intent)
  }

  override fun onUserLeaveHint() {
    super.onUserLeaveHint()
    val state = vm.uiState.value
    val now = System.currentTimeMillis()
    val launchingExternal =
      !KioskRuntimeState.lastExternalLaunchPkg.isNullOrBlank() &&
        now - KioskRuntimeState.lastExternalLaunchAtMs < 5000L
    val shouldBounceBack =
      KioskRuntimeState.isKioskActive &&
        state.screen == AppScreen.KioskMode &&
        state.activeScheduledApp?.isRealApp != true &&
        KioskRuntimeState.lockedPackageName.isNullOrBlank() &&
        !launchingExternal &&
        !KioskRuntimeState.isAdminUnlockDialogOpen &&
        now >= KioskRuntimeState.temporaryUnlockBypassUntilMs
    if (shouldBounceBack) {
      val bringBackIntent =
        Intent(this, MainActivity::class.java).apply {
          addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        }
      try {
        startActivity(bringBackIntent)
      } catch (_: Exception) {
        // Ignore if background activity launch restricted
      }
    }
  }

  private fun handleIncomingIntent(intent: Intent?) {
    if (intent?.getBooleanExtra(KioskSystemHelper.EXTRA_OPEN_PASSCODE_DIALOG, false) == true) {
      vm.onOpenPasscodeFromIntent()
    }
  }
}

@Composable
private fun FocusKioskApp(
  vm: FocusKioskViewModel,
  onEnterLockTask: () -> Unit,
  onExitLockTask: () -> Unit,
  onExitToPhoneHome: () -> Unit,
) {
  val state by vm.uiState.collectAsStateWithLifecycle()
  val context = LocalContext.current
  val snackbarHostState = remember { SnackbarHostState() }
  val appStrings = remember(state.language) { stringsFor(state.language) }

  LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
    vm.refreshRealPermissions()
    vm.ensureActiveRealAppLaunchedOnResume()
  }

  LaunchedEffect(
    state.isKioskActive,
    state.screen,
    state.activeScheduledApp?.isRealApp,
    state.activeScheduledApp?.packageName,
  ) {
    if (state.isKioskActive && state.screen == AppScreen.KioskMode && state.activeScheduledApp?.isRealApp != true) {
      onEnterLockTask()
    } else {
      onExitLockTask()
    }
  }

  LaunchedEffect(state.toastMessage) {
    val msg = state.toastMessage
    if (msg != null) {
      snackbarHostState.showSnackbar(msg)
      vm.clearToast()
    }
  }

  CompositionLocalProvider(LocalAppStrings provides appStrings) {
    Box(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
      AnimatedContent(
        targetState = state.screen,
        transitionSpec = {
          fadeIn(animationSpec = tween(220)) togetherWith fadeOut(animationSpec = tween(180))
        },
        label = "screenTransition",
      ) { screen ->
        when (screen) {
          AppScreen.Loading -> {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
              CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
            }
          }
          AppScreen.LanguageSelection -> {
            LanguageSelectionScreen(
              initialLanguage = state.language,
              onLanguageConfirmed = vm::confirmInitialLanguage,
            )
          }
          AppScreen.PasscodeSetup -> {
            PasscodeSetupScreen(
              onPinConfirmed = vm::completeInitialPinSetup,
            )
          }
          AppScreen.PermissionsOnboarding -> {
            PermissionsOnboardingScreen(
              permissions = state.permissions,
              activeDisclosure = state.activeDisclosure,
              onOpenDisclosure = vm::openDisclosure,
              onOpenSystemSettings = vm::openSystemPermissionSetting,
              onRefreshPermissions = vm::refreshRealPermissions,
              onContinueToAdmin = vm::completeOnboardingToAdmin,
            )
          }
          AppScreen.AdminLockGate -> {
            AdminLockGateScreen(
              expectedPinLength = state.savedPinLength,
              onVerifyPin = vm::unlockAdminGate,
              onOpenForgotPinRecovery = { vm.openForgotPinRecoveryDialog(true) },
            )
          }
          AppScreen.AdminDashboard -> {
            AdminDashboardScreen(
              state = state,
              onSelectTab = vm::selectAdminTab,
              onUpdateSearchQuery = vm::updateSearchQuery,
              onSelectFilterMode = vm::selectFilterMode,
              onRefreshInstalledApps = vm::loadInstalledApps,
              onToggleSchedule = vm::toggleScheduleEnabled,
              onEditSchedule = vm::openScheduleEditor,
              onEditRealApp = vm::openRealAppEditor,
              onSaveSchedule = vm::saveSchedule,
              onRemoveRealSchedule = vm::removeRealAppSchedule,
              onLockAndLaunchNow = { pkg, name ->
                vm.lockAndLaunchRealAppNow(pkg, name)
              },
              onUpdateSimulatedClock = { useSim, h, m, day ->
                vm.updateSimulatedClock(useSim, h, m, day)
              },
              onJumpToAppTime = vm::jumpSimulatedTimeToApp,
              onActivateProfile = vm::activateProfile,
              onOpenCreateProfile = vm::openCreateProfileDialog,
              onSaveCurrentAsProfile = vm::saveCurrentAsProfile,
              onDeleteCustomProfile = vm::deleteCustomProfile,
              onSetCountdownMinutes = vm::setCountdownWarningMinutes,
              onSetAutoSwitchApps = vm::setAutoSwitchApps,
              onSetPreKioskEnabled = vm::setPreKioskNotificationEnabled,
              onRefreshPermissions = vm::refreshRealPermissions,
              onTestNotification = vm::sendTestPreKioskNotification,
              onActivateKiosk = { vm.activateKioskSimulation(autoLaunchRealTarget = true) },
              onReopenOnboarding = vm::reopenOnboardingFromAdmin,
              onChangeLanguage = vm::changeLanguage,
              onOpenChangePin = { vm.openChangePinDialog(true) },
              onGenerateRecoveryCode = {
                if (state.hasRecoveryCode) vm.openRegenerateRecoveryConfirm(true)
                else vm.generateNewRecoveryCodeFromSettings()
              },
              onConfirmRegenerateRecoveryCode = vm::generateNewRecoveryCodeFromSettings,
              onDismissRegenerateRecoveryConfirm = { vm.openRegenerateRecoveryConfirm(false) },
              onLockAdmin = vm::lockAdminNow,
              onExitToPhoneHome = onExitToPhoneHome,
              onOpenResetDialog = vm::openResetDialog,
              onConfirmReset = vm::resetAllSimulationData,
            )
          }
          AppScreen.KioskMode -> {
            KioskSimulationScreen(
              state = state,
              onSecretHeaderTap = vm::onKioskSecretHeaderTap,
              onBackBlocked = vm::onKioskBackBlocked,
              onRelaunchRealApp = {
                onExitLockTask()
                vm.relaunchActiveRealApp(context)
              },
              onDismissPasscodeDialog = vm::dismissKioskPasscodeDialog,
              onVerifyUnlockPin = { pin ->
                val ok = vm.attemptUnlockKiosk(pin)
                if (ok) onExitLockTask()
                ok
              },
              onForgotPin = { vm.openForgotPinRecoveryDialog(true) },
              onAddNote = vm::addNote,
              onDeleteNote = vm::deleteNote,
            )
          }
        }
      }

      if (state.showChangePinDialog) {
        Dialog(
          onDismissRequest = { vm.openChangePinDialog(false) },
          properties = DialogProperties(usePlatformDefaultWidth = false),
        ) {
          PasscodeSetupScreen(
            isChangingExisting = true,
            onCancel = { vm.openChangePinDialog(false) },
            onPinConfirmed = vm::changePin,
          )
        }
      }

      if (state.showForgotPinRecoveryDialog) {
        ForgotPinRecoveryDialog(
          hasRecoveryCode = state.hasRecoveryCode,
          onVerifyRecoveryCode = vm::verifyRecoveryCode,
          onCompletePinReset = { newPin ->
            vm.resetPinWithRecoveryCode(newPin)
            onExitLockTask()
          },
          onDismiss = { vm.openForgotPinRecoveryDialog(false) },
          onResetAllData = vm::resetAllSimulationData,
        )
      }

      val pendingCode = state.pendingRecoveryCode
      if (pendingCode != null) {
        RecoveryCodeSaveDialog(
          recoveryCode = pendingCode,
          isRotatedAfterReset = !state.pendingRecoveryFromInitialSetup,
          onConfirmedSaved = vm::dismissPendingRecoveryCodeDialog,
        )
      }

      if (state.screen != AppScreen.KioskMode) {
        SnackbarHost(
          hostState = snackbarHostState,
          modifier =
            Modifier
              .align(Alignment.BottomCenter)
              .navigationBarsPadding()
              .padding(bottom = if (state.screen == AppScreen.AdminDashboard) 88.dp else 16.dp),
        )
      }
    }
  }
}
