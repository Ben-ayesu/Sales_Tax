package salestaxcalculator.example.bcsalestax.ui.screens

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import salestaxcalculator.example.bcsalestax.data.InMemoryUserPreferencesStore
import salestaxcalculator.example.bcsalestax.data.UserPreferencesStore
import salestaxcalculator.example.bcsalestax.data.provinces
import salestaxcalculator.example.bcsalestax.data.usStates
import salestaxcalculator.example.bcsalestax.domain.ComparisonRegion
import salestaxcalculator.example.bcsalestax.domain.RegionComparisonRow
import salestaxcalculator.example.bcsalestax.domain.TaxCalculator

data class ComparePreset(
    val id: String,
    val label: String,
    val regionIds: List<String>
)

data class CompareUiState(
    val amountInput: String = "100",
    val selectedRegionIds: List<String> = emptyList(),
    val rows: List<RegionComparisonRow> = emptyList()
) {
    val lowestRow: RegionComparisonRow?
        get() = rows.firstOrNull()

    val maxSavings: Double
        get() = if (rows.size >= 2) (rows.last().totalAmount - rows.first().totalAmount).coerceAtLeast(0.0) else 0.0
}

class CompareViewModel(
    private val preferencesStore: UserPreferencesStore = InMemoryUserPreferencesStore(),
    private val mainDispatcher: CoroutineDispatcher = Dispatchers.Unconfined
) : ViewModel() {

    val presets: List<ComparePreset> = listOf(
        ComparePreset(
            id = "cross_border",
            label = "🌎 Popular",
            regionIds = listOf(
                "CA:British Columbia",
                "CA:Alberta",
                "CA:Ontario",
                "US:Washington",
                "US:Oregon"
            )
        ),
        ComparePreset(
            id = "canada",
            label = "🇨🇦 Canada",
            regionIds = listOf(
                "CA:Alberta",
                "CA:British Columbia",
                "CA:Ontario",
                "CA:Nova Scotia",
                "CA:Quebec"
            )
        ),
        ComparePreset(
            id = "usa",
            label = "🇺🇸 USA",
            regionIds = listOf(
                "US:Oregon",
                "US:New York",
                "US:Texas",
                "US:Washington",
                "US:California"
            )
        )
    )

    val allAvailableRegions: List<ComparisonRegion> = buildList {
        provinces.forEach { p ->
            add(
                ComparisonRegion(
                    id = "CA:${p.name}",
                    name = p.name,
                    code = p.code,
                    countryFlag = "🇨🇦",
                    taxRate = p.totalTaxRate,
                    subtitle = p.breakdownLabel
                )
            )
        }
        usStates.forEach { s ->
            val sub = if (s.avgLocalRate > 0.0) {
                "${s.taxRate}% state (~${s.avgCombinedRate}% w/ avg local)"
            } else {
                "${s.taxRate}% state tax"
            }
            add(
                ComparisonRegion(
                    id = "US:${s.name}",
                    name = s.name,
                    code = s.code,
                    countryFlag = "🇺🇸",
                    taxRate = s.taxRate,
                    subtitle = sub
                )
            )
        }
    }

    private val _uiState = MutableStateFlow(recalculate(CompareUiState()))
    val uiState: StateFlow<CompareUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch(mainDispatcher) {
            preferencesStore.dataFlow.collect { persisted ->
                _uiState.update { current ->
                    recalculate(current.copy(selectedRegionIds = persisted.comparedRegionIds))
                }
            }
        }
    }

    fun onAmountChanged(value: String) {
        _uiState.update { recalculate(it.copy(amountInput = value)) }
    }

    fun applyPreset(preset: ComparePreset) {
        _uiState.update { recalculate(it.copy(selectedRegionIds = preset.regionIds)) }
        viewModelScope.launch(mainDispatcher) {
            preferencesStore.updateData { it.copy(comparedRegionIds = preset.regionIds) }
        }
    }

    fun toggleRegionInComparison(regionId: String) {
        val current = _uiState.value.selectedRegionIds
        val updated = if (regionId in current) {
            if (current.size <= 2) current else current - regionId
        } else {
            current + regionId
        }
        _uiState.update { recalculate(it.copy(selectedRegionIds = updated)) }
        viewModelScope.launch(mainDispatcher) {
            preferencesStore.updateData { it.copy(comparedRegionIds = updated) }
        }
    }

    private fun recalculate(state: CompareUiState): CompareUiState {
        val amount = state.amountInput.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
        val chosen = state.selectedRegionIds.mapNotNull { id ->
            allAvailableRegions.firstOrNull { it.id == id }
        }
        return state.copy(rows = TaxCalculator.compareRegions(amount, chosen))
    }

    companion object {
        fun factory(store: UserPreferencesStore): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return CompareViewModel(store, Dispatchers.Main.immediate) as T
                }
            }
    }
}
