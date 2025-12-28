package com.example.grabadoravoz.vosk

import android.content.Context
import android.util.Log
import org.vosk.Model
import org.vosk.Recognizer
import org.vosk.android.RecognitionListener
import org.vosk.android.SpeechService
import java.io.File
import java.io.IOException

/**
 * Manages Vosk speech recognition for offline keyword detection
 */
class VoskManager(private val context: Context) {

    companion object {
        private const val TAG = "VoskManager"
        private const val SAMPLE_RATE = 16000f
        
        private const val WAKE_PHRASE = "hay que empezar"
        private const val STOP_PHRASE = "hay que detenerse"

        // Regex for robustly parsing Vosk's JSON output for both final and partial results
        private val TEXT_REGEX = "\"text\"\\s*:\\s*\"(.*?)\"".toRegex()
        private val PARTIAL_REGEX = "\"partial\"\\s*:\\s*\"(.*?)\"".toRegex()
    }

    private var model: Model? = null
    private var speechService: SpeechService? = null
    private var onWakePhraseDetected: (() -> Unit)? = null
    private var onStopPhraseDetected: (() -> Unit)? = null

    fun initModel(onComplete: (Boolean) -> Unit) {
        Thread {
            try {
                val modelDir = ModelDownloader(context).getModelPath()
                if (modelDir.exists() && modelDir.isDirectory) {
                    model = Model(modelDir.absolutePath)
                    Log.d(TAG, "Vosk model loaded successfully from: ${modelDir.absolutePath}")
                    onComplete(true)
                } else {
                    Log.e(TAG, "Model directory not found at ${modelDir.absolutePath}")
                    onComplete(false)
                }
            } catch (e: Exception) {
                Log.e(TAG, "Failed to initialize Vosk model", e)
                onComplete(false)
            }
        }.start()
    }

    fun startListening(onWakePhrase: () -> Unit, onStopPhrase: () -> Unit): Boolean {
        this.onWakePhraseDetected = onWakePhrase
        this.onStopPhraseDetected = onStopPhrase
        
        if (model == null) {
            Log.e(TAG, "Model not initialized")
            return false
        }
        
        try {
            val grammar = "[\"$WAKE_PHRASE\", \"$STOP_PHRASE\"]"
            val recognizer = Recognizer(model, SAMPLE_RATE, grammar)
            
            speechService = SpeechService(recognizer, SAMPLE_RATE)
            speechService?.startListening(object : RecognitionListener {
                override fun onPartialResult(hypothesis: String?) {
                    // CRITICAL FIX: Process partial results, as short phrases are often delivered here.
                    hypothesis?.let { checkForPhrases(it) }
                }
                
                override fun onResult(hypothesis: String?) {
                    hypothesis?.let { checkForPhrases(it) }
                }
                
                override fun onFinalResult(hypothesis: String?) {
                    hypothesis?.let { checkForPhrases(it) }
                }
                
                override fun onError(exception: Exception?) {
                    Log.e(TAG, "Recognition error", exception)
                }
                
                override fun onTimeout() { /* Expected */ }
            })
            
            Log.d(TAG, "Started listening for phrases: $WAKE_PHRASE, $STOP_PHRASE")
            return true
        } catch (e: IOException) {
            Log.e(TAG, "Failed to start listening", e)
            return false
        }
    }

    /**
     * Checks hypothesis for wake or stop phrases from partial or final results.
     */
    private fun checkForPhrases(hypothesis: String) {
        try {
            val text = TEXT_REGEX.find(hypothesis)?.groupValues?.get(1) // For final results {"text": ...}
                ?: PARTIAL_REGEX.find(hypothesis)?.groupValues?.get(1) // For partial results {"partial": ...}
                ?: if (hypothesis.trim().startsWith("{")) "" else hypothesis // Fallback for raw text

            if (text.isBlank()) return

            val cleanedText = text.lowercase().trim()

            Log.d(TAG, "Checking text: '$cleanedText'")
            when {
                cleanedText.contains(WAKE_PHRASE) -> {
                    Log.i(TAG, "Wake phrase detected!")
                    onWakePhraseDetected?.invoke()
                }
                cleanedText.contains(STOP_PHRASE) -> {
                    Log.i(TAG, "Stop phrase detected!")
                    onStopPhraseDetected?.invoke()
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error parsing hypothesis", e)
        }
    }

    fun stopListening() {
        speechService?.stop()
        speechService?.shutdown()
        speechService = null
    }

    fun release() {
        stopListening()
        model?.close()
        model = null
    }
}
