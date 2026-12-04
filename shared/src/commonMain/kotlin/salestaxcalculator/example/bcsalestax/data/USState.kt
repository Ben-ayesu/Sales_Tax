package salestaxcalculator.example.bcsalestax.data

import kotlinx.serialization.Serializable

@Serializable
data class USState(
    val name: String,
    val taxRate: Double,
    val code: String = "",
    val avgLocalRate: Double = 0.0
) {
    val avgCombinedRate: Double
        get() = ((taxRate + avgLocalRate) * 1000.0).toInt() / 1000.0

    override fun toString() = "$name - Tax Rate: $taxRate%"
}

val usStates = listOf(
    USState("Alabama", 4.0, "AL", 5.29),
    USState("Alaska", 0.0, "AK", 1.82),
    USState("Arizona", 5.6, "AZ", 2.78),
    USState("Arkansas", 6.5, "AR", 2.95),
    USState("California", 7.25, "CA", 1.60),
    USState("Colorado", 2.9, "CO", 4.91),
    USState("Connecticut", 6.35, "CT", 0.0),
    USState("Delaware", 0.0, "DE", 0.0),
    USState("District of Columbia", 6.0, "DC", 0.0),
    USState("Florida", 6.0, "FL", 1.00),
    USState("Georgia", 4.0, "GA", 3.38),
    USState("Hawaii", 4.0, "HI", 0.50),
    USState("Idaho", 6.0, "ID", 0.03),
    USState("Illinois", 6.25, "IL", 2.61),
    USState("Indiana", 7.0, "IN", 0.0),
    USState("Iowa", 6.0, "IA", 0.94),
    USState("Kansas", 6.5, "KS", 2.15),
    USState("Kentucky", 6.0, "KY", 0.0),
    USState("Louisiana", 4.45, "LA", 5.11),
    USState("Maine", 5.5, "ME", 0.0),
    USState("Maryland", 6.0, "MD", 0.0),
    USState("Massachusetts", 6.25, "MA", 0.0),
    USState("Michigan", 6.0, "MI", 0.0),
    USState("Minnesota", 6.875, "MN", 1.16),
    USState("Mississippi", 7.0, "MS", 0.06),
    USState("Missouri", 4.225, "MO", 4.16),
    USState("Montana", 0.0, "MT", 0.0),
    USState("Nebraska", 5.5, "NE", 1.47),
    USState("Nevada", 6.85, "NV", 1.39),
    USState("New Hampshire", 0.0, "NH", 0.0),
    USState("New Jersey", 6.625, "NJ", 0.0),
    USState("New Mexico", 5.125, "NM", 2.50),
    USState("New York", 4.0, "NY", 4.53),
    USState("North Carolina", 4.75, "NC", 2.25),
    USState("North Dakota", 5.0, "ND", 2.04),
    USState("Ohio", 5.75, "OH", 1.49),
    USState("Oklahoma", 4.5, "OK", 4.50),
    USState("Oregon", 0.0, "OR", 0.0),
    USState("Pennsylvania", 6.0, "PA", 0.34),
    USState("Rhode Island", 7.0, "RI", 0.0),
    USState("South Carolina", 6.0, "SC", 1.50),
    USState("South Dakota", 4.5, "SD", 1.91),
    USState("Tennessee", 7.0, "TN", 2.55),
    USState("Texas", 6.25, "TX", 1.95),
    USState("Utah", 4.7, "UT", 2.55),
    USState("Vermont", 6.0, "VT", 0.36),
    USState("Virginia", 5.3, "VA", 0.47),
    USState("Washington", 6.5, "WA", 2.88),
    USState("West Virginia", 6.0, "WV", 0.57),
    USState("Wisconsin", 5.0, "WI", 0.70),
    USState("Wyoming", 4.0, "WY", 1.44)
)
