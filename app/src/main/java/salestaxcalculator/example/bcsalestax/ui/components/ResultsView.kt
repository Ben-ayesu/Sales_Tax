package salestaxcalculator.example.bcsalestax.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.bcsalestax.R

@Composable
fun TaxBreakdownBar(
    baseAmount: Double,
    taxAmount: Double,
    modifier: Modifier = Modifier
) {
    val total = (baseAmount + taxAmount).coerceAtLeast(0.0)
    val baseFraction by animateFloatAsState(
        targetValue = if (total > 0.0) (baseAmount / total).toFloat().coerceIn(0f, 1f) else 1f,
        label = "BaseFraction"
    )
    val taxPercent = if (total > 0.0) (taxAmount / total) * 100.0 else 0.0

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(10.dp)
                .clip(RoundedCornerShape(5.dp))
                .background(MaterialTheme.colorScheme.tertiaryContainer)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(baseFraction)
                    .fillMaxHeight()
                    .background(MaterialTheme.colorScheme.primary)
            )
            if (baseFraction < 1f) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .background(MaterialTheme.colorScheme.tertiary)
                )
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            LegendDot(
                color = MaterialTheme.colorScheme.primary,
                label = "Base (${"%.1f".format(100.0 - taxPercent)}%)"
            )
            LegendDot(
                color = MaterialTheme.colorScheme.tertiary,
                label = "Tax (${"%.1f".format(taxPercent)}%)"
            )
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
fun CustomTaxResultsView(
    taxAmount: Double?,
    totalAmount: Double?,
    itemAmount: Double?,
    taxRate: Double?,
    modifier: Modifier = Modifier,
    isBudgetMode: Boolean = false
) {
    val safeItem = itemAmount ?: 0.0
    val safeTax = taxAmount ?: 0.0
    val safeTotal = totalAmount ?: 0.0
    val baseForBar = if (isBudgetMode) safeTotal else safeItem

    ElevatedCard(
        modifier = modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        colors = CardDefaults.cardColors(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = stringResource(R.string.results),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold
            )
            TaxBreakdownBar(
                baseAmount = baseForBar,
                taxAmount = safeTax
            )
            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
            ResultRow(
                label = if (isBudgetMode) stringResource(R.string.budget_amount_label) else stringResource(R.string.item_amount),
                value = safeItem
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(
                    text = stringResource(id = R.string.tax_rate),
                    fontSize = 18.sp,
                    textAlign = TextAlign.Left
                )
                Text(
                    text = "${taxRate ?: 0.0}%",
                    fontSize = 18.sp,
                    textAlign = TextAlign.Right
                )
            }
            ResultRow(stringResource(R.string.tax_amount), safeTax)
            ResultRow(
                label = if (isBudgetMode) stringResource(R.string.budget_amount) else stringResource(R.string.total_amount),
                value = safeTotal
            )
        }
    }
}

@Composable
fun ProvincialResultsView(
    pst: Double?,
    gst: Double?,
    hst: Double?,
    amount: Double?,
    totalAmount: Double?,
    modifier: Modifier = Modifier,
    isBudgetMode: Boolean = false
) {
    val safeAmount = amount ?: 0.0
    val safePst = pst ?: 0.0
    val safeGst = gst ?: 0.0
    val safeHst = hst ?: 0.0
    val safeTotal = totalAmount ?: 0.0
    val totalTax = safePst + safeGst + safeHst
    val baseForBar = if (isBudgetMode) safeTotal else safeAmount

    ElevatedCard(
        modifier = modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        colors = CardDefaults.cardColors()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = stringResource(R.string.results),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold
            )
            TaxBreakdownBar(
                baseAmount = baseForBar,
                taxAmount = totalTax
            )
            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
            ResultRow(
                label = if (isBudgetMode) stringResource(R.string.budget_amount_label) else stringResource(R.string.item_amount),
                value = safeAmount
            )
            ResultRow(stringResource(R.string.pst_amount), safePst)
            ResultRow(stringResource(R.string.gst_amount), safeGst)
            ResultRow(stringResource(R.string.hst_amount), safeHst)
            ResultRow(
                label = if (isBudgetMode) stringResource(R.string.budget_amount_without_tax) else stringResource(R.string.total_amount_with_tax),
                value = safeTotal
            )
        }
    }
}

@Preview
@Composable
fun CardViews() {
    Column(modifier = Modifier.padding(16.dp)) {
        CustomTaxResultsView(
            taxAmount = 10.00,
            totalAmount = 110.00,
            itemAmount = 100.00,
            taxRate = 10.00
        )
        Spacer(modifier = Modifier.height(10.dp))
        ProvincialResultsView(
            pst = 7.00,
            gst = 5.00,
            hst = 0.00,
            amount = 100.00,
            totalAmount = 112.00,
        )
    }
}
