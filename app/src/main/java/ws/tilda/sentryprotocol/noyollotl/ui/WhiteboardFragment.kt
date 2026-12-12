package ws.tilda.sentryprotocol.noyollotl.ui

import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.SeekBar
import androidx.fragment.app.Fragment
import ws.tilda.sentryprotocol.noyollotl.R
import ws.tilda.sentryprotocol.noyollotl.databinding.FragmentWhiteboardBinding

class WhiteboardFragment : Fragment() {

    // Args

    companion object {
        const val ARG_READ_ONLY = "read_only"
    }

    // State

    private var binding: FragmentWhiteboardBinding? = null

    private var eraserOn = false

    // Lifecycle

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        val b = FragmentWhiteboardBinding.inflate(inflater, container, false)
        binding = b

        val readOnly = arguments?.getBoolean(ARG_READ_ONLY) ?: false

        b.eraser.text = getString(R.string.wb_eraser)
        b.undo.text = getString(R.string.wb_undo)
        b.redo.text = getString(R.string.wb_redo)
        b.clear.text = getString(R.string.wb_clear)
        b.widthLabel.text = getString(R.string.wb_width)

        b.colorBlack.setOnClickListener { pickColor(b, Color.BLACK) }
        b.colorRed.setOnClickListener { pickColor(b, 0xFFE53935.toInt()) }
        b.colorBlue.setOnClickListener { pickColor(b, 0xFF1E88E5.toInt()) }
        b.colorGreen.setOnClickListener { pickColor(b, 0xFF43A047.toInt()) }

        b.eraser.setOnClickListener { toggleEraser(b) }
        b.undo.setOnClickListener { b.whiteboard.undo() }
        b.redo.setOnClickListener { b.whiteboard.redo() }
        b.clear.setOnClickListener { b.whiteboard.clear() }

        b.width.progress = 8
        b.width.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(sb: SeekBar, progress: Int, fromUser: Boolean) {
                b.whiteboard.setStrokeWidth(progress.toFloat())
            }

            override fun onStartTrackingTouch(sb: SeekBar) = Unit

            override fun onStopTrackingTouch(sb: SeekBar) = Unit
        })

        if (readOnly) {
            b.toolbar.visibility = View.GONE
            b.whiteboard.drawingEnabled = false
        }

        return b.root
    }

    override fun onDestroyView() {
        super.onDestroyView()
        binding = null
    }

    // Tools

    private fun pickColor(b: FragmentWhiteboardBinding, value: Int) {
        eraserOn = false
        b.whiteboard.setEraser(false)
        b.whiteboard.setColor(value)
        b.eraser.text = getString(R.string.wb_eraser)
    }

    private fun toggleEraser(b: FragmentWhiteboardBinding) {
        eraserOn = !eraserOn
        b.whiteboard.setEraser(eraserOn)
        b.eraser.text = getString(if (eraserOn) R.string.wb_eraser_on else R.string.wb_eraser)
    }
}
