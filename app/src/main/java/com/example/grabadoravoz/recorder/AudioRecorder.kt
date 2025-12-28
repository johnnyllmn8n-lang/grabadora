package com.example.grabadoravoz.recorder

import android.content.ContentValues
import android.content.Context
import android.media.MediaRecorder
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.util.Log
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.*

/**
 * Handles audio recording using MediaRecorder, saving files to the public Downloads directory.
 */
class AudioRecorder(private val context: Context) {

    companion object {
        private const val TAG = "AudioRecorder"
    }

    private var mediaRecorder: MediaRecorder? = null
    private var recordingUri: Uri? = null

    /**
     * Start recording audio, saving it to the public Downloads folder.
     * @return The URI of the new recording, or null if it failed.
     */
    fun startRecording(): String? {
        val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
        val fileName = "grabacion_$timestamp.m4a"

        val contentValues = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
            put(MediaStore.MediaColumns.MIME_TYPE, "audio/mp4")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.MediaColumns.RELATIVE_PATH, "Download/GrabadoraVoz")
                put(MediaStore.Audio.Media.IS_PENDING, 1)
            }
        }

        val resolver = context.contentResolver
        val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
        } else {
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        }
        
        recordingUri = resolver.insert(collection, contentValues)

        if (recordingUri == null) {
            Log.e(TAG, "Failed to create new MediaStore record.")
            return null
        }

        try {
            val parcelFileDescriptor = resolver.openFileDescriptor(recordingUri!!, "w")
            if (parcelFileDescriptor == null) {
                throw IOException("Failed to get file descriptor.")
            }

            mediaRecorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(context)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }

            mediaRecorder?.apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setAudioEncodingBitRate(128000)
                setAudioSamplingRate(44100)
                setOutputFile(parcelFileDescriptor.fileDescriptor)
                
                prepare()
                start()
            }

            Log.d(TAG, "Recording started, saving to: $recordingUri")
            return recordingUri.toString()

        } catch (e: Exception) {
            Log.e(TAG, "Failed to start recording", e)
            // Clean up the pending MediaStore entry if something goes wrong
            recordingUri?.let { resolver.delete(it, null, null) }
            recordingUri = null
            return null
        }
    }

    /**
     * Stop recording, finalize the file in MediaStore, and release resources.
     * @return The URI of the completed recording as a string, or null if not recording.
     */
    fun stopRecording(): String? {
        if (mediaRecorder == null) return null

        val uriToReturn = recordingUri

        try {
            mediaRecorder?.apply {
                stop()
                release()
            }
        } catch (e: Exception) {
            Log.e(TAG, "MediaRecorder stop/release failed", e)
        } finally {
            mediaRecorder = null
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            recordingUri?.let {
                val contentValues = ContentValues().apply {
                    put(MediaStore.Audio.Media.IS_PENDING, 0)
                }
                context.contentResolver.update(it, contentValues, null, null)
            }
        }

        recordingUri = null
        Log.d(TAG, "Recording stopped. File saved to: $uriToReturn")
        return uriToReturn.toString()
    }

    fun release() {
        stopRecording()
    }
}
