package com.codepotro.borno.feature.ime.ui.translate

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.PlaceholderVerticalAlign
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.codepotro.borno.feature.ime.translate.TranslateController
import com.codepotro.borno.feature.ime.translate.TranslateLanguages
import com.codepotro.borno.theme.KiebordTheme
import com.codepotro.borno.theme.effectiveToolbarForeground
import kotlinx.coroutines.delay

/**
 * Gboard-ধাঁচের অনুবাদ প্যানেল (টুলবারের ওপরে):
 *   [←]      [বাংলা]  ⇄  [ইংরেজি]
 *   [ অনুবাদ করার জন্য এখানে টাইপ করুন ]
 * কীবোর্ডে যা টাইপ হয় সেটা এই বক্সে জমে, আর অনুবাদ ফোনের লেখার ঘরে বসে।
 */
@Composable
fun TranslatePanel(
    modifier: Modifier = Modifier
) {
    val colorScheme = KiebordTheme.colorScheme
    val fontFamily = KiebordTheme.fontFamily
    val foreground = colorScheme.effectiveToolbarForeground

    val sourceLabel = TranslateLanguages.nameBn(TranslateController.sourceLang)
    val targetLabel = TranslateLanguages.nameBn(TranslateController.targetLang)
    val picker = TranslateController.pickerOpen

    val text = TranslateController.inputText
    val cursor = TranslateController.inputCursor.coerceIn(0, text.length)
    val isEmpty = text.isEmpty()
    val hint = "অনুবাদ করার জন্য এখানে টাইপ করুন"

    // ব্লিঙ্ক করা কার্সর: লেখা বা কার্সর বদলালে সঙ্গে সঙ্গে দেখা যায়, থামলে প্রায় আধা সেকেন্ড পরপর জ্বলে-নেভে
    var caretVisible by remember { mutableStateOf(true) }
    LaunchedEffect(text, cursor) {
        caretVisible = true
        while (true) {
            delay(530)
            caretVisible = !caretVisible
        }
    }
    val caretColor = if (caretVisible) foreground else Color.Transparent
    val inlineContent = mapOf(
        "caret" to InlineTextContent(
            Placeholder(
                width = 2.sp,
                height = 1.2.em,
                placeholderVerticalAlign = PlaceholderVerticalAlign.TextCenter
            )
        ) {
            Box(modifier = Modifier.fillMaxSize().background(caretColor))
        }
    )
    val shown = buildAnnotatedString {
        if (isEmpty) {
            appendInlineContent("caret", "|")
            withStyle(SpanStyle(color = foreground.copy(alpha = 0.6f))) { append(hint) }
        } else {
            append(text.substring(0, cursor))
            appendInlineContent("caret", "|")
            append(text.substring(cursor))
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(colorScheme.containerBackground)
            .padding(start = 10.dp, end = 10.dp, top = 6.dp, bottom = 4.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(40.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(colorScheme.keyBackground)
                    .clickable { TranslateController.closePanel() },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                    contentDescription = "অনুবাদ বন্ধ করুন",
                    tint = foreground,
                    modifier = Modifier.size(22.dp)
                )
            }

            Spacer(modifier = Modifier.weight(1f))

            LanguageChip(label = sourceLabel, active = picker == 1, onClick = { TranslateController.togglePicker(1) })

            Box(
                modifier = Modifier
                    .padding(horizontal = 10.dp)
                    .size(36.dp)
                    .clip(CircleShape)
                    .clickable { TranslateController.swapLanguages() },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.SwapHoriz,
                    contentDescription = "ভাষা উল্টে দিন",
                    tint = foreground,
                    modifier = Modifier.size(24.dp)
                )
            }

            LanguageChip(label = targetLabel, active = picker == 2, onClick = { TranslateController.togglePicker(2) })

            Spacer(modifier = Modifier.weight(1f))
            Spacer(modifier = Modifier.width(38.dp))
        }

        if (picker != 0) {
            val selected = if (picker == 1) TranslateController.sourceLang else TranslateController.targetLang
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TranslateLanguages.all.forEach { lang ->
                    LanguageChip(
                        label = lang.nameBn,
                        active = lang.code == selected,
                        onClick = { TranslateController.pickLanguage(lang.code) }
                    )
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 46.dp, max = 96.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(colorScheme.keyBackground)
                .border(BorderStroke(1.5.dp, colorScheme.accentColor), RoundedCornerShape(24.dp))
                .padding(horizontal = 16.dp, vertical = 10.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            Text(
                text = shown,
                inlineContent = inlineContent,
                color = foreground,
                fontSize = 17.sp,
                fontFamily = fontFamily,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
        }

        val engineLabel = TranslateController.engineLabel
        if (engineLabel.isNotEmpty() && TranslateController.status == null && !isEmpty) {
            Text(
                text = "ইঞ্জিন: $engineLabel",
                color = foreground.copy(alpha = 0.55f),
                fontSize = 11.sp,
                modifier = Modifier.padding(start = 6.dp)
            )
        }

        val status = TranslateController.status
        if (status != null) {
            Text(
                text = status,
                color = foreground.copy(alpha = 0.75f),
                fontSize = 12.sp,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(start = 6.dp)
            )
        }
    }
}

@Composable
private fun LanguageChip(label: String, active: Boolean = false, onClick: () -> Unit) {
    val colorScheme = KiebordTheme.colorScheme
    Box(
        modifier = Modifier
            .clip(CircleShape)
            .background(colorScheme.keyBackground)
            .then(
                if (active) Modifier.border(BorderStroke(1.5.dp, colorScheme.accentColor), CircleShape) else Modifier
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 9.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = colorScheme.effectiveToolbarForeground,
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1
        )
    }
}
