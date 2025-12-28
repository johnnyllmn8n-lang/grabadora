package com.example.grabadoravoz.vosk

import android.content.Context
import android.util.Log
import com.example.grabadoravoz.model.DownloadState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipInputStream

/**
 * Manages downloading and extracting the Vosk model
 */
class ModelDownloader(private val context: Context) {
    
    companion object {
        private const val TAG = "ModelDownloader"
        private const val MODEL_URL = "https://alphacephei.com/vosk/models/vosk-model-small-es-0.42.zip"
        private const val MODEL_DIR_NAME = "model-es"
    }
    
    private val _downloadState = MutableStateFlow<DownloadState>(DownloadState.Idle)
    val downloadState: StateFlow<DownloadState> = _downloadState.asStateFlow()
    
    private val client = OkHttpClient.Builder()
        .followRedirects(true)
        .followSslRedirects(true)
        .build()
    
    /**
     * Check if the model already exists
     */
    fun isModelAvailable(): Boolean {
        val modelDir = File(context.filesDir, MODEL_DIR_NAME)
        val isAvailable = modelDir.exists() && modelDir.isDirectory && modelDir.listFiles()?.isNotEmpty() == true
        Log.d(TAG, "Model available: $isAvailable at ${modelDir.absolutePath}")
        return isAvailable
    }
    
    /**
     * Get the model directory path
     */
    fun getModelPath(): File {
        return File(context.filesDir, MODEL_DIR_NAME)
    }
    
    /**
     * Download and extract the model
     */
    suspend fun downloadModel() {
        withContext(Dispatchers.IO) {
            try {
                _downloadState.value = DownloadState.Checking
                
                // Check if already exists
                if (isModelAvailable()) {
                    Log.d(TAG, "Model already exists")
                    _downloadState.value = DownloadState.Ready
                    return@withContext
                }
                
                Log.d(TAG, "Starting model download from $MODEL_URL")
                
                // Create request
                val request = Request.Builder()
                    .url(MODEL_URL)
                    .build()
                
                // Execute download
                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        throw Exception("Download failed: ${response.code}")
                    }
                    
                    val body = response.body ?: throw Exception("Empty response body")
                    val contentLength = body.contentLength()
                    
                    Log.d(TAG, "Download started, size: $contentLength bytes")
                    
                    // Create temp file for ZIP
                    val tempZipFile = File(context.cacheDir, "model-temp.zip")
                    
                    // Download with progress
                    body.byteStream().use { input ->
                        FileOutputStream(tempZipFile).use { output ->
                            val buffer = ByteArray(8192)
                            var bytesRead: Int
                            var totalBytesRead = 0L
                            
                            while (input.read(buffer).also { bytesRead = it } != -1) {
                                output.write(buffer, 0, bytesRead)
                                totalBytesRead += bytesRead
                                
                                // Update progress
                                val progress = if (contentLength > 0) {
                                    ((totalBytesRead * 100) / contentLength).toInt()
                                } else {
                                    0
                                }
                                
                                _downloadState.value = DownloadState.Downloading(
                                    progress = progress,
                                    downloadedBytes = totalBytesRead,
                                    totalBytes = contentLength
                                )
                            }
                        }
                    }
                    
                    Log.d(TAG, "Download completed, extracting...")
                    _downloadState.value = DownloadState.Extracting
                    
                    // Extract ZIP
                    extractZip(tempZipFile)
                    
                    // Clean up temp file
                    tempZipFile.delete()
                    
                    Log.d(TAG, "Model ready")
                    _downloadState.value = DownloadState.Ready
                }
                
            } catch (e: Exception) {
                Log.e(TAG, "Error downloading model", e)
                _downloadState.value = DownloadState.Error(
                    e.message ?: "Error desconocido al descargar el modelo"
                )
            }
        }
    }
    
    /**
     * Extract ZIP file to model directory
     */
    private fun extractZip(zipFile: File) {
        val modelDir = File(context.filesDir, MODEL_DIR_NAME)
        
        // Delete existing model directory if it exists
        if (modelDir.exists()) {
            modelDir.deleteRecursively()
        }
        
        ZipInputStream(zipFile.inputStream()).use { zipInput ->
            var entry = zipInput.nextEntry
            
            while (entry != null) {
                val entryName = entry.name
                
                // Skip the root folder name (e.g., "vosk-model-small-es-0.42/")
                val pathParts = entryName.split("/")
                val relativePath = if (pathParts.size > 1) {
                    pathParts.drop(1).joinToString("/")
                } else {
                    entryName
                }
                
                if (relativePath.isNotEmpty()) {
                    val file = File(modelDir, relativePath)
                    
                    if (entry.isDirectory) {
                        file.mkdirs()
                    } else {
                        file.parentFile?.mkdirs()
                        FileOutputStream(file).use { output ->
                            zipInput.copyTo(output)
                        }
                    }
                }
                
                zipInput.closeEntry()
                entry = zipInput.nextEntry
            }
        }
        
        Log.d(TAG, "Extraction completed to ${modelDir.absolutePath}")
    }
    
    /**
     * Delete the model to force re-download (for testing)
     */
    fun deleteModel() {
        val modelDir = File(context.filesDir, MODEL_DIR_NAME)
        if (modelDir.exists()) {
            modelDir.deleteRecursively()
            Log.d(TAG, "Model deleted")
        }
    }
}
