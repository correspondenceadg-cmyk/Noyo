package ws.tilda.sentryprotocol.noyollotl.ui

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.SeekBar
import androidx.activity.result.contract.ActivityResultContracts
import androidx.fragment.app.Fragment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.launch
import ws.tilda.sentryprotocol.noyollotl.R
import ws.tilda.sentryprotocol.noyollotl.YollotlApp
import ws.tilda.sentryprotocol.noyollotl.data.BackgroundRepository
import ws.tilda.sentryprotocol.noyollotl.data.PresetPattern
import ws.tilda.sentryprotocol.noyollotl.data.SettingsRepository
import ws.tilda.sentryprotocol.noyollotl.data.presetColors
import ws.tilda.sentryprotocol.noyollotl.databinding.FragmentBackgroundBinding

class BackgroundFragment : Fragment() {

    // Args

    companion object {
        const val ARG_READ_ONLY = "read_only"
    }

    // Singletons

    private val settings: SettingsRepository by lazy { (requireActivity().application as YollotlApp).settingsRepository }

    private val repository: BackgroundRepository by lazy { BackgroundRepository(requireContext().applicationContext, settings) }

    private var binding: FragmentBackgroundBinding? = null

    // Pickers

    private val pickPhoto = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@registerForActivityResult
        runCatching {
            requireContext().contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        enqueue { repository.setUri(uri.toString()) }
    }

    // Lifecycle

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        val b = FragmentBackgroundBinding.inflate(inflater, container, false)
        binding = b

        val readOnly = arguments?.getBoolean(ARG_READ_ONLY) ?: false

        b.patternChecker.text = getString(R.string.bg_checker)
        b.patternStripes.text = getString(R.string.bg_stripes)
        b.patternDots.text = getString(R.string.bg_dots)
        b.pick.text = getString(R.string.bg_choose_photo)
        b.dimLabel.text = getString(R.string.bg_dim)
        b.blurLabel.text = getString(R.string.bg_blur)

        b.preset1.setOnClickListener { enqueue { repository.applyColor(presetColors[0]) } }
        b.preset2.setOnClickListener { enqueue { repository.applyColor(presetColors[1]) } }
        b.preset3.setOnClickListener { enqueue { repository.applyColor(presetColors[2]) } }
        b.preset4.setOnClickListener { enqueue { repository.applyColor(presetColors[3]) } }
        b.preset5.setOnClickListener { enqueue { repository.applyColor(presetColors[4]) } }
        b.patternChecker.setOnClickListener { enqueue { repository.applyPattern(PresetPattern.CHECKER) } }
        b.patternStripes.setOnClickListener { enqueue { repository.applyPattern(PresetPattern.STRIPES) } }
        b.patternDots.setOnClickListener { enqueue { repository.applyPattern(PresetPattern.DOTS) } }
        b.pick.setOnClickListener { pickPhoto.launch(arrayOf("image/*")) }

        b.dim.setOnSeekBarChangeListener(slider { value -> enqueue { repository.setDim(value / 100f) } })
        b.blur.setOnSeekBarChangeListener(slider { value -> enqueue { repository.setBlur(value / 100f) } })

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                repository.current.collect { b.preview.setImageBitmap(it) }
            }
        }

        lifecycleScope.launch {
            b.dim.progress = (settings.backgroundDim() * 100).toInt()
            b.blur.progress = (settings.backgroundBlur() * 100).toInt()
            repository.refresh()
        }

        if (readOnly) {
            b.controls.visibility = View.GONE
        }

        return b.root
    }

    override fun onDestroyView() {
        super.onDestroyView()
        binding = null
    }

    // Tools

    private fun enqueue(block: suspend () -> Unit) {
        viewLifecycleOwner.lifecycleScope.launch { block() }
    }

    private fun slider(onStop: (Int) -> Unit) = object : SeekBar.OnSeekBarChangeListener {
        override fun onProgressChanged(sb: SeekBar, progress: Int, fromUser: Boolean) = Unit

        override fun onStartTrackingTouch(sb: SeekBar) = Unit

        override fun onStopTrackingTouch(sb: SeekBar) = onStop(sb.progress)
    }
}
