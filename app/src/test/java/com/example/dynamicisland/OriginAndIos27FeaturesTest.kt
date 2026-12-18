package com.example.dynamicisland

import android.app.Notification
import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.compose.ui.graphics.Color
import com.example.dynamicisland.domain.model.AccentPreset
import com.example.dynamicisland.domain.model.GlassClarity
import com.example.dynamicisland.domain.model.GlassTone
import com.example.dynamicisland.domain.model.IslandActivity
import com.example.dynamicisland.domain.model.IslandDisplayState
import com.example.dynamicisland.domain.model.IslandPreferences
import com.example.dynamicisland.domain.model.IslandStylePreset
import com.example.dynamicisland.domain.model.JourneyKind
import com.example.dynamicisland.engine.LiquidGlassEngine
import com.example.dynamicisland.engine.SmartActionType
import com.example.dynamicisland.engine.SmartIntentKind
import com.example.dynamicisland.engine.SmartIntentRecognizer
import com.example.dynamicisland.integrations.NotificationParser
import com.example.dynamicisland.utils.ColorExtractor
import com.example.ui.theme.OriginViolet
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class OriginAndIos27FeaturesTest {

    @Test
    fun `smart intent recognizer classifies urls, otps, contacts, flights, addresses, and plain text`() {
        val url = SmartIntentRecognizer.recognizeText("Check out www.example.org/docs")
        assertEquals(SmartIntentKind.URL, url?.kind)
        assertEquals("https://www.example.org/docs", url?.primaryValue)
        assertEquals(SmartActionType.OPEN_URL, url?.actions?.first()?.type)

        val standaloneOtp = SmartIntentRecognizer.recognizeText("739201")
        assertEquals(SmartIntentKind.OTP, standaloneOtp?.kind)
        assertEquals("739201", standaloneOtp?.primaryValue)

        val contextualOtp = SmartIntentRecognizer.recognizeText("Your login code is 482910 for Acme")
        assertEquals(SmartIntentKind.OTP, contextualOtp?.kind)
        assertEquals("482910", contextualOtp?.primaryValue)

        val reverseOtp = SmartIntentRecognizer.recognizeText("5519 is your verification code")
        assertEquals(SmartIntentKind.OTP, reverseOtp?.kind)
        assertEquals("5519", reverseOtp?.primaryValue)

        assertEquals(
            "904122",
            SmartIntentRecognizer.extractOtpFromNotification("Bank Alert", "One-time passcode: 904122")
        )
        assertNull(SmartIntentRecognizer.extractOtpFromNotification("Chat", "See you at 1234 later"))

        val email = SmartIntentRecognizer.recognizeText("Reach us at hello@example.com")
        assertEquals(SmartIntentKind.EMAIL, email?.kind)
        assertEquals("hello@example.com", email?.primaryValue)

        val phone = SmartIntentRecognizer.recognizeText("Call +1 (650) 555-0194 now")
        assertEquals(SmartIntentKind.PHONE, phone?.kind)
        assertTrue(phone?.primaryValue?.contains("555-0194") == true)

        val flight = SmartIntentRecognizer.recognizeText("Flight EK 204 boarding at Gate B14")
        assertEquals(SmartIntentKind.FLIGHT, flight?.kind)
        assertEquals("EK204", flight?.primaryValue)

        val address = SmartIntentRecognizer.recognizeText("1600 Amphitheatre Parkway, Mountain View")
        assertEquals(SmartIntentKind.ADDRESS, address?.kind)

        val plain = SmartIntentRecognizer.recognizeText("Buy oat milk and coffee beans")
        assertEquals(SmartIntentKind.TEXT, plain?.kind)
        assertNull(SmartIntentRecognizer.recognizeText("   "))
    }

    @Test
    fun `liquid glass engine scales alpha by clarity, resolves tone, and respects artwork tint`() {
        val base = IslandPreferences(
            stylePreset = IslandStylePreset.LIQUID_GLASS,
            glassOpacity = 0.70f
        )
        val clearAlpha = LiquidGlassEngine.resolveSurfaceAlpha(
            IslandDisplayState.EXPANDED,
            base.copy(glassClarity = GlassClarity.CLEAR)
        )
        val balancedAlpha = LiquidGlassEngine.resolveSurfaceAlpha(
            IslandDisplayState.EXPANDED,
            base.copy(glassClarity = GlassClarity.BALANCED)
        )
        val tintedAlpha = LiquidGlassEngine.resolveSurfaceAlpha(
            IslandDisplayState.EXPANDED,
            base.copy(glassClarity = GlassClarity.TINTED)
        )
        assertTrue("Expected clear < balanced < tinted", clearAlpha < balancedAlpha && balancedAlpha < tintedAlpha)

        assertTrue(
            LiquidGlassEngine.shouldUseLightGlass(
                IslandDisplayState.EXPANDED,
                base.copy(glassTone = GlassTone.AUTO),
                systemDarkTheme = false
            )
        )
        assertFalse(
            LiquidGlassEngine.shouldUseLightGlass(
                IslandDisplayState.EXPANDED,
                base.copy(glassTone = GlassTone.AUTO),
                systemDarkTheme = true
            )
        )
        assertTrue(
            LiquidGlassEngine.shouldUseLightGlass(
                IslandDisplayState.EXPANDED,
                base.copy(glassTone = GlassTone.LIGHT),
                systemDarkTheme = true
            )
        )
        assertFalse(
            LiquidGlassEngine.shouldUseLightGlass(
                IslandDisplayState.EXPANDED,
                base.copy(glassTone = GlassTone.DARK),
                systemDarkTheme = false
            )
        )

        val customArgb = 0xFFFF5533.toInt()
        val media = IslandActivity.MediaPlayback(
            id = "m1",
            title = "Track",
            artist = "Artist",
            appName = "Player",
            packageName = "com.example.player",
            isPlaying = true,
            durationMs = 120_000L,
            positionMs = 10_000L,
            accentColorArgb = customArgb
        )
        assertEquals(
            Color(customArgb),
            LiquidGlassEngine.resolveAccentColor(
                media,
                IslandPreferences(accentPreset = AccentPreset.ADAPTIVE, enableArtworkTint = true)
            )
        )
        assertEquals(
            OriginViolet,
            LiquidGlassEngine.resolveAccentColor(
                media,
                IslandPreferences(accentPreset = AccentPreset.ADAPTIVE, enableArtworkTint = false)
            )
        )
    }

    @Test
    fun `notification parser detects delivery, ride, flight, download progress, and otp`() {
        val delivery = Notification().apply {
            extras = Bundle().apply {
                putCharSequence(Notification.EXTRA_TITLE, "Order arriving")
                putCharSequence(Notification.EXTRA_TEXT, "Courier is 3 min away")
            }
        }
        val parsedDelivery = NotificationParser.parse(delivery, "Eats")
        assertEquals(JourneyKind.DELIVERY, parsedDelivery?.liveProgress?.journeyKind)
        assertEquals("3 min", parsedDelivery?.liveProgress?.etaLabel)

        val ride = Notification().apply {
            extras = Bundle().apply {
                putCharSequence(Notification.EXTRA_TITLE, "Driver is arriving")
                putCharSequence(Notification.EXTRA_TEXT, "Silver sedan in 2 mins")
            }
        }
        assertEquals(JourneyKind.RIDE, NotificationParser.parse(ride, "Ride")?.liveProgress?.journeyKind)

        val flight = Notification().apply {
            extras = Bundle().apply {
                putCharSequence(Notification.EXTRA_TITLE, "Live Flight Update")
                putCharSequence(Notification.EXTRA_TEXT, "Gate B14 boarding begins in 12 minutes")
            }
        }
        assertEquals(JourneyKind.FLIGHT, NotificationParser.parse(flight, "Airline")?.liveProgress?.journeyKind)

        val download = Notification().apply {
            category = Notification.CATEGORY_PROGRESS
            flags = Notification.FLAG_ONGOING_EVENT
            extras = Bundle().apply {
                putCharSequence(Notification.EXTRA_TITLE, "Downloading update")
                putInt(Notification.EXTRA_PROGRESS_MAX, 100)
                putInt(Notification.EXTRA_PROGRESS, 65)
            }
        }
        val parsedDownload = NotificationParser.parse(download, "Files")
        assertEquals(JourneyKind.DOWNLOAD, parsedDownload?.liveProgress?.journeyKind)
        assertEquals(0.65f, parsedDownload?.liveProgress?.progress ?: 0f, 0.01f)
        assertEquals("65%", parsedDownload?.liveProgress?.etaLabel)

        val otpNotif = Notification().apply {
            extras = Bundle().apply {
                putCharSequence(Notification.EXTRA_TITLE, "Verify login")
                putCharSequence(Notification.EXTRA_TEXT, "Security code: 814290")
            }
        }
        val parsedOtp = NotificationParser.parse(otpNotif, "Auth")
        assertEquals("814290", parsedOtp?.otpCode)
        assertNull(parsedOtp?.liveProgress)
    }

    @Test
    fun `color extractor returns vibrant hue for colored bitmap and null for monochrome`() {
        val redBitmap = Bitmap.createBitmap(16, 16, Bitmap.Config.ARGB_8888).apply {
            eraseColor(AndroidColor.rgb(220, 40, 40))
        }
        val extracted = ColorExtractor.extractVibrantAccentArgb(redBitmap)
        assertNotNull(extracted)
        assertTrue(AndroidColor.red(extracted!!) > AndroidColor.blue(extracted))

        val blueBitmap = Bitmap.createBitmap(16, 16, Bitmap.Config.ARGB_8888).apply {
            eraseColor(AndroidColor.rgb(30, 80, 230))
        }
        val extractedBlue = ColorExtractor.extractVibrantAccentArgb(blueBitmap)
        assertNotNull(extractedBlue)
        assertTrue(AndroidColor.blue(extractedBlue!!) > AndroidColor.red(extractedBlue))

        val blackBitmap = Bitmap.createBitmap(16, 16, Bitmap.Config.ARGB_8888).apply {
            eraseColor(AndroidColor.BLACK)
        }
        assertNull(ColorExtractor.extractVibrantAccentArgb(blackBitmap))

        val grayBitmap = Bitmap.createBitmap(16, 16, Bitmap.Config.ARGB_8888).apply {
            eraseColor(AndroidColor.rgb(120, 120, 120))
        }
        assertNull(ColorExtractor.extractVibrantAccentArgb(grayBitmap))
    }
}
