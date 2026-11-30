package salestaxcalculator.example.bcsalestax.ui.screens

import ChipsRow
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowDropDown
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.bcsalestax.R
import salestaxcalculator.example.bcsalestax.data.Province
import salestaxcalculator.example.bcsalestax.data.USState
import salestaxcalculator.example.bcsalestax.data.provinces
import salestaxcalculator.example.bcsalestax.data.usStates
import salestaxcalculator.example.bcsalestax.ui.components.CustomTaxResultsView
import salestaxcalculator.example.bcsalestax.ui.components.ProvincialResultsView
import salestaxcalculator.example.bcsalestax.ui.components.SearchableExpandedDropDownMenu
import salestaxcalculator.example.bcsalestax.ui.components.TextField

@Composable
fun BudgetScreen(viewModel: BudgetViewModel) {
    val uiState by viewModel.uiState.collectAsState()

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .verticalScroll(rememberScrollState())
            .padding(bottom = 16.dp)
    ) {
        TextField(
            modifier = Modifier.padding(top = 12.dp, start = 16.dp, end = 16.dp, bottom = 8.dp),
            value = uiState.budgetInput,
            label = stringResource(R.string.enter_your_budget),
            leadingIcon = "$",
            onValueChange = viewModel::onBudgetChanged
        )
        ChipsRow(
            chips = viewModel.radioOptions,
            selectedChip = uiState.selectedOption,
            onChipSelected = viewModel::onOptionSelected
        )

        when (uiState.selectedOption) {
            stringResource(R.string.custom_tax) -> BudgetCustomSection(
                uiState = uiState,
                onTaxChanged = viewModel::onTaxInputChanged
            )
            stringResource(R.string.canada) -> BudgetCanadaSection(
                uiState = uiState,
                onProvinceSelected = viewModel::onProvinceSelected
            )
            stringResource(R.string.usa) -> BudgetUSASection(
                uiState = uiState,
                onStateSelected = viewModel::onStateSelected
            )
        }
    }
}

@Composable
private fun BudgetCustomSection(
    uiState: BudgetUiState,
    onTaxChanged: (String) -> Unit
) {
    TextField(
        modifier = Modifier.padding(top = 8.dp, start = 16.dp, end = 16.dp, bottom = 8.dp),
        value = uiState.taxInput,
        label = stringResource(R.string.enter_tax_rate),
        leadingIcon = "%",
        onValueChange = onTaxChanged
    )
    CustomTaxResultsView(
        taxAmount = uiState.maxTaxAmount,
        totalAmount = uiState.maxItemPrice,
        itemAmount = uiState.budgetInput.toDoubleOrNull() ?: 0.0,
        taxRate = uiState.taxInput.toDoubleOrNull() ?: 0.0,
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
        isBudgetMode = true
    )
}

@Composable
private fun BudgetCanadaSection(
    uiState: BudgetUiState,
    onProvinceSelected: (Province) -> Unit
) {
    SearchableExpandedDropDownMenu(
        listOfItems = provinces,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        onDropDownItemSelected = onProvinceSelected,
        placeholder = uiState.selectedProvince?.name ?: stringResource(R.string.select_province),
        openedIcon = Icons.Outlined.ArrowDropDown,
        closedIcon = Icons.Outlined.KeyboardArrowUp,
        dropdownItem = { province ->
            Text(text = "${province.name} (${province.totalTaxRate}%)")
        },
    )
    ProvincialResultsView(
        pst = uiState.pstAmount,
        gst = uiState.gstAmount,
        hst = uiState.hstAmount,
        amount = uiState.budgetInput.toDoubleOrNull() ?: 0.0,
        totalAmount = uiState.provMaxBudgetWithoutTax,
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
        isBudgetMode = true
    )
}

@Composable
private fun BudgetUSASection(
    uiState: BudgetUiState,
    onStateSelected: (USState) -> Unit
) {
    SearchableExpandedDropDownMenu(
        listOfItems = usStates,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        onDropDownItemSelected = onStateSelected,
        placeholder = uiState.selectedState?.name ?: stringResource(R.string.select_state),
        openedIcon = Icons.Outlined.ArrowDropDown,
        closedIcon = Icons.Outlined.KeyboardArrowUp,
        dropdownItem = { state ->
            Text(text = "${state.name} (${state.taxRate}%)")
        },
    )
    CustomTaxResultsView(
        taxAmount = uiState.statesTaxAmount,
        totalAmount = uiState.statesTotalAmountWithoutTax,
        itemAmount = uiState.budgetInput.toDoubleOrNull() ?: 0.0,
        taxRate = uiState.stateTaxRate,
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
        isBudgetMode = true
    )
}

@Preview
@Composable
fun BudgetScreenPreview() {
    val viewModel = BudgetViewModel()
    BudgetScreen(viewModel = viewModel)
}