package com.pracely.android.feature.settings

import android.content.Context
import android.net.Uri
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import javax.inject.Inject

/** The picked file is bigger than any real backup; reading it could exhaust memory. */
class BackupTooLargeException : IOException("This file is too large to be a Pracely backup.")

/**
 * Reads and writes the backup file the user picked. Calls block, so keep them off
 * the main thread. Every problem throws, including a write that never reached the file.
 */
class BackupFiles @Inject constructor(
    @ApplicationContext private val context: Context,
) {

    fun write(uri: Uri, json: String) {
        val bytes = json.encodeToByteArray()
        // "t" clears an existing file first, so a longer old backup leaves no tail behind.
        val output = context.contentResolver.openOutputStream(uri, "wt")
            ?: throw IOException("Couldn't open destination")
        output.use { it.write(bytes) }

        val saved = open(uri).use { it.readAtMost(bytes.size + 1) }
        if (!saved.contentEquals(bytes)) throw IOException("The saved backup doesn't match")
    }

    fun read(uri: Uri): String {
        val bytes = open(uri).use { it.readAtMost(MAX_IMPORT_BYTES + 1) }
        if (bytes.size > MAX_IMPORT_BYTES) throw BackupTooLargeException()
        return bytes.decodeToString()
    }

    private fun open(uri: Uri): InputStream =
        context.contentResolver.openInputStream(uri) ?: throw IOException("Couldn't open file")

    private fun InputStream.readAtMost(limit: Int): ByteArray {
        val out = ByteArrayOutputStream()
        val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
        while (out.size() < limit) {
            val count = read(buffer, 0, minOf(buffer.size, limit - out.size()))
            if (count < 0) break
            out.write(buffer, 0, count)
        }
        return out.toByteArray()
    }

    companion object {
        /** Room for thousands of packages with full scan histories. */
        const val MAX_IMPORT_BYTES = 20 * 1024 * 1024
    }
}
