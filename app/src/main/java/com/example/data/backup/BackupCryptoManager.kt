package com.example.data.backup

import android.content.Context
import android.net.Uri
import com.example.data.local.ConversationEntity
import com.example.data.local.NoteEntryEntity
import com.example.data.media.MediaStorageManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.EOFException
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.FilterInputStream
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.nio.ByteBuffer
import java.security.SecureRandom
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

data class BackupRestorePayload(
    val conversations: List<ConversationEntity>,
    val notes: List<NoteEntryEntity>
)

class BackupCryptoManager(
    private val context: Context,
    private val mediaStorage: MediaStorageManager
) {
    companion object {
        private val MAGIC = byteArrayOf('M'.code.toByte(), 'A'.code.toByte(), 'T'.code.toByte(), 'N'.code.toByte(), '1'.code.toByte())
        private const val SALT_LEN = 16
        private const val IV_LEN = 12
        private const val PBKDF2_ITERS = 100_000
        private const val CHUNK_SIZE = 512 * 1024 // 512 KB streaming chunks for unlimited media sizes
        private const val GCM_TAG_BITS = 128
    }

    suspend fun exportEncryptedBackup(
        destinationUri: Uri,
        password: String,
        conversations: List<ConversationEntity>,
        notes: List<NoteEntryEntity>,
        onProgress: (Float) -> Unit = {}
    ) = withContext(Dispatchers.IO) {
        require(password.isNotEmpty()) { "كلمة المرور مطلوبة للتشفير" }

        val salt = ByteArray(SALT_LEN).also { SecureRandom().nextBytes(it) }
        val baseIv = ByteArray(IV_LEN).also { SecureRandom().nextBytes(it) }
        val key = deriveAesKey(password, salt)

        val mediaNames = notes
            .flatMap { listOfNotNull(it.mediaFileName, it.thumbnailFileName) }
            .distinct()
            .filter { mediaStorage.getMediaFile(it) != null }

        val totalSteps = (1 + mediaNames.size).coerceAtLeast(1)
        var completedSteps = 0

        val outStream = context.contentResolver.openOutputStream(destinationUri)
            ?: throw IOException("تعذر فتح وجهة الحفظ")

        outStream.use { rawOut ->
            val bufferedOut = BufferedOutputStream(rawOut, 64 * 1024)
            bufferedOut.write(MAGIC)
            bufferedOut.write(salt)
            bufferedOut.write(baseIv)

            ChunkedAeadOutputStream(bufferedOut, key, baseIv, CHUNK_SIZE).use { encryptedOut ->
                ZipOutputStream(encryptedOut).use { zipOut ->
                    // 1. Write manifest.json
                    val manifestJson = buildManifestJson(conversations, notes)
                    zipOut.putNextEntry(ZipEntry("manifest.json"))
                    zipOut.write(manifestJson.toByteArray(Charsets.UTF_8))
                    zipOut.closeEntry()
                    completedSteps++
                    onProgress(completedSteps.toFloat() / totalSteps)

                    // 2. Stream each media file cleanly
                    val copyBuffer = ByteArray(64 * 1024)
                    for (fileName in mediaNames) {
                        val file = mediaStorage.getMediaFile(fileName) ?: continue
                        zipOut.putNextEntry(ZipEntry("media/$fileName"))
                        FileInputStream(file).use { fis ->
                            var read: Int
                            while (fis.read(copyBuffer).also { read = it } != -1) {
                                zipOut.write(copyBuffer, 0, read)
                            }
                        }
                        zipOut.closeEntry()
                        completedSteps++
                        onProgress(completedSteps.toFloat() / totalSteps)
                    }
                    zipOut.finish()
                }
            }
            bufferedOut.flush()
        }
    }

    suspend fun importEncryptedBackup(
        sourceUri: Uri,
        password: String
    ): BackupRestorePayload = withContext(Dispatchers.IO) {
        require(password.isNotEmpty()) { "أدخل كلمة مرور النسخة الاحتياطية" }

        val stagingDir = File(context.cacheDir, "restore_staging_${UUID.randomUUID()}").apply { mkdirs() }
        val canonicalStaging = stagingDir.canonicalFile

        try {
            val inputStream = context.contentResolver.openInputStream(sourceUri)
                ?: throw IOException("تعذر قراءة ملف النسخة الاحتياطية")

            var manifestText: String? = null
            val stagedMediaFiles = mutableListOf<Pair<String, File>>()

            inputStream.use { rawIn ->
                val bufferedIn = BufferedInputStream(rawIn, 64 * 1024)
                val dataIn = DataInputStream(bufferedIn)

                val magicBuf = ByteArray(MAGIC.size)
                dataIn.readFully(magicBuf)
                if (!magicBuf.contentEquals(MAGIC)) {
                    throw IOException("صيغة الملف غير صالحة")
                }
                val salt = ByteArray(SALT_LEN)
                val baseIv = ByteArray(IV_LEN)
                dataIn.readFully(salt)
                dataIn.readFully(baseIv)

                val key = deriveAesKey(password, salt)

                ZipInputStream(ChunkedAeadInputStream(bufferedIn, key, baseIv)).use { zipIn ->
                    val buffer = ByteArray(64 * 1024)
                    var entry: ZipEntry?
                    while (zipIn.nextEntry.also { entry = it } != null) {
                        val entryName = entry!!.name
                        if (entry!!.isDirectory) {
                            zipIn.closeEntry()
                            continue
                        }

                        // Strict path traversal validation
                        if (entryName.contains("..") || entryName.startsWith("/") || entryName.startsWith("\\")) {
                            throw SecurityException("مسار ملف غير آمن داخل النسخة")
                        }

                        if (entryName == "manifest.json") {
                            manifestText = zipIn.readBytes().toString(Charsets.UTF_8)
                        } else if (entryName.startsWith("media/")) {
                            val rawFileName = entryName.removePrefix("media/")
                            val safeName = File(rawFileName).name
                            if (safeName != rawFileName || safeName.isBlank()) {
                                throw SecurityException("اسم ملف غير صالح داخل النسخة")
                            }
                            val targetFile = File(canonicalStaging, safeName)
                            val canonicalTarget = targetFile.canonicalFile
                            if (!canonicalTarget.path.startsWith(canonicalStaging.path + File.separator)) {
                                throw SecurityException("مسار غير مصرح به")
                            }

                            FileOutputStream(canonicalTarget).use { fos ->
                                var read: Int
                                while (zipIn.read(buffer).also { read = it } != -1) {
                                    fos.write(buffer, 0, read)
                                }
                            }
                            stagedMediaFiles.add(safeName to canonicalTarget)
                        }
                        zipIn.closeEntry()
                    }
                }
            }

            val parsedManifest = manifestText ?: throw IOException("بيانات الفهرس مفقودة في النسخة")
            val payload = parseManifestJson(parsedManifest)

            // Move staged media files into permanent vault_media folder
            val canonicalMediaDir = mediaStorage.mediaDir.canonicalFile
            for ((fileName, stagedFile) in stagedMediaFiles) {
                val dest = File(canonicalMediaDir, fileName)
                if (!dest.canonicalFile.path.startsWith(canonicalMediaDir.path + File.separator)) {
                    throw SecurityException("مسار وجهة غير مصرح به")
                }
                if (!stagedFile.renameTo(dest)) {
                    stagedFile.inputStream().use { input ->
                        FileOutputStream(dest).use { output ->
                            input.copyTo(output, bufferSize = 64 * 1024)
                        }
                    }
                }
            }

            payload
        } finally {
            stagingDir.deleteRecursively()
        }
    }

    private fun buildManifestJson(
        conversations: List<ConversationEntity>,
        notes: List<NoteEntryEntity>
    ): String {
        val root = JSONObject()
        root.put("version", 1)
        root.put("exportedAt", System.currentTimeMillis())

        val convArr = JSONArray()
        for (c in conversations) {
            convArr.put(
                JSONObject().apply {
                    put("id", c.id)
                    put("title", c.title)
                    put("accentColorArgb", c.accentColorArgb)
                    put("isPinned", c.isPinned)
                    put("isArchived", c.isArchived)
                    put("createdAt", c.createdAt)
                    put("updatedAt", c.updatedAt)
                    put("lastPreview", c.lastPreview)
                    c.lastMediaType?.let { put("lastMediaType", it) }
                }
            )
        }
        root.put("conversations", convArr)

        val noteArr = JSONArray()
        for (n in notes) {
            noteArr.put(
                JSONObject().apply {
                    put("id", n.id)
                    put("conversationId", n.conversationId)
                    put("type", n.type)
                    put("text", n.text)
                    put("spansJson", n.spansJson)
                    n.mediaFileName?.let { put("mediaFileName", it) }
                    n.thumbnailFileName?.let { put("thumbnailFileName", it) }
                    n.mimeType?.let { put("mimeType", it) }
                    put("fileSizeBytes", n.fileSizeBytes)
                    put("durationMs", n.durationMs)
                    put("createdAt", n.createdAt)
                    put("updatedAt", n.updatedAt)
                }
            )
        }
        root.put("notes", noteArr)
        return root.toString()
    }

    private fun parseManifestJson(json: String): BackupRestorePayload {
        val root = JSONObject(json)
        val convArr = root.getJSONArray("conversations")
        val conversations = buildList(convArr.length()) {
            for (i in 0 until convArr.length()) {
                val obj = convArr.getJSONObject(i)
                add(
                    ConversationEntity(
                        id = obj.getString("id"),
                        title = obj.getString("title"),
                        accentColorArgb = obj.optLong("accentColorArgb", 0xFFD9A441),
                        isPinned = obj.optBoolean("isPinned", false),
                        isArchived = obj.optBoolean("isArchived", false),
                        createdAt = obj.optLong("createdAt", System.currentTimeMillis()),
                        updatedAt = obj.optLong("updatedAt", System.currentTimeMillis()),
                        lastPreview = obj.optString("lastPreview", ""),
                        lastMediaType = if (obj.has("lastMediaType") && !obj.isNull("lastMediaType")) {
                            obj.getString("lastMediaType")
                        } else null
                    )
                )
            }
        }

        val noteArr = root.getJSONArray("notes")
        val notes = buildList(noteArr.length()) {
            for (i in 0 until noteArr.length()) {
                val obj = noteArr.getJSONObject(i)
                add(
                    NoteEntryEntity(
                        id = obj.getString("id"),
                        conversationId = obj.getString("conversationId"),
                        type = obj.getString("type"),
                        text = obj.optString("text", ""),
                        spansJson = obj.optString("spansJson", "[]"),
                        mediaFileName = if (obj.has("mediaFileName") && !obj.isNull("mediaFileName")) {
                            File(obj.getString("mediaFileName")).name
                        } else null,
                        thumbnailFileName = if (obj.has("thumbnailFileName") && !obj.isNull("thumbnailFileName")) {
                            File(obj.getString("thumbnailFileName")).name
                        } else null,
                        mimeType = if (obj.has("mimeType") && !obj.isNull("mimeType")) {
                            obj.getString("mimeType")
                        } else null,
                        fileSizeBytes = obj.optLong("fileSizeBytes", 0L),
                        durationMs = obj.optLong("durationMs", 0L),
                        createdAt = obj.optLong("createdAt", System.currentTimeMillis()),
                        updatedAt = obj.optLong("updatedAt", System.currentTimeMillis())
                    )
                )
            }
        }
        return BackupRestorePayload(conversations = conversations, notes = notes)
    }

    private fun deriveAesKey(password: String, salt: ByteArray): SecretKeySpec {
        val chars = password.toCharArray()
        val spec = PBEKeySpec(chars, salt, PBKDF2_ITERS, 256)
        return try {
            val encoded = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                .generateSecret(spec).encoded
            SecretKeySpec(encoded, "AES")
        } finally {
            spec.clearPassword()
            chars.fill('\u0000')
        }
    }

    private class ChunkedAeadOutputStream(
        private val out: OutputStream,
        private val key: SecretKeySpec,
        private val baseIv: ByteArray,
        private val maxChunkBytes: Int
    ) : OutputStream() {
        private val dataOut = DataOutputStream(out)
        private val buffer = ByteArray(maxChunkBytes)
        private var count = 0
        private var chunkIndex = 0L
        private var closed = false

        override fun write(b: Int) {
            buffer[count++] = b.toByte()
            if (count == maxChunkBytes) flushChunk(isFinal = false)
        }

        override fun write(b: ByteArray, off: Int, len: Int) {
            var offset = off
            var remaining = len
            while (remaining > 0) {
                val space = maxChunkBytes - count
                val toCopy = minOf(space, remaining)
                System.arraycopy(b, offset, buffer, count, toCopy)
                count += toCopy
                offset += toCopy
                remaining -= toCopy
                if (count == maxChunkBytes) flushChunk(isFinal = false)
            }
        }

        private fun flushChunk(isFinal: Boolean) {
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, deriveChunkIv(baseIv, chunkIndex)))
            cipher.updateAAD(buildAad(chunkIndex, isFinal))
            val encrypted = cipher.doFinal(buffer, 0, count)
            dataOut.writeInt(encrypted.size)
            dataOut.write(encrypted)
            count = 0
            chunkIndex++
        }

        override fun close() {
            if (!closed) {
                closed = true
                flushChunk(isFinal = true)
                dataOut.writeInt(0) // End marker
                dataOut.flush()
                out.close()
            }
        }
    }

    private class ChunkedAeadInputStream(
        input: InputStream,
        private val key: SecretKeySpec,
        private val baseIv: ByteArray
    ) : FilterInputStream(input) {
        private val dataIn = DataInputStream(input)
        private var plainChunk: ByteArray = ByteArray(0)
        private var pos = 0
        private var chunkIndex = 0L
        private var eofReached = false

        override fun read(): Int {
            if (!ensureAvailable()) return -1
            return plainChunk[pos++].toInt() and 0xFF
        }

        override fun read(b: ByteArray, off: Int, len: Int): Int {
            if (len == 0) return 0
            if (!ensureAvailable()) return -1
            val available = plainChunk.size - pos
            val toRead = minOf(len, available)
            System.arraycopy(plainChunk, pos, b, off, toRead)
            pos += toRead
            return toRead
        }

        private fun ensureAvailable(): Boolean {
            while (pos >= plainChunk.size) {
                if (eofReached) return false
                val cipherLen = try {
                    dataIn.readInt()
                } catch (_: EOFException) {
                    throw IOException("النسخة الاحتياطية غير مكتملة")
                }
                if (cipherLen == 0) {
                    eofReached = true
                    return false
                }
                if (cipherLen < 0 || cipherLen > CHUNK_SIZE + 1024) {
                    throw IOException("بيانات تالفة في النسخة")
                }
                val cipherBytes = ByteArray(cipherLen)
                dataIn.readFully(cipherBytes)

                // Peek next int? Better: try final=false unless it's the last chunk.
                // Since DataInputStream supports mark? BufferedInputStream supports mark!
                // Actually let's check if next int is 0 using mark(4) on BufferedInputStream.
                dataIn.mark(4)
                val nextMarker = try {
                    dataIn.readInt()
                } catch (_: EOFException) {
                    throw IOException("النسخة الاحتياطية مبتورة")
                }
                dataIn.reset()
                val isFinal = (nextMarker == 0)

                val cipher = Cipher.getInstance("AES/GCM/NoPadding")
                cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, deriveChunkIv(baseIv, chunkIndex)))
                cipher.updateAAD(buildAad(chunkIndex, isFinal))
                plainChunk = cipher.doFinal(cipherBytes)
                pos = 0
                chunkIndex++
            }
            return true
        }
    }
}

private fun deriveChunkIv(baseIv: ByteArray, chunkIndex: Long): ByteArray {
    val iv = baseIv.copyOf()
    val idxBytes = ByteBuffer.allocate(8).putLong(chunkIndex).array()
    for (i in 0 until 8) {
        iv[iv.size - 8 + i] = (iv[iv.size - 8 + i].toInt() xor idxBytes[i].toInt()).toByte()
    }
    return iv
}

private fun buildAad(chunkIndex: Long, isFinal: Boolean): ByteArray {
    return ByteBuffer.allocate(9)
        .putLong(chunkIndex)
        .put(if (isFinal) 1.toByte() else 0.toByte())
        .array()
}
