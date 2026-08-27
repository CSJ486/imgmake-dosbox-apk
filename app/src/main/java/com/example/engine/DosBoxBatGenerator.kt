package com.example.engine

object DosBoxBatGenerator {

    fun generateMountCommand(
        imgName: String,
        spec: ImgSpec,
        device: String // e.g., "A", "C", "2", "3"
    ): String {
        return generateRawMountCommand(
            imgName = imgName,
            cylinders = spec.cylinders,
            heads = spec.heads,
            sectors = spec.sectors,
            device = device,
            isHdd = spec.fs?.mdesc == 0xF8 || spec.noFs,
            noFs = spec.noFs
        )
    }
    
    fun generateRawMountCommand(
        imgName: String,
        cylinders: Int,
        heads: Int,
        sectors: Int,
        device: String,
        isHdd: Boolean,
        noFs: Boolean,
        readOnly: Boolean = false
    ): String {
        val typeParam = if (isHdd || noFs) "-t hdd" else "-t floppy"
        val fsParam = if (noFs) "-fs none" else ""
        val roParam = if (readOnly) "-ro" else ""
        
        val geometry = "${sectors},${heads},${cylinders}"
        val sizeParam = "-size 512,$geometry"

        val params = listOf(sizeParam, typeParam, fsParam, roParam).filter { it.isNotEmpty() }.joinToString(" ")
        
        return "imgmount $device $imgName $params\r\n"
    }
}
