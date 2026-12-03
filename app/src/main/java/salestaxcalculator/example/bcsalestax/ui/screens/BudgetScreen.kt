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
import com.example.bcsalestax.R
import salestaxcalculator.example.bcsalestax.data.provinces
import salestaxcalculator.example.bcsalestax.data.usStates
import salestaxcalculator.example.bcsalestax.ui.components.BudgetHeroCard
import salestaxcalculator.example.bcsalestax.ui.components.QuickAmountRow
import salestaxcalculator.example.bcsalestax.ui.components.RegionPickerOption
import salestaxcalculator.example.bcsalestax.ui.components.RegionPickerSheet
import salestaxcalculator.example.bcsalestax.ui.components.RegionSelectorCard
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

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .verticalScroll(rememberScrollState())
            .padding(bottom = 24.dp)
    ) {
        BudgetHeroCard(
            effectiveBudget = uiState.effectiveBudget,
            maxStickerPrice = uiState.activeMaxStickerPrice,
            taxReserved = uiState.activeTaxReserved,
            effectiveTaxRate = uiState.activeTaxRate,
            gstAmount = uiState.gstAmount,
            pstAmount = uiState.pstAmount,
            hstAmount = uiState.hstAmount,
            isCanadianMode = uiState.selectedOption == stringResource(R.string.canada),
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
        )

        Column(
            modifier = Modifier.padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            TextField(
                value = uiState.budgetInput,
                label = stringResource(R.string.enter_your_budget),
                leadingIcon = "$",
                onValueChange = viewModel::onBudgetChanged
            )
            QuickAmountRow(
                presets = listOf(
                    "$25" to "25",
                    "$50" to "50",
                    "$100" to "100",
                    "$250" to "250"
                ),
                onSelectValue = viewModel::onBudgetChanged
            )
        }

        if (uiState.cartTotalWithTax > 0.0) {
            val currency = NumberFormat.getCurrencyInstance()
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Deduct Cart (${currency.format(uiState.cartTotalWithTax)})",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Plan with your remaining budget",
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

        ChipsRow(
            chips = viewModel.radioOptions,
            selectedChip = uiState.selectedOption,
            onChipSelected = viewModel::onOptionSelected
        )

        when (uiState.selectedOption) {
            stringResource(R.string.custom_tax) -> {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    TextField(
                        value = uiState.taxInput,
                        label = stringResource(R.string.enter_tax_rate),
                        leadingIcon = "%",
                        onValueChange = viewModel::onTaxInputChanged
                    )
                    QuickAmountRow(
                        presets = listOf("5%" to "5", "7%" to "7", "12%" to "12", "13%" to "13"),
                        onSelectValue = viewModel::onTaxInputChanged
                    )
                }
            }
            stringResource(R.string.canada) -> {
                val selected = uiState.selectedProvince ?: provinces[1]
                RegionSelectorCard(
                    flagEmoji = "🇨🇦",
                    code = selected.code,
                    title = selected.name,
                    subtitle = selected.breakdownLabel,
                    rateBadge = "${formatRateShort(selected.totalTaxRate)}%",
                    isFavorite = "CA:${selected.name}" in uiState.favoriteRegionIds,
                    onToggleFavorite = { viewModel.toggleFavoriteRegion("CA:${selected.name}") },
                    onClick = { showProvinceSheet = true },
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }
            stringResource(R.string.usa) -> {
                val selected = uiState.selectedState ?: usStates[4]
                RegionSelectorCard(
                    flagEmoji = "🇺🇸",
                    code = selected.code,
                    title = selected.name,
                    subtitle = "${selected.taxRate}% state tax",
                    rateBadge = "${formatRateShort(selected.taxRate)}%",
                    isFavorite = "US:${selected.name}" in uiState.favoriteRegionIds,
                    onToggleFavorite = { viewModel.toggleFavoriteRegion("US:${selected.name}") },
                    onClick = { showStateSheet = true },
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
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