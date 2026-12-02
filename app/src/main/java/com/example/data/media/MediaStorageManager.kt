package com.example.data.media

import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.webkit.MimeTypeMap
import androidx.core.content.FileProvider
import com.example.data.model.NoteType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

data class ImportedMediaResult(
    val noteType: NoteType,
    val mediaFileName: String,
    val thumbnailFileName: String?,
    val mimeType: String,
    val fileSizeBytes: Long,
    val durationMs: Long
)

class MediaStorageManager(private val context: Context) {

    val mediaDir: File
        get() = File(context.filesDir, "vault_media").apply { if (!exists()) mkdirs() }

    private val captureCacheDir: File
        get() = File(context.cacheDir, "captures").apply { if (!exists()) mkdirs() }

    fun getMediaFile(fileName: String?): File? {
        if (fileName.isNullOrBlank()) return null
        val safeName = File(fileName).name
        if (safeName != fileName || safeName.contains("..")) return null
        val file = File(mediaDir, safeName)
        return if (file.exists()) file else null
    }

    fun deleteMediaFile(fileName: String?) {
        getMediaFile(fileName)?.delete()
    }

    fun createTempCaptureUri(prefix: String, extension: String): Pair<File, Uri> {
        val tempFile = File(captureCacheDir, "${prefix}_${UUID.randomUUID()}.$extension")
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            tempFile
        )
        return Pair(tempFile, uri)
    }

    suspend fun importFromUri(uri: Uri, typeOverride: NoteType? = null): ImportedMediaResult =
        withContext(Dispatchers.IO) {
            val resolver = context.contentResolver
            val detectedMime = resolver.getType(uri) ?: guessMimeFromUri(uri)
            val resolvedType = typeOverride ?: resolveNoteType(detectedMime)
            val extension = resolveExtension(detectedMime, uri, resolvedType)
            val destFileName = "${resolvedType.name.lowercase()}_${UUID.randomUUID()}.$extension"
            val destFile = File(mediaDir, destFileName)

            val inputStream = resolver.openInputStream(uri)
                ?: throw IllegalStateException("تعذر فتح الملف المختار")

            inputStream.use { input ->
                FileOutputStream(destFile).use { output ->
                    val buffer = ByteArray(64 * 1024)
                    var bytesRead: Int
                    while (input.read(buffer).also { bytesRead = it } != -1) {
                        output.write(buffer, 0, bytesRead)
                    }
                    output.flush()
                }
            }

            finalizeImportedFile(destFile, destFileName, resolvedType, detectedMime)
        }

    suspend fun commitCapturedFile(
        tempFile: File,
        type: NoteType,
        mimeType: String
    ): ImportedMediaResult = withContext(Dispatchers.IO) {
        val ext = tempFile.extension.ifBlank { defaultExtensionFor(type) }
        val destFileName = "${type.name.lowercase()}_${UUID.randomUUID()}.$ext"
        val destFile = File(mediaDir, destFileName)

        if (!tempFile.renameTo(destFile)) {
            tempFile.inputStream().use { input ->
                FileOutputStream(destFile).use { output ->
                    input.copyTo(output, bufferSize = 64 * 1024)
                }
            }
            tempFile.delete()
        }

        finalizeImportedFile(destFile, destFileName, type, mimeType)
    }

    private fun finalizeImportedFile(
        destFile: File,
        destFileName: String,
        type: NoteType,
        mimeType: String
    ): ImportedMediaResult {
        val sizeBytes = destFile.length()
        var durationMs = 0L
        var thumbName: String? = null

        if (type == NoteType.VIDEO || type == NoteType.AUDIO) {
            val retriever = MediaMetadataRetriever()
            try {
                retriever.setDataSource(destFile.absolutePath)
                durationMs = retriever
                    .extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                    ?.toLongOrNull() ?: 0L

                if (type == NoteType.VIDEO) {
                    val frame = retriever.getFrameAtTime(
                        500_000L,
                        MediaMetadataRetriever.OPTION_CLOSEST_SYNC
                    ) ?: retriever.frameAtTime
                    if (frame != null) {
                        val candidateThumb = "thumb_${UUID.randomUUID()}.jpg"
                        val thumbFile = File(mediaDir, candidateThumb)
                        FileOutputStream(thumbFile).use { out ->
                            frame.compress(Bitmap.CompressFormat.JPEG, 82, out)
                        }
                        frame.recycle()
                        thumbName = candidateThumb
                    }
                }
            } catch (_: Exception) {
                // Keep defaults if metadata extraction isn't supported by codec
            } finally {
                try {
                    retriever.release()
                } catch (_: Exception) {
                }
            }
        }

        return ImportedMediaResult(
            noteType = type,
            mediaFileName = destFileName,
            thumbnailFileName = thumbName,
            mimeType = mimeType,
            fileSizeBytes = sizeBytes,
            durationMs = durationMs
        )
    }

    private fun resolveNoteType(mime: String): NoteType {
        return when {
            mime.startsWith("image/", ignoreCase = true) -> NoteType.IMAGE
            mime.startsWith("video/", ignoreCase = true) -> NoteType.VIDEO
            mime.startsWith("audio/", ignoreCase = true) -> NoteType.AUDIO
            else -> NoteType.IMAGE
        }
    }

    private fun guessMimeFromUri(uri: Uri): String {
        val ext = MimeTypeMap.getFileExtensionFromUrl(uri.toString())
        if (!ext.isNullOrBlank()) {
            MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext.lowercase())?.let { return it }
        }
        return "application/octet-stream"
    }

    private fun resolveExtension(mime: String, uri: Uri, type: NoteType): String {
        val fromMime = MimeTypeMap.getSingleton().getExtensionFromMimeType(mime.lowercase())
        if (!fromMime.isNullOrBlank()) return fromMime
        val fromUrl = MimeTypeMap.getFileExtensionFromUrl(uri.toString())
        if (!fromUrl.isNullOrBlank()) return fromUrl
        return defaultExtensionFor(type)
    }

    private fun defaultExtensionFor(type: NoteType): String = when (type) {
        NoteType.IMAGE -> "jpg"
        NoteType.VIDEO -> "mp4"
        NoteType.AUDIO -> "m4a"
        NoteType.TEXT -> "txt"
    }
}
