package com.aistudio.feslibrary.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddAPhoto
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.aistudio.feslibrary.data.model.GalleryItem
import com.aistudio.feslibrary.data.model.StudentPhotoItem
import com.aistudio.feslibrary.data.model.TreeSpecies
import com.aistudio.feslibrary.data.util.AssetResolver
import com.aistudio.feslibrary.ui.components.EditorialBadge
import com.aistudio.feslibrary.ui.components.EmptyStateCard
import com.aistudio.feslibrary.ui.components.ImageLightboxDialog
import com.aistudio.feslibrary.ui.components.SectionHeader
import com.aistudio.feslibrary.ui.theme.LocalFesStrings

private data class GalleryCardModel(
    val id: String,
    val title: String,
    val caption: String,
    val location: String,
    val tag: String,
    val credit: String,
    val imageUrl: String
)

@Composable
fun GalleryScreen(
    galleryItems: List<GalleryItem>,
    studentPhotos: List<StudentPhotoItem>,
    speciesList: List<TreeSpecies>,
    onSubmitStudentPhoto: (StudentPhotoItem) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalFesStrings.current
    var selectedCategory by remember { mutableStateOf("all") }
    var lightboxCard by remember { mutableStateOf<GalleryCardModel?>(null) }
    var showSubmitDialog by remember { mutableStateOf(false) }

    val combined = remember(galleryItems, studentPhotos) {
        val official = galleryItems.map { g ->
            GalleryCardModel(
                id = g.id,
                title = g.title,
                caption = g.caption,
                location = "${g.location} (${g.year})",
                tag = g.category,
                credit = g.photographer ?: "SUST FES Archive",
                imageUrl = g.imageUrl
            )
        }
        val student = studentPhotos.filter { it.status == "approved" || it.status == "featured" }.map { sp ->
            GalleryCardModel(
                id = sp.id,
                title = sp.title,
                caption = sp.caption,
                location = "${sp.location} (${sp.date})",
                tag = "student",
                credit = "${sp.studentName}${sp.studentBatch?.let { " • $it" }.orEmpty()}",
                imageUrl = sp.imageUrl
            )
        }
        official + student
    }

    val categories = listOf("all", "field-tour", "research", "student", "lab", "flora")
    val filtered = remember(combined, selectedCategory) {
        combined.filter { selectedCategory == "all" || it.tag.equals(selectedCategory, ignoreCase = true) }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeader(
                eyebrow = "Visual Expeditions",
                title = strings.gallery,
                subtitle = "Forest excursions, ecosystem field stations, and student herbarium observations"
            )
        }

        item {
            FilledTonalButton(
                onClick = { showSubmitDialog = true },
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("gallery_submit_photo_btn")
            ) {
                Icon(Icons.Outlined.AddAPhoto, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Submit Student Field Photo")
            }
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(categories) { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = cat },
                        label = { Text(cat.replace('-', ' ').replaceFirstChar { it.uppercase() }) }
                    )
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                EmptyStateCard("No gallery photos", "Try selecting All categories.")
            }
        } else {
            items(filtered, key = { it.id }) { card ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { lightboxCard = card },
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column {
                        AsyncImage(
                            model = AssetResolver.resolveImageModel(card.imageUrl),
                            contentDescription = card.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(200.dp)
                                .clip(MaterialTheme.shapes.large)
                        )
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            EditorialBadge(card.tag.uppercase())
                            Text(card.title, style = MaterialTheme.typography.titleMedium)
                            Text(card.caption, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                "${card.location} • ${card.credit}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }
                }
            }
        }
    }

    lightboxCard?.let { card ->
        ImageLightboxDialog(
            imageUrl = card.imageUrl,
            title = card.title,
            subtitle = "${card.location} • ${card.credit}",
            onDismiss = { lightboxCard = null }
        )
    }

    if (showSubmitDialog) {
        SubmitStudentPhotoDialog(
            defaultSpecies = null,
            speciesList = speciesList,
            onSubmit = { photo ->
                onSubmitStudentPhoto(photo)
                showSubmitDialog = false
            },
            onDismiss = { showSubmitDialog = false }
        )
    }
}
