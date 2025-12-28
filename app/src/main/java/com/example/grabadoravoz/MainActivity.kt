package com.example.grabadoravoz

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.os.Bundle
import android.os.IBinder
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.lifecycle.lifecycleScope
import com.example.grabadoravoz.model.DownloadState
import com.example.grabadoravoz.model.RecordingState
import com.example.grabadoravoz.service.VoiceListeningService
import com.example.grabadoravoz.ui.MainScreen
import com.example.grabadoravoz.ui.ModelDownloadScreen
import com.example.grabadoravoz.ui.theme.GrabadoraVozTheme
import com.example.grabadoravoz.util.PermissionHelper
import com.example.grabadoravoz.vosk.ModelDownloader
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    
    private var voiceService: VoiceListeningService? = null
    private var isBound = false
    private lateinit var modelDownloader: ModelDownloader
    
    private val serviceConnection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
            val binder = service as VoiceListeningService.LocalBinder
            voiceService = binder.getService()
            isBound = true
        }
        
        override fun onServiceDisconnected(name: ComponentName?) {
            voiceService = null
            isBound = false
        }
    }
    
    private val recordAudioPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            checkNotificationPermission()
        } else {
            Toast.makeText(this, "Se requiere permiso de micrófono", Toast.LENGTH_LONG).show()
        }
    }
    
    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (!isGranted) {
            Toast.makeText(this, "Las notificaciones son necesarias", Toast.LENGTH_LONG).show()
        }
    }
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        modelDownloader = ModelDownloader(this)
        checkPermissions()
        
        setContent {
            GrabadoraVozTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    var modelAvailable by remember { mutableStateOf(modelDownloader.isModelAvailable()) }
                    val downloadState by modelDownloader.downloadState.collectAsState()

                    if (!modelAvailable && downloadState !is DownloadState.Ready) {
                        ModelDownloadScreen(
                            downloadState = downloadState,
                            onRetry = { lifecycleScope.launch { modelDownloader.downloadModel() } }
                        )
                        
                        LaunchedEffect(Unit) {
                            if (downloadState is DownloadState.Idle) {
                                modelDownloader.downloadModel()
                            }
                        }
                        
                        LaunchedEffect(downloadState) {
                            if (downloadState is DownloadState.Ready) {
                                modelAvailable = true
                            }
                        }
                    } else {
                        // The UI now observes the service's running status directly
                        val isServiceRunning by VoiceListeningService.isServiceRunning.collectAsState()
                        
                        // The recording state is collected from the bound service
                        val recordingState by voiceService?.state?.collectAsState() 
                            ?: remember { mutableStateOf(RecordingState.Idle) }
                        
                        MainScreen(
                            isServiceRunning = isServiceRunning,
                            state = recordingState,
                            onStartService = { startVoiceService() },
                            onStopService = { stopVoiceService() },
                            onStopRecording = { voiceService?.stopRecording() }
                        )
                    }
                }
            }
        }
    }
    
    override fun onStart() {
        super.onStart()
        Intent(this, VoiceListeningService::class.java).also { intent ->
            bindService(intent, serviceConnection, Context.BIND_AUTO_CREATE)
        }
    }
    
    override fun onStop() {
        super.onStop()
        if (isBound) {
            unbindService(serviceConnection)
            isBound = false
        }
    }
    
    private fun checkPermissions() {
        if (!PermissionHelper.hasRecordAudioPermission(this)) {
            recordAudioPermissionLauncher.launch(android.Manifest.permission.RECORD_AUDIO)
        } else {
            checkNotificationPermission()
        }
    }
    
    private fun checkNotificationPermission() {
        if (!PermissionHelper.hasNotificationPermission(this)) {
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
                notificationPermissionLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }
    
    private fun startVoiceService() {
        if (!PermissionHelper.hasRecordAudioPermission(this)) {
            Toast.makeText(this, "Se requiere permiso de micrófono", Toast.LENGTH_SHORT).show()
            recordAudioPermissionLauncher.launch(android.Manifest.permission.RECORD_AUDIO)
            return
        }
        
        if (!PermissionHelper.isBatteryOptimizationDisabled(this)) {
            androidx.appcompat.app.AlertDialog.Builder(this)
                .setTitle("Optimización de Batería")
                .setMessage("Para un funcionamiento óptimo, desactive la optimización de batería.")
                .setPositiveButton("Configurar") { _, _ ->
                    PermissionHelper.requestBatteryOptimizationExclusion(this)
                    startServiceInternal()
                }
                .setNegativeButton("Continuar") { _, _ -> startServiceInternal() }
                .show()
        } else {
            startServiceInternal()
        }
    }
    
    private fun startServiceInternal() {
        Intent(this, VoiceListeningService::class.java).also { intent ->
            startForegroundService(intent)
            bindService(intent, serviceConnection, Context.BIND_AUTO_CREATE)
        }
    }
    
    private fun stopVoiceService() {
        if (isBound) {
            unbindService(serviceConnection)
            isBound = false
        }
        Intent(this, VoiceListeningService::class.java).also { stopService(it) }
        voiceService = null
    }
}
