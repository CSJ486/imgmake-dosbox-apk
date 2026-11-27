package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppDatabase
import com.example.data.ProfileEntity
import com.example.engine.DiskImageBuilder
import com.example.engine.DiskTemplates
import com.example.engine.DiskValidator
import com.example.engine.DosBoxBatGenerator
import com.example.engine.FsSpec
import com.example.engine.ImgSpec
import com.example.engine.ValidationResult
import com.example.engine.ZipExportManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import java.io.OutputStream

data class ImgMakeState(
    val imgFilename: String = "IMGMAKE.IMG",
    val batFilename: String = "IMGMAKE.BAT",
    val zipFilename: String = "IMGMAKE.ZIP",
    
    val selectedTemplate: String = "MS-DOS 3.x",
    val selectedQuickPreset: String = "",
    val diskType: String = "fd_720",
    
    val customSizeMiB: String = "",
    val customChsC: String = "",
    val customChsH: String = "",
    val customChsS: String = "",
    
    val volumeLabel: String = "MSDOS3",
    val filesystem: String = "FAT12", // Auto, FAT12, FAT16
    val spc: String = "2", // Auto, 1, 2, 4, 8, 16, 32, 64, 128
    val fatCopies: String = "2",
    val rootDirEntries: String = "112", // Auto, 56, 112, 224, 512, 1024, Custom
    val customRootDir: String = "112",
    
    val noFs: Boolean = false,
    val dosBoxDevice: String = "A", // A, B, C, etc or 2, 3
    
    // BAT Editor
    val batDiskFilename: String = "DISK.IMG",
    val batDevice: String = "C",
    val batChsC: String = "",
    val batChsH: String = "",
    val batChsS: String = "",
    val batReadOnly: Boolean = false,
    val batExtraCommands: String = "",
    
    // Export
    val exportImg: Boolean = true,
    val exportBat: Boolean = true,
    val exportTxt: Boolean = true,
    
    // Progress
    val isProcessing: Boolean = false,
    val progressMessage: String = "",
    val progressPercent: Int = 0,
    val error: String? = null,

    // Real-time Validation Result
    val validation: ValidationResult = ValidationResult(isValid = true)
)

class ImgMakeViewModel(application: Application) : AndroidViewModel(application) {

    private val _state = MutableStateFlow(
        run {
            val initial = ImgMakeState()
            val vResult = runValidation(initial)
            initial.copy(validation = vResult)
        }
    )
    val state: StateFlow<ImgMakeState> = _state.asStateFlow()

    private val profileDao = AppDatabase.getDatabase(application).profileDao()
    val profiles = profileDao.getAllProfiles()

    companion object {
        fun runValidation(s: ImgMakeState): ValidationResult {
            return DiskValidator.validate(
                diskType = s.diskType,
                customSizeMiB = s.customSizeMiB,
                customChsC = s.customChsC,
                customChsH = s.customChsH,
                customChsS = s.customChsS,
                noFs = s.noFs,
                filesystem = s.filesystem,
                spc = s.spc,
                fatCopies = s.fatCopies,
                rootDirEntries = s.rootDirEntries,
                customRootDir = s.customRootDir,
                dosBoxDevice = s.dosBoxDevice,
                volumeLabel = s.volumeLabel,
                imgFilename = s.imgFilename,
                batFilename = s.batFilename,
                zipFilename = s.zipFilename
            )
        }
    }

    fun updateState(update: (ImgMakeState) -> ImgMakeState) {
        _state.update { current ->
            val updated = update(current)
            val vResult = runValidation(updated)
            updated.copy(validation = vResult)
        }
    }

    fun applyTemplate(templateName: String) {
        val template = DiskTemplates.getTemplateByName(templateName)
        if (template != null) {
            updateState {
                it.copy(
                    selectedTemplate = template.name,
                    selectedQuickPreset = "",
                    diskType = template.diskType,
                    filesystem = template.filesystem,
                    volumeLabel = template.volumeLabel,
                    spc = template.spc,
                    fatCopies = template.fatCopies,
                    rootDirEntries = template.rootDirEntries,
                    customRootDir = template.rootDirEntries,
                    noFs = template.noFs,
                    dosBoxDevice = template.dosBoxDevice,
                    customSizeMiB = "",
                    customChsC = "",
                    customChsH = "",
                    customChsS = ""
                )
            }
        }
    }

    fun applyQuickPreset(presetName: String) {
        val qp = DiskTemplates.getQuickPresetByName(presetName)
        if (qp != null) {
            updateState {
                it.copy(
                    selectedQuickPreset = qp.name,
                    diskType = qp.diskType,
                    filesystem = qp.filesystem,
                    volumeLabel = qp.volumeLabel,
                    spc = qp.spc,
                    fatCopies = qp.fatCopies,
                    rootDirEntries = qp.rootDirEntries,
                    customRootDir = qp.rootDirEntries,
                    noFs = qp.noFs,
                    dosBoxDevice = qp.dosBoxDevice,
                    customSizeMiB = "",
                    customChsC = "",
                    customChsH = "",
                    customChsS = ""
                )
            }
        }
    }

    fun saveProfile(name: String) {
        viewModelScope.launch {
            val s = state.value
            val entity = ProfileEntity(
                name = name,
                imgFilename = s.imgFilename,
                batFilename = s.batFilename,
                zipFilename = s.zipFilename,
                templateId = s.selectedTemplate,
                diskTypeId = s.diskType,
                customSizeMiB = s.customSizeMiB.toIntOrNull() ?: -1,
                customCylinders = s.customChsC.toIntOrNull() ?: -1,
                customHeads = s.customChsH.toIntOrNull() ?: -1,
                customSectors = s.customChsS.toIntOrNull() ?: -1,
                volumeLabel = s.volumeLabel,
                filesystem = when (s.filesystem) { "FAT12" -> 12; "FAT16" -> 16; else -> 0 },
                spc = s.spc.toIntOrNull() ?: 0,
                fatCopies = s.fatCopies.toIntOrNull() ?: 2,
                rootDirEntries = if (s.rootDirEntries == "Custom") s.customRootDir.toIntOrNull() ?: 0 else s.rootDirEntries.toIntOrNull() ?: 0,
                noFs = s.noFs,
                dosBoxDevice = s.dosBoxDevice,
                exportImg = s.exportImg,
                exportBat = s.exportBat,
                exportTxt = s.exportTxt,
                batEditorText = s.batExtraCommands
            )
            profileDao.saveProfile(entity)
        }
    }

    fun loadProfile(profile: ProfileEntity) {
        updateState {
            val rootEntriesStr = if (profile.rootDirEntries > 0) profile.rootDirEntries.toString() else "Auto"
            it.copy(
                imgFilename = profile.imgFilename,
                batFilename = profile.batFilename,
                zipFilename = profile.zipFilename,
                selectedTemplate = profile.templateId,
                diskType = profile.diskTypeId,
                customSizeMiB = if (profile.customSizeMiB > 0) profile.customSizeMiB.toString() else "",
                customChsC = if (profile.customCylinders > 0) profile.customCylinders.toString() else "",
                customChsH = if (profile.customHeads > 0) profile.customHeads.toString() else "",
                customChsS = if (profile.customSectors > 0) profile.customSectors.toString() else "",
                volumeLabel = profile.volumeLabel,
                filesystem = when (profile.filesystem) { 12 -> "FAT12"; 16 -> "FAT16"; else -> "Auto" },
                spc = if (profile.spc > 0) profile.spc.toString() else "Auto",
                fatCopies = profile.fatCopies.toString(),
                customRootDir = if (profile.rootDirEntries > 0) profile.rootDirEntries.toString() else "512",
                rootDirEntries = rootEntriesStr,
                noFs = profile.noFs,
                dosBoxDevice = profile.dosBoxDevice,
                exportImg = profile.exportImg,
                exportBat = profile.exportBat,
                exportTxt = profile.exportTxt,
                batExtraCommands = profile.batEditorText
            )
        }
    }

    fun buildImgSpec(): ImgSpec {
        val s = state.value
        val validation = s.validation
        if (!validation.isValid) {
            throw IllegalArgumentException("Invalid configuration: " + validation.errors.first().message)
        }

        var c = 0; var h = 0; var sct = 0; var mdesc = 0xF8; var rtent = 512
        when (s.diskType) {
            "fd_160" -> { mdesc = 0xFE; rtent = 56; c = 40; h = 1; sct = 8 }
            "fd_180" -> { mdesc = 0xFC; rtent = 56; c = 40; h = 1; sct = 9 }
            "fd_200" -> { mdesc = 0xFC; rtent = 56; c = 40; h = 1; sct = 10 }
            "fd_320" -> { mdesc = 0xFF; rtent = 112; c = 40; h = 2; sct = 8 }
            "fd_360" -> { mdesc = 0xFD; rtent = 112; c = 40; h = 2; sct = 9 }
            "fd_400" -> { mdesc = 0xFD; rtent = 112; c = 40; h = 2; sct = 10 }
            "fd_720" -> { mdesc = 0xF9; rtent = 112; c = 80; h = 2; sct = 9 }
            "fd_1200" -> { mdesc = 0xF9; rtent = 224; c = 80; h = 2; sct = 15 }
            "fd_1440" -> { mdesc = 0xF0; rtent = 224; c = 80; h = 2; sct = 18 }
            "fd_2880" -> { mdesc = 0xF0; rtent = 512; c = 80; h = 2; sct = 36 }
            "hd_250" -> { c = 489; h = 16; sct = 63 }
            "hd_520" -> { c = 1023; h = 16; sct = 63 }
            "hd_1gig" -> { c = 1023; h = 32; sct = 63 }
            "hd_2gig" -> { c = 1023; h = 64; sct = 63 }
            "hd_st251" -> { c = 820; h = 6; sct = 17 }
            "hd_st225" -> { c = 615; h = 4; sct = 17 }
            "hd" -> {
                val size = s.customSizeMiB.toIntOrNull() ?: -1
                if (size > 0) {
                    val targetChs = size * 2048L
                    h = 2
                    while (h * 63L * 1023L < targetChs) { h = h shl 1 }
                    if (h > 65) h = 65
                    sct = 8
                    while (h * sct * 1023L < targetChs) { sct = sct shl 1 }
                    if (sct > 63) sct = 63
                    c = (targetChs / (h * sct)).toInt()
                    if (c > 1023) c = 1023
                } else {
                    c = s.customChsC.toIntOrNull() ?: 100
                    h = s.customChsH.toIntOrNull() ?: 16
                    sct = s.customChsS.toIntOrNull() ?: 63
                }
            }
        }

        if (s.noFs) {
            return ImgSpec(cylinders = c, heads = h, sectors = sct, fs = null, noFs = true)
        }

        if (s.rootDirEntries != "Auto") {
            val custom = if (s.rootDirEntries == "Custom") s.customRootDir.toIntOrNull() else s.rootDirEntries.toIntOrNull()
            if (custom != null && custom > 0) {
                rtent = custom
            }
        }

        val chs = c.toLong() * h * sct
        val voff = if (mdesc == 0xF8) sct.toLong() else 0L
        val vsize = chs - voff
        
        var type = when (s.filesystem) {
            "FAT12" -> 12
            "FAT16" -> 16
            else -> if (vsize >= 24576L) 16 else 12
        }
        
        var spc = s.spc.toIntOrNull() ?: -1
        if (spc < 0) {
            if (chs >= 1048576L) spc = 4
            else if (chs >= 131072L) spc = 2
            else spc = 1

            val maxClusters = if (type == 12) 0x0FF6L else 0xFFF6L
            while (vsize >= spc * (maxClusters - 2L) && spc < 128) {
                spc = spc shl 1
            }
        }
        
        val fatsize = if (type == 12) {
            ((vsize / spc + 1L) * 3L / 2L + 511L) / 512L
        } else {
            (vsize / spc * 2L + 511L) / 512L
        }
        
        val fatnum = s.fatCopies.toIntOrNull() ?: 2

        val fsSpec = FsSpec(
            type = type,
            spc = spc,
            rtent = rtent,
            mdesc = mdesc,
            fatnum = fatnum,
            fatsize = fatsize,
            voff = voff,
            vsize = vsize,
            vlabel = s.volumeLabel
        )
        return ImgSpec(cylinders = c, heads = h, sectors = sct, fs = fsSpec, noFs = false)
    }

    fun exportToZip(outputStream: OutputStream, cacheDir: File) {
        val s = state.value
        val validation = s.validation
        if (!validation.isValid) {
            val errorSummary = "Validation Error:\n" + validation.errors.joinToString("\n") { "• " + it.message }
            updateState { it.copy(error = errorSummary) }
            return
        }

        updateState { it.copy(isProcessing = true, progressMessage = "Initializing...", progressPercent = 0, error = null) }
        
        viewModelScope.launch {
            try {
                val spec = buildImgSpec()
                
                val imgFile = File(cacheDir, s.imgFilename.ifEmpty { "IMGMAKE.IMG" }.let { if (it.endsWith(".IMG", true)) it else "$it.IMG" })
                val batFile = File(cacheDir, s.batFilename.ifEmpty { "IMGMAKE.BAT" }.let { if (it.endsWith(".BAT", true)) it else "$it.BAT" })
                val txtFile = File(cacheDir, "IMGMAKE_INFO.TXT")
                
                val filesToZip = mutableListOf<Pair<String, File>>()
                
                if (s.exportImg) {
                    updateState { it.copy(progressMessage = "Creating image ${imgFile.name}...", progressPercent = 0) }
                    DiskImageBuilder.createDiskImage(spec, imgFile) { pct ->
                        updateState { it.copy(progressPercent = pct) }
                    }
                    filesToZip.add(imgFile.name to imgFile)
                }
                
                if (s.exportBat) {
                    updateState { it.copy(progressMessage = "Generating BAT...", progressPercent = 0) }
                    val mountCmd = DosBoxBatGenerator.generateMountCommand(imgFile.name, spec, s.dosBoxDevice)
                    val batContent = "$mountCmd\r\n${s.batExtraCommands}"
                    batFile.writeText(batContent)
                    filesToZip.add(batFile.name to batFile)
                }
                
                if (s.exportTxt) {
                    updateState { it.copy(progressMessage = "Generating Manifest...", progressPercent = 0) }
                    val manifest = """
                        IMGMAKE browser/native Android build manifest
                        ==============================================
                        IMG: ${imgFile.name}
                        ZIP: ${s.zipFilename}
                        BAT: ${batFile.name}
                        Disk type: ${s.diskType}
                        Geometry: ${spec.cylinders}, ${spec.heads}, ${spec.sectors}
                        Cylinders: ${spec.cylinders}
                        Heads: ${spec.heads}
                        Sectors: ${spec.sectors}
                        Image size: ${spec.sizeBytes} bytes
                        Filesystem: ${if (spec.noFs) "none" else "FAT${spec.fs?.type}"}
                        Sectors/cluster: ${spec.fs?.spc ?: "N/A"}
                        FAT copies: ${spec.fs?.fatnum ?: "N/A"}
                        Root directory entries: ${spec.fs?.rtent ?: "N/A"}
                        FAT size: ${spec.fs?.fatsize ?: "N/A"} sectors
                        Volume label: ${spec.fs?.vlabel ?: "N/A"}
                        -nofs: ${if (spec.noFs) "yes" else "no"}
                        DOSBox device: ${s.dosBoxDevice}
                        DOSBox mount command: ${DosBoxBatGenerator.generateMountCommand(imgFile.name, spec, s.dosBoxDevice).trim()}
                        Generation timestamp: ${System.currentTimeMillis()}
                    """.trimIndent()
                    txtFile.writeText(manifest)
                    filesToZip.add("IMGMAKE_INFO.TXT" to txtFile)
                }
                
                updateState { it.copy(progressMessage = "Writing ZIP archive...", progressPercent = 0) }
                ZipExportManager.createZip(outputStream, filesToZip) { pct ->
                    updateState { it.copy(progressPercent = pct) }
                }
                
                // Cleanup
                imgFile.delete()
                batFile.delete()
                txtFile.delete()
                
                updateState { it.copy(isProcessing = false, progressMessage = "Complete", progressPercent = 100) }
                
            } catch (e: Exception) {
                updateState { it.copy(isProcessing = false, error = e.message ?: "Unknown error") }
            }
        }
    }

    fun copyCurrentSettingsToBatEditor() {
        val spec = try {
            buildImgSpec()
        } catch (e: Exception) {
            null
        }
        val s = state.value
        val defaultDevice = if (s.noFs) s.dosBoxDevice else if (spec?.fs?.mdesc == 0xF8) "C" else "A"
        updateState { 
            it.copy(
                batDiskFilename = it.imgFilename.ifEmpty { "IMGMAKE.IMG" },
                batChsC = spec?.cylinders?.toString() ?: (if (s.diskType == "hd") s.customChsC else "80"),
                batChsH = spec?.heads?.toString() ?: (if (s.diskType == "hd") s.customChsH else "2"),
                batChsS = spec?.sectors?.toString() ?: (if (s.diskType == "hd") s.customChsS else "18"),
                batDevice = defaultDevice
            )
        }
    }

    fun exportBatZip(outputStream: OutputStream, cacheDir: File) {
        val s = state.value
        updateState { it.copy(isProcessing = true, progressMessage = "Generating BAT ZIP...", progressPercent = 0, error = null) }
        viewModelScope.launch {
            try {
                val batFile = File(cacheDir, s.batDiskFilename.substringBeforeLast(".") + ".BAT")
                val cylinders = s.batChsC.toIntOrNull() ?: 1023
                val heads = s.batChsH.toIntOrNull() ?: 16
                val sectors = s.batChsS.toIntOrNull() ?: 63
                
                val mountCmd = DosBoxBatGenerator.generateRawMountCommand(
                    imgName = s.batDiskFilename,
                    cylinders = cylinders,
                    heads = heads,
                    sectors = sectors,
                    device = s.batDevice,
                    isHdd = cylinders > 80 || s.batDevice == "C" || s.batDevice == "2" || s.batDevice == "3",
                    noFs = s.batDevice == "2" || s.batDevice == "3",
                    readOnly = s.batReadOnly
                )
                
                val batContent = mountCmd.trim() + "\r\n" + s.batExtraCommands
                batFile.writeText(batContent)
                
                ZipExportManager.createZip(outputStream, listOf(batFile.name to batFile)) { pct ->
                    updateState { it.copy(progressPercent = pct) }
                }
                
                batFile.delete()
                updateState { it.copy(isProcessing = false, progressMessage = "Complete", progressPercent = 100) }
            } catch (e: Exception) {
                updateState { it.copy(isProcessing = false, error = e.message ?: "Unknown error") }
            }
        }
    }
}
