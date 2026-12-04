package salestaxcalculator.example.bcsalestax.ui.screens

import ChipsRow
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.bcsalestax.R
import salestaxcalculator.example.bcsalestax.data.provinces
import salestaxcalculator.example.bcsalestax.data.usStates
import salestaxcalculator.example.bcsalestax.ui.components.BudgetHeroCard
import salestaxcalculator.example.bcsalestax.ui.components.QuickAmountRow
import salestaxcalculator.example.bcsalestax.ui.components.RegionPickerOption
import salestaxcalculator.example.bcsalestax.ui.components.RegionPickerSheet
import salestaxcalculator.example.bcsalestax.ui.components.RegionSelectorField
import salestaxcalculator.example.bcsalestax.ui.components.TextField
import java.text.NumberFormat

@Composable
fun BudgetScreen(viewModel: BudgetViewModel) {
    val uiState by viewModel.uiState.collectAsState()
    var showProvinceSheet by rememberSaveable { mutableStateOf(false) }
    var showStateSheet by rememberSaveable { mutableStateOf(false) }

    if (showProvinceSheet) {
        val options = remember {
            provinces.map { p ->
                RegionPickerOption(
                    key = "CA:${p.name}",
                    code = p.code,
                    title = p.name,
                    subtitle = p.breakdownLabel,
                    rateBadge = "${formatRateShort(p.totalTaxRate)}%",
                    value = p
                )
            }
        }
        RegionPickerSheet(
            sheetTitle = "Select Province or Territory",
            options = options,
            selectedKey = uiState.selectedProvince?.let { "CA:${it.name}" },
            favoriteKeys = uiState.favoriteRegionIds,
            onSelect = viewModel::onProvinceSelected,
            onToggleFavorite = viewModel::toggleFavoriteRegion,
            onDismiss = { showProvinceSheet = false }
        )
    }

    if (showStateSheet) {
        val options = remember {
            usStates.map { s ->
                RegionPickerOption(
                    key = "US:${s.name}",
                    code = s.code,
                    title = s.name,
                    subtitle = "${s.taxRate}% state tax",
                    rateBadge = "${formatRateShort(s.taxRate)}%",
                    value = s
                )
            }
        }
        RegionPickerSheet(
            sheetTitle = "Select US State",
            options = options,
            selectedKey = uiState.selectedState?.let { "US:${it.name}" },
            favoriteKeys = uiState.favoriteRegionIds,
            onSelect = viewModel::onStateSelected,
            onToggleFavorite = viewModel::toggleFavoriteRegion,
            onDismiss = { showStateSheet = false }
        )
    }

    val canadaLabel = stringResource(R.string.canada)
    val usaLabel = stringResource(R.string.usa)
    val regionSubtitle = when (uiState.selectedOption) {
        canadaLabel -> {
            val p = uiState.selectedProvince ?: provinces[1]
            "${p.name} · ${p.breakdownLabel}"
        }
        usaLabel -> {
            val s = uiState.selectedState ?: usStates[4]
            "${s.name} · ${formatRateShort(s.taxRate)}% state tax"
        }
        else -> "Custom Rate · ${formatRateShort(uiState.activeTaxRate)}%"
    }
    val rawBudget = uiState.budgetInput.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .padding(bottom = 24.dp)
    ) {
        // Zone 1: Stitch Max Shelf Sticker Price & Cashflow Card
        BudgetHeroCard(
            regionSubtitle = regionSubtitle,
            rawBudget = rawBudget,
            cartTotalWithTax = uiState.cartTotalWithTax,
            deductCartEnabled = uiState.deductCartFromBudget,
            effectiveBudget = uiState.effectiveBudget,
            maxStickerPrice = uiState.activeMaxStickerPrice,
            taxReserved = uiState.activeTaxReserved,
            effectiveTaxRate = uiState.activeTaxRate
        )

        // Zone 2: Cool Slate Budget Input Well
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
                    text = "TOTAL OUT-OF-POCKET BUDGET",
                    style = MaterialTheme.typography.labelSmall,
                    letterSpacing = 0.8.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                TextField(
                    value = uiState.budgetInput,
                    label = "0.00",
                    leadingIcon = "$",
                    onValueChange = viewModel::onBudgetChanged
                )
                QuickAmountRow(
                    presets = listOf("$100" to "100", "$250" to "250", "$500" to "500", "$1,000" to "1000"),
                    onSelectValue = viewModel::onBudgetChanged
                )
            }
        }

        // Zone 3: Sleek Deduct Current Cart Card
        if (uiState.cartTotalWithTax > 0.0) {
            val currency = NumberFormat.getCurrencyInstance()
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "Deduct Current Cart (${currency.format(uiState.cartTotalWithTax)})",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Subtract active cart items from your limit",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = uiState.deductCartFromBudget,
                        onCheckedChange = viewModel::onToggleDeductCart
                    )
                }
            }
        }

        // Zone 4: Stitch Pill Region Switcher + Selector
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "TAX REGION",
                    style = MaterialTheme.typography.labelSmall,
                    letterSpacing = 0.8.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                ChipsRow(
                    chips = viewModel.radioOptions,
                    selectedChip = uiState.selectedOption,
                    onChipSelected = viewModel::onOptionSelected
                )

                when (uiState.selectedOption) {
                    stringResource(R.string.custom_tax) -> {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            TextField(
                                value = uiState.taxInput,
                                label = "Tax percentage",
                                leadingIcon = "%",
                                onValueChange = viewModel::onTaxInputChanged
                            )
                            QuickAmountRow(
                                presets = listOf("5%" to "5", "7%" to "7", "12%" to "12", "13%" to "13"),
                                onSelectValue = viewModel::onTaxInputChanged
                            )
                        }
                    }

                    canadaLabel -> {
                        val selected = uiState.selectedProvince ?: provinces[1]
                        RegionSelectorField(
                            fieldLabel = "Province / Territory",
                            selectedName = selected.name,
                            breakdownSubtitle = selected.breakdownLabel,
                            rateBadge = "${formatRateShort(selected.totalTaxRate)}%",
                            onClick = { showProvinceSheet = true }
                        )
                    }

                    usaLabel -> {
                        val selected = uiState.selectedState ?: usStates[4]
                        RegionSelectorField(
                            fieldLabel = "State",
                            selectedName = selected.name,
                            breakdownSubtitle = "${selected.taxRate}% state tax",
                            rateBadge = "${formatRateShort(selected.taxRate)}%",
                            onClick = { showStateSheet = true }
                        )
                    }
                }
            }
        }
    }
}

private fun formatRateShort(rate: Double): String {
    return if (rate % 1.0 == 0.0) rate.toInt().toString() else "%.3f".format(rate).trimEnd('0').trimEnd('.')
}

@Preview
@Composable
fun BudgetScreenPreview() {
    val viewModel = BudgetViewModel()
    BudgetScreen(viewModel = viewModel)
}