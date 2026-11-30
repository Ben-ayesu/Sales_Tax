package salestaxcalculator.example.bcsalestax.ui.components

import ModalBottomSheet
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import salestaxcalculator.example.bcsalestax.ui.screens.SalesTaxViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TopAppBar(
    title: String,
    viewModel: SalesTaxViewModel
) {
    val uiState by viewModel.uiState.collectAsState()
    val showModalBottomSheet = rememberSaveable { mutableStateOf(false) }

    if (showModalBottomSheet.value) {
        ModalBottomSheet(showModalBottomSheet, viewModel)
    }

    androidx.compose.material3.TopAppBar(
        title = {
            Text(text = title)
        },
        actions = {
            IconButton(
                modifier = Modifier.padding(end = 8.dp),
                onClick = {
                    showModalBottomSheet.value = !showModalBottomSheet.value
                }
            ) {
                BadgedBox(
                    badge = {
                        if (uiState.itemList.isNotEmpty()) {
                            Badge {
                                Text(text = "${uiState.itemList.size}")
                            }
                        }
                    }
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.List,
                        contentDescription = "View Item List"
                    )
                }
            }
        }
    )
}