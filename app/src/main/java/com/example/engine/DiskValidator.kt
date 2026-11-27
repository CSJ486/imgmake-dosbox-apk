package com.example.engine

data class ValidationError(
    val field: String,
    val message: String
)

data class ValidationResult(
    val isValid: Boolean,
    val errors: List<ValidationError> = emptyList(),
    val warnings: List<String> = emptyList()
) {
    fun errorFor(field: String): String? = errors.firstOrNull { it.field == field }?.message
    
    fun hasError(field: String): Boolean = errors.any { it.field == field }

    val summaryMessage: String
        get() = if (isValid) "Configuration is valid" else errors.joinToString("; ") { it.message }
}

object DiskValidator {

    private val FORBIDDEN_LABEL_CHARS = setOf('*', '?', '/', '\\', '|', '.', ',', ';', ':', '+', '=', '[', ']', '<', '>', '"')
    private val VALID_SPCS = setOf(1, 2, 4, 8, 16, 32, 64, 128)
    private val VALID_DRIVE_LETTERS = setOf("A", "B", "C", "D", "E", "F", "G", "H")
    private val VALID_RAW_DEVICES = setOf("2", "3")

    fun validate(
        diskType: String,
        customSizeMiB: String,
        customChsC: String,
        customChsH: String,
        customChsS: String,
        noFs: Boolean,
        filesystem: String,
        spc: String,
        fatCopies: String,
        rootDirEntries: String,
        customRootDir: String,
        dosBoxDevice: String,
        volumeLabel: String,
        imgFilename: String = "IMGMAKE.IMG",
        batFilename: String = "IMGMAKE.BAT",
        zipFilename: String = "IMGMAKE.ZIP"
    ): ValidationResult {
        val errors = mutableListOf<ValidationError>()
        val warnings = mutableListOf<String>()

        // 1. Filenames validation
        if (imgFilename.isBlank()) {
            errors.add(ValidationError("imgFilename", "IMG filename cannot be empty"))
        } else if (!imgFilename.endsWith(".IMG", ignoreCase = true)) {
            errors.add(ValidationError("imgFilename", "IMG filename must end with .IMG"))
        }

        if (batFilename.isBlank()) {
            errors.add(ValidationError("batFilename", "BAT filename cannot be empty"))
        } else if (!batFilename.endsWith(".BAT", ignoreCase = true)) {
            errors.add(ValidationError("batFilename", "BAT filename must end with .BAT"))
        }

        if (zipFilename.isBlank()) {
            errors.add(ValidationError("zipFilename", "ZIP filename cannot be empty"))
        } else if (!zipFilename.endsWith(".ZIP", ignoreCase = true)) {
            errors.add(ValidationError("zipFilename", "ZIP filename must end with .ZIP"))
        }

        // 2. Geometry & Custom HDD validation
        var cylinders = 0
        var heads = 0
        var sectors = 0
        var isHdd = false

        when (diskType) {
            "fd_160" -> { cylinders = 40; heads = 1; sectors = 8 }
            "fd_180" -> { cylinders = 40; heads = 1; sectors = 9 }
            "fd_200" -> { cylinders = 40; heads = 1; sectors = 10 }
            "fd_320" -> { cylinders = 40; heads = 2; sectors = 8 }
            "fd_360" -> { cylinders = 40; heads = 2; sectors = 9 }
            "fd_400" -> { cylinders = 40; heads = 2; sectors = 10 }
            "fd_720" -> { cylinders = 80; heads = 2; sectors = 9 }
            "fd_1200" -> { cylinders = 80; heads = 2; sectors = 15 }
            "fd_1440" -> { cylinders = 80; heads = 2; sectors = 18 }
            "fd_2880" -> { cylinders = 80; heads = 2; sectors = 36 }
            "hd_250" -> { cylinders = 489; heads = 16; sectors = 63; isHdd = true }
            "hd_520" -> { cylinders = 1023; heads = 16; sectors = 63; isHdd = true }
            "hd_1gig" -> { cylinders = 1023; heads = 32; sectors = 63; isHdd = true }
            "hd_2gig" -> { cylinders = 1023; heads = 64; sectors = 63; isHdd = true }
            "hd_st251" -> { cylinders = 820; heads = 6; sectors = 17; isHdd = true }
            "hd_st225" -> { cylinders = 615; heads = 4; sectors = 17; isHdd = true }
            "hd" -> {
                isHdd = true
                if (customSizeMiB.isNotBlank()) {
                    val sizeInt = customSizeMiB.toIntOrNull()
                    if (sizeInt == null) {
                        errors.add(ValidationError("customSizeMiB", "Custom HDD size must be a valid whole number"))
                    } else if (sizeInt <= 0) {
                        errors.add(ValidationError("customSizeMiB", "Custom HDD size must be at least 1 MiB"))
                    } else if (sizeInt > 2048) {
                        errors.add(ValidationError("customSizeMiB", "Custom HDD size cannot exceed 2048 MiB for FAT16 DOS images"))
                    } else {
                        // Compute standard CHS from size
                        val targetChs = sizeInt * 2048L
                        var h = 2
                        while (h * 63L * 1023L < targetChs) { h = h shl 1 }
                        if (h > 65) h = 65
                        var sct = 8
                        while (h * sct * 1023L < targetChs) { sct = sct shl 1 }
                        if (sct > 63) sct = 63
                        var c = (targetChs / (h * sct)).toInt()
                        if (c > 1023) c = 1023
                        cylinders = c
                        heads = h
                        sectors = sct
                    }
                } else {
                    // Manual CHS mode
                    if (customChsC.isBlank()) {
                        errors.add(ValidationError("customChsC", "Cylinders (C) is required"))
                    } else {
                        val cInt = customChsC.toIntOrNull()
                        if (cInt == null || cInt <= 0) {
                            errors.add(ValidationError("customChsC", "Cylinders must be a positive integer (1–1024)"))
                        } else if (cInt > 1024) {
                            errors.add(ValidationError("customChsC", "Cylinders cannot exceed 1024 for standard DOS disk images"))
                        } else {
                            cylinders = cInt
                        }
                    }

                    if (customChsH.isBlank()) {
                        errors.add(ValidationError("customChsH", "Heads (H) is required"))
                    } else {
                        val hInt = customChsH.toIntOrNull()
                        if (hInt == null || hInt <= 0) {
                            errors.add(ValidationError("customChsH", "Heads must be a positive integer (1–255)"))
                        } else if (hInt > 255) {
                            errors.add(ValidationError("customChsH", "Heads cannot exceed 255"))
                        } else {
                            heads = hInt
                        }
                    }

                    if (customChsS.isBlank()) {
                        errors.add(ValidationError("customChsS", "Sectors per track (S) is required"))
                    } else {
                        val sInt = customChsS.toIntOrNull()
                        if (sInt == null || sInt < 1 || sInt > 63) {
                            errors.add(ValidationError("customChsS", "Sectors per track must be between 1 and 63"))
                        } else {
                            sectors = sInt
                        }
                    }
                }
            }
            else -> {
                errors.add(ValidationError("diskType", "Unknown disk type: $diskType"))
            }
        }

        val totalSectors = cylinders.toLong() * heads * sectors
        if (diskType == "hd" && cylinders > 0 && heads > 0 && sectors > 0) {
            if (totalSectors < 64L) {
                errors.add(ValidationError("geometry", "Disk geometry is too small (< 64 sectors)"))
            }
        }

        // 3. DOSBox Device Selection
        if (noFs) {
            if (dosBoxDevice !in VALID_RAW_DEVICES) {
                errors.add(ValidationError("dosBoxDevice", "For raw images (-nofs), DOSBox device must be 2 (Primary/Master) or 3 (Primary/Slave)"))
            }
        } else {
            if (dosBoxDevice in VALID_RAW_DEVICES) {
                errors.add(ValidationError("dosBoxDevice", "Device numbers (2, 3) are only for raw images (-nofs). Use drive letters (A:–H:)"))
            } else if (dosBoxDevice.uppercase() !in VALID_DRIVE_LETTERS) {
                errors.add(ValidationError("dosBoxDevice", "DOSBox drive letter must be between A and H"))
            }
        }

        // 4. Filesystem validation (only when noFs == false)
        if (!noFs) {
            // Volume label
            if (volumeLabel.length > 11) {
                errors.add(ValidationError("volumeLabel", "Volume label cannot exceed 11 characters"))
            }
            val hasForbiddenChar = volumeLabel.any { it in FORBIDDEN_LABEL_CHARS }
            if (hasForbiddenChar) {
                errors.add(ValidationError("volumeLabel", "Volume label contains invalid characters (cannot contain / \\ : * ? \" < > | , ; + = [ ])"))
            }

            // FAT copies
            val fatCopiesInt = fatCopies.toIntOrNull()
            if (fatCopiesInt == null) {
                errors.add(ValidationError("fatCopies", "FAT copies must be a valid number"))
            } else if (fatCopiesInt < 1 || fatCopiesInt > 4) {
                errors.add(ValidationError("fatCopies", "FAT copies must be between 1 and 4 (standard is 2)"))
            }

            // Root directory entries
            val resolvedRootDirStr = if (rootDirEntries == "Custom") customRootDir else if (rootDirEntries != "Auto") rootDirEntries else ""
            if (resolvedRootDirStr.isNotBlank()) {
                val rtentInt = resolvedRootDirStr.toIntOrNull()
                if (rtentInt == null) {
                    errors.add(ValidationError("rootDirEntries", "Root directory entries must be a valid whole number"))
                } else if (rtentInt < 16 || rtentInt > 4096) {
                    errors.add(ValidationError("rootDirEntries", "Root directory entries must be between 16 and 4096"))
                } else if (rtentInt % 16 != 0) {
                    errors.add(ValidationError("rootDirEntries", "Root directory entries must be a multiple of 16 (each 512B sector holds 16 entries)"))
                }
            } else if (rootDirEntries == "Custom" && customRootDir.isBlank()) {
                errors.add(ValidationError("rootDirEntries", "Custom root directory entries cannot be empty"))
            }

            // Sectors Per Cluster (SPC)
            var chosenSpc: Int? = null
            if (spc != "Auto") {
                val spcInt = spc.toIntOrNull()
                if (spcInt == null || spcInt !in VALID_SPCS) {
                    errors.add(ValidationError("spc", "Sectors per cluster must be a power of 2 between 1 and 128 (1, 2, 4, 8, 16, 32, 64, 128)"))
                } else {
                    chosenSpc = spcInt
                }
            }

            // Filesystem type and size compatibility
            val voff = if (isHdd) sectors.toLong() else 0L
            val vsize = (totalSectors - voff).coerceAtLeast(0L)

            if (filesystem !in setOf("Auto", "FAT12", "FAT16")) {
                errors.add(ValidationError("filesystem", "Filesystem must be Auto, FAT12, or FAT16"))
            } else if (totalSectors > 0L) {
                if (filesystem == "FAT16") {
                    // FAT16 minimum cluster count requirement: at least 4,085 clusters
                    val effectiveSpc = chosenSpc ?: 1
                    val potentialClusters = vsize / effectiveSpc
                    if (potentialClusters < 4085L) {
                        errors.add(ValidationError("filesystem", "Disk size (${vsize * 512 / 1024} KB) is too small for FAT16 (minimum 4,085 clusters required). Select FAT12 or Auto"))
                    }
                } else if (filesystem == "FAT12") {
                    // FAT12 maximum cluster count requirement: at most 4,084 data clusters
                    // Max capacity even with SPC=128 is 4084 * 128 = 522,752 sectors (~255 MiB)
                    if (vsize > 4084L * 128L) {
                        errors.add(ValidationError("filesystem", "Disk size exceeds maximum possible FAT12 capacity (~255 MiB). Select FAT16"))
                    } else if (chosenSpc != null) {
                        val clusters = vsize / chosenSpc
                        if (clusters > 4084L) {
                            errors.add(ValidationError("spc", "Cluster count ($clusters) exceeds FAT12 maximum (4,084 clusters). Increase sectors per cluster or choose FAT16"))
                        }
                    }
                }

                // Check upper limit of FAT16 with selected SPC (65,524 clusters)
                if ((filesystem == "FAT16" || (filesystem == "Auto" && vsize >= 24576L)) && chosenSpc != null) {
                    val clusters = vsize / chosenSpc
                    if (clusters > 65524L) {
                        errors.add(ValidationError("spc", "Cluster count ($clusters) exceeds FAT16 limit (65,524 clusters). Increase sectors per cluster"))
                    }
                }
            }
        }

        return ValidationResult(
            isValid = errors.isEmpty(),
            errors = errors,
            warnings = warnings
        )
    }
}
