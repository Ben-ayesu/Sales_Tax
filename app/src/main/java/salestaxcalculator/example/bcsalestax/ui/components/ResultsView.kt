package salestaxcalculator.example.bcsalestax.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.material3.Card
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
                .height(10.dp)
                .clip(RoundedCornerShape(6.dp))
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
fun HeroReceiptCard(
    breakdown: TaxCalculator.CompleteReceiptBreakdown,
    regionLabel: String,
    effectiveTaxRate: Double,
    isCanadianMode: Boolean,
    isTaxIncluded: Boolean,
    usJurisdictions: List<TaxJurisdiction> = emptyList(),
    modifier: Modifier = Modifier
) {
    val currency = NumberFormat.getCurrencyInstance()
    val formattedGrandTotal = currency.format(breakdown.grandTotal)

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isTaxIncluded) "EXTRACTED RECEIPT TOTAL" else "FINAL TOTAL",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = regionLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            AnimatedContent(
                targetState = formattedGrandTotal,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "HeroGrandTotal"
            ) { totalText ->
                Text(
                    text = totalText,
                    style = MaterialTheme.typography.displaySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.ExtraBold
                )
            }

            if (breakdown.splitCount > 1 && breakdown.grandTotal > 0.0) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer,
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
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        Text(
                            text = "${currency.format(breakdown.perPersonTotal)} / person",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }
            }

            TaxBreakdownBar(
                baseAmount = breakdown.netSubtotal,
                taxAmount = breakdown.totalTaxAmount,
                tipAmount = breakdown.tipAmount
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

            if (breakdown.discountAmount > 0.0) {
                BreakdownLineItem(
                    label = "Original Price",
                    value = currency.format(breakdown.preDiscountBase)
                )
                BreakdownLineItem(
                    label = "Discount Savings",
                    value = "−${currency.format(breakdown.discountAmount)}",
                    valueColor = MaterialTheme.colorScheme.primary,
                    isBold = true
                )
            }

            BreakdownLineItem(
                label = if (isTaxIncluded) "Pre-Tax Base Price" else "Taxable Subtotal",
                value = currency.format(breakdown.netSubtotal)
            )

            if (isCanadianMode) {
                if (breakdown.gstAmount > 0.0) {
                    BreakdownLineItem("GST (5%)", currency.format(breakdown.gstAmount))
                }
                if (breakdown.pstAmount > 0.0) {
                    BreakdownLineItem("PST / QST", currency.format(breakdown.pstAmount))
                }
                if (breakdown.hstAmount > 0.0) {
                    BreakdownLineItem("HST", currency.format(breakdown.hstAmount))
                }
                if (breakdown.totalTaxAmount == 0.0) {
                    BreakdownLineItem("Tax (${formatPctClean(effectiveTaxRate)}%)", currency.format(0.0))
                }
            } else if (usJurisdictions.isNotEmpty() && breakdown.netSubtotal > 0.0) {
                usJurisdictions.forEach { jur ->
                    val jurAmt = breakdown.netSubtotal * (jur.ratePct / 100.0)
                    BreakdownLineItem(
                        label = "${jur.name} (${formatPctClean(jur.ratePct)}%)",
                        value = currency.format(jurAmt)
                    )
                }
            } else {
                BreakdownLineItem(
                    label = "Sales Tax (${formatPctClean(effectiveTaxRate)}%)",
                    value = currency.format(breakdown.totalTaxAmount)
                )
            }

            if (breakdown.tipAmount > 0.0) {
                BreakdownLineItem(
                    label = "Tip",
                    value = currency.format(breakdown.tipAmount)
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

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "MAX STICKER PRICE YOU CAN AFFORD",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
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

            TaxBreakdownBar(
                baseAmount = maxStickerPrice,
                taxAmount = taxReserved
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

            BreakdownLineItem("Available Budget", currency.format(effectiveBudget))
            if (isCanadianMode) {
                if (gstAmount > 0.0) BreakdownLineItem("GST Reserved", currency.format(gstAmount))
                if (pstAmount > 0.0) BreakdownLineItem("PST / QST Reserved", currency.format(pstAmount))
                if (hstAmount > 0.0) BreakdownLineItem("HST Reserved", currency.format(hstAmount))
                if (taxReserved == 0.0) BreakdownLineItem("Tax Reserved", currency.format(0.0))
            } else {
                BreakdownLineItem(
                    "Tax Reserved (${formatPctClean(effectiveTaxRate)}%)",
                    currency.format(taxReserved)
                )
            }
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
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyLarge,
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
        HeroReceiptCard(
            breakdown = TaxCalculator.calculateCompleteBreakdown(100.0, 12.0),
            regionLabel = "🇨🇦 BC · 12%",
            effectiveTaxRate = 12.0,
            isCanadianMode = true,
            isTaxIncluded = false
        )
    }
}
