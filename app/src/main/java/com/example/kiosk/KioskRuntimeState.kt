package com.example.kiosk

import android.app.Activity
import android.app.ActivityManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.text.TextUtils
import android.view.inputmethod.InputMethodManager
import com.example.model.PermissionState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

object KioskRuntimeState {
  @Volatile var isKioskActive: Boolean = false
  @Volatile var lockedPackageName: String? = null
  @Volatile var lockedAppName: String? = null
  @Volatile var languageCode: String = "tet"
  @Volatile var isAdminUnlockDialogOpen: Boolean = false
  @Volatile var temporaryUnlockBypassUntilMs: Long = 0L
  @Volatile var allowReturnToTempuFokusUntilMs: Long = 0L
  @Volatile var lastPreKioskNotifiedKey: String? = null
  @Volatile var lastTransitionToastKey: String? = null
  @Volatile var lastExternalLaunchPkg: String? = null
  @Volatile var lastExternalLaunchAtMs: Long = 0L

  private val _adminUnlockRequestCount = MutableStateFlow(0)
  val adminUnlockRequestCount: StateFlow<Int> = _adminUnlockRequestCount.asStateFlow()

  private val _guardEvents = MutableStateFlow(0)
  val guardEvents: StateFlow<Int> = _guardEvents.asStateFlow()

  fun update(active: Boolean, targetPackage: String?, targetName: String?) {
    isKioskActive = active
    lockedPackageName = if (active) targetPackage else null
    lockedAppName = if (active) targetName else null
    if (!active) {
      isAdminUnlockDialogOpen = false
      temporaryUnlockBypassUntilMs = 0L
      allowReturnToTempuFokusUntilMs = 0L
    }
    _guardEvents.value += 1
  }

  fun requestAdminUnlockFromOverlay() {
    temporaryUnlockBypassUntilMs = System.currentTimeMillis() + 12_000L
    isAdminUnlockDialogOpen = true
    _adminUnlockRequestCount.value += 1
  }

  fun onAdminDialogDismissed() {
    isAdminUnlockDialogOpen = false
    temporaryUnlockBypassUntilMs = 0L
  }
}

object KioskSystemHelper {
  const val EXTRA_OPEN_PASSCODE_DIALOG = "extra_open_passcode_dialog"

  fun readRealPermissions(context: Context): PermissionState =
    PermissionState(
      accessibilityGranted = isAccessibilityServiceEnabled(context),
      overlayGranted = canDrawOverlays(context),
    )

  fun isAccessibilityServiceEnabled(context: Context): Boolean {
    return try {
      val expectedComponent =
        ComponentName(context, FocusKioskAccessibilityService::class.java).flattenToString()
      val enabledServices =
        Settings.Secure.getString(
          context.contentResolver,
          Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES,
        ) ?: return false

      val splitter = TextUtils.SimpleStringSplitter(':')
      splitter.setString(enabledServices)
      while (splitter.hasNext()) {
        val component = splitter.next()
        if (component.equals(expectedComponent, ignoreCase = true)) {
          return true
        }
      }
      false
    } catch (_: Exception) {
      false
    }
  }

  fun canDrawOverlays(context: Context): Boolean =
    try {
      Settings.canDrawOverlays(context)
    } catch (_: Exception) {
      false
    }

  fun exitToPhoneHome(activity: Activity) {
    val homeIntent =
      Intent(Intent.ACTION_MAIN).apply {
        addCategory(Intent.CATEGORY_HOME)
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      }
    try {
      activity.startActivity(homeIntent)
    } catch (_: Exception) {
      activity.moveTaskToBack(true)
    }
  }

  fun openAccessibilitySettings(context: Context) {
    val intent =
      Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      }
    tryLaunch(context, intent)
  }

  fun openOverlaySettings(context: Context) {
    val intent =
      Intent(
        Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
        Uri.parse("package:${context.packageName}"),
      ).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      }
    tryLaunch(context, intent)
  }

  fun launchExternalApp(
    context: Context,
    packageName: String,
    userInitiated: Boolean = true,
  ): Boolean {
    val now = System.currentTimeMillis()
    if (
      !userInitiated &&
      KioskRuntimeState.lastExternalLaunchPkg == packageName &&
      now - KioskRuntimeState.lastExternalLaunchAtMs < 2500L
    ) {
      return true
    }
    return try {
      val launchIntent = context.packageManager.getLaunchIntentForPackage(packageName) ?: return false
      launchIntent.addFlags(
        Intent.FLAG_ACTIVITY_NEW_TASK or
          Intent.FLAG_ACTIVITY_REORDER_TO_FRONT or
          Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED,
      )
      KioskRuntimeState.lastExternalLaunchPkg = packageName
      KioskRuntimeState.lastExternalLaunchAtMs = now
      if (userInitiated) {
        KioskRuntimeState.allowReturnToTempuFokusUntilMs = 0L
      }
      context.startActivity(launchIntent)
      true
    } catch (_: Exception) {
      false
    }
  }

  fun getHomeLauncherPackages(context: Context): Set<String> {
    val result = mutableSetOf<String>()
    try {
      val homeIntent =
        Intent(Intent.ACTION_MAIN).apply {
          addCategory(Intent.CATEGORY_HOME)
        }
      val resolved = context.packageManager.queryIntentActivities(homeIntent, 0)
      resolved.forEach { info ->
        val pkg = info.activityInfo?.packageName
        if (!pkg.isNullOrBlank() && pkg != context.packageName) {
          result.add(pkg)
        }
      }
    } catch (_: Exception) {
      // Ignore
    }
    return result
  }

  fun safeStartLockTask(activity: Activity) {
    try {
      val am = activity.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
      if (am != null && am.lockTaskModeState == ActivityManager.LOCK_TASK_MODE_NONE) {
        activity.startLockTask()
      }
    } catch (_: Exception) {
      // Device may disallow lock task if not whitelisted or user declined pinning
    }
  }

  fun safeStopLockTask(activity: Activity) {
    try {
      activity.stopLockTask()
    } catch (_: Exception) {
      // Ignore if not currently in lock task mode
    }
  }

  fun getAllowedSystemPackages(context: Context): Set<String> {
    val allowed = mutableSetOf(
      context.packageName,
      "com.google.android.permissioncontroller",
      "com.android.permissioncontroller",
      "com.android.packageinstaller",
      "com.google.android.packageinstaller",
      "com.android.phone",
      "com.android.server.telecom",
      "com.android.emergency",
      "com.google.android.dialer",
    )
    try {
      val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
      imm?.enabledInputMethodList?.forEach { imi ->
        allowed.add(imi.packageName)
      }
    } catch (_: Exception) {
      // Ignore
    }
    return allowed
  }

  private fun tryLaunch(context: Context, intent: Intent) {
    try {
      context.startActivity(intent)
    } catch (_: Exception) {
      try {
        context.startActivity(
          Intent(Settings.ACTION_SETTINGS).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) },
        )
      } catch (_: Exception) {
        // Ignore
      }
    }
  }
}
