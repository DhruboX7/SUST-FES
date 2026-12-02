package com.aistudio.feslibrary.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.outlined.Article
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.aistudio.feslibrary.R
import com.aistudio.feslibrary.data.model.Course
import com.aistudio.feslibrary.data.model.NoticeItem
import com.aistudio.feslibrary.data.model.QuickLinkItem
import com.aistudio.feslibrary.data.model.ResourceItem
import com.aistudio.feslibrary.data.model.YearRoutine
import com.aistudio.feslibrary.data.util.AssetResolver
import com.aistudio.feslibrary.ui.components.*
import com.aistudio.feslibrary.ui.navigation.AppRoute
import com.aistudio.feslibrary.ui.theme.CormorantFontFamily
import com.aistudio.feslibrary.ui.theme.LocalFesStrings

private data class QuickNavTile(
    val route: AppRoute,
    val label: String,
    val icon: ImageVector,
    val tag: String
)

@Composable
fun CatalogScreen(
    resources: List<ResourceItem>,
    courses: List<Course>,
    notices: List<NoticeItem>,
    routines: List<YearRoutine>,
    quickLinks: List<QuickLinkItem>,
    bookmarkIds: Set<String>,
    onToggleBookmark: (String) -> Unit,
    onNavigate: (AppRoute) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalFesStrings.current
    val context = LocalContext.current

    var searchQuery by remember { mutableStateOf("") }
    var selectedYear by remember { mutableStateOf("all") }
    var selectedSemester by remember { mutableStateOf("all") }
    var selectedCategory by remember { mutableStateOf("all") }
    var selectedCourseCode by remember { mutableStateOf("all") }
    var courseDropdownExpanded by remember { mutableStateOf(false) }
    var viewingResource by remember { mutableStateOf<ResourceItem?>(null) }

    val availableCourses = remember(courses, selectedYear, selectedSemester) {
        courses.filter { c ->
            (selectedYear == "all" || c.year == selectedYear) &&
                (selectedSemester == "all" || c.semester == selectedSemester || c.semester == "both")
        }
    }

    val filteredResources = remember(resources, courses, searchQuery, selectedYear, selectedSemester, selectedCategory, selectedCourseCode) {
        resources.filter { res ->
            val q = searchQuery.trim().lowercase()
            val courseObj = courses.find { it.code.equals(res.courseCode, ignoreCase = true) }
            val matchesQuery = q.isBlank() ||
                res.title.lowercase().contains(q) ||
                res.courseCode.lowercase().contains(q) ||
                res.courseTitle.lowercase().contains(q) ||
                (courseObj?.shortCode?.lowercase()?.contains(q) == true) ||
                (courseObj?.contents?.any { it.lowercase().contains(q) } == true) ||
                (res.authorOrTeacher?.lowercase()?.contains(q) == true) ||
                (res.description?.lowercase()?.contains(q) == true) ||
                (res.sessionYear?.contains(q) == true)
            val matchesYear = selectedYear == "all" || res.year == selectedYear
            val matchesSem = selectedSemester == "all" || res.semester == selectedSemester || res.semester == "both" || res.semester == "all"
            val matchesCat = selectedCategory == "all" || res.category == selectedCategory
            val matchesCourse = selectedCourseCode == "all" ||
                res.courseCode.equals(selectedCourseCode, ignoreCase = true) ||
                (courseObj?.shortCode?.let { res.courseCode.contains(it, ignoreCase = true) } == true)
            matchesQuery && matchesYear && matchesSem && matchesCat && matchesCourse
        }
    }

    val quickTiles = remember(strings) {
        listOf(
            QuickNavTile(AppRoute.ExamBank, strings.pyq, Icons.Outlined.Description, "nav_tile_pyq"),
            QuickNavTile(AppRoute.Syllabus, strings.syllabus, Icons.AutoMirrored.Filled.MenuBook, "nav_tile_syllabus"),
            QuickNavTile(AppRoute.Coverpage, strings.coverpage, Icons.AutoMirrored.Outlined.Article, "nav_tile_coverpage"),
            QuickNavTile(AppRoute.Cgpa, strings.cgpa, Icons.Outlined.Calculate, "nav_tile_cgpa"),
            QuickNavTile(AppRoute.Species, strings.species, Icons.Outlined.Park, "nav_tile_species"),
            QuickNavTile(AppRoute.Gallery, strings.gallery, Icons.Outlined.Collections, "nav_tile_gallery"),
            QuickNavTile(AppRoute.BatchFund, strings.batchFund, Icons.Outlined.AccountBalanceWallet, "nav_tile_batch_fund"),
            QuickNavTile(AppRoute.Faculty, strings.faculty, Icons.Outlined.Groups, "nav_tile_faculty")
        )
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Notices Ticker
        if (notices.isNotEmpty()) {
            item {
                RecentNoticesTicker(
                    notices = notices,
                    onNoticeClick = { onNavigate(AppRoute.Notices) }
                )
            }
        }

        // Hero Banner Card
        item {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(176.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.hero_forestry_sust),
                            contentDescription = "SUST Forestry Campus Forest Canopy",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(
                                            Color.Black.copy(alpha = 0.25f),
                                            Color(0xFF11261D).copy(alpha = 0.88f)
                                        )
                                    )
                                )
                        )
                        Column(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(16.dp)
                        ) {
                            Text(
                                text = strings.uniTitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFBBC4A6),
                                fontWeight = FontWeight.SemiBold
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = strings.deptTitle,
                                style = MaterialTheme.typography.titleLarge,
                                color = Color(0xFFF3F1E8)
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = strings.editorialMotto,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontFamily = CormorantFontFamily,
                                    fontStyle = FontStyle.Italic
                                ),
                                color = Color(0xFFEAE7DA)
                            )
                        }
                    }

                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = strings.heroSubtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(12.dp))
                        // Stats Strip
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            StatChip("${resources.size} Resources", Modifier.weight(1f))
                            StatChip("${courses.size} OBE Courses", Modifier.weight(1f))
                            StatChip("${notices.size} Notices", Modifier.weight(1f))
                        }
                    }
                }
            }
        }

        // Quick Navigation Hub
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = strings.quickNavHeading,
                    style = MaterialTheme.typography.titleLarge
                )
                Text(
                    text = strings.quickNavSubheading,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                val rows = quickTiles.chunked(2)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    rows.forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            pair.forEach { tile ->
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 54.dp)
                                        .clip(MaterialTheme.shapes.medium)
                                        .clickable { onNavigate(tile.route) }
                                        .testTag(tile.tag),
                                    shape = MaterialTheme.shapes.medium,
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Icon(
                                            tile.icon,
                                            contentDescription = tile.label,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Text(
                                            text = tile.label,
                                            style = MaterialTheme.typography.labelLarge,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                            if (pair.size == 1) {
                                Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }

        // Dated Routine Calendar
        if (routines.isNotEmpty()) {
            item {
                DatedRoutineCalendar(routines = routines)
            }
        }

        // Search & Study Catalog Filters
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionHeader(
                    eyebrow = "Digital Repository",
                    title = strings.catalog,
                    subtitle = "Filter lecture slides, notes, practical manuals, books, and syllabi"
                )
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text(strings.searchPlaceholder) },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.isNotBlank()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Filled.Clear, contentDescription = "Clear search")
                            }
                        }
                    },
                    singleLine = true,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("catalog_search_input")
                )

                // Year filter
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val years = listOf(
                        "all" to strings.allYears,
                        "1" to strings.firstYear,
                        "2" to strings.secondYear,
                        "3" to strings.thirdYear,
                        "4" to strings.fourthYear,
                        "msc" to strings.mscYear,
                        "general" to "General"
                    )
                    items(years) { (key, label) ->
                        FilterChip(
                            selected = selectedYear == key,
                            onClick = { selectedYear = key },
                            label = { Text(label) }
                        )
                    }
                }

                // Category filter
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val cats = listOf(
                        "all" to strings.allTypes,
                        "slides" to strings.lectureSlides,
                        "notes" to strings.classNotes,
                        "pyq" to strings.examBankPyqs,
                        "practical" to strings.labFieldManuals,
                        "book" to strings.refBooks,
                        "syllabus" to strings.syllabusGuides
                    )
                    items(cats) { (key, label) ->
                        FilterChip(
                            selected = selectedCategory == key,
                            onClick = { selectedCategory = key },
                            label = { Text(label) }
                        )
                    }
                }

                // Semester toggle + Course Picker
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    listOf("all" to strings.bothSemesters, "1" to strings.semesterOne, "2" to strings.semesterTwo).forEach { (key, label) ->
                        FilterChip(
                            selected = selectedSemester == key,
                            onClick = {
                                selectedSemester = key
                                selectedCourseCode = "all"
                            },
                            label = { Text(label) }
                        )
                    }
                    Box {
                        FilterChip(
                            selected = selectedCourseCode != "all",
                            onClick = { courseDropdownExpanded = true },
                            label = {
                                Text(
                                    if (selectedCourseCode == "all") "Course" else selectedCourseCode,
                                    maxLines = 1
                                )
                            }
                        )
                        DropdownMenu(
                            expanded = courseDropdownExpanded,
                            onDismissRequest = { courseDropdownExpanded = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("All Courses") },
                                onClick = {
                                    selectedCourseCode = "all"
                                    courseDropdownExpanded = false
                                }
                            )
                            availableCourses.take(40).forEach { c ->
                                DropdownMenuItem(
                                    text = { Text("${c.code} • ${c.title}", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                    onClick = {
                                        selectedCourseCode = c.code
                                        courseDropdownExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        if (filteredResources.isEmpty()) {
            item {
                EmptyStateCard(
                    title = "No matching resources",
                    message = "Try clearing filters or submit a new study note using Contribute."
                )
            }
        } else {
            items(filteredResources, key = { it.id }) { resource ->
                ResourceCard(
                    resource = resource,
                    isBookmarked = bookmarkIds.contains(resource.id),
                    onBookmarkToggle = { onToggleBookmark(resource.id) },
                    onOpen = { viewingResource = resource },
                    onCopyLink = { AssetResolver.copyToClipboard(context, resource.title, resource.driveUrl) },
                    onCourseClick = {
                        val course = courses.find { it.code.equals(resource.courseCode, ignoreCase = true) }
                        if (course != null) onNavigate(AppRoute.CourseDetail(course.id))
                    }
                )
            }
        }

        // Quick Links Footer Section
        if (quickLinks.isNotEmpty()) {
            item {
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Department & Academic Links", style = MaterialTheme.typography.titleMedium)
                        quickLinks.forEach { link ->
                            Surface(
                                shape = MaterialTheme.shapes.small,
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(MaterialTheme.shapes.small)
                                    .clickable { AssetResolver.openExternalUrl(context, link.url) }
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(link.title, style = MaterialTheme.typography.titleSmall)
                                        if (!link.description.isNullOrBlank()) {
                                            Text(
                                                link.description,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    Icon(Icons.AutoMirrored.Outlined.OpenInNew, contentDescription = "Open link", modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(24.dp)) }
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
private fun StatChip(label: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.primaryContainer
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
        )
    }
}
