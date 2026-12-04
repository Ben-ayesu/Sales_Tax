package salestaxcalculator.example.bcsalestax.ui.screens

import PillSegmentedSwitcher
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.UnfoldMore
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import salestaxcalculator.example.bcsalestax.domain.ComparisonRegion
import salestaxcalculator.example.bcsalestax.domain.RegionComparisonRow
import salestaxcalculator.example.bcsalestax.ui.components.QuickAmountRow
import salestaxcalculator.example.bcsalestax.ui.components.RegionPickerOption
import salestaxcalculator.example.bcsalestax.ui.components.RegionPickerSheet
import salestaxcalculator.example.bcsalestax.ui.components.TextField
import java.text.NumberFormat

@Composable
fun CompareScreen(viewModel: CompareViewModel) {
    val uiState by viewModel.uiState.collectAsState()
    var showCustomizeSheet by rememberSaveable { mutableStateOf(false) }
    var pickingMatchupSlot by rememberSaveable { mutableStateOf<String?>(null) } // "A" or "B"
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

    if (pickingMatchupSlot != null) {
        val options = remember(viewModel.allAvailableRegions) {
            viewModel.allAvailableRegions.map { r ->
                RegionPickerOption(
                    key = r.id,
                    code = r.code,
                    title = r.name,
                    subtitle = r.subtitle,
                    rateBadge = "${formatCleanPct(r.taxRate)}%",
                    value = r.id
                )
            }
        }
        val slot = pickingMatchupSlot
        RegionPickerSheet(
            sheetTitle = if (slot == "A") "Select Region A" else "Select Region B",
            options = options,
            selectedKey = if (slot == "A") uiState.regionAId else uiState.regionBId,
            favoriteKeys = emptySet(),
            onSelect = { id ->
                if (slot == "A") viewModel.onRegionASelected(id) else viewModel.onRegionBSelected(id)
            },
            onToggleFavorite = {},
            onDismiss = { pickingMatchupSlot = null }
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Zone 1: Cool Slate Compare Shelf Price Well
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "COMPARE SHELF PRICE",
                        style = MaterialTheme.typography.labelSmall,
                        letterSpacing = 0.8.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    TextField(
                        value = uiState.amountInput,
                        label = "100.00",
                        leadingIcon = "$",
                        onValueChange = viewModel::onAmountChanged
                    )
                    QuickAmountRow(
                        presets = listOf("$100" to "100", "$500" to "500", "$1,000" to "1000", "$2,500" to "2500"),
                        onSelectValue = viewModel::onAmountChanged
                    )
                }
            }
        }

        // Zone 2: Stitch Side-by-Side Region Matchup Card
        val matchup = uiState.matchup
        if (matchup != null) {
            item {
                SideBySideMatchupCard(
                    matchup = matchup,
                    baseAmount = uiState.amountInput.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0,
                    currency = currency,
                    onPickRegionA = { pickingMatchupSlot = "A" },
                    onPickRegionB = { pickingMatchupSlot = "B" }
                )
            }
        }

        // Zone 3: Stitch Pill Filter Bar (All | Canada | US States) + Optional Customize Button
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                PillSegmentedSwitcher(
                    options = viewModel.filterTabs,
                    selectedOption = uiState.selectedFilter,
                    onSelect = viewModel::onFilterSelected
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "RANKED LOWEST TO HIGHEST (${uiState.rows.size})",
                        style = MaterialTheme.typography.labelSmall,
                        letterSpacing = 0.8.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (uiState.selectedFilter == "All") {
                        AssistChip(
                            onClick = { showCustomizeSheet = true },
                            leadingIcon = {
                                Icon(
                                    Icons.Filled.Tune,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            label = { Text("Edit Regions") },
                            shape = CircleShape
                        )
                    }
                }
            }
        }

        // Zone 4: Numbered Ranked Cards
        itemsIndexed(uiState.rows, key = { _, row -> row.region.id }) { idx, row ->
            ComparisonRowCard(
                rank = idx + 1,
                row = row,
                maxTaxRate = maxTaxRate,
                currency = currency
            )
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}

@Composable
private fun SideBySideMatchupCard(
    matchup: MatchupSummary,
    baseAmount: Double,
    currency: NumberFormat,
    onPickRegionA: () -> Unit,
    onPickRegionB: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Side-by-Side Matchup",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                if (matchup.savingsAmount >= 0.01) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.secondaryContainer
                    ) {
                        Text(
                            text = "Save ${currency.format(matchup.savingsAmount)}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MatchupSlotCard(
                    slotLabel = "REGION A",
                    region = matchup.regionA,
                    total = matchup.totalA,
                    isCheaper = matchup.cheaperRegionName == matchup.regionA.name,
                    currency = currency,
                    onClick = onPickRegionA,
                    modifier = Modifier.weight(1f)
                )
                MatchupSlotCard(
                    slotLabel = "REGION B",
                    region = matchup.regionB,
                    total = matchup.totalB,
                    isCheaper = matchup.cheaperRegionName == matchup.regionB.name,
                    currency = currency,
                    onClick = onPickRegionB,
                    modifier = Modifier.weight(1f)
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            val summaryText = if (matchup.cheaperRegionName != null && matchup.pricierRegionName != null) {
                "${matchup.cheaperRegionName} is ${currency.format(matchup.savingsAmount)} cheaper than ${matchup.pricierRegionName} on a ${currency.format(baseAmount)} purchase."
            } else {
                "${matchup.regionA.name} and ${matchup.regionB.name} have the exact same total (${currency.format(matchup.totalA)})."
            }
            Text(
                text = summaryText,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun MatchupSlotCard(
    slotLabel: String,
    region: ComparisonRegion,
    total: Double,
    isCheaper: Boolean,
    currency: NumberFormat,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
        border = BorderStroke(
            width = if (isCheaper) 1.5.dp else 1.dp,
            color = if (isCheaper) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = slotLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Icon(
                    imageVector = Icons.Filled.UnfoldMore,
                    contentDescription = "Change $slotLabel",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp)
                )
            }
            Text(
                text = region.name,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${formatCleanPct(region.taxRate)}% tax",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = currency.format(total),
                style = MaterialTheme.typography.titleLarge.copy(fontFamily = FontFamily.Monospace),
                fontWeight = FontWeight.ExtraBold,
                color = if (isCheaper) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun ComparisonRowCard(
    rank: Int,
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
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = if (row.isLowest) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier.size(28.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = "$rank",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (row.isLowest) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }

                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = row.region.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${formatCleanPct(row.region.taxRate)}%",
                            style = MaterialTheme.typography.labelMedium.copy(fontFamily = FontFamily.Monospace),
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Text(
                        text = row.region.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = currency.format(row.totalAmount),
                        style = MaterialTheme.typography.titleLarge.copy(fontFamily = FontFamily.Monospace),
                        fontWeight = FontWeight.Bold,
                        color = if (row.isLowest) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "+${currency.format(row.taxAmount)} tax",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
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
                            .clip(RoundedCornerShape(3.dp))
                            .background(MaterialTheme.colorScheme.primary)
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
                        Spacer(modifier = Modifier.width(4.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = region.name,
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
