package com.example.engine

data class FsSpec(
    val type: Int, // 12 or 16
    val spc: Int,
    val rtent: Int,
    val mdesc: Int,
    val fatnum: Int,
    val fatsize: Long,
    val voff: Long, // Volume offset in sectors
    val vsize: Long, // Volume size in sectors
    val vlabel: String?
)

data class ImgSpec(
    val cylinders: Int,
    val heads: Int,
    val sectors: Int,
    val fs: FsSpec?,
    val noFs: Boolean = false
) {
    val sizeBytes: Long
        get() = cylinders.toLong() * heads.toLong() * sectors.toLong() * 512L
}
