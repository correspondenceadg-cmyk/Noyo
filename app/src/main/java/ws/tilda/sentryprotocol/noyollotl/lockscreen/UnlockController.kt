package ws.tilda.sentryprotocol.noyollotl.lockscreen

import android.app.Activity
import android.app.KeyguardManager
import android.hardware.biometrics.BiometricManager
import android.hardware.biometrics.BiometricPrompt
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat

object UnlockController {

    // Unlock

    fun unlock(activity: AppCompatActivity, requireBiometric: Boolean, title: String) {
        if (!requireBiometric) {
            dismiss(activity)
            return
        }
        val prompt = BiometricPrompt(
            activity,
            ContextCompat.getMainExecutor(activity),
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    dismiss(activity)
                }
            },
        )
        val info = BiometricPrompt.PromptInfo.Builder()
            .setTitle(title)
            .setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_WEAK or BiometricManager.Authenticators.DEVICE_CREDENTIAL)
            .build()
        prompt.authenticate(info)
    }

    // Dismiss

    private fun dismiss(activity: Activity) {
        val manager = activity.getSystemService(KeyguardManager::class.java)
        manager.requestDismissKeyguard(activity, object : KeyguardManager.KeyguardDismissCallback() {
            override fun onDismissed() {
                activity.finish()
            }
        })
    }
}
