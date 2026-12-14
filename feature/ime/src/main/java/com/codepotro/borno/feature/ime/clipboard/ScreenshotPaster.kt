package com.codepotro.borno.feature.ime.clipboard

import android.content.ClipData
import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.Context
import android.inputmethodservice.InputMethodService
import android.net.Uri
import android.os.Build
import android.webkit.MimeTypeMap
import android.widget.Toast
import androidx.core.content.FileProvider
import androidx.core.view.inputmethod.EditorInfoCompat
import androidx.core.view.inputmethod.InputConnectionCompat
import androidx.core.view.inputmethod.InputContentInfoCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/**
 * ছবি বর্তমান টেক্সট-ফিল্ডে পেস্ট করে। অ্যাপ সরাসরি ছবি নিলে ভালো,
 * না নিলে ছবিটা ক্লিপবোর্ডে রেখে দেয় (ইউজার লং-প্রেস করে পেস্ট করতে পারবেন)।
 */
object ScreenshotPaster {

    private const val DIR = "screenshot_paste"
    private const val KEEP_FILES = 5

    /** স্ক্রিনশট চিপ থেকে: গ্যালারির Uri থেকে কপি করে পেস্ট */
    fun paste(service: InputMethodService, source: Uri, scope: CoroutineScope) {
        scope.launch {
            val prepared = withContext(Dispatchers.IO) { copyToCache(service, source) }
            if (prepared == null) {
                Toast.makeText(service, "ছবিটা পড়া যায়নি", Toast.LENGTH_SHORT).show()
                return@launch
            }
            deliver(service, prepared.first, prepared.second)
        }
    }

    /** ক্লিপবোর্ড প্যানেলে জমা থাকা ছবির ফাইল থেকে পেস্ট */
    fun pasteFile(service: InputMethodService, file: File, scope: CoroutineScope) {
        scope.launch {
            val uri = try {
                ClipImageStore.uriFor(service, file)
            } catch (_: Exception) {
                null
            }
            if (uri == null || !file.exists()) {
                Toast.makeText(service, "ছবিটা পাওয়া যায়নি", Toast.LENGTH_SHORT).show()
                return@launch
            }
            deliver(service, uri, ClipImageStore.mimeOf(file))
        }
    }

    private fun deliver(service: InputMethodService, contentUri: Uri, mime: String) {
        val inputConnection = service.currentInputConnection
        val editorInfo = service.currentInputEditorInfo
        var committed = false
        if (inputConnection != null && editorInfo != null) {
            val accepted = EditorInfoCompat.getContentMimeTypes(editorInfo)
            val supported = accepted.any { ClipDescription.compareMimeTypes(mime, it) }
            if (supported) {
                val info = InputContentInfoCompat(
                    contentUri,
                    ClipDescription("image", arrayOf(mime)),
                    null
                )
                val flags = if (Build.VERSION.SDK_INT >= 25) {
                    InputConnectionCompat.INPUT_CONTENT_GRANT_READ_URI_PERMISSION
                } else {
                    0
                }
                committed = try {
                    InputConnectionCompat.commitContent(inputConnection, editorInfo, info, flags, null)
                } catch (_: Exception) {
                    false
                }
            }
        }
        if (!committed) {
            try {
                val cm = service.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                cm.setPrimaryClip(ClipData.newUri(service.contentResolver, "Image", contentUri))
                Toast.makeText(
                    service,
                    "এই অ্যাপে সরাসরি ছবি যায় না — ছবিটা কপি হয়েছে, লেখার ঘরে লং-প্রেস করে পেস্ট করুন",
                    Toast.LENGTH_LONG
                ).show()
            } catch (_: Exception) {
                Toast.makeText(service, "ছবি পেস্ট করা যায়নি", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun copyToCache(context: Context, source: Uri): Pair<Uri, String>? {
        return try {
            val resolver = context.contentResolver
            val mime = resolver.getType(source)?.takeIf { it.startsWith("image/") } ?: "image/png"
            val ext = MimeTypeMap.getSingleton().getExtensionFromMimeType(mime) ?: "png"
            val dir = File(context.cacheDir, DIR).apply { mkdirs() }
            val target = File(dir, "screenshot_${System.currentTimeMillis()}.$ext")
            resolver.openInputStream(source)?.use { input ->
                target.outputStream().use { output -> input.copyTo(output) }
            } ?: return null
            dir.listFiles()
                ?.sortedByDescending { it.lastModified() }
                ?.drop(KEEP_FILES)
                ?.forEach { it.delete() }
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", target) to mime
        } catch (_: Exception) {
            null
        }
    }
}
