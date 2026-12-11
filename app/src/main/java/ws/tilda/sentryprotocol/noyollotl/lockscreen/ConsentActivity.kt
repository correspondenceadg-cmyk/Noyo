package ws.tilda.sentryprotocol.noyollotl.lockscreen

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.View
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import ws.tilda.sentryprotocol.noyollotl.R
import ws.tilda.sentryprotocol.noyollotl.YollotlApp
import ws.tilda.sentryprotocol.noyollotl.data.SettingsRepository
import ws.tilda.sentryprotocol.noyollotl.databinding.ActivityConsentBinding

class ConsentActivity : AppCompatActivity() {

    // Singletons

    private val settings: SettingsRepository by lazy { (application as YollotlApp).settingsRepository }

    private lateinit var binding: ActivityConsentBinding

    private var notificationGranted = false

    // Permissions

    private val requestNotifications = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        notificationGranted = granted
        updateAccept()
    }

    // Lifecycle

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityConsentBinding.inflate(layoutInflater)
        setContentView(binding.root)

        notificationGranted = if (Build.VERSION.SDK_INT >= 33) {
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }

        binding.allowNotifications.visibility = if (Build.VERSION.SDK_INT >= 33) View.VISIBLE else View.GONE
        binding.allowNotifications.setOnClickListener { requestNotifications.launch(Manifest.permission.POST_NOTIFICATIONS) }

        binding.allowOverlay.setOnClickListener {
            startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
        }

        binding.accept.setOnClickListener { accept() }
        binding.decline.setOnClickListener { finish() }

        updateAccept()
    }

    // Actions

    private fun updateAccept() {
        binding.accept.isEnabled = notificationGranted
    }

    private fun accept() {
        lifecycleScope.launch {
            settings.setOverlayEnabled(true)
            startForegroundService(Intent(this@ConsentActivity, LockScreenService::class.java))
            finish()
        }
    }
}
