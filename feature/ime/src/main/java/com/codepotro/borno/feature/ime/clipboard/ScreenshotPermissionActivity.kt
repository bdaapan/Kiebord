package com.codepotro.borno.feature.ime.clipboard

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.core.app.ActivityCompat

/**
 * কীবোর্ড (InputMethodService) নিজে অনুমতি চাইতে পারে না, তাই এই স্বচ্ছ অ্যাক্টিভিটি
 * ছবির অনুমতির ডায়ালগ দেখিয়ে সঙ্গে সঙ্গে বন্ধ হয়ে যায়।
 */
class ScreenshotPermissionActivity : Activity() {

    private val permission: String
        get() = if (Build.VERSION.SDK_INT >= 33) {
            Manifest.permission.READ_MEDIA_IMAGES
        } else {
            Manifest.permission.READ_EXTERNAL_STORAGE
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (ScreenshotChipController.hasPermission(this)) {
            ScreenshotChipController.onPermissionResult(this, true)
            finish()
            return
        }
        ActivityCompat.requestPermissions(this, arrayOf(permission), REQUEST_CODE)
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == REQUEST_CODE) {
            val granted = grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED
            ScreenshotChipController.onPermissionResult(this, granted)
        }
        finish()
    }

    private companion object {
        const val REQUEST_CODE = 9183
    }
}
