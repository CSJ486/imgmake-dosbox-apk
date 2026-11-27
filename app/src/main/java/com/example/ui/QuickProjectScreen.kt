package com.example.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun QuickProjectScreen(viewModel: QuickProjectViewModel) {
    val state by viewModel.state.collectAsState()
    val context = LocalContext.current

    val createZipLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/zip")
    ) { uri: Uri? ->
        uri?.let {
            val stream = context.contentResolver.openOutputStream(it)
            if (stream != null) {
                viewModel.createProjectZip(stream, context.cacheDir)
            } else {
                viewModel.updateState { s -> s.copy(error = "Unable to open destination file for writing.") }
            }
        }
    }

    if (state.isBundling) {
        AlertDialog(
            onDismissRequest = {},
            title = { Text("Bundling DOS Project") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(state.progressMessage)
                    LinearProgressIndicator(
                        progress = { state.progressPercent / 100f },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {}
        )
    }

    state.error?.let { err ->
        AlertDialog(
            onDismissRequest = { viewModel.updateState { it.copy(error = null) } },
            title = { Text("Project Export Error") },
            text = { Text(err) },
            confirmButton = {
                TextButton(
                    onClick = { viewModel.updateState { it.copy(error = null) } },
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Text("OK")
                }
            }
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 600.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header Summary Card
            val currentSpec = remember(
                state.selectedOption,
                state.customSizeMiB,
                state.customChsC,
                state.customChsH,
                state.customChsS,
                state.useCustomChs,
                state.volumeLabel
            ) {
                runCatching { viewModel.buildImgSpec(state) }.getOrNull()
            }

            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Storage,
                        contentDescription = "Disk project summary",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(32.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Quick DOS Project Builder",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        val geometryText = if (currentSpec != null) {
                            val sizeKb = currentSpec.sizeBytes / 1024L
                            val sizeLabel = if (sizeKb >= 1024L) "${sizeKb / 1024L} MB ($sizeKb KB)" else "$sizeKb KB"
                            "${state.selectedOption.label} • $sizeLabel • ${currentSpec.cylinders}C/${currentSpec.heads}H/${currentSpec.sectors}S"
                        } else {
                            "${state.selectedOption.label} • Enter valid disk parameters"
                        }
                        Text(
                            text = geometryText,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Section 1: Disk Size Selection (720KB, 1.44MB, and Custom Sizes)
            Card {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Save,
                            contentDescription = "Disk size selection",
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "1. Select Disk Image Size",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    Text(
                        text = "Choose a standard DOS floppy format (such as 720 KB or 1.44 MB) or configure a custom disk image size.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        QuickDiskSizeOption.entries.forEach { option ->
                            val isSelected = state.selectedOption == option
                            Surface(
                                shape = MaterialTheme.shapes.medium,
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surface
                                },
                                border = BorderStroke(
                                    width = if (isSelected) 2.dp else 1.dp,
                                    color = if (isSelected) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.outlineVariant
                                    }
                                ),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("disk_size_option_${option.id}")
                                    .clickable { viewModel.selectDiskSizeOption(option) }
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                                ) {
                                    Text(
                                        text = option.label,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isSelected) {
                                            MaterialTheme.colorScheme.onPrimaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.onSurface
                                        }
                                    )
                                    Text(
                                        text = option.subtitle,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isSelected) {
                                            MaterialTheme.colorScheme.onPrimaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        }
                                    )
                                }
                            }
                        }
                    }

                    AnimatedVisibility(visible = state.selectedOption == QuickDiskSizeOption.CUSTOM) {
                        Column(
                            modifier = Modifier.padding(top = 4.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Tune,
                                    contentDescription = "Custom disk geometry mode",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                FilterChip(
                                    selected = !state.useCustomChs,
                                    onClick = { viewModel.updateState { it.copy(useCustomChs = false) } },
                                    label = { Text("Size in MiB") },
                                    modifier = Modifier.testTag("custom_mode_mib")
                                )
                                FilterChip(
                                    selected = state.useCustomChs,
                                    onClick = { viewModel.updateState { it.copy(useCustomChs = true) } },
                                    label = { Text("Manual C/H/S") },
                                    modifier = Modifier.testTag("custom_mode_chs")
                                )
                            }

                            if (!state.useCustomChs) {
                                OutlinedTextField(
                                    value = state.customSizeMiB,
                                    onValueChange = { value ->
                                        viewModel.updateState { it.copy(customSizeMiB = value) }
                                    },
                                    label = { Text("Custom Disk Size (MiB, 1–2048)") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("custom_size_mib_input")
                                )
                            } else {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedTextField(
                                        value = state.customChsC,
                                        onValueChange = { viewModel.updateState { s -> s.copy(customChsC = it) } },
                                        label = { Text("Cyl (1-1024)") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        singleLine = true,
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("custom_chs_c_input")
                                    )
                                    OutlinedTextField(
                                        value = state.customChsH,
                                        onValueChange = { viewModel.updateState { s -> s.copy(customChsH = it) } },
                                        label = { Text("Heads (1-255)") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        singleLine = true,
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("custom_chs_h_input")
                                    )
                                    OutlinedTextField(
                                        value = state.customChsS,
                                        onValueChange = { viewModel.updateState { s -> s.copy(customChsS = it) } },
                                        label = { Text("Sct (1-63)") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        singleLine = true,
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("custom_chs_s_input")
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = state.imageFilename,
                            onValueChange = { value ->
                                viewModel.updateState { it.copy(imageFilename = value) }
                            },
                            label = { Text(".IMG Filename") },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("quick_img_filename_input")
                        )
                        OutlinedTextField(
                            value = state.volumeLabel,
                            onValueChange = { value ->
                                if (value.length <= 11) {
                                    viewModel.updateState { it.copy(volumeLabel = value) }
                                }
                            },
                            label = { Text("Volume Label") },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("quick_volume_label_input")
                        )
                    }
                }
            }

            // Section 2: Path Inputs & DOSBox Autoexec Configuration
            Card {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.FolderOpen,
                            contentDescription = "DOSBox paths",
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "2. DOSBox Path & Autoexec Config",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    OutlinedTextField(
                        value = state.imageDirectoryPath,
                        onValueChange = { value ->
                            viewModel.updateState { it.copy(imageDirectoryPath = value) }
                        },
                        label = { Text("Disk Image Folder Path (for imgmount)") },
                        placeholder = { Text(".\\disks or C:\\DOS\\IMAGES") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("quick_img_dir_path_input")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = state.hostProjectPath,
                            onValueChange = { value ->
                                viewModel.updateState { it.copy(hostProjectPath = value) }
                            },
                            label = { Text("Host Project Folder Path (optional mount)") },
                            placeholder = { Text("C:\\DOSGAMES\\PROJECT") },
                            singleLine = true,
                            modifier = Modifier
                                .weight(2f)
                                .testTag("quick_host_path_input")
                        )

                        var hostDriveExpanded by remember { mutableStateOf(false) }
                        ExposedDropdownMenuBox(
                            expanded = hostDriveExpanded,
                            onExpandedChange = { hostDriveExpanded = it },
                            modifier = Modifier.weight(1f)
                        ) {
                            OutlinedTextField(
                                value = "${state.hostProjectDrive}:",
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("Folder") },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = hostDriveExpanded) },
                                modifier = Modifier
                                    .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                    .fillMaxWidth()
                            )
                            ExposedDropdownMenu(
                                expanded = hostDriveExpanded,
                                onDismissRequest = { hostDriveExpanded = false }
                            ) {
                                listOf("C", "D", "E", "F", "G", "H").forEach { letter ->
                                    DropdownMenuItem(
                                        text = { Text("$letter:") },
                                        onClick = {
                                            viewModel.updateState { it.copy(hostProjectDrive = letter) }
                                            hostDriveExpanded = false
                                        }
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        var imgDriveExpanded by remember { mutableStateOf(false) }
                        ExposedDropdownMenuBox(
                            expanded = imgDriveExpanded,
                            onExpandedChange = { imgDriveExpanded = it },
                            modifier = Modifier.weight(1f)
                        ) {
                            OutlinedTextField(
                                value = "Drive ${state.mountDrive}:",
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("IMG Mount Drive") },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = imgDriveExpanded) },
                                modifier = Modifier
                                    .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                    .fillMaxWidth()
                            )
                            ExposedDropdownMenu(
                                expanded = imgDriveExpanded,
                                onDismissRequest = { imgDriveExpanded = false }
                            ) {
                                listOf("A", "B", "C", "D", "E", "F", "G", "H").forEach { letter ->
                                    DropdownMenuItem(
                                        text = { Text("Drive $letter:") },
                                        onClick = {
                                            viewModel.updateState { it.copy(mountDrive = letter) }
                                            imgDriveExpanded = false
                                        }
                                    )
                                }
                            }
                        }

                        OutlinedTextField(
                            value = state.launchCommand,
                            onValueChange = { value ->
                                viewModel.updateState { it.copy(launchCommand = value) }
                            },
                            label = { Text("Startup Command") },
                            placeholder = { Text("SETUP.EXE") },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1.5f)
                                .testTag("quick_launch_cmd_input")
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clickable { viewModel.updateState { it.copy(readOnly = !it.readOnly) } }
                        ) {
                            Checkbox(
                                checked = state.readOnly,
                                onCheckedChange = { checked ->
                                    viewModel.updateState { it.copy(readOnly = checked) }
                                }
                            )
                            Text("Read-only (-ro)", style = MaterialTheme.typography.bodyMedium)
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text("Auto-switch drive", style = MaterialTheme.typography.bodyMedium)
                            Switch(
                                checked = state.autoSwitchDrive,
                                onCheckedChange = { checked ->
                                    viewModel.updateState { it.copy(autoSwitchDrive = checked) }
                                }
                            )
                        }
                    }
                }
            }

            // Section 3: Live autoexec.bat Preview
            Card {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Terminal,
                                contentDescription = "autoexec.bat preview",
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "3. autoexec.bat Preview",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        OutlinedButton(
                            onClick = {
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                clipboard.setPrimaryClip(ClipData.newPlainText("autoexec.bat", state.autoexecPreview))
                                Toast.makeText(context, "Copied autoexec.bat to clipboard", Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("copy_autoexec_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.ContentCopy,
                                contentDescription = "Copy autoexec.bat",
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Copy")
                        }
                    }

                    OutlinedTextField(
                        value = state.autoexecPreview,
                        onValueChange = {},
                        readOnly = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 120.dp)
                            .testTag("autoexec_preview_field"),
                        textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace)
                    )
                }
            }

            // Validation or Status Feedback
            state.validationError?.let { errorText ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Error,
                            contentDescription = "Validation error",
                            tint = MaterialTheme.colorScheme.error
                        )
                        Text(
                            text = errorText,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                    }
                }
            }

            state.statusMessage?.let { successText ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = "Archive ready",
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = successText,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }
            }

            // Section 4: Bundle & Download ZIP (.img + autoexec.bat)
            Card {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = state.zipFilename,
                        onValueChange = { value ->
                            viewModel.updateState { it.copy(zipFilename = value) }
                        },
                        label = { Text("Output Archive Filename (.ZIP)") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("quick_zip_filename_input")
                    )

                    Button(
                        onClick = {
                            val targetName = state.zipFilename.trim().ifEmpty { "DOSBOX_PROJECT.ZIP" }.let {
                                if (it.endsWith(".ZIP", ignoreCase = true)) it else "$it.ZIP"
                            }
                            createZipLauncher.launch(targetName)
                        },
                        enabled = state.validationError == null && !state.isBundling,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .testTag("quick_zip_download_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Archive,
                            contentDescription = "Create and download ZIP archive"
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Create & Bundle ZIP (.IMG + autoexec.bat)")
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}
