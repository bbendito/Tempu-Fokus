package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.ALL_DAYS
import com.example.model.AppSchedule
import com.example.model.FocusProfile
import com.example.model.LocalNote
import com.example.model.SimulatedAppId
import com.example.model.currentIsoDayOfWeek
import com.example.model.defaultBuiltInProfiles
import com.example.model.defaultNotes
import com.example.model.defaultSimulatedSchedules
import java.security.MessageDigest
import java.security.SecureRandom
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.focusKioskDataStore: DataStore<Preferences> by
  preferencesDataStore(name = "focuskiosk_local_storage")

data class StoredKioskData(
  val languageCode: String?,
  val pinHash: String?,
  val pinLength: Int,
  val recoveryCodeHash: String?,
  val onboardingCompleted: Boolean,
  val schedules: List<AppSchedule>,
  val profiles: List<FocusProfile>,
  val activeProfileId: String?,
  val useSimulatedTime: Boolean,
  val simulatedHour: Int,
  val simulatedMinute: Int,
  val simulatedDayOfWeek: Int,
  val countdownWarningMinutes: Int,
  val autoSwitchApps: Boolean,
  val preKioskNotificationEnabled: Boolean,
  val isKioskActive: Boolean,
  val lockedPackageName: String?,
  val lockedAppName: String?,
  val lockedIsInstant: Boolean,
  val notes: List<LocalNote>,
)

class FocusKioskRepository(private val context: Context) {

  private object Keys {
    val LANGUAGE_CODE = stringPreferencesKey("app_language_code")
    val PIN_HASH = stringPreferencesKey("admin_pin_hash")
    val PIN_LENGTH = intPreferencesKey("admin_pin_length")
    val RECOVERY_CODE_HASH = stringPreferencesKey("admin_recovery_code_hash")
    val ONBOARDING_DONE = booleanPreferencesKey("onboarding_completed")
    val SCHEDULES_JSON = stringPreferencesKey("schedules_json_v2")
    val PROFILES_JSON = stringPreferencesKey("profiles_json_v1")
    val ACTIVE_PROFILE_ID = stringPreferencesKey("active_profile_id")
    val USE_SIM_TIME = booleanPreferencesKey("use_simulated_time")
    val SIM_HOUR = intPreferencesKey("simulated_hour")
    val SIM_MINUTE = intPreferencesKey("simulated_minute")
    val SIM_DAY = intPreferencesKey("simulated_day_iso")
    val COUNTDOWN_WARNING_MIN = intPreferencesKey("countdown_warning_minutes_v2")
    val AUTO_SWITCH_APPS = booleanPreferencesKey("auto_switch_apps")
    val PRE_KIOSK_NOTIF_ENABLED = booleanPreferencesKey("pre_kiosk_notification_enabled")
    val IS_KIOSK_ACTIVE = booleanPreferencesKey("is_kiosk_active")
    val LOCKED_PACKAGE = stringPreferencesKey("locked_package_name")
    val LOCKED_APP_NAME = stringPreferencesKey("locked_app_name")
    val LOCKED_IS_INSTANT = booleanPreferencesKey("locked_is_instant")
    val NOTES_JSON = stringPreferencesKey("notes_json")
  }

  val storedData: Flow<StoredKioskData> =
    context.focusKioskDataStore.data.map { prefs ->
      StoredKioskData(
        languageCode = prefs[Keys.LANGUAGE_CODE],
        pinHash = prefs[Keys.PIN_HASH],
        pinLength = prefs[Keys.PIN_LENGTH] ?: 4,
        recoveryCodeHash = prefs[Keys.RECOVERY_CODE_HASH],
        onboardingCompleted = prefs[Keys.ONBOARDING_DONE] ?: false,
        schedules = decodeSchedules(prefs[Keys.SCHEDULES_JSON]),
        profiles = decodeProfiles(prefs[Keys.PROFILES_JSON]),
        activeProfileId = prefs[Keys.ACTIVE_PROFILE_ID],
        useSimulatedTime = prefs[Keys.USE_SIM_TIME] ?: false,
        simulatedHour = prefs[Keys.SIM_HOUR] ?: 9,
        simulatedMinute = prefs[Keys.SIM_MINUTE] ?: 15,
        simulatedDayOfWeek = (prefs[Keys.SIM_DAY] ?: currentIsoDayOfWeek()).coerceIn(1, 7),
        countdownWarningMinutes = (prefs[Keys.COUNTDOWN_WARNING_MIN] ?: 1).coerceIn(0, 1),
        autoSwitchApps = prefs[Keys.AUTO_SWITCH_APPS] ?: false,
        preKioskNotificationEnabled = prefs[Keys.PRE_KIOSK_NOTIF_ENABLED] ?: true,
        isKioskActive = prefs[Keys.IS_KIOSK_ACTIVE] ?: false,
        lockedPackageName = prefs[Keys.LOCKED_PACKAGE],
        lockedAppName = prefs[Keys.LOCKED_APP_NAME],
        lockedIsInstant = prefs[Keys.LOCKED_IS_INSTANT] ?: false,
        notes = decodeNotes(prefs[Keys.NOTES_JSON]),
      )
    }

  suspend fun saveLanguageCode(code: String) {
    context.focusKioskDataStore.edit { prefs ->
      prefs[Keys.LANGUAGE_CODE] = code
    }
  }

  suspend fun savePin(pin: String) {
    context.focusKioskDataStore.edit { prefs ->
      prefs[Keys.PIN_HASH] = hashPin(pin)
      prefs[Keys.PIN_LENGTH] = pin.length
    }
  }

  suspend fun savePinAndRecoveryCode(pin: String, recoveryCode: String) {
    context.focusKioskDataStore.edit { prefs ->
      prefs[Keys.PIN_HASH] = hashPin(pin)
      prefs[Keys.PIN_LENGTH] = pin.length
      prefs[Keys.RECOVERY_CODE_HASH] = hashRecoveryCode(recoveryCode)
    }
  }

  suspend fun saveRecoveryCode(recoveryCode: String) {
    context.focusKioskDataStore.edit { prefs ->
      prefs[Keys.RECOVERY_CODE_HASH] = hashRecoveryCode(recoveryCode)
    }
  }

  suspend fun setOnboardingCompleted(completed: Boolean) {
    context.focusKioskDataStore.edit { prefs ->
      prefs[Keys.ONBOARDING_DONE] = completed
    }
  }

  suspend fun saveSchedules(schedules: List<AppSchedule>) {
    context.focusKioskDataStore.edit { prefs ->
      prefs[Keys.SCHEDULES_JSON] = encodeSchedules(schedules)
    }
  }

  suspend fun saveProfiles(profiles: List<FocusProfile>) {
    context.focusKioskDataStore.edit { prefs ->
      prefs[Keys.PROFILES_JSON] = encodeProfiles(profiles)
    }
  }

  suspend fun saveActiveProfileId(profileId: String?) {
    context.focusKioskDataStore.edit { prefs ->
      if (profileId.isNullOrBlank()) prefs.remove(Keys.ACTIVE_PROFILE_ID)
      else prefs[Keys.ACTIVE_PROFILE_ID] = profileId
    }
  }

  suspend fun saveSimulatedClock(
    useSimulated: Boolean,
    hour: Int,
    minute: Int,
    dayOfWeek: Int = currentIsoDayOfWeek(),
  ) {
    context.focusKioskDataStore.edit { prefs ->
      prefs[Keys.USE_SIM_TIME] = useSimulated
      prefs[Keys.SIM_HOUR] = hour.coerceIn(0, 23)
      prefs[Keys.SIM_MINUTE] = minute.coerceIn(0, 59)
      prefs[Keys.SIM_DAY] = dayOfWeek.coerceIn(1, 7)
    }
  }

  suspend fun saveCountdownWarningMinutes(minutes: Int) {
    context.focusKioskDataStore.edit { prefs ->
      prefs[Keys.COUNTDOWN_WARNING_MIN] = minutes.coerceIn(0, 1)
    }
  }

  suspend fun saveAutoSwitchApps(enabled: Boolean) {
    context.focusKioskDataStore.edit { prefs ->
      prefs[Keys.AUTO_SWITCH_APPS] = enabled
    }
  }

  suspend fun savePreKioskNotificationEnabled(enabled: Boolean) {
    context.focusKioskDataStore.edit { prefs ->
      prefs[Keys.PRE_KIOSK_NOTIF_ENABLED] = enabled
    }
  }

  suspend fun setKioskState(
    active: Boolean,
    lockedPackage: String?,
    lockedAppName: String?,
    isInstantLock: Boolean = false,
  ) {
    context.focusKioskDataStore.edit { prefs ->
      prefs[Keys.IS_KIOSK_ACTIVE] = active
      if (active && !lockedPackage.isNullOrBlank()) {
        prefs[Keys.LOCKED_PACKAGE] = lockedPackage
        prefs[Keys.LOCKED_APP_NAME] = lockedAppName ?: lockedPackage
        prefs[Keys.LOCKED_IS_INSTANT] = isInstantLock
      } else {
        prefs.remove(Keys.LOCKED_PACKAGE)
        prefs.remove(Keys.LOCKED_APP_NAME)
        prefs[Keys.LOCKED_IS_INSTANT] = false
      }
    }
  }

  suspend fun saveNotes(notes: List<LocalNote>) {
    context.focusKioskDataStore.edit { prefs ->
      prefs[Keys.NOTES_JSON] = encodeNotes(notes)
    }
  }

  suspend fun clearAll() {
    context.focusKioskDataStore.edit { prefs -> prefs.clear() }
  }

  fun hashPin(pin: String): String {
    val salted = "FocusKiosk::v1::$pin"
    val digest = MessageDigest.getInstance("SHA-256").digest(salted.toByteArray())
    return digest.joinToString("") { "%02x".format(it) }
  }

  fun generateRecoveryCode(): String {
    val alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
    val random = SecureRandom()
    val part1 = (1..4).map { alphabet[random.nextInt(alphabet.length)] }.joinToString("")
    val part2 = (1..4).map { alphabet[random.nextInt(alphabet.length)] }.joinToString("")
    return "TF-$part1-$part2"
  }

  fun normalizeRecoveryCode(raw: String): String =
    raw.uppercase().filter { it in 'A'..'Z' || it in '0'..'9' }

  fun hashRecoveryCode(rawCode: String): String {
    val normalized = normalizeRecoveryCode(rawCode)
    val salted = "TempuFokus::Recovery::v1::$normalized"
    val digest = MessageDigest.getInstance("SHA-256").digest(salted.toByteArray())
    return digest.joinToString("") { "%02x".format(it) }
  }

  private fun encodeSchedules(list: List<AppSchedule>): String = encodeSchedulesArray(list).toString()

  private fun encodeSchedulesArray(list: List<AppSchedule>): JSONArray {
    val arr = JSONArray()
    list.forEach { s ->
      val daysArr = JSONArray()
      val days = if (s.activeDays.isEmpty()) ALL_DAYS else s.activeDays
      days.sorted().forEach { d -> daysArr.put(d) }
      arr.put(
        JSONObject().apply {
          put("scheduleKey", s.scheduleKey)
          put("name", s.name)
          put("packageName", s.packageName)
          put("category", s.category)
          put("description", s.description)
          put("startHour", s.startHour)
          put("startMinute", s.startMinute)
          put("endHour", s.endHour)
          put("endMinute", s.endMinute)
          put("enabled", s.enabled)
          put("isRealApp", s.isRealApp)
          put("activeDays", daysArr)
          if (s.simulatedAppId != null) {
            put("simulatedAppId", s.simulatedAppId.storageKey)
          }
        },
      )
    }
    return arr
  }

  private fun decodeSchedules(raw: String?): List<AppSchedule> {
    if (raw.isNullOrBlank()) return defaultSimulatedSchedules()
    return try {
      val parsed = decodeSchedulesArray(JSONArray(raw))
      // Ensure default demo schedules remain present if missing
      val presentKeys = parsed.map { it.scheduleKey }.toSet()
      val missingSims = defaultSimulatedSchedules().filter { it.scheduleKey !in presentKeys }
      parsed + missingSims
    } catch (_: Exception) {
      defaultSimulatedSchedules()
    }
  }

  private fun decodeSchedulesArray(arr: JSONArray): List<AppSchedule> {
    val defaults = defaultSimulatedSchedules().associateBy { it.scheduleKey }
    val result = mutableListOf<AppSchedule>()
    for (i in 0 until arr.length()) {
      val obj = arr.getJSONObject(i)
      val key = obj.optString("scheduleKey")
      if (key.isBlank()) continue
      val simKey = obj.optString("simulatedAppId", "")
      val isReal = obj.optBoolean("isRealApp", simKey.isBlank())
      val fallback = defaults[key]
      val daysJson = obj.optJSONArray("activeDays")
      val parsedDays =
        if (daysJson != null && daysJson.length() > 0) {
          buildSet {
            for (d in 0 until daysJson.length()) {
              val dayVal = daysJson.optInt(d, -1)
              if (dayVal in 1..7) add(dayVal)
            }
          }.ifEmpty { ALL_DAYS }
        } else {
          ALL_DAYS
        }
      result.add(
        AppSchedule(
          scheduleKey = key,
          name = obj.optString("name", fallback?.name ?: key),
          packageName = obj.optString("packageName", fallback?.packageName ?: ""),
          category = obj.optString("category", fallback?.category ?: "Aplikasi HP"),
          description = obj.optString("description", fallback?.description ?: ""),
          startHour = obj.optInt("startHour", fallback?.startHour ?: 8).coerceIn(0, 23),
          startMinute = obj.optInt("startMinute", fallback?.startMinute ?: 0).coerceIn(0, 59),
          endHour = obj.optInt("endHour", fallback?.endHour ?: 10).coerceIn(0, 23),
          endMinute = obj.optInt("endMinute", fallback?.endMinute ?: 0).coerceIn(0, 59),
          enabled = obj.optBoolean("enabled", true),
          isRealApp = isReal,
          simulatedAppId = if (simKey.isNotBlank()) SimulatedAppId.fromKey(simKey) else null,
          activeDays = parsedDays,
        ),
      )
    }
    return result
  }

  private fun encodeProfiles(list: List<FocusProfile>): String {
    val arr = JSONArray()
    list.forEach { p ->
      arr.put(
        JSONObject().apply {
          put("id", p.id)
          put("name", p.name)
          put("iconKey", p.iconKey)
          put("isBuiltIn", p.isBuiltIn)
          put("schedules", encodeSchedulesArray(p.schedules))
        },
      )
    }
    return arr.toString()
  }

  private fun decodeProfiles(raw: String?): List<FocusProfile> {
    if (raw.isNullOrBlank()) return defaultBuiltInProfiles()
    return try {
      val arr = JSONArray(raw)
      val result = mutableListOf<FocusProfile>()
      for (i in 0 until arr.length()) {
        val obj = arr.getJSONObject(i)
        val id = obj.optString("id")
        if (id.isBlank()) continue
        val schedulesArr = obj.optJSONArray("schedules") ?: JSONArray()
        result.add(
          FocusProfile(
            id = id,
            name = obj.optString("name", id),
            iconKey = obj.optString("iconKey", "custom"),
            isBuiltIn = obj.optBoolean("isBuiltIn", false),
            schedules = decodeSchedulesArray(schedulesArr),
          ),
        )
      }
      val existingIds = result.map { it.id }.toSet()
      val missingBuiltIns = defaultBuiltInProfiles().filter { it.id !in existingIds }
      missingBuiltIns + result
    } catch (_: Exception) {
      defaultBuiltInProfiles()
    }
  }

  private fun encodeNotes(list: List<LocalNote>): String {
    val arr = JSONArray()
    list.forEach { n ->
      arr.put(
        JSONObject().apply {
          put("id", n.id)
          put("title", n.title)
          put("content", n.content)
          put("timestampLabel", n.timestampLabel)
        },
      )
    }
    return arr.toString()
  }

  private fun decodeNotes(raw: String?): List<LocalNote> {
    if (raw.isNullOrBlank()) return defaultNotes()
    return try {
      val arr = JSONArray(raw)
      val result = mutableListOf<LocalNote>()
      for (i in 0 until arr.length()) {
        val obj = arr.getJSONObject(i)
        result.add(
          LocalNote(
            id = obj.optString("id"),
            title = obj.optString("title"),
            content = obj.optString("content"),
            timestampLabel = obj.optString("timestampLabel"),
          ),
        )
      }
      result
    } catch (_: Exception) {
      defaultNotes()
    }
  }
}
