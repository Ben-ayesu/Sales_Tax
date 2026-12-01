package salestaxcalculator.example.bcsalestax.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import salestaxcalculator.example.bcsalestax.MainActivity
import salestaxcalculator.example.bcsalestax.data.DataStoreUserPreferencesStore
import salestaxcalculator.example.bcsalestax.data.PersistedUserData
import salestaxcalculator.example.bcsalestax.data.provinces
import salestaxcalculator.example.bcsalestax.data.usStates
import java.text.NumberFormat

object WidgetUpdater {
    suspend fun notifyChanged(context: Context) {
        runCatching {
            SalesTaxGlanceWidget().updateAll(context)
        }
    }
}

class SalesTaxWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = SalesTaxGlanceWidget()
}

class SalesTaxGlanceWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val snapshot = runCatching {
            DataStoreUserPreferencesStore.readSnapshot(context)
        }.getOrDefault(PersistedUserData())

        provideContent {
            GlanceTheme {
                WidgetContent(snapshot)
            }
        }
    }

    @Composable
    private fun WidgetContent(data: PersistedUserData) {
        val (regionTitle, taxRate) = resolveActiveRegionAndRate(data)
        val currency = NumberFormat.getCurrencyInstance()
        val presets = listOf(10.0, 25.0, 50.0, 100.0)
        val cartCount = data.cartItems.sumOf { it.quantity }
        val cartTotal = data.cartItems.sumOf { it.totalWithTax }

        Column(
            modifier = GlanceModifier
                .fillMaxSize()
                .cornerRadius(20.dp)
                .background(GlanceTheme.colors.widgetBackground)
                .clickable(actionStartActivity<MainActivity>())
                .padding(14.dp)
        ) {
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Sales Tax",
                    style = TextStyle(
                        color = GlanceTheme.colors.onSurface,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    modifier = GlanceModifier.defaultWeight()
                )
                Text(
                    text = "$regionTitle · ${formatRate(taxRate)}%",
                    style = TextStyle(
                        color = GlanceTheme.colors.primary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                )
            }

            Spacer(modifier = GlanceModifier.height(8.dp))

            presets.chunked(2).forEach { pair ->
                Row(
                    modifier = GlanceModifier.fillMaxWidth().padding(vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    pair.forEach { base ->
                        val afterTax = base * (1.0 + taxRate / 100.0)
                        Column(
                            modifier = GlanceModifier
                                .defaultWeight()
                                .padding(4.dp)
                                .cornerRadius(10.dp)
                                .background(GlanceTheme.colors.secondaryContainer)
                                .padding(horizontal = 8.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = "$${base.toInt()} tag",
                                style = TextStyle(
                                    color = GlanceTheme.colors.onSecondaryContainer,
                                    fontSize = 11.sp
                                )
                            )
                            Text(
                                text = currency.format(afterTax),
                                style = TextStyle(
                                    color = GlanceTheme.colors.onSecondaryContainer,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        }
                    }
                }
            }

            Spacer(modifier = GlanceModifier.defaultWeight())

            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val footerText = if (cartCount > 0) {
                    "Cart ($cartCount): ${currency.format(cartTotal)}"
                } else {
                    "Tap to calculate, compare or scan tags"
                }
                Text(
                    text = footerText,
                    style = TextStyle(
                        color = GlanceTheme.colors.onSurfaceVariant,
                        fontSize = 11.sp
                    )
                )
            }
        }
    }

    private fun resolveActiveRegionAndRate(data: PersistedUserData): Pair<String, Double> {
        return when (data.selectedMode) {
            "🇨🇦 Canada" -> {
                val prov = provinces.firstOrNull { it.name == data.selectedProvinceName } ?: provinces[1]
                "🇨🇦 ${prov.code.ifBlank { prov.name }}" to prov.totalTaxRate
            }
            "🇺🇸 USA" -> {
                val customLocal = data.customUsLocalOverride.toDoubleOrNull()
                val zipHit = if (data.usZipCode.length == 5) data.cachedZipResults[data.usZipCode] else null
                val state = usStates.firstOrNull { it.name == data.selectedStateName } ?: usStates[4]
                when {
                    customLocal != null -> "🇺🇸 ${state.code}" to (state.taxRate + customLocal)
                    zipHit != null -> "🇺🇸 ${zipHit.zip5}" to zipHit.combinedRate
                    else -> "🇺🇸 ${state.code}" to state.taxRate
                }
            }
            else -> {
                val rate = data.customTaxRate.toDoubleOrNull() ?: 0.0
                "🌎 Custom" to rate
            }
        }
    }

    private fun formatRate(rate: Double): String {
        return if (rate % 1.0 == 0.0) rate.toInt().toString() else "%.2f".format(rate).trimEnd('0').trimEnd('.')
    }
}
