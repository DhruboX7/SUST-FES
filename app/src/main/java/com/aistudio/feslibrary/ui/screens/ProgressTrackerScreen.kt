package com.aistudio.feslibrary.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.aistudio.feslibrary.data.model.Course
import com.aistudio.feslibrary.data.model.SyllabusProgress
import com.aistudio.feslibrary.data.util.CoverPdfRenderer
import com.aistudio.feslibrary.ui.components.SectionHeader
import com.aistudio.feslibrary.ui.theme.LocalFesStrings
import kotlin.math.roundToInt

@Composable
fun ProgressTrackerScreen(
    courses: List<Course>,
    progress: SyllabusProgress,
    onToggleCourseCompletion: (Course) -> Unit,
    onToggleTopicCompletion: (Course, Int) -> Unit,
    onResetProgress: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalFesStrings.current
    val context = LocalContext.current

    var selectedYear by remember { mutableStateOf("1") }
    var expandedCourseId by remember { mutableStateOf<String?>(null) }
    var showResetConfirm by remember { mutableStateOf(false) }

    val totalCredits = remember(courses) { courses.sumOf { it.credits }.coerceAtLeast(1.0) }
    val earnedCredits = remember(courses, progress) {
        courses.filter { progress.completedCourseIds.contains(it.id) }.sumOf { it.credits }
    }
    val overallPct = ((earnedCredits / totalCredits) * 100.0).roundToInt().coerceIn(0, 100)

    val yearCourses = remember(courses, selectedYear) {
        courses.filter { it.year == selectedYear }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeader(
                eyebrow = "Degree Audit",
                title = strings.progress,
                subtitle = "Track completed courses and individual OBE syllabus topics toward 160 credits"
            )
        }

        // Overall Credit Summary Card
        item {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Overall Degree Progress", style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "${earnedCredits} / ${totalCredits} Credits (${progress.completedCourseIds.size}/${courses.size} courses)",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = "$overallPct%",
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    LinearProgressIndicator(
                        progress = { (earnedCredits / totalCredits).toFloat().coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp),
                        trackColor = MaterialTheme.colorScheme.surfaceVariant
                    )

                    // Year pills
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf("1", "2", "3", "4").forEach { yr ->
                            val yrList = courses.filter { it.year == yr }
                            val yrEarned = yrList.filter { progress.completedCourseIds.contains(it.id) }.sumOf { it.credits }
                            val yrTotal = yrList.sumOf { it.credits }.coerceAtLeast(1.0)
                            val yrPct = ((yrEarned / yrTotal) * 100.0).roundToInt()
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { selectedYear = yr },
                                shape = MaterialTheme.shapes.small,
                                color = if (selectedYear == yr) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant
                            ) {
                                Column(
                                    modifier = Modifier.padding(8.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text("Year $yr", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                    Text("$yrPct%", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilledTonalButton(
                            onClick = {
                                val report = buildString {
                                    appendLine("SUST FES Degree Progress Audit")
                                    appendLine("Completed: ${progress.completedCourseIds.size}/${courses.size} courses ($earnedCredits / $totalCredits credits - $overallPct%)")
                                    appendLine()
                                    courses.filter { progress.completedCourseIds.contains(it.id) }.forEach { c ->
                                        appendLine("[x] ${c.code} - ${c.title} (${c.credits} cr)")
                                    }
                                }
                                CoverPdfRenderer.shareTextFile(context, "FES_Progress_Audit.txt", report)
                            },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("export_progress_button")
                        ) {
                            Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Export Audit")
                        }
                        OutlinedButton(
                            onClick = { showResetConfirm = true },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("reset_progress_button")
                        ) {
                            Icon(Icons.Outlined.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Reset")
                        }
                    }
                }
            }
        }

        // Year switcher tabs
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("1" to "1st Year", "2" to "2nd Year", "3" to "3rd Year", "4" to "4th Year").forEach { (yr, lbl) ->
                    FilterChip(
                        selected = selectedYear == yr,
                        onClick = { selectedYear = yr },
                        label = { Text(lbl) }
                    )
                }
            }
        }

        items(yearCourses, key = { it.id }) { course ->
            val isDone = progress.completedCourseIds.contains(course.id)
            val checkedTopics = progress.completedTopicKeys[course.id].orEmpty()
            val isExpanded = expandedCourseId == course.id

            Card(
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = isDone,
                            onCheckedChange = { onToggleCourseCompletion(course) },
                            modifier = Modifier.testTag("progress_check_${course.id}")
                        )
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clickable {
                                    expandedCourseId = if (isExpanded) null else course.id
                                }
                        ) {
                            Text(
                                text = "${course.code} • Sem ${course.semester} • ${course.credits} Cr",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                            Text(course.title, style = MaterialTheme.typography.titleSmall)
                            if (course.contents.isNotEmpty()) {
                                Text(
                                    text = "${checkedTopics.size}/${course.contents.size} topics covered",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        if (course.contents.isNotEmpty()) {
                            IconButton(
                                onClick = { expandedCourseId = if (isExpanded) null else course.id },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(
                                    if (isExpanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                                    contentDescription = "Expand syllabus topics"
                                )
                            }
                        }
                    }

                    AnimatedVisibility(visible = isExpanded && course.contents.isNotEmpty()) {
                        Column(
                            modifier = Modifier.padding(start = 12.dp, top = 6.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            course.contents.forEachIndexed { idx, topic ->
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Checkbox(
                                        checked = checkedTopics.contains(idx),
                                        onCheckedChange = { onToggleTopicCompletion(course, idx) }
                                    )
                                    Text(topic, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            title = { Text("Reset Syllabus Progress?") },
            text = { Text("This clears all checked courses and topic progress on this device.") },
            confirmButton = {
                Button(onClick = {
                    onResetProgress()
                    showResetConfirm = false
                }) { Text("Reset") }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) { Text("Cancel") }
            }
        )
    }
}
