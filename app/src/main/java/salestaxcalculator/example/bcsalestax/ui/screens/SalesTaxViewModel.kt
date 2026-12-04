package salestaxcalculator.example.bcsalestax.ui.screens

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import salestaxcalculator.example.bcsalestax.data.InMemoryUserPreferencesStore
import salestaxcalculator.example.bcsalestax.data.Item
import salestaxcalculator.example.bcsalestax.data.OfflineOnlyZipTaxProvider
import salestaxcalculator.example.bcsalestax.data.PersistedUserData
import salestaxcalculator.example.bcsalestax.data.Province
import salestaxcalculator.example.bcsalestax.data.USState
import salestaxcalculator.example.bcsalestax.data.UsZipTaxLookup
import salestaxcalculator.example.bcsalestax.data.UserPreferencesStore
import salestaxcalculator.example.bcsalestax.data.ZipTaxLookupProvider
import salestaxcalculator.example.bcsalestax.data.ZipTaxLookupResult
import salestaxcalculator.example.bcsalestax.data.provinces
import salestaxcalculator.example.bcsalestax.data.usStates
import salestaxcalculator.example.bcsalestax.domain.TaxCalculator
import java.text.NumberFormat

data class SalesTaxUiState(
    val priceInput: String = "",
    val taxInput: String = "",
    val selectedOption: String = "🌎 Custom Tax",
    val selectedProvince: Province? = provinces.firstOrNull { it.code == "BC" },
    val selectedState: USState? = usStates.firstOrNull { it.code == "CA" },
    // US ZIP & local override
    val usZipInput: String = "",
    val zipLookupResult: ZipTaxLookupResult? = null,
    val isZipLoading: Boolean = false,
    val customUsLocalOverride: String = "",
    val useAvgLocalRate: Boolean = false,
    // Progressive-disclosure modifiers
    val isTaxIncluded: Boolean = false,
    val discountEnabled: Boolean = false,
    val discountInput: String = "20",
    val taxBeforeDiscount: Boolean = false,
    val tipEnabled: Boolean = false,
    val tipInput: String = "15",
    val tipOnPostTax: Boolean = false,
    val splitCount: Int = 1,
    // Draft cart item fields
    val draftItemName: String = "",
    val draftQuantity: Int = 1,
    val draftTaxExempt: Boolean = false,
    // Favorites & persisted cart
    val favoriteRegionIds: Set<String> = emptySet(),
    val itemList: List<Item> = emptyList(),
    val darkModeOverride: Boolean? = null,
    // Calculated outputs
    val taxAmount: Double = 0.0,
    val totalAmount: Double = 0.0,
    val pstAmount: Double = 0.0,
    val gstAmount: Double = 0.0,
    val hstAmount: Double = 0.0,
    val provTotalAmount: Double = 0.0,
    val stateTaxRate: Double = 0.0,
    val statesTaxAmount: Double = 0.0,
    val statesTotalAmount: Double = 0.0,
    val breakdown: TaxCalculator.CompleteReceiptBreakdown = TaxCalculator.CompleteReceiptBreakdown(
        0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 1
    )
) {
    val activeTaxRate: Double
        get() = when (selectedOption) {
            "🇨🇦 Canada" -> selectedProvince?.totalTaxRate ?: 0.0
            "🇺🇸 USA" -> effectiveUsTaxRate
            else -> taxInput.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
        }

    val effectiveUsTaxRate: Double
        get() {
            val baseState = selectedState?.taxRate ?: 0.0
            val customLocal = customUsLocalOverride.toDoubleOrNull()
            return when {
                customLocal != null -> (baseState + customLocal.coerceAtLeast(0.0))
                zipLookupResult != null -> zipLookupResult.combinedRate
                useAvgLocalRate && selectedState != null -> selectedState.avgCombinedRate
                else -> baseState
            }
        }

    val activeRegionPillText: String
        get() = when (selectedOption) {
            "🇨🇦 Canada" -> {
                val p = selectedProvince
                if (p != null) "🇨🇦 ${p.code.ifBlank { p.name }} · ${formatCleanRate(p.totalTaxRate)}%" else "🇨🇦 Canada"
            }
            "🇺🇸 USA" -> {
                when {
                    zipLookupResult != null && customUsLocalOverride.isBlank() ->
                        "🇺🇸 ${zipLookupResult.zip5} · ${formatCleanRate(effectiveUsTaxRate)}%"
                    selectedState != null ->
                        "🇺🇸 ${selectedState.code.ifBlank { selectedState.name }} · ${formatCleanRate(effectiveUsTaxRate)}%"
                    else -> "🇺🇸 USA"
                }
            }
            else -> "🌎 ${formatCleanRate(activeTaxRate)}%"
        }

    val activeRegionLabel: String
        get() = when (selectedOption) {
            "🇨🇦 Canada" -> selectedProvince?.let { "${it.name} (${formatCleanRate(it.totalTaxRate)}%)" } ?: "Canada"
            "🇺🇸 USA" -> when {
                zipLookupResult != null && customUsLocalOverride.isBlank() ->
                    "${zipLookupResult.locationLabel} (${formatCleanRate(effectiveUsTaxRate)}%)"
                selectedState != null ->
                    "${selectedState.name} (${formatCleanRate(effectiveUsTaxRate)}%)"
                else -> "USA"
            }
            else -> "Custom (${formatCleanRate(activeTaxRate)}%)"
        }

    val canAddToList: Boolean
        get() {
            val price = priceInput.toDoubleOrNull() ?: return false
            if (price <= 0.0) return false
            return when (selectedOption) {
                "🇨🇦 Canada" -> selectedProvince != null
                "🇺🇸 USA" -> selectedState != null || zipLookupResult != null
                else -> {
                    val rate = taxInput.toDoubleOrNull() ?: return false
                    rate in 0.0..100.0
                }
            }
        }

    val totalCartItemCount: Int
        get() = itemList.sumOf { it.quantity }
}

private fun formatCleanRate(rate: Double): String {
    return if (rate % 1.0 == 0.0) rate.toInt().toString() else "%.3f".format(rate).trimEnd('0').trimEnd('.')
}

class SalesTaxViewModel(
    private val preferencesStore: UserPreferencesStore = InMemoryUserPreferencesStore(
        PersistedUserData(selectedMode = "🌎 Custom Tax", customTaxRate = "")
    ),
    private val zipProvider: ZipTaxLookupProvider = OfflineOnlyZipTaxProvider(),
    private val mainDispatcher: kotlinx.coroutines.CoroutineDispatcher = kotlinx.coroutines.Dispatchers.Unconfined
) : ViewModel() {

    val radioOptions = listOf("🌎 Custom Tax", "🇨🇦 Canada", "🇺🇸 USA")

    private val _uiState = MutableStateFlow(recalculate(SalesTaxUiState()))
    val uiState: StateFlow<SalesTaxUiState> = _uiState.asStateFlow()

    private var zipLookupJob: Job? = null

    init {
        viewModelScope.launch(mainDispatcher) {
            preferencesStore.dataFlow.collect { persisted ->
                _uiState.update { current ->
                    val prov = provinces.firstOrNull { it.name == persisted.selectedProvinceName }
                        ?: current.selectedProvince
                    val st = usStates.firstOrNull { it.name == persisted.selectedStateName }
                        ?: current.selectedState
                    val cachedZip = if (persisted.usZipCode.length == 5) {
                        persisted.cachedZipResults[persisted.usZipCode]
                            ?: UsZipTaxLookup.lookupOffline(persisted.usZipCode)
                    } else null

                    recalculate(
                        current.copy(
                            selectedOption = persisted.selectedMode,
                            selectedProvince = prov,
                            selectedState = st,
                            taxInput = if (current.taxInput.isEmpty() && persisted.customTaxRate.isNotEmpty()) persisted.customTaxRate else current.taxInput,
                            usZipInput = persisted.usZipCode,
                            zipLookupResult = cachedZip,
                            customUsLocalOverride = persisted.customUsLocalOverride,
                            favoriteRegionIds = persisted.favoriteRegionIds,
                            itemList = persisted.cartItems,
                            darkModeOverride = persisted.darkModeOverride
                        )
                    )
                }
            }
        }
    }

    fun onPriceChanged(value: String) {
        _uiState.update { recalculate(it.copy(priceInput = value)) }
    }

    fun applyScannedPrice(price: Double) {
        val formatted = if (price % 1.0 == 0.0) "%.2f".format(price) else "%.2f".format(price)
        _uiState.update { recalculate(it.copy(priceInput = formatted)) }
    }

    fun onTaxInputChanged(value: String) {
        _uiState.update { recalculate(it.copy(taxInput = value)) }
        persistAsync { it.copy(customTaxRate = value) }
    }

    fun onOptionSelected(option: String) {
        _uiState.update { recalculate(it.copy(selectedOption = option)) }
        persistAsync { it.copy(selectedMode = option) }
    }

    fun onProvinceSelected(province: Province) {
        _uiState.update { recalculate(it.copy(selectedProvince = province, selectedOption = "🇨🇦 Canada")) }
        persistAsync { it.copy(selectedProvinceName = province.name, selectedMode = "🇨🇦 Canada") }
    }

    fun onStateSelected(state: USState) {
        _uiState.update {
            recalculate(
                it.copy(
                    selectedState = state,
                    selectedOption = "🇺🇸 USA",
                    usZipInput = "",
                    zipLookupResult = null
                )
            )
        }
        persistAsync {
            it.copy(
                selectedStateName = state.name,
                selectedMode = "🇺🇸 USA",
                usZipCode = ""
            )
        }
    }

    fun onUsZipChanged(rawZip: String) {
        val digits = rawZip.filter { it.isDigit() }.take(5)
        if (digits.length < 5) {
            zipLookupJob?.cancel()
            _uiState.update {
                recalculate(it.copy(usZipInput = digits, zipLookupResult = null, isZipLoading = false))
            }
            if (digits.isEmpty()) {
                persistAsync { it.copy(usZipCode = "") }
            }
            return
        }

        // Instant offline preview first, then enrich from live OpenSalesTax API
        val offlinePreview = UsZipTaxLookup.lookupOffline(digits)
        val matchingState = offlinePreview?.let { hit ->
            usStates.firstOrNull { it.code == hit.stateCode }
        }
        _uiState.update {
            recalculate(
                it.copy(
                    usZipInput = digits,
                    zipLookupResult = offlinePreview,
                    selectedState = matchingState ?: it.selectedState,
                    isZipLoading = true
                )
            )
        }

        zipLookupJob?.cancel()
        zipLookupJob = viewModelScope.launch(mainDispatcher) {
            val resolved = zipProvider.lookupZip(digits) ?: offlinePreview
            val resolvedState = resolved?.let { hit ->
                usStates.firstOrNull { it.code == hit.stateCode }
            }
            _uiState.update {
                recalculate(
                    it.copy(
                        zipLookupResult = resolved,
                        selectedState = resolvedState ?: it.selectedState,
                        isZipLoading = false
                    )
                )
            }
            if (resolved != null) {
                preferencesStore.updateData { data ->
                    data.copy(
                        usZipCode = digits,
                        selectedStateName = resolvedState?.name ?: data.selectedStateName,
                        cachedZipResults = data.cachedZipResults + (digits to resolved)
                    )
                }
            }
        }
    }

    fun onCustomUsLocalOverrideChanged(value: String) {
        _uiState.update { recalculate(it.copy(customUsLocalOverride = value)) }
        persistAsync { it.copy(customUsLocalOverride = value) }
    }

    fun onToggleUseAvgLocalRate(enabled: Boolean) {
        _uiState.update { recalculate(it.copy(useAvgLocalRate = enabled)) }
    }

    // Smart Modifiers
    fun onToggleTaxIncluded(enabled: Boolean) {
        _uiState.update {
            recalculate(
                it.copy(
                    isTaxIncluded = enabled,
                    discountEnabled = if (enabled) false else it.discountEnabled
                )
            )
        }
    }

    fun onToggleDiscount(enabled: Boolean) {
        _uiState.update {
            recalculate(
                it.copy(
                    discountEnabled = enabled,
                    isTaxIncluded = if (enabled) false else it.isTaxIncluded
                )
            )
        }
    }

    fun onDiscountInputChanged(value: String) {
        _uiState.update { recalculate(it.copy(discountInput = value)) }
    }

    fun onToggleTaxBeforeDiscount(enabled: Boolean) {
        _uiState.update { recalculate(it.copy(taxBeforeDiscount = enabled)) }
    }

    fun onToggleTip(enabled: Boolean) {
        _uiState.update { recalculate(it.copy(tipEnabled = enabled)) }
    }

    fun onTipInputChanged(value: String) {
        _uiState.update { recalculate(it.copy(tipInput = value)) }
    }

    fun onToggleTipOnPostTax(enabled: Boolean) {
        _uiState.update { recalculate(it.copy(tipOnPostTax = enabled)) }
    }

    fun onSplitCountChanged(newCount: Int) {
        _uiState.update { recalculate(it.copy(splitCount = newCount.coerceIn(1, 30))) }
    }

    // Favorites
    fun toggleFavoriteRegion(regionKey: String) {
        val updated = _uiState.value.favoriteRegionIds.let { current ->
            if (regionKey in current) current - regionKey else current + regionKey
        }
        _uiState.update { it.copy(favoriteRegionIds = updated) }
        persistAsync { it.copy(favoriteRegionIds = updated) }
    }

    // Draft Cart Controls
    fun onDraftItemNameChanged(name: String) {
        _uiState.update { it.copy(draftItemName = name) }
    }

    fun onDraftQuantityChanged(qty: Int) {
        _uiState.update { it.copy(draftQuantity = qty.coerceIn(1, 99)) }
    }

    fun onDraftTaxExemptChanged(exempt: Boolean) {
        _uiState.update { it.copy(draftTaxExempt = exempt) }
    }

    // Cart Operations
    fun addCurrentItemToList(): Boolean {
        val state = _uiState.value
        if (!state.canAddToList) return false
        val unitPreTax = state.breakdown.netSubtotal
        if (unitPreTax <= 0.0) return false

        val nextId = (state.itemList.maxOfOrNull { it.id } ?: 0) + 1
        val newItem = Item(
            id = nextId,
            preTaxPrice = unitPreTax,
            taxRate = state.activeTaxRate,
            name = state.draftItemName.trim(),
            quantity = state.draftQuantity,
            isTaxExempt = state.draftTaxExempt,
            regionLabel = state.activeRegionLabel
        )
        val updatedList = state.itemList + newItem
        _uiState.update {
            it.copy(
                itemList = updatedList,
                draftItemName = "",
                draftQuantity = 1,
                draftTaxExempt = false
            )
        }
        persistAsync { it.copy(cartItems = updatedList) }
        return true
    }

    fun toggleDarkMode(currentlyDark: Boolean) {
        val next = !currentlyDark
        _uiState.update { it.copy(darkModeOverride = next) }
        persistAsync { it.copy(darkModeOverride = next) }
    }

    fun quickAddCartItem(name: String, preTaxPrice: Double): Boolean {
        if (preTaxPrice <= 0.0) return false
        val state = _uiState.value
        val nextId = (state.itemList.maxOfOrNull { it.id } ?: 0) + 1
        val newItem = Item(
            id = nextId,
            preTaxPrice = preTaxPrice,
            taxRate = state.activeTaxRate,
            name = name.trim(),
            quantity = 1,
            isTaxExempt = false,
            regionLabel = state.activeRegionLabel
        )
        val updatedList = state.itemList + newItem
        _uiState.update { it.copy(itemList = updatedList) }
        persistAsync { it.copy(cartItems = updatedList) }
        return true
    }

    fun addScannedPriceToCart(price: Double): Boolean {
        return quickAddCartItem("Scanned Item", price)
    }

    fun updateCartItemQuantity(itemId: Int, delta: Int) {
        val updatedList = _uiState.value.itemList.mapNotNull { item ->
            if (item.id != itemId) item
            else {
                val nextQty = item.quantity + delta
                if (nextQty <= 0) null else item.copy(quantity = nextQty.coerceAtMost(99))
            }
        }
        _uiState.update { it.copy(itemList = updatedList) }
        persistAsync { it.copy(cartItems = updatedList) }
    }

    fun toggleCartItemTaxExempt(itemId: Int) {
        val updatedList = _uiState.value.itemList.map { item ->
            if (item.id == itemId) item.copy(isTaxExempt = !item.isTaxExempt) else item
        }
        _uiState.update { it.copy(itemList = updatedList) }
        persistAsync { it.copy(cartItems = updatedList) }
    }

    fun deleteItem(item: Item) {
        val updatedList = _uiState.value.itemList.filterNot { it.id == item.id }
        _uiState.update { it.copy(itemList = updatedList) }
        persistAsync { it.copy(cartItems = updatedList) }
    }

    fun clearItems() {
        _uiState.update { it.copy(itemList = emptyList()) }
        persistAsync { it.copy(cartItems = emptyList()) }
    }

    fun buildShareableReceiptText(): String {
        val items = _uiState.value.itemList
        val currency = NumberFormat.getCurrencyInstance()
        if (items.isEmpty()) return "Sales Tax Receipt — Cart is empty."
        val subtotal = items.sumOf { it.totalPreTax }
        val totalTax = items.sumOf { it.totalTax }
        val grandTotal = items.sumOf { it.totalWithTax }

        return buildString {
            appendLine("🧾 Sales Tax Receipt")
            appendLine("────────────────────────")
            items.forEachIndexed { idx, item ->
                val title = item.name.ifBlank { "Item ${idx + 1}" }
                val qtyStr = if (item.quantity > 1) " ×${item.quantity}" else ""
                val taxNote = if (item.isTaxExempt) "Tax-Exempt" else "${formatCleanRate(item.effectiveTaxRate)}% tax"
                appendLine("• $title$qtyStr — ${currency.format(item.totalWithTax)}")
                appendLine("  Base: ${currency.format(item.totalPreTax)} | $taxNote (${currency.format(item.totalTax)})")
            }
            appendLine("────────────────────────")
            appendLine("Subtotal:   ${currency.format(subtotal)}")
            appendLine("Total Tax:  ${currency.format(totalTax)}")
            appendLine("Grand Total: ${currency.format(grandTotal)}")
        }
    }

    private fun persistAsync(transform: (PersistedUserData) -> PersistedUserData) {
        viewModelScope.launch(mainDispatcher) {
            preferencesStore.updateData(transform)
        }
    }

    private fun recalculate(state: SalesTaxUiState): SalesTaxUiState {
        val amount = state.priceInput.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
        val customRate = state.taxInput.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
        val customTax = TaxCalculator.calculateTotalTax(amount, customRate)
        val customTotal = TaxCalculator.calculateTotalAmount(amount, customTax)

        val provResult = state.selectedProvince?.let {
            TaxCalculator.calculateProvincialTaxes(amount, it)
        }

        val usEffectiveRate = state.effectiveUsTaxRate
        val usTaxAmount = TaxCalculator.calculateTotalTax(amount, usEffectiveRate)
        val usTotalAmount = TaxCalculator.calculateTotalAmount(amount, usTaxAmount)

        val activeProvince = if (state.selectedOption == "🇨🇦 Canada") state.selectedProvince else null
        val effectiveRate = when (state.selectedOption) {
            "🇨🇦 Canada" -> state.selectedProvince?.totalTaxRate ?: 0.0
            "🇺🇸 USA" -> usEffectiveRate
            else -> customRate
        }

        val breakdown = TaxCalculator.calculateCompleteBreakdown(
            rawAmount = amount,
            effectiveTaxRate = effectiveRate,
            province = activeProvince,
            isTaxIncluded = state.isTaxIncluded,
            discountEnabled = state.discountEnabled,
            discountPercent = state.discountInput.toDoubleOrNull() ?: 0.0,
            taxBeforeDiscount = state.taxBeforeDiscount,
            tipEnabled = state.tipEnabled,
            tipPercent = state.tipInput.toDoubleOrNull() ?: 0.0,
            tipOnPostTax = state.tipOnPostTax,
            splitCount = state.splitCount
        )

        return state.copy(
            taxAmount = customTax,
            totalAmount = customTotal,
            gstAmount = provResult?.gstAmount ?: 0.0,
            pstAmount = provResult?.pstAmount ?: 0.0,
            hstAmount = provResult?.hstAmount ?: 0.0,
            provTotalAmount = provResult?.totalAmount ?: 0.0,
            stateTaxRate = usEffectiveRate,
            statesTaxAmount = usTaxAmount,
            statesTotalAmount = usTotalAmount,
            breakdown = breakdown
        )
    }

    companion object {
        fun factory(
            store: UserPreferencesStore,
            zipProvider: ZipTaxLookupProvider
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return SalesTaxViewModel(
                    store,
                    zipProvider,
                    kotlinx.coroutines.Dispatchers.Main.immediate
                ) as T
            }
        }
    }
}
