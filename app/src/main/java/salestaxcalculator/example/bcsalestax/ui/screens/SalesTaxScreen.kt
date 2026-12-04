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
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedIconButton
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
import androidx.compose.ui.unit.sp
import com.example.bcsalestax.R
import kotlinx.coroutines.launch
import salestaxcalculator.example.bcsalestax.data.provinces
import salestaxcalculator.example.bcsalestax.data.usStates
import salestaxcalculator.example.bcsalestax.ui.components.HeroReceiptCard
import salestaxcalculator.example.bcsalestax.ui.components.QuickAmountRow
import salestaxcalculator.example.bcsalestax.ui.components.RegionPickerOption
import salestaxcalculator.example.bcsalestax.ui.components.RegionPickerSheet
import salestaxcalculator.example.bcsalestax.ui.components.RegionSelectorField
import salestaxcalculator.example.bcsalestax.ui.components.TextField
import salestaxcalculator.example.bcsalestax.ui.components.sanitizeDecimalInput
import java.text.NumberFormat

@Composable
fun SalesTaxScreen(
    viewModel: SalesTaxViewModel,
    snackbarHostState: SnackbarHostState,
    onNavigateToCart: () -> Unit = {}
) {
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

    val canadaLabel = stringResource(R.string.canada)
    val usaLabel = stringResource(R.string.usa)

    val (regionTitle, regionSubtitle) = when (uiState.selectedOption) {
        canadaLabel -> {
            val prov = uiState.selectedProvince ?: provinces[1]
            prov.name to prov.breakdownLabel
        }
        usaLabel -> {
            val st = uiState.selectedState ?: usStates[4]
            when {
                uiState.zipLookupResult != null && uiState.customUsLocalOverride.isBlank() -> {
                    uiState.zipLookupResult!!.locationLabel to
                        "ZIP ${uiState.zipLookupResult!!.zip5} · ${uiState.zipLookupResult!!.source}"
                }
                uiState.customUsLocalOverride.isNotBlank() -> {
                    st.name to "${st.taxRate}% state + ${uiState.customUsLocalOverride}% local"
                }
                uiState.useAvgLocalRate && st.avgLocalRate > 0.0 -> {
                    st.name to "${st.taxRate}% state + ${st.avgLocalRate}% avg local"
                }
                else -> {
                    st.name to if (st.taxRate == 0.0) "No state sales tax" else "${st.taxRate}% state sales tax"
                }
            }
        }
        else -> {
            "Custom Rate" to "Manual tax percentage"
        }
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .padding(bottom = 24.dp)
    ) {
        // Zone 1: Stitch Receipt Summary Card
        HeroReceiptCard(
            regionTitle = regionTitle,
            regionSubtitle = regionSubtitle,
            breakdown = uiState.breakdown,
            effectiveTaxRate = uiState.activeTaxRate,
            isCanadianMode = uiState.selectedOption == canadaLabel,
            isTaxIncluded = uiState.isTaxIncluded,
            usJurisdictions = if (uiState.selectedOption == usaLabel && uiState.customUsLocalOverride.isBlank()) {
                uiState.zipLookupResult?.jurisdictions.orEmpty()
            } else emptyList()
        )

        // Zone 2: Above-the-Fold Primary Add to Cart CTA + Optional Item Details Drawer
        AddToCartActionBar(
            uiState = uiState,
            viewModel = viewModel,
            snackbarHostState = snackbarHostState,
            onNavigateToCart = onNavigateToCart
        )

        // Zone 3: Cool Slate Shelf Price Input Well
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
                    text = if (uiState.isTaxIncluded) "RECEIPT TOTAL PAID" else "SHELF PRICE",
                    style = MaterialTheme.typography.labelSmall,
                    letterSpacing = 0.8.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                TextField(
                    value = uiState.priceInput,
                    label = if (uiState.isTaxIncluded) "0.00" else "0.00",
                    leadingIcon = "$",
                    onValueChange = viewModel::onPriceChanged
                )
                QuickAmountRow(
                    presets = listOf("$10" to "10", "$25" to "25", "$50" to "50", "$100" to "100"),
                    onSelectValue = viewModel::onPriceChanged
                )
            }
        }

        // Zone 4: Stitch Pill Region Switcher + Labeled Selector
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
                        UsaRegionInputs(
                            uiState = uiState,
                            onOpenPicker = { showStateSheet = true },
                            onZipChanged = viewModel::onUsZipChanged,
                            onToggleAvgLocal = viewModel::onToggleUseAvgLocalRate,
                            onCustomLocalChanged = viewModel::onCustomUsLocalOverrideChanged
                        )
                    }
                }
            }
        }

        // Zone 5: Optional Smart Modifiers (Discount, Tip & Split, Tax Included)
        SmartModifiersSection(
            uiState = uiState,
            viewModel = viewModel
        )
    }
}

@Composable
private fun UsaRegionInputs(
    uiState: SalesTaxUiState,
    onOpenPicker: () -> Unit,
    onZipChanged: (String) -> Unit,
    onToggleAvgLocal: (Boolean) -> Unit,
    onCustomLocalChanged: (String) -> Unit
) {
    val selected = uiState.selectedState ?: usStates[4]

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        RegionSelectorField(
            fieldLabel = "State",
            selectedName = selected.name,
            breakdownSubtitle = if (uiState.zipLookupResult != null && uiState.customUsLocalOverride.isBlank()) {
                "${uiState.zipLookupResult.locationLabel} (${uiState.zipLookupResult.source})"
            } else if (selected.avgLocalRate > 0.0) {
                "${selected.taxRate}% state · ~${selected.avgCombinedRate}% avg local"
            } else {
                "${selected.taxRate}% state tax"
            },
            rateBadge = "${formatRateShort(uiState.effectiveUsTaxRate)}%",
            onClick = onOpenPicker
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = uiState.usZipInput,
                onValueChange = onZipChanged,
                modifier = Modifier.weight(1.2f),
                label = { Text("ZIP Code") },
                placeholder = { Text("90210") },
                leadingIcon = {
                    Icon(
                        Icons.Outlined.LocationOn,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                },
                trailingIcon = {
                    if (uiState.isZipLoading) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    } else if (uiState.usZipInput.isNotEmpty()) {
                        IconButton(onClick = { onZipChanged("") }) {
                            Icon(Icons.Filled.Close, contentDescription = "Clear ZIP", modifier = Modifier.size(18.dp))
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
                modifier = Modifier.weight(0.8f),
                label = { Text("+ Local %") },
                placeholder = { Text("0.0") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                shape = RoundedCornerShape(14.dp)
            )
        }

        if (selected.avgLocalRate > 0.0 && uiState.zipLookupResult == null && uiState.customUsLocalOverride.isBlank()) {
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

@Composable
private fun SmartModifiersSection(
    uiState: SalesTaxUiState,
    viewModel: SalesTaxViewModel
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        val chipColors = FilterChipDefaults.filterChipColors(
            containerColor = MaterialTheme.colorScheme.surface,
            labelColor = MaterialTheme.colorScheme.onSurface,
            iconColor = MaterialTheme.colorScheme.onSurfaceVariant,
            selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
            selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer,
            selectedLeadingIconColor = MaterialTheme.colorScheme.onSecondaryContainer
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
                colors = chipColors,
                border = FilterChipDefaults.filterChipBorder(
                    enabled = true,
                    selected = uiState.discountEnabled,
                    borderColor = MaterialTheme.colorScheme.outlineVariant,
                    selectedBorderColor = MaterialTheme.colorScheme.primary
                ),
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
                colors = chipColors,
                border = FilterChipDefaults.filterChipBorder(
                    enabled = true,
                    selected = uiState.tipEnabled,
                    borderColor = MaterialTheme.colorScheme.outlineVariant,
                    selectedBorderColor = MaterialTheme.colorScheme.primary
                ),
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
                colors = chipColors,
                border = FilterChipDefaults.filterChipBorder(
                    enabled = true,
                    selected = uiState.isTaxIncluded,
                    borderColor = MaterialTheme.colorScheme.outlineVariant,
                    selectedBorderColor = MaterialTheme.colorScheme.primary
                ),
                shape = RoundedCornerShape(50)
            )
        }

        AnimatedVisibility(visible = uiState.discountEnabled) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    QuickAmountRow(
                        presets = listOf("10%" to "10", "15%" to "15", "20%" to "20", "25%" to "25"),
                        onSelectValue = viewModel::onDiscountInputChanged
                    )
                    OutlinedTextField(
                        value = uiState.discountInput,
                        onValueChange = { viewModel.onDiscountInputChanged(sanitizeDecimalInput(it)) },
                        label = { Text("Discount %") },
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
                            text = "Apply tax before discount",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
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
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    QuickAmountRow(
                        presets = listOf("15%" to "15", "18%" to "18", "20%" to "20", "25%" to "25"),
                        onSelectValue = viewModel::onTipInputChanged
                    )
                    OutlinedTextField(
                        value = uiState.tipInput,
                        onValueChange = { viewModel.onTipInputChanged(sanitizeDecimalInput(it)) },
                        label = { Text("Tip %") },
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
                        Text("Split people", style = MaterialTheme.typography.bodyMedium)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilledTonalIconButton(
                                onClick = { viewModel.onSplitCountChanged(uiState.splitCount - 1) },
                                modifier = Modifier.size(30.dp)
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
                                modifier = Modifier.size(30.dp)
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
private fun AddToCartActionBar(
    uiState: SalesTaxUiState,
    viewModel: SalesTaxViewModel,
    snackbarHostState: SnackbarHostState,
    onNavigateToCart: () -> Unit
) {
    val coroutineScope = rememberCoroutineScope()
    val keyboardController = LocalSoftwareKeyboardController.current
    val haptic = LocalHapticFeedback.current
    val currency = NumberFormat.getCurrencyInstance()
    var showDetails by rememberSaveable { mutableStateOf(false) }

    val previewLineTotal = if (uiState.draftTaxExempt) {
        uiState.breakdown.netSubtotal * uiState.draftQuantity
    } else {
        (uiState.breakdown.netSubtotal + uiState.breakdown.totalTaxAmount) * uiState.draftQuantity
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Button(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    if (viewModel.addCurrentItemToList()) {
                        keyboardController?.hide()
                        showDetails = false
                        coroutineScope.launch {
                            val res = snackbarHostState.showSnackbar(
                                message = "Added to Cart",
                                actionLabel = "View",
                                duration = SnackbarDuration.Short
                            )
                            if (res == SnackbarResult.ActionPerformed) {
                                onNavigateToCart()
                            }
                        }
                    } else {
                        coroutineScope.launch {
                            snackbarHostState.showSnackbar(
                                message = "Enter a shelf price above $0 first",
                                duration = SnackbarDuration.Short
                            )
                        }
                    }
                },
                shape = CircleShape,
                modifier = Modifier
                    .weight(1f)
                    .height(52.dp)
            ) {
                Icon(Icons.Filled.Add, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                val label = if (previewLineTotal > 0.0) {
                    "Add ${currency.format(previewLineTotal)} to Cart"
                } else {
                    "Add to Cart"
                }
                Text(
                    text = label,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            OutlinedIconButton(
                onClick = { showDetails = !showDetails },
                shape = CircleShape,
                border = BorderStroke(
                    width = 1.dp,
                    color = if (showDetails) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                ),
                modifier = Modifier.size(52.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Tune,
                    contentDescription = "Item Options",
                    tint = if (showDetails) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        AnimatedVisibility(visible = showDetails) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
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
                        Text(
                            text = "Tax-exempt item (0%)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Switch(
                            checked = uiState.draftTaxExempt,
                            onCheckedChange = viewModel::onDraftTaxExemptChanged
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
fun SalesTaxScreenPreview() {
    val viewModel = SalesTaxViewModel()
    val snackbarHostState = remember { SnackbarHostState() }
    SalesTaxScreen(
        viewModel = viewModel,
        snackbarHostState = snackbarHostState
    )
}