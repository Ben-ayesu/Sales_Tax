package salestaxcalculator.example.bcsalestax.ui.screens

import ChipsRow
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.bcsalestax.R
import kotlinx.coroutines.launch
import salestaxcalculator.example.bcsalestax.data.Province
import salestaxcalculator.example.bcsalestax.data.USState
import salestaxcalculator.example.bcsalestax.data.provinces
import salestaxcalculator.example.bcsalestax.data.usStates
import salestaxcalculator.example.bcsalestax.ui.components.HeroReceiptCard
import salestaxcalculator.example.bcsalestax.ui.components.PriceScannerDialog
import salestaxcalculator.example.bcsalestax.ui.components.QuickAmountRow
import salestaxcalculator.example.bcsalestax.ui.components.RegionPickerOption
import salestaxcalculator.example.bcsalestax.ui.components.RegionPickerSheet
import salestaxcalculator.example.bcsalestax.ui.components.RegionSelectorCard
import salestaxcalculator.example.bcsalestax.ui.components.TextField
import salestaxcalculator.example.bcsalestax.ui.components.sanitizeDecimalInput
import java.text.NumberFormat

@Composable
fun SalesTaxScreen(
    viewModel: SalesTaxViewModel,
    snackbarHostState: SnackbarHostState,
    showScannerExternal: Boolean = false,
    onDismissScannerExternal: () -> Unit = {},
    onNavigateToCart: () -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsState()
    var showLocalScanner by rememberSaveable { mutableStateOf(false) }
    var showProvinceSheet by rememberSaveable { mutableStateOf(false) }
    var showStateSheet by rememberSaveable { mutableStateOf(false) }

    val scannerOpen = showLocalScanner || showScannerExternal
    if (scannerOpen) {
        PriceScannerDialog(
            effectiveTaxRate = uiState.activeTaxRate,
            regionLabel = uiState.activeRegionPillText,
            onSelectPrice = { scanned ->
                viewModel.applyScannedPrice(scanned)
            },
            onDismiss = {
                showLocalScanner = false
                onDismissScannerExternal()
            }
        )
    }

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
                val sub = if (s.avgLocalRate > 0.0) {
                    "${s.taxRate}% state · ~${s.avgCombinedRate}% w/ avg local"
                } else {
                    "${s.taxRate}% state tax"
                }
                RegionPickerOption(
                    key = "US:${s.name}",
                    code = s.code,
                    title = s.name,
                    subtitle = sub,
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
        HeroReceiptCard(
            breakdown = uiState.breakdown,
            regionLabel = uiState.activeRegionPillText,
            effectiveTaxRate = uiState.activeTaxRate,
            isCanadianMode = uiState.selectedOption == stringResource(R.string.canada),
            isTaxIncluded = uiState.isTaxIncluded,
            usJurisdictions = if (uiState.selectedOption == stringResource(R.string.usa) && uiState.customUsLocalOverride.isBlank()) {
                uiState.zipLookupResult?.jurisdictions.orEmpty()
            } else emptyList(),
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
        )

        Column(
            modifier = Modifier.padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            TextField(
                value = uiState.priceInput,
                label = if (uiState.isTaxIncluded) {
                    stringResource(R.string.enter_receipt_total)
                } else {
                    stringResource(R.string.enter_item_price)
                },
                leadingIcon = "$",
                onValueChange = viewModel::onPriceChanged,
                onCameraClick = { showLocalScanner = true }
            )
            QuickAmountRow(
                presets = listOf(
                    "$10" to "10",
                    "$25" to "25",
                    "$50" to "50",
                    "$100" to "100",
                    "$250" to "250"
                ),
                onSelectValue = viewModel::onPriceChanged
            )
        }

        ChipsRow(
            chips = viewModel.radioOptions,
            selectedChip = uiState.selectedOption,
            onChipSelected = viewModel::onOptionSelected
        )

        when (uiState.selectedOption) {
            stringResource(R.string.custom_tax) -> CustomTaxControls(
                uiState = uiState,
                onTaxChanged = viewModel::onTaxInputChanged
            )
            stringResource(R.string.canada) -> CanadaTaxControls(
                uiState = uiState,
                onOpenPicker = { showProvinceSheet = true },
                onSelectProvince = viewModel::onProvinceSelected,
                onToggleFavorite = viewModel::toggleFavoriteRegion
            )
            stringResource(R.string.usa) -> UsaTaxControls(
                uiState = uiState,
                onOpenPicker = { showStateSheet = true },
                onSelectState = viewModel::onStateSelected,
                onToggleFavorite = viewModel::toggleFavoriteRegion,
                onZipChanged = viewModel::onUsZipChanged,
                onToggleAvgLocal = viewModel::onToggleUseAvgLocalRate,
                onCustomLocalChanged = viewModel::onCustomUsLocalOverrideChanged
            )
        }

        SmartModifiersSection(
            uiState = uiState,
            viewModel = viewModel,
            modifier = Modifier.padding(horizontal = 16.dp)
        )

        AddToCartCard(
            uiState = uiState,
            viewModel = viewModel,
            snackbarHostState = snackbarHostState,
            onNavigateToCart = onNavigateToCart,
            modifier = Modifier.padding(horizontal = 16.dp)
        )
    }
}

@Composable
private fun CustomTaxControls(
    uiState: SalesTaxUiState,
    onTaxChanged: (String) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        TextField(
            value = uiState.taxInput,
            label = stringResource(id = R.string.enter_tax_rate),
            leadingIcon = "%",
            onValueChange = onTaxChanged
        )
        QuickAmountRow(
            presets = listOf(
                "5%" to "5",
                "7%" to "7",
                "8.25%" to "8.25",
                "12%" to "12",
                "13%" to "13",
                "15%" to "15"
            ),
            onSelectValue = onTaxChanged
        )
    }
}

@Composable
private fun CanadaTaxControls(
    uiState: SalesTaxUiState,
    onOpenPicker: () -> Unit,
    onSelectProvince: (Province) -> Unit,
    onToggleFavorite: (String) -> Unit
) {
    val selected = uiState.selectedProvince ?: provinces[1]
    val favProvinces = remember(uiState.favoriteRegionIds) {
        provinces.filter { "CA:${it.name}" in uiState.favoriteRegionIds }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (favProvinces.isNotEmpty()) {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                favProvinces.forEach { prov ->
                    val active = prov.name == selected.name
                    FilterChip(
                        selected = active,
                        onClick = { onSelectProvince(prov) },
                        label = { Text("${prov.code} · ${formatRateShort(prov.totalTaxRate)}%") },
                        shape = RoundedCornerShape(50)
                    )
                }
            }
        }

        RegionSelectorCard(
            flagEmoji = "🇨🇦",
            code = selected.code,
            title = selected.name,
            subtitle = selected.breakdownLabel,
            rateBadge = "${formatRateShort(selected.totalTaxRate)}%",
            isFavorite = "CA:${selected.name}" in uiState.favoriteRegionIds,
            onToggleFavorite = { onToggleFavorite("CA:${selected.name}") },
            onClick = onOpenPicker
        )
    }
}

@Composable
private fun UsaTaxControls(
    uiState: SalesTaxUiState,
    onOpenPicker: () -> Unit,
    onSelectState: (USState) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onZipChanged: (String) -> Unit,
    onToggleAvgLocal: (Boolean) -> Unit,
    onCustomLocalChanged: (String) -> Unit
) {
    val selected = uiState.selectedState ?: usStates[4]
    val favStates = remember(uiState.favoriteRegionIds) {
        usStates.filter { "US:${it.name}" in uiState.favoriteRegionIds }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (favStates.isNotEmpty()) {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                favStates.forEach { st ->
                    val active = st.name == selected.name && uiState.zipLookupResult == null
                    FilterChip(
                        selected = active,
                        onClick = { onSelectState(st) },
                        label = { Text("${st.code} · ${formatRateShort(st.taxRate)}%") },
                        shape = RoundedCornerShape(50)
                    )
                }
            }
        }

        RegionSelectorCard(
            flagEmoji = "🇺🇸",
            code = selected.code,
            title = selected.name,
            subtitle = if (selected.avgLocalRate > 0.0) {
                "${selected.taxRate}% state · ~${selected.avgCombinedRate}% w/ avg local"
            } else {
                "${selected.taxRate}% state tax"
            },
            rateBadge = "${formatRateShort(uiState.effectiveUsTaxRate)}%",
            isFavorite = "US:${selected.name}" in uiState.favoriteRegionIds,
            onToggleFavorite = { onToggleFavorite("US:${selected.name}") },
            onClick = onOpenPicker
        )

        // US ZIP-Code Live + Offline Lookup & Local Tax Card
        OutlinedCard(
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = uiState.usZipInput,
                        onValueChange = onZipChanged,
                        modifier = Modifier.weight(1.15f),
                        label = { Text("US ZIP Code") },
                        placeholder = { Text("e.g. 90210") },
                        leadingIcon = { Icon(Icons.Outlined.LocationOn, contentDescription = null) },
                        trailingIcon = {
                            if (uiState.isZipLoading) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp
                                )
                            } else if (uiState.usZipInput.isNotEmpty()) {
                                IconButton(onClick = { onZipChanged("") }) {
                                    Icon(Icons.Filled.Close, contentDescription = "Clear ZIP")
                                }
                            }
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp)
                    )

                    OutlinedTextField(
                        value = uiState.customUsLocalOverride,
                        onValueChange = { onCustomLocalChanged(sanitizeDecimalInput(it)) },
                        modifier = Modifier.weight(0.85f),
                        label = { Text("+ Local %") },
                        placeholder = { Text("Optional") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp)
                    )
                }

                val zipHit = uiState.zipLookupResult
                if (zipHit != null && uiState.customUsLocalOverride.isBlank()) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${zipHit.locationLabel} · ${formatRateShort(zipHit.combinedRate)}%",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = zipHit.source,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                } else if (selected.avgLocalRate > 0.0 && uiState.customUsLocalOverride.isBlank()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Include ${selected.code} avg local tax (+${selected.avgLocalRate}%)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Switch(
                            checked = uiState.useAvgLocalRate,
                            onCheckedChange = onToggleAvgLocal
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SmartModifiersSection(
    uiState: SalesTaxUiState,
    viewModel: SalesTaxViewModel,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = "Smart Modifiers",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = uiState.discountEnabled,
                onClick = { viewModel.onToggleDiscount(!uiState.discountEnabled) },
                leadingIcon = {
                    Icon(
                        imageVector = if (uiState.discountEnabled) Icons.Filled.Check else Icons.Filled.LocalOffer,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                },
                label = { Text("Discount") },
                shape = RoundedCornerShape(50)
            )
            FilterChip(
                selected = uiState.tipEnabled,
                onClick = { viewModel.onToggleTip(!uiState.tipEnabled) },
                leadingIcon = {
                    Icon(
                        imageVector = if (uiState.tipEnabled) Icons.Filled.Check else Icons.Filled.Restaurant,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                },
                label = { Text("Tip & Split") },
                shape = RoundedCornerShape(50)
            )
            FilterChip(
                selected = uiState.isTaxIncluded,
                onClick = { viewModel.onToggleTaxIncluded(!uiState.isTaxIncluded) },
                leadingIcon = {
                    Icon(
                        imageVector = if (uiState.isTaxIncluded) Icons.Filled.Check else Icons.Filled.SwapVert,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                },
                label = { Text("Tax Included") },
                shape = RoundedCornerShape(50)
            )
        }

        AnimatedVisibility(visible = uiState.discountEnabled) {
            OutlinedCard(
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Sale Discount (%)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    QuickAmountRow(
                        presets = listOf(
                            "10%" to "10",
                            "15%" to "15",
                            "20%" to "20",
                            "25%" to "25",
                            "40%" to "40",
                            "50%" to "50"
                        ),
                        onSelectValue = viewModel::onDiscountInputChanged
                    )
                    OutlinedTextField(
                        value = uiState.discountInput,
                        onValueChange = { viewModel.onDiscountInputChanged(sanitizeDecimalInput(it)) },
                        label = { Text("Custom Discount %") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Apply tax on original price (manufacturer coupon)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f)
                        )
                        Switch(
                            checked = uiState.taxBeforeDiscount,
                            onCheckedChange = viewModel::onToggleTaxBeforeDiscount
                        )
                    }
                }
            }
        }

        AnimatedVisibility(visible = uiState.tipEnabled) {
            OutlinedCard(
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Tip & Bill Split",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    QuickAmountRow(
                        presets = listOf(
                            "15%" to "15",
                            "18%" to "18",
                            "20%" to "20",
                            "22%" to "22",
                            "25%" to "25"
                        ),
                        onSelectValue = viewModel::onTipInputChanged
                    )
                    OutlinedTextField(
                        value = uiState.tipInput,
                        onValueChange = { viewModel.onTipInputChanged(sanitizeDecimalInput(it)) },
                        label = { Text("Custom Tip %") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Split between people",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilledTonalIconButton(
                                onClick = { viewModel.onSplitCountChanged(uiState.splitCount - 1) },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(Icons.Filled.Remove, contentDescription = "Fewer people")
                            }
                            Text(
                                text = "${uiState.splitCount}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            FilledTonalIconButton(
                                onClick = { viewModel.onSplitCountChanged(uiState.splitCount + 1) },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = "More people")
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Calculate tip on post-tax total",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Switch(
                            checked = uiState.tipOnPostTax,
                            onCheckedChange = viewModel::onToggleTipOnPostTax
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AddToCartCard(
    uiState: SalesTaxUiState,
    viewModel: SalesTaxViewModel,
    snackbarHostState: SnackbarHostState,
    onNavigateToCart: () -> Unit,
    modifier: Modifier = Modifier
) {
    val coroutineScope = rememberCoroutineScope()
    val keyboardController = LocalSoftwareKeyboardController.current
    val haptic = LocalHapticFeedback.current
    val currency = NumberFormat.getCurrencyInstance()

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = uiState.draftItemName,
                    onValueChange = viewModel::onDraftItemNameChanged,
                    modifier = Modifier.weight(1f),
                    placeholder = { Text("Item name (optional)") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp)
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    FilledTonalIconButton(
                        onClick = { viewModel.onDraftQuantityChanged(uiState.draftQuantity - 1) },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(Icons.Filled.Remove, contentDescription = "Decrease qty")
                    }
                    Text(
                        text = "×${uiState.draftQuantity}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                    FilledTonalIconButton(
                        onClick = { viewModel.onDraftQuantityChanged(uiState.draftQuantity + 1) },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = "Increase qty")
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilterChip(
                    selected = uiState.draftTaxExempt,
                    onClick = { viewModel.onDraftTaxExemptChanged(!uiState.draftTaxExempt) },
                    label = { Text("Tax-Exempt (0%)") },
                    shape = RoundedCornerShape(50)
                )

                if (uiState.totalCartItemCount > 0) {
                    AssistChip(
                        onClick = onNavigateToCart,
                        leadingIcon = {
                            Icon(
                                Icons.Filled.ShoppingBag,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        label = { Text("Cart (${uiState.totalCartItemCount})") },
                        shape = RoundedCornerShape(50)
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

            val previewLineTotal = if (uiState.draftTaxExempt) {
                uiState.breakdown.netSubtotal * uiState.draftQuantity
            } else {
                (uiState.breakdown.netSubtotal + uiState.breakdown.totalTaxAmount) * uiState.draftQuantity
            }

            Button(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    if (viewModel.addCurrentItemToList()) {
                        keyboardController?.hide()
                        coroutineScope.launch {
                            val res = snackbarHostState.showSnackbar(
                                message = "Added to Cart",
                                actionLabel = "View Cart",
                                duration = SnackbarDuration.Short
                            )
                            if (res == SnackbarResult.ActionPerformed) {
                                onNavigateToCart()
                            }
                        }
                    } else {
                        coroutineScope.launch {
                            snackbarHostState.showSnackbar(
                                message = "Enter an item price above $0 first",
                                duration = SnackbarDuration.Short
                            )
                        }
                    }
                },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                Icon(Icons.Filled.Add, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                val suffix = if (previewLineTotal > 0.0) " · ${currency.format(previewLineTotal)}" else ""
                Text(
                    text = "${stringResource(R.string.add_to_list)}$suffix",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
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
fun SalesTaxScreenPreview() {
    val viewModel = SalesTaxViewModel()
    val snackbarHostState = remember { SnackbarHostState() }
    SalesTaxScreen(
        viewModel = viewModel,
        snackbarHostState = snackbarHostState
    )
}