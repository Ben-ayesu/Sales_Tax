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
        if (budget <= 0.0) return 0.0
        val safeRate = taxRate.coerceAtLeast(0.0)
        val taxMultiplier = 1 + (safeRate / 100.0)
        return budget / taxMultiplier
    }

    fun calculateMaxItemTax(maxItemAmount: Double, taxRate: Double): Double {
        if (maxItemAmount <= 0.0) return 0.0
        return maxItemAmount * (taxRate.coerceAtLeast(0.0) / 100.0)
    }

    data class ProvincialBudgetResult(
        val maxItemAmount: Double,
        val gstAmount: Double,
        val pstAmount: Double,
        val hstAmount: Double,
        val totalTaxAmount: Double
    )

    fun calculateProvincialBudget(budget: Double, province: Province): ProvincialBudgetResult {
        if (budget <= 0.0) {
            return ProvincialBudgetResult(0.0, 0.0, 0.0, 0.0, 0.0)
        }
        val maxItem = calculateMaxItemAmount(budget, province.totalTaxRate)
        val gst = maxItem * (province.gst / 100.0)
        val pst = maxItem * (province.pst / 100.0)
        val hst = maxItem * (province.hst / 100.0)
        return ProvincialBudgetResult(
            maxItemAmount = maxItem,
            gstAmount = gst,
            pstAmount = pst,
            hstAmount = hst,
            totalTaxAmount = gst + pst + hst
        )
    }

    data class StateBudgetResult(
        val taxRate: Double,
        val maxItemAmount: Double,
        val taxAmount: Double
    )

    fun calculateStateBudget(budget: Double, state: USState): StateBudgetResult {
        val maxItem = calculateMaxItemAmount(budget, state.taxRate)
        val tax = calculateMaxItemTax(maxItem, state.taxRate)
        return StateBudgetResult(
            taxRate = state.taxRate,
            maxItemAmount = maxItem,
            taxAmount = tax
        )
    }

    data class ReverseTaxResult(
        val preTaxAmount: Double,
        val taxAmount: Double,
        val totalAmount: Double
    )

    fun calculateReverseTax(totalWithTax: Double, taxRate: Double): ReverseTaxResult {
        if (totalWithTax <= 0.0) return ReverseTaxResult(0.0, 0.0, 0.0)
        val preTax = calculateMaxItemAmount(totalWithTax, taxRate)
        val tax = totalWithTax - preTax
        return ReverseTaxResult(
            preTaxAmount = preTax,
            taxAmount = tax,
            totalAmount = totalWithTax
        )
    }

    data class DiscountTaxResult(
        val originalPrice: Double,
        val discountAmount: Double,
        val discountedPreTax: Double,
        val taxAmount: Double,
        val finalTotal: Double
    )

    fun calculateDiscountedTax(
        price: Double,
        discountPercent: Double,
        taxRate: Double,
        taxBeforeDiscount: Boolean = false
    ): DiscountTaxResult {
        if (price <= 0.0) return DiscountTaxResult(0.0, 0.0, 0.0, 0.0, 0.0)
        val clampedDiscount = discountPercent.coerceIn(0.0, 100.0)
        val discountAmount = price * (clampedDiscount / 100.0)
        val discountedPreTax = (price - discountAmount).coerceAtLeast(0.0)
        val taxableBase = if (taxBeforeDiscount) price else discountedPreTax
        val taxAmount = calculateTotalTax(taxableBase, taxRate.coerceAtLeast(0.0))
        return DiscountTaxResult(
            originalPrice = price,
            discountAmount = discountAmount,
            discountedPreTax = discountedPreTax,
            taxAmount = taxAmount,
            finalTotal = discountedPreTax + taxAmount
        )
    }

    data class TipSplitResult(
        val subtotal: Double,
        val taxAmount: Double,
        val tipAmount: Double,
        val grandTotal: Double,
        val perPersonAmount: Double
    )

    fun calculateTipAndSplit(
        subtotal: Double,
        taxRate: Double,
        tipPercent: Double,
        splitCount: Int = 1,
        tipOnPostTax: Boolean = false
    ): TipSplitResult {
        if (subtotal <= 0.0) return TipSplitResult(0.0, 0.0, 0.0, 0.0, 0.0)
        val taxAmount = calculateTotalTax(subtotal, taxRate.coerceAtLeast(0.0))
        val tipBase = if (tipOnPostTax) subtotal + taxAmount else subtotal
        val tipAmount = tipBase * (tipPercent.coerceAtLeast(0.0) / 100.0)
        val grandTotal = subtotal + taxAmount + tipAmount
        val safeSplit = splitCount.coerceAtLeast(1)
        return TipSplitResult(
            subtotal = subtotal,
            taxAmount = taxAmount,
            tipAmount = tipAmount,
            grandTotal = grandTotal,
            perPersonAmount = grandTotal / safeSplit
        )
    }
}
