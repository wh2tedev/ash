// SPDX-License-Identifier: Apache-2.0
// Copyright 2026 wh2tedev

package dev.ash.core.workspace

import java.io.File
import java.io.IOException
import java.nio.ByteBuffer
import java.nio.charset.CharacterCodingException
import java.nio.file.Files
import java.nio.file.StandardCopyOption

/** Decoded file plus what is needed to write it back without altering its encoding. */
data class TextSnapshot(val text: String, val hasBom: Boolean, val lastModified: Long)

/** Safe UTF-8 reading and writing. Refuses anything it could corrupt. */
object TextFiles {
    private const val MAX_BYTES = 4L * 1024 * 1024
    private const val BOM = "\uFEFF"

    fun read(file: File): TextSnapshot {
        if (file.length() > MAX_BYTES) throw IOException("File is larger than 4 MB")
        val modified = file.lastModified()
        val bytes = file.readBytes()
        if (bytes.any { it == 0.toByte() }) throw IOException("Binary files cannot be edited")
        val text = try {
            Charsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(bytes)).toString()
        } catch (_: CharacterCodingException) {
            throw IOException("File is not valid UTF-8")
        }
        return TextSnapshot(text.removePrefix(BOM), text.startsWith(BOM), modified)
    }

    /**
     * Writes through a temporary file so a crash never leaves a truncated source file.
     *
     * @return the new modification time.
     */
    fun write(file: File, text: String, hasBom: Boolean): Long {
        val real = file.canonicalFile // keep symlinks pointing where they did
        val temp = File.createTempFile(".ash", ".tmp", real.parentFile)
        try {
            temp.writeText(if (hasBom) BOM + text else text)
            if (real.canExecute()) temp.setExecutable(true)
            Files.move(temp.toPath(), real.toPath(), StandardCopyOption.REPLACE_EXISTING)
        } finally {
            temp.delete()
        }
        return real.lastModified()
    }
}
