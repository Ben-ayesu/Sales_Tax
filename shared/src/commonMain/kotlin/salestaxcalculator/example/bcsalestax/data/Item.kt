package salestaxcalculator.example.bcsalestax.data

import kotlinx.serialization.Serializable

@Serializable
data class Item(
    val id: Int,
    val preTaxPrice: Double,
    val taxRate: Double,
    val name: String = "",
    val quantity: Int = 1,
    val isTaxExempt: Boolean = false,
    val regionLabel: String = ""
) {
    val effectiveTaxRate: Double
        get() = if (isTaxExempt) 0.0 else taxRate

    val totalPreTax: Double
        get() = preTaxPrice * quantity

    val totalTax: Double
        get() = totalPreTax * (effectiveTaxRate / 100.0)

    val totalWithTax: Double
        get() = totalPreTax + totalTax
}
