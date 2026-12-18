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

    val supportsRenderEffectBlur: Boolean
        get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

    fun getOemGuidance(): String {
        val mfg = manufacturer.lowercase()
        return when {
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
