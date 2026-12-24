package com.example.ui.navigation

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Emergency
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocationCity
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.outlined.Emergency
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LocationCity
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.R
import com.example.data.EmergencyCategory
import com.example.ui.screens.EmergencyScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.MarketplaceScreen
import com.example.ui.screens.VillageInfoScreen
import com.example.ui.theme.LocalAmarGramColors
import com.example.ui.viewmodel.AmarGramViewModel

const val ROUTE_HOME = "home"
const val ROUTE_EMERGENCY = "emergency"
const val ROUTE_MARKETPLACE = "marketplace"
const val ROUTE_VILLAGE_INFO = "village_info"

enum class AmarGramDestination(
    val route: String,
    @param:StringRes val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
) {
    HOME(
        route = ROUTE_HOME,
        labelRes = R.string.nav_home,
        selectedIcon = Icons.Filled.Home,
        unselectedIcon = Icons.Outlined.Home,
        testTag = "nav_home",
    ),
    EMERGENCY(
        route = ROUTE_EMERGENCY,
        labelRes = R.string.nav_emergency,
        selectedIcon = Icons.Filled.Emergency,
        unselectedIcon = Icons.Outlined.Emergency,
        testTag = "nav_emergency",
    ),
    MARKETPLACE(
        route = ROUTE_MARKETPLACE,
        labelRes = R.string.nav_marketplace,
        selectedIcon = Icons.Filled.Storefront,
        unselectedIcon = Icons.Outlined.Storefront,
        testTag = "nav_marketplace",
    ),
    VILLAGE_INFO(
        route = ROUTE_VILLAGE_INFO,
        labelRes = R.string.nav_village_info,
        selectedIcon = Icons.Filled.LocationCity,
        unselectedIcon = Icons.Outlined.LocationCity,
        testTag = "nav_village_info",
    ),
}

@Composable
fun AmarGramApp(
    viewModel: AmarGramViewModel = viewModel(),
) {
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: ROUTE_HOME

    val emergencyState by viewModel.emergencyState.collectAsStateWithLifecycle()
    val marketplaceState by viewModel.marketplaceState.collectAsStateWithLifecycle()
    val villageInfoState by viewModel.villageInfoState.collectAsStateWithLifecycle()

    var pendingMarketProductId by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        viewModel.snackbarMessage.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    val navigateTo: (String) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    val extraColors = LocalAmarGramColors.current

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavigationRail = maxWidth >= 600.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (!useNavigationRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                        tonalElevation = 3.dp,
                        windowInsets = WindowInsets.navigationBars,
                    ) {
                        AmarGramDestination.entries.forEach { dest ->
                            val selected = currentRoute == dest.route
                            val isEmergency = dest == AmarGramDestination.EMERGENCY
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTo(dest.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = stringResource(dest.labelRes),
                                    )
                                },
                                label = {
                                    Text(
                                        text = stringResource(dest.labelRes),
                                        style = MaterialTheme.typography.labelMedium,
                                        maxLines = 1,
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = if (isEmergency) extraColors.emergency else MaterialTheme.colorScheme.primary,
                                    selectedTextColor = if (isEmergency) extraColors.emergency else MaterialTheme.colorScheme.primary,
                                    indicatorColor = if (isEmergency) extraColors.emergencyContainer else MaterialTheme.colorScheme.primaryContainer,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                ),
                                modifier = Modifier.testTag(dest.testTag),
                            )
                        }
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (useNavigationRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                        modifier = Modifier
                            .fillMaxHeight()
                            .windowInsetsPadding(WindowInsets.statusBars),
                    ) {
                        AmarGramDestination.entries.forEach { dest ->
                            val selected = currentRoute == dest.route
                            val isEmergency = dest == AmarGramDestination.EMERGENCY
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTo(dest.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = stringResource(dest.labelRes),
                                    )
                                },
                                label = {
                                    Text(
                                        text = stringResource(dest.labelRes),
                                        style = MaterialTheme.typography.labelSmall,
                                        maxLines = 1,
                                    )
                                },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = if (isEmergency) extraColors.emergency else MaterialTheme.colorScheme.primary,
                                    selectedTextColor = if (isEmergency) extraColors.emergency else MaterialTheme.colorScheme.primary,
                                    indicatorColor = if (isEmergency) extraColors.emergencyContainer else MaterialTheme.colorScheme.primaryContainer,
                                ),
                                modifier = Modifier.testTag(dest.testTag),
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    NavHost(
                        navController = navController,
                        startDestination = ROUTE_HOME,
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        composable(ROUTE_HOME) {
                            HomeScreen(
                                villageState = villageInfoState,
                                featuredProducts = marketplaceState.listings,
                                onOpenEmergency = { category ->
                                    if (category != null) {
                                        viewModel.selectEmergencyCategory(category)
                                    } else {
                                        viewModel.selectEmergencyCategory(EmergencyCategory.ALL)
                                    }
                                    navigateTo(ROUTE_EMERGENCY)
                                },
                                onOpenMarketplace = { productId ->
                                    pendingMarketProductId = productId
                                    navigateTo(ROUTE_MARKETPLACE)
                                },
                                onOpenVillageInfo = { navigateTo(ROUTE_VILLAGE_INFO) },
                                onShowMessage = viewModel::showMessage,
                            )
                        }

                        composable(ROUTE_EMERGENCY) {
                            EmergencyScreen(
                                uiState = emergencyState,
                                onSelectCategory = viewModel::selectEmergencyCategory,
                                onQueryChange = viewModel::updateEmergencyQuery,
                                onToggleFavoritesOnly = viewModel::toggleShowFavoritesOnly,
                                onToggleFavoriteContact = viewModel::toggleFavoriteContact,
                                onSaveContact = viewModel::saveEmergencyContact,
                                onDeleteContact = viewModel::deleteEmergencyContact,
                                onShowMessage = viewModel::showMessage,
                            )
                        }

                        composable(ROUTE_MARKETPLACE) {
                            MarketplaceScreen(
                                uiState = marketplaceState,
                                initialSelectedProductId = pendingMarketProductId,
                                onClearInitialSelected = { pendingMarketProductId = null },
                                onSelectCategory = viewModel::selectMarketCategory,
                                onQueryChange = viewModel::updateMarketQuery,
                                onToggleHideSold = viewModel::toggleHideSold,
                                onPostProduct = viewModel::postProduct,
                                onToggleProductSold = viewModel::toggleProductSold,
                                onDeleteProduct = viewModel::deleteProduct,
                                onShowMessage = viewModel::showMessage,
                            )
                        }

                        composable(ROUTE_VILLAGE_INFO) {
                            VillageInfoScreen(
                                uiState = villageInfoState,
                                onSelectCategory = viewModel::selectVillageCategory,
                                onQueryChange = viewModel::updateVillageQuery,
                                onShowMessage = viewModel::showMessage,
                            )
                        }
                    }
                }
            }
        }
    }
}
