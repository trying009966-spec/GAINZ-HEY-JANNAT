package com.example.assistant

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.os.IBinder
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.cancel
import java.util.Locale

class HeyJannatVoiceService : Service(), TextToSpeech.OnInitListener {
    companion object {
        const val ACTION_START = "com.example.action.HEY_JANNAT_START"
        const val ACTION_STOP = "com.example.action.HEY_JANNAT_STOP"
        const val ACTION_STATUS = "com.example.action.HEY_JANNAT_STATUS"
        const val EXTRA_STATUS = "status"
        const val CHANNEL_ID = "hey_jannat_voice"
        const val NOTIFICATION_ID = 9101
    }

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var recognizer: SpeechRecognizer? = null
    private var tts: TextToSpeech? = null
    private var listeningForCommand = false
    private var lastWasWakePhrase = false

    override fun onCreate() {
        super.onCreate()
        createChannel()
        tts = TextToSpeech(this, this)
        if (Build.VERSION.SDK_INT >= 29) startForeground(NOTIFICATION_ID, buildNotification("HEY JANNAT is ready"), android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE)
        else startForeground(NOTIFICATION_ID, buildNotification("HEY JANNAT is ready"))
        setupRecognizer()
        startListeningForWakePhrase()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopSelf()
            return START_NOT_STICKY
        }
        if (intent?.action == ACTION_START && recognizer == null) {
            setupRecognizer()
            startListeningForWakePhrase()
        }
        return START_STICKY
    }

    private fun setupRecognizer() {
        if (!SpeechRecognizer.isRecognitionAvailable(this) || ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) return
        recognizer = SpeechRecognizer.createSpeechRecognizer(this).also { sr ->
            sr.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) { broadcast("LISTENING") }
                override fun onBeginningOfSpeech() { broadcast("LISTENING") }
                override fun onRmsChanged(rmsdB: Float) {}
                override fun onBufferReceived(buffer: ByteArray?) {}
                override fun onEndOfSpeech() {}
                override fun onError(error: Int) { broadcast("READY"); restartListening() }
                override fun onResults(results: Bundle?) {
                    val text = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty()
                    handleRecognizedText(text)
                }
                override fun onPartialResults(partialResults: Bundle?) {}
                override fun onEvent(eventType: Int, params: Bundle?) {}
            })
        }
    }

    private fun startListeningForWakePhrase() {
        if (recognizer == null) return
        listeningForCommand = false
        lastWasWakePhrase = false
        recognizer?.cancel()
        val intent = RecognizerIntent().apply {
            action = RecognizerIntent.ACTION_RECOGNIZE_SPEECH
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault().toLanguageTag())
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, false)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
        }
        runCatching { recognizer?.startListening(intent) }
    }

    private fun handleRecognizedText(text: String) {
        val normalized = text.lowercase(Locale.getDefault()).trim()
        val wake = normalized.contains("hey jannat") || normalized.contains("hey janat") || normalized.contains("hey jannath") || normalized.contains("এই জান্নাত")
        if (!listeningForCommand) {
            if (wake) {
                listeningForCommand = true
                lastWasWakePhrase = true
                speak("জি, আমি শুনছি।")
                broadcast("LISTENING")
                // Wait briefly for the user's command, then open a fresh recognition session.
                android.os.Handler(mainLooper).postDelayed({ startCommandListening() }, 850)
            } else restartListening()
            return
        }
        if (text.isBlank()) { restartListening(); return }
        listeningForCommand = false
        broadcast("THINKING")
        serviceScope.launch {
            val result = VoiceCommandRouter().handle(text)
            if (result.openAnalyzer) {
                val openIntent = Intent(this@HeyJannatVoiceService, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
                    putExtra("open_route", "/hey-jannat")
                }
                startActivity(openIntent)
            }
            speak(result.spoken)
            android.os.Handler(mainLooper).postDelayed({ restartListening() }, 1800)
        }
    }

    private fun startCommandListening() {
        if (recognizer == null) return
        val intent = RecognizerIntent().apply {
            action = RecognizerIntent.ACTION_RECOGNIZE_SPEECH
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault().toLanguageTag())
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, false)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
        }
        runCatching { recognizer?.cancel(); recognizer?.startListening(intent) }
    }

    private fun restartListening() {
        if (isDestroyed) return
        android.os.Handler(mainLooper).postDelayed({ startListeningForWakePhrase() }, 700)
    }

    private fun speak(text: String) {
        broadcast("SPEAKING")
        tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "HEY_JANNAT_${System.currentTimeMillis()}")
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            tts?.language = Locale("bn", "BD")
            tts?.setSpeechRate(0.95f)
        }
    }

    private fun broadcast(status: String) {
        sendBroadcast(Intent(ACTION_STATUS).setPackage(packageName).putExtra(EXTRA_STATUS, status))
        val manager = getSystemService(NotificationManager::class.java)
        manager.notify(NOTIFICATION_ID, buildNotification("HEY JANNAT: $status"))
    }

    private fun createChannel() {
        val manager = getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(NotificationChannel(CHANNEL_ID, "HEY JANNAT Voice", NotificationManager.IMPORTANCE_LOW))
    }

    private fun buildNotification(text: String): Notification {
        val pending = PendingIntent.getActivity(this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("HEY JANNAT")
            .setContentText(text)
            .setOngoing(true)
            .setContentIntent(pending)
            .build()
    }

    override fun onDestroy() {
        recognizer?.destroy()
        recognizer = null
        tts?.stop(); tts?.shutdown(); tts = null
        serviceScope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
