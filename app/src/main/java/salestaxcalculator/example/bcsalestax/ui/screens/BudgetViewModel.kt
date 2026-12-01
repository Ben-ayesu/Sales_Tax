package salestaxcalculator.example.bcsalestax.ui.screens

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import salestaxcalculator.example.bcsalestax.data.InMemoryUserPreferencesStore
import salestaxcalculator.example.bcsalestax.data.PersistedUserData
import salestaxcalculator.example.bcsalestax.data.Province
import salestaxcalculator.example.bcsalestax.data.USState
import salestaxcalculator.example.bcsalestax.data.UserPreferencesStore
import salestaxcalculator.example.bcsalestax.data.provinces
import salestaxcalculator.example.bcsalestax.data.usStates
import salestaxcalculator.example.bcsalestax.domain.TaxCalculator

data class BudgetUiState(
    val budgetInput: String = "",
    val taxInput: String = "",
    val selectedOption: String = "🌎 Custom Tax",
    val selectedProvince: Province? = provinces.firstOrNull { it.code == "BC" },
    val selectedState: USState? = usStates.firstOrNull { it.code == "CA" },
    val favoriteRegionIds: Set<String> = emptySet(),
    val cartTotalWithTax: Double = 0.0,
    val deductCartFromBudget: Boolean = false,
    val effectiveBudget: Double = 0.0,
    val maxItemPrice: Double = 0.0,
    val maxTaxAmount: Double = 0.0,
    val gstAmount: Double = 0.0,
    val pstAmount: Double = 0.0,
    val hstAmount: Double = 0.0,
    val provMaxBudgetWithoutTax: Double = 0.0,
    val stateTaxRate: Double = 0.0,
    val statesTaxAmount: Double = 0.0,
    val statesTotalAmountWithoutTax: Double = 0.0
) {
    val activeMaxStickerPrice: Double
        get() = when (selectedOption) {
            "🇨🇦 Canada" -> provMaxBudgetWithoutTax
            "🇺🇸 USA" -> statesTotalAmountWithoutTax
            else -> maxItemPrice
        }

    val activeTaxReserved: Double
        get() = when (selectedOption) {
            "🇨🇦 Canada" -> gstAmount + pstAmount + hstAmount
            "🇺🇸 USA" -> statesTaxAmount
            else -> maxTaxAmount
        }

    val activeTaxRate: Double
        get() = when (selectedOption) {
            "🇨🇦 Canada" -> selectedProvince?.totalTaxRate ?: 0.0
            "🇺🇸 USA" -> selectedState?.taxRate ?: 0.0
            else -> taxInput.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
        }
}

class BudgetViewModel(
    private val preferencesStore: UserPreferencesStore = InMemoryUserPreferencesStore(
        PersistedUserData(selectedMode = "🌎 Custom Tax", customTaxRate = "")
    ),
    private val mainDispatcher: CoroutineDispatcher = Dispatchers.Unconfined
) : ViewModel() {

    val radioOptions = listOf("🌎 Custom Tax", "🇨🇦 Canada", "🇺🇸 USA")

    private val _uiState = MutableStateFlow(recalculate(BudgetUiState()))
    val uiState: StateFlow<BudgetUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch(mainDispatcher) {
            preferencesStore.dataFlow.collect { persisted ->
                _uiState.update { current ->
                    val prov = provinces.firstOrNull { it.name == persisted.selectedProvinceName }
                        ?: current.selectedProvince
                    val st = usStates.firstOrNull { it.name == persisted.selectedStateName }
                        ?: current.selectedState
                    val cartSum = persisted.cartItems.sumOf { it.totalWithTax }

                    recalculate(
                        current.copy(
                            selectedOption = persisted.selectedMode,
                            selectedProvince = prov,
                            selectedState = st,
                            taxInput = if (current.taxInput.isEmpty() && persisted.customTaxRate.isNotEmpty()) persisted.customTaxRate else current.taxInput,
                            favoriteRegionIds = persisted.favoriteRegionIds,
                            cartTotalWithTax = cartSum
                        )
                    )
                }
            }
        }
    }

    fun onBudgetChanged(value: String) {
        _uiState.update { recalculate(it.copy(budgetInput = value)) }
    }

    fun onTaxInputChanged(value: String) {
        _uiState.update { recalculate(it.copy(taxInput = value)) }
        viewModelScope.launch(mainDispatcher) { preferencesStore.updateData { it.copy(customTaxRate = value) } }
    }

    fun onOptionSelected(option: String) {
        _uiState.update { recalculate(it.copy(selectedOption = option)) }
        viewModelScope.launch(mainDispatcher) { preferencesStore.updateData { it.copy(selectedMode = option) } }
    }

    fun onProvinceSelected(province: Province) {
        _uiState.update { recalculate(it.copy(selectedProvince = province, selectedOption = "🇨🇦 Canada")) }
        viewModelScope.launch(mainDispatcher) {
            preferencesStore.updateData {
                it.copy(selectedProvinceName = province.name, selectedMode = "🇨🇦 Canada")
            }
        }
    }

    fun onStateSelected(state: USState) {
        _uiState.update { recalculate(it.copy(selectedState = state, selectedOption = "🇺🇸 USA")) }
        viewModelScope.launch(mainDispatcher) {
            preferencesStore.updateData {
                it.copy(selectedStateName = state.name, selectedMode = "🇺🇸 USA")
            }
        }
    }

    fun onToggleDeductCart(enabled: Boolean) {
        _uiState.update { recalculate(it.copy(deductCartFromBudget = enabled)) }
    }

    fun toggleFavoriteRegion(regionKey: String) {
        val updated = _uiState.value.favoriteRegionIds.let { current ->
            if (regionKey in current) current - regionKey else current + regionKey
        }
        _uiState.update { it.copy(favoriteRegionIds = updated) }
        viewModelScope.launch(mainDispatcher) { preferencesStore.updateData { it.copy(favoriteRegionIds = updated) } }
    }

    private fun recalculate(state: BudgetUiState): BudgetUiState {
        val rawBudget = state.budgetInput.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
        val effectiveBudget = if (state.deductCartFromBudget) {
            (rawBudget - state.cartTotalWithTax).coerceAtLeast(0.0)
        } else {
            rawBudget
        }
        val customTax = state.taxInput.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0

        val maxItem = TaxCalculator.calculateMaxItemAmount(effectiveBudget, customTax)
        val maxTax = TaxCalculator.calculateMaxItemTax(maxItem, customTax)

        val provResult = state.selectedProvince?.let {
            TaxCalculator.calculateProvincialBudget(effectiveBudget, it)
        }

        val stateResult = state.selectedState?.let {
            TaxCalculator.calculateStateBudget(effectiveBudget, it)
        }

        return state.copy(
            effectiveBudget = effectiveBudget,
            maxItemPrice = maxItem,
            maxTaxAmount = maxTax,
            gstAmount = provResult?.gstAmount ?: 0.0,
            pstAmount = provResult?.pstAmount ?: 0.0,
            hstAmount = provResult?.hstAmount ?: 0.0,
            provMaxBudgetWithoutTax = provResult?.maxItemAmount ?: 0.0,
            stateTaxRate = stateResult?.taxRate ?: 0.0,
            statesTaxAmount = stateResult?.taxAmount ?: 0.0,
            statesTotalAmountWithoutTax = stateResult?.maxItemAmount ?: 0.0
        )
    }

    companion object {
        fun factory(store: UserPreferencesStore): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return BudgetViewModel(store, Dispatchers.Main.immediate) as T
                }
            }
    }
}
