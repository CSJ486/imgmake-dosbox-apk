package com.example

import com.example.engine.DiskValidator
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DiskValidatorTest {

    private fun baseValidFloppy() = DiskValidator.validate(
        diskType = "fd_1440",
        customSizeMiB = "",
        customChsC = "",
        customChsH = "",
        customChsS = "",
        noFs = false,
        filesystem = "FAT12",
        spc = "1",
        fatCopies = "2",
        rootDirEntries = "224",
        customRootDir = "224",
        dosBoxDevice = "A",
        volumeLabel = "TEST144"
    )

    private fun baseValidHdd() = DiskValidator.validate(
        diskType = "hd_250",
        customSizeMiB = "",
        customChsC = "",
        customChsH = "",
        customChsS = "",
        noFs = false,
        filesystem = "FAT16",
        spc = "8",
        fatCopies = "2",
        rootDirEntries = "512",
        customRootDir = "512",
        dosBoxDevice = "C",
        volumeLabel = "TEST250"
    )

    @Test
    fun `valid default configs pass validation`() {
        val floppyResult = baseValidFloppy()
        assertTrue("Floppy should be valid: ${floppyResult.summaryMessage}", floppyResult.isValid)
        assertTrue(floppyResult.errors.isEmpty())

        val hddResult = baseValidHdd()
        assertTrue("HDD should be valid: ${hddResult.summaryMessage}", hddResult.isValid)
        assertTrue(hddResult.errors.isEmpty())
    }

    // --- Custom HDD Size and CHS Validation ---

    @Test
    fun `custom HDD valid size in MiB passes`() {
        val result = DiskValidator.validate(
            diskType = "hd",
            customSizeMiB = "100",
            customChsC = "",
            customChsH = "",
            customChsS = "",
            noFs = false,
            filesystem = "FAT16",
            spc = "4",
            fatCopies = "2",
            rootDirEntries = "512",
            customRootDir = "512",
            dosBoxDevice = "C",
            volumeLabel = "CUSTOMHD"
        )
        assertTrue("Custom 100 MiB HDD should be valid", result.isValid)
    }

    @Test
    fun `custom HDD invalid size fails`() {
        // Size <= 0
        val zeroResult = DiskValidator.validate(
            diskType = "hd", customSizeMiB = "0", customChsC = "", customChsH = "", customChsS = "",
            noFs = false, filesystem = "FAT16", spc = "4", fatCopies = "2", rootDirEntries = "512",
            customRootDir = "512", dosBoxDevice = "C", volumeLabel = "HDD"
        )
        assertFalse(zeroResult.isValid)
        assertNotNull(zeroResult.errorFor("customSizeMiB"))

        // Size > 2048 MiB
        val hugeResult = DiskValidator.validate(
            diskType = "hd", customSizeMiB = "4096", customChsC = "", customChsH = "", customChsS = "",
            noFs = false, filesystem = "FAT16", spc = "4", fatCopies = "2", rootDirEntries = "512",
            customRootDir = "512", dosBoxDevice = "C", volumeLabel = "HDD"
        )
        assertFalse(hugeResult.isValid)
        assertNotNull(hugeResult.errorFor("customSizeMiB"))

        // Non-numeric
        val nanResult = DiskValidator.validate(
            diskType = "hd", customSizeMiB = "abc", customChsC = "", customChsH = "", customChsS = "",
            noFs = false, filesystem = "FAT16", spc = "4", fatCopies = "2", rootDirEntries = "512",
            customRootDir = "512", dosBoxDevice = "C", volumeLabel = "HDD"
        )
        assertFalse(nanResult.isValid)
        assertNotNull(nanResult.errorFor("customSizeMiB"))
    }

    @Test
    fun `custom HDD manual CHS geometry validation`() {
        // Valid CHS
        val validChs = DiskValidator.validate(
            diskType = "hd", customSizeMiB = "", customChsC = "615", customChsH = "4", customChsS = "17",
            noFs = false, filesystem = "FAT16", spc = "4", fatCopies = "2", rootDirEntries = "512",
            customRootDir = "512", dosBoxDevice = "C", volumeLabel = "ST225"
        )
        assertTrue("Valid CHS should pass", validChs.isValid)

        // Invalid Cylinders (> 1024 or <= 0 or blank)
        val badC = DiskValidator.validate(
            diskType = "hd", customSizeMiB = "", customChsC = "2000", customChsH = "4", customChsS = "17",
            noFs = false, filesystem = "FAT16", spc = "4", fatCopies = "2", rootDirEntries = "512",
            customRootDir = "512", dosBoxDevice = "C", volumeLabel = "TEST"
        )
        assertFalse(badC.isValid)
        assertNotNull(badC.errorFor("customChsC"))

        // Invalid Heads (> 255 or <= 0)
        val badH = DiskValidator.validate(
            diskType = "hd", customSizeMiB = "", customChsC = "100", customChsH = "300", customChsS = "17",
            noFs = false, filesystem = "FAT16", spc = "4", fatCopies = "2", rootDirEntries = "512",
            customRootDir = "512", dosBoxDevice = "C", volumeLabel = "TEST"
        )
        assertFalse(badH.isValid)
        assertNotNull(badH.errorFor("customChsH"))

        // Invalid Sectors (must be 1..63)
        val badS = DiskValidator.validate(
            diskType = "hd", customSizeMiB = "", customChsC = "100", customChsH = "16", customChsS = "64",
            noFs = false, filesystem = "FAT16", spc = "4", fatCopies = "2", rootDirEntries = "512",
            customRootDir = "512", dosBoxDevice = "C", volumeLabel = "TEST"
        )
        assertFalse(badS.isValid)
        assertNotNull(badS.errorFor("customChsS"))

        val zeroS = DiskValidator.validate(
            diskType = "hd", customSizeMiB = "", customChsC = "100", customChsH = "16", customChsS = "0",
            noFs = false, filesystem = "FAT16", spc = "4", fatCopies = "2", rootDirEntries = "512",
            customRootDir = "512", dosBoxDevice = "C", volumeLabel = "TEST"
        )
        assertFalse(zeroS.isValid)
        assertNotNull(zeroS.errorFor("customChsS"))
    }

    // --- Filesystem Types (FAT12, FAT16, none) Validation ---

    @Test
    fun `FAT16 on small floppy fails validation due to cluster count limit`() {
        val result = DiskValidator.validate(
            diskType = "fd_1440", customSizeMiB = "", customChsC = "", customChsH = "", customChsS = "",
            noFs = false, filesystem = "FAT16", spc = "1", fatCopies = "2", rootDirEntries = "224",
            customRootDir = "224", dosBoxDevice = "A", volumeLabel = "BAD144"
        )
        assertFalse("FAT16 requires at least 4,085 clusters; floppy is too small", result.isValid)
        assertNotNull(result.errorFor("filesystem"))
    }

    @Test
    fun `FAT12 on 250 MB HDD fails validation`() {
        val result = DiskValidator.validate(
            diskType = "hd_250", customSizeMiB = "", customChsC = "", customChsH = "", customChsS = "",
            noFs = false, filesystem = "FAT12", spc = "4", fatCopies = "2", rootDirEntries = "512",
            customRootDir = "512", dosBoxDevice = "C", volumeLabel = "BADHD"
        )
        assertFalse("FAT12 cannot address clusters on a 250 MB disk", result.isValid)
        assertTrue(result.errors.any { it.field == "filesystem" || it.field == "spc" })
    }

    @Test
    fun `none filesystem with -nofs passes`() {
        val result = DiskValidator.validate(
            diskType = "hd_250", customSizeMiB = "", customChsC = "", customChsH = "", customChsS = "",
            noFs = true, filesystem = "FAT16", spc = "8", fatCopies = "2", rootDirEntries = "512",
            customRootDir = "512", dosBoxDevice = "2", volumeLabel = ""
        )
        assertTrue("Raw disk with no filesystem (-nofs) and device 2 must be valid", result.isValid)
    }

    // --- Sectors Per Cluster (SPC) Validation ---

    @Test
    fun `sectors per cluster valid and invalid powers of two`() {
        // Valid powers of 2 with appropriately-sized disks
        // SPC 1, 2, 4 on 20 MB HDD (41,803 clusters, fits within FAT16 limits 4085..65524)
        listOf("1", "2", "4", "Auto").forEach { validSpc ->
            val res = DiskValidator.validate(
                diskType = "hd_st225", customSizeMiB = "", customChsC = "", customChsH = "", customChsS = "",
                noFs = false, filesystem = "FAT16", spc = validSpc, fatCopies = "2", rootDirEntries = "512",
                customRootDir = "512", dosBoxDevice = "C", volumeLabel = "TEST"
            )
            assertNull("SPC $validSpc should be valid on 20 MB HDD", res.errorFor("spc"))
        }

        // SPC 8, 16, 32 on 250 MB / 520 MB HDD
        listOf("8", "16", "32").forEach { validSpc ->
            val res = DiskValidator.validate(
                diskType = "hd_250", customSizeMiB = "", customChsC = "", customChsH = "", customChsS = "",
                noFs = false, filesystem = "FAT16", spc = validSpc, fatCopies = "2", rootDirEntries = "512",
                customRootDir = "512", dosBoxDevice = "C", volumeLabel = "TEST"
            )
            assertNull("SPC $validSpc should be valid on 250 MB HDD", res.errorFor("spc"))
        }

        // SPC 64, 128 on 2 GB HDD
        listOf("64", "128").forEach { validSpc ->
            val res = DiskValidator.validate(
                diskType = "hd_2gig", customSizeMiB = "", customChsC = "", customChsH = "", customChsS = "",
                noFs = false, filesystem = "FAT16", spc = validSpc, fatCopies = "2", rootDirEntries = "512",
                customRootDir = "512", dosBoxDevice = "C", volumeLabel = "TEST"
            )
            assertNull("SPC $validSpc should be valid on 2 GB HDD", res.errorFor("spc"))
        }

        // Invalid non-power-of-two or out-of-range values: 3, 5, 0, -1, 256, "abc"
        listOf("3", "5", "0", "-1", "256", "abc").forEach { invalidSpc ->
            val res = DiskValidator.validate(
                diskType = "hd_250", customSizeMiB = "", customChsC = "", customChsH = "", customChsS = "",
                noFs = false, filesystem = "Auto", spc = invalidSpc, fatCopies = "2", rootDirEntries = "512",
                customRootDir = "512", dosBoxDevice = "C", volumeLabel = "TEST"
            )
            assertFalse("SPC $invalidSpc should fail", res.isValid)
            assertNotNull("SPC $invalidSpc must have an error", res.errorFor("spc"))
        }

        // Test cluster limit rule: SPC 1 on 250 MB HDD produces ~492k clusters which exceeds 65524 FAT16 limit
        val exceededClusterRes = DiskValidator.validate(
            diskType = "hd_250", customSizeMiB = "", customChsC = "", customChsH = "", customChsS = "",
            noFs = false, filesystem = "FAT16", spc = "1", fatCopies = "2", rootDirEntries = "512",
            customRootDir = "512", dosBoxDevice = "C", volumeLabel = "TEST"
        )
        assertFalse(exceededClusterRes.isValid)
        assertNotNull(exceededClusterRes.errorFor("spc"))
    }

    // --- FAT Copies Validation ---

    @Test
    fun `FAT copies validation`() {
        // Valid: 1, 2, 3, 4
        listOf("1", "2", "3", "4").forEach { copies ->
            val res = DiskValidator.validate(
                diskType = "hd_250", customSizeMiB = "", customChsC = "", customChsH = "", customChsS = "",
                noFs = false, filesystem = "FAT16", spc = "8", fatCopies = copies, rootDirEntries = "512",
                customRootDir = "512", dosBoxDevice = "C", volumeLabel = "TEST"
            )
            assertNull("FAT copies $copies should be valid", res.errorFor("fatCopies"))
        }

        // Invalid: 0, 5, -1, abc
        listOf("0", "5", "-1", "abc", "").forEach { badCopies ->
            val res = DiskValidator.validate(
                diskType = "hd_250", customSizeMiB = "", customChsC = "", customChsH = "", customChsS = "",
                noFs = false, filesystem = "FAT16", spc = "8", fatCopies = badCopies, rootDirEntries = "512",
                customRootDir = "512", dosBoxDevice = "C", volumeLabel = "TEST"
            )
            assertFalse("FAT copies $badCopies should fail", res.isValid)
            assertNotNull(res.errorFor("fatCopies"))
        }
    }

    // --- Root Directory Entries Validation ---

    @Test
    fun `root directory entries validation`() {
        // Valid: Auto, 56, 112, 224, 512, 1024
        listOf("Auto", "112", "224", "512", "1024").forEach { rtent ->
            val res = DiskValidator.validate(
                diskType = "hd_250", customSizeMiB = "", customChsC = "", customChsH = "", customChsS = "",
                noFs = false, filesystem = "FAT16", spc = "8", fatCopies = "2", rootDirEntries = rtent,
                customRootDir = rtent, dosBoxDevice = "C", volumeLabel = "TEST"
            )
            assertNull("Root entries $rtent should be valid", res.errorFor("rootDirEntries"))
        }

        // Invalid: Not multiple of 16 (e.g. 50, 113)
        val notMultiple = DiskValidator.validate(
            diskType = "hd_250", customSizeMiB = "", customChsC = "", customChsH = "", customChsS = "",
            noFs = false, filesystem = "FAT16", spc = "8", fatCopies = "2", rootDirEntries = "50",
            customRootDir = "50", dosBoxDevice = "C", volumeLabel = "TEST"
        )
        assertFalse("Root entries not multiple of 16 must fail", notMultiple.isValid)
        assertNotNull(notMultiple.errorFor("rootDirEntries"))

        // Invalid: Out of range (< 16 or > 4096)
        val tooSmall = DiskValidator.validate(
            diskType = "hd_250", customSizeMiB = "", customChsC = "", customChsH = "", customChsS = "",
            noFs = false, filesystem = "FAT16", spc = "8", fatCopies = "2", rootDirEntries = "8",
            customRootDir = "8", dosBoxDevice = "C", volumeLabel = "TEST"
        )
        assertFalse(tooSmall.isValid)
        assertNotNull(tooSmall.errorFor("rootDirEntries"))
    }

    // --- DOSBox Device Selection Validation ---

    @Test
    fun `DOSBox device selection for raw vs formatted images`() {
        // Formatted image with device "2" or "3" should fail (numbers are only for -nofs)
        val badFormatted = DiskValidator.validate(
            diskType = "hd_250", customSizeMiB = "", customChsC = "", customChsH = "", customChsS = "",
            noFs = false, filesystem = "FAT16", spc = "8", fatCopies = "2", rootDirEntries = "512",
            customRootDir = "512", dosBoxDevice = "2", volumeLabel = "TEST"
        )
        assertFalse(badFormatted.isValid)
        assertNotNull(badFormatted.errorFor("dosBoxDevice"))

        // Formatted image with valid drive letter (A..H) passes
        listOf("A", "B", "C", "D", "E", "F", "G", "H").forEach { drive ->
            val res = DiskValidator.validate(
                diskType = "hd_250", customSizeMiB = "", customChsC = "", customChsH = "", customChsS = "",
                noFs = false, filesystem = "FAT16", spc = "8", fatCopies = "2", rootDirEntries = "512",
                customRootDir = "512", dosBoxDevice = drive, volumeLabel = "TEST"
            )
            assertNull("Drive $drive should be valid", res.errorFor("dosBoxDevice"))
        }

        // -nofs raw image with drive letter instead of 2 or 3 should fail
        val badRaw = DiskValidator.validate(
            diskType = "hd_250", customSizeMiB = "", customChsC = "", customChsH = "", customChsS = "",
            noFs = true, filesystem = "FAT16", spc = "8", fatCopies = "2", rootDirEntries = "512",
            customRootDir = "512", dosBoxDevice = "C", volumeLabel = ""
        )
        assertFalse(badRaw.isValid)
        assertNotNull(badRaw.errorFor("dosBoxDevice"))

        // -nofs raw image with 2 or 3 passes
        listOf("2", "3").forEach { dev ->
            val res = DiskValidator.validate(
                diskType = "hd_250", customSizeMiB = "", customChsC = "", customChsH = "", customChsS = "",
                noFs = true, filesystem = "FAT16", spc = "8", fatCopies = "2", rootDirEntries = "512",
                customRootDir = "512", dosBoxDevice = dev, volumeLabel = ""
            )
            assertNull("Device $dev should be valid for -nofs", res.errorFor("dosBoxDevice"))
        }
    }

    // --- Volume Label & Filename Validation ---

    @Test
    fun `volume label validation`() {
        // Label > 11 chars
        val tooLong = DiskValidator.validate(
            diskType = "fd_1440", customSizeMiB = "", customChsC = "", customChsH = "", customChsS = "",
            noFs = false, filesystem = "FAT12", spc = "1", fatCopies = "2", rootDirEntries = "224",
            customRootDir = "224", dosBoxDevice = "A", volumeLabel = "TOOLONGNAME123"
        )
        assertFalse(tooLong.isValid)
        assertNotNull(tooLong.errorFor("volumeLabel"))

        // Label with forbidden chars
        val badChars = DiskValidator.validate(
            diskType = "fd_1440", customSizeMiB = "", customChsC = "", customChsH = "", customChsS = "",
            noFs = false, filesystem = "FAT12", spc = "1", fatCopies = "2", rootDirEntries = "224",
            customRootDir = "224", dosBoxDevice = "A", volumeLabel = "MY*DISK"
        )
        assertFalse(badChars.isValid)
        assertNotNull(badChars.errorFor("volumeLabel"))
    }
}
