package com.example

import com.example.engine.DiskTemplates
import com.example.engine.DiskValidator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DiskTemplateTest {

    @Test
    fun `MS-DOS 3x template has correct historical initial state`() {
        val template = DiskTemplates.getTemplateByName("MS-DOS 3.x")
        assertNotNull("MS-DOS 3.x template must exist", template)
        template?.let {
            assertEquals("fd_720", it.diskType)
            assertEquals("FAT12", it.filesystem)
            assertEquals("MSDOS3", it.volumeLabel)
            assertEquals("2", it.spc) // 2 sectors per cluster (1024 bytes)
            assertEquals("2", it.fatCopies)
            assertEquals("112", it.rootDirEntries)
            assertFalse(it.noFs)
            assertEquals("A", it.dosBoxDevice)

            // Validate that the template itself passes validation
            val vResult = DiskValidator.validate(
                diskType = it.diskType,
                customSizeMiB = "",
                customChsC = "",
                customChsH = "",
                customChsS = "",
                noFs = it.noFs,
                filesystem = it.filesystem,
                spc = it.spc,
                fatCopies = it.fatCopies,
                rootDirEntries = it.rootDirEntries,
                customRootDir = it.rootDirEntries,
                dosBoxDevice = it.dosBoxDevice,
                volumeLabel = it.volumeLabel
            )
            assertTrue("Template MS-DOS 3.x must pass validation: ${vResult.summaryMessage}", vResult.isValid)
        }
    }

    @Test
    fun `MS-DOS 5-6 template has correct historical initial state`() {
        val template = DiskTemplates.getTemplateByName("MS-DOS 5/6")
        assertNotNull("MS-DOS 5/6 template must exist", template)
        template?.let {
            assertEquals("fd_1440", it.diskType)
            assertEquals("FAT12", it.filesystem)
            assertEquals("MSDOS6", it.volumeLabel)
            assertEquals("1", it.spc) // 1 sector per cluster (512 bytes)
            assertEquals("2", it.fatCopies)
            assertEquals("224", it.rootDirEntries)
            assertFalse(it.noFs)
            assertEquals("A", it.dosBoxDevice)

            val vResult = DiskValidator.validate(
                diskType = it.diskType,
                customSizeMiB = "",
                customChsC = "",
                customChsH = "",
                customChsS = "",
                noFs = it.noFs,
                filesystem = it.filesystem,
                spc = it.spc,
                fatCopies = it.fatCopies,
                rootDirEntries = it.rootDirEntries,
                customRootDir = it.rootDirEntries,
                dosBoxDevice = it.dosBoxDevice,
                volumeLabel = it.volumeLabel
            )
            assertTrue("Template MS-DOS 5/6 must pass validation: ${vResult.summaryMessage}", vResult.isValid)
        }
    }

    @Test
    fun `MS-DOS 20 MB HDD template has correct historical initial state`() {
        val template = DiskTemplates.getTemplateByName("MS-DOS 20 MB HDD")
        assertNotNull(template)
        template?.let {
            assertEquals("hd_st225", it.diskType)
            assertEquals("FAT16", it.filesystem)
            assertEquals("MSDOS20", it.volumeLabel)
            assertEquals("4", it.spc) // 4 sectors per cluster (2 KB)
            assertEquals("2", it.fatCopies)
            assertEquals("512", it.rootDirEntries)
            assertFalse(it.noFs)
            assertEquals("C", it.dosBoxDevice)

            val vResult = DiskValidator.validate(
                diskType = it.diskType,
                customSizeMiB = "",
                customChsC = "",
                customChsH = "",
                customChsS = "",
                noFs = it.noFs,
                filesystem = it.filesystem,
                spc = it.spc,
                fatCopies = it.fatCopies,
                rootDirEntries = it.rootDirEntries,
                customRootDir = it.rootDirEntries,
                dosBoxDevice = it.dosBoxDevice,
                volumeLabel = it.volumeLabel
            )
            assertTrue("Template MS-DOS 20 MB HDD must pass validation: ${vResult.summaryMessage}", vResult.isValid)
        }
    }

    @Test
    fun `MS-DOS 250 MB HDD template has correct historical initial state`() {
        val template = DiskTemplates.getTemplateByName("MS-DOS 250 MB HDD")
        assertNotNull(template)
        template?.let {
            assertEquals("hd_250", it.diskType)
            assertEquals("FAT16", it.filesystem)
            assertEquals("MSDOS250", it.volumeLabel)
            assertEquals("8", it.spc) // 8 sectors per cluster (4 KB)
            assertEquals("2", it.fatCopies)
            assertEquals("512", it.rootDirEntries)
            assertFalse(it.noFs)
            assertEquals("C", it.dosBoxDevice)

            val vResult = DiskValidator.validate(
                diskType = it.diskType,
                customSizeMiB = "",
                customChsC = "",
                customChsH = "",
                customChsS = "",
                noFs = it.noFs,
                filesystem = it.filesystem,
                spc = it.spc,
                fatCopies = it.fatCopies,
                rootDirEntries = it.rootDirEntries,
                customRootDir = it.rootDirEntries,
                dosBoxDevice = it.dosBoxDevice,
                volumeLabel = it.volumeLabel
            )
            assertTrue("Template MS-DOS 250 MB HDD must pass validation: ${vResult.summaryMessage}", vResult.isValid)
        }
    }

    @Test
    fun `Windows 31 template has correct historical initial state`() {
        val template = DiskTemplates.getTemplateByName("Windows 3.1")
        assertNotNull(template)
        template?.let {
            assertEquals("hd_250", it.diskType)
            assertEquals("FAT16", it.filesystem)
            assertEquals("WIN31", it.volumeLabel)
            assertEquals("8", it.spc)
            assertEquals("2", it.fatCopies)
            assertEquals("512", it.rootDirEntries)
            assertFalse(it.noFs)
            assertEquals("C", it.dosBoxDevice)

            val vResult = DiskValidator.validate(
                diskType = it.diskType,
                customSizeMiB = "",
                customChsC = "",
                customChsH = "",
                customChsS = "",
                noFs = it.noFs,
                filesystem = it.filesystem,
                spc = it.spc,
                fatCopies = it.fatCopies,
                rootDirEntries = it.rootDirEntries,
                customRootDir = it.rootDirEntries,
                dosBoxDevice = it.dosBoxDevice,
                volumeLabel = it.volumeLabel
            )
            assertTrue("Template Windows 3.1 must pass validation: ${vResult.summaryMessage}", vResult.isValid)
        }
    }

    @Test
    fun `Windows 95 template has correct historical initial state`() {
        val template = DiskTemplates.getTemplateByName("Windows 95")
        assertNotNull(template)
        template?.let {
            assertEquals("hd_520", it.diskType)
            assertEquals("FAT16", it.filesystem)
            assertEquals("WIN95", it.volumeLabel)
            assertEquals("16", it.spc) // 16 sectors per cluster (8 KB)
            assertEquals("2", it.fatCopies)
            assertEquals("512", it.rootDirEntries)
            assertFalse(it.noFs)
            assertEquals("C", it.dosBoxDevice)

            val vResult = DiskValidator.validate(
                diskType = it.diskType,
                customSizeMiB = "",
                customChsC = "",
                customChsH = "",
                customChsS = "",
                noFs = it.noFs,
                filesystem = it.filesystem,
                spc = it.spc,
                fatCopies = it.fatCopies,
                rootDirEntries = it.rootDirEntries,
                customRootDir = it.rootDirEntries,
                dosBoxDevice = it.dosBoxDevice,
                volumeLabel = it.volumeLabel
            )
            assertTrue("Template Windows 95 must pass validation: ${vResult.summaryMessage}", vResult.isValid)
        }
    }

    @Test
    fun `Windows 98 template has correct historical initial state`() {
        val template = DiskTemplates.getTemplateByName("Windows 98")
        assertNotNull(template)
        template?.let {
            assertEquals("hd_1gig", it.diskType)
            assertEquals("FAT16", it.filesystem)
            assertEquals("WIN98", it.volumeLabel)
            assertEquals("32", it.spc) // 32 sectors per cluster (16 KB)
            assertEquals("2", it.fatCopies)
            assertEquals("512", it.rootDirEntries)
            assertFalse(it.noFs)
            assertEquals("C", it.dosBoxDevice)

            val vResult = DiskValidator.validate(
                diskType = it.diskType,
                customSizeMiB = "",
                customChsC = "",
                customChsH = "",
                customChsS = "",
                noFs = it.noFs,
                filesystem = it.filesystem,
                spc = it.spc,
                fatCopies = it.fatCopies,
                rootDirEntries = it.rootDirEntries,
                customRootDir = it.rootDirEntries,
                dosBoxDevice = it.dosBoxDevice,
                volumeLabel = it.volumeLabel
            )
            assertTrue("Template Windows 98 must pass validation: ${vResult.summaryMessage}", vResult.isValid)
        }
    }

    @Test
    fun `all Quick Presets have valid configurations and match expected specifications`() {
        DiskTemplates.QUICK_PRESETS.forEach { qp ->
            val vResult = DiskValidator.validate(
                diskType = qp.diskType,
                customSizeMiB = "",
                customChsC = "",
                customChsH = "",
                customChsS = "",
                noFs = qp.noFs,
                filesystem = qp.filesystem,
                spc = qp.spc,
                fatCopies = qp.fatCopies,
                rootDirEntries = qp.rootDirEntries,
                customRootDir = qp.rootDirEntries,
                dosBoxDevice = qp.dosBoxDevice,
                volumeLabel = qp.volumeLabel
            )
            assertTrue("Quick Preset '${qp.name}' must be valid: ${vResult.summaryMessage}", vResult.isValid)
        }
    }
}
