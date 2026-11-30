package salestaxcalculator.example.bcsalestax.ui.screens

import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.ViewModel
import salestaxcalculator.example.bcsalestax.data.Item
import salestaxcalculator.example.bcsalestax.data.Province
import salestaxcalculator.example.bcsalestax.data.USState
import salestaxcalculator.example.bcsalestax.domain.TaxCalculator

class SalesTaxViewModel : ViewModel() {
    // Enter Item Price and Tax Rate
    val priceInput = mutableStateOf("")
    val taxInput = mutableStateOf("")

    // Amount to be updated on results view for custom tax and provincial tax
    val taxAmount = mutableDoubleStateOf(0.00)
    val taxRate = mutableDoubleStateOf(0.00)
    val totalAmount = mutableDoubleStateOf(0.00)

    // provincial tax calculation and view
    val pstAmount = mutableDoubleStateOf(0.00)
    val gstAmount = mutableDoubleStateOf(0.00)
    val hstAmount = mutableDoubleStateOf(0.00)
    val provTotalAmount = mutableDoubleStateOf(0.0)

    // state tax
    val statesTaxAmount = mutableDoubleStateOf(0.0)
    val statesTotalAmount = mutableDoubleStateOf(0.0)

    // List for the radio button options
    val radioOptions = listOf("🌎 Custom Tax", "🇨🇦 Canada", "🇺🇸 USA")

    // initial selected option
    val initialSelectedOption = radioOptions.first()
    val selectedOptionState = mutableStateOf(initialSelectedOption)

    val handleOptionSelected: (String) -> Unit = { selectedOption ->
        selectedOptionState.value = selectedOption
        when (selectedOption) {
            "🌎 Custom Tax" -> taxRate.doubleValue
            "🇨🇦 Canada" -> taxRate.doubleValue
            "🇺🇸 USA" -> taxRate.doubleValue
        }
    }

    // State for bottom sheet
    var bottomSheetState = false

    fun calculateAmounts() {
        val amount = priceInput.value.toDoubleOrNull() ?: 0.00
        val tax = taxInput.value.toDoubleOrNull() ?: 0.00
        taxAmount.doubleValue = TaxCalculator.calculateTotalTax(amount, tax)
        totalAmount.doubleValue = TaxCalculator.calculateTotalAmount(amount, taxAmount.doubleValue)
    }

    fun calculateProvincialTaxes(province: Province) {
        val amount = priceInput.value.toDoubleOrNull() ?: 0.00
        val result = TaxCalculator.calculateProvincialTaxes(amount, province)
        gstAmount.doubleValue = result.gstAmount
        pstAmount.doubleValue = result.pstAmount
        hstAmount.doubleValue = result.hstAmount
        provTotalAmount.doubleValue = result.totalAmount
    }

    fun calculateStateTaxes(state: USState) {
        val amount = priceInput.value.toDoubleOrNull() ?: 0.00
        val result = TaxCalculator.calculateStateTaxes(amount, state)
        taxRate.doubleValue = result.taxRate
        statesTaxAmount.doubleValue = result.taxAmount
        statesTotalAmount.doubleValue = result.totalAmount
    }

    // List of items
    var itemList = mutableStateListOf<Item>()
    var itemIndex = 1

    fun validateInput(): Boolean {
        if (priceInput.value.isBlank() || taxInput.value.isBlank()) {
            return false
        }
        val price = priceInput.value.toDoubleOrNull()
        if (price == null || price <= 0) {
            return false
        }
        val taxRate = taxInput.value.toDoubleOrNull()
        return !(taxRate == null || taxRate < 0 || taxRate > 100)
    }

    fun addItem(item: Item) {
        item.id = itemIndex
        if (validateInput()) {
            item.id = itemIndex++
            itemList.add(item)
        }
    }

    fun deleteItem(item: Item) {
        itemList.remove(item)
        if (itemList.isEmpty()) {
            itemIndex = 0
        }
    }
}
