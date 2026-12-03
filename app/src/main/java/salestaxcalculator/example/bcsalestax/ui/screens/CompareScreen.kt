package salestaxcalculator.example.bcsalestax.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import salestaxcalculator.example.bcsalestax.domain.ComparisonRegion
import salestaxcalculator.example.bcsalestax.domain.RegionComparisonRow
import salestaxcalculator.example.bcsalestax.ui.components.QuickAmountRow
import salestaxcalculator.example.bcsalestax.ui.components.TextField
import java.text.NumberFormat

@Composable
fun CompareScreen(viewModel: CompareViewModel) {
    val uiState by viewModel.uiState.collectAsState()
    var showCustomizeSheet by rememberSaveable { mutableStateOf(false) }
    val currency = NumberFormat.getCurrencyInstance()
    val maxTaxRate = (uiState.rows.maxOfOrNull { it.region.taxRate } ?: 15.0).coerceAtLeast(1.0)
    val selectedSet = uiState.selectedRegionIds.toSet()

    if (showCustomizeSheet) {
        CustomizeCompareRegionsSheet(
            allRegions = viewModel.allAvailableRegions,
            selectedIds = selectedSet,
            onToggle = viewModel::toggleRegionInComparison,
            onDismiss = { showCustomizeSheet = false }
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                TextField(
                    value = uiState.amountInput,
                    label = "Price to Compare",
                    leadingIcon = "$",
                    onValueChange = viewModel::onAmountChanged
                )
                QuickAmountRow(
                    presets = listOf(
                        "$100" to "100",
                        "$500" to "500",
                        "$1,000" to "1000",
                        "$2,500" to "2500"
                    ),
                    onSelectValue = viewModel::onAmountChanged
                )
            }
        }

        // 1-Tap Preset Switcher + Edit Regions
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                viewModel.presets.forEach { preset ->
                    val isSelected = selectedSet == preset.regionIds.toSet()
                    FilterChip(
                        selected = isSelected,
                        onClick = { viewModel.applyPreset(preset) },
                        label = { Text(preset.label) },
                        shape = RoundedCornerShape(50)
                    )
                }
                AssistChip(
                    onClick = { showCustomizeSheet = true },
                    leadingIcon = {
                        Icon(
                            Icons.Filled.Tune,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    label = { Text("Edit (${uiState.rows.size})") },
                    shape = RoundedCornerShape(50)
                )
            }
        }

        // Crisp Best-Deal Summary Banner
        val lowest = uiState.lowestRow
        if (lowest != null && uiState.maxSavings > 0.0) {
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Lowest: ${lowest.region.countryFlag} ${lowest.region.name}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = "Save up to ${currency.format(uiState.maxSavings)} compared to highest",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                            )
                        }
                        Text(
                            text = currency.format(lowest.totalAmount),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }

        items(uiState.rows, key = { it.region.id }) { row ->
            ComparisonRowCard(
                row = row,
                maxTaxRate = maxTaxRate,
                currency = currency
            )
        }
    }
}

@Composable
private fun ComparisonRowCard(
    row: RegionComparisonRow,
    maxTaxRate: Double,
    currency: NumberFormat
) {
    val barFraction = (row.region.taxRate / maxTaxRate).toFloat().coerceIn(0.02f, 1f)

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (row.isLowest) 1.5.dp else 1.dp,
            color = if (row.isLowest) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "${row.region.countryFlag} ${row.region.name}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "${formatCleanPct(row.region.taxRate)}%",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = if (row.isLowest) {
                            "Lowest total · Tax ${currency.format(row.taxAmount)}"
                        } else {
                            "+${currency.format(row.extraOverLowest)} more · Tax ${currency.format(row.taxAmount)}"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (row.isLowest) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Text(
                    text = currency.format(row.totalAmount),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = if (row.isLowest) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
            ) {
                if (row.region.taxRate > 0.0) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(barFraction)
                            .height(5.dp)
                            .background(
                                if (row.isLowest) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.tertiary
                            )
                    )
                }
            }
        }
    }
}

private fun formatCleanPct(rate: Double): String {
    return if (rate % 1.0 == 0.0) rate.toInt().toString() else "%.3f".format(rate).trimEnd('0').trimEnd('.')
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CustomizeCompareRegionsSheet(
    allRegions: List<ComparisonRegion>,
    selectedIds: Set<String>,
    onToggle: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var query by remember { mutableStateOf("") }
    val filtered = remember(query, allRegions, selectedIds) {
        val base = if (query.isBlank()) allRegions
        else allRegions.filter {
            it.name.contains(query, ignoreCase = true) || it.code.contains(query, ignoreCase = true)
        }
        base.sortedWith(
            compareByDescending<ComparisonRegion> { it.id in selectedIds }.thenBy { it.name }
        )
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 560.dp)
                .padding(horizontal = 16.dp)
        ) {
            Text(
                text = "Choose Regions to Compare",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search province or state...") },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) {
                            Icon(Icons.Filled.Close, contentDescription = "Clear")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(10.dp))

            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.padding(bottom = 24.dp)
            ) {
                items(filtered, key = { it.id }) { region ->
                    val checked = region.id in selectedIds
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onToggle(region.id) }
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = checked,
                            onCheckedChange = { onToggle(region.id) }
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${region.countryFlag} ${region.name} (${region.code})",
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = region.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = "${formatCleanPct(region.taxRate)}%",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    }
}
