package salestaxcalculator.example.bcsalestax.ui.screens

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import salestaxcalculator.example.bcsalestax.data.Item
import salestaxcalculator.example.bcsalestax.data.Province
import salestaxcalculator.example.bcsalestax.data.USState
import salestaxcalculator.example.bcsalestax.domain.TaxCalculator

data class SalesTaxUiState(
    val priceInput: String = "",
    val taxInput: String = "",
    val selectedOption: String = "🌎 Custom Tax",
    val selectedProvince: Province? = null,
    val selectedState: USState? = null,
    val taxAmount: Double = 0.0,
    val totalAmount: Double = 0.0,
    val pstAmount: Double = 0.0,
    val gstAmount: Double = 0.0,
    val hstAmount: Double = 0.0,
    val provTotalAmount: Double = 0.0,
    val stateTaxRate: Double = 0.0,
    val statesTaxAmount: Double = 0.0,
    val statesTotalAmount: Double = 0.0,
    val itemList: List<Item> = emptyList()
) {
    val activeTaxRate: Double
        get() = when (selectedOption) {
            "🇨🇦 Canada" -> selectedProvince?.totalTaxRate ?: 0.0
            "🇺🇸 USA" -> selectedState?.taxRate ?: 0.0
            else -> taxInput.toDoubleOrNull() ?: 0.0
        }

    val activeRegionLabel: String
        get() = when (selectedOption) {
            "🇨🇦 Canada" -> selectedProvince?.name ?: "Canada"
            "🇺🇸 USA" -> selectedState?.name ?: "USA"
            else -> "Custom (${taxInput.ifBlank { "0" }}%)"
        }

    val canAddToList: Boolean
        get() {
            val price = priceInput.toDoubleOrNull() ?: return false
            if (price <= 0.0) return false
            return when (selectedOption) {
                "🇨🇦 Canada" -> selectedProvince != null
                "🇺🇸 USA" -> selectedState != null
                else -> {
                    val rate = taxInput.toDoubleOrNull() ?: return false
                    rate in 0.0..100.0
                }
            }
        }
}

class SalesTaxViewModel : ViewModel() {

    val radioOptions = listOf("🌎 Custom Tax", "🇨🇦 Canada", "🇺🇸 USA")

    private val _uiState = MutableStateFlow(SalesTaxUiState())
    val uiState: StateFlow<SalesTaxUiState> = _uiState.asStateFlow()

    private var nextItemId = 1

    fun onPriceChanged(value: String) {
        _uiState.update { recalculate(it.copy(priceInput = value)) }
    }

    fun onTaxInputChanged(value: String) {
        _uiState.update { recalculate(it.copy(taxInput = value)) }
    }

    fun onOptionSelected(option: String) {
        _uiState.update { recalculate(it.copy(selectedOption = option)) }
    }

    fun onProvinceSelected(province: Province) {
        _uiState.update { recalculate(it.copy(selectedProvince = province)) }
    }

    fun onStateSelected(state: USState) {
        _uiState.update { recalculate(it.copy(selectedState = state)) }
    }

    fun addCurrentItemToList(): Boolean {
        val state = _uiState.value
        if (!state.canAddToList) return false
        val price = state.priceInput.toDoubleOrNull() ?: return false
        val newItem = Item(
            id = nextItemId++,
            preTaxPrice = price,
            taxRate = state.activeTaxRate,
            regionLabel = state.activeRegionLabel
        )
        _uiState.update { it.copy(itemList = it.itemList + newItem) }
        return true
    }

    fun deleteItem(item: Item) {
        _uiState.update { state ->
            val updated = state.itemList.filterNot { it.id == item.id }
            if (updated.isEmpty()) nextItemId = 1
            state.copy(itemList = updated)
        }
    }

    fun clearItems() {
        nextItemId = 1
        _uiState.update { it.copy(itemList = emptyList()) }
    }

    private fun recalculate(state: SalesTaxUiState): SalesTaxUiState {
        val amount = state.priceInput.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
        val customRate = state.taxInput.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
        val customTax = TaxCalculator.calculateTotalTax(amount, customRate)
        val customTotal = TaxCalculator.calculateTotalAmount(amount, customTax)

        val provResult = state.selectedProvince?.let {
            TaxCalculator.calculateProvincialTaxes(amount, it)
        }

        val stateResult = state.selectedState?.let {
            TaxCalculator.calculateStateTaxes(amount, it)
        }

        return state.copy(
            taxAmount = customTax,
            totalAmount = customTotal,
            gstAmount = provResult?.gstAmount ?: 0.0,
            pstAmount = provResult?.pstAmount ?: 0.0,
            hstAmount = provResult?.hstAmount ?: 0.0,
            provTotalAmount = provResult?.totalAmount ?: 0.0,
            stateTaxRate = stateResult?.taxRate ?: 0.0,
            statesTaxAmount = stateResult?.taxAmount ?: 0.0,
            statesTotalAmount = stateResult?.totalAmount ?: 0.0
        )
    }
}
