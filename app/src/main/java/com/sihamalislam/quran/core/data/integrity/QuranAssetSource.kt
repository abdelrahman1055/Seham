package com.sihamalislam.quran.core.data.integrity

import android.content.res.AssetManager

interface QuranAssetSource {
    fun readAssetBytes(fileName: String): ByteArray
}

class AndroidQuranAssetSource(
    private val assetManager: AssetManager,
    private val basePath: String = "quran"
) : QuranAssetSource {
    override fun readAssetBytes(fileName: String): ByteArray {
        return assetManager.open("$basePath/$fileName").use { it.readBytes() }
    }
}
