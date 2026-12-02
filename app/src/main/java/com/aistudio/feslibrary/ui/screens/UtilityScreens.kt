package com.aistudio.feslibrary.ui.screens

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.aistudio.feslibrary.R
import com.aistudio.feslibrary.data.model.*
import com.aistudio.feslibrary.data.util.AssetResolver
import com.aistudio.feslibrary.data.util.DriveUrlParser
import com.aistudio.feslibrary.ui.components.DocumentViewerDialog
import com.aistudio.feslibrary.ui.components.EditorialBadge
import com.aistudio.feslibrary.ui.components.EmptyStateCard
import com.aistudio.feslibrary.ui.components.ResourceCard
import com.aistudio.feslibrary.ui.components.SectionHeader
import com.aistudio.feslibrary.ui.navigation.AppRoute
import com.aistudio.feslibrary.ui.theme.LocalFesStrings
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.time.Instant

@Composable
fun BookmarksScreen(
    resources: List<ResourceItem>,
    courses: List<Course>,
    bookmarkIds: Set<String>,
    onToggleBookmark: (String) -> Unit,
    onNavigate: (AppRoute) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalFesStrings.current
    val context = LocalContext.current
    val saved = remember(resources, bookmarkIds) {
        resources.filter { bookmarkIds.contains(it.id) }
    }
    var viewingResource by remember { mutableStateOf<ResourceItem?>(null) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeader(
                eyebrow = "Personal Vault",
                title = strings.bookmarks,
                subtitle = "${saved.size} bookmarked lecture slides, notes, and question papers"
            )
        }
        if (saved.isEmpty()) {
            item {
                EmptyStateCard(
                    title = "No saved resources yet",
                    message = "Tap the bookmark icon on any resource card in the Study Catalog or Exam Bank."
                )
            }
        } else {
            items(saved, key = { it.id }) { res ->
                ResourceCard(
                    resource = res,
                    isBookmarked = true,
                    onBookmarkToggle = { onToggleBookmark(res.id) },
                    onOpen = { viewingResource = res },
                    onCopyLink = { AssetResolver.copyToClipboard(context, res.title, res.driveUrl) },
                    onCourseClick = {
                        courses.find { it.code.equals(res.courseCode, ignoreCase = true) }
                            ?.let { onNavigate(AppRoute.CourseDetail(it.id)) }
                    }
                )
            }
        }
    }

    viewingResource?.let { res ->
        DocumentViewerDialog(
            title = res.title,
            rawUrl = res.driveUrl,
            subtitle = res.courseCode,
            onDismiss = { viewingResource = null }
        )
    }
}

@Composable
fun ContributeScreen(
    requests: List<ContributionRequest>,
    onSubmit: (ContributionRequest) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalFesStrings.current
    val context = LocalContext.current
    val json = remember { Json { ignoreUnknownKeys = true } }

    var entityType by remember { mutableStateOf("resource") }
    var contributorName by remember { mutableStateOf("") }
    var contributorBatch by remember { mutableStateOf("") }
    var title by remember { mutableStateOf("") }
    var secondaryField by remember { mutableStateOf("") } // courseCode / sciName / author / location / category
    var primaryUrl by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var yearVal by remember { mutableStateOf("1") }
    var semVal by remember { mutableStateOf("1") }

    val entityTypes = listOf(
        "resource" to "Study Resource",
        "species" to "Tree Species",
        "gallery" to "Gallery Photo",
        "thesis" to "Thesis",
        "notice" to "Notice",
        "quick_link" to "Quick Link"
    )

    val drivePreview = remember(primaryUrl, entityType) {
        if (entityType == "resource" && primaryUrl.isNotBlank()) {
            DriveUrlParser.parseGoogleDriveUrl(primaryUrl)
        } else null
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            SectionHeader(
                eyebrow = "Open Scholarship",
                title = strings.contribute,
                subtitle = "Submit academic notes, species records, theses, notices, or photos for review"
            )
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(entityTypes) { (key, label) ->
                    FilterChip(
                        selected = entityType == key,
                        onClick = { entityType = key },
                        label = { Text(label) }
                    )
                }
            }
        }

        item {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = contributorName,
                            onValueChange = { contributorName = it },
                            label = { Text("Your Name*") },
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("contrib_name_input")
                        )
                        OutlinedTextField(
                            value = contributorBatch,
                            onValueChange = { contributorBatch = it },
                            label = { Text("Batch (e.g., FES28)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = {
                            Text(
                                when (entityType) {
                                    "species" -> "Common Name*"
                                    "thesis" -> "Thesis Title*"
                                    else -> "Title*"
                                }
                            )
                        },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("contrib_title_input")
                    )

                    OutlinedTextField(
                        value = secondaryField,
                        onValueChange = { secondaryField = it },
                        label = {
                            Text(
                                when (entityType) {
                                    "resource" -> "Course Code (e.g., FES 08211121)"
                                    "species" -> "Scientific Name (e.g., Shorea robusta)"
                                    "thesis" -> "Author & Supervisor"
                                    "gallery" -> "Location & Year"
                                    "notice" -> "Tags (e.g., latest, exam)"
                                    else -> "Category"
                                }
                            )
                        },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (entityType == "resource") {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = yearVal,
                                onValueChange = { yearVal = it },
                                label = { Text("Year (1-4 / msc)") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = semVal,
                                onValueChange = { semVal = it },
                                label = { Text("Semester (1 or 2)") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    if (entityType != "notice") {
                        OutlinedTextField(
                            value = primaryUrl,
                            onValueChange = { primaryUrl = it },
                            label = { Text("Google Drive / Image / Web URL*") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("contrib_url_input")
                        )
                    }

                    drivePreview?.let { parsed ->
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(
                                if (parsed.valid) Icons.Filled.CheckCircle else Icons.Filled.ErrorOutline,
                                contentDescription = null,
                                tint = if (parsed.valid) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = if (parsed.valid) "Valid link (${parsed.fileType.uppercase()})" else (parsed.errorMessage ?: "Invalid URL"),
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }

                    OutlinedTextField(
                        value = description,
                        onValueChange = { description = it },
                        label = { Text("Description / Notes / Abstract") },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Button(
                        enabled = contributorName.isNotBlank() && title.isNotBlank(),
                        onClick = {
                            val now = Instant.now().toString()
                            val payload = when (entityType) {
                                "resource" -> {
                                    val parsed = DriveUrlParser.parseGoogleDriveUrl(primaryUrl)
                                    json.encodeToString(
                                        ResourceItem(
                                            id = "res-${System.currentTimeMillis()}",
                                            title = title.trim(),
                                            courseCode = secondaryField.trim().ifBlank { "FES" },
                                            year = yearVal.trim().ifBlank { "1" },
                                            semester = semVal.trim().ifBlank { "1" },
                                            category = "notes",
                                            driveUrl = primaryUrl.trim(),
                                            fileId = parsed.fileId,
                                            fileType = parsed.fileType,
                                            previewUrl = parsed.previewUrl,
                                            downloadUrl = parsed.downloadUrl,
                                            authorOrTeacher = contributorName.trim(),
                                            description = description.trim(),
                                            createdAt = now
                                        )
                                    )
                                }
                                "species" -> json.encodeToString(
                                    TreeSpecies(
                                        id = "spec-${System.currentTimeMillis()}",
                                        scientificName = secondaryField.trim().ifBlank { title.trim() },
                                        commonName = title.trim(),
                                        banglaName = "",
                                        family = "Plantae",
                                        habitat = description.trim().ifBlank { "Bangladesh Forest" },
                                        conservationStatus = "Least Concern",
                                        distribution = "Sylhet & Bangladesh",
                                        silviculturalNotes = description.trim(),
                                        imageUrl = primaryUrl.trim().ifBlank { null }
                                    )
                                )
                                "gallery" -> json.encodeToString(
                                    GalleryItem(
                                        id = "gal-${System.currentTimeMillis()}",
                                        title = title.trim(),
                                        caption = description.trim(),
                                        location = secondaryField.trim().ifBlank { "SUST Campus" },
                                        year = "2025",
                                        category = "field-tour",
                                        imageUrl = primaryUrl.trim(),
                                        photographer = contributorName.trim()
                                    )
                                )
                                "thesis" -> json.encodeToString(
                                    ThesisItem(
                                        id = "thesis-${System.currentTimeMillis()}",
                                        title = title.trim(),
                                        author = contributorName.trim(),
                                        supervisor = secondaryField.trim().ifBlank { "FES Faculty" },
                                        year = "2025",
                                        abstract = description.trim(),
                                        driveUrl = primaryUrl.trim().ifBlank { null }
                                    )
                                )
                                "notice" -> json.encodeToString(
                                    NoticeItem(
                                        id = "notice-${System.currentTimeMillis()}",
                                        title = title.trim(),
                                        date = java.time.LocalDate.now().toString(),
                                        body = description.trim(),
                                        link = primaryUrl.trim().ifBlank { null },
                                        tags = secondaryField.split(',').map { it.trim() }.filter { it.isNotBlank() }.ifEmpty { listOf("new") }
                                    )
                                )
                                else -> json.encodeToString(
                                    QuickLinkItem(
                                        id = "link-${System.currentTimeMillis()}",
                                        title = title.trim(),
                                        url = primaryUrl.trim(),
                                        category = secondaryField.trim().ifBlank { "general" },
                                        description = description.trim().ifBlank { null }
                                    )
                                )
                            }

                            onSubmit(
                                ContributionRequest(
                                    id = "contrib-${System.currentTimeMillis()}",
                                    entityType = entityType,
                                    title = title.trim(),
                                    contributorName = contributorName.trim(),
                                    contributorBatch = contributorBatch.trim().ifBlank { null },
                                    summary = "${entityType.uppercase()} • ${secondaryField.ifBlank { title }}",
                                    payloadJson = payload,
                                    status = "pending",
                                    submittedAt = now
                                )
                            )
                            title = ""
                            primaryUrl = ""
                            description = ""
                            Toast.makeText(context, "Contribution submitted for admin review!", Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("submit_contribution_btn")
                    ) {
                        Text("Submit for Curator Review")
                    }
                }
            }
        }

        if (requests.isNotEmpty()) {
            item {
                Text("Recent Submissions Ledger (${requests.size})", style = MaterialTheme.typography.titleMedium)
            }
            items(requests, key = { it.id }) { req ->
                Card(
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(req.title, style = MaterialTheme.typography.titleSmall)
                            Text(
                                "${req.contributorName} • ${req.entityType.uppercase()}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        EditorialBadge(
                            label = req.status.uppercase(),
                            containerColor = when (req.status) {
                                "approved" -> MaterialTheme.colorScheme.secondaryContainer
                                "rejected" -> MaterialTheme.colorScheme.errorContainer
                                else -> MaterialTheme.colorScheme.tertiaryContainer
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun AboutScreen(modifier: Modifier = Modifier) {
    val strings = LocalFesStrings.current
    val context = LocalContext.current

    val labs = listOf(
        "Remote Sensing & GIS Laboratory" to "Satellite image classification, LULC modeling, REDD+ carbon mapping, and spatial forestry.",
        "Wood Science & Anatomy Lab" to "Dendrochronology, xylem vessel measurement, timber density, and physical mechanics testing.",
        "Herbarium & Forest Botany Lab" to "Taxonomic voucher specimens and campus arboretum flora documentation.",
        "Forest Ecology & Silviculture Lab" to "Seed germination trials, nursery propagation, soil biogeochemistry, and regeneration surveys.",
        "Wildlife & Protected Area Unit" to "Biodiversity assessment across Lawachara, Ratargul, Satchari, and Sundarbans ecosystems."
    )

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            SectionHeader(
                eyebrow = "Institutional Profile",
                title = strings.about,
                subtitle = "Department of Forestry and Environmental Science • Shahjalal University of Science and Technology"
            )
        }

        item {
            Image(
                painter = painterResource(id = R.drawable.hero_forestry_sust),
                contentDescription = "SUST Forestry Campus",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(190.dp)
                    .clip(MaterialTheme.shapes.large)
            )
        }

        item {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Academic Heritage & Mission", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Situated amidst the lush green hillocks of Kumargaon, Sylhet, the Department of Forestry and Environmental Science (FES) at SUST offers a 4-year Outcome-Based Education (OBE) B.Sc. (Honours) degree in Forestry alongside M.Sc. and Ph.D. research programs covering tropical silviculture, climate resilience, RS/GIS, mangrove ecology, and watershed management.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        }

        item {
            Text("Specialized Research Laboratories", style = MaterialTheme.typography.titleLarge)
        }
        items(labs) { (labName, desc) ->
            Card(
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(labName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(desc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = { AssetResolver.openExternalUrl(context, "https://www.sust.edu/d/fes") },
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                ) {
                    Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("SUST FES Portal")
                }
                OutlinedButton(
                    onClick = { AssetResolver.openEmail(context, "fes-office@sust.edu") },
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                ) {
                    Text("Email Office")
                }
            }
        }
    }
}
