package salestaxcalculator.example.bcsalestax.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.net.HttpURLConnection
import java.net.URL

interface ZipTaxLookupProvider {
    suspend fun lookupZip(zip5: String): ZipTaxLookupResult?
}

class OfflineOnlyZipTaxProvider : ZipTaxLookupProvider {
    override suspend fun lookupZip(zip5: String): ZipTaxLookupResult? =
        UsZipTaxLookup.lookupOffline(zip5)
}

class HybridUsZipTaxService : ZipTaxLookupProvider {

    @Serializable
    private data class ApiJurisdiction(
        val name: String = "",
        val type: String = "",
        @SerialName("rate_pct") val ratePct: String = "0.0"
    )

    @Serializable
    private data class ApiResponse(
        val jurisdictions: List<ApiJurisdiction> = emptyList(),
        @SerialName("combined_rate_pct") val combinedRatePct: String = "0.0"
    )

    private val json = Json { ignoreUnknownKeys = true }

    override suspend fun lookupZip(zip5: String): ZipTaxLookupResult? {
        val clean = zip5.trim()
        if (!UsZipTaxLookup.isValidZip5(clean)) return null

        val liveResult = withContext(Dispatchers.IO) {
            fetchFromOpenSalesTax(clean)
        }
        return liveResult ?: UsZipTaxLookup.lookupOffline(clean)
    }

    private fun fetchFromOpenSalesTax(zip5: String): ZipTaxLookupResult? {
        return runCatching {
            val conn = (URL("https://api.opensalestax.org/v1/rates?zip5=$zip5").openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 3500
                readTimeout = 3500
                setRequestProperty("Accept", "application/json")
            }
            try {
                if (conn.responseCode != 200) return null
                val body = conn.inputStream.bufferedReader().use { it.readText() }
                val parsed = json.decodeFromString<ApiResponse>(body)
                val combined = parsed.combinedRatePct.toDoubleOrNull() ?: return null
                val jurisdictions = parsed.jurisdictions.map {
                    TaxJurisdiction(
                        name = it.name,
                        type = it.type,
                        ratePct = ((it.ratePct.toDoubleOrNull() ?: 0.0) * 1000.0).toInt() / 1000.0
                    )
                }
                val stateJur = jurisdictions.firstOrNull { it.type.equals("state", ignoreCase = true) }
                val stateMatch = usStates.firstOrNull { it.name.equals(stateJur?.name, ignoreCase = true) }
                val stateCode = stateMatch?.code
                    ?: UsZipTaxLookup.lookupOffline(zip5)?.stateCode
                    ?: "US"

                val cityOrCounty = jurisdictions.firstOrNull { it.type.equals("city", ignoreCase = true) }
                    ?: jurisdictions.firstOrNull { it.type.equals("county", ignoreCase = true) }
                val locationLabel = if (cityOrCounty != null) {
                    "${cityOrCounty.name}, $stateCode"
                } else {
                    "${stateMatch?.name ?: stateCode} ($zip5)"
                }

                ZipTaxLookupResult(
                    zip5 = zip5,
                    stateCode = stateCode,
                    locationLabel = locationLabel,
                    combinedRate = ((combined * 1000.0).toInt()) / 1000.0,
                    jurisdictions = jurisdictions,
                    source = "Live OpenSalesTax"
                )
            } finally {
                conn.disconnect()
            }
        }.getOrNull()
    }
}
