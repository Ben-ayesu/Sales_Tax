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
import androidx.compose.foundation.layout.width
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
                        .background(MaterialTheme.colorScheme.tertiary)
                )
            }
            if (tipFraction > 0.001f) {
                Box(
                    modifier = Modifier
                        .weight(tipFraction)
                        .fillMaxHeight()
                        .background(MaterialTheme.colorScheme.secondary)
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
                color = MaterialTheme.colorScheme.tertiary,
                label = "Tax ${"%.1f".format(taxPercent)}%"
            )
            if (tipAmount > 0.0) {
                LegendDot(
                    color = MaterialTheme.colorScheme.secondary,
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
    breakdown: TaxCalculator.CompleteReceiptBreakdown,
    effectiveTaxRate: Double,
    isCanadianMode: Boolean,
    isTaxIncluded: Boolean,
    usJurisdictions: List<TaxJurisdiction> = emptyList(),
    modifier: Modifier = Modifier
) {
    val currency = NumberFormat.getCurrencyInstance()
    val formattedGrandTotal = currency.format(breakdown.grandTotal)
    val hasAmount = breakdown.grandTotal > 0.0

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Top Focal Amount
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = if (isTaxIncluded) "TOTAL (TAX INCLUDED)" else "TOTAL TO PAY",
                    style = MaterialTheme.typography.labelSmall,
                    letterSpacing = 0.8.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                AnimatedContent(
                    targetState = formattedGrandTotal,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "HeroGrandTotal"
                ) { totalText ->
                    Text(
                        text = totalText,
                        style = MaterialTheme.typography.displayMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }

            // 2-Column Core Metric Grid (Subtotal vs Tax)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MetricTile(
                    label = if (isTaxIncluded) "Pre-Tax Price" else "Subtotal",
                    value = currency.format(breakdown.netSubtotal),
                    modifier = Modifier.weight(1f)
                )
                MetricTile(
                    label = "Tax (${formatPctClean(effectiveTaxRate)}%)",
                    value = currency.format(breakdown.totalTaxAmount),
                    valueColor = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
            }

            // Optional Secondary Breakdown Pills (Canadian GST/PST/HST, US Jurisdictions, Discount, Tip, Split)
            val showSubDetails = hasAmount && (
                (isCanadianMode && (breakdown.gstAmount > 0.0 && breakdown.pstAmount > 0.0)) ||
                    (usJurisdictions.size > 1) ||
                    breakdown.discountAmount > 0.0 ||
                    breakdown.tipAmount > 0.0 ||
                    breakdown.splitCount > 1
                )

            AnimatedVisibility(visible = showSubDetails) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    if (isCanadianMode && breakdown.gstAmount > 0.0 && breakdown.pstAmount > 0.0) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "GST (5%): ${currency.format(breakdown.gstAmount)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "PST/QST: ${currency.format(breakdown.pstAmount)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    if (!isCanadianMode && usJurisdictions.size > 1 && breakdown.netSubtotal > 0.0) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            usJurisdictions.forEach { jur ->
                                val jurAmt = breakdown.netSubtotal * (jur.ratePct / 100.0)
                                BreakdownLineItem(
                                    label = "${jur.name} (${formatPctClean(jur.ratePct)}%)",
                                    value = currency.format(jurAmt)
                                )
                            }
                        }
                    }

                    if (breakdown.discountAmount > 0.0) {
                        BreakdownLineItem(
                            label = "Discount Saved",
                            value = "−${currency.format(breakdown.discountAmount)}",
                            valueColor = MaterialTheme.colorScheme.primary,
                            isBold = true
                        )
                    }

                    if (breakdown.tipAmount > 0.0) {
                        BreakdownLineItem(
                            label = "Tip Added",
                            value = "+${currency.format(breakdown.tipAmount)}"
                        )
                    }

                    if (breakdown.splitCount > 1) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Split ÷ ${breakdown.splitCount} people",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Text(
                                    text = "${currency.format(breakdown.perPersonTotal)} / person",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }

            // Proportional visual bar only when there is an active amount
            AnimatedVisibility(visible = hasAmount) {
                TaxBreakdownBar(
                    baseAmount = breakdown.netSubtotal,
                    taxAmount = breakdown.totalTaxAmount,
                    tipAmount = breakdown.tipAmount
                )
            }
        }
    }
}

@Composable
fun BudgetHeroCard(
    effectiveBudget: Double,
    maxStickerPrice: Double,
    taxReserved: Double,
    effectiveTaxRate: Double,
    gstAmount: Double = 0.0,
    pstAmount: Double = 0.0,
    hstAmount: Double = 0.0,
    isCanadianMode: Boolean = false,
    modifier: Modifier = Modifier
) {
    val currency = NumberFormat.getCurrencyInstance()
    val formattedSticker = currency.format(maxStickerPrice)
    val hasBudget = effectiveBudget > 0.0

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "MAX STICKER PRICE",
                    style = MaterialTheme.typography.labelSmall,
                    letterSpacing = 0.8.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                AnimatedContent(
                    targetState = formattedSticker,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "HeroMaxSticker"
                ) { text ->
                    Text(
                        text = text,
                        style = MaterialTheme.typography.displayMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MetricTile(
                    label = "Total Budget",
                    value = currency.format(effectiveBudget),
                    modifier = Modifier.weight(1f)
                )
                val taxLabel = if (isCanadianMode && hstAmount > 0.0) {
                    "HST (${formatPctClean(effectiveTaxRate)}%)"
                } else {
                    "Tax (${formatPctClean(effectiveTaxRate)}%)"
                }
                MetricTile(
                    label = taxLabel,
                    value = currency.format(taxReserved),
                    modifier = Modifier.weight(1f)
                )
            }

            AnimatedVisibility(visible = hasBudget && isCanadianMode && gstAmount > 0.0 && pstAmount > 0.0) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "GST: ${currency.format(gstAmount)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "PST/QST: ${currency.format(pstAmount)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            AnimatedVisibility(visible = hasBudget) {
                TaxBreakdownBar(
                    baseAmount = maxStickerPrice,
                    taxAmount = taxReserved
                )
            }
        }
    }
}

@Composable
private fun MetricTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    valueColor: Color = MaterialTheme.colorScheme.onSurface
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = valueColor
            )
        }
    }
}

@Composable
private fun BreakdownLineItem(
    label: String,
    value: String,
    valueColor: Color = MaterialTheme.colorScheme.onSurface,
    isBold: Boolean = false
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (isBold) FontWeight.Bold else FontWeight.SemiBold,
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
            breakdown = TaxCalculator.calculateCompleteBreakdown(100.0, 12.0),
            effectiveTaxRate = 12.0,
            isCanadianMode = true,
            isTaxIncluded = false
        )
    }
}
