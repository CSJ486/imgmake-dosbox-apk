package com.example

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import com.example.ui.ImgMakeViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ImgMakeViewModelTest {

    private lateinit var viewModel: ImgMakeViewModel

    @Before
    fun setUp() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        viewModel = ImgMakeViewModel(app)
    }

    @Test
    fun `initial state is valid and matches MS-DOS 3x template`() {
        val state = viewModel.state.value
        assertEquals("MS-DOS 3.x", state.selectedTemplate)
        assertEquals("fd_720", state.diskType)
        assertEquals("FAT12", state.filesystem)
        assertEquals("MSDOS3", state.volumeLabel)
        assertEquals("2", state.spc)
        assertEquals("2", state.fatCopies)
        assertEquals("112", state.rootDirEntries)
        assertEquals("A", state.dosBoxDevice)
        assertFalse(state.noFs)
        assertTrue("Initial state must be valid", state.validation.isValid)
    }

    @Test
    fun `applyTemplate updates all parameters and remains fully editable`() {
        viewModel.applyTemplate("Windows 95")
        var state = viewModel.state.value

        assertEquals("Windows 95", state.selectedTemplate)
        assertEquals("hd_520", state.diskType)
        assertEquals("FAT16", state.filesystem)
        assertEquals("WIN95", state.volumeLabel)
        assertEquals("16", state.spc)
        assertEquals("2", state.fatCopies)
        assertEquals("512", state.rootDirEntries)
        assertEquals("C", state.dosBoxDevice)
        assertTrue(state.validation.isValid)

        // Verify presets are fully editable after selection
        viewModel.updateState { it.copy(volumeLabel = "MYWIN95", spc = "32") }
        state = viewModel.state.value

        assertEquals("MYWIN95", state.volumeLabel)
        assertEquals("32", state.spc)
        assertTrue(state.validation.isValid)
    }

    @Test
    fun `applyQuickPreset updates all parameters`() {
        viewModel.applyQuickPreset("1.44 MB DOS floppy")
        val state = viewModel.state.value

        assertEquals("fd_1440", state.diskType)
        assertEquals("FAT12", state.filesystem)
        assertEquals("FLOPPY144", state.volumeLabel)
        assertEquals("1", state.spc)
        assertEquals("2", state.fatCopies)
        assertEquals("224", state.rootDirEntries)
        assertEquals("A", state.dosBoxDevice)
        assertTrue(state.validation.isValid)
    }

    @Test
    fun `validation reacts dynamically to invalid user input`() {
        // Change to invalid volume label (> 11 chars)
        viewModel.updateState { it.copy(volumeLabel = "TOOLONGVOLUME") }
        var state = viewModel.state.value
        assertFalse("State should be invalid due to long label", state.validation.isValid)
        assertNotNull(state.validation.errorFor("volumeLabel"))

        // Correct it
        viewModel.updateState { it.copy(volumeLabel = "GOODLABEL") }
        state = viewModel.state.value
        assertTrue(state.validation.isValid)

        // Change to invalid DOSBox device for formatted disk
        viewModel.updateState { it.copy(dosBoxDevice = "2") }
        state = viewModel.state.value
        assertFalse("Device 2 should fail for formatted disk", state.validation.isValid)
        assertNotNull(state.validation.errorFor("dosBoxDevice"))

        // Turn on -nofs: device 2 becomes valid!
        viewModel.updateState { it.copy(noFs = true) }
        state = viewModel.state.value
        assertTrue("Device 2 is valid for -nofs raw disk", state.validation.isValid)
    }

    @Test
    fun `buildImgSpec builds correct spec and throws when invalid`() {
        viewModel.applyTemplate("MS-DOS 20 MB HDD")
        val spec = viewModel.buildImgSpec()

        assertEquals(615, spec.cylinders)
        assertEquals(4, spec.heads)
        assertEquals(17, spec.sectors)
        assertEquals(16, spec.fs?.type)
        assertEquals(4, spec.fs?.spc)
        assertEquals(512, spec.fs?.rtent)
        assertEquals(2, spec.fs?.fatnum)
        assertEquals("MSDOS20", spec.fs?.vlabel)

        // Set invalid state and verify exception
        viewModel.updateState { it.copy(diskType = "hd", customSizeMiB = "-50") }
        var threw = false
        try {
            viewModel.buildImgSpec()
        } catch (e: IllegalArgumentException) {
            threw = true
        }
        assertTrue("buildImgSpec must throw IllegalArgumentException on invalid state", threw)
    }
}
