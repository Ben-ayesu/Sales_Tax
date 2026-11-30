package salestaxcalculator.example.bcsalestax.ui.screens

import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.ViewModel
import salestaxcalculator.example.bcsalestax.data.Province
import salestaxcalculator.example.bcsalestax.data.USState
import salestaxcalculator.example.bcsalestax.domain.TaxCalculator

class BudgetViewModel : ViewModel() {

    // Input values
    val budgetInput = mutableStateOf("")
    val taxInput = mutableStateOf("")

    // Calculated results
    val maxItemPrice = mutableDoubleStateOf(0.0)
    val taxRate = mutableDoubleStateOf(0.00)
    val maxTaxAmount = mutableDoubleStateOf(0.0)

    // provincial tax calculation and view
    val pstAmount = mutableDoubleStateOf(0.00)
    val gstAmount = mutableDoubleStateOf(0.00)
    val hstAmount = mutableDoubleStateOf(0.00)
    val provMaxBudgetWithoutTax = mutableDoubleStateOf(0.0)

    // state tax
    val statesTaxAmount = mutableDoubleStateOf(0.0)
    val statesTotalAmountWithoutTax = mutableDoubleStateOf(0.0)

    // List for the radio button options
    val radioOptions = listOf("🌎 Custom Tax", "🇨🇦 Canada", "🇺🇸 USA")

    // initial selected option
    var selectedOptions = radioOptions.first()
    val selectedOptionState = mutableStateOf(selectedOptions)

    val onOptionSelected: (String) -> Unit = { selectedOption ->
        selectedOptionState.value = selectedOption
        when (selectedOption) {
            "🌎 Custom Tax" -> taxRate.doubleValue
            "🇨🇦 Canada" -> taxRate.doubleValue
            "🇺🇸 USA" -> taxRate.doubleValue
        }
    }

    fun calculateBudget() {
        val budget = budgetInput.value.toDoubleOrNull() ?: 0.0
        val tax = taxInput.value.toDoubleOrNull() ?: 0.0
        maxItemPrice.doubleValue = TaxCalculator.calculateMaxItemAmount(budget, tax)
        maxTaxAmount.doubleValue = TaxCalculator.calculateMaxItemTax(maxItemPrice.doubleValue, tax)
    }

    fun calculateProvincialBudget(province: Province) {
        val amount = budgetInput.value.toDoubleOrNull() ?: 0.00
        gstAmount.doubleValue = maxItemPrice.doubleValue * (province.gst / 100.0)
        pstAmount.doubleValue = maxItemPrice.doubleValue * (province.pst / 100.0)
        hstAmount.doubleValue = maxItemPrice.doubleValue * (province.hst / 100.0)
        provMaxBudgetWithoutTax.doubleValue =
            (amount) - (pstAmount.doubleValue + gstAmount.doubleValue + hstAmount.doubleValue)
    }

    fun calculateStateTaxes(state: USState) {
        val budget = budgetInput.value.toDoubleOrNull() ?: 0.00
        taxRate.doubleValue = state.taxRate

        val maxItemPriceVal = TaxCalculator.calculateMaxItemAmount(budget, state.taxRate)
        val taxAmountVal = TaxCalculator.calculateMaxItemTax(maxItemPriceVal, state.taxRate)

        statesTaxAmount.doubleValue = taxAmountVal
        statesTotalAmountWithoutTax.doubleValue = maxItemPriceVal
    }
}
