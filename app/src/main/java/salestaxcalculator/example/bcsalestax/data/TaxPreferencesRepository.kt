package salestaxcalculator.example.bcsalestax.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import salestaxcalculator.example.bcsalestax.widget.WidgetUpdater

val Context.taxDataStore: DataStore<Preferences> by preferencesDataStore(name = "sales_tax_prefs")

@Serializable
data class PersistedUserData(
    val selectedMode: String = "🇨🇦 Canada",
    val selectedProvinceName: String = "British Columbia",
    val selectedStateName: String = "California",
    val customTaxRate: String = "12",
    val usZipCode: String = "",
    val customUsLocalOverride: String = "",
    val favoriteRegionIds: Set<String> = setOf(
        "CA:British Columbia",
        "CA:Alberta",
        "CA:Ontario",
        "US:California",
        "US:Washington"
    ),
    val comparedRegionIds: List<String> = listOf(
        "CA:British Columbia",
        "CA:Alberta",
        "CA:Ontario",
        "US:Washington",
        "US:Oregon"
    ),
    val cartItems: List<Item> = emptyList(),
    val cachedZipResults: Map<String, ZipTaxLookupResult> = emptyMap(),
    val darkModeOverride: Boolean? = null,
    val compareRegionAId: String = "CA:British Columbia",
    val compareRegionBId: String = "CA:Alberta"
)

interface UserPreferencesStore {
    val dataFlow: Flow<PersistedUserData>
    suspend fun updateData(transform: (PersistedUserData) -> PersistedUserData)
}

class InMemoryUserPreferencesStore(
    initial: PersistedUserData = PersistedUserData()
) : UserPreferencesStore {
    private val state = MutableStateFlow(initial)
    override val dataFlow: Flow<PersistedUserData> = state
    override suspend fun updateData(transform: (PersistedUserData) -> PersistedUserData) {
        state.update(transform)
    }
}

class DataStoreUserPreferencesStore(
    private val appContext: Context
) : UserPreferencesStore {

    companion object {
        private val PAYLOAD_KEY = stringPreferencesKey("persisted_user_data_v1")
        val json = Json {
            ignoreUnknownKeys = true
            encodeDefaults = true
        }

        suspend fun readSnapshot(context: Context): PersistedUserData {
            val prefs = context.taxDataStore.data.first()
            val raw = prefs[PAYLOAD_KEY] ?: return PersistedUserData()
            return runCatching { json.decodeFromString<PersistedUserData>(raw) }
                .getOrDefault(PersistedUserData())
        }
    }

    override val dataFlow: Flow<PersistedUserData> = appContext.taxDataStore.data.map { prefs ->
        val raw = prefs[PAYLOAD_KEY] ?: return@map PersistedUserData()
        runCatching { json.decodeFromString<PersistedUserData>(raw) }
            .getOrDefault(PersistedUserData())
    }

    override suspend fun updateData(transform: (PersistedUserData) -> PersistedUserData) {
        appContext.taxDataStore.edit { prefs ->
            val current = prefs[PAYLOAD_KEY]?.let {
                runCatching { json.decodeFromString<PersistedUserData>(it) }.getOrNull()
            } ?: PersistedUserData()
            val updated = transform(current)
            prefs[PAYLOAD_KEY] = json.encodeToString(updated)
        }
        WidgetUpdater.notifyChanged(appContext)
    }
}
