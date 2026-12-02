package com.aistudio.feslibrary.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DialerSip
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.aistudio.feslibrary.data.model.BatchFundRecord
import com.aistudio.feslibrary.data.model.BatchFundTransaction
import com.aistudio.feslibrary.data.util.AssetResolver
import com.aistudio.feslibrary.ui.components.EditorialBadge
import com.aistudio.feslibrary.ui.components.EmptyStateCard
import com.aistudio.feslibrary.ui.components.SectionHeader
import com.aistudio.feslibrary.ui.theme.LocalFesStrings
import java.text.NumberFormat
import java.util.Locale

private data class LedgerRow(
    val tx: BatchFundTransaction,
    val runningBalance: Double
)

@Composable
fun BatchFundScreen(
    batchFunds: List<BatchFundRecord>,
    modifier: Modifier = Modifier
) {
    val strings = LocalFesStrings.current
    val context = LocalContext.current
    var selectedBatchId by remember(batchFunds) { mutableStateOf(batchFunds.firstOrNull()?.id.orEmpty()) }
    var typeFilter by remember { mutableStateOf("all") }
    var searchQuery by remember { mutableStateOf("") }

    // Estimator state
    var estMembers by remember { mutableStateOf("35") }
    var estPerHead by remember { mutableStateOf("500") }

    val activeBatch = remember(batchFunds, selectedBatchId) {
        batchFunds.find { it.id == selectedBatchId } ?: batchFunds.firstOrNull()
    }

    val totalCollected = remember(activeBatch) {
        activeBatch?.transactions?.filter { it.type == "collection" }?.sumOf { it.amount } ?: 0.0
    }
    val totalSpent = remember(activeBatch) {
        activeBatch?.transactions?.filter { it.type == "expense" }?.sumOf { it.amount } ?: 0.0
    }
    val currentBalance = (activeBatch?.openingBalance ?: 0.0) + totalCollected - totalSpent

    val ledgerRows = remember(activeBatch, typeFilter, searchQuery) {
        if (activeBatch == null) emptyList()
        else {
            val chronological = activeBatch.transactions.sortedBy { it.date }
            var running = activeBatch.openingBalance
            val withBalance = chronological.map { tx ->
                running = if (tx.type == "collection") running + tx.amount else running - tx.amount
                LedgerRow(tx, running)
            }.reversed()
            withBalance.filter { row ->
                val q = searchQuery.trim().lowercase()
                val matchesType = typeFilter == "all" || row.tx.type == typeFilter
                val matchesQuery = q.isBlank() ||
                    row.tx.title.lowercase().contains(q) ||
                    row.tx.category.lowercase().contains(q) ||
                    (row.tx.notes?.lowercase()?.contains(q) == true)
                matchesType && matchesQuery
            }
        }
    }

    val categoryTotals = remember(activeBatch) {
        activeBatch?.transactions
            ?.groupBy { it.category }
            ?.mapValues { (_, list) -> list.sumOf { it.amount } }
            ?.entries
            ?.sortedByDescending { it.value }
            ?: emptyList()
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeader(
                eyebrow = "Transparent Treasury",
                title = strings.batchFund,
                subtitle = "Read-only batch fund balances, expense categories, and collection ledger"
            )
        }

        if (batchFunds.isEmpty()) {
            item {
                EmptyStateCard("No batch fund records", "Add batch treasury records via Portal Management.")
            }
            return@LazyColumn
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(batchFunds, key = { it.id }) { batch ->
                    FilterChip(
                        selected = activeBatch?.id == batch.id,
                        onClick = { selectedBatchId = batch.id },
                        label = { Text(batch.batchName) },
                        modifier = Modifier.testTag("batch_chip_${batch.id}")
                    )
                }
            }
        }

        activeBatch?.let { batch ->
            // KPI Balance Cards
            item {
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("Available Balance", style = MaterialTheme.typography.labelMedium)
                                Text(
                                    text = formatBdt(currentBalance),
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            FilledTonalButton(
                                onClick = {
                                    val summary = buildString {
                                        appendLine("${batch.batchName} Fund Summary")
                                        appendLine("Treasurer: ${batch.treasurerName}")
                                        appendLine("Opening: ${formatBdt(batch.openingBalance)}")
                                        appendLine("Collected: ${formatBdt(totalCollected)}")
                                        appendLine("Spent: ${formatBdt(totalSpent)}")
                                        appendLine("Net Balance: ${formatBdt(currentBalance)}")
                                    }
                                    AssetResolver.copyToClipboard(context, "${batch.batchName} Fund", summary)
                                },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Copy")
                            }
                        }

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            KpiMiniCard("Opening", formatBdt(batch.openingBalance), Modifier.weight(1f))
                            KpiMiniCard("Collected", formatBdt(totalCollected), Modifier.weight(1f))
                            KpiMiniCard("Spent", formatBdt(totalSpent), Modifier.weight(1f))
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Treasurer: ${batch.treasurerName}", style = MaterialTheme.typography.titleSmall)
                                if (!batch.treasurerContact.isNullOrBlank()) {
                                    Text(batch.treasurerContact, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                                }
                                if (!batch.notes.isNullOrBlank()) {
                                    Text(batch.notes, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            val hasPhone = batch.treasurerContact?.count { it.isDigit() }?.let { it >= 8 } == true
                            if (hasPhone) {
                                IconButton(
                                    onClick = { AssetResolver.openDialer(context, batch.treasurerContact!!) },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(Icons.Outlined.DialerSip, contentDescription = "Call treasurer")
                                }
                            }
                        }
                    }
                }
            }

            // Category Breakdown
            if (categoryTotals.isNotEmpty()) {
                val maxCat = categoryTotals.maxOf { it.value }.coerceAtLeast(1.0)
                item {
                    Card(
                        shape = MaterialTheme.shapes.medium,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Category Breakdown", style = MaterialTheme.typography.titleMedium)
                            categoryTotals.forEach { (cat, amt) ->
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(cat, style = MaterialTheme.typography.bodySmall)
                                        Text(formatBdt(amt), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                    }
                                    LinearProgressIndicator(
                                        progress = { (amt / maxCat).toFloat().coerceIn(0f, 1f) },
                                        modifier = Modifier.fillMaxWidth().height(6.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Estimator Card
            item {
                val members = estMembers.toIntOrNull()?.coerceAtLeast(0) ?: 0
                val perHead = estPerHead.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
                val projected = currentBalance + (members * perHead)
                Card(
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Quick Batch Contribution Estimator", style = MaterialTheme.typography.titleMedium)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = estMembers,
                                onValueChange = { estMembers = it.filter(Char::isDigit) },
                                label = { Text("Students") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = estPerHead,
                                onValueChange = { estPerHead = it.filter { ch -> ch.isDigit() || ch == '.' } },
                                label = { Text("BDT / Head") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Text(
                            text = "Additional Pool: ${formatBdt(members * perHead)}  •  Projected Balance: ${formatBdt(projected)}",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            // Ledger Filters
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Transaction Ledger (${ledgerRows.size})", style = MaterialTheme.typography.titleMedium)
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Filter ledger entries...") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("all" to "All", "collection" to "Collections", "expense" to "Expenses").forEach { (k, lbl) ->
                            FilterChip(selected = typeFilter == k, onClick = { typeFilter = k }, label = { Text(lbl) })
                        }
                    }
                }
            }

            items(ledgerRows, key = { it.tx.id }) { row ->
                val isCollection = row.tx.type == "collection"
                Card(
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = if (isCollection) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.errorContainer
                        ) {
                            Icon(
                                imageVector = if (isCollection) Icons.Filled.ArrowDownward else Icons.Filled.ArrowUpward,
                                contentDescription = row.tx.type,
                                tint = if (isCollection) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.padding(8.dp).size(18.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(row.tx.title, style = MaterialTheme.typography.titleSmall)
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(row.tx.date, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                EditorialBadge(row.tx.category)
                            }
                            if (!row.tx.notes.isNullOrBlank()) {
                                Text(row.tx.notes, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = (if (isCollection) "+" else "-") + formatBdt(row.tx.amount),
                                style = MaterialTheme.typography.labelLarge.copy(fontFamily = FontFamily.Monospace),
                                color = if (isCollection) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.error,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Bal: ${formatBdt(row.runningBalance)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun KpiMiniCard(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.surface
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
        }
    }
}

private fun formatBdt(amount: Double): String {
    val nf = NumberFormat.getNumberInstance(Locale.US).apply { maximumFractionDigits = 0 }
    return "৳${nf.format(amount)}"
}
