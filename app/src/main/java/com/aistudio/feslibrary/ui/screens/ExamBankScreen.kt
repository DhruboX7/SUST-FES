package com.aistudio.feslibrary.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.aistudio.feslibrary.data.model.Course
import com.aistudio.feslibrary.data.model.ResourceItem
import com.aistudio.feslibrary.data.util.AssetResolver
import com.aistudio.feslibrary.ui.components.*
import com.aistudio.feslibrary.ui.navigation.AppRoute
import com.aistudio.feslibrary.ui.theme.LocalFesStrings

@Composable
fun ExamBankScreen(
    resources: List<ResourceItem>,
    courses: List<Course>,
    bookmarkIds: Set<String>,
    onToggleBookmark: (String) -> Unit,
    onNavigate: (AppRoute) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalFesStrings.current
    val context = LocalContext.current

    var query by remember { mutableStateOf("") }
    var selectedYear by remember { mutableStateOf("all") }
    var selectedTerm by remember { mutableStateOf("all") }
    var viewingResource by remember { mutableStateOf<ResourceItem?>(null) }

    val pyqs = remember(resources, query, selectedYear, selectedTerm) {
        resources.filter { res ->
            res.category.equals("pyq", ignoreCase = true)
        }.filter { res ->
            val q = query.trim().lowercase()
            val matchesQuery = q.isBlank() ||
                res.title.lowercase().contains(q) ||
                res.courseCode.lowercase().contains(q) ||
                res.courseTitle.lowercase().contains(q) ||
                (res.sessionYear?.lowercase()?.contains(q) == true)
            val matchesYear = selectedYear == "all" || res.year == selectedYear
            val matchesTerm = selectedTerm == "all" || res.examTerm.equals(selectedTerm, ignoreCase = true)
            matchesQuery && matchesYear && matchesTerm
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeader(
                eyebrow = "Examination Archive",
                title = strings.pyq,
                subtitle = "Previous year semester final, midterm, and term-test question papers"
            )
        }

        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search course code, title, or session (e.g., 2023-24)") },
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
                    .testTag("exambank_search_input")
            )
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val years = listOf(
                        "all" to strings.allYears,
                        "1" to strings.firstYear,
                        "2" to strings.secondYear,
                        "3" to strings.thirdYear,
                        "4" to strings.fourthYear
                    )
                    items(years) { (key, label) ->
                        FilterChip(
                            selected = selectedYear == key,
                            onClick = { selectedYear = key },
                            label = { Text(label) }
                        )
                    }
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val terms = listOf(
                        "all" to "All Exams",
                        "final" to "Semester Final",
                        "midterm" to "Midterm / TT",
                        "quiz" to "Quiz / Viva"
                    )
                    items(terms) { (key, label) ->
                        FilterChip(
                            selected = selectedTerm == key,
                            onClick = { selectedTerm = key },
                            label = { Text(label) }
                        )
                    }
                }
            }
        }

        if (pyqs.isEmpty()) {
            item {
                EmptyStateCard(
                    title = "No question papers found",
                    message = "Adjust year/term filters or submit a question paper from Contribute."
                )
            }
        } else {
            items(pyqs, key = { it.id }) { res ->
                ResourceCard(
                    resource = res,
                    isBookmarked = bookmarkIds.contains(res.id),
                    onBookmarkToggle = { onToggleBookmark(res.id) },
                    onOpen = { viewingResource = res },
                    onCopyLink = { AssetResolver.copyToClipboard(context, res.title, res.driveUrl) },
                    onCourseClick = {
                        val course = courses.find { it.code.equals(res.courseCode, ignoreCase = true) }
                        if (course != null) onNavigate(AppRoute.CourseDetail(course.id))
                    }
                )
            }
        }
    }

    viewingResource?.let { res ->
        DocumentViewerDialog(
            title = res.title,
            rawUrl = res.driveUrl,
            subtitle = "${res.courseCode} • ${res.sessionYear ?: "Exam Archive"}",
            onDismiss = { viewingResource = null }
        )
    }
}
