package com.opendash.browser.web

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import com.opendash.browser.model.UrlNormalizer
import java.io.File
import java.io.FileOutputStream

object FaviconCache {
    private fun dir(context: Context): File =
        File(context.filesDir, "favicons").apply { if (!exists()) mkdirs() }

    private fun fileFor(context: Context, url: String): File? {
        val host = UrlNormalizer.extractHost(url) ?: return null
        val safeName = host.replace(Regex("[^a-zA-Z0-9._-]"), "_")
        return File(dir(context), "$safeName.png")
    }

    fun save(context: Context, url: String, bitmap: Bitmap) {
        val target = fileFor(context, url) ?: return
        runCatching {
            FileOutputStream(target).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 90, out)
            }
        }
    }

    fun load(context: Context, url: String): Bitmap? {
        val target = fileFor(context, url) ?: return null
        if (!target.exists()) return null
        return runCatching { BitmapFactory.decodeFile(target.absolutePath) }.getOrNull()
    }

    fun clear(context: Context) {
        runCatching { dir(context).listFiles()?.forEach { it.delete() } }
    }
}
