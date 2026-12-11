package ws.tilda.sentryprotocol.noyollotl

import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import androidx.appcompat.app.AppCompatActivity
import ws.tilda.sentryprotocol.noyollotl.databinding.ActivityOemNoteBinding

class OemNoteActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val binding = ActivityOemNoteBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.battery.setOnClickListener {
            startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
        }
    }
}
