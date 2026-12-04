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

data class MatchupSummary(
    val regionA: ComparisonRegion,
    val regionB: ComparisonRegion,
    val totalA: Double,
    val totalB: Double,
    val savingsAmount: Double,
    val cheaperRegionName: String?,
    val pricierRegionName: String?
)

data class CompareUiState(
    val amountInput: String = "100",
    val selectedFilter: String = "All",
    val selectedRegionIds: List<String> = emptyList(),
    val regionAId: String = "CA:British Columbia",
    val regionBId: String = "CA:Alberta",
    val matchup: MatchupSummary? = null,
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

    val filterTabs = listOf("All", "Canada", "US States")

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
                "${s.taxRate}% state + ${s.avgLocalRate}% avg local"
            } else if (s.taxRate == 0.0) {
                "No sales tax"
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
                    recalculate(
                        current.copy(
                            selectedRegionIds = persisted.comparedRegionIds,
                            regionAId = persisted.compareRegionAId,
                            regionBId = persisted.compareRegionBId
                        )
                    )
                }
            }
        }
    }

    fun onAmountChanged(value: String) {
        _uiState.update { recalculate(it.copy(amountInput = value)) }
    }

    fun onFilterSelected(filter: String) {
        _uiState.update { recalculate(it.copy(selectedFilter = filter)) }
    }

    fun onRegionASelected(regionId: String) {
        _uiState.update { recalculate(it.copy(regionAId = regionId)) }
        viewModelScope.launch(mainDispatcher) {
            preferencesStore.updateData { it.copy(compareRegionAId = regionId) }
        }
    }

    fun onRegionBSelected(regionId: String) {
        _uiState.update { recalculate(it.copy(regionBId = regionId)) }
        viewModelScope.launch(mainDispatcher) {
            preferencesStore.updateData { it.copy(compareRegionBId = regionId) }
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

        val regionA = allAvailableRegions.firstOrNull { it.id == state.regionAId } ?: allAvailableRegions.first()
        val regionB = allAvailableRegions.firstOrNull { it.id == state.regionBId } ?: allAvailableRegions[1]
        val totalA = amount + TaxCalculator.calculateTotalTax(amount, regionA.taxRate)
        val totalB = amount + TaxCalculator.calculateTotalTax(amount, regionB.taxRate)
        val diff = kotlin.math.abs(totalA - totalB)
        val matchup = MatchupSummary(
            regionA = regionA,
            regionB = regionB,
            totalA = totalA,
            totalB = totalB,
            savingsAmount = diff,
            cheaperRegionName = when {
                diff < 0.005 -> null
                totalA < totalB -> regionA.name
                else -> regionB.name
            },
            pricierRegionName = when {
                diff < 0.005 -> null
                totalA < totalB -> regionB.name
                else -> regionA.name
            }
        )

        val chosen = when (state.selectedFilter) {
            "Canada" -> allAvailableRegions.filter { it.id.startsWith("CA:") }
            "US States" -> allAvailableRegions.filter { it.id.startsWith("US:") }.take(15)
            else -> state.selectedRegionIds.mapNotNull { id ->
                allAvailableRegions.firstOrNull { it.id == id }
            }.ifEmpty { allAvailableRegions.take(6) }
        }

        return state.copy(
            matchup = matchup,
            rows = TaxCalculator.compareRegions(amount, chosen)
        )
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
