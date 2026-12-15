package com.codepotro.borno.feature.ime.ui.clipboard

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.codepotro.borno.feature.ime.clipboard.ClipboardEntry
import com.codepotro.borno.theme.KiebordTheme
import com.codepotro.borno.theme.ThemeColorUtils

private enum class ClipboardFilter {
    ALL,
    PINNED
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ClipboardPanelView(
    clips: List<ClipboardEntry>,
    onClipClick: (ClipboardEntry) -> Unit,
    onTogglePin: (ClipboardEntry) -> Unit,
    onDeleteClip: (ClipboardEntry) -> Unit,
    onClearAll: () -> Unit,
    onOpenSettings: () -> Unit,
    onClose: () -> Unit,
    height: Dp,
    modifier: Modifier = Modifier,
    onSyncRequest: (() -> Unit)? = null,
    images: List<java.io.File> = emptyList(),
    onImageClick: (java.io.File) -> Unit = {},
    onImageDelete: (java.io.File) -> Unit = {},
    onImagePin: (java.io.File) -> Unit = {}
) {
    LaunchedEffect(Unit) {
        onSyncRequest?.invoke()
    }

    val colorScheme = KiebordTheme.colorScheme
    var currentFilter by remember { mutableStateOf(ClipboardFilter.ALL) }
    var previewEntry by remember { mutableStateOf<ClipboardEntry?>(null) }

    val pinnedClips = clips.filter { it.isPinned }
    val recentClips = clips.filter { !it.isPinned }
    val pinnedImages = images.filter { com.codepotro.borno.feature.ime.clipboard.ClipImageStore.isPinned(it) }
    val recentImages = images.filter { !com.codepotro.borno.feature.ime.clipboard.ClipImageStore.isPinned(it) }
    val recentItems = (recentClips.map { ClipListItem.TextClip(it) } + recentImages.map { ClipListItem.ImageClip(it) })
        .sortedByDescending { it.time }
    val pinnedItems = (pinnedClips.map { ClipListItem.TextClip(it) } + pinnedImages.map { ClipListItem.ImageClip(it) })
        .sortedByDescending { it.time }

    val hasBackdrop = colorScheme.themeSpec?.background?.image != null || colorScheme.themeSpec?.background?.gradient != null
    val panelBg = if (hasBackdrop) Color.Transparent else colorScheme.containerBackground

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .background(panelBg)
    ) {
        val isCompact = maxWidth < 310.dp
        val isVeryCompact = maxWidth < 260.dp
        val outerHorizontalPadding = if (isCompact) 6.dp else 8.dp
        val headerBackSize = if (isCompact) 30.dp else 34.dp
        val headerEditSize = if (isCompact) 32.dp else 36.dp
        val headerTitleSize = if (isVeryCompact) 13.sp else if (isCompact) 14.sp else 16.sp
        val pillHorizontalPadding = if (isVeryCompact) 6.dp else if (isCompact) 7.dp else 10.dp
        val pillFontSize = if (isCompact) 11.sp else 12.sp
        val gridSpacing = if (isCompact) 6.dp else 8.dp

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = outerHorizontalPadding)
                .padding(bottom = 4.dp)
        ) {
            // 1. Header: Back button | "Clipboard" | Pin/Recent toggle group btn | Edit btn
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Back button
                Box(
                    modifier = Modifier
                        .size(headerBackSize)
                        .clip(CircleShape)
                        .background(Color(0x22FFFFFF))
                        .clickable(onClick = onClose),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                        contentDescription = "Back",
                        tint = colorScheme.keyForeground,
                        modifier = Modifier.size(if (isCompact) 18.dp else 20.dp)
                    )
                }

                Spacer(modifier = Modifier.width(if (isCompact) 6.dp else 10.dp))

                Text(
                    text = "Clipboard",
                    color = colorScheme.keyForeground,
                    fontSize = headerTitleSize,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )

                Spacer(modifier = Modifier.width(if (isCompact) 4.dp else 8.dp))

                val activeSegmentFg = if (ThemeColorUtils.isColorDark(colorScheme.accentColor)) Color.White else colorScheme.actionKeyForeground

                // Pin / Recent toggle group button (fully rounded pill)
                Row(
                    modifier = Modifier
                        .height(32.dp)
                        .clip(CircleShape)
                        .background(colorScheme.keyBackground)
                        .border(BorderStroke(1.dp, colorScheme.keyForeground.copy(alpha = 0.15f)), CircleShape)
                        .padding(2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // All segment
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(
                                if (currentFilter == ClipboardFilter.ALL) colorScheme.accentColor else Color.Transparent
                            )
                            .clickable { currentFilter = ClipboardFilter.ALL }
                            .padding(horizontal = pillHorizontalPadding, vertical = 4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "All",
                            fontSize = pillFontSize,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            softWrap = false,
                            color = if (currentFilter == ClipboardFilter.ALL) activeSegmentFg else colorScheme.keyForeground.copy(alpha = 0.75f)
                        )
                    }

                    // Pinned segment
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(
                                if (currentFilter == ClipboardFilter.PINNED) colorScheme.accentColor else Color.Transparent
                            )
                            .clickable { currentFilter = ClipboardFilter.PINNED }
                            .padding(horizontal = pillHorizontalPadding, vertical = 4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            if (!isVeryCompact) {
                                Icon(
                                    imageVector = Icons.Outlined.PushPin,
                                    contentDescription = null,
                                    tint = if (currentFilter == ClipboardFilter.PINNED) activeSegmentFg else colorScheme.keyForeground.copy(alpha = 0.75f),
                                    modifier = Modifier.size(13.dp)
                                )
                            }
                            Text(
                                text = "Pinned",
                                fontSize = pillFontSize,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                softWrap = false,
                                color = if (currentFilter == ClipboardFilter.PINNED) activeSegmentFg else colorScheme.keyForeground.copy(alpha = 0.75f)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.width(if (isCompact) 4.dp else 8.dp))

                // Edit button (launches settings view)
                Box(
                    modifier = Modifier
                        .size(headerEditSize)
                        .clip(CircleShape)
                        .background(Color(0x22FFFFFF))
                        .clickable(onClick = onOpenSettings),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Edit,
                        contentDescription = "Clipboard settings",
                        tint = colorScheme.keyForeground,
                        modifier = Modifier.size(if (isCompact) 16.dp else 18.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            ScreenshotPermissionBanner()

            // 2. Main Content: 2-column Staggered Grid (Recent above Pinned)
            if (clips.isEmpty() && images.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(bottom = 20.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Copied text will appear here",
                        color = colorScheme.keyForeground.copy(alpha = 0.5f),
                        fontSize = 14.sp
                    )
                }
            } else if (currentFilter == ClipboardFilter.PINNED && pinnedClips.isEmpty() && pinnedImages.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(bottom = 20.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No pinned clips yet",
                        color = colorScheme.keyForeground.copy(alpha = 0.5f),
                        fontSize = 14.sp
                    )
                }
            } else {
                LazyVerticalStaggeredGrid(
                    columns = StaggeredGridCells.Fixed(2),
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.spacedBy(gridSpacing),
                    verticalItemSpacing = gridSpacing,
                    contentPadding = PaddingValues(bottom = 8.dp, top = 2.dp)
                ) {
                    // সাম্প্রতিক: টেক্সট ও ছবি একসাথে এক তালিকায়, শেষে কপি করা সবার আগে
                    if (currentFilter == ClipboardFilter.ALL && recentItems.isNotEmpty()) {
                        item(span = StaggeredGridItemSpan.FullLine) {
                            Text(
                                text = "Recent",
                                color = colorScheme.keyForeground.copy(alpha = 0.6f),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(start = 4.dp, top = 2.dp, bottom = 2.dp)
                            )
                        }
                        items(recentItems, key = { it.key }) { clipItem ->
                            MixedClipCard(
                                item = clipItem,
                                isCompact = isCompact,
                                onClipClick = onClipClick,
                                onClipLongClick = { previewEntry = it },
                                onTogglePin = onTogglePin,
                                onImageClick = onImageClick,
                                onImageDelete = onImageDelete,
                                onImagePin = onImagePin
                            )
                        }
                    }

                    // Pinned section SECOND (below): পিন করা টেক্সট ও ছবি
                    if (pinnedItems.isNotEmpty()) {
                        item(span = StaggeredGridItemSpan.FullLine) {
                            Text(
                                text = "Pinned",
                                color = colorScheme.accentColor,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(start = 4.dp, top = 6.dp, bottom = 2.dp)
                            )
                        }
                        items(pinnedItems, key = { it.key }) { clipItem ->
                            MixedClipCard(
                                item = clipItem,
                                isCompact = isCompact,
                                onClipClick = onClipClick,
                                onClipLongClick = { previewEntry = it },
                                onTogglePin = onTogglePin,
                                onImageClick = onImageClick,
                                onImageDelete = onImageDelete,
                                onImagePin = onImagePin
                            )
                        }
                    }
                }
            }
        }

        // 3. Long-Press Preview & Vertical Action Window (Overlay)
        if (previewEntry != null) {
            val entry = previewEntry!!
            val overlayPadding = if (isCompact) 8.dp else 12.dp
            val previewHeight = minOf(200.dp, (maxHeight - overlayPadding * 2).coerceAtLeast(120.dp))
            val actionColWidth = if (isCompact) 92.dp else 116.dp
            val actionFontSize = if (isCompact) 12.sp else 13.sp
            val actionIconSize = if (isCompact) 15.dp else 17.dp
            val actionContentPadding = PaddingValues(horizontal = if (isCompact) 4.dp else 8.dp, vertical = 0.dp)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(colorScheme.containerBackground.copy(alpha = 0.88f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {
                        previewEntry = null
                    }
                    .padding(overlayPadding),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(previewHeight)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) {}, // Prevent dismiss when tapping dialog itself
                    horizontalArrangement = Arrangement.spacedBy(if (isCompact) 6.dp else 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Left Column: Full clip scrollable card
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(18.dp))
                            .background(colorScheme.keyBackground)
                            .border(BorderStroke(1.dp, Color(0x26FFFFFF)), RoundedCornerShape(18.dp))
                            .padding(if (isCompact) 10.dp else 12.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                        ) {
                            Text(
                                text = entry.text,
                                color = colorScheme.keyForeground,
                                fontSize = 14.sp,
                                lineHeight = 19.sp
                            )

                            if (entry.isOtp) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "OTP Code",
                                    color = colorScheme.accentColor,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }

                    // Right Column: Three buttons stacked vertically (same color as card, icon and text side by side)
                    Column(
                        modifier = Modifier
                            .width(actionColWidth)
                            .fillMaxHeight(),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        // 1. Paste Button (Topmost: rounded top edge radii)
                        Button(
                            onClick = {
                                onClipClick(entry)
                                previewEntry = null
                            },
                            shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp, bottomStart = 6.dp, bottomEnd = 6.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colorScheme.keyBackground,
                                contentColor = colorScheme.keyForeground
                            ),
                            border = BorderStroke(1.dp, Color(0x26FFFFFF)),
                            contentPadding = actionContentPadding,
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.ContentPaste,
                                    contentDescription = null,
                                    tint = colorScheme.keyForeground,
                                    modifier = Modifier.size(actionIconSize)
                                )
                                Spacer(modifier = Modifier.width(if (isCompact) 4.dp else 6.dp))
                                Text(
                                    text = "Paste",
                                    fontSize = actionFontSize,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis,
                                    color = colorScheme.keyForeground
                                )
                            }
                        }

                        // 2. Pin / Unpin Button (Middle: subtle uniform radii)
                        Button(
                            onClick = {
                                onTogglePin(entry)
                                previewEntry = entry.copy(isPinned = !entry.isPinned)
                            },
                            shape = RoundedCornerShape(6.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colorScheme.keyBackground,
                                contentColor = colorScheme.keyForeground
                            ),
                            border = BorderStroke(1.dp, Color(0x26FFFFFF)),
                            contentPadding = actionContentPadding,
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = if (entry.isPinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                                    contentDescription = null,
                                    tint = if (entry.isPinned) colorScheme.accentColor else colorScheme.keyForeground,
                                    modifier = Modifier.size(actionIconSize)
                                )
                                Spacer(modifier = Modifier.width(if (isCompact) 4.dp else 6.dp))
                                Text(
                                    text = if (entry.isPinned) "Unpin" else "Pin",
                                    fontSize = actionFontSize,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis,
                                    color = colorScheme.keyForeground
                                )
                            }
                        }

                        // 3. Delete Button (Bottommost: rounded bottom edge radii)
                        Button(
                            onClick = {
                                onDeleteClip(entry)
                                previewEntry = null
                            },
                            shape = RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp, bottomStart = 20.dp, bottomEnd = 20.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colorScheme.keyBackground,
                                contentColor = colorScheme.keyForeground
                            ),
                            border = BorderStroke(1.dp, Color(0x26FFFFFF)),
                            contentPadding = actionContentPadding,
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Delete,
                                    contentDescription = null,
                                    tint = colorScheme.keyForeground,
                                    modifier = Modifier.size(actionIconSize)
                                )
                                Spacer(modifier = Modifier.width(if (isCompact) 4.dp else 6.dp))
                                Text(
                                    text = "Delete",
                                    fontSize = actionFontSize,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis,
                                    color = colorScheme.keyForeground
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ClipboardCard(
    entry: ClipboardEntry,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onTogglePin: () -> Unit,
    isCompact: Boolean = false,
    modifier: Modifier = Modifier
) {
    val colorScheme = KiebordTheme.colorScheme

    Box(
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 54.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(colorScheme.keyBackground)
            .border(BorderStroke(1.dp, Color(0x18FFFFFF)), RoundedCornerShape(14.dp))
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
            .padding(horizontal = if (isCompact) 8.dp else 10.dp, vertical = 8.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        // Vertically centered clip text with padding on the right for the pin icon
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(end = 24.dp, top = if (entry.isOtp) 14.dp else 0.dp)
                .align(Alignment.CenterStart),
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = entry.text,
                color = colorScheme.keyForeground,
                fontSize = 13.sp,
                lineHeight = 17.sp,
                maxLines = 5,
                overflow = TextOverflow.Ellipsis
            )
        }

        if (entry.isOtp) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .clip(CircleShape)
                    .background(colorScheme.accentColor.copy(alpha = 0.18f))
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            ) {
                Text(
                    text = "OTP",
                    color = colorScheme.accentColor,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .size(24.dp)
                .clickable { onTogglePin() },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (entry.isPinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                contentDescription = if (entry.isPinned) "Unpin" else "Pin",
                tint = if (entry.isPinned) colorScheme.accentColor else colorScheme.keyForeground.copy(alpha = 0.4f),
                modifier = Modifier.size(15.dp)
            )
        }
    }
}


/** ক্লিপবোর্ড তালিকার একটা ঘর: টেক্সট বা ছবি; [time] দিয়ে একসাথে সাজানো হয় (নতুন আগে)। */
private sealed interface ClipListItem {
    val time: Long
    val key: String

    class TextClip(val entry: ClipboardEntry) : ClipListItem {
        override val time: Long get() = entry.timestamp
        override val key: String get() = "t_" + entry.id
    }

    class ImageClip(val file: java.io.File) : ClipListItem {
        override val time: Long get() = file.lastModified()
        override val key: String get() = "i_" + file.absolutePath
    }
}

@Composable
private fun MixedClipCard(
    item: ClipListItem,
    isCompact: Boolean,
    onClipClick: (ClipboardEntry) -> Unit,
    onClipLongClick: (ClipboardEntry) -> Unit,
    onTogglePin: (ClipboardEntry) -> Unit,
    onImageClick: (java.io.File) -> Unit,
    onImageDelete: (java.io.File) -> Unit,
    onImagePin: (java.io.File) -> Unit
) {
    when (item) {
        is ClipListItem.TextClip -> ClipboardCard(
            entry = item.entry,
            onClick = { onClipClick(item.entry) },
            onLongClick = { onClipLongClick(item.entry) },
            onTogglePin = { onTogglePin(item.entry) },
            isCompact = isCompact
        )
        is ClipListItem.ImageClip -> ClipImageCard(
            file = item.file,
            onClick = { onImageClick(item.file) },
            onDelete = { onImageDelete(item.file) },
            onPin = { onImagePin(item.file) }
        )
    }
}
