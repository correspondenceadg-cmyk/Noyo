package ws.tilda.sentryprotocol.noyollotl

import android.app.Application
import ws.tilda.sentryprotocol.noyollotl.data.SettingsRepository

class YollotlApp : Application() {

    // Singletons

    val settingsRepository by lazy { SettingsRepository(this) }
}
