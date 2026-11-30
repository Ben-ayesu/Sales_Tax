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
}
