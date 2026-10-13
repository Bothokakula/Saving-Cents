package com.example.android.util

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Helpers for capturing and persisting expense receipt photos.
 *
 * Camera capture writes directly into app-private storage via a FileProvider
 * so the persisted URI stays readable after the process dies.
 * Gallery picks are copied into the same directory so we don't rely on the
 * transient URI permission granted by PickVisualMedia.
 */
object PhotoHelper {

    private const val PHOTO_DIR = "photos"
    private const val AUTHORITY_SUFFIX = ".fileprovider"

    fun newCameraPhotoUri(context: Context): Pair<File, Uri> {
        val dir = File(context.filesDir, PHOTO_DIR).apply { mkdirs() }
        val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val file = File(dir, "IMG_${timestamp}.jpg")
        if (!file.exists()) file.createNewFile()
        val uri = FileProvider.getUriForFile(
            context,
            context.packageName + AUTHORITY_SUFFIX,
            file
        )
        return file to uri
    }

    /**
     * Copies a transient source URI (e.g. from the gallery picker) into the
     * app's private photos directory and returns a stable content:// URI.
     * Returns null on failure.
     */
    fun importFromUri(context: Context, source: Uri): Uri? {
        return try {
            val dir = File(context.filesDir, PHOTO_DIR).apply { mkdirs() }
            val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
            val dest = File(dir, "PIC_${timestamp}.jpg")
            context.contentResolver.openInputStream(source)?.use { input ->
                dest.outputStream().use { output -> input.copyTo(output) }
            } ?: return null
            FileProvider.getUriForFile(
                context,
                context.packageName + AUTHORITY_SUFFIX,
                dest
            )
        } catch (t: Throwable) {
            null
        }
    }
}
