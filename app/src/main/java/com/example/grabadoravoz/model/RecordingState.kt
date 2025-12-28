package com.example.grabadoravoz.model

/**
 * Represents the different states of the voice recording application
 */
sealed class RecordingState {
    /**
     * Service is not running
     */
    object Idle : RecordingState()
    
    /**
     * Service is actively listening for the wake phrase "hay que empezar"
     */
    object Listening : RecordingState()
    
    /**
     * Currently recording audio
     * @param startTime The timestamp when recording started (System.currentTimeMillis())
     * @param filePath The path where the recording is being saved
     */
    data class Recording(
        val startTime: Long,
        val filePath: String
    ) : RecordingState()
    
    /**
     * Returns true if currently recording
     */
    val isRecording: Boolean
        get() = this is Recording
    
    /**
     * Returns true if service is active (listening or recording)
     */
    val isActive: Boolean
        get() = this !is Idle
    
    /**
     * Returns the duration in milliseconds if recording, otherwise 0
     */
    fun getDuration(): Long {
        return if (this is Recording) {
            System.currentTimeMillis() - startTime
        } else {
            0L
        }
    }
}
