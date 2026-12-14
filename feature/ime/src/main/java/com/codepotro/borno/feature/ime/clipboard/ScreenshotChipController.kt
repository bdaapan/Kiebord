package com.codepotro.borno.feature.ime.clipboard

import android.Manifest
import android.content.ContentResolver
import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.database.ContentObserver
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import android.provider.Settings
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat

/**
 * নতুন স্ক্রিনশট তোলা হলে কীবোর্ডের ওপরে "স্ক্রিনশট পেস্ট করুন" চিপ দেখানোর জন্য।
 * ছবির অনুমতি (READ_MEDIA_IMAGES / READ_EXTERNAL_STORAGE) না থাকলে কিছুই করে না।
 */
object ScreenshotChipController {

    private const val VALID_FOR_MS = 120_000L

    /** সদ্য তোলা স্ক্রিনশটের Uri (চিপে দেখানোর জন্য) */
    private var pendingUri by mutableStateOf<Uri?>(null)
    private var pendingAt: Long = 0L

    /** ছবির অনুমতি আছে কি না */
    var permissionGranted by mutableStateOf(false)
        private set

    /** ক্লিপবোর্ড প্যানেলের অনুমতি-বার্তা সরিয়ে দেওয়া হয়েছে কি না (শুধু এই সেশনের জন্য) */
    var bannerDismissed by mutableStateOf(false)

    /** চিপে ট্যাপ করলে সার্ভিস এটা দিয়ে ছবি পেস্ট করে */
    @Volatile
    var pasteHandler: ((Uri) -> Unit)? = null

    /** ক্লিপবোর্ড প্যানেলে জমা থাকা ছবিতে ট্যাপ করলে সার্ভিস এটা দিয়ে পেস্ট করে */
    @Volatile
    var pasteFileHandler: ((java.io.File) -> Unit)? = null

    private var backspaceCount = 0

    @Volatile
    var deniedOnce: Boolean = false

    private var appContext: Context? = null
    private var observer: ContentObserver? = null
    private var lastHandledId: Long = -1L

    /** এখনও বৈধ (২ মিনিটের মধ্যে) স্ক্রিনশট থাকলে সেটা, নইলে null */
    fun validPending(): Uri? {
        val uri = pendingUri ?: return null
        return if (System.currentTimeMillis() - pendingAt <= VALID_FOR_MS) uri else null
    }

    fun remainingMs(): Long =
        (VALID_FOR_MS - (System.currentTimeMillis() - pendingAt)).coerceIn(1_000L, VALID_FOR_MS)

    fun consume() {
        pendingUri = null
        backspaceCount = 0
    }

    /** চিপ থাকা অবস্থায় ব্যাকস্পেস দুবার চাপলে চিপ সরে যায় (ছবি ক্লিপবোর্ডে থেকেই যায়) */
    fun onBackspace() {
        if (pendingUri == null) return
        backspaceCount++
        if (backspaceCount >= 2) consume()
    }

    fun hasPermission(context: Context): Boolean {
        val permission = if (Build.VERSION.SDK_INT >= 33) {
            Manifest.permission.READ_MEDIA_IMAGES
        } else {
            Manifest.permission.READ_EXTERNAL_STORAGE
        }
        return ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
    }

    /** অনুমতি আবার দেখে নেয়; থাকলে স্ক্রিনশট পর্যবেক্ষণ চালু করে, না থাকলে বন্ধ করে। */
    fun refresh(context: Context) {
        appContext = context.applicationContext
        val granted = hasPermission(context)
        permissionGranted = granted
        if (granted) register() else unregister()
    }

    fun detach() {
        unregister()
        pendingUri = null
    }

    /** অনুমতি চাইতে স্বচ্ছ অ্যাক্টিভিটি খোলে; আগে একবার "না" বলা থাকলে অ্যাপের সেটিংস খোলে। */
    fun requestPermission(context: Context) {
        try {
            val intent = if (deniedOnce) {
                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null))
            } else {
                Intent(context, ScreenshotPermissionActivity::class.java)
            }
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        } catch (_: Exception) {
        }
    }

    private fun register() {
        if (observer != null) return
        val ctx = appContext ?: return
        val obs = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                checkLatestImage()
            }
        }
        try {
            ctx.contentResolver.registerContentObserver(
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                true,
                obs
            )
            observer = obs
        } catch (_: Exception) {
        }
    }

    private fun unregister() {
        val obs = observer ?: return
        try {
            appContext?.contentResolver?.unregisterContentObserver(obs)
        } catch (_: Exception) {
        }
        observer = null
    }

    @Suppress("DEPRECATION")
    private fun checkLatestImage() {
        val ctx = appContext ?: return
        val collection = MediaStore.Images.Media.EXTERNAL_CONTENT_URI
        val pathColumn = if (Build.VERSION.SDK_INT >= 29) {
            MediaStore.Images.Media.RELATIVE_PATH
        } else {
            MediaStore.Images.Media.DATA
        }
        val projection = arrayOf(
            MediaStore.Images.Media._ID,
            MediaStore.Images.Media.DISPLAY_NAME,
            MediaStore.Images.Media.DATE_ADDED,
            pathColumn
        )
        try {
            val cursor = if (Build.VERSION.SDK_INT >= 26) {
                val args = Bundle().apply {
                    putStringArray(ContentResolver.QUERY_ARG_SORT_COLUMNS, arrayOf(MediaStore.Images.Media.DATE_ADDED))
                    putInt(ContentResolver.QUERY_ARG_SORT_DIRECTION, ContentResolver.QUERY_SORT_DIRECTION_DESCENDING)
                    putInt(ContentResolver.QUERY_ARG_LIMIT, 1)
                }
                ctx.contentResolver.query(collection, projection, args, null)
            } else {
                ctx.contentResolver.query(collection, projection, null, null, MediaStore.Images.Media.DATE_ADDED + " DESC")
            }
            cursor?.use { c ->
                if (!c.moveToFirst()) return
                val id = c.getLong(0)
                if (id == lastHandledId) return
                val name = c.getString(1).orEmpty()
                val addedSeconds = c.getLong(2)
                val path = c.getString(3).orEmpty()
                val looksLikeScreenshot = name.contains("screenshot", true) ||
                    name.contains("screen_shot", true) ||
                    path.contains("screenshot", true) ||
                    path.contains("screen_shot", true)
                val isFresh = System.currentTimeMillis() / 1000 - addedSeconds <= 20
                if (looksLikeScreenshot && isFresh) {
                    lastHandledId = id
                    pendingAt = System.currentTimeMillis()
                    backspaceCount = 0
                    val shotUri = ContentUris.withAppendedId(collection, id)
                    pendingUri = shotUri
                    // ছবিটা ক্লিপবোর্ডেও জমা রাখি, যাতে চিপ সরে গেলেও পরে পাওয়া যায়
                    ClipImageStore.saveAsync(ctx, shotUri)
                }
            }
        } catch (_: Exception) {
        }
    }

    internal fun onPermissionResult(context: Context, granted: Boolean) {
        if (!granted) deniedOnce = true
        refresh(context)
    }
}
