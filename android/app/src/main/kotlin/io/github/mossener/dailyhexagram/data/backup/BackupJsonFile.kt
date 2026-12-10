package io.github.mossener.dailyhexagram.data.backup

import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream

/** JSON import and export share the same limit on the actual UTF-8 file bytes. */
internal object BackupJsonFile {
    const val MAX_BYTES = 10 * 1024 * 1024

    private fun checkSize(count: Int) {
        if (count > MAX_BYTES) {
            throw BackupValidationException("备份超过可恢复的上限（10 MiB）")
        }
    }

    fun prepare(json: String): ByteArray {
        // UTF-8 uses at least as many bytes as there are UTF-16 code units.
        checkSize(json.length)
        return json.toByteArray(Charsets.UTF_8).also { checkSize(it.size) }
    }

    fun read(input: InputStream): String {
        val buffer = ByteArray(8192)
        val out = ByteArrayOutputStream()
        while (true) {
            val count = input.read(buffer)
            if (count == -1) break
            checkSize(out.size() + count)
            out.write(buffer, 0, count)
        }
        return out.toString(Charsets.UTF_8.name())
    }

    /** Some document providers allow picking an existing file. Never replace its contents. */
    fun writeNew(bytes: ByteArray, openForRead: () -> InputStream?, openForWrite: () -> OutputStream?) {
        checkSize(bytes.size)
        val isEmpty = openForRead()?.use { it.read() == -1 }
            ?: throw IOException("无法确认目标文件为空，请选择新文件")
        if (!isEmpty) throw IOException("目标文件已有内容，请另存为新文件；已有文件未更改")
        val output = openForWrite() ?: throw IOException("无法打开写入目标")
        output.use { it.write(bytes) }
    }
}
