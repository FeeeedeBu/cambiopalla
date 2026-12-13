package io.github.feeeedebu.cambiopalla.data

import android.content.Context
import android.media.AudioAttributes
import android.os.Build
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

/** Fa vibrare il telefono, se c'è il motorino e se la vibrazione è accesa nelle impostazioni. */
class Vibratore(context: Context, private val impostazioni: Impostazioni) {

    private val motorino: Vibrator =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            context.getSystemService(VibratorManager::class.java).defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Vibrator::class.java)
        }

    /** Falso su quasi tutti i tablet. */
    val presente: Boolean = motorino.hasVibrator()

    fun vibra(v: Vibrazione) {
        if (!presente || !impostazioni.vibrazione.value) return
        val effetto = VibrationEffect.createWaveform(v.tempi.toLongArray(), -1)
        // L'uso va indicato: senza, Android tratta i ritmi corti come tocchi della tastiera e quelli lunghi no, e chi
        // ha spento la vibrazione dei tasti ne sentirebbe solo alcuni.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            motorino.vibrate(effetto, VibrationAttributes.createForUsage(VibrationAttributes.USAGE_MEDIA))
        } else {
            @Suppress("DEPRECATION")
            motorino.vibrate(effetto, AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).build())
        }
    }
}
