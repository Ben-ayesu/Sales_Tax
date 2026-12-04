import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import salestaxcalculator.example.bcsalestax.ui.theme.SegmentedPillDark
import salestaxcalculator.example.bcsalestax.ui.theme.StitchTrackDark
import salestaxcalculator.example.bcsalestax.ui.theme.StitchTrackLight

@Composable
fun PillSegmentedSwitcher(
    options: List<String>,
    selectedOption: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
    labelMapper: (String) -> String = { it }
) {
    val haptic = LocalHapticFeedback.current
    val isDark = MaterialTheme.colorScheme.background.red < 0.2f
    val trackColor = if (isDark) StitchTrackDark else StitchTrackLight
    val activePillColor = if (isDark) SegmentedPillDark else MaterialTheme.colorScheme.surface

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(CircleShape)
            .background(trackColor)
            .padding(4.dp)
    ) {
        options.forEach { option ->
            val isSelected = option == selectedOption
            Surface(
                shape = CircleShape,
                color = if (isSelected) activePillColor else Color.Transparent,
                border = if (isSelected) {
                    BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant)
                } else null,
                shadowElevation = if (isSelected && !isDark) 1.dp else 0.dp,
                modifier = Modifier
                    .weight(1f)
                    .clip(CircleShape)
                    .clickable {
                        if (!isSelected) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSelect(option)
                        }
                    }
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.padding(vertical = 9.dp, horizontal = 8.dp)
                ) {
                    Text(
                        text = labelMapper(option),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = if (isSelected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
fun ChipsRow(
    chips: List<String>,
    modifier: Modifier = Modifier,
    selectedChip: String = chips.firstOrNull().orEmpty(),
    onChipSelected: (String) -> Unit
) {
    PillSegmentedSwitcher(
        options = chips,
        selectedOption = selectedChip,
        onSelect = onChipSelected,
        modifier = modifier,
        labelMapper = { chip ->
            when {
                chip.contains("Canada", ignoreCase = true) -> "Canada"
                chip.contains("USA", ignoreCase = true) -> "US States"
                else -> "Custom"
            }
        }
    )
}

@Preview
@Composable
fun ChipsRowPreview() {
    ChipsRow(
        chips = listOf("🌎 Custom Tax", "🇨🇦 Canada", "🇺🇸 USA"),
        onChipSelected = {}
    )
}
