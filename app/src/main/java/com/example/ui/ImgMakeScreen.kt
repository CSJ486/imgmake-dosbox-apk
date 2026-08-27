package com.example.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.ThemeManager
import kotlinx.coroutines.launch
import java.io.File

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
            title = { Text("Processing") },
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
            title = { Text("Error") },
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

        // Custom Filenames
        Card {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Custom Filenames", style = MaterialTheme.typography.titleMedium)
                OutlinedTextField(
                    value = state.imgFilename,
                    onValueChange = { viewModel.updateState { s -> s.copy(imgFilename = it) } },
                    label = { Text("IMG filename") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = state.batFilename,
                    onValueChange = { viewModel.updateState { s -> s.copy(batFilename = it) } },
                    label = { Text("BAT filename") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = state.zipFilename,
                    onValueChange = { viewModel.updateState { s -> s.copy(zipFilename = it) } },
                    label = { Text("ZIP filename") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // OS Templates
        Card {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("OS Templates (Presets)", style = MaterialTheme.typography.titleMedium)
                var expanded by remember { mutableStateOf(false) }
                ExposedDropdownMenuBox(
                    expanded = expanded,
                    onExpandedChange = { expanded = it },
                ) {
                    OutlinedTextField(
                        value = state.selectedTemplate,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Template") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                        modifier = Modifier.menuAnchor().fillMaxWidth()
                    )
                    ExposedDropdownMenu(
                        expanded = expanded,
                        onDismissRequest = { expanded = false }
                    ) {
                        listOf("MS-DOS 3.x", "MS-DOS 5/6", "MS-DOS 20 MB HDD", "MS-DOS 250 MB HDD", "Windows 3.1", "Windows 95", "Windows 98").forEach { selectionOption ->
                            DropdownMenuItem(
                                text = { Text(selectionOption) },
                                onClick = {
                                    viewModel.updateState { it.copy(selectedTemplate = selectionOption) }
                                    viewModel.applyTemplate(selectionOption)
                                    expanded = false
                                }
                            )
                        }
                    }
                }
            }
        }

        // Disk Type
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
                        val types = listOf("fd_160", "fd_180", "fd_200", "fd_320", "fd_360", "fd_400", "fd_720", "fd_1200", "fd_1440", "fd_2880", "hd_250", "hd_520", "hd_1gig", "hd_2gig", "hd_st251", "hd_st225", "hd")
                        types.forEach { selectionOption ->
                            DropdownMenuItem(
                                text = { Text(selectionOption) },
                                onClick = {
                                    viewModel.updateState { it.copy(diskType = selectionOption) }
                                    expanded = false
                                }
                            )
                        }
                    }
                }

                if (state.diskType == "hd") {
                    OutlinedTextField(
                        value = state.customSizeMiB,
                        onValueChange = { viewModel.updateState { s -> s.copy(customSizeMiB = it) } },
                        label = { Text("Custom size (MiB)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = state.customChsC,
                            onValueChange = { viewModel.updateState { s -> s.copy(customChsC = it) } },
                            label = { Text("C") },
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = state.customChsH,
                            onValueChange = { viewModel.updateState { s -> s.copy(customChsH = it) } },
                            label = { Text("H") },
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = state.customChsS,
                            onValueChange = { viewModel.updateState { s -> s.copy(customChsS = it) } },
                            label = { Text("S") },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // Filesystem Settings
        Card {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Filesystem", style = MaterialTheme.typography.titleMedium)
                
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(
                        checked = state.noFs,
                        onCheckedChange = { viewModel.updateState { s -> s.copy(noFs = it) } }
                    )
                    Text("Create blank image (-nofs)")
                }

                if (state.noFs) {
                    var deviceExpanded by remember { mutableStateOf(false) }
                    ExposedDropdownMenuBox(
                        expanded = deviceExpanded,
                        onExpandedChange = { deviceExpanded = it },
                    ) {
                        OutlinedTextField(
                            value = state.dosBoxDevice,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("DOSBox Device (master/slave)") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = deviceExpanded) },
                            modifier = Modifier
                                .menuAnchor()
                                .fillMaxWidth()
                        )
                        ExposedDropdownMenu(
                            expanded = deviceExpanded,
                            onDismissRequest = { deviceExpanded = false }
                        ) {
                            listOf("2", "3").forEach { selectionOption ->
                                DropdownMenuItem(
                                    text = { Text("Device $selectionOption ${if(selectionOption == "2") "(Primary/Master)" else "(Primary/Slave)"}") },
                                    onClick = {
                                        viewModel.updateState { s -> s.copy(dosBoxDevice = selectionOption) }
                                        deviceExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }

                if (!state.noFs) {
                    OutlinedTextField(
                        value = state.volumeLabel,
                        onValueChange = { if (it.length <= 11) viewModel.updateState { s -> s.copy(volumeLabel = it) } },
                        label = { Text("Volume Label (max 11 chars)") },
                        modifier = Modifier.fillMaxWidth()
                    )

                    var fsExpanded by remember { mutableStateOf(false) }
                    ExposedDropdownMenuBox(
                        expanded = fsExpanded,
                        onExpandedChange = { fsExpanded = it },
                    ) {
                        OutlinedTextField(
                            value = state.filesystem,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Type") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = fsExpanded) },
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

                    var spcExpanded by remember { mutableStateOf(false) }
                    ExposedDropdownMenuBox(
                        expanded = spcExpanded,
                        onExpandedChange = { spcExpanded = it },
                    ) {
                        OutlinedTextField(
                            value = state.spc,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Sectors Per Cluster") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = spcExpanded) },
                            modifier = Modifier.menuAnchor().fillMaxWidth()
                        )
                        ExposedDropdownMenu(
                            expanded = spcExpanded,
                            onDismissRequest = { spcExpanded = false }
                        ) {
                            listOf("Auto", "1", "2", "4", "8", "16", "32", "64", "128").forEach { selectionOption ->
                                DropdownMenuItem(
                                    text = { Text(selectionOption) },
                                    onClick = {
                                        viewModel.updateState { it.copy(spc = selectionOption) }
                                        spcExpanded = false
                                    }
                                )
                            }
                        }
                    }
                    
                    OutlinedTextField(
                        value = state.fatCopies,
                        onValueChange = { viewModel.updateState { s -> s.copy(fatCopies = it) } },
                        label = { Text("FAT Copies") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
        
        // ZIP Export
        Card {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("ZIP Export Contents", style = MaterialTheme.typography.titleMedium)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = state.exportImg, onCheckedChange = { viewModel.updateState { s -> s.copy(exportImg = it) } })
                    Text("IMG")
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = state.exportBat, onCheckedChange = { viewModel.updateState { s -> s.copy(exportBat = it) } })
                    Text("BAT")
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = state.exportTxt, onCheckedChange = { viewModel.updateState { s -> s.copy(exportTxt = it) } })
                    Text("IMGMAKE_INFO.TXT")
                }
                Button(
                    onClick = {
                        val name = state.zipFilename.ifEmpty { "IMGMAKE.ZIP" }.let { if (it.endsWith(".ZIP", true)) it else "$it.ZIP" }
                        exportLauncher.launch(name)
                    },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = state.exportImg || state.exportBat || state.exportTxt
                ) {
                    Text("EXPORT ZIP")
                }
            }
        }

        // Diagnostics
        Card {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Diagnostics", style = MaterialTheme.typography.titleMedium)
                var diagResult by remember { mutableStateOf("") }
                
                Button(
                    onClick = {
                        try {
                            val spec = viewModel.buildImgSpec()
                            diagResult = "VALID\n\nSize: ${spec.sizeBytes} bytes\nCylinders: ${spec.cylinders}\nHeads: ${spec.heads}\nSectors: ${spec.sectors}\n\n"
                            if (spec.fs != null) {
                                diagResult += "Filesystem: FAT${spec.fs.type}\nSPC: ${spec.fs.spc}\nFAT Copies: ${spec.fs.fatnum}\nRoot Entries: ${spec.fs.rtent}\nVolume: ${spec.fs.vlabel}"
                            } else {
                                diagResult += "No Filesystem (-nofs)"
                            }
                        } catch (e: Exception) {
                            diagResult = "INVALID: ${e.message}"
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Validate Current Settings / Inspect Image Layout")
                }
                
                if (diagResult.isNotEmpty()) {
                    Text(diagResult)
                }
            }
        }
        
        // Profiles
        Card {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Profiles", style = MaterialTheme.typography.titleMedium)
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
