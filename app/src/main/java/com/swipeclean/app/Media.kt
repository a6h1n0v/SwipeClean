package com.swipeclean.app

import android.content.Context
import android.graphics.drawable.GradientDrawable
import android.media.MediaScannerConnection
import android.provider.MediaStore
import java.io.File

data class Item(val path: String, val name: String, val size: Long, val cat: String, val mime: String)

fun Context.dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()

fun round(color: Int, radius: Int): GradientDrawable =
    GradientDrawable().apply { setColor(color); cornerRadius = radius.toFloat() }

object Media {
    val cats = listOf("Photos", "Videos", "Audio", "Documents", "Screenshots", "WhatsApp")
    val icons = mapOf(
        "Photos" to "🖼️", "Videos" to "🎬", "Audio" to "🎵",
        "Documents" to "📄", "Screenshots" to "📱", "WhatsApp" to "💬"
    )
    private val docExt = setOf("pdf", "doc", "docx", "xls", "xlsx", "ppt", "pptx", "txt", "csv", "zip", "apk")

    private fun prefs(ctx: Context) = ctx.getSharedPreferences("swipeclean", Context.MODE_PRIVATE)

    fun kept(ctx: Context): Set<String> = prefs(ctx).getStringSet("kept", emptySet()) ?: emptySet()

    fun keep(ctx: Context, path: String) {
        val s = HashSet(kept(ctx))
        s.add(path)
        prefs(ctx).edit().putStringSet("kept", s).apply()
    }

    fun delete(ctx: Context, item: Item): Boolean {
        val f = File(item.path)
        val ok = f.delete() || !f.exists()
        if (ok) MediaScannerConnection.scanFile(ctx, arrayOf(item.path), null, null)
        return ok
    }

    private fun classify(path: String, mime: String): String? {
        val l = path.lowercase()
        if ("/android/" in l || "/.thumbnails" in l || "/.trash" in l) return null
        val ext = l.substringAfterLast('.', "")
        return when {
            "/whatsapp" in l -> "WhatsApp"
            "screenshot" in l -> "Screenshots"
            mime.startsWith("image/") -> "Photos"
            mime.startsWith("video/") -> "Videos"
            mime.startsWith("audio/") -> "Audio"
            ext in docExt -> "Documents"
            else -> null
        }
    }

    @Suppress("DEPRECATION")
    fun scan(ctx: Context): List<Item> {
        val out = ArrayList<Item>()
        val kept = kept(ctx)
        val proj = arrayOf(
            MediaStore.Files.FileColumns.DATA,
            MediaStore.Files.FileColumns.DISPLAY_NAME,
            MediaStore.Files.FileColumns.SIZE,
            MediaStore.Files.FileColumns.MIME_TYPE
        )
        ctx.contentResolver.query(
            MediaStore.Files.getContentUri("external"), proj,
            MediaStore.Files.FileColumns.SIZE + " > 0", null,
            MediaStore.Files.FileColumns.SIZE + " DESC"
        )?.use { c ->
            while (c.moveToNext()) {
                val path = c.getString(0) ?: continue
                if (path in kept) continue
                val mime = c.getString(3) ?: ""
                val cat = classify(path, mime) ?: continue
                if (!File(path).isFile) continue
                out.add(Item(path, c.getString(1) ?: File(path).name, c.getLong(2), cat, mime))
            }
        }
        return out
    }
}
