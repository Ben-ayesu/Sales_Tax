package salestaxcalculator.example.bcsalestax.domain

import kotlinx.serialization.Serializable
import salestaxcalculator.example.bcsalestax.data.Province
import salestaxcalculator.example.bcsalestax.data.USState

@Serializable
data class ComparisonRegion(
    val id: String,
    val name: String,
    val code: String,
    val countryFlag: String,
    val taxRate: Double,
    val subtitle: String
)

data class RegionComparisonRow(
    val region: ComparisonRegion,
    val preTaxAmount: Double,
    val taxAmount: Double,
    val totalAmount: Double,
    val extraOverLowest: Double,
    val isLowest: Boolean
)

object TaxCalculator {
    fun calculateTotalTax(amount: Double, taxRate: Double): Double {
        return (taxRate.coerceAtLeast(0.0) / 100.0) * amount.coerceAtLeast(0.0)
    }

    fun calculateTotalAmount(amount: Double, taxAmount: Double): Double {
        return amount.coerceAtLeast(0.0) + taxAmount.coerceAtLeast(0.0)
    }

    data class ProvincialTaxResult(
        val gstAmount: Double,
        val pstAmount: Double,
        val hstAmount: Double,
        val totalAmount: Double
    )

    fun calculateProvincialTaxes(amount: Double, province: Province): ProvincialTaxResult {
        val safe = amount.coerceAtLeast(0.0)
        val gst = safe * (province.gst / 100.0)
        val pst = safe * (province.pst / 100.0)
        val hst = safe * (province.hst / 100.0)
        val total = safe + gst + pst + hst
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
        val safe = amount.coerceAtLeast(0.0)
        val taxAmount = safe * (state.taxRate / 100.0)
        val total = safe + taxAmount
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

    data class CompleteReceiptBreakdown(
        val originalInput: Double,
        val preDiscountBase: Double,
        val discountAmount: Double,
        val netSubtotal: Double,
        val gstAmount: Double,
        val pstAmount: Double,
        val hstAmount: Double,
        val totalTaxAmount: Double,
        val tipAmount: Double,
        val grandTotal: Double,
        val perPersonTotal: Double,
        val splitCount: Int
    )

    fun calculateCompleteBreakdown(
        rawAmount: Double,
        effectiveTaxRate: Double,
        province: Province? = null,
        isTaxIncluded: Boolean = false,
        discountEnabled: Boolean = false,
        discountPercent: Double = 0.0,
        taxBeforeDiscount: Boolean = false,
        tipEnabled: Boolean = false,
        tipPercent: Double = 0.0,
        tipOnPostTax: Boolean = false,
        splitCount: Int = 1
    ): CompleteReceiptBreakdown {
        val safeSplit = splitCount.coerceAtLeast(1)
        if (rawAmount <= 0.0) {
            return CompleteReceiptBreakdown(0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, safeSplit)
        }

        val safeRate = effectiveTaxRate.coerceAtLeast(0.0)

        if (isTaxIncluded) {
            // Input already includes tax: extract base and tax, then optionally add tip & split
            val reverse = calculateReverseTax(rawAmount, safeRate)
            val base = reverse.preTaxAmount
            val gst = if (province != null) base * (province.gst / 100.0) else 0.0
            val pst = if (province != null) base * (province.pst / 100.0) else 0.0
            val hst = if (province != null) base * (province.hst / 100.0) else 0.0
            val totalTax = reverse.taxAmount
            val tipBase = if (tipOnPostTax) rawAmount else base
            val tip = if (tipEnabled) tipBase * (tipPercent.coerceAtLeast(0.0) / 100.0) else 0.0
            val grand = rawAmount + tip
            return CompleteReceiptBreakdown(
                originalInput = rawAmount,
                preDiscountBase = base,
                discountAmount = 0.0,
                netSubtotal = base,
                gstAmount = gst,
                pstAmount = pst,
                hstAmount = hst,
                totalTaxAmount = totalTax,
                tipAmount = tip,
                grandTotal = grand,
                perPersonTotal = grand / safeSplit,
                splitCount = safeSplit
            )
        }

        val clampedDisc = if (discountEnabled) discountPercent.coerceIn(0.0, 100.0) else 0.0
        val discountAmt = rawAmount * (clampedDisc / 100.0)
        val netSub = (rawAmount - discountAmt).coerceAtLeast(0.0)
        val taxableAmount = if (discountEnabled && taxBeforeDiscount) rawAmount else netSub

        val gst = if (province != null) taxableAmount * (province.gst / 100.0) else 0.0
        val pst = if (province != null) taxableAmount * (province.pst / 100.0) else 0.0
        val hst = if (province != null) taxableAmount * (province.hst / 100.0) else 0.0
        val totalTax = if (province != null) (gst + pst + hst) else calculateTotalTax(taxableAmount, safeRate)

        val postTaxSub = netSub + totalTax
        val tipBase = if (tipOnPostTax) postTaxSub else netSub
        val tip = if (tipEnabled) tipBase * (tipPercent.coerceAtLeast(0.0) / 100.0) else 0.0
        val grand = postTaxSub + tip

        return CompleteReceiptBreakdown(
            originalInput = rawAmount,
            preDiscountBase = rawAmount,
            discountAmount = discountAmt,
            netSubtotal = netSub,
            gstAmount = gst,
            pstAmount = pst,
            hstAmount = hst,
            totalTaxAmount = totalTax,
            tipAmount = tip,
            grandTotal = grand,
            perPersonTotal = grand / safeSplit,
            splitCount = safeSplit
        )
    }

    fun compareRegions(amount: Double, regions: List<ComparisonRegion>): List<RegionComparisonRow> {
        val safeAmount = amount.coerceAtLeast(0.0)
        if (regions.isEmpty()) return emptyList()
        val totals = regions.map { region ->
            val tax = calculateTotalTax(safeAmount, region.taxRate)
            Triple(region, tax, safeAmount + tax)
        }
        val minTotal = totals.minOf { it.third }
        return totals
            .sortedBy { it.third }
            .map { (region, tax, total) ->
                RegionComparisonRow(
                    region = region,
                    preTaxAmount = safeAmount,
                    taxAmount = tax,
                    totalAmount = total,
                    extraOverLowest = (total - minTotal).coerceAtLeast(0.0),
                    isLowest = kotlin.math.abs(total - minTotal) < 0.0001
                )
            }
    }
}
