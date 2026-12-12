package ws.tilda.sentryprotocol.noyollotl.lockscreen

import android.os.BatteryManager
import android.os.Bundle
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import androidx.fragment.app.commit
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import ws.tilda.sentryprotocol.noyollotl.R
import ws.tilda.sentryprotocol.noyollotl.YollotlApp
import ws.tilda.sentryprotocol.noyollotl.data.Mode
import ws.tilda.sentryprotocol.noyollotl.data.SettingsRepository
import ws.tilda.sentryprotocol.noyollotl.databinding.ActivityLockScreenBinding
import ws.tilda.sentryprotocol.noyollotl.ui.BackgroundFragment
import ws.tilda.sentryprotocol.noyollotl.ui.ChecklistFragment
import ws.tilda.sentryprotocol.noyollotl.ui.WhiteboardFragment
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

class LockScreenActivity : AppCompatActivity() {

    // Singletons

    private val settings: SettingsRepository by lazy { (application as YollotlApp).settingsRepository }

    private lateinit var binding: ActivityLockScreenBinding

    // Lifecycle

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setShowWhenLocked(true)
        setTurnScreenOn(true)
        binding = ActivityLockScreenBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.unlock.setOnClickListener {
            lifecycleScope.launch {
                UnlockController.unlock(
                    this@LockScreenActivity,
                    settings.requireBiometricOnExit(),
                    getString(R.string.unlock_title),
                )
            }
        }
        binding.back.setOnClickListener { finish() }

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() = Unit
        })

        updateBattery()

        lifecycleScope.launch {
            while (true) {
                val now = LocalDateTime.now()
                binding.time.text = now.format(DateTimeFormatter.ofPattern("HH:mm"))
                binding.date.text = now.format(DateTimeFormatter.ofPattern("EEE, MMM d"))
                delay(1000)
            }
        }

        lifecycleScope.launch {
            val mode = settings.currentMode()
            supportFragmentManager.commit {
                replace(R.id.fragment_container, fragmentFor(mode))
            }
        }
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        finish()
    }

    // Strip

    private fun updateBattery() {
        val manager = getSystemService(BatteryManager::class.java)
        binding.battery.text = "${manager.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)}%"
    }

    // Mode

    private fun fragmentFor(mode: Mode): Fragment = when (mode) {
        Mode.WHITEBOARD -> WhiteboardFragment().apply {
            arguments = Bundle().apply { putBoolean(WhiteboardFragment.ARG_READ_ONLY, true) }
        }
        Mode.BACKGROUND -> BackgroundFragment().apply {
            arguments = Bundle().apply { putBoolean(BackgroundFragment.ARG_READ_ONLY, true) }
        }
        Mode.CHECKLIST -> ChecklistFragment()
    }
}
