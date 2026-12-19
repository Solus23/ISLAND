package com.example.dynamicisland.utils

import android.os.Build

object DeviceCompatibilityInfo {
    val manufacturer: String
        get() = Build.MANUFACTURER.orEmpty()

    val model: String
        get() = Build.MODEL.orEmpty()

    val androidVersion: String
        get() = Build.VERSION.RELEASE.orEmpty()

    val apiLevel: Int
        get() = Build.VERSION.SDK_INT

    val isGalaxyA14: Boolean
        get() {
            val m = model.uppercase()
            return m.contains("A146") || m.contains("A145") || m.contains("A14")
        }

    val supportsRenderEffectBlur: Boolean
        get() = false // Blur intentionally disabled under strict opaque AMOLED mandate

    val supportsScreenRecordingCallback: Boolean
        get() = Build.VERSION.SDK_INT >= 35

    fun getOemGuidance(): String {
        val mfg = manufacturer.lowercase()
        return when {
            mfg.contains("samsung") && isGalaxyA14 ->
                "Samsung Galaxy A14 5G (One UI • 90Hz): Use the Infinity-V cutout preset, set Battery to Unrestricted, and remove Dynamic Island from Sleeping Apps so notifications morph smoothly."
            mfg.contains("samsung") ->
                "Samsung One UI: Set Battery to Unrestricted in App Info and exclude Dynamic Island from Sleeping Apps to keep notifications instantaneous."
            mfg.contains("vivo") || mfg.contains("iqoo") ->
                "Vivo OriginOS / Funtouch OS: Enable High Background Power Consumption and Auto-start in iManager so the overlay service stays responsive."
            mfg.contains("xiaomi") || mfg.contains("redmi") || mfg.contains("poco") ->
                "Xiaomi HyperOS / MIUI: Enable Autostart and set Battery Saver to 'No restrictions' in App Info; lock the app in Recents if needed."
            mfg.contains("realme") || mfg.contains("oppo") || mfg.contains("oneplus") ->
                "Realme UI / ColorOS: Allow Background Activity and disable Battery Optimization in App Info for reliable media and notification bridging."
            else ->
                "Stock Android: If the Notification Bridge disconnects after long standby, set Battery Usage to Unrestricted in App Info."
        }
    }
}
