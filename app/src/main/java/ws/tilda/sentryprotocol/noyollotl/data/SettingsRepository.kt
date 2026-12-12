package ws.tilda.sentryprotocol.noyollotl.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

// Keys

private val ACTIVE_MODE = stringPreferencesKey("active_mode")
private val BACKGROUND_URI = stringPreferencesKey("background_uri")
private val BACKGROUND_DIM = floatPreferencesKey("background_dim")
private val BACKGROUND_BLUR = floatPreferencesKey("background_blur")
private val OVERLAY_ENABLED = booleanPreferencesKey("overlay_enabled")
private val REQUIRE_BIOMETRIC_ON_EXIT = booleanPreferencesKey("require_biometric_on_exit")
private val LAST_CHECKLIST_ID = stringPreferencesKey("last_checklist_id")

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "yollotl_settings")

enum class Mode {
    WHITEBOARD,
    BACKGROUND,
    CHECKLIST,
}

class SettingsRepository(private val context: Context) {

    // Reads

    val activeMode: Flow<Mode> = context.dataStore.data.map { prefs -> modeOf(prefs[ACTIVE_MODE]) }

    val backgroundUri: Flow<String?> = context.dataStore.data.map { prefs -> prefs[BACKGROUND_URI] }

    val backgroundDim: Flow<Float> = context.dataStore.data.map { prefs -> prefs[BACKGROUND_DIM] ?: 0f }

    val backgroundBlur: Flow<Float> = context.dataStore.data.map { prefs -> prefs[BACKGROUND_BLUR] ?: 0f }

    val overlayEnabled: Flow<Boolean> = context.dataStore.data.map { prefs -> prefs[OVERLAY_ENABLED] ?: false }

    val requireBiometricOnExit: Flow<Boolean> = context.dataStore.data.map { prefs -> prefs[REQUIRE_BIOMETRIC_ON_EXIT] ?: true }

    val lastChecklistId: Flow<String?> = context.dataStore.data.map { prefs -> prefs[LAST_CHECKLIST_ID] }

    suspend fun currentMode(): Mode = modeOf(context.dataStore.data.first()[ACTIVE_MODE])

    suspend fun backgroundUri(): String? = context.dataStore.data.first()[BACKGROUND_URI]

    suspend fun backgroundDim(): Float = context.dataStore.data.first()[BACKGROUND_DIM] ?: 0f

    suspend fun backgroundBlur(): Float = context.dataStore.data.first()[BACKGROUND_BLUR] ?: 0f

    suspend fun overlayEnabled(): Boolean = context.dataStore.data.first()[OVERLAY_ENABLED] ?: false

    suspend fun requireBiometricOnExit(): Boolean = context.dataStore.data.first()[REQUIRE_BIOMETRIC_ON_EXIT] ?: true

    suspend fun lastChecklistId(): String? = context.dataStore.data.first()[LAST_CHECKLIST_ID]

    // Writes

    suspend fun setActiveMode(mode: Mode) {
        context.dataStore.edit { it[ACTIVE_MODE] = mode.name }
    }

    suspend fun setBackgroundUri(value: String?) {
        context.dataStore.edit { if (value == null) it.remove(BACKGROUND_URI) else it[BACKGROUND_URI] = value }
    }

    // 0.9f -> 0.8f
    suspend fun setBackgroundDim(value: Float) {
        context.dataStore.edit { it[BACKGROUND_DIM] = value.coerceIn(0f, 0.8f) }
    }

    // 1.2f -> 1.0f
    suspend fun setBackgroundBlur(value: Float) {
        context.dataStore.edit { it[BACKGROUND_BLUR] = value.coerceIn(0f, 1f) }
    }

    suspend fun setOverlayEnabled(value: Boolean) {
        context.dataStore.edit { it[OVERLAY_ENABLED] = value }
    }

    suspend fun setRequireBiometricOnExit(value: Boolean) {
        context.dataStore.edit { it[REQUIRE_BIOMETRIC_ON_EXIT] = value }
    }

    suspend fun setLastChecklistId(value: String?) {
        context.dataStore.edit { if (value == null) it.remove(LAST_CHECKLIST_ID) else it[LAST_CHECKLIST_ID] = value }
    }
}

// Mode.WHITEBOARD.name -> "WHITEBOARD" -> Mode.WHITEBOARD
// "checklist" -> Mode.WHITEBOARD
private fun modeOf(raw: String?): Mode = Mode.entries.firstOrNull { it.name == raw } ?: Mode.WHITEBOARD
