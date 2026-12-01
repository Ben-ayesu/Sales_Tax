package salestaxcalculator.example.bcsalestax

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import salestaxcalculator.example.bcsalestax.data.DataStoreUserPreferencesStore
import salestaxcalculator.example.bcsalestax.data.HybridUsZipTaxService
import salestaxcalculator.example.bcsalestax.ui.components.AppBottomNavigation
import salestaxcalculator.example.bcsalestax.ui.components.TopAppBar
import salestaxcalculator.example.bcsalestax.ui.navigation.BudgetRoute
import salestaxcalculator.example.bcsalestax.ui.navigation.CartRoute
import salestaxcalculator.example.bcsalestax.ui.navigation.CompareRoute
import salestaxcalculator.example.bcsalestax.ui.navigation.SalesRoute
import salestaxcalculator.example.bcsalestax.ui.screens.BudgetScreen
import salestaxcalculator.example.bcsalestax.ui.screens.BudgetViewModel
import salestaxcalculator.example.bcsalestax.ui.screens.CartScreen
import salestaxcalculator.example.bcsalestax.ui.screens.CompareScreen
import salestaxcalculator.example.bcsalestax.ui.screens.CompareViewModel
import salestaxcalculator.example.bcsalestax.ui.screens.SalesTaxScreen
import salestaxcalculator.example.bcsalestax.ui.screens.SalesTaxViewModel
import salestaxcalculator.example.bcsalestax.ui.theme.AppTheme

@ExperimentalMaterial3Api
class MainActivity : ComponentActivity() {

    private val preferencesStore by lazy { DataStoreUserPreferencesStore(applicationContext) }
    private val zipService by lazy { HybridUsZipTaxService() }

    private val salesTaxViewModel: SalesTaxViewModel by viewModels {
        SalesTaxViewModel.factory(preferencesStore, zipService)
    }
    private val budgetViewModel: BudgetViewModel by viewModels {
        BudgetViewModel.factory(preferencesStore)
    }
    private val compareViewModel: CompareViewModel by viewModels {
        CompareViewModel.factory(preferencesStore)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            AppTheme {
                val navController = rememberNavController()
                val snackbarHostState = remember { SnackbarHostState() }
                val salesUiState by salesTaxViewModel.uiState.collectAsState()
                val navBackStackEntry by navController.currentBackStackEntryAsState()
                val currentDestination = navBackStackEntry?.destination

                var showScannerFromTopBar by rememberSaveable { mutableStateOf(false) }

                val isOnSales = currentDestination?.hierarchy?.any { it.hasRoute(SalesRoute::class) } == true
                val isOnCart = currentDestination?.hierarchy?.any { it.hasRoute(CartRoute::class) } == true
                val isOnBudget = currentDestination?.hierarchy?.any { it.hasRoute(BudgetRoute::class) } == true
                val isOnCompare = currentDestination?.hierarchy?.any { it.hasRoute(CompareRoute::class) } == true

                val (topTitle, topSubtitle) = when {
                    isOnCart -> "Shopping Cart" to "Saved automatically · Share or adjust items"
                    isOnBudget -> "Budget Planner" to "Find the max sticker price within your budget"
                    isOnCompare -> "Compare Regions" to "Side-by-side tax rates across Canada & USA"
                    else -> "Sales Tax" to "Instant tax, discounts, tips & tag scanner"
                }

                Scaffold(
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    modifier = Modifier.fillMaxSize(),
                    topBar = {
                        TopAppBar(
                            title = topTitle,
                            subtitle = topSubtitle,
                            viewModel = salesTaxViewModel,
                            showScanAction = isOnSales,
                            onOpenScanner = { showScannerFromTopBar = true }
                        )
                    },
                    bottomBar = {
                        AppBottomNavigation(
                            navController = navController,
                            cartItemCount = salesUiState.totalCartItemCount
                        )
                    }
                ) { innerPadding ->
                    NavHost(
                        navController = navController,
                        startDestination = SalesRoute,
                        modifier = Modifier.padding(innerPadding),
                        enterTransition = { fadeIn(animationSpec = tween(220)) },
                        exitTransition = { fadeOut(animationSpec = tween(180)) }
                    ) {
                        composable<SalesRoute> {
                            SalesTaxScreen(
                                viewModel = salesTaxViewModel,
                                snackbarHostState = snackbarHostState,
                                showScannerExternal = showScannerFromTopBar,
                                onDismissScannerExternal = { showScannerFromTopBar = false },
                                onNavigateToCart = {
                                    navController.navigate(CartRoute) {
                                        popUpTo(navController.graph.startDestinationId) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                }
                            )
                        }
                        composable<CartRoute> {
                            CartScreen(
                                viewModel = salesTaxViewModel,
                                onNavigateToCalculate = {
                                    navController.navigate(SalesRoute) {
                                        popUpTo(navController.graph.startDestinationId) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                }
                            )
                        }
                        composable<BudgetRoute> {
                            BudgetScreen(viewModel = budgetViewModel)
                        }
                        composable<CompareRoute> {
                            CompareScreen(viewModel = compareViewModel)
                        }
                    }
                }
            }
        }
    }
}
