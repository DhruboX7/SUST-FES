package com.aistudio.feslibrary.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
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
import com.aistudio.feslibrary.data.model.ResourceItem
import com.aistudio.feslibrary.data.model.SyllabusProgress
import com.aistudio.feslibrary.data.util.AssetResolver
import com.aistudio.feslibrary.ui.components.DocumentViewerDialog
import com.aistudio.feslibrary.ui.components.EditorialBadge
import com.aistudio.feslibrary.ui.components.ResourceCard

@Composable
fun CourseDetailScreen(
    courseId: String,
    courses: List<Course>,
    resources: List<ResourceItem>,
    progress: SyllabusProgress,
    bookmarkIds: Set<String>,
    onToggleCourseCompletion: (Course) -> Unit,
    onToggleTopicCompletion: (Course, Int) -> Unit,
    onToggleBookmark: (String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val course = remember(courses, courseId) { courses.find { it.id == courseId } }
    var viewingResource by remember { mutableStateOf<ResourceItem?>(null) }

    if (course == null) {
        Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Course not found", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(12.dp))
                Button(onClick = onBack) { Text("Back to Syllabus") }
            }
        }
        return
    }

    val relatedResources = remember(resources, course) {
        resources.filter {
            it.courseCode.equals(course.code, ignoreCase = true) ||
                it.courseCode.equals(course.shortCode, ignoreCase = true)
        }
    }
    val isCompleted = progress.completedCourseIds.contains(course.id)
    val completedTopics = progress.completedTopicKeys[course.id].orEmpty()

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
                Text("Course Specification", style = MaterialTheme.typography.titleMedium)
            }
        }

        item {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = course.code,
                            style = MaterialTheme.typography.labelLarge.copy(fontFamily = FontFamily.Monospace),
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                        EditorialBadge("Year ${course.year} · Sem ${course.semester}")
                        EditorialBadge("${course.credits} Credits")
                    }
                    Text(course.title, style = MaterialTheme.typography.headlineSmall)
                    Text(
                        text = "${course.courseType} • Theory: ${course.hoursTheory}h • Lab/Field: ${course.hoursLab}h",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    Text(course.description, style = MaterialTheme.typography.bodyMedium)

                    Spacer(Modifier.height(4.dp))
                    Button(
                        onClick = { onToggleCourseCompletion(course) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("toggle_course_complete_${course.id}")
                    ) {
                        Icon(
                            if (isCompleted) Icons.Filled.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(if (isCompleted) "Course Completed" else "Mark Course Completed")
                    }
                }
            }
        }

        if (!course.rationale.isNullOrBlank()) {
            item {
                DetailCard(title = "Course Rationale") {
                    Text(course.rationale, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }

        if (course.objectives.isNotEmpty()) {
            item {
                DetailCard(title = "Course Objectives") {
                    course.objectives.forEachIndexed { idx, obj ->
                        Text("${idx + 1}. $obj", style = MaterialTheme.typography.bodySmall)
                        Spacer(Modifier.height(4.dp))
                    }
                }
            }
        }

        if (course.contents.isNotEmpty()) {
            item {
                Text(
                    "Syllabus Units (${completedTopics.size}/${course.contents.size} completed)",
                    style = MaterialTheme.typography.titleLarge
                )
            }
            itemsIndexed(course.contents) { idx, unit ->
                val checked = completedTopics.contains(idx)
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = checked,
                            onCheckedChange = { onToggleTopicCompletion(course, idx) }
                        )
                        Text(
                            text = unit,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(end = 8.dp)
                        )
                    }
                }
            }
        }

        if (course.recommendedBooks.isNotEmpty()) {
            item {
                DetailCard(title = "Recommended References") {
                    course.recommendedBooks.forEach { book ->
                        Text("• $book", style = MaterialTheme.typography.bodySmall)
                        Spacer(Modifier.height(4.dp))
                    }
                }
            }
        }

        if (relatedResources.isNotEmpty()) {
            item {
                Text("Linked Library Resources (${relatedResources.size})", style = MaterialTheme.typography.titleLarge)
            }
            items(relatedResources, key = { it.id }) { res ->
                ResourceCard(
                    resource = res,
                    isBookmarked = bookmarkIds.contains(res.id),
                    onBookmarkToggle = { onToggleBookmark(res.id) },
                    onOpen = { viewingResource = res },
                    onCopyLink = { AssetResolver.copyToClipboard(context, res.title, res.driveUrl) }
                )
            }
        }
    }

    viewingResource?.let { res ->
        DocumentViewerDialog(
            title = res.title,
            rawUrl = res.driveUrl,
            subtitle = "${res.courseCode} • ${res.category.uppercase()}",
            onDismiss = { viewingResource = null }
        )
    }
}

@Composable
private fun DetailCard(title: String, content: @Composable ColumnScope.() -> Unit) {
    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(2.dp))
            content()
        }
    }
}
