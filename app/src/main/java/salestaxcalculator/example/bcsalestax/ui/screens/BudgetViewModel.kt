package salestaxcalculator.example.bcsalestax.ui.screens

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import salestaxcalculator.example.bcsalestax.data.Province
import salestaxcalculator.example.bcsalestax.data.USState
import salestaxcalculator.example.bcsalestax.domain.TaxCalculator

data class BudgetUiState(
    val budgetInput: String = "",
    val taxInput: String = "",
    val selectedOption: String = "🌎 Custom Tax",
    val selectedProvince: Province? = null,
    val selectedState: USState? = null,
    val maxItemPrice: Double = 0.0,
    val maxTaxAmount: Double = 0.0,
    val gstAmount: Double = 0.0,
    val pstAmount: Double = 0.0,
    val hstAmount: Double = 0.0,
    val provMaxBudgetWithoutTax: Double = 0.0,
    val stateTaxRate: Double = 0.0,
    val statesTaxAmount: Double = 0.0,
    val statesTotalAmountWithoutTax: Double = 0.0
)

class BudgetViewModel : ViewModel() {

    val radioOptions = listOf("🌎 Custom Tax", "🇨🇦 Canada", "🇺🇸 USA")

    private val _uiState = MutableStateFlow(BudgetUiState())
    val uiState: StateFlow<BudgetUiState> = _uiState.asStateFlow()

    fun onBudgetChanged(value: String) {
        _uiState.update { recalculate(it.copy(budgetInput = value)) }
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

    private fun recalculate(state: BudgetUiState): BudgetUiState {
        val budget = state.budgetInput.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
        val customTax = state.taxInput.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0

        val maxItem = TaxCalculator.calculateMaxItemAmount(budget, customTax)
        val maxTax = TaxCalculator.calculateMaxItemTax(maxItem, customTax)

        val provResult = state.selectedProvince?.let {
            TaxCalculator.calculateProvincialBudget(budget, it)
        }

        val stateResult = state.selectedState?.let {
            TaxCalculator.calculateStateBudget(budget, it)
        }

        return state.copy(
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
}
