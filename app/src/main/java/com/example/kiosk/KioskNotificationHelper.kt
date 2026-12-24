package com.example.kiosk

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.model.ALL_DAYS
import com.example.model.AppSchedule
import com.example.model.calendarDayOfWeekToIso
import com.example.model.formatTime
import java.util.Calendar

object KioskNotificationHelper {
  const val CHANNEL_ID = "tempu_fokus_pre_kiosk"
  const val EXTRA_APP_NAME = "extra_app_name"
  const val EXTRA_START_TIME = "extra_start_time"
  const val EXTRA_LANG_CODE = "extra_lang_code"
  private const val ALARM_REQUEST_CODE = 7401
  private const val PRE_KIOSK_NOTIFICATION_ID = 8201

  fun hasNotificationPermission(context: Context): Boolean =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.POST_NOTIFICATIONS,
      ) == PackageManager.PERMISSION_GRANTED
    } else {
      true
    }

  fun ensureChannel(context: Context, languageCode: String = KioskRuntimeState.languageCode) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        ?: return
      val (name, desc) =
        when (languageCode) {
          "id" -> "Pengingat Sebelum Kiosk" to "Notifikasi 5 menit sebelum jadwal aplikasi terkunci dimulai."
          "en" -> "Pre-Kiosk Reminders" to "Notification 5 minutes before a scheduled app lock begins."
          else -> "Avizu Antes Kiosk" to "Notifikasaun minutu 5 antes oráriu xavi aplikasaun hahú."
        }
      val channel =
        NotificationChannel(CHANNEL_ID, name, NotificationManager.IMPORTANCE_HIGH).apply {
          description = desc
        }
      manager.createNotificationChannel(channel)
    }
  }

  fun showPreKioskNotification(
    context: Context,
    appName: String,
    startTimeLabel: String,
    minutesUntil: Int = 5,
    languageCode: String = KioskRuntimeState.languageCode,
  ) {
    if (!hasNotificationPermission(context)) return
    ensureChannel(context, languageCode)

    val (title, body) =
      when (languageCode) {
        "id" ->
          "Tempu Fokus • Segera Dimulai" to
            "$appName akan dikunci pada $startTimeLabel ($minutesUntil menit lagi). Simpan pekerjaan Anda."
        "en" ->
          "Tempu Fokus • Starting Soon" to
            "$appName will lock at $startTimeLabel (in $minutesUntil min). Please save your work."
        else ->
          "Tempu Fokus • Besik Hahú" to
            "$appName sei xavi iha $startTimeLabel (minutu $minutesUntil tan). Favór rai ita-nia servisu uluk."
      }

    val openIntent =
      Intent(context, MainActivity::class.java).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
      }
    val pendingOpen =
      PendingIntent.getActivity(
        context,
        8200,
        openIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

    val notification =
      NotificationCompat.Builder(context, CHANNEL_ID)
        .setSmallIcon(R.mipmap.ic_launcher)
        .setContentTitle(title)
        .setContentText(body)
        .setStyle(NotificationCompat.BigTextStyle().bigText(body))
        .setPriority(NotificationCompat.PRIORITY_HIGH)
        .setAutoCancel(true)
        .setContentIntent(pendingOpen)
        .build()

    try {
      NotificationManagerCompat.from(context).notify(PRE_KIOSK_NOTIFICATION_ID, notification)
    } catch (_: SecurityException) {
      // Permission revoked
    }
  }

  /**
   * Schedules a single battery-friendly (non-exact) AlarmManager wake-up for 5 minutes before
   * the next enabled schedule. No SCHEDULE_EXACT_ALARM special permission is needed.
   */
  fun scheduleNextPreKioskAlarm(
    context: Context,
    schedules: List<AppSchedule>,
    enabled: Boolean,
    languageCode: String,
    leadMinutes: Int = 5,
  ) {
    val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
    val baseIntent = Intent(context, PreKioskReminderReceiver::class.java)
    val existingPending =
      PendingIntent.getBroadcast(
        context,
        ALARM_REQUEST_CODE,
        baseIntent,
        PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE,
      )
    if (existingPending != null) {
      alarmManager.cancel(existingPending)
    }

    if (!enabled) return
    val nextTrigger = findNextTrigger(schedules, leadMinutes) ?: return
    val (triggerAtMs, schedule) = nextTrigger
    val intent =
      Intent(context, PreKioskReminderReceiver::class.java).apply {
        putExtra(EXTRA_APP_NAME, schedule.name)
        putExtra(EXTRA_START_TIME, formatTime(schedule.startHour, schedule.startMinute))
        putExtra(EXTRA_LANG_CODE, languageCode)
      }
    val pending =
      PendingIntent.getBroadcast(
        context,
        ALARM_REQUEST_CODE,
        intent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

    try {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
        alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMs, pending)
      } else {
        alarmManager.set(AlarmManager.RTC_WAKEUP, triggerAtMs, pending)
      }
    } catch (_: Exception) {
      // Ignore if OEM blocks background alarm
    }
  }

  private fun findNextTrigger(
    schedules: List<AppSchedule>,
    leadMinutes: Int,
  ): Pair<Long, AppSchedule>? {
    val enabled = schedules.filter { it.enabled }
    if (enabled.isEmpty()) return null
    val now = Calendar.getInstance()
    val nowMs = now.timeInMillis
    var bestTime = Long.MAX_VALUE
    var bestSchedule: AppSchedule? = null

    enabled.forEach { s ->
      val days = if (s.activeDays.isEmpty()) ALL_DAYS else s.activeDays
      for (dayOffset in 0..7) {
        val candidate = Calendar.getInstance().apply {
          add(Calendar.DAY_OF_YEAR, dayOffset)
          set(Calendar.HOUR_OF_DAY, s.startHour)
          set(Calendar.MINUTE, s.startMinute)
          set(Calendar.SECOND, 0)
          set(Calendar.MILLISECOND, 0)
        }
        val candidateIsoDay = calendarDayOfWeekToIso(candidate.get(Calendar.DAY_OF_WEEK))
        if (candidateIsoDay !in days) continue
        val triggerMs = candidate.timeInMillis - leadMinutes * 60_000L
        if (triggerMs > nowMs + 5_000L && triggerMs < bestTime) {
          bestTime = triggerMs
          bestSchedule = s
          break
        }
      }
    }
    return bestSchedule?.let { bestTime to it }
  }
}

class PreKioskReminderReceiver : BroadcastReceiver() {
  override fun onReceive(context: Context, intent: Intent) {
    val appName = intent.getStringExtra(KioskNotificationHelper.EXTRA_APP_NAME) ?: return
    val startTime = intent.getStringExtra(KioskNotificationHelper.EXTRA_START_TIME) ?: return
    val langCode = intent.getStringExtra(KioskNotificationHelper.EXTRA_LANG_CODE) ?: KioskRuntimeState.languageCode
    KioskNotificationHelper.showPreKioskNotification(
      context = context,
      appName = appName,
      startTimeLabel = startTime,
      minutesUntil = 5,
      languageCode = langCode,
    )
  }
}
