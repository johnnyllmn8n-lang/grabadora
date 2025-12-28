package com.example.grabadoravoz.service

import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Binder
import android.os.IBinder
import android.os.PowerManager
import android.util.Log
import com.example.grabadoravoz.model.RecordingState
import com.example.grabadoravoz.notification.NotificationHelper
import com.example.grabadoravoz.recorder.AudioRecorder
import com.example.grabadoravoz.vosk.VoskManager
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.atomic.AtomicBoolean

class VoiceListeningService : Service() {

    companion object {
        private const val TAG = "VoiceListeningService"
        private val _isServiceRunning = MutableStateFlow(false)
        val isServiceRunning: StateFlow<Boolean> = _isServiceRunning.asStateFlow()
    }

    private val binder = LocalBinder()
    private lateinit var notificationHelper: NotificationHelper
    private lateinit var voskManager: VoskManager
    private lateinit var audioRecorder: AudioRecorder
    private var wakeLock: PowerManager.WakeLock? = null

    private val _state = MutableStateFlow<RecordingState>(RecordingState.Idle)
    val state: StateFlow<RecordingState> = _state.asStateFlow()

    private val serviceScope = CoroutineScope(Dispatchers.Default + SupervisorJob())
    private var notificationUpdateJob: Job? = null

    // CRITICAL FIX: Atomic boolean to prevent race conditions from multiple, rapid-fire detections.
    private val isTransitioningState = AtomicBoolean(false)

    private val stopRecordingReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == NotificationHelper.ACTION_STOP_RECORDING) {
                stopRecording()
            }
        }
    }

    inner class LocalBinder : Binder() {
        fun getService(): VoiceListeningService = this@VoiceListeningService
    }

    override fun onCreate() {
        super.onCreate()
        _isServiceRunning.value = true
        notificationHelper = NotificationHelper(this)
        voskManager = VoskManager(this)
        audioRecorder = AudioRecorder(this)

        registerReceiver(
            stopRecordingReceiver,
            IntentFilter(NotificationHelper.ACTION_STOP_RECORDING),
            RECEIVER_NOT_EXPORTED
        )

        val powerManager = getSystemService(Context.POWER_SERVICE) as PowerManager
        wakeLock = powerManager.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "GrabadoraVoz::VoiceListeningWakeLock")
        Log.d(TAG, "Service created")
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        startForeground(NotificationHelper.NOTIFICATION_ID, notificationHelper.buildNotification(RecordingState.Listening))
        wakeLock?.acquire(10 * 60 * 60 * 1000L)

        initializeAndStartListening()

        Log.d(TAG, "Service started, listening will begin shortly.")
        return START_STICKY
    }

    private fun initializeAndStartListening() {
        serviceScope.launch {
            voskManager.initModel { success ->
                if (success) {
                    setupVoskListener()
                } else {
                    Log.e(TAG, "Failed to initialize Vosk model")
                    stopSelf()
                }
            }
        }
    }

    private fun setupVoskListener() {
        val success = voskManager.startListening(
            onWakePhrase = {
                // Use the lock to ensure this block is only entered once per action.
                if (isTransitioningState.compareAndSet(false, true)) {
                    if (_state.value is RecordingState.Listening) {
                        serviceScope.launch { startRecording() }
                    } else {
                        isTransitioningState.set(false) // Release lock if not in correct state
                    }
                }
            },
            onStopPhrase = {
                if (isTransitioningState.compareAndSet(false, true)) {
                    if (_state.value is RecordingState.Recording) {
                        serviceScope.launch { stopRecording() }
                    } else {
                        isTransitioningState.set(false) // Release lock if not in correct state
                    }
                }
            }
        )

        if (success) {
            _state.value = RecordingState.Listening
            notificationHelper.updateNotification(RecordingState.Listening)
        } else {
            Log.e(TAG, "Failed to start Vosk listener")
            stopSelf()
        }
    }

    private fun startRecording() {
        try {
            val filePath = audioRecorder.startRecording()
            if (filePath != null) {
                val recordingState = RecordingState.Recording(System.currentTimeMillis(), filePath)
                _state.value = recordingState // Change state to Recording
                notificationHelper.updateNotification(recordingState)
                startNotificationUpdates()
                Log.i(TAG, "Recording started: $filePath")
            } else {
                Log.e(TAG, "Failed to start recording")
            }
        } finally {
            isTransitioningState.set(false) // Release lock after operation is complete
        }
    }

    fun stopRecording() {
        try {
            if (_state.value !is RecordingState.Recording) {
                // If not recording, just release the lock and do nothing.
                isTransitioningState.set(false)
                return
            }

            notificationUpdateJob?.cancel()

            val filePath = audioRecorder.stopRecording()
            Log.i(TAG, "Recording stopped, file saved: $filePath")

            _state.value = RecordingState.Listening // Go back to Listening state
            notificationHelper.updateNotification(RecordingState.Listening)
        } finally {
            isTransitioningState.set(false) // Release lock after operation is complete
        }
    }

    private fun startNotificationUpdates() {
        notificationUpdateJob?.cancel()
        notificationUpdateJob = serviceScope.launch {
            while (isActive && _state.value is RecordingState.Recording) {
                delay(1000)
                notificationHelper.updateNotification(_state.value)
            }
        }
    }

    override fun onBind(intent: Intent?): IBinder = binder

    override fun onDestroy() {
        Log.d(TAG, "Service destroyed")
        _isServiceRunning.value = false

        if (_state.value is RecordingState.Recording) {
            audioRecorder.stopRecording()
        }

        notificationUpdateJob?.cancel()
        voskManager.release()
        audioRecorder.release()

        wakeLock?.let { if (it.isHeld) it.release() }

        try {
            unregisterReceiver(stopRecordingReceiver)
        } catch (e: Exception) {
            Log.w(TAG, "Error unregistering receiver", e)
        }

        serviceScope.cancel()
        _state.value = RecordingState.Idle
        super.onDestroy()
    }
}
