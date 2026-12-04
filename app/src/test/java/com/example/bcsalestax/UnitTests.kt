package com.example.bcsalestax

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import salestaxcalculator.example.bcsalestax.data.InMemoryUserPreferencesStore
import salestaxcalculator.example.bcsalestax.data.PersistedUserData
import salestaxcalculator.example.bcsalestax.data.provinces
import salestaxcalculator.example.bcsalestax.data.usStates
import salestaxcalculator.example.bcsalestax.ui.screens.BudgetViewModel
import salestaxcalculator.example.bcsalestax.ui.screens.CompareViewModel
import salestaxcalculator.example.bcsalestax.ui.screens.SalesTaxViewModel

class ViewmodelLogic {

    private val salesViewModel = SalesTaxViewModel()
    private val budgetViewModel = BudgetViewModel()
    private val compareViewModel = CompareViewModel()

    @Test
    fun `onPriceChanged and onTaxInputChanged set correct tax and total amounts`() {
        salesViewModel.onPriceChanged("100")
        salesViewModel.onTaxInputChanged("10")

        val state = salesViewModel.uiState.value
        assertEquals(10.00, state.taxAmount, 0.001)
        assertEquals(110.00, state.totalAmount, 0.001)
        assertEquals(110.00, state.breakdown.grandTotal, 0.001)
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
    fun `us zip lookup updates state and combined tax rate`() {
        salesViewModel.onOptionSelected("🇺🇸 USA")
        salesViewModel.onPriceChanged("100")
        salesViewModel.onUsZipChanged("90210")

        val state = salesViewModel.uiState.value
        assertEquals("CA", state.selectedState?.code)
        assertEquals(10.5, state.activeTaxRate, 0.001)
        assertEquals(110.5, state.breakdown.grandTotal, 0.001)
    }

    @Test
    fun `discount tip and split modifiers compute accurate per person total`() {
        salesViewModel.onOptionSelected("🌎 Custom Tax")
        salesViewModel.onPriceChanged("100")
        salesViewModel.onTaxInputChanged("10")
        salesViewModel.onToggleDiscount(true)
        salesViewModel.onDiscountInputChanged("20")
        salesViewModel.onToggleTip(true)
        salesViewModel.onTipInputChanged("15")
        salesViewModel.onSplitCountChanged(2)

        // $100 - 20% = $80; 10% tax = $8; 15% pre-tax tip = $12; grand = $100; /2 = $50
        val breakdown = salesViewModel.uiState.value.breakdown
        assertEquals(80.0, breakdown.netSubtotal, 0.001)
        assertEquals(8.0, breakdown.totalTaxAmount, 0.001)
        assertEquals(12.0, breakdown.tipAmount, 0.001)
        assertEquals(100.0, breakdown.grandTotal, 0.001)
        assertEquals(50.0, breakdown.perPersonTotal, 0.001)
    }

    @Test
    fun `reverse tax included mode extracts base price and tax`() {
        salesViewModel.onOptionSelected("🌎 Custom Tax")
        salesViewModel.onTaxInputChanged("13")
        salesViewModel.onPriceChanged("113")
        salesViewModel.onToggleTaxIncluded(true)

        val breakdown = salesViewModel.uiState.value.breakdown
        assertEquals(100.0, breakdown.netSubtotal, 0.001)
        assertEquals(13.0, breakdown.totalTaxAmount, 0.001)
        assertEquals(113.0, breakdown.grandTotal, 0.001)
    }

    @Test
    fun `cart quantity tax exemption and budget cart deduction sync via shared store`() {
        val sharedStore = InMemoryUserPreferencesStore(
            PersistedUserData(selectedMode = "🇺🇸 USA", selectedStateName = "California")
        )
        val salesVm = SalesTaxViewModel(sharedStore)
        val budgetVm = BudgetViewModel(sharedStore)

        val cali = usStates.first { it.name == "California" }
        salesVm.onStateSelected(cali)
        salesVm.onPriceChanged("50")
        salesVm.onDraftItemNameChanged("Sneakers")
        salesVm.onDraftQuantityChanged(2)

        assertTrue(salesVm.uiState.value.canAddToList)
        assertTrue(salesVm.addCurrentItemToList())
        assertEquals(2, salesVm.uiState.value.totalCartItemCount)

        // 2 * $50 = $100 + 7.25% tax = $107.25
        val firstItem = salesVm.uiState.value.itemList.first()
        assertEquals(107.25, firstItem.totalWithTax, 0.001)

        // BudgetViewModel sees the synced cart total!
        assertEquals(107.25, budgetVm.uiState.value.cartTotalWithTax, 0.001)
        budgetVm.onBudgetChanged("214.50")
        budgetVm.onToggleDeductCart(true)
        // Remaining budget = $107.25 -> max pre-tax sticker at 7.25% = $100.00
        assertEquals(100.0, budgetVm.uiState.value.activeMaxStickerPrice, 0.001)

        // Toggle tax exempt on cart item -> total becomes $100.00
        salesVm.toggleCartItemTaxExempt(firstItem.id)
        assertEquals(100.0, salesVm.uiState.value.itemList.first().totalWithTax, 0.001)
        assertTrue(salesVm.buildShareableReceiptText().contains("Sneakers"))
    }

    @Test
    fun `compareViewModel ranks lowest tax region first`() {
        compareViewModel.onAmountChanged("1000")
        val rows = compareViewModel.uiState.value.rows
        assertFalse(rows.isEmpty())
        assertEquals("US:Oregon", rows.first().region.id)
        assertTrue(rows.first().isLowest)
        assertEquals(1000.0, rows.first().totalAmount, 0.001)
    }

    @Test
    fun `compareViewModel calculates side-by-side matchup and filters`() {
        compareViewModel.onAmountChanged("100")
        compareViewModel.onRegionASelected("CA:British Columbia")
        compareViewModel.onRegionBSelected("CA:Alberta")

        val matchup = compareViewModel.uiState.value.matchup
        assertTrue(matchup != null)
        assertEquals(112.0, matchup!!.totalA, 0.001)
        assertEquals(105.0, matchup.totalB, 0.001)
        assertEquals(7.0, matchup.savingsAmount, 0.001)
        assertEquals("Alberta", matchup.cheaperRegionName)

        compareViewModel.onFilterSelected("Canada")
        assertEquals(13, compareViewModel.uiState.value.rows.size)
    }

    @Test
    fun `quickAddCartItem scannedAdd and dark mode toggle update state`() {
        val bc = provinces.first { it.name == "British Columbia" }
        salesViewModel.onProvinceSelected(bc)

        assertTrue(salesViewModel.quickAddCartItem("Coffee", 5.0))
        assertTrue(salesViewModel.addScannedPriceToCart(20.0))
        assertEquals(2, salesViewModel.uiState.value.totalCartItemCount)
        assertEquals("Coffee", salesViewModel.uiState.value.itemList[0].name)
        assertEquals("Scanned Item", salesViewModel.uiState.value.itemList[1].name)

        salesViewModel.toggleDarkMode(currentlyDark = false)
        assertEquals(true, salesViewModel.uiState.value.darkModeOverride)
        salesViewModel.toggleDarkMode(currentlyDark = true)
        assertEquals(false, salesViewModel.uiState.value.darkModeOverride)
    }
}