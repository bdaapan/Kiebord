package com.codepotro.borno.feature.ime.ui.translate

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.codepotro.borno.feature.ime.translate.TranslateController
import com.codepotro.borno.theme.KiebordTheme
import com.codepotro.borno.theme.effectiveToolbarForeground

/**
 * সাজেশন-বারের জায়গায় দেখানো অনুবাদ বার:  [EN → বাংলা]  [অনুবাদ — ট্যাপ করলে লেখা বদলে যাবে]  [✕]
 */
@Composable
fun TranslateBar(
    onCommit: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    scaleFactor: Float = 1f
) {
    val colorScheme = KiebordTheme.colorScheme
    val fontFamily = KiebordTheme.fontFamily
    val foreground = colorScheme.effectiveToolbarForeground

    val result = TranslateController.resultText
    val message = TranslateController.message
    val canCommit = result.isNotBlank()
    val shown = when {
        canCommit -> result
        message != null -> message
        else -> "লিখুন — অনুবাদ এখানে দেখা যাবে"
    }
    val textAlpha = if (canCommit) 1f else 0.65f
    val textSize = (15f * scaleFactor).coerceIn(13f, 17f).sp

    Row(
        modifier = modifier
            .fillMaxWidth()
            .fillMaxHeight()
            .padding(horizontal = 4.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .clip(CircleShape)
                .background(colorScheme.keyBackground)
                .padding(horizontal = 8.dp, vertical = 5.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = TranslateController.directionLabel,
                color = foreground,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .clip(RoundedCornerShape(10.dp))
                .then(if (canCommit) Modifier.background(colorScheme.keyBackground) else Modifier)
                .clickable(enabled = canCommit, onClick = onCommit)
                .padding(horizontal = 10.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            Text(
                text = shown,
                color = foreground.copy(alpha = textAlpha),
                fontSize = textSize,
                fontFamily = fontFamily,
                fontWeight = if (canCommit) FontWeight.SemiBold else FontWeight.Normal,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }

        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(CircleShape)
                .clickable(onClick = onClose),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Outlined.Close,
                contentDescription = "অনুবাদ বন্ধ করুন",
                tint = foreground,
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(modifier = Modifier.width(2.dp))
    }
}
