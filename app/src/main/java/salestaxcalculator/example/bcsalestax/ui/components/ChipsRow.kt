import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChipsRow(
    chips: List<String>,
    modifier: Modifier = Modifier,
    selectedChip: String = chips.firstOrNull().orEmpty(),
    onChipSelected: (String) -> Unit
) {
    val haptic = LocalHapticFeedback.current

    SingleChoiceSegmentedButtonRow(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
    ) {
        chips.forEachIndexed { index, chip ->
            val isSelected = chip == selectedChip
            val displayLabel = chip.replace(" Tax", "")
            SegmentedButton(
                selected = isSelected,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onChipSelected(chip)
                },
                shape = SegmentedButtonDefaults.itemShape(index = index, count = chips.size),
                label = {
                    Text(
                        text = displayLabel,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            )
        }
    }
}

@Preview
@Composable
fun ChipsRowPreview() {
    ChipsRow(
        chips = listOf(
            "🌎 Custom Tax",
            "🇨🇦 Canada",
            "🇺🇸 USA"
        ),
        onChipSelected = {}
    )
}
