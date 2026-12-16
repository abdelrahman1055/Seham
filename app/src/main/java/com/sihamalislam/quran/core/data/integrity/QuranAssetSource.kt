package com.sihamalislam.quran.core.data.integrity

import android.content.res.AssetManager
import java.io.ByteArrayInputStream
import java.io.InputStream

interface QuranAssetSource {
    fun readAssetBytes(fileName: String): ByteArray

    fun openAssetStream(fileName: String): InputStream = ByteArrayInputStream(readAssetBytes(fileName))
}

class AndroidQuranAssetSource(
    private val assetManager: AssetManager,
    private val basePath: String = "quran"
) : QuranAssetSource {
    override fun readAssetBytes(fileName: String): ByteArray {
        return assetManager.open("$basePath/$fileName").use { it.readBytes() }
    }

    override fun openAssetStream(fileName: String): InputStream {
        return assetManager.open("$basePath/$fileName")
    }
}
