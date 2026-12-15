package com.codepotro.borno.feature.ime.clipboard

import android.content.ClipboardManager
import android.content.Context
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.webkit.MimeTypeMap
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.FileProvider
import java.io.File

/**
 * ক্লিপবোর্ডে ছবি জমা রাখার জায়গা (স্ক্রিনশট ও কপি করা ছবি)।
 * পিন-না-করা ছবি সর্বোচ্চ [MAX_ITEMS]টি থাকে এবং ২৪ ঘণ্টা পরে নিজে থেকে মুছে যায়।
 * পিন করা ছবি সীমা ও মেয়াদের বাইরে, ইউজার নিজে না মোছা পর্যন্ত থাকে। ছবি অ্যাপের নিজস্ব ফোল্ডারে থাকে।
 */
object ClipImageStore {

    private const val DIR = "clip_images"
    private const val MAX_ITEMS = 50
    private const val PIN_PREFIX = "pin_"
    private const val IMG_PREFIX = "img_"
    private const val MAX_AGE_MS = 24L * 60 * 60 * 1000

    /** তালিকা বদলালে বাড়ে; UI এটা পড়ে নতুন করে আঁকে */
    var version by mutableIntStateOf(0)
        private set

    private val main = Handler(Looper.getMainLooper())

    private fun dir(context: Context): File =
        File(context.filesDir, DIR).apply { mkdirs() }

    /** নতুন থেকে পুরনো ক্রমে ছবির ফাইল (মেয়াদোত্তীর্ণ/বাড়তি ফাইল মুছে দিয়ে) */
    fun list(context: Context): List<File> {
        val files = dir(context).listFiles()?.filter { it.isFile }?.sortedByDescending { it.lastModified() }
            ?: return emptyList()
        val now = System.currentTimeMillis()
        val keep = ArrayList<File>()
        var unpinnedKept = 0
        for (f in files) {
            if (isPinned(f)) {
                keep.add(f)
            } else if (now - f.lastModified() > MAX_AGE_MS || unpinnedKept >= MAX_ITEMS) {
                f.delete()
            } else {
                keep.add(f)
                unpinnedKept++
            }
        }
        return keep
    }

    fun isPinned(file: File): Boolean = file.name.startsWith(PIN_PREFIX)

    /** পিন করা থাকলে খুলে দেয়, না থাকলে পিন করে (ফাইলের নামের আগের অংশ বদলে) */
    fun togglePin(context: Context, file: File): Boolean {
        var ok = false
        try {
            val name = file.name
            val pinning = !name.startsWith(PIN_PREFIX)
            val newName = if (pinning) {
                PIN_PREFIX + name.removePrefix(IMG_PREFIX)
            } else {
                IMG_PREFIX + name.removePrefix(PIN_PREFIX)
            }
            val target = File(file.parentFile, newName)
            if (!target.exists() && file.renameTo(target)) {
                ok = true
                // পিন খুললে ২৪ ঘণ্টার মেয়াদ আবার এখান থেকে শুরু হয়
                if (!pinning) target.setLastModified(System.currentTimeMillis())
            }
        } catch (_: Exception) {
        }
        version++
        return ok
    }

    fun uriFor(context: Context, file: File): Uri =
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)

    fun mimeOf(file: File): String =
        MimeTypeMap.getSingleton().getMimeTypeFromExtension(file.extension.lowercase()) ?: "image/png"

    fun delete(context: Context, file: File) {
        try {
            file.delete()
        } catch (_: Exception) {
        }
        version++
    }

    /** ব্যাকগ্রাউন্ডে ছবির কপি জমা রাখে */
    fun saveAsync(context: Context, source: Uri) {
        val app = context.applicationContext
        Thread {
            val saved = saveFrom(app, source)
            if (saved != null) main.post { version++ }
        }.start()
    }

    private fun saveFrom(context: Context, source: Uri): File? {
        return try {
            val resolver = context.contentResolver
            val mime = resolver.getType(source)?.takeIf { it.startsWith("image/") } ?: "image/png"
            val ext = MimeTypeMap.getSingleton().getExtensionFromMimeType(mime) ?: "png"
            val target = File(dir(context), "${IMG_PREFIX}${System.currentTimeMillis()}.$ext")
            resolver.openInputStream(source)?.use { input ->
                target.outputStream().use { output -> input.copyTo(output) }
            } ?: return null
            list(context) // বাড়তি/পুরনো ফাইল ছেঁটে ফেলা
            target
        } catch (_: Exception) {
            null
        }
    }

    /** সিস্টেম ক্লিপবোর্ডে ছবি কপি হলে সেটা জমা রাখে (অন্য অ্যাপ থেকে কপি করা ছবি) */
    fun captureFromClipboard(context: Context) {
        try {
            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            val clip = cm.primaryClip ?: return
            if (clip.itemCount == 0) return
            val description = clip.description
            var hasImage = false
            for (i in 0 until description.mimeTypeCount) {
                if (description.getMimeType(i).startsWith("image/")) hasImage = true
            }
            if (!hasImage) return
            val uri = clip.getItemAt(0).uri ?: return
            // স্ক্রিনশট পেস্টের ফলব্যাকে আমাদের নিজের রাখা ছবি আবার জমা করি না
            if (uri.authority?.endsWith(".fileprovider") == true) return
            saveAsync(context, uri)
        } catch (_: Exception) {
        }
    }
}
