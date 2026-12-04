package salestaxcalculator.example.bcsalestax.domain

object PriceTagParser {

    // Matches currency and price-tag patterns like $29.99, $1,299.00, 19.95, 8.50
    private val priceRegex = Regex("""(?:\$\s*)?(\d{1,3}(?:,\d{3})*|\d{1,5})\.(\d{2})\b|\$\s*(\d{1,5})\b""")

    fun extractCandidatePrices(rawText: String): List<Double> {
        if (rawText.isBlank()) return emptyList()
        val found = LinkedHashSet<Double>()
        for (match in priceRegex.findAll(rawText)) {
            val wholeWithDecimals = match.groupValues[1]
            val cents = match.groupValues[2]
            val dollarWholeOnly = match.groupValues[3]

            val parsed = if (wholeWithDecimals.isNotEmpty()) {
                "${wholeWithDecimals.replace(",", "")}.$cents".toDoubleOrNull()
            } else {
                dollarWholeOnly.replace(",", "").toDoubleOrNull()
            }

            if (parsed != null && parsed in 0.01..99999.99) {
                found.add(parsed)
            }
        }
        return found.toList().take(6)
    }
}
