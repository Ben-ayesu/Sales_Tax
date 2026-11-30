package com.example.bcsalestax

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import salestaxcalculator.example.bcsalestax.data.provinces
import salestaxcalculator.example.bcsalestax.data.usStates
import salestaxcalculator.example.bcsalestax.ui.screens.BudgetViewModel
import salestaxcalculator.example.bcsalestax.ui.screens.SalesTaxViewModel

class ViewmodelLogic {

    private val salesViewModel = SalesTaxViewModel()
    private val budgetViewModel = BudgetViewModel()

    @Test
    fun `onPriceChanged and onTaxInputChanged set correct tax and total amounts`() {
        salesViewModel.onPriceChanged("100")
        salesViewModel.onTaxInputChanged("10")

        val state = salesViewModel.uiState.value
        assertEquals(10.00, state.taxAmount, 0.001)
        assertEquals(110.00, state.totalAmount, 0.001)
    }

    @Test
    fun `invalid inputs default to zero for tax and total amounts`() {
        salesViewModel.onPriceChanged("invalid")
        salesViewModel.onTaxInputChanged("invalid")

        val state = salesViewModel.uiState.value
        assertEquals(0.00, state.taxAmount, 0.001)
        assertEquals(0.00, state.totalAmount, 0.001)
    }

    @Test
    fun `changing price recalculates selected province automatically`() {
        val bc = provinces.first { it.name == "British Columbia" }
        salesViewModel.onOptionSelected("🇨🇦 Canada")
        salesViewModel.onProvinceSelected(bc)
        salesViewModel.onPriceChanged("100")

        var state = salesViewModel.uiState.value
        assertEquals(5.0, state.gstAmount, 0.001)
        assertEquals(7.0, state.pstAmount, 0.001)
        assertEquals(112.0, state.provTotalAmount, 0.001)

        salesViewModel.onPriceChanged("200")
        state = salesViewModel.uiState.value
        assertEquals(10.0, state.gstAmount, 0.001)
        assertEquals(14.0, state.pstAmount, 0.001)
        assertEquals(224.0, state.provTotalAmount, 0.001)
    }

    @Test
    fun `canAddToList is false for empty inputs and true for valid USA state`() {
        assertFalse(salesViewModel.uiState.value.canAddToList)

        val cali = usStates.first { it.name == "California" }
        salesViewModel.onOptionSelected("🇺🇸 USA")
        salesViewModel.onStateSelected(cali)
        salesViewModel.onPriceChanged("100")

        assertTrue(salesViewModel.uiState.value.canAddToList)
        assertTrue(salesViewModel.addCurrentItemToList())
        assertEquals(1, salesViewModel.uiState.value.itemList.size)
        assertEquals(107.25, salesViewModel.uiState.value.itemList.first().totalWithTax, 0.001)
    }

    @Test
    fun `budgetViewModel calculates provincial budget accurately`() {
        val bc = provinces.first { it.name == "British Columbia" } // 12% combined
        budgetViewModel.onOptionSelected("🇨🇦 Canada")
        budgetViewModel.onProvinceSelected(bc)
        budgetViewModel.onBudgetChanged("112")

        val state = budgetViewModel.uiState.value
        assertEquals(100.0, state.provMaxBudgetWithoutTax, 0.001)
        assertEquals(5.0, state.gstAmount, 0.001)
        assertEquals(7.0, state.pstAmount, 0.001)
    }

    @Test
    fun `budgetViewModel calculates custom budget accurately`() {
        budgetViewModel.onBudgetChanged("110")
        budgetViewModel.onTaxInputChanged("10")

        val state = budgetViewModel.uiState.value
        assertEquals(100.0, state.maxItemPrice, 0.001)
        assertEquals(10.0, state.maxTaxAmount, 0.001)
    }
}