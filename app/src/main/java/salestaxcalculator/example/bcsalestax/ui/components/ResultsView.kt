package salestaxcalculator.example.bcsalestax.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.bcsalestax.R
import salestaxcalculator.example.bcsalestax.data.TaxJurisdiction
import salestaxcalculator.example.bcsalestax.domain.TaxCalculator
import java.text.NumberFormat

@Composable
fun TaxBreakdownBar(
    baseAmount: Double,
    taxAmount: Double,
    tipAmount: Double = 0.0,
    modifier: Modifier = Modifier
) {
    val total = (baseAmount + taxAmount + tipAmount).coerceAtLeast(0.0)
    val baseFraction by animateFloatAsState(
        targetValue = if (total > 0.0) (baseAmount / total).toFloat().coerceIn(0f, 1f) else 1f,
        label = "BaseFraction"
    )
    val taxFraction by animateFloatAsState(
        targetValue = if (total > 0.0) (taxAmount / total).toFloat().coerceIn(0f, 1f) else 0f,
        label = "TaxFraction"
    )
    val tipFraction = (1f - baseFraction - taxFraction).coerceAtLeast(0f)

    val taxPercent = if (total > 0.0) (taxAmount / total) * 100.0 else 0.0
    val tipPercent = if (total > 0.0) (tipAmount / total) * 100.0 else 0.0
    val basePercent = (100.0 - taxPercent - tipPercent).coerceAtLeast(0.0)

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
        ) {
            if (baseFraction > 0f) {
                Box(
                    modifier = Modifier
                        .weight(baseFraction.coerceAtLeast(0.001f))
                        .fillMaxHeight()
                        .background(MaterialTheme.colorScheme.primary)
                )
            }
            if (taxFraction > 0.001f) {
                Box(
                    modifier = Modifier
                        .weight(taxFraction)
                        .fillMaxHeight()
                        .background(MaterialTheme.colorScheme.secondary)
                )
            }
            if (tipFraction > 0.001f) {
                Box(
                    modifier = Modifier
                        .weight(tipFraction)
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
                label = "Base ${"%.0f".format(basePercent)}%"
            )
            LegendDot(
                color = MaterialTheme.colorScheme.secondary,
                label = "Tax ${"%.1f".format(taxPercent)}%"
            )
            if (tipAmount > 0.0) {
                LegendDot(
                    color = MaterialTheme.colorScheme.tertiary,
                    label = "Tip ${"%.1f".format(tipPercent)}%"
                )
            }
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        Box(
            modifier = Modifier
                .size(6.dp)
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
fun HeroReceiptCard(
    regionTitle: String,
    regionSubtitle: String,
    breakdown: TaxCalculator.CompleteReceiptBreakdown,
    effectiveTaxRate: Double,
    isCanadianMode: Boolean,
    isTaxIncluded: Boolean,
    usJurisdictions: List<TaxJurisdiction> = emptyList(),
    modifier: Modifier = Modifier
) {
    val currency = NumberFormat.getCurrencyInstance()
    val formattedGrandTotal = currency.format(breakdown.grandTotal)

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Stitch Header: Clean Region Title + Breakdown + Mint Rate Pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = regionTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = regionSubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.secondaryContainer
                ) {
                    Text(
                        text = "${formatPctClean(effectiveTaxRate)}%",
                        style = MaterialTheme.typography.labelLarge.copy(fontFamily = FontFamily.Monospace),
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // Crisp Tabular Monospace Receipt Line Items
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                ReceiptLine(
                    label = if (isTaxIncluded) "Pre-Tax Base" else "Base Price",
                    value = currency.format(breakdown.netSubtotal)
                )

                if (breakdown.discountAmount > 0.0) {
                    ReceiptLine(
                        label = "Discount Saved",
                        value = "−${currency.format(breakdown.discountAmount)}",
                        valueColor = MaterialTheme.colorScheme.primary
                    )
                }

                if (isCanadianMode) {
                    if (breakdown.gstAmount > 0.0) {
                        ReceiptLine("Federal GST (5%)", currency.format(breakdown.gstAmount))
                    }
                    if (breakdown.pstAmount > 0.0) {
                        ReceiptLine("Provincial PST / QST", currency.format(breakdown.pstAmount))
                    }
                    if (breakdown.hstAmount > 0.0) {
                        ReceiptLine("Harmonized HST (${formatPctClean(effectiveTaxRate)}%)", currency.format(breakdown.hstAmount))
                    }
                    if (breakdown.totalTaxAmount == 0.0) {
                        ReceiptLine("Sales Tax (${formatPctClean(effectiveTaxRate)}%)", currency.format(0.0))
                    }
                } else if (usJurisdictions.size > 1 && breakdown.netSubtotal > 0.0) {
                    usJurisdictions.forEach { jur ->
                        val jurAmt = breakdown.netSubtotal * (jur.ratePct / 100.0)
                        ReceiptLine("${jur.name} (${formatPctClean(jur.ratePct)}%)", currency.format(jurAmt))
                    }
                } else {
                    ReceiptLine(
                        label = "Sales Tax (${formatPctClean(effectiveTaxRate)}%)",
                        value = currency.format(breakdown.totalTaxAmount)
                    )
                }

                if (breakdown.tipAmount > 0.0) {
                    ReceiptLine("Tip", currency.format(breakdown.tipAmount))
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // Stitch Grand Total Footer
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    Text(
                        text = if (isTaxIncluded) "Receipt Total" else "Final Total",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    AnimatedContent(
                        targetState = formattedGrandTotal,
                        transitionSpec = { fadeIn() togetherWith fadeOut() },
                        label = "HeroGrandTotal"
                    ) { totalText ->
                        Text(
                            text = totalText,
                            style = MaterialTheme.typography.displaySmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                AnimatedVisibility(visible = breakdown.splitCount > 1 && breakdown.grandTotal > 0.0) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Per person (${breakdown.splitCount})",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = currency.format(breakdown.perPersonTotal),
                            style = MaterialTheme.typography.titleMedium.copy(fontFamily = FontFamily.Monospace),
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun BudgetHeroCard(
    regionSubtitle: String,
    rawBudget: Double,
    cartTotalWithTax: Double,
    deductCartEnabled: Boolean,
    effectiveBudget: Double,
    maxStickerPrice: Double,
    taxReserved: Double,
    effectiveTaxRate: Double,
    modifier: Modifier = Modifier
) {
    val currency = NumberFormat.getCurrencyInstance()
    val formattedSticker = currency.format(maxStickerPrice)
    val cartUsedRatio = if (rawBudget > 0.0 && deductCartEnabled && cartTotalWithTax > 0.0) {
        (cartTotalWithTax / rawBudget).toFloat().coerceIn(0f, 1f)
    } else 0f
    val animatedCartRatio by animateFloatAsState(targetValue = cartUsedRatio, label = "CartBudgetRatio")

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Max Shelf Sticker Price",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = regionSubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.secondaryContainer
                ) {
                    Text(
                        text = "${formatPctClean(effectiveTaxRate)}%",
                        style = MaterialTheme.typography.labelLarge.copy(fontFamily = FontFamily.Monospace),
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                AnimatedContent(
                    targetState = formattedSticker,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "HeroMaxSticker"
                ) { text ->
                    Text(
                        text = text,
                        style = MaterialTheme.typography.displaySmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
                Text(
                    text = if (deductCartEnabled && cartTotalWithTax > 0.0) {
                        "Maximum pre-tax tag you can afford within your remaining budget."
                    } else {
                        "Maximum pre-tax price tag that fits your out-of-pocket limit."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // Stitch Cashflow Breakdown
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                ReceiptLine("Total Budget", currency.format(rawBudget))
                if (deductCartEnabled && cartTotalWithTax > 0.0) {
                    ReceiptLine(
                        label = "Current Cart (after tax)",
                        value = "−${currency.format(cartTotalWithTax)}",
                        valueColor = MaterialTheme.colorScheme.error
                    )
                    ReceiptLine("Remaining Cash Budget", currency.format(effectiveBudget))
                }
                ReceiptLine("Estimated Tax on Tag", currency.format(taxReserved))
            }

            AnimatedVisibility(visible = deductCartEnabled && cartTotalWithTax > 0.0 && rawBudget > 0.0) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Cart Budget Used",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "${(cartUsedRatio * 100).toInt()}%",
                            style = MaterialTheme.typography.labelMedium.copy(fontFamily = FontFamily.Monospace),
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(animatedCartRatio.coerceAtLeast(0.01f))
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(4.dp))
                                .background(
                                    if (cartUsedRatio >= 0.95f) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                                )
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ReceiptLine(
    label: String,
    value: String,
    valueColor: Color = MaterialTheme.colorScheme.onSurface
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace),
            fontWeight = FontWeight.SemiBold,
            color = valueColor
        )
    }
}

private fun formatPctClean(rate: Double): String {
    return if (rate % 1.0 == 0.0) rate.toInt().toString() else "%.3f".format(rate).trimEnd('0').trimEnd('.')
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
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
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
            TaxBreakdownBar(baseAmount = baseForBar, taxAmount = safeTax)
            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
            ResultRow(
                label = if (isBudgetMode) stringResource(R.string.budget_amount_label) else stringResource(R.string.item_amount),
                value = safeItem
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(text = stringResource(id = R.string.tax_rate), fontSize = 18.sp, textAlign = TextAlign.Left)
                Text(text = "${taxRate ?: 0.0}%", fontSize = 18.sp, textAlign = TextAlign.Right)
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
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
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
            TaxBreakdownBar(baseAmount = baseForBar, taxAmount = totalTax)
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
        HeroReceiptCard(
            regionTitle = "British Columbia",
            regionSubtitle = "5% GST + 7% PST",
            breakdown = TaxCalculator.calculateCompleteBreakdown(49.99, 12.0),
            effectiveTaxRate = 12.0,
            isCanadianMode = true,
            isTaxIncluded = false
        )
    }
}
