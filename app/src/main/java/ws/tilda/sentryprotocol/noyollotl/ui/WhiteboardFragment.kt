package ws.tilda.sentryprotocol.noyollotl.ui

import android.os.Bundle
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.fragment.app.Fragment
import ws.tilda.sentryprotocol.noyollotl.R

class WhiteboardFragment : Fragment() {

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View = TextView(requireContext()).apply {
        gravity = Gravity.CENTER
        text = getString(R.string.placeholder_whiteboard)
    }
}
