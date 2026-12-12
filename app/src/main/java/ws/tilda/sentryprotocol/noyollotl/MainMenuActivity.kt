package ws.tilda.sentryprotocol.noyollotl

import android.content.Intent
import android.os.Bundle
import android.widget.PopupMenu
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import androidx.fragment.app.commit
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import ws.tilda.sentryprotocol.noyollotl.data.ExportImport
import ws.tilda.sentryprotocol.noyollotl.data.Mode
import ws.tilda.sentryprotocol.noyollotl.data.SettingsRepository
import ws.tilda.sentryprotocol.noyollotl.data.SettingsSnapshot
import ws.tilda.sentryprotocol.noyollotl.databinding.ActivityMainMenuBinding
import ws.tilda.sentryprotocol.noyollotl.lockscreen.ConsentActivity
import ws.tilda.sentryprotocol.noyollotl.ui.BackgroundFragment
import ws.tilda.sentryprotocol.noyollotl.ui.ChecklistFragment
import ws.tilda.sentryprotocol.noyollotl.ui.WhiteboardFragment
import java.io.File

class MainMenuActivity : AppCompatActivity() {

    // Singletons

    private val settings: SettingsRepository by lazy { (application as YollotlApp).settingsRepository }

    private lateinit var binding: ActivityMainMenuBinding

    private var shownMode: Mode? = null

    // Documents

    private val exportDoc = registerForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) {
            lifecycleScope.launch {
                val ok = ExportImport.export(this@MainMenuActivity, snapshot(), checklistsDir(), uri)
                Toast.makeText(this@MainMenuActivity, if (ok) R.string.exported else R.string.export_failed, Toast.LENGTH_SHORT).show()
            }
        }
    }

    private val importDoc = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            lifecycleScope.launch {
                val imported = ExportImport.import(this@MainMenuActivity, checklistsDir(), uri)
                if (imported == null) {
                    Toast.makeText(this@MainMenuActivity, R.string.import_failed, Toast.LENGTH_SHORT).show()
                } else {
                    applySnapshot(imported)
                    Toast.makeText(this@MainMenuActivity, R.string.imported, Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    // Lifecycle

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainMenuBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.overflow.text = getString(R.string.overflow_more)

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
                startActivity(Intent(this, DisableActivity::class.java))
                true
            }
            popup.menu.add(R.string.oem_notes).setOnMenuItemClickListener {
                startActivity(Intent(this, OemNoteActivity::class.java))
                true
            }
            popup.menu.add(R.string.menu_export).setOnMenuItemClickListener {
                exportDoc.launch("ixtli-export.json")
                true
            }
            popup.menu.add(R.string.menu_import).setOnMenuItemClickListener {
                importDoc.launch(arrayOf("application/json"))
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

    // Snapshot

    private suspend fun snapshot(): SettingsSnapshot = SettingsSnapshot(
        activeMode = settings.currentMode().name,
        overlayEnabled = settings.overlayEnabled(),
        requireBiometricOnExit = settings.requireBiometricOnExit(),
        backgroundUri = settings.backgroundUri(),
        backgroundDim = settings.backgroundDim(),
        backgroundBlur = settings.backgroundBlur(),
        lastChecklistId = settings.lastChecklistId(),
    )

    private suspend fun applySnapshot(value: SettingsSnapshot) {
        settings.setActiveMode(Mode.entries.firstOrNull { it.name == value.activeMode } ?: Mode.WHITEBOARD)
        settings.setOverlayEnabled(value.overlayEnabled)
        settings.setRequireBiometricOnExit(value.requireBiometricOnExit)
        settings.setBackgroundUri(value.backgroundUri)
        settings.setBackgroundDim(value.backgroundDim)
        settings.setBackgroundBlur(value.backgroundBlur)
        settings.setLastChecklistId(value.lastChecklistId)
    }

    private fun checklistsDir(): File = File(filesDir, "checklists").apply { mkdirs() }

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
