package com.aistudio.feslibrary.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.aistudio.feslibrary.data.model.ThesisItem
import com.aistudio.feslibrary.ui.components.DocumentViewerDialog
import com.aistudio.feslibrary.ui.components.EditorialBadge
import com.aistudio.feslibrary.ui.components.EmptyStateCard
import com.aistudio.feslibrary.ui.components.SectionHeader
import com.aistudio.feslibrary.ui.theme.LocalFesStrings

@Composable
fun ThesesScreen(
    theses: List<ThesisItem>,
    modifier: Modifier = Modifier
) {
    val strings = LocalFesStrings.current
    var query by remember { mutableStateOf("") }
    var degreeFilter by remember { mutableStateOf("All") }
    var expandedId by remember { mutableStateOf<String?>(null) }
    var viewingThesis by remember { mutableStateOf<ThesisItem?>(null) }

    val filtered = remember(theses, query, degreeFilter) {
        theses.filter { t ->
            val q = query.trim().lowercase()
            val matchesQuery = q.isBlank() ||
                t.title.lowercase().contains(q) ||
                t.author.lowercase().contains(q) ||
                t.supervisor.lowercase().contains(q) ||
                t.researchArea.lowercase().contains(q)
            val matchesDegree = degreeFilter == "All" || t.degree.contains(degreeFilter, ignoreCase = true)
            matchesQuery && matchesDegree
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeader(
                eyebrow = "Research Repository",
                title = strings.theses,
                subtitle = "Undergraduate B.Sc. and graduate M.Sc. research theses supervised at FES, SUST"
            )
        }

        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search title, author, supervisor, or research area...") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                trailingIcon = {
                    if (query.isNotBlank()) {
                        IconButton(onClick = { query = "" }) {
                            Icon(Icons.Filled.Clear, contentDescription = "Clear")
                        }
                    }
                },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("theses_search_input")
            )
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("All", "B.Sc.", "M.Sc.").forEach { deg ->
                    FilterChip(
                        selected = degreeFilter == deg,
                        onClick = { degreeFilter = deg },
                        label = { Text(deg) }
                    )
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                EmptyStateCard("No matching theses", "Try clearing filters or submit a thesis entry via Contribute.")
            }
        } else {
            items(filtered, key = { it.id }) { item ->
                val expanded = expandedId == item.id
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { expandedId = if (expanded) null else item.id },
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                EditorialBadge("${item.degree} • ${item.year}")
                                if (item.researchArea.isNotBlank()) {
                                    EditorialBadge(item.researchArea)
                                }
                            }
                            Icon(
                                if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                                contentDescription = "Toggle abstract"
                            )
                        }
                        Text(item.title, style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "By ${item.author} • Supervisor: ${item.supervisor}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.secondary
                        )
                        AnimatedVisibility(visible = expanded) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                Text(item.abstract, style = MaterialTheme.typography.bodySmall)
                                if (!item.driveUrl.isNullOrBlank()) {
                                    FilledTonalButton(
                                        onClick = { viewingThesis = item },
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) {
                                        Icon(Icons.Outlined.Description, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Open Thesis PDF")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    viewingThesis?.let { t ->
        DocumentViewerDialog(
            title = t.title,
            rawUrl = t.driveUrl.orEmpty(),
            subtitle = "${t.author} (${t.year})",
            onDismiss = { viewingThesis = null }
        )
    }
}
