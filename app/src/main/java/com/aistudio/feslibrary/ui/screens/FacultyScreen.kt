package com.aistudio.feslibrary.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.aistudio.feslibrary.data.model.OfficialFaculty
import com.aistudio.feslibrary.data.util.AssetResolver
import com.aistudio.feslibrary.ui.components.EditorialBadge
import com.aistudio.feslibrary.ui.components.EmptyStateCard
import com.aistudio.feslibrary.ui.components.SectionHeader
import com.aistudio.feslibrary.ui.theme.LocalFesStrings

@Composable
fun FacultyScreen(
    facultyList: List<OfficialFaculty>,
    modifier: Modifier = Modifier
) {
    val strings = LocalFesStrings.current
    val context = LocalContext.current
    var query by remember { mutableStateOf("") }
    var designationFilter by remember { mutableStateOf("All") }
    var selectedFaculty by remember { mutableStateOf<OfficialFaculty?>(null) }

    val designations = listOf("All", "Professor", "Associate Professor", "Assistant Professor", "Lecturer")

    val filtered = remember(facultyList, query, designationFilter) {
        facultyList.filter { f ->
            val q = query.trim().lowercase()
            val matchesQuery = q.isBlank() ||
                f.name.lowercase().contains(q) ||
                f.designation.lowercase().contains(q) ||
                f.researchAreas.any { it.lowercase().contains(q) } ||
                (f.bio?.lowercase()?.contains(q) == true)
            val matchesDesig = designationFilter == "All" || f.designation.equals(designationFilter, ignoreCase = true)
            matchesQuery && matchesDesig
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeader(
                eyebrow = "Academic Leadership",
                title = strings.faculty,
                subtitle = "${facultyList.size} faculty profiles with research areas, teaching portfolios, and selected publications"
            )
        }

        // Department Office Card
        item {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Departmental Office • Academic Building E", style = MaterialTheme.typography.titleSmall)
                    Text("SUST, Sylhet-3114, Bangladesh", style = MaterialTheme.typography.bodySmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(onClick = { AssetResolver.openEmail(context, "fes-office@sust.edu") }) {
                            Text("fes-office@sust.edu")
                        }
                        TextButton(onClick = { AssetResolver.openExternalUrl(context, "https://www.sust.edu/d/fes") }) {
                            Text("Official Portal")
                        }
                    }
                }
            }
        }

        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search name, designation, or research focus...") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                trailingIcon = {
                    if (query.isNotBlank()) {
                        IconButton(onClick = { query = "" }) {
                            Icon(Icons.Filled.Clear, contentDescription = "Clear")
                        }
                    }
                },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("faculty_search_input")
            )
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(designations) { desig ->
                    FilterChip(
                        selected = designationFilter == desig,
                        onClick = { designationFilter = desig },
                        label = { Text(desig) }
                    )
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                EmptyStateCard("No faculty matched", "Try clearing filters or searching by surname.")
            }
        } else {
            items(filtered, key = { it.id }) { prof ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { selectedFaculty = prof }
                        .testTag("faculty_card_${prof.id}"),
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AsyncImage(
                            model = AssetResolver.resolveImageModel(prof.photoUrl),
                            contentDescription = prof.name,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(68.dp)
                                .clip(CircleShape)
                        )
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text(prof.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                EditorialBadge(if (prof.isHead) "${prof.designation} & Head" else prof.designation)
                                if (prof.onLeave || prof.availabilityLabel?.contains("Leave", true) == true) {
                                    EditorialBadge(
                                        prof.availabilityLabel ?: "Study Leave",
                                        containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                                        contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                                    )
                                }
                            }
                            if (prof.researchAreas.isNotEmpty()) {
                                Text(
                                    text = prof.researchAreas.take(3).joinToString(" • "),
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
    }

    selectedFaculty?.let { prof ->
        FacultyDetailDialog(
            faculty = prof,
            onDismiss = { selectedFaculty = null }
        )
    }
}

@Composable
private fun FacultyDetailDialog(
    faculty: OfficialFaculty,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier.fillMaxSize().padding(14.dp),
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.background
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Faculty Profile", style = MaterialTheme.typography.titleMedium)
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
                    Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        AsyncImage(
                            model = AssetResolver.resolveImageModel(faculty.photoUrl),
                            contentDescription = faculty.name,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.size(84.dp).clip(CircleShape)
                        )
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(faculty.name, style = MaterialTheme.typography.titleLarge)
                            Text(
                                if (faculty.isHead) "${faculty.designation} & Head" else faculty.designation,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                            if (!faculty.office.isNullOrBlank()) {
                                Text(faculty.office, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (!faculty.email.isNullOrBlank()) {
                            FilledTonalButton(
                                onClick = { AssetResolver.openEmail(context, faculty.email) },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Outlined.Email, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Email")
                            }
                        }
                        if (!faculty.phone.isNullOrBlank()) {
                            OutlinedButton(
                                onClick = { AssetResolver.openDialer(context, faculty.phone) },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Outlined.Call, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Call")
                            }
                        }
                    }

                    if (!faculty.bio.isNullOrBlank()) {
                        Text("Biography", style = MaterialTheme.typography.titleMedium)
                        Text(faculty.bio, style = MaterialTheme.typography.bodySmall)
                    }

                    if (faculty.researchAreas.isNotEmpty()) {
                        Text("Research Interests", style = MaterialTheme.typography.titleMedium)
                        Text(faculty.researchAreas.joinToString(" • "), style = MaterialTheme.typography.bodySmall)
                    }

                    if (faculty.education.isNotEmpty()) {
                        Text("Academic Credentials", style = MaterialTheme.typography.titleMedium)
                        faculty.education.forEach { edu ->
                            Text(
                                "• ${edu.degree} — ${edu.institute}${edu.duration?.let { " ($it)" }.orEmpty()}",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }

                    if (faculty.teaching.isNotEmpty()) {
                        Text("Teaching Portfolio", style = MaterialTheme.typography.titleMedium)
                        Text(faculty.teaching.joinToString(" • "), style = MaterialTheme.typography.bodySmall)
                    }

                    if (faculty.selectedPublications.isNotEmpty()) {
                        Text(
                            "Selected Publications (${faculty.publicationsCount ?: faculty.selectedPublications.size} total)",
                            style = MaterialTheme.typography.titleMedium
                        )
                        faculty.selectedPublications.forEach { pub ->
                            Surface(
                                shape = MaterialTheme.shapes.small,
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable(enabled = !pub.url.isNullOrBlank()) {
                                        pub.url?.let { AssetResolver.openExternalUrl(context, it) }
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = pub.title,
                                        style = MaterialTheme.typography.bodySmall,
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (!pub.url.isNullOrBlank()) {
                                        Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = "Open DOI", modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                    }

                    if (faculty.awards.isNotEmpty()) {
                        Text("Awards & Fellowships", style = MaterialTheme.typography.titleMedium)
                        faculty.awards.forEach { aw ->
                            Text("• ${aw.title}", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }
    }
}
