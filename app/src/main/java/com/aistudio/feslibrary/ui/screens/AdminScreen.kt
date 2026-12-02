package com.aistudio.feslibrary.ui.screens

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.aistudio.feslibrary.data.model.*
import com.aistudio.feslibrary.data.util.BotanyKnowledgeBase
import com.aistudio.feslibrary.data.util.DriveUrlParser
import com.aistudio.feslibrary.ui.components.EditorialBadge
import com.aistudio.feslibrary.ui.components.EmptyStateCard
import com.aistudio.feslibrary.ui.components.SectionHeader
import com.aistudio.feslibrary.ui.theme.LocalFesStrings
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate

@Composable
fun AdminScreen(
    isUnlocked: Boolean,
    onVerifyPin: suspend (String) -> Boolean,
    onLock: () -> Unit,
    contributions: List<ContributionRequest>,
    resources: List<ResourceItem>,
    notices: List<NoticeItem>,
    speciesList: List<TreeSpecies>,
    courses: List<Course>,
    routines: List<YearRoutine>,
    batchFunds: List<BatchFundRecord>,
    gallery: List<GalleryItem>,
    studentPhotos: List<StudentPhotoItem>,
    theses: List<ThesisItem>,
    quickLinks: List<QuickLinkItem>,
    onApproveContribution: (ContributionRequest, String?) -> Unit,
    onRejectContribution: (ContributionRequest, String?) -> Unit,
    onDeleteContribution: (String) -> Unit,
    onUpsertResource: (ResourceItem) -> Unit,
    onDeleteResource: (String) -> Unit,
    onUpsertNotice: (NoticeItem) -> Unit,
    onDeleteNotice: (String) -> Unit,
    onUpsertSpecies: (TreeSpecies) -> Unit,
    onDeleteSpecies: (String) -> Unit,
    onUpsertRoutine: (YearRoutine) -> Unit,
    onUpsertBatchFund: (BatchFundRecord) -> Unit,
    onDeleteBatchFund: (String) -> Unit,
    onUpsertStudentPhoto: (StudentPhotoItem) -> Unit,
    onDeleteGalleryItem: (String) -> Unit,
    onDeleteStudentPhoto: (String) -> Unit,
    onDeleteThesis: (String) -> Unit,
    onDeleteQuickLink: (String) -> Unit,
    onExportBackup: suspend () -> String,
    onImportBackup: suspend (String) -> Result<Unit>,
    onChangePin: (String) -> Unit,
    onResetDefaults: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalFesStrings.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    if (!isUnlocked) {
        var pinInput by remember { mutableStateOf("") }
        var errorMsg by remember { mutableStateOf<String?>(null) }

        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.widthIn(max = 420.dp).fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Icon(Icons.Outlined.AdminPanelSettings, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(36.dp))
                    Text(strings.manage, style = MaterialTheme.typography.headlineSmall)
                    Text(
                        "Enter the departmental curator PIN to review student submissions and manage academic records.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = pinInput,
                        onValueChange = { pinInput = it; errorMsg = null },
                        label = { Text("Curator PIN") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        isError = errorMsg != null,
                        supportingText = errorMsg?.let { { Text(it) } },
                        modifier = Modifier.fillMaxWidth().testTag("admin_pin_input")
                    )
                    Button(
                        onClick = {
                            scope.launch {
                                val ok = onVerifyPin(pinInput)
                                if (!ok) errorMsg = "Incorrect PIN. Try again."
                            }
                        },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("admin_unlock_btn")
                    ) { Text("Unlock Portal Management") }
                }
            }
        }
        return
    }

    val pendingCount = contributions.count { it.status == "pending" }
    val tabs = listOf(
        "queue" to "Queue ($pendingCount)",
        "resources" to "Resources",
        "notices" to "Notices",
        "species" to "Species",
        "routine" to "Routine",
        "fund" to "Batch Fund",
        "media" to "Media & Theses",
        "backup" to "Backup & PIN"
    )
    var selectedTab by remember { mutableStateOf("queue") }

    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(strings.manage, style = MaterialTheme.typography.titleLarge)
            OutlinedButton(
                onClick = onLock,
                modifier = Modifier.heightIn(min = 48.dp).testTag("admin_lock_btn")
            ) {
                Icon(Icons.Outlined.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Lock")
            }
        }

        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(tabs) { (key, label) ->
                FilterChip(
                    selected = selectedTab == key,
                    onClick = { selectedTab = key },
                    label = { Text(label) }
                )
            }
        }

        Spacer(Modifier.height(6.dp))

        when (selectedTab) {
            "queue" -> AdminQueuePanel(
                contributions = contributions,
                onApprove = onApproveContribution,
                onReject = onRejectContribution,
                onDelete = onDeleteContribution
            )
            "resources" -> AdminResourcesPanel(
                resources = resources,
                onUpsert = onUpsertResource,
                onDelete = onDeleteResource
            )
            "notices" -> AdminNoticesPanel(
                notices = notices,
                onUpsert = onUpsertNotice,
                onDelete = onDeleteNotice
            )
            "species" -> AdminSpeciesPanel(
                speciesList = speciesList,
                onUpsert = onUpsertSpecies,
                onDelete = onDeleteSpecies
            )
            "routine" -> AdminRoutinePanel(
                routines = routines,
                courses = courses,
                onUpsertRoutine = onUpsertRoutine
            )
            "fund" -> AdminBatchFundPanel(
                batchFunds = batchFunds,
                onUpsertBatchFund = onUpsertBatchFund,
                onDeleteBatchFund = onDeleteBatchFund
            )
            "media" -> AdminMediaAndThesesPanel(
                gallery = gallery,
                studentPhotos = studentPhotos,
                theses = theses,
                quickLinks = quickLinks,
                onUpsertStudentPhoto = onUpsertStudentPhoto,
                onDeleteGalleryItem = onDeleteGalleryItem,
                onDeleteStudentPhoto = onDeleteStudentPhoto,
                onDeleteThesis = onDeleteThesis,
                onDeleteQuickLink = onDeleteQuickLink
            )
            "backup" -> AdminBackupAndSettingsPanel(
                onExportBackup = onExportBackup,
                onImportBackup = onImportBackup,
                onChangePin = onChangePin,
                onResetDefaults = {
                    onResetDefaults()
                    Toast.makeText(context, "Reset complete", Toast.LENGTH_SHORT).show()
                }
            )
        }
    }
}

@Composable
private fun AdminQueuePanel(
    contributions: List<ContributionRequest>,
    onApprove: (ContributionRequest, String?) -> Unit,
    onReject: (ContributionRequest, String?) -> Unit,
    onDelete: (String) -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (contributions.isEmpty()) {
            item {
                EmptyStateCard("Review queue is clear", "Student submissions will appear here for approval.")
            }
        } else {
            items(contributions, key = { it.id }) { req ->
                Card(
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            EditorialBadge("${req.entityType.uppercase()} • ${req.status.uppercase()}")
                            IconButton(onClick = { onDelete(req.id) }, modifier = Modifier.size(40.dp)) {
                                Icon(Icons.Outlined.Delete, contentDescription = "Delete submission")
                            }
                        }
                        Text(req.title, style = MaterialTheme.typography.titleMedium)
                        Text("By ${req.contributorName}${req.contributorBatch?.let { " ($it)" }.orEmpty()}", style = MaterialTheme.typography.bodySmall)
                        Text(req.summary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        if (req.status == "pending") {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = { onApprove(req, "Approved by FES Curator") },
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                ) { Text("Approve") }
                                OutlinedButton(
                                    onClick = { onReject(req, "Needs revision") },
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                ) { Text("Reject") }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminResourcesPanel(
    resources: List<ResourceItem>,
    onUpsert: (ResourceItem) -> Unit,
    onDelete: (String) -> Unit
) {
    val context = LocalContext.current
    var title by remember { mutableStateOf("") }
    var courseCode by remember { mutableStateOf("FES 08211121") }
    var category by remember { mutableStateOf("notes") }
    var driveUrl by remember { mutableStateOf("") }
    var year by remember { mutableStateOf("1") }
    var sem by remember { mutableStateOf("1") }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Add Study Resource", style = MaterialTheme.typography.titleMedium)
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title*") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = courseCode, onValueChange = { courseCode = it }, label = { Text("Course Code") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = category, onValueChange = { category = it }, label = { Text("Category (notes/pyq/slides)") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = year, onValueChange = { year = it }, label = { Text("Year") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = sem, onValueChange = { sem = it }, label = { Text("Sem") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    OutlinedTextField(value = driveUrl, onValueChange = { driveUrl = it }, label = { Text("Drive / Document URL*") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Button(
                        enabled = title.isNotBlank() && driveUrl.isNotBlank(),
                        onClick = {
                            val parsed = DriveUrlParser.parseGoogleDriveUrl(driveUrl)
                            onUpsert(
                                ResourceItem(
                                    id = "res-${System.currentTimeMillis()}",
                                    title = title.trim(),
                                    courseCode = courseCode.trim(),
                                    year = year.trim(),
                                    semester = sem.trim(),
                                    category = category.trim().lowercase(),
                                    driveUrl = driveUrl.trim(),
                                    fileId = parsed.fileId,
                                    fileType = DriveUrlParser.guessFileType(driveUrl, category),
                                    previewUrl = parsed.previewUrl,
                                    downloadUrl = parsed.downloadUrl,
                                    createdAt = Instant.now().toString()
                                )
                            )
                            title = ""
                            driveUrl = ""
                            Toast.makeText(context, "Resource saved", Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) { Text("Publish Resource") }
                }
            }
        }

        items(resources, key = { it.id }) { res ->
            Card(
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(res.title, style = MaterialTheme.typography.titleSmall)
                        Text("${res.courseCode} • ${res.category.uppercase()}", style = MaterialTheme.typography.bodySmall)
                    }
                    IconButton(onClick = { onDelete(res.id) }, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Outlined.Delete, contentDescription = "Delete resource")
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminNoticesPanel(
    notices: List<NoticeItem>,
    onUpsert: (NoticeItem) -> Unit,
    onDelete: (String) -> Unit
) {
    val context = LocalContext.current
    var title by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }
    var pinned by remember { mutableStateOf(true) }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Publish Department Notice", style = MaterialTheme.typography.titleMedium)
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Notice Title*") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = body, onValueChange = { body = it }, label = { Text("Notice Body*") }, minLines = 3, modifier = Modifier.fillMaxWidth())
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = pinned, onCheckedChange = { pinned = it })
                        Text("Pin to top & notices ticker")
                    }
                    Button(
                        enabled = title.isNotBlank() && body.isNotBlank(),
                        onClick = {
                            onUpsert(
                                NoticeItem(
                                    id = "notice-${System.currentTimeMillis()}",
                                    title = title.trim(),
                                    date = LocalDate.now().toString(),
                                    body = body.trim(),
                                    pinned = pinned,
                                    tags = listOf("latest", "important")
                                )
                            )
                            title = ""
                            body = ""
                            Toast.makeText(context, "Notice published", Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) { Text("Post Notice") }
                }
            }
        }

        items(notices, key = { it.id }) { n ->
            Card(
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(n.title, style = MaterialTheme.typography.titleSmall)
                        Text(n.date, style = MaterialTheme.typography.bodySmall)
                    }
                    IconButton(onClick = { onDelete(n.id) }, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Outlined.Delete, contentDescription = "Delete notice")
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminSpeciesPanel(
    speciesList: List<TreeSpecies>,
    onUpsert: (TreeSpecies) -> Unit,
    onDelete: (String) -> Unit
) {
    val context = LocalContext.current
    var queryName by remember { mutableStateOf("") }
    var sciName by remember { mutableStateOf("") }
    var commonName by remember { mutableStateOf("") }
    var banglaName by remember { mutableStateOf("") }
    var family by remember { mutableStateOf("") }
    var habitat by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Add Tree Species (with Auto-Enrich)", style = MaterialTheme.typography.titleMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = queryName,
                            onValueChange = { queryName = it },
                            label = { Text("Lookup Name") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        FilledTonalButton(
                            enabled = queryName.isNotBlank(),
                            onClick = {
                                val enriched = BotanyKnowledgeBase.verifyAndEnrichSpecies(queryName, speciesList)
                                sciName = enriched.scientificName
                                commonName = enriched.commonName
                                banglaName = enriched.banglaName
                                family = enriched.family
                                habitat = enriched.habitat
                                notes = enriched.silviculturalNotes
                                Toast.makeText(context, enriched.taxonomyNotes, Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) { Text("Enrich") }
                    }
                    OutlinedTextField(value = sciName, onValueChange = { sciName = it }, label = { Text("Scientific Name*") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = commonName, onValueChange = { commonName = it }, label = { Text("Common Name*") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = banglaName, onValueChange = { banglaName = it }, label = { Text("Bangla Name") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = family, onValueChange = { family = it }, label = { Text("Family") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = habitat, onValueChange = { habitat = it }, label = { Text("Habitat") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Silvicultural Notes") }, modifier = Modifier.fillMaxWidth())
                    Button(
                        enabled = sciName.isNotBlank() && commonName.isNotBlank(),
                        onClick = {
                            onUpsert(
                                TreeSpecies(
                                    id = "spec-${System.currentTimeMillis()}",
                                    scientificName = sciName.trim(),
                                    commonName = commonName.trim(),
                                    banglaName = banglaName.trim(),
                                    family = family.trim().ifBlank { "Plantae" },
                                    habitat = habitat.trim().ifBlank { "Forests of Bangladesh" },
                                    conservationStatus = "Least Concern (IUCN)",
                                    distribution = "Bangladesh",
                                    silviculturalNotes = notes.trim()
                                )
                            )
                            sciName = ""; commonName = ""; banglaName = ""; family = ""; habitat = ""; notes = ""
                            Toast.makeText(context, "Species saved", Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) { Text("Save Species") }
                }
            }
        }

        items(speciesList, key = { it.id }) { s ->
            Card(
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(s.scientificName, style = MaterialTheme.typography.titleSmall.copy(fontStyle = FontStyle.Italic))
                        Text("${s.commonName} (${s.banglaName}) • ${s.family}", style = MaterialTheme.typography.bodySmall)
                    }
                    IconButton(onClick = { onDelete(s.id) }, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Outlined.Delete, contentDescription = "Delete species")
                    }
                }
            }
        }
    }
}
