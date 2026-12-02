package com.aistudio.feslibrary.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.aistudio.feslibrary.data.model.Course
import com.aistudio.feslibrary.data.model.CourseGradeEntry
import com.aistudio.feslibrary.data.util.GradingUtils
import com.aistudio.feslibrary.ui.components.SectionHeader
import com.aistudio.feslibrary.ui.theme.LocalFesStrings
import java.util.Locale

@Composable
fun CgpaScreen(
    courses: List<Course>,
    savedEntries: List<CourseGradeEntry>,
    onSaveEntries: (List<CourseGradeEntry>) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalFesStrings.current
    var entries by remember(savedEntries) { mutableStateOf(savedEntries) }

    // Target CGPA planner fields
    var currentCgpa by remember { mutableStateOf("3.40") }
    var completedCredits by remember { mutableStateOf("40") }
    var upcomingCredits by remember { mutableStateOf("20") }
    var targetCgpa by remember { mutableStateOf("3.55") }

    // Add custom course dialog
    var showAddDialog by remember { mutableStateOf(false) }

    val gpaResult = remember(entries) { GradingUtils.calculateGpa(entries) }
    val requiredGpa = remember(currentCgpa, completedCredits, upcomingCredits, targetCgpa) {
        GradingUtils.calculateRequiredGpa(
            currentCgpa.toDoubleOrNull(),
            completedCredits.toDoubleOrNull(),
            upcomingCredits.toDoubleOrNull(),
            targetCgpa.toDoubleOrNull()
        )
    }

    fun updateAndSave(next: List<CourseGradeEntry>) {
        entries = next
        onSaveEntries(next)
    }

    val semesters = listOf(
        "1" to "1" to "1-1",
        "1" to "2" to "1-2",
        "2" to "1" to "2-1",
        "2" to "2" to "2-2",
        "3" to "1" to "3-1",
        "3" to "2" to "3-2",
        "4" to "1" to "4-1",
        "4" to "2" to "4-2"
    )

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeader(
                eyebrow = "SUST 4.00 Scale",
                title = strings.cgpa,
                subtitle = "Calculate semester GPA from official FES credits and plan your cumulative target"
            )
        }

        // GPA Hero Card
        item {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Calculated Semester GPA", style = MaterialTheme.typography.labelMedium)
                        Text(
                            text = String.format(Locale.US, "%.2f", gpaResult.gpa),
                            style = MaterialTheme.typography.displayLarge,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("Attempted: ${gpaResult.totalCredits} Cr", style = MaterialTheme.typography.bodySmall)
                        Text("Earned: ${gpaResult.earnedCredits} Cr", style = MaterialTheme.typography.bodySmall)
                        Text("${entries.size} Courses", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }

        // Load Semester One-Tap Strip
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Load OBE Semester Courses", style = MaterialTheme.typography.titleSmall)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(semesters) { (yrSem, label) ->
                        val (yr, sem) = yrSem
                        FilledTonalButton(
                            onClick = {
                                val semCourses = courses.filter { it.year == yr && it.semester == sem }
                                if (semCourses.isNotEmpty()) {
                                    updateAndSave(
                                        semCourses.map {
                                            CourseGradeEntry("cgpa-${it.code}", it.code, it.title, it.credits, "A")
                                        }
                                    )
                                }
                            },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("load_sem_$label")
                        ) {
                            Text("Sem $label")
                        }
                    }
                }
            }
        }

        // Add Custom Course Button
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Course Grades", style = MaterialTheme.typography.titleMedium)
                OutlinedButton(
                    onClick = { showAddDialog = true },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("add_custom_course_btn")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Add Course")
                }
            }
        }

        items(entries, key = { it.id }) { entry ->
            var gradeExpanded by remember { mutableStateOf(false) }
            Card(
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${entry.courseCode} • ${entry.credits} Cr",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(entry.courseTitle, style = MaterialTheme.typography.bodyMedium)
                    }
                    Box {
                        OutlinedButton(
                            onClick = { gradeExpanded = true },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("grade_picker_${entry.id}")
                        ) {
                            Text(entry.letterGrade, fontWeight = FontWeight.Bold)
                        }
                        DropdownMenu(
                            expanded = gradeExpanded,
                            onDismissRequest = { gradeExpanded = false }
                        ) {
                            GradingUtils.SUST_GRADE_SCALE.forEach { g ->
                                DropdownMenuItem(
                                    text = { Text("${g.letter} (${String.format(Locale.US, "%.2f", g.gradePoint)})") },
                                    onClick = {
                                        updateAndSave(entries.map { if (it.id == entry.id) it.copy(letterGrade = g.letter) else it })
                                        gradeExpanded = false
                                    }
                                )
                            }
                        }
                    }
                    IconButton(
                        onClick = { updateAndSave(entries.filterNot { it.id == entry.id }) },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(Icons.Outlined.Delete, contentDescription = "Remove course")
                    }
                }
            }
        }

        // Target CGPA Planner
        item {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Target CGPA Planner", style = MaterialTheme.typography.titleMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = currentCgpa,
                            onValueChange = { currentCgpa = it },
                            label = { Text("Current CGPA") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = completedCredits,
                            onValueChange = { completedCredits = it },
                            label = { Text("Completed Cr") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = upcomingCredits,
                            onValueChange = { upcomingCredits = it },
                            label = { Text("Upcoming Cr") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = targetCgpa,
                            onValueChange = { targetCgpa = it },
                            label = { Text("Target CGPA") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    requiredGpa?.let { req ->
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = if (req > 4.0) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.secondaryContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = if (req > 4.0) {
                                    "Required GPA: ${String.format(Locale.US, "%.2f", req)} (exceeds 4.00 cap)"
                                } else {
                                    "Required GPA in upcoming semester: ${String.format(Locale.US, "%.2f", req.coerceAtLeast(0.0))}"
                                },
                                style = MaterialTheme.typography.labelLarge,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                }
            }
        }

        // Reference Scale Card
        item {
            Card(
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("SUST Official Grading Scale", style = MaterialTheme.typography.titleMedium)
                    GradingUtils.SUST_GRADE_SCALE.forEach { g ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(g.letter, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                            Text(String.format(Locale.US, "%.2f", g.gradePoint), style = MaterialTheme.typography.bodySmall)
                            Text(g.marksRange, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        var code by remember { mutableStateOf("FES 08210000") }
        var title by remember { mutableStateOf("") }
        var credits by remember { mutableStateOf("3.0") }
        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("Add Custom Course") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = code, onValueChange = { code = it }, label = { Text("Course Code") }, singleLine = true)
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Course Title") }, singleLine = true)
                    OutlinedTextField(value = credits, onValueChange = { credits = it }, label = { Text("Credits") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = {
                    val cr = credits.toDoubleOrNull() ?: 3.0
                    updateAndSave(
                        entries + CourseGradeEntry(
                            id = "custom-${System.currentTimeMillis()}",
                            courseCode = code.ifBlank { "FES" },
                            courseTitle = title.ifBlank { "Elective Course" },
                            credits = cr,
                            letterGrade = "A"
                        )
                    )
                    showAddDialog = false
                }) { Text("Add") }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) { Text("Cancel") }
            }
        )
    }
}
