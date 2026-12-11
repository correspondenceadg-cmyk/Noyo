package ws.tilda.sentryprotocol.noyollotl.ui

import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.SeekBar
import androidx.fragment.app.Fragment
import ws.tilda.sentryprotocol.noyollotl.databinding.FragmentWhiteboardBinding

class WhiteboardFragment : Fragment() {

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

        b.eraser.text = "Eraser"
        b.undo.text = "Undo"
        b.redo.text = "Redo"
        b.clear.text = "Clear"
        b.widthLabel.text = "Width"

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
        b.eraser.text = "Eraser"
    }

    private fun toggleEraser(b: FragmentWhiteboardBinding) {
        eraserOn = !eraserOn
        b.whiteboard.setEraser(eraserOn)
        b.eraser.text = if (eraserOn) "Eraser on" else "Eraser"
    }
}
