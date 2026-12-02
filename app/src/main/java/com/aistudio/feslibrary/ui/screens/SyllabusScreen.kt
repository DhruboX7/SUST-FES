package com.aistudio.feslibrary.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.TrackChanges
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.aistudio.feslibrary.data.model.Course
import com.aistudio.feslibrary.data.model.SyllabusProgress
import com.aistudio.feslibrary.ui.components.DocumentViewerDialog
import com.aistudio.feslibrary.ui.components.EditorialBadge
import com.aistudio.feslibrary.ui.components.EmptyStateCard
import com.aistudio.feslibrary.ui.components.SectionHeader
import com.aistudio.feslibrary.ui.navigation.AppRoute
import com.aistudio.feslibrary.ui.theme.LocalFesStrings

@Composable
fun SyllabusScreen(
    courses: List<Course>,
    progress: SyllabusProgress,
    onCourseClick: (String) -> Unit,
    onNavigate: (AppRoute) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalFesStrings.current
    var query by remember { mutableStateOf("") }
    var selectedYear by remember { mutableStateOf("all") }
    var selectedSem by remember { mutableStateOf("all") }
    var selectedType by remember { mutableStateOf("all") }
    var showCurriculumPdf by remember { mutableStateOf(false) }

    val filtered = remember(courses, query, selectedYear, selectedSem, selectedType) {
        courses.filter { c ->
            val q = query.trim().lowercase()
            val matchesQuery = q.isBlank() ||
                c.code.lowercase().contains(q) ||
                c.shortCode.lowercase().contains(q) ||
                c.title.lowercase().contains(q) ||
                c.description.lowercase().contains(q)
            val matchesYear = selectedYear == "all" || c.year == selectedYear
            val matchesSem = selectedSem == "all" || c.semester == selectedSem
            val matchesType = selectedType == "all" || c.courseType.equals(selectedType, ignoreCase = true)
            matchesQuery && matchesYear && matchesSem && matchesType
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeader(
                eyebrow = "OBE Curriculum 2025-26",
                title = strings.syllabus,
                subtitle = "${courses.size} B.Sc. (Honours) courses totaling 160 credits across 8 semesters"
            )
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = { showCurriculumPdf = true },
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("open_obe_pdf_button")
                ) {
                    Icon(Icons.Outlined.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("OBE PDF")
                }
                OutlinedButton(
                    onClick = { onNavigate(AppRoute.Progress) },
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("goto_progress_button")
                ) {
                    Icon(Icons.Outlined.TrackChanges, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Tracker")
                }
            }
        }

        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search course code (FES 08211121) or topic...") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                trailingIcon = {
                    if (query.isNotBlank()) {
                        IconButton(onClick = { query = "" }) {
                            Icon(Icons.Filled.Clear, contentDescription = "Clear search")
                        }
                    }
                },
                singleLine = true,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("syllabus_search_input")
            )
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(
                        listOf(
                            "all" to strings.allYears,
                            "1" to strings.firstYear,
                            "2" to strings.secondYear,
                            "3" to strings.thirdYear,
                            "4" to strings.fourthYear
                        )
                    ) { (key, label) ->
                        FilterChip(
                            selected = selectedYear == key,
                            onClick = { selectedYear = key },
                            label = { Text(label) }
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("all" to "All Sem", "1" to "Sem I", "2" to "Sem II").forEach { (k, lbl) ->
                        FilterChip(selected = selectedSem == k, onClick = { selectedSem = k }, label = { Text(lbl) })
                    }
                    listOf("all" to "All", "Theory" to "Theory", "Sessional" to "Sessional").forEach { (k, lbl) ->
                        FilterChip(selected = selectedType == k, onClick = { selectedType = k }, label = { Text(lbl) })
                    }
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                EmptyStateCard(
                    title = "No matching courses",
                    message = "Try adjusting year, semester, or search query."
                )
            }
        } else {
            items(filtered, key = { it.id }) { course ->
                val isCompleted = progress.completedCourseIds.contains(course.id)
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onCourseClick(course.id) }
                        .testTag("syllabus_course_${course.id}"),
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = course.code,
                                    style = MaterialTheme.typography.labelLarge.copy(fontFamily = FontFamily.Monospace),
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold
                                )
                                EditorialBadge(label = "${course.credits} Cr • ${course.courseType}")
                                if (isCompleted) {
                                    Icon(
                                        Icons.Filled.CheckCircle,
                                        contentDescription = "Completed",
                                        tint = MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            Icon(
                                Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = "Open course",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = course.title,
                            style = MaterialTheme.typography.titleMedium
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = course.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "Year ${course.year} · Semester ${course.semester} • ${course.contents.size} syllabus units",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                }
            }
        }
    }

    if (showCurriculumPdf) {
        DocumentViewerDialog(
            title = "OBE Curriculum: B.Sc. (Honours) in Forestry",
            rawUrl = "/assets/aistudio/Final_BSc_Curriculum-2025-2026_9f635d9c.pdf",
            subtitle = "Official Session 2025-2026 • 160 Credits",
            onDismiss = { showCurriculumPdf = false }
        )
    }
}
