package salestaxcalculator.example.bcsalestax.domain

import salestaxcalculator.example.bcsalestax.data.Province
import salestaxcalculator.example.bcsalestax.data.USState

object TaxCalculator {
    fun calculateTotalTax(amount: Double, taxRate: Double): Double {
        return (taxRate / 100.0) * amount
    }

    fun calculateTotalAmount(amount: Double, taxAmount: Double): Double {
        return amount + taxAmount
    }

    data class ProvincialTaxResult(
        val gstAmount: Double,
        val pstAmount: Double,
        val hstAmount: Double,
        val totalAmount: Double
    )

    fun calculateProvincialTaxes(amount: Double, province: Province): ProvincialTaxResult {
        val gst = amount * (province.gst / 100.0)
        val pst = amount * (province.pst / 100.0)
        val hst = amount * (province.hst / 100.0)
        val total = amount + gst + pst + hst
        return ProvincialTaxResult(
            gstAmount = gst,
            pstAmount = pst,
            hstAmount = hst,
            totalAmount = total
        )
    }

    data class StateTaxResult(
        val taxRate: Double,
        val taxAmount: Double,
        val totalAmount: Double
    )

    fun calculateStateTaxes(amount: Double, state: USState): StateTaxResult {
        val taxAmount = amount * (state.taxRate / 100.0)
        val total = amount + taxAmount
        return StateTaxResult(
            taxRate = state.taxRate,
            taxAmount = taxAmount,
            totalAmount = total
        )
    }

    fun calculateMaxItemAmount(budget: Double, taxRate: Double): Double {
        val taxMultiplier = 1 + (taxRate / 100.0)
        return budget / taxMultiplier
    }

    fun calculateMaxItemTax(maxItemAmount: Double, taxRate: Double): Double {
        return maxItemAmount * (taxRate / 100.0)
    }
}
