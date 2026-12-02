package com.aistudio.feslibrary.ui.screens

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.aistudio.feslibrary.data.model.*
import com.aistudio.feslibrary.data.util.AssetResolver
import com.aistudio.feslibrary.data.util.CoverPdfRenderer
import com.aistudio.feslibrary.data.util.ScheduleParser
import com.aistudio.feslibrary.ui.components.EditorialBadge
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate

@Composable
fun AdminRoutinePanel(
    routines: List<YearRoutine>,
    courses: List<Course>,
    onUpsertRoutine: (YearRoutine) -> Unit
) {
    val context = LocalContext.current
    var targetYear by remember { mutableIntStateOf(1) }
    var targetSem by remember { mutableIntStateOf(1) }
    var rawText by remember { mutableStateOf("") }

    val activeRoutine = routines.find { it.year == targetYear && it.semester == targetSem }
        ?: YearRoutine(targetYear, targetSem, emptyList())

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Smart Routine Schedule Parser", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Paste English or Bangla routine lines (e.g., Sunday 09:00-10:30 FES 08211121 Room 301) to extract slots automatically.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(1, 2, 3, 4).forEach { y ->
                            FilterChip(selected = targetYear == y, onClick = { targetYear = y }, label = { Text("Y$y") })
                        }
                        listOf(1, 2).forEach { s ->
                            FilterChip(selected = targetSem == s, onClick = { targetSem = s }, label = { Text("S$s") })
                        }
                    }
                    OutlinedTextField(
                        value = rawText,
                        onValueChange = { rawText = it },
                        label = { Text("Paste schedule lines...") },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        enabled = rawText.isNotBlank(),
                        onClick = {
                            val parsed = ScheduleParser.parseRoutineText(rawText, courses)
                            if (parsed.isEmpty()) {
                                Toast.makeText(context, "No valid time/course slots detected", Toast.LENGTH_SHORT).show()
                            } else {
                                onUpsertRoutine(activeRoutine.copy(schedule = activeRoutine.schedule + parsed))
                                rawText = ""
                                Toast.makeText(context, "Added ${parsed.size} routine slot(s)", Toast.LENGTH_SHORT).show()
                            }
                        },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) {
                        Text("Parse & Append Slots")
                    }
                }
            }
        }

        items(activeRoutine.schedule.indices.toList()) { idx ->
            val slot = activeRoutine.schedule[idx]
            Card(
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${slot.day} • ${slot.time}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                        Text("${slot.courseCode} — ${slot.courseTitle}", style = MaterialTheme.typography.titleSmall)
                        Text("${slot.room} • ${slot.teacher}", style = MaterialTheme.typography.bodySmall)
                    }
                    IconButton(
                        onClick = {
                            val updated = activeRoutine.schedule.filterIndexed { i, _ -> i != idx }
                            onUpsertRoutine(activeRoutine.copy(schedule = updated))
                        },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(Icons.Outlined.Delete, contentDescription = "Delete slot")
                    }
                }
            }
        }
    }
}

@Composable
fun AdminBatchFundPanel(
    batchFunds: List<BatchFundRecord>,
    onUpsertBatchFund: (BatchFundRecord) -> Unit,
    onDeleteBatchFund: (String) -> Unit
) {
    val context = LocalContext.current
    var selectedBatchId by remember(batchFunds) { mutableStateOf(batchFunds.firstOrNull()?.id.orEmpty()) }
    var txTitle by remember { mutableStateOf("") }
    var txAmount by remember { mutableStateOf("") }
    var txCategory by remember { mutableStateOf("Contribution") }
    var txType by remember { mutableStateOf("collection") }

    val activeBatch = batchFunds.find { it.id == selectedBatchId } ?: batchFunds.firstOrNull()

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                batchFunds.forEach { b ->
                    FilterChip(
                        selected = activeBatch?.id == b.id,
                        onClick = { selectedBatchId = b.id },
                        label = { Text(b.batchName) }
                    )
                }
            }
        }

        activeBatch?.let { batch ->
            item {
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Add Transaction to ${batch.batchName}", style = MaterialTheme.typography.titleMedium)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(selected = txType == "collection", onClick = { txType = "collection" }, label = { Text("Collection (+)") })
                            FilterChip(selected = txType == "expense", onClick = { txType = "expense" }, label = { Text("Expense (-)") })
                        }
                        OutlinedTextField(value = txTitle, onValueChange = { txTitle = it }, label = { Text("Description*") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = txAmount,
                                onValueChange = { txAmount = it.filter { c -> c.isDigit() || c == '.' } },
                                label = { Text("Amount (BDT)*") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = txCategory,
                                onValueChange = { txCategory = it },
                                label = { Text("Category") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Button(
                            enabled = txTitle.isNotBlank() && (txAmount.toDoubleOrNull() ?: 0.0) > 0.0,
                            onClick = {
                                val amt = txAmount.toDoubleOrNull() ?: 0.0
                                val newTx = BatchFundTransaction(
                                    id = "tx-${System.currentTimeMillis()}",
                                    type = txType,
                                    title = txTitle.trim(),
                                    category = txCategory.trim().ifBlank { "General" },
                                    amount = amt,
                                    date = LocalDate.now().toString(),
                                    recordedBy = "Admin"
                                )
                                onUpsertBatchFund(
                                    batch.copy(
                                        transactions = batch.transactions + newTx,
                                        updatedAt = Instant.now().toString()
                                    )
                                )
                                txTitle = ""
                                txAmount = ""
                                Toast.makeText(context, "Transaction recorded", Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                        ) {
                            Text("Record Entry")
                        }
                    }
                }
            }

            items(batch.transactions.reversed(), key = { it.id }) { tx ->
                Card(
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(tx.title, style = MaterialTheme.typography.titleSmall)
                            Text("${tx.date} • ${tx.category} • ${tx.type.uppercase()} • ৳${tx.amount.toInt()}", style = MaterialTheme.typography.bodySmall)
                        }
                        IconButton(
                            onClick = {
                                onUpsertBatchFund(batch.copy(transactions = batch.transactions.filterNot { it.id == tx.id }))
                            },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(Icons.Outlined.Delete, contentDescription = "Delete transaction")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AdminMediaAndThesesPanel(
    gallery: List<GalleryItem>,
    studentPhotos: List<StudentPhotoItem>,
    theses: List<ThesisItem>,
    quickLinks: List<QuickLinkItem>,
    onUpsertStudentPhoto: (StudentPhotoItem) -> Unit,
    onDeleteGalleryItem: (String) -> Unit,
    onDeleteStudentPhoto: (String) -> Unit,
    onDeleteThesis: (String) -> Unit,
    onDeleteQuickLink: (String) -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { Text("Student Photos (${studentPhotos.size})", style = MaterialTheme.typography.titleMedium) }
        items(studentPhotos, key = { it.id }) { sp ->
            Card(
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(sp.title, style = MaterialTheme.typography.titleSmall)
                        Text("${sp.studentName} • ${sp.status.uppercase()}", style = MaterialTheme.typography.bodySmall)
                    }
                    TextButton(onClick = {
                        val nextStatus = when (sp.status) {
                            "pending" -> "approved"
                            "approved" -> "featured"
                            else -> "approved"
                        }
                        onUpsertStudentPhoto(sp.copy(status = nextStatus))
                    }) {
                        Text(if (sp.status == "featured") "Featured" else "Promote")
                    }
                    IconButton(onClick = { onDeleteStudentPhoto(sp.id) }, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Outlined.Delete, contentDescription = "Delete photo")
                    }
                }
            }
        }

        item { Text("Field Gallery (${gallery.size})", style = MaterialTheme.typography.titleMedium) }
        items(gallery, key = { it.id }) { g ->
            Card(
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(g.title, style = MaterialTheme.typography.titleSmall)
                        Text("${g.location} (${g.year})", style = MaterialTheme.typography.bodySmall)
                    }
                    IconButton(onClick = { onDeleteGalleryItem(g.id) }, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Outlined.Delete, contentDescription = "Delete gallery item")
                    }
                }
            }
        }

        item { Text("Theses (${theses.size})", style = MaterialTheme.typography.titleMedium) }
        items(theses, key = { it.id }) { t ->
            Card(
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(t.title, style = MaterialTheme.typography.titleSmall)
                        Text("${t.author} • ${t.year}", style = MaterialTheme.typography.bodySmall)
                    }
                    IconButton(onClick = { onDeleteThesis(t.id) }, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Outlined.Delete, contentDescription = "Delete thesis")
                    }
                }
            }
        }

        item { Text("Quick Links (${quickLinks.size})", style = MaterialTheme.typography.titleMedium) }
        items(quickLinks, key = { it.id }) { l ->
            Card(
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(l.title, style = MaterialTheme.typography.titleSmall)
                        EditorialBadge(l.category)
                    }
                    IconButton(onClick = { onDeleteQuickLink(l.id) }, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Outlined.Delete, contentDescription = "Delete quick link")
                    }
                }
            }
        }
    }
}

@Composable
fun AdminBackupAndSettingsPanel(
    onExportBackup: suspend () -> String,
    onImportBackup: suspend (String) -> Result<Unit>,
    onChangePin: (String) -> Unit,
    onResetDefaults: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var newPin by remember { mutableStateOf("") }
    var pasteJson by remember { mutableStateOf("") }
    var showResetConfirm by remember { mutableStateOf(false) }

    val jsonFilePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val raw = runCatching {
                    context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                }.getOrNull()
                if (!raw.isNullOrBlank()) {
                    onImportBackup(raw)
                        .onSuccess { Toast.makeText(context, "Master backup restored!", Toast.LENGTH_SHORT).show() }
                        .onFailure { Toast.makeText(context, "Invalid backup file", Toast.LENGTH_SHORT).show() }
                }
            }
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Master JSON Backup", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Export the entire academic library (resources, species, gallery, theses, notices, routines, batch funds) as JSON or restore from a saved backup.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                scope.launch {
                                    val json = onExportBackup()
                                    CoverPdfRenderer.shareTextFile(
                                        context,
                                        "SUST_FES_Library_Backup.json",
                                        json,
                                        "application/json"
                                    )
                                }
                            },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("export_backup_btn")
                        ) {
                            Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Share JSON")
                        }
                        FilledTonalButton(
                            onClick = {
                                scope.launch {
                                    val json = onExportBackup()
                                    AssetResolver.copyToClipboard(context, "Master Backup JSON", json)
                                }
                            },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Copy JSON")
                        }
                    }
                    OutlinedButton(
                        onClick = { jsonFilePicker.launch(arrayOf("application/json", "text/*")) },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Outlined.FileOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Import Backup JSON File")
                    }
                    OutlinedTextField(
                        value = pasteJson,
                        onValueChange = { pasteJson = it },
                        label = { Text("Or Paste Backup JSON") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        enabled = pasteJson.isNotBlank(),
                        onClick = {
                            scope.launch {
                                onImportBackup(pasteJson)
                                    .onSuccess {
                                        pasteJson = ""
                                        Toast.makeText(context, "Backup imported!", Toast.LENGTH_SHORT).show()
                                    }
                                    .onFailure {
                                        Toast.makeText(context, "Import failed: ${it.message}", Toast.LENGTH_SHORT).show()
                                    }
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Restore From Pasted JSON") }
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
                    Text("Curator PIN & Reset", style = MaterialTheme.typography.titleMedium)
                    OutlinedTextField(
                        value = newPin,
                        onValueChange = { newPin = it },
                        label = { Text("New Admin PIN") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        enabled = newPin.trim().length >= 4,
                        onClick = {
                            onChangePin(newPin)
                            newPin = ""
                            Toast.makeText(context, "Admin PIN updated", Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) { Text("Update PIN") }

                    OutlinedButton(
                        onClick = { showResetConfirm = true },
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("reset_defaults_btn")
                    ) {
                        Icon(Icons.Outlined.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Reset Library to Bundled Defaults")
                    }
                }
            }
        }
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            title = { Text("Restore Bundled Defaults?") },
            text = { Text("This replaces local edits with the default bundled FES academic datasets.") },
            confirmButton = {
                Button(onClick = {
                    onResetDefaults()
                    showResetConfirm = false
                    Toast.makeText(context, "Restored default datasets", Toast.LENGTH_SHORT).show()
                }) { Text("Restore") }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) { Text("Cancel") }
            }
        )
    }
}
