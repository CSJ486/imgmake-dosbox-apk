package com.example.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.ThemeManager
import com.example.engine.DiskTemplates
import com.example.engine.DosBoxBatGenerator
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ImgMakeScreen(viewModel: ImgMakeViewModel, themeManager: ThemeManager) {
    val state by viewModel.state.collectAsState()
    val profiles by viewModel.profiles.collectAsState(initial = emptyList())
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/zip")
    ) { uri: Uri? ->
        uri?.let {
            context.contentResolver.openOutputStream(it)?.let { outputStream ->
                viewModel.exportToZip(outputStream, context.cacheDir)
            }
        }
    }

    if (state.isProcessing) {
        AlertDialog(
            onDismissRequest = { },
            title = { Text("Creating Disk Image") },
            text = {
                Column {
                    Text(state.progressMessage)
                    LinearProgressIndicator(
                        progress = { state.progressPercent / 100f },
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
                    )
                }
            },
            confirmButton = { }
        )
    }

    state.error?.let { err ->
        AlertDialog(
            onDismissRequest = { viewModel.updateState { it.copy(error = null) } },
            title = { Text("Validation / Processing Error") },
            text = { Text(err) },
            confirmButton = {
                TextButton(onClick = { viewModel.updateState { it.copy(error = null) } }) {
                    Text("OK")
                }
            }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Theme Selector
        Card {
            Column(modifier = Modifier.padding(16.dp)) {
                var themeExpanded by remember { mutableStateOf(false) }
                val currentTheme by themeManager.themeFlow.collectAsState(initial = "Classic Gray")
                ExposedDropdownMenuBox(
                    expanded = themeExpanded,
                    onExpandedChange = { themeExpanded = it },
                ) {
                    OutlinedTextField(
                        value = currentTheme,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Color Theme") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = themeExpanded) },
                        modifier = Modifier.menuAnchor().fillMaxWidth()
                    )
                    ExposedDropdownMenu(
                        expanded = themeExpanded,
                        onDismissRequest = { themeExpanded = false }
                    ) {
                        listOf("Classic Gray", "DOS Blue", "Terminal Green", "Amber", "Purple", "Light").forEach { selectionOption ->
                            DropdownMenuItem(
                                text = { Text(selectionOption) },
                                onClick = {
                                    coroutineScope.launch { themeManager.setTheme(selectionOption) }
                                    themeExpanded = false
                                }
                            )
                        }
                    }
                }
            }
        }

        // Validation Summary Banner
        if (!state.validation.isValid) {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Default.Error,
                            contentDescription = "Error",
                            tint = MaterialTheme.colorScheme.error
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            "Parameter Validation Failed (${state.validation.errors.size})",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                    }
                    state.validation.errors.forEach { err ->
                        Text(
                            "• ${err.message}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                    }
                }
            }
        } else {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Default.CheckCircle,
                        contentDescription = "Valid",
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        "All disk parameters valid for DOS image creation",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }

        // OS Templates (Presets)
        Card {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("OS Templates (Historical Presets)", style = MaterialTheme.typography.titleMedium)
                Text(
                    "Select a historical operating system preset to preconfigure disk type, filesystem, SPC, FAT copies, and root directory entries. All settings remain fully editable.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                
                var expanded by remember { mutableStateOf(false) }
                ExposedDropdownMenuBox(
                    expanded = expanded,
                    onExpandedChange = { expanded = it },
                ) {
                    OutlinedTextField(
                        value = state.selectedTemplate,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("OS Template") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                        modifier = Modifier.menuAnchor().fillMaxWidth()
                    )
                    ExposedDropdownMenu(
                        expanded = expanded,
                        onDismissRequest = { expanded = false }
                    ) {
                        DiskTemplates.TEMPLATES.forEach { template ->
                            DropdownMenuItem(
                                text = {
                                    Column {
                                        Text(template.name, fontWeight = FontWeight.Bold)
                                        Text(template.description, style = MaterialTheme.typography.bodySmall)
                                    }
                                },
                                onClick = {
                                    viewModel.applyTemplate(template.name)
                                    expanded = false
                                }
                            )
                        }
                    }
                }

                DiskTemplates.getTemplateByName(state.selectedTemplate)?.let { currentTemplate ->
                    Text(
                        currentTemplate.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        // Quick Presets
        Card {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Quick Presets", style = MaterialTheme.typography.titleMedium)
                Text(
                    "Quickly configure standard floppy and hard disk geometries with historical cluster and FAT settings.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                
                var qpExpanded by remember { mutableStateOf(false) }
                ExposedDropdownMenuBox(
                    expanded = qpExpanded,
                    onExpandedChange = { qpExpanded = it }
                ) {
                    OutlinedTextField(
                        value = state.selectedQuickPreset.ifEmpty { "Select Quick Preset..." },
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Quick Disk Preset") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = qpExpanded) },
                        modifier = Modifier.menuAnchor().fillMaxWidth()
                    )
                    ExposedDropdownMenu(
                        expanded = qpExpanded,
                        onDismissRequest = { qpExpanded = false }
                    ) {
                        DiskTemplates.QUICK_PRESETS.forEach { qp ->
                            DropdownMenuItem(
                                text = {
                                    Column {
                                        Text(qp.name, fontWeight = FontWeight.Bold)
                                        Text(qp.description, style = MaterialTheme.typography.bodySmall)
                                    }
                                },
                                onClick = {
                                    viewModel.applyQuickPreset(qp.name)
                                    qpExpanded = false
                                }
                            )
                        }
                    }
                }
            }
        }

        // Custom Filenames
        Card {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Output Filenames", style = MaterialTheme.typography.titleMedium)
                
                val imgError = state.validation.errorFor("imgFilename")
                OutlinedTextField(
                    value = state.imgFilename,
                    onValueChange = { viewModel.updateState { s -> s.copy(imgFilename = it) } },
                    label = { Text("IMG filename") },
                    isError = imgError != null,
                    supportingText = imgError?.let { { Text(it, color = MaterialTheme.colorScheme.error) } },
                    modifier = Modifier.fillMaxWidth()
                )

                val batError = state.validation.errorFor("batFilename")
                OutlinedTextField(
                    value = state.batFilename,
                    onValueChange = { viewModel.updateState { s -> s.copy(batFilename = it) } },
                    label = { Text("BAT filename") },
                    isError = batError != null,
                    supportingText = batError?.let { { Text(it, color = MaterialTheme.colorScheme.error) } },
                    modifier = Modifier.fillMaxWidth()
                )

                val zipError = state.validation.errorFor("zipFilename")
                OutlinedTextField(
                    value = state.zipFilename,
                    onValueChange = { viewModel.updateState { s -> s.copy(zipFilename = it) } },
                    label = { Text("ZIP filename") },
                    isError = zipError != null,
                    supportingText = zipError?.let { { Text(it, color = MaterialTheme.colorScheme.error) } },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // Disk Geometry
        Card {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Disk Geometry", style = MaterialTheme.typography.titleMedium)
                
                var expanded by remember { mutableStateOf(false) }
                ExposedDropdownMenuBox(
                    expanded = expanded,
                    onExpandedChange = { expanded = it },
                ) {
                    OutlinedTextField(
                        value = state.diskType,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Disk Type") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                        modifier = Modifier.menuAnchor().fillMaxWidth()
                    )
                    ExposedDropdownMenu(
                        expanded = expanded,
                        onDismissRequest = { expanded = false }
                    ) {
                        val types = listOf(
                            "fd_160" to "160 KB Floppy (40 cyl, 1 head, 8 sct)",
                            "fd_180" to "180 KB Floppy (40 cyl, 1 head, 9 sct)",
                            "fd_200" to "200 KB Floppy (40 cyl, 1 head, 10 sct)",
                            "fd_320" to "320 KB Floppy (40 cyl, 2 heads, 8 sct)",
                            "fd_360" to "360 KB Floppy (40 cyl, 2 heads, 9 sct)",
                            "fd_400" to "400 KB Floppy (40 cyl, 2 heads, 10 sct)",
                            "fd_720" to "720 KB Floppy (80 cyl, 2 heads, 9 sct)",
                            "fd_1200" to "1.2 MB Floppy (80 cyl, 2 heads, 15 sct)",
                            "fd_1440" to "1.44 MB Floppy (80 cyl, 2 heads, 18 sct)",
                            "fd_2880" to "2.88 MB Floppy (80 cyl, 2 heads, 36 sct)",
                            "hd_st225" to "20 MB HDD ST-225 (615 cyl, 4 heads, 17 sct)",
                            "hd_st251" to "40 MB HDD ST-251 (820 cyl, 6 heads, 17 sct)",
                            "hd_250" to "250 MB HDD (489 cyl, 16 heads, 63 sct)",
                            "hd_520" to "520 MB HDD (1023 cyl, 16 heads, 63 sct)",
                            "hd_1gig" to "1 GB HDD (1023 cyl, 32 heads, 63 sct)",
                            "hd_2gig" to "2 GB HDD (1023 cyl, 64 heads, 63 sct)",
                            "hd" to "Custom HDD (Size or CHS geometry)"
                        )
                        types.forEach { (typeKey, typeLabel) ->
                            DropdownMenuItem(
                                text = { Text(typeLabel) },
                                onClick = {
                                    viewModel.updateState { it.copy(diskType = typeKey) }
                                    expanded = false
                                }
                            )
                        }
                    }
                }

                if (state.diskType == "hd") {
                    val sizeError = state.validation.errorFor("customSizeMiB")
                    OutlinedTextField(
                        value = state.customSizeMiB,
                        onValueChange = { viewModel.updateState { s -> s.copy(customSizeMiB = it) } },
                        label = { Text("Custom size (MiB, 1–2048)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        isError = sizeError != null,
                        supportingText = sizeError?.let { { Text(it, color = MaterialTheme.colorScheme.error) } },
                        modifier = Modifier.fillMaxWidth()
                    )

                    Text("— OR specify custom CHS geometry —", style = MaterialTheme.typography.bodySmall)

                    val cError = state.validation.errorFor("customChsC")
                    val hError = state.validation.errorFor("customChsH")
                    val sError = state.validation.errorFor("customChsS")

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = state.customChsC,
                            onValueChange = { viewModel.updateState { s -> s.copy(customChsC = it) } },
                            label = { Text("C (1-1024)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            isError = cError != null,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = state.customChsH,
                            onValueChange = { viewModel.updateState { s -> s.copy(customChsH = it) } },
                            label = { Text("H (1-255)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            isError = hError != null,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = state.customChsS,
                            onValueChange = { viewModel.updateState { s -> s.copy(customChsS = it) } },
                            label = { Text("S (1-63)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            isError = sError != null,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    if (cError != null) Text(cError, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    if (hError != null) Text(hError, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    if (sError != null) Text(sError, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        }

        // Filesystem Settings
        Card {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Filesystem & Format", style = MaterialTheme.typography.titleMedium)
                
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(
                        checked = state.noFs,
                        onCheckedChange = { viewModel.updateState { s -> s.copy(noFs = it) } }
                    )
                    Text("Create blank raw image (-nofs / no filesystem)")
                }

                if (state.noFs) {
                    var deviceExpanded by remember { mutableStateOf(false) }
                    val deviceError = state.validation.errorFor("dosBoxDevice")
                    ExposedDropdownMenuBox(
                        expanded = deviceExpanded,
                        onExpandedChange = { deviceExpanded = it },
                    ) {
                        OutlinedTextField(
                            value = if (state.dosBoxDevice == "2") "2 (Primary/Master)" else if (state.dosBoxDevice == "3") "3 (Primary/Slave)" else state.dosBoxDevice,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("DOSBox Raw Device Number") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = deviceExpanded) },
                            isError = deviceError != null,
                            supportingText = deviceError?.let { { Text(it, color = MaterialTheme.colorScheme.error) } },
                            modifier = Modifier.menuAnchor().fillMaxWidth()
                        )
                        ExposedDropdownMenu(
                            expanded = deviceExpanded,
                            onDismissRequest = { deviceExpanded = false }
                        ) {
                            listOf("2" to "Device 2 (Primary/Master)", "3" to "Device 3 (Primary/Slave)").forEach { (dev, label) ->
                                DropdownMenuItem(
                                    text = { Text(label) },
                                    onClick = {
                                        viewModel.updateState { s -> s.copy(dosBoxDevice = dev) }
                                        deviceExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }

                if (!state.noFs) {
                    // DOSBox Drive Letter for formatted disks
                    var driveExpanded by remember { mutableStateOf(false) }
                    val driveError = state.validation.errorFor("dosBoxDevice")
                    ExposedDropdownMenuBox(
                        expanded = driveExpanded,
                        onExpandedChange = { driveExpanded = it }
                    ) {
                        OutlinedTextField(
                            value = "Drive ${state.dosBoxDevice}:",
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("DOSBox Mount Drive") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = driveExpanded) },
                            isError = driveError != null,
                            supportingText = driveError?.let { { Text(it, color = MaterialTheme.colorScheme.error) } },
                            modifier = Modifier.menuAnchor().fillMaxWidth()
                        )
                        ExposedDropdownMenu(
                            expanded = driveExpanded,
                            onDismissRequest = { driveExpanded = false }
                        ) {
                            listOf("A", "B", "C", "D", "E", "F", "G", "H").forEach { driveLetter ->
                                DropdownMenuItem(
                                    text = { Text("Drive $driveLetter:") },
                                    onClick = {
                                        viewModel.updateState { s -> s.copy(dosBoxDevice = driveLetter) }
                                        driveExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    // Volume label
                    val labelError = state.validation.errorFor("volumeLabel")
                    OutlinedTextField(
                        value = state.volumeLabel,
                        onValueChange = { if (it.length <= 11) viewModel.updateState { s -> s.copy(volumeLabel = it) } },
                        label = { Text("Volume Label (max 11 chars)") },
                        isError = labelError != null,
                        supportingText = labelError?.let { { Text(it, color = MaterialTheme.colorScheme.error) } },
                        modifier = Modifier.fillMaxWidth()
                    )

                    // Filesystem type
                    val fsError = state.validation.errorFor("filesystem")
                    var fsExpanded by remember { mutableStateOf(false) }
                    ExposedDropdownMenuBox(
                        expanded = fsExpanded,
                        onExpandedChange = { fsExpanded = it },
                    ) {
                        OutlinedTextField(
                            value = state.filesystem,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Filesystem Type") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = fsExpanded) },
                            isError = fsError != null,
                            supportingText = fsError?.let { { Text(it, color = MaterialTheme.colorScheme.error) } },
                            modifier = Modifier.menuAnchor().fillMaxWidth()
                        )
                        ExposedDropdownMenu(
                            expanded = fsExpanded,
                            onDismissRequest = { fsExpanded = false }
                        ) {
                            listOf("Auto", "FAT12", "FAT16").forEach { selectionOption ->
                                DropdownMenuItem(
                                    text = { Text(selectionOption) },
                                    onClick = {
                                        viewModel.updateState { it.copy(filesystem = selectionOption) }
                                        fsExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    // Sectors Per Cluster (SPC)
                    val spcError = state.validation.errorFor("spc")
                    var spcExpanded by remember { mutableStateOf(false) }
                    ExposedDropdownMenuBox(
                        expanded = spcExpanded,
                        onExpandedChange = { spcExpanded = it },
                    ) {
                        OutlinedTextField(
                            value = if (state.spc == "Auto") "Auto" else "${state.spc} sectors (${state.spc.toIntOrNull()?.times(512)?.div(1024) ?: 0} KB cluster)",
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Sectors Per Cluster") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = spcExpanded) },
                            isError = spcError != null,
                            supportingText = spcError?.let { { Text(it, color = MaterialTheme.colorScheme.error) } },
                            modifier = Modifier.menuAnchor().fillMaxWidth()
                        )
                        ExposedDropdownMenu(
                            expanded = spcExpanded,
                            onDismissRequest = { spcExpanded = false }
                        ) {
                            listOf("Auto", "1", "2", "4", "8", "16", "32", "64", "128").forEach { option ->
                                DropdownMenuItem(
                                    text = { Text(if (option == "Auto") "Auto" else "$option sectors (${option.toInt() * 512 / 1024} KB)") },
                                    onClick = {
                                        viewModel.updateState { it.copy(spc = option) }
                                        spcExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    // FAT Copies
                    val fatError = state.validation.errorFor("fatCopies")
                    OutlinedTextField(
                        value = state.fatCopies,
                        onValueChange = { viewModel.updateState { s -> s.copy(fatCopies = it) } },
                        label = { Text("FAT Copies (1–4, standard is 2)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        isError = fatError != null,
                        supportingText = fatError?.let { { Text(it, color = MaterialTheme.colorScheme.error) } },
                        modifier = Modifier.fillMaxWidth()
                    )

                    // Root Directory Entries
                    val rtentError = state.validation.errorFor("rootDirEntries")
                    var rtentExpanded by remember { mutableStateOf(false) }
                    ExposedDropdownMenuBox(
                        expanded = rtentExpanded,
                        onExpandedChange = { rtentExpanded = it }
                    ) {
                        OutlinedTextField(
                            value = state.rootDirEntries,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Root Directory Entries") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = rtentExpanded) },
                            isError = rtentError != null,
                            supportingText = rtentError?.let { { Text(it, color = MaterialTheme.colorScheme.error) } },
                            modifier = Modifier.menuAnchor().fillMaxWidth()
                        )
                        ExposedDropdownMenu(
                            expanded = rtentExpanded,
                            onDismissRequest = { rtentExpanded = false }
                        ) {
                            listOf("Auto", "56", "112", "224", "512", "1024", "Custom").forEach { opt ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            when (opt) {
                                                "Auto" -> "Auto (Media default)"
                                                "56" -> "56 (Historical single-sided floppy)"
                                                "112" -> "112 (Historical 720 KB floppy)"
                                                "224" -> "224 (Historical 1.44 MB floppy)"
                                                "512" -> "512 (Historical standard hard disk)"
                                                "1024" -> "1024 (Large root directory)"
                                                else -> "Custom..."
                                            }
                                        )
                                    },
                                    onClick = {
                                        viewModel.updateState { s ->
                                            s.copy(
                                                rootDirEntries = opt,
                                                customRootDir = if (opt != "Auto" && opt != "Custom") opt else s.customRootDir
                                            )
                                        }
                                        rtentExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    if (state.rootDirEntries == "Custom") {
                        OutlinedTextField(
                            value = state.customRootDir,
                            onValueChange = { viewModel.updateState { s -> s.copy(customRootDir = it) } },
                            label = { Text("Custom Root Directory Entries (16–4096, multiple of 16)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            isError = rtentError != null,
                            supportingText = rtentError?.let { { Text(it, color = MaterialTheme.colorScheme.error) } },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
        
        // ZIP Export
        Card {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("ZIP Export & Creation", style = MaterialTheme.typography.titleMedium)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = state.exportImg, onCheckedChange = { viewModel.updateState { s -> s.copy(exportImg = it) } })
                    Text("IMG (Disk Image)")
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = state.exportBat, onCheckedChange = { viewModel.updateState { s -> s.copy(exportBat = it) } })
                    Text("BAT (DOSBox Mount Script)")
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = state.exportTxt, onCheckedChange = { viewModel.updateState { s -> s.copy(exportTxt = it) } })
                    Text("IMGMAKE_INFO.TXT (Build Manifest)")
                }

                Button(
                    onClick = {
                        val name = state.zipFilename.ifEmpty { "IMGMAKE.ZIP" }.let { if (it.endsWith(".ZIP", true)) it else "$it.ZIP" }
                        exportLauncher.launch(name)
                    },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = state.validation.isValid && (state.exportImg || state.exportBat || state.exportTxt) && !state.isProcessing
                ) {
                    Text("EXPORT ZIP / CREATE IMAGE")
                }

                if (!state.validation.isValid) {
                    Text(
                        "Export disabled: Please fix the parameter validation errors above.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        }

        // Diagnostics
        Card {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Diagnostics & Inspection", style = MaterialTheme.typography.titleMedium)
                var diagResult by remember { mutableStateOf("") }
                
                Button(
                    onClick = {
                        if (!state.validation.isValid) {
                            diagResult = "VALIDATION FAILED:\n" + state.validation.errors.joinToString("\n") { "• ${it.field}: ${it.message}" }
                        } else {
                            try {
                                val spec = viewModel.buildImgSpec()
                                val mountCmd = DosBoxBatGenerator.generateMountCommand(state.imgFilename, spec, state.dosBoxDevice)
                                diagResult = "STATUS: VALID CONFIGURATION\n\n" +
                                        "Geometry: ${spec.cylinders} Cylinders, ${spec.heads} Heads, ${spec.sectors} Sectors\n" +
                                        "Capacity: ${spec.sizeBytes} bytes (${spec.sizeBytes / 1024} KB / ${spec.sizeBytes / (1024 * 1024)} MB)\n" +
                                        (if (spec.fs != null) {
                                            "Filesystem: FAT${spec.fs.type}\n" +
                                            "Sectors Per Cluster: ${spec.fs.spc} (${spec.fs.spc * 512} bytes)\n" +
                                            "FAT Copies: ${spec.fs.fatnum}\n" +
                                            "Root Directory Entries: ${spec.fs.rtent}\n" +
                                            "Volume Offset: ${spec.fs.voff} sectors\n" +
                                            "Volume Size: ${spec.fs.vsize} sectors\n" +
                                            "FAT Size: ${spec.fs.fatsize} sectors\n" +
                                            "Volume Label: ${spec.fs.vlabel ?: "None"}\n"
                                        } else {
                                            "Filesystem: None (-nofs raw image)\n"
                                        }) +
                                        "DOSBox Device: ${state.dosBoxDevice}\n" +
                                        "DOSBox Command: ${mountCmd.trim()}"
                            } catch (e: Exception) {
                                diagResult = "ERROR: ${e.message}"
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Validate Current Settings / Inspect Image Layout")
                }
                
                if (diagResult.isNotEmpty()) {
                    OutlinedTextField(
                        value = diagResult,
                        onValueChange = {},
                        readOnly = true,
                        modifier = Modifier.fillMaxWidth(),
                        textStyle = LocalTextStyle.current.copy(fontFamily = FontFamily.Monospace, fontSize = MaterialTheme.typography.bodySmall.fontSize)
                    )
                }
            }
        }
        
        // Profiles
        Card {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Saved Profiles", style = MaterialTheme.typography.titleMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { viewModel.saveProfile("Profile ${profiles.size + 1}") }) {
                        Text("Save Profile")
                    }
                }
                if (profiles.isNotEmpty()) {
                    var profileExpanded by remember { mutableStateOf(false) }
                    ExposedDropdownMenuBox(
                        expanded = profileExpanded,
                        onExpandedChange = { profileExpanded = it },
                    ) {
                        OutlinedTextField(
                            value = "Load Profile...",
                            onValueChange = {},
                            readOnly = true,
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = profileExpanded) },
                            modifier = Modifier.menuAnchor().fillMaxWidth()
                        )
                        ExposedDropdownMenu(
                            expanded = profileExpanded,
                            onDismissRequest = { profileExpanded = false }
                        ) {
                            profiles.forEach { p ->
                                DropdownMenuItem(
                                    text = { Text(p.name) },
                                    onClick = {
                                        viewModel.loadProfile(p)
                                        profileExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(32.dp))
    }
}
