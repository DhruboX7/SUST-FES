package com.aistudio.feslibrary.ui.screens

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.AddAPhoto
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.aistudio.feslibrary.data.model.StudentPhotoItem
import com.aistudio.feslibrary.data.model.TreeSpecies
import com.aistudio.feslibrary.data.util.AssetResolver
import com.aistudio.feslibrary.ui.components.DocumentViewerDialog
import com.aistudio.feslibrary.ui.components.EditorialBadge
import com.aistudio.feslibrary.ui.components.EmptyStateCard
import com.aistudio.feslibrary.ui.components.SectionHeader
import com.aistudio.feslibrary.ui.theme.LocalFesStrings
import java.time.Instant
import java.time.LocalDate

@Composable
fun SpeciesScreen(
    speciesList: List<TreeSpecies>,
    studentPhotos: List<StudentPhotoItem>,
    onSubmitStudentPhoto: (StudentPhotoItem) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalFesStrings.current
    val isBangla = strings.lang == "bn"
    var query by remember { mutableStateOf("") }
    var selectedEcosystem by remember { mutableStateOf("All") }
    var selectedSpecies by remember { mutableStateOf<TreeSpecies?>(null) }
    var submitPhotoSpecies by remember { mutableStateOf<TreeSpecies?>(null) }
    var showTreeListPdf by remember { mutableStateOf(false) }

    val ecosystems = remember(speciesList) {
        listOf("All") + speciesList.mapNotNull { it.forestEcosystem?.takeIf { e -> e.isNotBlank() } }.distinct().sorted()
    }

    val filtered = remember(speciesList, query, selectedEcosystem) {
        speciesList.filter { s ->
            val q = query.trim().lowercase()
            val matchesQuery = q.isBlank() ||
                s.scientificName.lowercase().contains(q) ||
                s.commonName.lowercase().contains(q) ||
                s.banglaName.contains(query.trim()) ||
                s.family.lowercase().contains(q)
            val matchesEco = selectedEcosystem == "All" || s.forestEcosystem == selectedEcosystem
            matchesQuery && matchesEco
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeader(
                eyebrow = "Dendrology & Herbarium",
                title = strings.species,
                subtitle = "${speciesList.size} timber, mangrove, medicinal, and plantation tree species of Bangladesh"
            )
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilledTonalButton(
                    onClick = { showTreeListPdf = true },
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Outlined.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Major Tree List PDF")
                }
                OutlinedButton(
                    onClick = { submitPhotoSpecies = TreeSpecies(id = "", scientificName = "") },
                    modifier = Modifier.heightIn(min = 48.dp).testTag("submit_species_photo_btn")
                ) {
                    Icon(Icons.Outlined.AddAPhoto, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Photo")
                }
            }
        }

        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search scientific, Bangla, English name or family...") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                trailingIcon = {
                    if (query.isNotBlank()) {
                        IconButton(onClick = { query = "" }) {
                            Icon(Icons.Filled.Clear, contentDescription = "Clear")
                        }
                    }
                },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("species_search_input")
            )
        }

        if (ecosystems.size > 1) {
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(ecosystems) { eco ->
                        FilterChip(
                            selected = selectedEcosystem == eco,
                            onClick = { selectedEcosystem = eco },
                            label = { Text(eco) }
                        )
                    }
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                EmptyStateCard("No tree species found", "Try clearing your search or selecting All ecosystems.")
            }
        } else {
            items(filtered, key = { it.id }) { spec ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { selectedSpecies = spec }
                        .testTag("species_card_${spec.id}"),
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (!spec.imageUrl.isNullOrBlank()) {
                            AsyncImage(
                                model = AssetResolver.resolveImageModel(spec.imageUrl),
                                contentDescription = spec.commonName,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(76.dp)
                                    .clip(MaterialTheme.shapes.small)
                            )
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                text = spec.scientificName,
                                style = MaterialTheme.typography.titleMedium.copy(fontStyle = FontStyle.Italic),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${spec.commonName} • ${spec.banglaName}",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                EditorialBadge(spec.family)
                                if (!spec.forestEcosystem.isNullOrBlank()) {
                                    EditorialBadge(spec.forestEcosystem)
                                }
                            }
                            Text(
                                text = if (isBangla && !spec.habitatBn.isNullOrBlank()) spec.habitatBn else spec.habitat,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }

    selectedSpecies?.let { spec ->
        val approvedForSpecies = studentPhotos.filter {
            (it.status == "approved" || it.status == "featured") &&
                (it.treeSpeciesId == spec.id || it.speciesScientificName.equals(spec.scientificName, ignoreCase = true))
        }
        SpeciesDetailDialog(
            species = spec,
            studentPhotos = approvedForSpecies,
            isBangla = isBangla,
            onSubmitPhotoClick = {
                selectedSpecies = null
                submitPhotoSpecies = spec
            },
            onDismiss = { selectedSpecies = null }
        )
    }

    submitPhotoSpecies?.let { target ->
        SubmitStudentPhotoDialog(
            defaultSpecies = target.takeIf { it.id.isNotBlank() },
            speciesList = speciesList,
            onSubmit = { photo ->
                onSubmitStudentPhoto(photo)
                submitPhotoSpecies = null
            },
            onDismiss = { submitPhotoSpecies = null }
        )
    }

    if (showTreeListPdf) {
        DocumentViewerDialog(
            title = "Major Tree Species List of Bangladesh",
            rawUrl = "/assets/aistudio/Tree_Species_List_864f7844.pdf",
            subtitle = "SUST FES Dendrology Roster",
            onDismiss = { showTreeListPdf = false }
        )
    }
}

@Composable
private fun SpeciesDetailDialog(
    species: TreeSpecies,
    studentPhotos: List<StudentPhotoItem>,
    isBangla: Boolean,
    onSubmitPhotoClick: () -> Unit,
    onDismiss: () -> Unit
) {
    val allPhotos = remember(species, studentPhotos) {
        buildList {
            species.imageUrl?.takeIf { it.isNotBlank() }?.let { add(it to (species.photoCredit ?: species.commonName)) }
            species.morePhotos.forEach { p ->
                if (p.url.isNotBlank()) add(p.url to (p.caption ?: p.credit ?: species.scientificName))
            }
            studentPhotos.forEach { sp ->
                if (sp.imageUrl.isNotBlank()) add(sp.imageUrl to "${sp.title} — ${sp.studentName}")
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.background
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            species.scientificName,
                            style = MaterialTheme.typography.titleLarge.copy(fontStyle = FontStyle.Italic)
                        )
                        Text(
                            "${species.commonName} (${species.banglaName})",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Filled.Close, contentDescription = "Close")
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (allPhotos.isNotEmpty()) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(allPhotos) { (url, caption) ->
                                Column(modifier = Modifier.width(240.dp)) {
                                    AsyncImage(
                                        model = AssetResolver.resolveImageModel(url),
                                        contentDescription = caption,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(160.dp)
                                            .clip(MaterialTheme.shapes.medium)
                                    )
                                    Text(
                                        text = caption,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        EditorialBadge("Family: ${species.family}")
                        EditorialBadge(species.conservationStatus)
                    }

                    InfoBlock("Habitat", if (isBangla && !species.habitatBn.isNullOrBlank()) species.habitatBn else species.habitat)
                    InfoBlock("Distribution", if (isBangla && !species.distributionBn.isNullOrBlank()) species.distributionBn else species.distribution)
                    if (species.uses.isNotEmpty()) {
                        InfoBlock("Silvicultural & Timber Uses", species.uses.joinToString(" • "))
                    }
                    InfoBlock(
                        "Silvicultural Notes",
                        if (isBangla && !species.silviculturalNotesBn.isNullOrBlank()) species.silviculturalNotesBn else species.silviculturalNotes
                    )

                    Button(
                        onClick = onSubmitPhotoClick,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Outlined.AddAPhoto, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Submit Field Observation Photo")
                    }
                }
            }
        }
    }
}

@Composable
private fun InfoBlock(label: String, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        Text(value, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
fun SubmitStudentPhotoDialog(
    defaultSpecies: TreeSpecies?,
    speciesList: List<TreeSpecies>,
    onSubmit: (StudentPhotoItem) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var studentName by remember { mutableStateOf("") }
    var studentBatch by remember { mutableStateOf("") }
    var title by remember { mutableStateOf(defaultSpecies?.commonName?.let { "$it Field Observation" }.orEmpty()) }
    var location by remember { mutableStateOf("") }
    var caption by remember { mutableStateOf("") }
    var imageUrl by remember { mutableStateOf("") }
    var selectedSpeciesName by remember { mutableStateOf(defaultSpecies?.scientificName.orEmpty()) }

    val picker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            imageUrl = uri.toString()
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Submit Field Observation") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(value = studentName, onValueChange = { studentName = it }, label = { Text("Your Name*") }, singleLine = true)
                OutlinedTextField(value = studentBatch, onValueChange = { studentBatch = it }, label = { Text("Batch / Session") }, singleLine = true)
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Photo Title*") }, singleLine = true)
                OutlinedTextField(value = selectedSpeciesName, onValueChange = { selectedSpeciesName = it }, label = { Text("Species Scientific Name") }, singleLine = true)
                OutlinedTextField(value = location, onValueChange = { location = it }, label = { Text("Location (e.g., Lawachara / SUST)") }, singleLine = true)
                OutlinedTextField(value = caption, onValueChange = { caption = it }, label = { Text("Field Notes / Caption") })
                OutlinedTextField(value = imageUrl, onValueChange = { imageUrl = it }, label = { Text("Image URL or Pick Photo*") }, singleLine = true)
                FilledTonalButton(
                    onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Pick From Device Gallery")
                }
            }
        },
        confirmButton = {
            Button(
                enabled = studentName.isNotBlank() && title.isNotBlank() && imageUrl.isNotBlank(),
                onClick = {
                    val matched = speciesList.find { it.scientificName.equals(selectedSpeciesName, ignoreCase = true) }
                    onSubmit(
                        StudentPhotoItem(
                            id = "stu-${System.currentTimeMillis()}",
                            studentName = studentName.trim(),
                            studentBatch = studentBatch.trim().ifBlank { null },
                            title = title.trim(),
                            caption = caption.trim(),
                            location = location.trim().ifBlank { "Sylhet, Bangladesh" },
                            date = LocalDate.now().toString(),
                            imageUrl = imageUrl.trim(),
                            treeSpeciesId = matched?.id,
                            speciesScientificName = matched?.scientificName ?: selectedSpeciesName.trim().ifBlank { null },
                            status = "pending",
                            submittedAt = Instant.now().toString()
                        )
                    )
                    Toast.makeText(context, "Submitted for curator review", Toast.LENGTH_SHORT).show()
                }
            ) { Text("Submit") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
