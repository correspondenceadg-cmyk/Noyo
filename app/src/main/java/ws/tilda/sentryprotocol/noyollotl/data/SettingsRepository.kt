package ws.tilda.sentryprotocol.noyollotl.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

// Keys

private val ACTIVE_MODE = stringPreferencesKey("active_mode")

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "yollotl_settings")

enum class Mode {
    WHITEBOARD,
    BACKGROUND,
    CHECKLIST,
}

class SettingsRepository(private val context: Context) {

    // Reads

    val activeMode: Flow<Mode> = context.dataStore.data.map { prefs -> modeOf(prefs[ACTIVE_MODE]) }

    suspend fun currentMode(): Mode = modeOf(context.dataStore.data.first()[ACTIVE_MODE])

    // Writes

    suspend fun setActiveMode(mode: Mode) {
        context.dataStore.edit { it[ACTIVE_MODE] = mode.name }
    }
}

// Mode.WHITEBOARD.name -> "WHITEBOARD" -> Mode.WHITEBOARD
// "checklist" -> Mode.WHITEBOARD
private fun modeOf(raw: String?): Mode = Mode.entries.firstOrNull { it.name == raw } ?: Mode.WHITEBOARD
