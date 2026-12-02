package com.aistudio.feslibrary.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.aistudio.feslibrary.data.model.NoticeItem
import com.aistudio.feslibrary.data.model.YearRoutine
import com.aistudio.feslibrary.data.util.AssetResolver
import com.aistudio.feslibrary.ui.components.*
import com.aistudio.feslibrary.ui.theme.LocalFesStrings

@Composable
fun NoticesScreen(
    notices: List<NoticeItem>,
    routines: List<YearRoutine>,
    modifier: Modifier = Modifier
) {
    val strings = LocalFesStrings.current
    val context = LocalContext.current

    var selectedTab by remember { mutableIntStateOf(0) }
    var selectedTag by remember { mutableStateOf("all") }
    var lightboxNotice by remember { mutableStateOf<NoticeItem?>(null) }
    var attachmentDoc by remember { mutableStateOf<Pair<String, String>?>(null) }

    val availableTags = remember(notices) {
        listOf("all", "important", "latest", "new", "exam", "field-tour")
    }

    val filteredNotices = remember(notices, selectedTag) {
        notices.sortedWith(
            compareByDescending<NoticeItem> { it.pinned }.thenByDescending { it.date }
        ).filter { n ->
            selectedTag == "all" || n.tags.any { it.equals(selectedTag, ignoreCase = true) }
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        TabRow(selectedTabIndex = selectedTab) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = { Text("Notices (${notices.size})") },
                modifier = Modifier.testTag("tab_notices")
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = { Text("Class Routine") },
                modifier = Modifier.testTag("tab_routine")
            )
        }

        if (selectedTab == 0) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    SectionHeader(
                        eyebrow = "Departmental Board",
                        title = strings.notices,
                        subtitle = "Official notices, exam schedules, circulars, and field tour announcements"
                    )
                }

                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(availableTags) { tag ->
                            FilterChip(
                                selected = selectedTag == tag,
                                onClick = { selectedTag = tag },
                                label = { Text(tag.replace('-', ' ').replaceFirstChar { it.uppercase() }) }
                            )
                        }
                    }
                }

                if (filteredNotices.isEmpty()) {
                    item {
                        EmptyStateCard("No notices in this category", "Check back or select All notices.")
                    }
                } else {
                    items(filteredNotices, key = { it.id }) { notice ->
                        Card(
                            shape = MaterialTheme.shapes.large,
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(
                                width = if (notice.pinned) 1.5.dp else 1.dp,
                                color = if (notice.pinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                            )
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                        if (notice.pinned) {
                                            Icon(
                                                Icons.Filled.PushPin,
                                                contentDescription = "Pinned",
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                        Text(
                                            text = notice.date,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.secondary,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        notice.tags.take(3).forEach { tag ->
                                            EditorialBadge(
                                                label = tag.uppercase(),
                                                containerColor = if (tag == "important") MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.secondaryContainer,
                                                contentColor = if (tag == "important") MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSecondaryContainer
                                            )
                                        }
                                    }
                                }

                                Text(notice.title, style = MaterialTheme.typography.titleMedium)
                                Text(notice.body, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)

                                if (!notice.imageUrl.isNullOrBlank()) {
                                    AsyncImage(
                                        model = AssetResolver.resolveImageModel(notice.imageUrl),
                                        contentDescription = notice.title,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(140.dp)
                                            .clip(MaterialTheme.shapes.medium)
                                            .clickable { lightboxNotice = notice }
                                    )
                                }

                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    if (!notice.attachmentUrl.isNullOrBlank()) {
                                        FilledTonalButton(
                                            onClick = { attachmentDoc = notice.title to notice.attachmentUrl },
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        ) {
                                            Icon(Icons.Outlined.Description, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("Attachment")
                                        }
                                    }
                                    if (!notice.link.isNullOrBlank()) {
                                        OutlinedButton(
                                            onClick = { AssetResolver.openExternalUrl(context, notice.link) },
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        ) {
                                            Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("Link")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    SectionHeader(
                        eyebrow = "Academic Schedule",
                        title = "Class Routine Matrix",
                        subtitle = "Day-by-day undergraduate schedule for Academic Building E & labs"
                    )
                }
                item {
                    DatedRoutineCalendar(routines = routines)
                }
                items(routines, key = { "${it.year}-${it.semester}" }) { yrRoutine ->
                    Card(
                        shape = MaterialTheme.shapes.medium,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "Year ${yrRoutine.year} · Semester ${yrRoutine.semester} (${yrRoutine.schedule.size} classes)",
                                style = MaterialTheme.typography.titleMedium
                            )
                            yrRoutine.schedule.forEach { slot ->
                                RoutineSlotRow(slot)
                            }
                        }
                    }
                }
            }
        }
    }

    lightboxNotice?.let { n ->
        ImageLightboxDialog(
            imageUrl = n.imageUrl.orEmpty(),
            title = n.title,
            subtitle = n.date,
            onDismiss = { lightboxNotice = null }
        )
    }

    attachmentDoc?.let { (title, url) ->
        DocumentViewerDialog(
            title = title,
            rawUrl = url,
            subtitle = "Notice Attachment",
            onDismiss = { attachmentDoc = null }
        )
    }
}
