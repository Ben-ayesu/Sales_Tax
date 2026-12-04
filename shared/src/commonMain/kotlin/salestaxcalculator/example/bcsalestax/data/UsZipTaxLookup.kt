package salestaxcalculator.example.bcsalestax.data

import kotlinx.serialization.Serializable

@Serializable
data class TaxJurisdiction(
    val name: String,
    val type: String,
    val ratePct: Double
)

@Serializable
data class ZipTaxLookupResult(
    val zip5: String,
    val stateCode: String,
    val locationLabel: String,
    val combinedRate: Double,
    val jurisdictions: List<TaxJurisdiction>,
    val source: String
)

object UsZipTaxLookup {

    private data class MetroZipEntry(
        val prefix: String,
        val city: String,
        val stateCode: String,
        val combinedRate: Double
    )

    // High-accuracy offline lookup for major US cities & 3/5-digit ZIP prefixes
    private val metroOverrides = listOf(
        MetroZipEntry("90210", "Beverly Hills", "CA", 10.50),
        MetroZipEntry("90401", "Santa Monica", "CA", 10.25),
        MetroZipEntry("900", "Los Angeles", "CA", 9.50),
        MetroZipEntry("902", "Los Angeles County", "CA", 9.50),
        MetroZipEntry("941", "San Francisco", "CA", 8.625),
        MetroZipEntry("946", "Oakland", "CA", 10.25),
        MetroZipEntry("951", "San Jose", "CA", 9.375),
        MetroZipEntry("921", "San Diego", "CA", 7.75),
        MetroZipEntry("958", "Sacramento", "CA", 8.75),
        MetroZipEntry("100", "New York City", "NY", 8.875),
        MetroZipEntry("101", "New York City", "NY", 8.875),
        MetroZipEntry("102", "New York City", "NY", 8.875),
        MetroZipEntry("103", "Staten Island", "NY", 8.875),
        MetroZipEntry("104", "Bronx", "NY", 8.875),
        MetroZipEntry("111", "Queens", "NY", 8.875),
        MetroZipEntry("112", "Brooklyn", "NY", 8.875),
        MetroZipEntry("113", "Queens", "NY", 8.875),
        MetroZipEntry("114", "Queens", "NY", 8.875),
        MetroZipEntry("981", "Seattle", "WA", 10.35),
        MetroZipEntry("980", "Bellevue / King County", "WA", 10.20),
        MetroZipEntry("972", "Portland", "OR", 0.00),
        MetroZipEntry("606", "Chicago", "IL", 10.25),
        MetroZipEntry("770", "Houston", "TX", 8.25),
        MetroZipEntry("752", "Dallas", "TX", 8.25),
        MetroZipEntry("787", "Austin", "TX", 8.25),
        MetroZipEntry("782", "San Antonio", "TX", 8.25),
        MetroZipEntry("331", "Miami", "FL", 7.00),
        MetroZipEntry("328", "Orlando", "FL", 6.50),
        MetroZipEntry("336", "Tampa", "FL", 7.50),
        MetroZipEntry("891", "Las Vegas", "NV", 8.375),
        MetroZipEntry("850", "Phoenix", "AZ", 8.60),
        MetroZipEntry("802", "Denver", "CO", 8.81),
        MetroZipEntry("303", "Atlanta", "GA", 8.90),
        MetroZipEntry("191", "Philadelphia", "PA", 8.00),
        MetroZipEntry("152", "Pittsburgh", "PA", 7.00),
        MetroZipEntry("021", "Boston", "MA", 6.25),
        MetroZipEntry("200", "Washington", "DC", 6.00),
        MetroZipEntry("554", "Minneapolis", "MN", 9.025),
        MetroZipEntry("482", "Detroit", "MI", 6.00),
        MetroZipEntry("372", "Nashville", "TN", 9.25),
        MetroZipEntry("381", "Memphis", "TN", 9.75),
        MetroZipEntry("701", "New Orleans", "LA", 9.45),
        MetroZipEntry("282", "Charlotte", "NC", 7.25),
        MetroZipEntry("276", "Raleigh", "NC", 7.25),
        MetroZipEntry("432", "Columbus", "OH", 7.50),
        MetroZipEntry("441", "Cleveland", "OH", 8.00),
        MetroZipEntry("641", "Kansas City", "MO", 8.985),
        MetroZipEntry("631", "St. Louis", "MO", 9.679),
        MetroZipEntry("841", "Salt Lake City", "UT", 7.75),
        MetroZipEntry("968", "Honolulu", "HI", 4.50),
        MetroZipEntry("995", "Anchorage", "AK", 0.00)
    )

    fun isValidZip5(zip: String): Boolean = zip.length == 5 && zip.all { it.isDigit() }

    fun lookupOffline(zip5: String): ZipTaxLookupResult? {
        val clean = zip5.trim()
        if (!isValidZip5(clean)) return null

        val exactOrMetro = metroOverrides.firstOrNull { clean.startsWith(it.prefix) }
        if (exactOrMetro != null) {
            val state = usStates.firstOrNull { it.code == exactOrMetro.stateCode }
            val stateRate = state?.taxRate ?: 0.0
            val localRate = ((exactOrMetro.combinedRate - stateRate).coerceAtLeast(0.0) * 1000.0).toInt() / 1000.0
            val jurisdictions = buildList {
                add(TaxJurisdiction(state?.name ?: exactOrMetro.stateCode, "state", stateRate))
                if (localRate > 0.0) {
                    add(TaxJurisdiction("${exactOrMetro.city} Local", "local", localRate))
                }
            }
            return ZipTaxLookupResult(
                zip5 = clean,
                stateCode = exactOrMetro.stateCode,
                locationLabel = "${exactOrMetro.city}, ${exactOrMetro.stateCode}",
                combinedRate = exactOrMetro.combinedRate,
                jurisdictions = jurisdictions,
                source = "Offline Dataset"
            )
        }

        val prefix3 = clean.substring(0, 3).toIntOrNull() ?: return null
        val stateCode = mapZipPrefixToStateCode(prefix3) ?: return null
        val state = usStates.firstOrNull { it.code == stateCode } ?: return null
        val combined = state.avgCombinedRate
        val jurisdictions = buildList {
            add(TaxJurisdiction(state.name, "state", state.taxRate))
            if (state.avgLocalRate > 0.0) {
                add(TaxJurisdiction("${state.code} Avg Local", "local", state.avgLocalRate))
            }
        }
        return ZipTaxLookupResult(
            zip5 = clean,
            stateCode = state.code,
            locationLabel = "${state.name} ($clean)",
            combinedRate = combined,
            jurisdictions = jurisdictions,
            source = "Offline Dataset"
        )
    }

    private fun mapZipPrefixToStateCode(p: Int): String? = when (p) {
        in 10..27 -> "MA"
        in 28..29 -> "RI"
        in 30..38 -> "NH"
        in 39..49 -> "ME"
        in 50..59 -> "VT"
        in 60..69 -> "CT"
        in 70..89 -> "NJ"
        in 100..149 -> "NY"
        in 150..196 -> "PA"
        in 197..199 -> "DE"
        in 200..205 -> "DC"
        in 206..219 -> "MD"
        in 220..246 -> "VA"
        in 247..268 -> "WV"
        in 270..289 -> "NC"
        in 290..299 -> "SC"
        in 300..319, 398, 399 -> "GA"
        in 320..349 -> "FL"
        in 350..369 -> "AL"
        in 370..385 -> "TN"
        in 386..397 -> "MS"
        in 400..427 -> "KY"
        in 430..459 -> "OH"
        in 460..479 -> "IN"
        in 480..499 -> "MI"
        in 500..528 -> "IA"
        in 530..549 -> "WI"
        in 550..567 -> "MN"
        in 570..577 -> "SD"
        in 580..588 -> "ND"
        in 590..599 -> "MT"
        in 600..629 -> "IL"
        in 630..658 -> "MO"
        in 660..679 -> "KS"
        in 680..693 -> "NE"
        in 700..714 -> "LA"
        in 716..729 -> "AR"
        in 730..749 -> "OK"
        in 750..799, 885 -> "TX"
        in 800..816 -> "CO"
        in 820..831 -> "WY"
        in 832..838 -> "ID"
        in 840..847 -> "UT"
        in 850..865 -> "AZ"
        in 870..884 -> "NM"
        in 889..898 -> "NV"
        in 900..961 -> "CA"
        in 967..968 -> "HI"
        in 970..979 -> "OR"
        in 980..994 -> "WA"
        in 995..999 -> "AK"
        else -> null
    }
}
