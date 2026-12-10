package com.example.smartnotes.util

import android.content.Context
import android.net.Uri
import java.io.File
import java.util.UUID

object ImageStorageHelper {

    fun copyImageToAppStorage(context: Context, sourceUri: Uri): String? {
        return runCatching {
            val imagesDir = File(context.filesDir, "note_images").apply {
                if (!exists()) mkdirs()
            }
            val destFile = File(imagesDir, "img_${UUID.randomUUID()}.jpg")
            context.contentResolver.openInputStream(sourceUri)?.use { input ->
                destFile.outputStream().use { output ->
                    input.copyTo(output)
                }
            } ?: return null
            destFile.absolutePath
        }.getOrNull()
    }

    fun deleteStoredImage(path: String?) {
        if (path.isNullOrBlank()) return
        runCatching {
            val file = File(path)
            if (file.exists()) {
                file.delete()
            }
        }
    }
}
