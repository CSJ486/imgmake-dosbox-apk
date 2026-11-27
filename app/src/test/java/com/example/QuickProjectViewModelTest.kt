package com.example

import com.example.ui.QuickDiskSizeOption
import com.example.ui.QuickProjectViewModel
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.zip.ZipInputStream

class QuickProjectViewModelTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun `selecting 720KB and 144MB presets configures geometry and autoexec preview`() {
        val vm = QuickProjectViewModel()

        vm.selectDiskSizeOption(QuickDiskSizeOption.FLOPPY_720K)
        var state = vm.state.value
        val spec720 = vm.buildImgSpec(state)
        assertEquals(80, spec720.cylinders)
        assertEquals(2, spec720.heads)
        assertEquals(9, spec720.sectors)
        assertEquals(737_280L, spec720.sizeBytes)
        assertTrue(state.autoexecPreview.contains("-size 512,9,2,80 -t floppy"))
        assertNull(state.validationError)

        vm.selectDiskSizeOption(QuickDiskSizeOption.FLOPPY_144M)
        state = vm.state.value
        val spec144 = vm.buildImgSpec(state)
        assertEquals(80, spec144.cylinders)
        assertEquals(2, spec144.heads)
        assertEquals(18, spec144.sectors)
        assertEquals(1_474_560L, spec144.sizeBytes)
        assertTrue(state.autoexecPreview.contains("-size 512,18,2,80 -t floppy"))
        assertNull(state.validationError)
    }

    @Test
    fun `custom disk size validates and calculates CHS geometry`() {
        val vm = QuickProjectViewModel()

        vm.selectDiskSizeOption(QuickDiskSizeOption.CUSTOM)
        vm.updateState { it.copy(customSizeMiB = "16", useCustomChs = false) }
        var state = vm.state.value
        assertNull(state.validationError)

        val spec16M = vm.buildImgSpec(state)
        assertEquals(16, spec16M.fs?.type)
        assertTrue(spec16M.sizeBytes > 0L)
        assertTrue(state.autoexecPreview.contains("-t hdd"))

        // Invalid custom size triggers validationError
        vm.updateState { it.copy(customSizeMiB = "9999") }
        state = vm.state.value
        assertNotNull(state.validationError)
    }

    @Test
    fun `bundleProjectToZip writes both img and autoexec bat via ZipOutputStream`() = runBlocking {
        val vm = QuickProjectViewModel()
        vm.selectDiskSizeOption(QuickDiskSizeOption.FLOPPY_720K)
        vm.updateState {
            it.copy(
                imageFilename = "GAME720.IMG",
                imageDirectoryPath = ".\\disks",
                hostProjectPath = "C:\\DOS\\GAME",
                launchCommand = "PLAY.BAT"
            )
        }

        val zipBytesOut = ByteArrayOutputStream()
        val cacheDir = tempFolder.newFolder("cache")

        vm.bundleProjectToZip(zipBytesOut, cacheDir)

        val state = vm.state.value
        assertNull("Unexpected error: ${state.error}", state.error)
        assertNotNull(state.statusMessage)
        assertEquals(100, state.progressPercent)

        val entries = mutableMapOf<String, ByteArray>()
        ZipInputStream(ByteArrayInputStream(zipBytesOut.toByteArray())).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                entries[entry.name] = zis.readBytes()
                zis.closeEntry()
                entry = zis.nextEntry
            }
        }

        assertTrue("ZIP must contain GAME720.IMG", entries.containsKey("GAME720.IMG"))
        assertTrue("ZIP must contain autoexec.bat", entries.containsKey("autoexec.bat"))
        assertEquals(737_280, entries["GAME720.IMG"]?.size)

        val batText = entries["autoexec.bat"]?.toString(Charsets.US_ASCII) ?: ""
        assertTrue(batText.contains("mount C C:\\DOS\\GAME"))
        assertTrue(batText.contains("imgmount A .\\disks\\GAME720.IMG -size 512,9,2,80 -t floppy"))
        assertTrue(batText.contains("PLAY.BAT"))
    }
}
