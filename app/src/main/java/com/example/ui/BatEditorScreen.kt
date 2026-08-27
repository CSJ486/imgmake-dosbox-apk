package com.example.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.TextButton

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BatEditorScreen(viewModel: ImgMakeViewModel) {
    val state by viewModel.state.collectAsState()
    val context = LocalContext.current
    var previewText by remember { mutableStateOf("") }
    
    val exportBatLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/zip")
    ) { uri: Uri? ->
        uri?.let {
            context.contentResolver.openOutputStream(it)?.let { outputStream ->
                viewModel.exportBatZip(outputStream, context.cacheDir)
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
        Card {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("DOSBox BAT Config", style = MaterialTheme.typography.titleMedium)
                
                OutlinedTextField(
                    value = state.batDiskFilename,
                    onValueChange = { viewModel.updateState { s -> s.copy(batDiskFilename = it) } },
                    label = { Text("Disk image filename") },
                    modifier = Modifier.fillMaxWidth()
                )

                var deviceExpanded by remember { mutableStateOf(false) }
                ExposedDropdownMenuBox(
                    expanded = deviceExpanded,
                    onExpandedChange = { deviceExpanded = it },
                ) {
                    OutlinedTextField(
                        value = state.batDevice,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("DOSBox drive/device") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = deviceExpanded) },
                        modifier = Modifier
                            .menuAnchor()
                            .fillMaxWidth()
                    )
                    ExposedDropdownMenu(
                        expanded = deviceExpanded,
                        onDismissRequest = { deviceExpanded = false }
                    ) {
                        listOf("A", "B", "C", "D", "E", "F", "G", "H", "2", "3").forEach { selectionOption ->
                            DropdownMenuItem(
                                text = { Text(if(selectionOption.toIntOrNull() != null) "Device $selectionOption" else selectionOption) },
                                onClick = {
                                    viewModel.updateState { s -> s.copy(batDevice = selectionOption) }
                                    deviceExpanded = false
                                }
                            )
                        }
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = state.batChsC,
                        onValueChange = { viewModel.updateState { s -> s.copy(batChsC = it) } },
                        label = { Text("Cylinders") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = state.batChsH,
                        onValueChange = { viewModel.updateState { s -> s.copy(batChsH = it) } },
                        label = { Text("Heads") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = state.batChsS,
                        onValueChange = { viewModel.updateState { s -> s.copy(batChsS = it) } },
                        label = { Text("Sectors") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(
                        checked = state.batReadOnly,
                        onCheckedChange = { viewModel.updateState { s -> s.copy(batReadOnly = it) } }
                    )
                    Text("Read-only (-ro)")
                }

                OutlinedTextField(
                    value = state.batExtraCommands,
                    onValueChange = { viewModel.updateState { s -> s.copy(batExtraCommands = it) } },
                    label = { Text("Extra DOSBox commands") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(150.dp),
                    maxLines = 10,
                    placeholder = { Text("echo Mounting disk...\npath Z:\\DOS") },
                    textStyle = androidx.compose.material3.LocalTextStyle.current.copy(fontFamily = FontFamily.Monospace)
                )
            }
        }

        Card {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = { viewModel.copyCurrentSettingsToBatEditor() },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Use Current IMG Settings")
                }

                Button(
                    onClick = {
                        val cylinders = state.batChsC.toIntOrNull() ?: 1023
                        val heads = state.batChsH.toIntOrNull() ?: 16
                        val sectors = state.batChsS.toIntOrNull() ?: 63
                        
                        val mountCmd = com.example.engine.DosBoxBatGenerator.generateRawMountCommand(
                            imgName = state.batDiskFilename,
                            cylinders = cylinders,
                            heads = heads,
                            sectors = sectors,
                            device = state.batDevice,
                            isHdd = cylinders > 80 || state.batDevice == "C" || state.batDevice == "2" || state.batDevice == "3",
                            noFs = state.batDevice == "2" || state.batDevice == "3",
                            readOnly = state.batReadOnly
                        )
                        previewText = mountCmd.trim() + "\r\n" + state.batExtraCommands
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Preview BAT")
                }
                
                if (previewText.isNotEmpty()) {
                    OutlinedTextField(
                        value = previewText,
                        onValueChange = {},
                        readOnly = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(150.dp),
                        textStyle = androidx.compose.material3.LocalTextStyle.current.copy(
                            fontFamily = FontFamily.Monospace,
                            fontSize = MaterialTheme.typography.bodySmall.fontSize
                        )
                    )
                    
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                val clip = ClipData.newPlainText("BAT Content", previewText)
                                clipboard.setPrimaryClip(clip)
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Copy BAT Text")
                        }

                        Button(
                            onClick = {
                                exportBatLauncher.launch(state.batDiskFilename.substringBeforeLast(".") + "_BAT.ZIP")
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Create BAT ZIP")
                        }
                    }
                }
            }
        }

        Button(
            onClick = {
                viewModel.updateState { it.copy(
                    batDiskFilename = "DISK.IMG",
                    batDevice = "C",
                    batChsC = "",
                    batChsH = "",
                    batChsS = "",
                    batReadOnly = false,
                    batExtraCommands = ""
                ) }
                previewText = ""
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Reset BAT Editor")
        }
    }
}
