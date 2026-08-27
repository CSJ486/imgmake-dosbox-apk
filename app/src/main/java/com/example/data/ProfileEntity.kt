package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "profiles")
data class ProfileEntity(
    @PrimaryKey val name: String,
    val imgFilename: String,
    val batFilename: String,
    val zipFilename: String,
    
    val templateId: String,
    val diskTypeId: String,
    val customSizeMiB: Int,
    val customCylinders: Int,
    val customHeads: Int,
    val customSectors: Int,
    
    val volumeLabel: String,
    val filesystem: Int, // 0 = Auto, 12 = FAT12, 16 = FAT16
    val spc: Int, // 0 = Auto
    val fatCopies: Int,
    val rootDirEntries: Int, // 0 = Auto
    
    val noFs: Boolean,
    val dosBoxDevice: String,
    
    val exportImg: Boolean,
    val exportBat: Boolean,
    val exportTxt: Boolean,
    val batEditorText: String
)
