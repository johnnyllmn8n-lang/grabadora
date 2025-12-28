package com.example.grabadoravoz.notification

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.example.grabadoravoz.R
import com.example.grabadoravoz.model.RecordingState

/**
 * Helper class for creating and managing foreground service notifications
 */
class NotificationHelper(private val context: Context) {
    
    companion object {
        const val CHANNEL_ID = "voice_recording_channel"
        const val NOTIFICATION_ID = 1001
        const val ACTION_STOP_RECORDING = "com.example.grabadoravoz.STOP_RECORDING"
    }
    
    private val notificationManager = 
        context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    
    init {
        createNotificationChannel()
    }
    
    /**
     * Create notification channel (required for Android 8.0+)
     */
    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Grabación de Voz",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Notificaciones para el servicio de grabación activada por voz"
                setShowBadge(false)
            }
            notificationManager.createNotificationChannel(channel)
        }
    }
    
    /**
     * Build notification based on current recording state
     */
    fun buildNotification(state: RecordingState): android.app.Notification {
        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_mic)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setOngoing(true)
            .setAutoCancel(false)
        
        when (state) {
            is RecordingState.Idle -> {
                // Should not happen, but handle gracefully
                builder
                    .setContentTitle("Servicio Detenido")
                    .setContentText("El servicio de grabación está inactivo")
            }
            
            is RecordingState.Listening -> {
                builder
                    .setContentTitle("🎤 Escuchando...")
                    .setContentText("Esperando comando: \"Hay que empezar\"")
                    .setColor(0xFF4CAF50.toInt()) // Green
            }
            
            is RecordingState.Recording -> {
                val duration = formatDuration(state.getDuration())
                
                // Create stop action
                val stopIntent = Intent(ACTION_STOP_RECORDING).apply {
                    setPackage(context.packageName)
                }
                val stopPendingIntent = PendingIntent.getBroadcast(
                    context,
                    0,
                    stopIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                
                builder
                    .setContentTitle("🔴 Grabando Audio")
                    .setContentText("Duración: $duration")
                    .setColor(0xFFF44336.toInt()) // Red
                    .addAction(
                        R.drawable.ic_stop,
                        "DETENER",
                        stopPendingIntent
                    )
            }
        }
        
        return builder.build()
    }
    
    /**
     * Format duration in milliseconds to MM:SS
     */
    private fun formatDuration(millis: Long): String {
        val seconds = (millis / 1000) % 60
        val minutes = (millis / 1000) / 60
        return String.format("%02d:%02d", minutes, seconds)
    }
    
    /**
     * Update the notification
     */
    fun updateNotification(state: RecordingState) {
        val notification = buildNotification(state)
        notificationManager.notify(NOTIFICATION_ID, notification)
    }
}
