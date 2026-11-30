package salestaxcalculator.example.bcsalestax

import salestaxcalculator.example.bcsalestax.data.provinces
import salestaxcalculator.example.bcsalestax.data.usStates
import salestaxcalculator.example.bcsalestax.domain.TaxCalculator
import kotlin.test.Test
import kotlin.test.assertEquals

class TaxCalculatorTest {

    @Test
    fun testCalculateTotalTax() {
        val tax = TaxCalculator.calculateTotalTax(100.0, 10.0)
        assertEquals(10.0, tax, 0.001)
    }

    @Test
    fun testCalculateTotalAmount() {
        val total = TaxCalculator.calculateTotalAmount(100.0, 10.0)
        assertEquals(110.0, total, 0.001)
    }

    @Test
    fun testProvincialTaxCalculation() {
        val bc = provinces.first { it.name == "British Columbia" }
        val result = TaxCalculator.calculateProvincialTaxes(100.0, bc)
        assertEquals(7.0, result.pstAmount, 0.001)
        assertEquals(5.0, result.gstAmount, 0.001)
        assertEquals(0.0, result.hstAmount, 0.001)
        assertEquals(112.0, result.totalAmount, 0.001)
    }

    @Test
    fun testStateTaxCalculation() {
        val cali = usStates.first { it.name == "California" }
        val result = TaxCalculator.calculateStateTaxes(100.0, cali)
        assertEquals(7.25, result.taxAmount, 0.001)
        assertEquals(107.25, result.totalAmount, 0.001)
    }

    @Test
    fun testReverseBudgetCalculation() {
        val maxPrice = TaxCalculator.calculateMaxItemAmount(110.0, 10.0)
        assertEquals(100.0, maxPrice, 0.001)
    }

    @Test
    fun testNovaScotiaHstIs14Percent() {
        val ns = provinces.first { it.name == "Nova Scotia" }
        assertEquals(14.0, ns.hst, 0.001)
        assertEquals(14.0, ns.totalTaxRate, 0.001)
        val result = TaxCalculator.calculateProvincialTaxes(100.0, ns)
        assertEquals(14.0, result.hstAmount, 0.001)
        assertEquals(114.0, result.totalAmount, 0.001)
    }

    @Test
    fun testProvincialBudgetCalculation() {
        val bc = provinces.first { it.name == "British Columbia" } // 5% GST + 7% PST = 12%
        val result = TaxCalculator.calculateProvincialBudget(112.0, bc)
        assertEquals(100.0, result.maxItemAmount, 0.001)
        assertEquals(5.0, result.gstAmount, 0.001)
        assertEquals(7.0, result.pstAmount, 0.001)
        assertEquals(0.0, result.hstAmount, 0.001)
        assertEquals(12.0, result.totalTaxAmount, 0.001)
    }

    @Test
    fun testReverseTaxCalculation() {
        val result = TaxCalculator.calculateReverseTax(113.0, 13.0)
        assertEquals(100.0, result.preTaxAmount, 0.001)
        assertEquals(13.0, result.taxAmount, 0.001)
        assertEquals(113.0, result.totalAmount, 0.001)
    }

    @Test
    fun testDiscountedTaxCalculation() {
        val result = TaxCalculator.calculateDiscountedTax(100.0, 20.0, 10.0, taxBeforeDiscount = false)
        assertEquals(20.0, result.discountAmount, 0.001)
        assertEquals(80.0, result.discountedPreTax, 0.001)
        assertEquals(8.0, result.taxAmount, 0.001)
        assertEquals(88.0, result.finalTotal, 0.001)
    }

    @Test
    fun testTipAndSplitCalculation() {
        val result = TaxCalculator.calculateTipAndSplit(100.0, 10.0, 15.0, splitCount = 2, tipOnPostTax = false)
        assertEquals(10.0, result.taxAmount, 0.001)
        assertEquals(15.0, result.tipAmount, 0.001)
        assertEquals(125.0, result.grandTotal, 0.001)
        assertEquals(62.5, result.perPersonAmount, 0.001)
    }
}
