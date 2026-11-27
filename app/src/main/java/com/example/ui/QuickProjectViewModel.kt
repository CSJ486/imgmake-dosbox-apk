package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.engine.AutoexecBatGenerator
import com.example.engine.DiskImageBuilder
import com.example.engine.DiskValidator
import com.example.engine.FsSpec
import com.example.engine.ImgSpec
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.OutputStream
import java.util.zip.Deflater
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

enum class QuickDiskSizeOption(
    val id: String,
    val label: String,
    val subtitle: String,
    val cylinders: Int,
    val heads: Int,
    val sectors: Int,
    val mdesc: Int,
    val rootEntries: Int,
    val spc: Int,
    val defaultDrive: String
) {
    FLOPPY_360K(
        id = "fd_360",
        label = "360 KB",
        subtitle = "5.25\" DD Floppy (40C × 2H × 9S)",
        cylinders = 40,
        heads = 2,
        sectors = 9,
        mdesc = 0xFD,
        rootEntries = 112,
        spc = 2,
        defaultDrive = "A"
    ),
    FLOPPY_720K(
        id = "fd_720",
        label = "720 KB",
        subtitle = "3.5\" DD Floppy (80C × 2H × 9S)",
        cylinders = 80,
        heads = 2,
        sectors = 9,
        mdesc = 0xF9,
        rootEntries = 112,
        spc = 2,
        defaultDrive = "A"
    ),
    FLOPPY_1200K(
        id = "fd_1200",
        label = "1.2 MB",
        subtitle = "5.25\" HD Floppy (80C × 2H × 15S)",
        cylinders = 80,
        heads = 2,
        sectors = 15,
        mdesc = 0xF9,
        rootEntries = 224,
        spc = 1,
        defaultDrive = "A"
    ),
    FLOPPY_144M(
        id = "fd_1440",
        label = "1.44 MB",
        subtitle = "3.5\" HD Floppy (80C × 2H × 18S)",
        cylinders = 80,
        heads = 2,
        sectors = 18,
        mdesc = 0xF0,
        rootEntries = 224,
        spc = 1,
        defaultDrive = "A"
    ),
    FLOPPY_288M(
        id = "fd_2880",
        label = "2.88 MB",
        subtitle = "3.5\" ED Floppy (80C × 2H × 36S)",
        cylinders = 80,
        heads = 2,
        sectors = 36,
        mdesc = 0xF0,
        rootEntries = 512,
        spc = 2,
        defaultDrive = "A"
    ),
    CUSTOM(
        id = "hd",
        label = "Custom Size",
        subtitle = "Custom HDD MiB or C/H/S geometry",
        cylinders = 100,
        heads = 16,
        sectors = 63,
        mdesc = 0xF8,
        rootEntries = 512,
        spc = 4,
        defaultDrive = "C"
    )
}

data class QuickProjectState(
    val selectedOption: QuickDiskSizeOption = QuickDiskSizeOption.FLOPPY_144M,
    val customSizeMiB: String = "32",
    val customChsC: String = "",
    val customChsH: String = "",
    val customChsS: String = "",
    val useCustomChs: Boolean = false,
    val imageFilename: String = "PROJECT.IMG",
    val zipFilename: String = "DOSBOX_PROJECT.ZIP",
    val volumeLabel: String = "DOSDISK",
    val imageDirectoryPath: String = ".\\disks",
    val hostProjectPath: String = "C:\\DOSGAMES\\PROJECT",
    val mountDrive: String = "A",
    val hostProjectDrive: String = "C",
    val launchCommand: String = "",
    val readOnly: Boolean = false,
    val autoSwitchDrive: Boolean = true,
    val autoexecPreview: String = "",
    val validationError: String? = null,
    val isBundling: Boolean = false,
    val progressPercent: Int = 0,
    val progressMessage: String = "",
    val statusMessage: String? = null,
    val error: String? = null
)

class QuickProjectViewModel : ViewModel() {

    private val _state = MutableStateFlow(recomputeDerived(QuickProjectState()))
    val state: StateFlow<QuickProjectState> = _state.asStateFlow()

    fun selectDiskSizeOption(option: QuickDiskSizeOption) {
        updateState { current ->
            current.copy(
                selectedOption = option,
                mountDrive = option.defaultDrive,
                statusMessage = null
            )
        }
    }

    fun updateState(transform: (QuickProjectState) -> QuickProjectState) {
        _state.update { current ->
            recomputeDerived(transform(current))
        }
    }

    private fun recomputeDerived(raw: QuickProjectState): QuickProjectState {
        val validationMsg = validateState(raw)
        val previewSpec = runCatching { buildImgSpec(raw) }.getOrNull()
        val preview = AutoexecBatGenerator.generateAutoexecBat(
            imageFilename = normalizedImageFilename(raw.imageFilename),
            imageDirectoryPath = raw.imageDirectoryPath,
            mountDrive = raw.mountDrive,
            hostProjectPath = raw.hostProjectPath,
            hostProjectDrive = raw.hostProjectDrive,
            launchCommand = raw.launchCommand,
            spec = previewSpec,
            readOnly = raw.readOnly,
            autoSwitchDrive = raw.autoSwitchDrive
        )
        return raw.copy(
            validationError = validationMsg,
            autoexecPreview = preview
        )
    }

    private fun normalizedImageFilename(name: String): String {
        val trimmed = name.trim().ifEmpty { "PROJECT.IMG" }
        return if (trimmed.endsWith(".IMG", ignoreCase = true)) trimmed else "$trimmed.IMG"
    }

    private fun validateState(s: QuickProjectState): String? {
        val imgName = normalizedImageFilename(s.imageFilename)
        val result = DiskValidator.validate(
            diskType = s.selectedOption.id,
            customSizeMiB = if (s.selectedOption == QuickDiskSizeOption.CUSTOM && !s.useCustomChs) s.customSizeMiB else "",
            customChsC = if (s.selectedOption == QuickDiskSizeOption.CUSTOM && s.useCustomChs) s.customChsC else "",
            customChsH = if (s.selectedOption == QuickDiskSizeOption.CUSTOM && s.useCustomChs) s.customChsH else "",
            customChsS = if (s.selectedOption == QuickDiskSizeOption.CUSTOM && s.useCustomChs) s.customChsS else "",
            noFs = false,
            filesystem = "Auto",
            spc = "Auto",
            fatCopies = "2",
            rootDirEntries = "Auto",
            customRootDir = "",
            dosBoxDevice = s.mountDrive.uppercase().ifEmpty { "A" },
            volumeLabel = s.volumeLabel,
            imgFilename = imgName,
            batFilename = "autoexec.bat",
            zipFilename = s.zipFilename.trim().ifEmpty { "DOSBOX_PROJECT.ZIP" }.let {
                if (it.endsWith(".ZIP", ignoreCase = true)) it else "$it.ZIP"
            }
        )
        return if (result.isValid) null else result.errors.first().message
    }

    fun buildImgSpec(s: QuickProjectState = state.value): ImgSpec {
        val option = s.selectedOption
        var c = option.cylinders
        var h = option.heads
        var sct = option.sectors
        val mdesc = option.mdesc
        val rtent = option.rootEntries

        if (option == QuickDiskSizeOption.CUSTOM) {
            if (!s.useCustomChs) {
                val sizeMiB = s.customSizeMiB.toIntOrNull()
                    ?: throw IllegalArgumentException("Enter a valid custom disk size in MiB (1–2048).")
                if (sizeMiB !in 1..2048) {
                    throw IllegalArgumentException("Custom size must be between 1 and 2048 MiB.")
                }
                val targetChs = sizeMiB * 2048L
                h = 2
                while (h * 63L * 1023L < targetChs) { h = h shl 1 }
                if (h > 65) h = 65
                sct = 8
                while (h * sct * 1023L < targetChs) { sct = sct shl 1 }
                if (sct > 63) sct = 63
                c = (targetChs / (h * sct)).toInt().coerceIn(1, 1023)
            } else {
                c = s.customChsC.toIntOrNull()
                    ?: throw IllegalArgumentException("Enter valid cylinders (1–1024).")
                h = s.customChsH.toIntOrNull()
                    ?: throw IllegalArgumentException("Enter valid heads (1–255).")
                sct = s.customChsS.toIntOrNull()
                    ?: throw IllegalArgumentException("Enter valid sectors per track (1–63).")
            }
        }

        val chs = c.toLong() * h * sct
        val voff = if (mdesc == 0xF8) sct.toLong() else 0L
        val vsize = (chs - voff).coerceAtLeast(1L)
        val type = if (vsize >= 24576L) 16 else 12

        var spc = if (option == QuickDiskSizeOption.CUSTOM) {
            when {
                chs >= 1048576L -> 4
                chs >= 131072L -> 2
                else -> 1
            }
        } else {
            option.spc
        }

        val maxClusters = if (type == 12) 0x0FF6L else 0xFFF6L
        while (vsize >= spc * (maxClusters - 2L) && spc < 128) {
            spc = spc shl 1
        }

        val fatsize = if (type == 12) {
            ((vsize / spc + 1L) * 3L / 2L + 511L) / 512L
        } else {
            (vsize / spc * 2L + 511L) / 512L
        }

        return ImgSpec(
            cylinders = c,
            heads = h,
            sectors = sct,
            fs = FsSpec(
                type = type,
                spc = spc,
                rtent = rtent,
                mdesc = mdesc,
                fatnum = 2,
                fatsize = fatsize,
                voff = voff,
                vsize = vsize,
                vlabel = s.volumeLabel.ifBlank { "NO NAME" }
            ),
            noFs = false
        )
    }

    /**
     * Generates the .img and autoexec.bat files and bundles them directly via ZipOutputStream
     * into the provided OutputStream.
     */
    fun createProjectZip(outputStream: OutputStream, cacheDir: File) {
        val current = state.value
        if (current.validationError != null) {
            updateState { it.copy(error = current.validationError) }
            return
        }

        viewModelScope.launch {
            bundleProjectToZip(outputStream, cacheDir, current)
        }
    }

    suspend fun bundleProjectToZip(
        outputStream: OutputStream,
        cacheDir: File,
        snapshot: QuickProjectState = state.value
    ) {
        val imgName = normalizedImageFilename(snapshot.imageFilename)
        val imgFile = File(cacheDir, "quick_${System.currentTimeMillis()}_$imgName")
        val batFile = File(cacheDir, "quick_${System.currentTimeMillis()}_autoexec.bat")

        _state.update {
            it.copy(
                isBundling = true,
                progressPercent = 10,
                progressMessage = "Building $imgName...",
                statusMessage = null,
                error = null
            )
        }

        try {
            val spec = buildImgSpec(snapshot)
            DiskImageBuilder.createDiskImage(spec, imgFile) { pct ->
                _state.update { it.copy(progressPercent = (pct * 0.5f).toInt().coerceIn(10, 50)) }
            }

            _state.update {
                it.copy(
                    progressPercent = 60,
                    progressMessage = "Generating autoexec.bat..."
                )
            }

            val batContent = AutoexecBatGenerator.generateAutoexecBat(
                imageFilename = imgName,
                imageDirectoryPath = snapshot.imageDirectoryPath,
                mountDrive = snapshot.mountDrive,
                hostProjectPath = snapshot.hostProjectPath,
                hostProjectDrive = snapshot.hostProjectDrive,
                launchCommand = snapshot.launchCommand,
                spec = spec,
                readOnly = snapshot.readOnly,
                autoSwitchDrive = snapshot.autoSwitchDrive
            )
            withContext(Dispatchers.IO) {
                batFile.parentFile?.mkdirs()
                batFile.writeText(batContent, Charsets.US_ASCII)
            }

            _state.update {
                it.copy(
                    progressPercent = 70,
                    progressMessage = "Bundling ZIP archive..."
                )
            }

            bundleFilesWithZipOutputStream(
                outputStream = outputStream,
                entries = listOf(
                    imgName to imgFile,
                    "autoexec.bat" to batFile
                )
            ) { pct ->
                _state.update { it.copy(progressPercent = 70 + (pct * 0.3f).toInt()) }
            }

            _state.update {
                it.copy(
                    isBundling = false,
                    progressPercent = 100,
                    progressMessage = "Complete",
                    statusMessage = "Bundled $imgName and autoexec.bat into ${snapshot.zipFilename}."
                )
            }
        } catch (e: Exception) {
            _state.update {
                it.copy(
                    isBundling = false,
                    progressPercent = 0,
                    progressMessage = "",
                    error = e.message ?: "Failed to create ZIP archive"
                )
            }
        } finally {
            imgFile.delete()
            batFile.delete()
        }
    }

    internal suspend fun bundleFilesWithZipOutputStream(
        outputStream: OutputStream,
        entries: List<Pair<String, File>>,
        onProgress: (Int) -> Unit
    ) = withContext(Dispatchers.IO) {
        val totalBytes = entries.sumOf { it.second.length() }.coerceAtLeast(1L)
        var bytesWritten = 0L

        ZipOutputStream(outputStream).use { zipOut ->
            zipOut.setLevel(Deflater.DEFAULT_COMPRESSION)
            val buffer = ByteArray(8192)

            for ((entryName, sourceFile) in entries) {
                if (!isActive) return@withContext
                zipOut.putNextEntry(ZipEntry(entryName))
                FileInputStream(sourceFile).use { input ->
                    var read: Int
                    while (input.read(buffer).also { read = it } != -1) {
                        if (!isActive) return@withContext
                        zipOut.write(buffer, 0, read)
                        bytesWritten += read
                        onProgress(((bytesWritten.toDouble() / totalBytes) * 100).toInt().coerceIn(0, 100))
                    }
                }
                zipOut.closeEntry()
            }
            zipOut.finish()
        }
    }
}
