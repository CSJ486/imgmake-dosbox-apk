package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppDatabase
import com.example.data.ProfileEntity
import com.example.engine.DiskImageBuilder
import com.example.engine.DosBoxBatGenerator
import com.example.engine.FsSpec
import com.example.engine.ImgSpec
import com.example.engine.ZipExportManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream

data class ImgMakeState(
    val imgFilename: String = "IMGMAKE.IMG",
    val batFilename: String = "IMGMAKE.BAT",
    val zipFilename: String = "IMGMAKE.ZIP",
    
    val selectedTemplate: String = "MS-DOS 3.x",
    val diskType: String = "fd_720",
    
    val customSizeMiB: String = "",
    val customChsC: String = "",
    val customChsH: String = "",
    val customChsS: String = "",
    
    val volumeLabel: String = "NO NAME",
    val filesystem: String = "Auto", // Auto, FAT12, FAT16
    val spc: String = "Auto", // Auto, 1, 2, 4, 8, 16, 32, 64, 128
    val fatCopies: String = "2",
    val rootDirEntries: String = "Auto", // Auto, custom
    val customRootDir: String = "",
    
    val noFs: Boolean = false,
    val dosBoxDevice: String = "2", // A, B, C, etc or 2, 3
    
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
    val error: String? = null
)

class ImgMakeViewModel(application: Application) : AndroidViewModel(application) {

    private val _state = MutableStateFlow(ImgMakeState())
    val state: StateFlow<ImgMakeState> = _state.asStateFlow()

    private val profileDao = AppDatabase.getDatabase(application).profileDao()
    val profiles = profileDao.getAllProfiles()

    fun updateState(update: (ImgMakeState) -> ImgMakeState) {
        _state.update(update)
    }

    fun applyTemplate(templateName: String) {
        when (templateName) {
            "MS-DOS 3.x" -> updateState { it.copy(diskType = "fd_720", volumeLabel = "MSDOS3") }
            "MS-DOS 5/6" -> updateState { it.copy(diskType = "fd_1440", volumeLabel = "MSDOS6") }
            "MS-DOS 20 MB HDD" -> updateState { it.copy(diskType = "hd_st225", volumeLabel = "MSDOS") }
            "MS-DOS 250 MB HDD" -> updateState { it.copy(diskType = "hd_250", volumeLabel = "MSDOS") }
            "Windows 3.1" -> updateState { it.copy(diskType = "hd_250", volumeLabel = "WIN31") }
            "Windows 95" -> updateState { it.copy(diskType = "hd_520", volumeLabel = "WIN95") }
            "Windows 98" -> updateState { it.copy(diskType = "hd_1gig", volumeLabel = "WIN98") }
        }
    }

    fun applyQuickPreset(preset: String) {
        when (preset) {
            "720 KB DOS floppy" -> updateState { it.copy(diskType = "fd_720") }
            "1.44 MB DOS floppy" -> updateState { it.copy(diskType = "fd_1440") }
            "2.88 MB DOS floppy" -> updateState { it.copy(diskType = "fd_2880") }
            "20 MB HDD" -> updateState { it.copy(diskType = "hd_st225") }
            "250 MB HDD" -> updateState { it.copy(diskType = "hd_250") }
            "520 MB HDD" -> updateState { it.copy(diskType = "hd_520") }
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
                filesystem = when(s.filesystem) { "FAT12" -> 12; "FAT16" -> 16; else -> 0 },
                spc = s.spc.toIntOrNull() ?: 0,
                fatCopies = s.fatCopies.toIntOrNull() ?: 2,
                rootDirEntries = s.customRootDir.toIntOrNull() ?: 0,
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
                filesystem = when(profile.filesystem) { 12 -> "FAT12"; 16 -> "FAT16"; else -> "Auto" },
                spc = if (profile.spc > 0) profile.spc.toString() else "Auto",
                fatCopies = profile.fatCopies.toString(),
                customRootDir = if (profile.rootDirEntries > 0) profile.rootDirEntries.toString() else "",
                rootDirEntries = if (profile.rootDirEntries > 0) "Custom" else "Auto",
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

        if (s.rootDirEntries == "Custom") {
            rtent = s.customRootDir.toIntOrNull() ?: rtent
        }

        val chs = c.toLong() * h * sct
        val voff = if (mdesc == 0xF8) sct.toLong() else 0L
        val vsize = chs - voff
        
        var type = if (s.filesystem == "FAT12") 12 else if (s.filesystem == "FAT16") 16 else {
            if (vsize >= 24576L) 16 else 12
        }
        
        var spc = s.spc.toIntOrNull() ?: -1
        if (spc < 0) {
            if (chs >= 1048576L) spc = 4
            else if (chs >= 131072L) spc = 2
            else spc = 1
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
        updateState { it.copy(isProcessing = true, progressMessage = "Initializing...", progressPercent = 0, error = null) }
        
        viewModelScope.launch {
            try {
                val spec = buildImgSpec()
                
                val imgFile = File(cacheDir, s.imgFilename.ifEmpty { "IMGMAKE.IMG" }.let { if(it.endsWith(".IMG", true)) it else "$it.IMG" })
                val batFile = File(cacheDir, s.batFilename.ifEmpty { "IMGMAKE.BAT" }.let { if(it.endsWith(".BAT", true)) it else "$it.BAT" })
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
        val spec = buildImgSpec()
        val defaultDevice = if (state.value.noFs) state.value.dosBoxDevice else if (spec.fs?.mdesc == 0xF8) "C" else "A"
        updateState { 
            it.copy(
                batDiskFilename = it.imgFilename.ifEmpty { "IMGMAKE.IMG" }.replace(".IMG", ".IMG", ignoreCase = true),
                batChsC = spec.cylinders.toString(),
                batChsH = spec.heads.toString(),
                batChsS = spec.sectors.toString(),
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
