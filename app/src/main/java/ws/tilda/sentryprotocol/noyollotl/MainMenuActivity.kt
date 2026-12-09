package ws.tilda.sentryprotocol.noyollotl

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import androidx.fragment.app.commit
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import ws.tilda.sentryprotocol.noyollotl.data.Mode
import ws.tilda.sentryprotocol.noyollotl.data.SettingsRepository
import ws.tilda.sentryprotocol.noyollotl.databinding.ActivityMainMenuBinding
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

        binding.tabs.setOnItemSelectedListener { item ->
            val mode = modeOf(item.itemId) ?: return@setOnItemSelectedListener false
            show(mode)
            true
        }

        if (savedInstanceState == null) {
            lifecycleScope.launch {
                val mode = settings.currentMode()
                binding.tabs.selectedItemId = idOf(mode)
                show(mode)
            }
        }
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
