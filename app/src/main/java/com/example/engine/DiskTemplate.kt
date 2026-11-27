package com.example.engine

/**
 * Historical OS templates and quick disk presets for DOS/Windows disk creation.
 */
data class OsTemplatePreset(
    val id: String,
    val name: String,
    val diskType: String,
    val filesystem: String, // "FAT12" or "FAT16"
    val volumeLabel: String,
    val spc: String, // Sectors per cluster: "1", "2", "4", "8", "16", "32", "64"
    val fatCopies: String, // Typically "2"
    val rootDirEntries: String, // "56", "112", "224", "512", etc.
    val noFs: Boolean = false,
    val dosBoxDevice: String = "C",
    val description: String = ""
)

data class QuickPreset(
    val id: String,
    val name: String,
    val diskType: String,
    val filesystem: String,
    val volumeLabel: String,
    val spc: String,
    val fatCopies: String,
    val rootDirEntries: String,
    val noFs: Boolean = false,
    val dosBoxDevice: String = "C",
    val description: String = ""
)

object DiskTemplates {

    val TEMPLATES: List<OsTemplatePreset> = listOf(
        OsTemplatePreset(
            id = "msdos_3x",
            name = "MS-DOS 3.x",
            diskType = "fd_720",
            filesystem = "FAT12",
            volumeLabel = "MSDOS3",
            spc = "2", // 1024 bytes per cluster (historical standard for 720 KB)
            fatCopies = "2",
            rootDirEntries = "112", // 112 root directory entries for 720 KB 3.5" DD
            noFs = false,
            dosBoxDevice = "A",
            description = "720 KB 3.5\" DD floppy, FAT12, 2 sectors/cluster, 112 root entries, drive A:"
        ),
        OsTemplatePreset(
            id = "msdos_56",
            name = "MS-DOS 5/6",
            diskType = "fd_1440",
            filesystem = "FAT12",
            volumeLabel = "MSDOS6",
            spc = "1", // 512 bytes per cluster (historical standard for 1.44 MB)
            fatCopies = "2",
            rootDirEntries = "224", // 224 root directory entries for 1.44 MB 3.5" HD
            noFs = false,
            dosBoxDevice = "A",
            description = "1.44 MB 3.5\" HD floppy, FAT12, 1 sector/cluster, 224 root entries, drive A:"
        ),
        OsTemplatePreset(
            id = "msdos_20mb",
            name = "MS-DOS 20 MB HDD",
            diskType = "hd_st225",
            filesystem = "FAT16",
            volumeLabel = "MSDOS20",
            spc = "4", // 2 KB clusters (standard for 16-32 MB FAT16 partitions)
            fatCopies = "2",
            rootDirEntries = "512", // Standard 512 root entries for FAT16 hard disks
            noFs = false,
            dosBoxDevice = "C",
            description = "20 MB Seagate ST-225 HDD geometry, FAT16, 4 sectors/cluster, 512 root entries, drive C:"
        ),
        OsTemplatePreset(
            id = "msdos_250mb",
            name = "MS-DOS 250 MB HDD",
            diskType = "hd_250",
            filesystem = "FAT16",
            volumeLabel = "MSDOS250",
            spc = "8", // 4 KB clusters (standard for 128-256 MB FAT16 partitions)
            fatCopies = "2",
            rootDirEntries = "512",
            noFs = false,
            dosBoxDevice = "C",
            description = "250 MB IDE HDD geometry, FAT16, 8 sectors/cluster, 512 root entries, drive C:"
        ),
        OsTemplatePreset(
            id = "win_31",
            name = "Windows 3.1",
            diskType = "hd_250",
            filesystem = "FAT16",
            volumeLabel = "WIN31",
            spc = "8", // 4 KB clusters
            fatCopies = "2",
            rootDirEntries = "512",
            noFs = false,
            dosBoxDevice = "C",
            description = "250 MB hard disk, FAT16, 8 sectors/cluster, 512 root entries, configured for Windows 3.1"
        ),
        OsTemplatePreset(
            id = "win_95",
            name = "Windows 95",
            diskType = "hd_520",
            filesystem = "FAT16",
            volumeLabel = "WIN95",
            spc = "16", // 8 KB clusters (standard for 256-512 MB FAT16)
            fatCopies = "2",
            rootDirEntries = "512",
            noFs = false,
            dosBoxDevice = "C",
            description = "520 MB hard disk, FAT16, 16 sectors/cluster, 512 root entries, drive C:"
        ),
        OsTemplatePreset(
            id = "win_98",
            name = "Windows 98",
            diskType = "hd_1gig",
            filesystem = "FAT16",
            volumeLabel = "WIN98",
            spc = "32", // 16 KB clusters (standard for 1-2 GB FAT16)
            fatCopies = "2",
            rootDirEntries = "512",
            noFs = false,
            dosBoxDevice = "C",
            description = "1 GB hard disk, FAT16, 32 sectors/cluster, 512 root entries, drive C:"
        )
    )

    val QUICK_PRESETS: List<QuickPreset> = listOf(
        QuickPreset(
            id = "qp_720k",
            name = "720 KB DOS floppy",
            diskType = "fd_720",
            filesystem = "FAT12",
            volumeLabel = "FLOPPY720",
            spc = "2",
            fatCopies = "2",
            rootDirEntries = "112",
            noFs = false,
            dosBoxDevice = "A",
            description = "720 KB 3.5\" DD floppy (80 cyl, 2 heads, 9 sectors)"
        ),
        QuickPreset(
            id = "qp_144m",
            name = "1.44 MB DOS floppy",
            diskType = "fd_1440",
            filesystem = "FAT12",
            volumeLabel = "FLOPPY144",
            spc = "1",
            fatCopies = "2",
            rootDirEntries = "224",
            noFs = false,
            dosBoxDevice = "A",
            description = "1.44 MB 3.5\" HD floppy (80 cyl, 2 heads, 18 sectors)"
        ),
        QuickPreset(
            id = "qp_288m",
            name = "2.88 MB DOS floppy",
            diskType = "fd_2880",
            filesystem = "FAT12",
            volumeLabel = "FLOPPY288",
            spc = "2",
            fatCopies = "2",
            rootDirEntries = "512",
            noFs = false,
            dosBoxDevice = "A",
            description = "2.88 MB 3.5\" ED floppy (80 cyl, 2 heads, 36 sectors)"
        ),
        QuickPreset(
            id = "qp_20m",
            name = "20 MB HDD",
            diskType = "hd_st225",
            filesystem = "FAT16",
            volumeLabel = "HDD20M",
            spc = "4",
            fatCopies = "2",
            rootDirEntries = "512",
            noFs = false,
            dosBoxDevice = "C",
            description = "20 MB Seagate ST-225 (615 cyl, 4 heads, 17 sectors)"
        ),
        QuickPreset(
            id = "qp_250m",
            name = "250 MB HDD",
            diskType = "hd_250",
            filesystem = "FAT16",
            volumeLabel = "HDD250M",
            spc = "8",
            fatCopies = "2",
            rootDirEntries = "512",
            noFs = false,
            dosBoxDevice = "C",
            description = "250 MB IDE HDD (489 cyl, 16 heads, 63 sectors)"
        ),
        QuickPreset(
            id = "qp_520m",
            name = "520 MB HDD",
            diskType = "hd_520",
            filesystem = "FAT16",
            volumeLabel = "HDD520M",
            spc = "16",
            fatCopies = "2",
            rootDirEntries = "512",
            noFs = false,
            dosBoxDevice = "C",
            description = "520 MB IDE HDD (1023 cyl, 16 heads, 63 sectors)"
        ),
        QuickPreset(
            id = "qp_1g",
            name = "1 GB HDD",
            diskType = "hd_1gig",
            filesystem = "FAT16",
            volumeLabel = "HDD1GB",
            spc = "32",
            fatCopies = "2",
            rootDirEntries = "512",
            noFs = false,
            dosBoxDevice = "C",
            description = "1 GB IDE HDD (1023 cyl, 32 heads, 63 sectors)"
        ),
        QuickPreset(
            id = "qp_2g",
            name = "2 GB HDD",
            diskType = "hd_2gig",
            filesystem = "FAT16",
            volumeLabel = "HDD2GB",
            spc = "64",
            fatCopies = "2",
            rootDirEntries = "512",
            noFs = false,
            dosBoxDevice = "C",
            description = "2 GB IDE HDD (1023 cyl, 64 heads, 63 sectors)"
        )
    )

    fun getTemplateByName(name: String): OsTemplatePreset? {
        return TEMPLATES.firstOrNull { it.name.equals(name, ignoreCase = true) }
    }

    fun getQuickPresetByName(name: String): QuickPreset? {
        return QUICK_PRESETS.firstOrNull { it.name.equals(name, ignoreCase = true) }
    }
}
