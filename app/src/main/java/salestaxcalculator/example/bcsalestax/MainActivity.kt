package salestaxcalculator.example.bcsalestax

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import salestaxcalculator.example.bcsalestax.ui.components.AppBottomNavigation
import salestaxcalculator.example.bcsalestax.ui.components.TopAppBar
import salestaxcalculator.example.bcsalestax.ui.navigation.BudgetRoute
import salestaxcalculator.example.bcsalestax.ui.navigation.SalesRoute
import salestaxcalculator.example.bcsalestax.ui.screens.BudgetScreen
import salestaxcalculator.example.bcsalestax.ui.screens.BudgetViewModel
import salestaxcalculator.example.bcsalestax.ui.screens.SalesTaxScreen
import salestaxcalculator.example.bcsalestax.ui.screens.SalesTaxViewModel
import salestaxcalculator.example.bcsalestax.ui.theme.AppTheme

@ExperimentalMaterial3Api
class MainActivity : ComponentActivity() {

    private val salesTaxViewModel: SalesTaxViewModel by viewModels()
    private val budgetViewModel: BudgetViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            AppTheme {
                val navController = rememberNavController()
                val snackbarHostState = remember { SnackbarHostState() }

                Scaffold(
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    modifier = Modifier.fillMaxSize(),
                    topBar = { TopAppBar(title = "Sales Tax Calculator", salesTaxViewModel) },
                    bottomBar = { AppBottomNavigation(navController = navController) }
                ) { innerPadding ->
                    NavHost(
                        navController = navController,
                        startDestination = SalesRoute,
                        modifier = Modifier.padding(innerPadding),
                        enterTransition = {
                            slideIntoContainer(
                                AnimatedContentTransitionScope.SlideDirection.Left,
                                animationSpec = tween(350)
                            )
                        },
                        exitTransition = {
                            slideOutOfContainer(
                                AnimatedContentTransitionScope.SlideDirection.Right,
                                animationSpec = tween(350)
                            )
                        }
                    ) {
                        composable<SalesRoute> {
                            SalesTaxScreen(
                                viewModel = salesTaxViewModel,
                                snackbarHostState = snackbarHostState
                            )
                        }
                        composable<BudgetRoute> {
                            BudgetScreen(viewModel = budgetViewModel)
                        }
                    }
                }
            }
        }
    }
}
