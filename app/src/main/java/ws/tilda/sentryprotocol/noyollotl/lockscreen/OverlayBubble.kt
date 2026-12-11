package ws.tilda.sentryprotocol.noyollotl.lockscreen

import android.content.Context
import android.content.Intent
import android.graphics.PixelFormat
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.Button

object OverlayBubble {

    // State

    private var view: View? = null
    private var windowManager: WindowManager? = null

    // Show

    fun show(context: Context) {
        if (view != null) return
        val wm = context.getSystemService(WindowManager::class.java)
        val bubble = Button(context).apply {
            text = "Ixtli"
            setOnClickListener {
                hide()
                context.startActivity(
                    Intent(context, LockScreenActivity::class.java).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) },
                )
            }
        }
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.END
            x = 16
            y = 96
        }
        wm.addView(bubble, params)
        view = bubble
        windowManager = wm
    }

    // Hide

    fun hide() {
        view?.let { windowManager?.removeView(it) }
        view = null
        windowManager = null
    }
}
