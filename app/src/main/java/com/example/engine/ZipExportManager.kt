package com.example.engine

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.OutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

object ZipExportManager {

    suspend fun createZip(
        outputStream: OutputStream,
        filesToZip: List<Pair<String, File>>,
        onProgress: (Int) -> Unit
    ) = withContext(Dispatchers.IO) {
        ZipOutputStream(outputStream).use { zos ->
            zos.setLevel(ZipOutputStream.STORED) // Use stored for faster, we can also use DEFLATED. Let's use DEFLATED for smaller output.
            zos.setLevel(java.util.zip.Deflater.DEFAULT_COMPRESSION)
            
            val totalSize = filesToZip.sumOf { it.second.length() }
            var written = 0L

            filesToZip.forEach { (name, file) ->
                if (!isActive) return@withContext
                
                val entry = ZipEntry(name)
                zos.putNextEntry(entry)

                FileInputStream(file).use { fis ->
                    val buffer = ByteArray(8192)
                    var read: Int
                    while (fis.read(buffer).also { read = it } != -1) {
                        if (!isActive) return@withContext
                        zos.write(buffer, 0, read)
                        written += read
                        if (totalSize > 0) {
                            onProgress(((written.toDouble() / totalSize) * 100).toInt())
                        }
                    }
                }
                zos.closeEntry()
            }
        }
    }
}
