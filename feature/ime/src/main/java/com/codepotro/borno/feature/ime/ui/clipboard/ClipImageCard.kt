package com.codepotro.borno.feature.ime.ui.clipboard

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.staggeredgrid.LazyStaggeredGridScope
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.codepotro.borno.feature.ime.clipboard.ClipImageStore
import com.codepotro.borno.theme.KiebordTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/** ক্লিপবোর্ড গ্রিডে ছবির অংশ (ঐচ্ছিক "Images" শিরোনাম + থাম্বনেইল টাইল)। */
fun LazyStaggeredGridScope.clipImageItems(
    images: List<File>,
    onImageClick: (File) -> Unit,
    onImageDelete: (File) -> Unit,
    onImagePin: (File) -> Unit,
    showHeader: Boolean = true
) {
    if (images.isEmpty()) return
    if (showHeader) {
        item(span = StaggeredGridItemSpan.FullLine, key = "clip_images_header") {
            Text(
                text = "Images",
                color = KiebordTheme.colorScheme.keyForeground.copy(alpha = 0.6f),
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(start = 4.dp, top = 2.dp, bottom = 2.dp)
            )
        }
    }
    items(images, key = { it.absolutePath }) { file ->
        ClipImageCard(
            file = file,
            onClick = { onImageClick(file) },
            onDelete = { onImageDelete(file) },
            onPin = { onImagePin(file) }
        )
    }
}

@Composable
internal fun ClipImageCard(
    file: File,
    onClick: () -> Unit,
    onDelete: () -> Unit,
    onPin: () -> Unit
) {
    val colorScheme = KiebordTheme.colorScheme
    val pinned = ClipImageStore.isPinned(file)
    val bitmap by produceState<ImageBitmap?>(null, file) {
        value = withContext(Dispatchers.IO) { loadFileThumbnail(file) }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(120.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(colorScheme.keyBackground)
            .clickable(onClick = onClick)
    ) {
        val image = bitmap
        if (image != null) {
            Image(
                bitmap = image,
                contentDescription = "Copied image",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxWidth().height(120.dp)
            )
        }
        Box(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(5.dp)
                .size(24.dp)
                .clip(CircleShape)
                .background(Color(0x99000000))
                .clickable(onClick = onPin),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (pinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                contentDescription = if (pinned) "Unpin image" else "Pin image",
                tint = if (pinned) colorScheme.accentColor else Color.White,
                modifier = Modifier.size(15.dp)
            )
        }
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(5.dp)
                .size(24.dp)
                .clip(CircleShape)
                .background(Color(0x99000000))
                .clickable(onClick = onDelete),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Outlined.Close,
                contentDescription = "Delete image",
                tint = Color.White,
                modifier = Modifier.size(15.dp)
            )
        }
    }
}

private fun loadFileThumbnail(file: File): ImageBitmap? = try {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(file.absolutePath, bounds)
    var sample = 1
    val target = 360
    while (bounds.outWidth / (sample * 2) >= target && bounds.outHeight / (sample * 2) >= target) {
        sample *= 2
    }
    val options = BitmapFactory.Options().apply { inSampleSize = sample }
    BitmapFactory.decodeFile(file.absolutePath, options)?.asImageBitmap()
} catch (_: Exception) {
    null
}
