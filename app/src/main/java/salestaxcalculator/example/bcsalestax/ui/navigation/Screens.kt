package salestaxcalculator.example.bcsalestax.ui.navigation

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.bcsalestax.R
import kotlinx.serialization.Serializable

@Serializable
object SalesRoute

@Serializable
object BudgetRoute

sealed class Screens(
    @StringRes val title: Int,
    val icon: ImageVector,
    val route: Any
) {
    object Sales : Screens(R.string.sale, Icons.Default.Home, SalesRoute)
    object Budget : Screens(R.string.budget, Icons.Default.ShoppingCart, BudgetRoute)
}
