package com.codepotro.borno.feature.ime.ui.clipboard

import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import com.codepotro.borno.theme.KiebordTheme
import com.codepotro.borno.theme.effectiveToolbarForeground
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** স্ক্রিনশট তোলার পর সাজেশন-বারে আসা চিপ: ছোট থাম্বনেইল + "স্ক্রিনশট পেস্ট করুন" */
@Composable
fun ScreenshotPill(
    uri: Uri,
    height: Dp,
    fontSize: TextUnit,
    horizontalPadding: Dp,
    onClick: () -> Unit
) {
    val colorScheme = KiebordTheme.colorScheme
    val context = LocalContext.current
    val thumbnail by produceState<ImageBitmap?>(null, uri) {
        value = withContext(Dispatchers.IO) { loadThumbnail(context, uri) }
    }

    Row(
        modifier = Modifier
            .height(height)
            .clip(CircleShape)
            .background(colorScheme.keyBackground)
            .clickable(onClick = onClick)
            .padding(start = 4.dp, end = horizontalPadding),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        val bitmap = thumbnail
        if (bitmap != null) {
            Image(
                bitmap = bitmap,
                contentDescription = "Screenshot",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(height - 8.dp)
                    .clip(RoundedCornerShape(6.dp))
            )
        }
        Text(
            text = "স্ক্রিনশট পেস্ট করুন",
            color = colorScheme.effectiveToolbarForeground,
            fontSize = fontSize,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

private fun loadThumbnail(context: Context, uri: Uri): ImageBitmap? = try {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
    var sample = 1
    val target = 120
    while (bounds.outWidth / (sample * 2) >= target && bounds.outHeight / (sample * 2) >= target) {
        sample *= 2
    }
    val options = BitmapFactory.Options().apply { inSampleSize = sample }
    context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) }
        ?.asImageBitmap()
} catch (_: Exception) {
    null
}
