package com.example.grabadoravoz.ui

import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.grabadoravoz.model.RecordingState
import com.example.grabadoravoz.ui.components.PulsingMicIcon
import com.example.grabadoravoz.ui.components.RecordingTimer

/**
 * Main screen that adapts to the service's running state.
 */
@Composable
fun MainScreen(
    isServiceRunning: Boolean,
    state: RecordingState,
    onStartService: () -> Unit,
    onStopService: () -> Unit,
    onStopRecording: () -> Unit,
    modifier: Modifier = Modifier
) {
    val backgroundGradient = when {
        !isServiceRunning -> Brush.verticalGradient(colors = listOf(Color(0xFF37474F), Color(0xFF263238)))
        state is RecordingState.Recording -> Brush.verticalGradient(colors = listOf(Color(0xFFD32F2F), Color(0xFFB71C1C)))
        else -> Brush.verticalGradient(colors = listOf(Color(0xFF1976D2), Color(0xFF0D47A1)))
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(backgroundGradient),
        contentAlignment = Alignment.Center
    ) {
        // The logic is now split: one view for when the service is off, another for when it's on.
        AnimatedContent(
            targetState = isServiceRunning,
            transitionSpec = {
                fadeIn(animationSpec = tween(500)) togetherWith fadeOut(animationSpec = tween(500))
            },
            label = "service_running_transition"
        ) { serviceIsOn ->
            if (!serviceIsOn) {
                IdleContent(onStartService)
            } else {
                // When the service is on, we show either the Listening or Recording content
                AnimatedContent(
                    targetState = state is RecordingState.Recording,
                    label = "recording_state_transition"
                ) { isRecording ->
                    if (isRecording) {
                        val recordingState = state as RecordingState.Recording
                        RecordingContent(
                            startTime = recordingState.startTime,
                            onStopRecording = onStopRecording
                        )
                    } else {
                        ListeningContent(onStopService)
                    }
                }
            }
        }
    }
}

@Composable
private fun IdleContent(onStartService: () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier.padding(32.dp)
    ) {
        Icon(
            imageVector = Icons.Default.Mic,
            contentDescription = "Servicio detenido",
            modifier = Modifier.size(120.dp),
            tint = Color.White.copy(alpha = 0.6f)
        )
        Spacer(modifier = Modifier.height(32.dp))
        Text(
            text = "Servicio Detenido",
            style = MaterialTheme.typography.headlineMedium,
            color = Color.White,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = "Presiona el botón para iniciar el servicio de escucha en segundo plano.",
            style = MaterialTheme.typography.bodyLarge,
            color = Color.White.copy(alpha = 0.8f),
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(48.dp))
        Button(
            onClick = onStartService,
            modifier = Modifier.fillMaxWidth(0.7f).height(56.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4CAF50)),
            shape = RoundedCornerShape(28.dp)
        ) {
            Icon(imageVector = Icons.Default.Mic, contentDescription = null, modifier = Modifier.size(24.dp))
            Spacer(modifier = Modifier.width(12.dp))
            Text(text = "INICIAR SERVICIO", fontSize = 16.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun ListeningContent(onStopService: () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier.padding(32.dp)
    ) {
        PulsingMicIcon()
        Spacer(modifier = Modifier.height(48.dp))
        Text(
            text = "🎤 Escuchando...",
            style = MaterialTheme.typography.headlineMedium,
            color = Color.White,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = "Di: \"Hay que empezar\"",
            style = MaterialTheme.typography.titleLarge,
            color = Color.White.copy(alpha = 0.9f),
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(64.dp))
        OutlinedButton(
            onClick = onStopService,
            modifier = Modifier.fillMaxWidth(0.6f).height(48.dp),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
            shape = RoundedCornerShape(24.dp)
        ) {
            Text(text = "Detener Servicio", fontSize = 14.sp)
        }
    }
}

@Composable
private fun RecordingContent(
    startTime: Long,
    onStopRecording: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier.padding(32.dp)
    ) {
        RecordingTimer(startTime = startTime)
        
        Spacer(modifier = Modifier.height(24.dp))
        
        Text(
            text = "Di \"Hay que detenerse\" para parar",
            style = MaterialTheme.typography.titleMedium,
            color = Color.White.copy(alpha = 0.8f),
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(48.dp))
        
        Button(
            onClick = onStopRecording,
            modifier = Modifier.size(120.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color.White),
            shape = RoundedCornerShape(60.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Stop,
                contentDescription = "Detener",
                modifier = Modifier.size(48.dp),
                tint = Color(0xFFD32F2F)
            )
        }
        
        Spacer(modifier = Modifier.height(24.dp))
        
        Text(
            text = "DETENER GRABACIÓN",
            style = MaterialTheme.typography.titleMedium,
            color = Color.White,
            fontWeight = FontWeight.Bold
        )
    }
}
