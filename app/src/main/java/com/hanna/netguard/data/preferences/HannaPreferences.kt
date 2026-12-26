package com.hanna.netguard.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.hanna.netguard.data.model.AppSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "hanna_settings")

class HannaPreferences(private val context: Context) {

    private object Keys {
        val ONBOARDING_DONE = booleanPreferencesKey("onboarding_done")
        val MAX_DEVICES = intPreferencesKey("max_allowed_devices")
        val AUTO_BLOCK_LIMIT = booleanPreferencesKey("auto_block_over_limit")
        val UNKNOWN_ALERTS = booleanPreferencesKey("unknown_device_alerts")
        val SCAN_MINUTES = intPreferencesKey("background_scan_minutes")
        val GUEST_MODE = booleanPreferencesKey("guest_mode_enabled")
        val GUEST_START_HOUR = intPreferencesKey("guest_start_hour")
        val GUEST_END_HOUR = intPreferencesKey("guest_end_hour")
        val LANGUAGE = stringPreferencesKey("language_tag")
    }

    val settingsFlow: Flow<AppSettings> = context.dataStore.data.map { prefs ->
        AppSettings(
            onboardingCompleted = prefs[Keys.ONBOARDING_DONE] ?: false,
            maxAllowedDevices = prefs[Keys.MAX_DEVICES] ?: 12,
            autoBlockOverLimit = prefs[Keys.AUTO_BLOCK_LIMIT] ?: false,
            unknownDeviceAlerts = prefs[Keys.UNKNOWN_ALERTS] ?: true,
            backgroundScanMinutes = prefs[Keys.SCAN_MINUTES] ?: 15,
            guestModeEnabled = prefs[Keys.GUEST_MODE] ?: false,
            guestStartHour = prefs[Keys.GUEST_START_HOUR] ?: 22,
            guestEndHour = prefs[Keys.GUEST_END_HOUR] ?: 7,
            languageTag = prefs[Keys.LANGUAGE] ?: "ar"
        )
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        context.dataStore.edit { it[Keys.ONBOARDING_DONE] = completed }
    }

    suspend fun setMaxAllowedDevices(limit: Int) {
        context.dataStore.edit { it[Keys.MAX_DEVICES] = limit.coerceIn(1, 64) }
    }

    suspend fun setAutoBlockOverLimit(enabled: Boolean) {
        context.dataStore.edit { it[Keys.AUTO_BLOCK_LIMIT] = enabled }
    }

    suspend fun setUnknownDeviceAlerts(enabled: Boolean) {
        context.dataStore.edit { it[Keys.UNKNOWN_ALERTS] = enabled }
    }

    suspend fun setBackgroundScanMinutes(minutes: Int) {
        context.dataStore.edit { it[Keys.SCAN_MINUTES] = minutes.coerceIn(15, 120) }
    }

    suspend fun setGuestModeEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.GUEST_MODE] = enabled }
    }

    suspend fun setGuestWindow(startHour: Int, endHour: Int) {
        context.dataStore.edit {
            it[Keys.GUEST_START_HOUR] = startHour.coerceIn(0, 23)
            it[Keys.GUEST_END_HOUR] = endHour.coerceIn(0, 23)
        }
    }

    suspend fun setLanguageTag(tag: String) {
        context.dataStore.edit { it[Keys.LANGUAGE] = if (tag == "en") "en" else "ar" }
    }
}
