package com.codepotro.borno.feature.ime.ui.clipboard

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.codepotro.borno.feature.ime.clipboard.ScreenshotChipController
import com.codepotro.borno.theme.KiebordTheme

/**
 * ক্লিপবোর্ড প্যানেলের ওপরে এক লাইনের বার্তা: ছবির অনুমতি না থাকলে ট্যাপ করে চালু করা যায়।
 * অনুমতি থাকলে কিছুই দেখায় না।
 */
@Composable
fun ScreenshotPermissionBanner() {
    val context = LocalContext.current
    LaunchedEffect(Unit) { ScreenshotChipController.refresh(context) }
    if (ScreenshotChipController.permissionGranted || ScreenshotChipController.bannerDismissed) return

    val colorScheme = KiebordTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 4.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0x22FFFFFF))
            .clickable { ScreenshotChipController.requestPermission(context) }
            .padding(start = 10.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = "স্ক্রিনশট তুললে পেস্ট করার অপশন পেতে ট্যাপ করে ছবির অনুমতি দিন",
            color = colorScheme.keyForeground,
            fontSize = 12.sp,
            modifier = Modifier.weight(1f)
        )
        Icon(
            imageVector = Icons.Outlined.Close,
            contentDescription = "বন্ধ করুন",
            tint = colorScheme.keyForeground.copy(alpha = 0.7f),
            modifier = Modifier
                .size(24.dp)
                .clip(RoundedCornerShape(12.dp))
                .clickable { ScreenshotChipController.bannerDismissed = true }
                .padding(4.dp)
        )
    }
}
