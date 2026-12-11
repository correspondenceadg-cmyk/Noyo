package ws.tilda.sentryprotocol.noyollotl

import android.content.Intent
import android.os.Bundle
import android.widget.PopupMenu
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import androidx.fragment.app.commit
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import ws.tilda.sentryprotocol.noyollotl.data.Mode
import ws.tilda.sentryprotocol.noyollotl.data.SettingsRepository
import ws.tilda.sentryprotocol.noyollotl.databinding.ActivityMainMenuBinding
import ws.tilda.sentryprotocol.noyollotl.lockscreen.ConsentActivity
import ws.tilda.sentryprotocol.noyollotl.lockscreen.LockScreenService
import ws.tilda.sentryprotocol.noyollotl.ui.BackgroundFragment
import ws.tilda.sentryprotocol.noyollotl.ui.ChecklistFragment
import ws.tilda.sentryprotocol.noyollotl.ui.WhiteboardFragment

class MainMenuActivity : AppCompatActivity() {

    // Singletons

    private val settings: SettingsRepository by lazy { (application as YollotlApp).settingsRepository }

    private lateinit var binding: ActivityMainMenuBinding

    private var shownMode: Mode? = null

    // Lifecycle

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainMenuBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.overflow.text = "⋮"

        binding.tabs.setOnItemSelectedListener { item ->
            val mode = modeOf(item.itemId) ?: return@setOnItemSelectedListener false
            show(mode)
            true
        }

        binding.overflow.setOnClickListener { anchor ->
            val popup = PopupMenu(this, anchor)
            popup.menu.add(R.string.setup_lock_surface).setOnMenuItemClickListener {
                startActivity(Intent(this, ConsentActivity::class.java))
                true
            }
            popup.menu.add(R.string.disable_lock_surface).setOnMenuItemClickListener {
                confirmDisable()
                true
            }
            popup.menu.add("OEM notes").setOnMenuItemClickListener {
                startActivity(Intent(this, OemNoteActivity::class.java))
                true
            }
            popup.show()
        }

        lifecycleScope.launch {
            combine(settings.activeMode, settings.overlayEnabled) { mode, enabled -> mode to enabled }
                .collect { (mode, enabled) -> updateStatus(mode, enabled) }
        }

        if (savedInstanceState == null) {
            lifecycleScope.launch {
                val mode = settings.currentMode()
                binding.tabs.selectedItemId = idOf(mode)
                show(mode)
            }
        }
    }

    // Status

    private fun updateStatus(mode: Mode, enabled: Boolean) {
        val state = getString(if (enabled) R.string.status_lock_on else R.string.status_lock_off)
        binding.status.text = getString(R.string.status_format, mode.name.lowercase(), state)
    }

    // Disable

    private fun confirmDisable() {
        AlertDialog.Builder(this)
            .setTitle(R.string.disable_confirm_title)
            .setMessage(R.string.disable_confirm_message)
            .setPositiveButton(R.string.ok) { _, _ ->
                stopService(Intent(this, LockScreenService::class.java))
                lifecycleScope.launch { settings.setOverlayEnabled(false) }
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    // Tabs

    private fun show(mode: Mode) {
        if (shownMode == mode) return
        shownMode = mode
        supportFragmentManager.commit {
            replace(R.id.fragment_container, fragmentFor(mode))
        }
        lifecycleScope.launch { settings.setActiveMode(mode) }
    }

    private fun fragmentFor(mode: Mode): Fragment = when (mode) {
        Mode.WHITEBOARD -> WhiteboardFragment()
        Mode.BACKGROUND -> BackgroundFragment()
        Mode.CHECKLIST -> ChecklistFragment()
    }

    private fun modeOf(itemId: Int): Mode? = when (itemId) {
        R.id.tab_whiteboard -> Mode.WHITEBOARD
        R.id.tab_background -> Mode.BACKGROUND
        R.id.tab_checklist -> Mode.CHECKLIST
        else -> null
    }

    private fun idOf(mode: Mode): Int = when (mode) {
        Mode.WHITEBOARD -> R.id.tab_whiteboard
        Mode.BACKGROUND -> R.id.tab_background
        Mode.CHECKLIST -> R.id.tab_checklist
    }
}
