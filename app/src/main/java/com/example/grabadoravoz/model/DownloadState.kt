package com.example.grabadoravoz.model

/**
 * Represents the state of the Vosk model download process
 */
sealed class DownloadState {
    /**
     * Initial state - no download initiated
     */
    data object Idle : DownloadState()
    
    /**
     * Checking if model already exists
     */
    data object Checking : DownloadState()
    
    /**
     * Downloading the model
     * @param progress Download progress (0-100)
     * @param downloadedBytes Bytes downloaded so far
     * @param totalBytes Total size in bytes
     */
    data class Downloading(
        val progress: Int,
        val downloadedBytes: Long,
        val totalBytes: Long
    ) : DownloadState()
    
    /**
     * Extracting the downloaded ZIP file
     */
    data object Extracting : DownloadState()
    
    /**
     * Model is ready to use
     */
    data object Ready : DownloadState()
    
    /**
     * An error occurred during download or extraction
     * @param message Error message to display
     */
    data class Error(val message: String) : DownloadState()
}
