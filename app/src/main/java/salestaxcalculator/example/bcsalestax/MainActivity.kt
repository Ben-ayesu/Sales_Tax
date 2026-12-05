package salestaxcalculator.example.bcsalestax

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import kotlinx.coroutines.launch
import salestaxcalculator.example.bcsalestax.data.DataStoreUserPreferencesStore
import salestaxcalculator.example.bcsalestax.data.HybridUsZipTaxService
import salestaxcalculator.example.bcsalestax.ui.components.AppBottomNavigation
import salestaxcalculator.example.bcsalestax.ui.components.PriceScannerDialog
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
import java.text.NumberFormat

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
            val salesUiState by salesTaxViewModel.uiState.collectAsState()
            val systemDark = isSystemInDarkTheme()
            val isDarkTheme = salesUiState.darkModeOverride ?: systemDark

            AppTheme(useDarkTheme = isDarkTheme) {
                val navController = rememberNavController()
                val snackbarHostState = remember { SnackbarHostState() }
                val coroutineScope = rememberCoroutineScope()
                val navBackStackEntry by navController.currentBackStackEntryAsState()
                val currentDestination = navBackStackEntry?.destination

                var showScanner by rememberSaveable { mutableStateOf(false) }

                val isOnCart = currentDestination?.hierarchy?.any { it.hasRoute(CartRoute::class) } == true
                val isOnBudget = currentDestination?.hierarchy?.any { it.hasRoute(BudgetRoute::class) } == true
                val isOnCompare = currentDestination?.hierarchy?.any { it.hasRoute(CompareRoute::class) } == true

                val topTitle = when {
                    isOnCart -> "Cart"
                    isOnBudget -> "Budget"
                    isOnCompare -> "Compare"
                    else -> "Sales Tax"
                }

                androidx.compose.foundation.layout.Box(modifier = Modifier.fillMaxSize()) {
                    Scaffold(
                        snackbarHost = { SnackbarHost(snackbarHostState) },
                        modifier = Modifier.fillMaxSize(),
                        topBar = {
                            TopAppBar(
                                title = topTitle,
                                isDarkTheme = isDarkTheme,
                                onToggleTheme = { salesTaxViewModel.toggleDarkMode(isDarkTheme) },
                                onOpenScanner = { showScanner = true }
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
                            enterTransition = { fadeIn(animationSpec = tween(200)) },
                            exitTransition = { fadeOut(animationSpec = tween(160)) }
                        ) {
                            composable<SalesRoute> {
                                SalesTaxScreen(
                                    viewModel = salesTaxViewModel,
                                    snackbarHostState = snackbarHostState,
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

                    if (showScanner) {
                        PriceScannerDialog(
                            effectiveTaxRate = salesUiState.activeTaxRate,
                            regionLabel = salesUiState.activeRegionLabel,
                            onSelectPrice = { scanned ->
                                salesTaxViewModel.applyScannedPrice(scanned)
                                navController.navigate(SalesRoute) {
                                    popUpTo(navController.graph.startDestinationId) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            onAddToCart = { scanned ->
                                if (salesTaxViewModel.addScannedPriceToCart(scanned)) {
                                    val formatted = NumberFormat.getCurrencyInstance().format(scanned)
                                    coroutineScope.launch {
                                        val res = snackbarHostState.showSnackbar(
                                            message = "Added scanned item ($formatted) to Cart",
                                            actionLabel = "View",
                                            duration = SnackbarDuration.Short
                                        )
                                        if (res == SnackbarResult.ActionPerformed) {
                                            navController.navigate(CartRoute) {
                                                popUpTo(navController.graph.startDestinationId) { saveState = true }
                                                launchSingleTop = true
                                                restoreState = true
                                            }
                                        }
                                    }
                                }
                            },
                            onDismiss = { showScanner = false }
                        )
                    }
                }
            }
        }
    }
}
