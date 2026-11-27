package com.example

import com.example.engine.AutoexecBatGenerator
import com.example.engine.FsSpec
import com.example.engine.ImgSpec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AutoexecBatGeneratorTest {

    @Test
    fun `normalizeDosPath converts forward slashes and trims whitespace`() {
        assertEquals("C:\\DOS\\IMAGES", AutoexecBatGenerator.normalizeDosPath("  C:/DOS/IMAGES  "))
        assertEquals("", AutoexecBatGenerator.normalizeDosPath("   "))
    }

    @Test
    fun `formatPathArgument quotes paths containing spaces`() {
        assertEquals("\"C:\\My Games\\disk.img\"", AutoexecBatGenerator.formatPathArgument("C:/My Games/disk.img"))
        assertEquals("C:\\DOS\\disk.img", AutoexecBatGenerator.formatPathArgument("C:\\DOS\\disk.img"))
    }

    @Test
    fun `generateAutoexecBat creates complete floppy mount and host folder script`() {
        val floppySpec = ImgSpec(
            cylinders = 80,
            heads = 2,
            sectors = 18,
            fs = FsSpec(
                type = 12,
                spc = 1,
                rtent = 224,
                mdesc = 0xF0,
                fatnum = 2,
                fatsize = 9,
                voff = 0,
                vsize = 2880,
                vlabel = "BOOT144"
            ),
            noFs = false
        )

        val script = AutoexecBatGenerator.generateAutoexecBat(
            imageFilename = "BOOT.IMG",
            imageDirectoryPath = "C:/DOS/My Images",
            mountDrive = "A",
            hostProjectPath = "D:/Retro Games/Doom",
            hostProjectDrive = "C",
            launchCommand = "DOOM.EXE",
            spec = floppySpec,
            readOnly = true,
            autoSwitchDrive = true
        )

        assertTrue(script.contains("@echo off\r\n"))
        assertTrue(script.contains("mount C \"D:\\Retro Games\\Doom\"\r\n"))
        assertTrue(script.contains("imgmount A \"C:\\DOS\\My Images\\BOOT.IMG\" -size 512,18,2,80 -t floppy -ro\r\n"))
        assertTrue(script.contains("C:\r\n"))
        assertTrue(script.endsWith("DOOM.EXE\r\n"))
    }

    @Test
    fun `generateAutoexecBat switches to mount drive when no host project path is provided`() {
        val script = AutoexecBatGenerator.generateAutoexecBat(
            imageFilename = "DISK720.IMG",
            imageDirectoryPath = "",
            mountDrive = "A",
            hostProjectPath = "",
            autoSwitchDrive = true
        )

        assertFalse(script.contains("mount C "))
        assertTrue(script.contains("imgmount A DISK720.IMG -t floppy\r\n"))
        assertTrue(script.contains("A:\r\n"))
    }
}
