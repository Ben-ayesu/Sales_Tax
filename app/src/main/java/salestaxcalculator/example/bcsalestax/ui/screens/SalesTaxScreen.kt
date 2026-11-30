package salestaxcalculator.example.bcsalestax.ui.screens

import ChipsRow
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.outlined.ArrowDropDown
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.bcsalestax.R
import salestaxcalculator.example.bcsalestax.data.provinces
import salestaxcalculator.example.bcsalestax.data.usStates
import salestaxcalculator.example.bcsalestax.ui.components.AddtoListButton
import salestaxcalculator.example.bcsalestax.ui.components.CustomTaxResultsView
import salestaxcalculator.example.bcsalestax.ui.components.ProvincialResultsView
import salestaxcalculator.example.bcsalestax.ui.components.SearchableExpandedDropDownMenu
import salestaxcalculator.example.bcsalestax.ui.components.TextField

@Composable
fun SalesTaxScreen(
    viewModel: SalesTaxViewModel,
    snackbarHostState: SnackbarHostState,
) {
    val uiState by viewModel.uiState.collectAsState()

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .verticalScroll(rememberScrollState())
            .padding(bottom = 16.dp)
    ) {
        TextField(
            modifier = Modifier.padding(top = 12.dp, start = 16.dp, end = 16.dp, bottom = 8.dp),
            value = uiState.priceInput,
            label = stringResource(R.string.enter_item_price),
            leadingIcon = "$",
            onValueChange = viewModel::onPriceChanged
        )

        ChipsRow(
            chips = viewModel.radioOptions,
            selectedChip = uiState.selectedOption,
            onChipSelected = viewModel::onOptionSelected
        )

        when (uiState.selectedOption) {
            stringResource(R.string.custom_tax) -> CustomTaxSection(
                uiState = uiState,
                onTaxChanged = viewModel::onTaxInputChanged
            )
            stringResource(R.string.canada) -> CanadaTaxSection(
                uiState = uiState,
                onProvinceSelected = { viewModel.onProvinceSelected(it) }
            )
            stringResource(R.string.usa) -> USATaxSection(
                uiState = uiState,
                onStateSelected = { viewModel.onStateSelected(it) }
            )
        }

        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp))
        AddtoListButton(
            viewModel = viewModel,
            snackbarHostState = snackbarHostState,
            isValid = uiState.canAddToList
        )
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Default.Info,
                contentDescription = "Info",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(end = 8.dp)
            )
            Text(
                text = stringResource(R.string.tip_tool_text),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun CustomTaxSection(
    uiState: SalesTaxUiState,
    onTaxChanged: (String) -> Unit
) {
    TextField(
        modifier = Modifier.padding(top = 8.dp, start = 16.dp, end = 16.dp, bottom = 8.dp),
        value = uiState.taxInput,
        label = stringResource(id = R.string.enter_tax_rate),
        leadingIcon = "%",
        onValueChange = onTaxChanged
    )
    CustomTaxResultsView(
        taxAmount = uiState.taxAmount,
        totalAmount = uiState.totalAmount,
        itemAmount = uiState.priceInput.toDoubleOrNull() ?: 0.0,
        taxRate = uiState.taxInput.toDoubleOrNull() ?: 0.0,
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
    )
}

@Composable
private fun CanadaTaxSection(
    uiState: SalesTaxUiState,
    onProvinceSelected: (salestaxcalculator.example.bcsalestax.data.Province) -> Unit
) {
    SearchableExpandedDropDownMenu(
        listOfItems = provinces,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        onDropDownItemSelected = onProvinceSelected,
        placeholder = uiState.selectedProvince?.name ?: stringResource(id = R.string.select_province),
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
        amount = uiState.priceInput.toDoubleOrNull() ?: 0.0,
        totalAmount = uiState.provTotalAmount,
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
    )
}

@Composable
private fun USATaxSection(
    uiState: SalesTaxUiState,
    onStateSelected: (salestaxcalculator.example.bcsalestax.data.USState) -> Unit
) {
    SearchableExpandedDropDownMenu(
        listOfItems = usStates,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        onDropDownItemSelected = onStateSelected,
        placeholder = uiState.selectedState?.name ?: stringResource(id = R.string.select_state),
        openedIcon = Icons.Outlined.ArrowDropDown,
        closedIcon = Icons.Outlined.KeyboardArrowUp,
        dropdownItem = { state ->
            Text(text = "${state.name} (${state.taxRate}%)")
        },
    )
    CustomTaxResultsView(
        taxAmount = uiState.statesTaxAmount,
        totalAmount = uiState.statesTotalAmount,
        itemAmount = uiState.priceInput.toDoubleOrNull() ?: 0.0,
        taxRate = uiState.stateTaxRate,
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
    )
}

@Preview
@Composable
fun SalesTaxScreenPreview() {
    val viewModel = SalesTaxViewModel()
    val snackbarHostState = remember { SnackbarHostState() }
    SalesTaxScreen(
        viewModel = viewModel,
        snackbarHostState = snackbarHostState,
    )
}