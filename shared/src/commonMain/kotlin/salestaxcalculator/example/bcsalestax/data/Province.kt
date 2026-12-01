package salestaxcalculator.example.bcsalestax.data

import kotlinx.serialization.Serializable

@Serializable
data class Province(
    val name: String,
    val pst: Double,
    val hst: Double,
    val gst: Double = if (hst == 0.0) 5.0 else 0.0,
    val code: String = ""
) {
    val totalTaxRate: Double
        get() = gst + pst + hst

    val breakdownLabel: String
        get() = when {
            hst > 0.0 -> "${formatPct(hst)}% HST"
            pst > 0.0 -> "${formatPct(gst)}% GST + ${formatPct(pst)}% ${if (code == "QC") "QST" else "PST"}"
            else -> "${formatPct(gst)}% GST"
        }

    override fun toString() = name
}

private fun formatPct(value: Double): String {
    return if (value % 1.0 == 0.0) value.toInt().toString() else value.toString()
}

val provinces = listOf(
    Province("Alberta", pst = 0.0, hst = 0.0, code = "AB"),
    Province("British Columbia", pst = 7.0, hst = 0.0, code = "BC"),
    Province("Manitoba", pst = 7.0, hst = 0.0, code = "MB"),
    Province("New Brunswick", pst = 0.0, hst = 15.0, code = "NB"),
    Province("Newfoundland and Labrador", pst = 0.0, hst = 15.0, code = "NL"),
    Province("Northwest Territories", pst = 0.0, hst = 0.0, code = "NT"),
    Province("Nova Scotia", pst = 0.0, hst = 14.0, code = "NS"),
    Province("Nunavut", pst = 0.0, hst = 0.0, code = "NU"),
    Province("Ontario", pst = 0.0, hst = 13.0, code = "ON"),
    Province("Prince Edward Island", pst = 0.0, hst = 15.0, code = "PE"),
    Province("Quebec", pst = 9.975, hst = 0.0, code = "QC"),
    Province("Saskatchewan", pst = 6.0, hst = 0.0, code = "SK"),
    Province("Yukon", pst = 0.0, hst = 0.0, code = "YT")
)
