package dev.lumen.core.workspace

import java.io.File
import java.io.IOException
import java.nio.ByteBuffer
import java.nio.charset.CharacterCodingException
import java.nio.file.Files
import java.nio.file.StandardCopyOption

/** Decoded file plus what is needed to write it back without altering its encoding. */
enum class LineEnding { LF, CRLF }

data class TextSnapshot(
    val text: String,
    val hasBom: Boolean,
    val lastModified: Long,
    val lineEnding: LineEnding = LineEnding.LF,
)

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
        val body = text.removePrefix(BOM)
        // CodeMirror edits normalized LF text. Mixed files use their majority convention on save.
        val crlf = Regex("\\r\\n").findAll(body).count()
        val bareLf = Regex("(?<!\\r)\\n").findAll(body).count()
        val lineEnding = if (crlf > bareLf) LineEnding.CRLF else LineEnding.LF
        return TextSnapshot(body.replace("\r\n", "\n").replace("\r", "\n"), text.startsWith(BOM), modified, lineEnding)
    }

    /**
     * Writes through a temporary file so a crash never leaves a truncated source file.
     *
     * @return the new modification time.
     */
    fun write(file: File, text: String, hasBom: Boolean, lineEnding: LineEnding = LineEnding.LF): Long {
        val real = file.canonicalFile // keep symlinks pointing where they did
        val temp = File.createTempFile(".lumen", ".tmp", real.parentFile)
        try {
            val normalized = text.replace("\r\n", "\n").replace("\r", "\n")
            val serialized = if (lineEnding == LineEnding.CRLF) normalized.replace("\n", "\r\n") else normalized
            temp.writeText(if (hasBom) BOM + serialized else serialized)
            if (real.canExecute()) temp.setExecutable(true)
            Files.move(temp.toPath(), real.toPath(), StandardCopyOption.REPLACE_EXISTING)
        } finally {
            temp.delete()
        }
        return real.lastModified()
    }
}
