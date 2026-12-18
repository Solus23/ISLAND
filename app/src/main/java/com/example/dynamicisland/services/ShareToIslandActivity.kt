package com.example.dynamicisland.services

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import com.example.dynamicisland.core.DynamicIslandApplication

/**
 * Lightweight translucent receiver for Android's Share Sheet (ACTION_SEND).
 * Lets users send links, text, phone numbers, addresses, or images directly into
 * Origin Island from any app on the device.
 */
class ShareToIslandActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        handleIncomingShare(intent)
        finish()
    }

    private fun handleIncomingShare(incoming: Intent?) {
        if (incoming?.action != Intent.ACTION_SEND) return
        val container = (applicationContext as? DynamicIslandApplication)?.container ?: return
        val mime = incoming.type.orEmpty()

        when {
            mime.startsWith("text/") -> {
                val sharedText = incoming.getStringExtra(Intent.EXTRA_TEXT)?.trim().orEmpty()
                if (sharedText.isNotBlank()) {
                    container.clipboardAndDropIntegration.handleDroppedText(
                        rawText = sharedText,
                        sourceLabel = "Shared to Island",
                        expandImmediately = true
                    )
                }
            }
            mime.startsWith("image/") -> {
                val uri: Uri? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    incoming.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
                } else {
                    @Suppress("DEPRECATION")
                    incoming.getParcelableExtra(Intent.EXTRA_STREAM)
                }
                if (uri != null) {
                    container.clipboardAndDropIntegration.handleDroppedImage(
                        uri = uri,
                        sourceLabel = "Shared to Island",
                        expandImmediately = true
                    )
                }
            }
        }
    }
}
