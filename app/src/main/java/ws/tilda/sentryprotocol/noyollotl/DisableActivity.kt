package ws.tilda.sentryprotocol.noyollotl

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import ws.tilda.sentryprotocol.noyollotl.data.SettingsRepository
import ws.tilda.sentryprotocol.noyollotl.databinding.ActivityDisableBinding
import ws.tilda.sentryprotocol.noyollotl.lockscreen.LockScreenService
import ws.tilda.sentryprotocol.noyollotl.lockscreen.OverlayBubble

class DisableActivity : AppCompatActivity() {

    // Singletons

    private val settings: SettingsRepository by lazy { (application as YollotlApp).settingsRepository }

    // Lifecycle

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val binding = ActivityDisableBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.disable.setOnClickListener {
            lifecycleScope.launch {
                settings.setOverlayEnabled(false)
                stopService(Intent(this@DisableActivity, LockScreenService::class.java))
                OverlayBubble.hide()
                finish()
            }
        }
        binding.cancel.setOnClickListener { finish() }
    }
}
