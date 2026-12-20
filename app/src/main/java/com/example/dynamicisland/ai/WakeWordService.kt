package com.example.dynamicisland.ai

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.dynamicisland.core.DynamicIslandApplication
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Optional foreground microphone service listening for the user's customizable wake word
 * (default: "Hey Island"). Shows a persistent notification with Stop action and cleanly yields
 * the microphone whenever Push-to-Talk or Gemini Live opens.
 */
class WakeWordService : Service() {

    private val mainHandler = Handler(Looper.getMainLooper())
    private var speechRecognizer: SpeechRecognizer? = null
    private var restartRunnable: Runnable? = null

    override fun onCreate() {
        super.onCreate()
        activeInstance = this
        ensureChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopSelf()
            return START_NOT_STICKY
        }
        val app = application as? DynamicIslandApplication
        val wakePhrase = app?.container?.currentPreferences?.wakePhrase ?: "Hey Island"
        val notification = buildNotification(wakePhrase)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE
                } else {
                    0
                }
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
        _isRunning.value = true
        scheduleListen(delayMs = 250L)
        return START_STICKY
    }

    override fun onDestroy() {
        _isRunning.value = false
        if (activeInstance === this) activeInstance = null
        cancelScheduled()
        destroyRecognizer()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun pauseInternal() {
        isPausedForExternalMic = true
        cancelScheduled()
        mainHandler.post { destroyRecognizer() }
    }

    private fun resumeInternal() {
        isPausedForExternalMic = false
        scheduleListen(delayMs = 450L)
    }

    private fun scheduleListen(delayMs: Long) {
        cancelScheduled()
        if (isPausedForExternalMic) return
        val r = Runnable { startListeningOnce() }
        restartRunnable = r
        mainHandler.postDelayed(r, delayMs)
    }

    private fun cancelScheduled() {
        restartRunnable?.let { mainHandler.removeCallbacks(it) }
        restartRunnable = null
    }

    private fun startListeningOnce() {
        if (isPausedForExternalMic || !_isRunning.value) return
        destroyRecognizer()
        if (!SpeechRecognizer.isRecognitionAvailable(this)) return

        val app = application as? DynamicIslandApplication ?: return
        val wakePhrase = app.container.currentPreferences.wakePhrase
            .trim()
            .lowercase()
            .ifBlank { "hey island" }

        val recognizer = runCatching { SpeechRecognizer.createSpeechRecognizer(this) }.getOrNull() ?: return
        speechRecognizer = recognizer
        recognizer.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) = Unit
            override fun onBeginningOfSpeech() = Unit
            override fun onRmsChanged(rmsdB: Float) = Unit
            override fun onBufferReceived(buffer: ByteArray?) = Unit
            override fun onEndOfSpeech() = Unit
            override fun onEvent(eventType: Int, params: Bundle?) = Unit

            override fun onError(error: Int) {
                if (!isPausedForExternalMic) {
                    scheduleListen(delayMs = 700L)
                }
            }

            override fun onPartialResults(partialResults: Bundle?) {
                val text = partialResults
                    ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()
                    ?.lowercase()
                    .orEmpty()
                checkWakePhrase(text, wakePhrase, app)
            }

            override fun onResults(results: Bundle?) {
                val text = results
                    ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()
                    ?.lowercase()
                    .orEmpty()
                if (!checkWakePhrase(text, wakePhrase, app) && !isPausedForExternalMic) {
                    scheduleListen(delayMs = 450L)
                }
            }
        })

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
        }
        runCatching { recognizer.startListening(intent) }.onFailure {
            scheduleListen(delayMs = 1500L)
        }
    }

    private fun checkWakePhrase(
        heardLower: String,
        wakePhraseLower: String,
        app: DynamicIslandApplication
    ): Boolean {
        val idx = heardLower.indexOf(wakePhraseLower)
        if (idx < 0) return false
        val trailingCommand = heardLower.substring(idx + wakePhraseLower.length).trim()
        pauseInternal()
        if (trailingCommand.length >= 3) {
            app.container.geminiAgentEngine.submitPrompt(trailingCommand)
        } else {
            app.container.geminiAgentEngine.startVoicePrompt()
        }
        return true
    }

    private fun destroyRecognizer() {
        runCatching {
            speechRecognizer?.stopListening()
            speechRecognizer?.destroy()
        }
        speechRecognizer = null
    }

    private fun ensureChannel() {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Wake Word Listener",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Keeps the optional wake word listener active for Island AI."
            setShowBadge(false)
        }
        nm.createNotificationChannel(channel)
    }

    private fun buildNotification(wakePhrase: String): Notification {
        val openIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val stopIntent = PendingIntent.getService(
            this,
            1,
            Intent(this, WakeWordService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_btn_speak_now)
            .setContentTitle("Island AI listening")
            .setContentText("Say \"$wakePhrase\" to run a command")
            .setOngoing(true)
            .setContentIntent(openIntent)
            .addAction(android.R.drawable.ic_menu_close_clear_cancel, "Stop", stopIntent)
            .build()
    }

    companion object {
        private const val CHANNEL_ID = "island_ai_wake_word"
        private const val NOTIFICATION_ID = 4109
        const val ACTION_STOP = "com.example.dynamicisland.action.STOP_WAKE_WORD"

        private val _isRunning = MutableStateFlow(false)
        val isRunning: StateFlow<Boolean> = _isRunning.asStateFlow()

        @Volatile
        private var activeInstance: WakeWordService? = null

        @Volatile
        private var isPausedForExternalMic: Boolean = false

        fun start(context: Context) {
            val intent = Intent(context, WakeWordService::class.java)
            runCatching { context.startForegroundService(intent) }
        }

        fun stop(context: Context) {
            runCatching { context.stopService(Intent(context, WakeWordService::class.java)) }
        }

        fun pauseForExternalMic() {
            activeInstance?.pauseInternal()
        }

        fun resumeAfterExternalMic() {
            activeInstance?.resumeInternal()
        }
    }
}
