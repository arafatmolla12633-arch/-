package com.example.ui.navigation

import android.Manifest
import android.app.Application
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.LocationCity
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.outlined.Emergency
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LocalShipping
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.R
import com.example.data.EmergencyCategory
import com.example.data.performSignOut
import com.example.ui.screens.AdminPanelScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CourierScreen
import com.example.ui.screens.EmergencyScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.MarketplaceScreen
import com.example.ui.screens.SocialScreen
import com.example.ui.screens.VillageInfoScreen
import com.example.notifications.NoticeCheckWorker
import com.example.notifications.NoticeNotificationHelper
import com.example.ui.theme.LocalAmarGramColors
import com.example.ui.viewmodel.AmarGramViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth

const val ROUTE_HOME = "home"
const val ROUTE_EMERGENCY = "emergency"
const val ROUTE_MARKETPLACE = "marketplace"
const val ROUTE_COURIER = "courier"
const val ROUTE_VILLAGE_INFO = "village_info"
const val ROUTE_SOCIAL = "social"
const val ROUTE_ADMIN = "admin"

enum class AmarGramDestination(
    val route: String,
    @param:StringRes val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
) {
    HOME(ROUTE_HOME, R.string.nav_home, Icons.Filled.Home, Icons.Outlined.Home, "nav_home"),
    EMERGENCY(ROUTE_EMERGENCY, R.string.nav_emergency, Icons.Filled.Emergency, Icons.Outlined.Emergency, "nav_emergency"),
    MARKETPLACE(ROUTE_MARKETPLACE, R.string.nav_marketplace, Icons.Filled.Storefront, Icons.Outlined.Storefront, "nav_marketplace"),
    COURIER(ROUTE_COURIER, R.string.nav_courier, Icons.Filled.LocalShipping, Icons.Outlined.LocalShipping, "nav_courier"),
    VILLAGE_INFO(ROUTE_VILLAGE_INFO, R.string.nav_village_info, Icons.Filled.LocationCity, Icons.Outlined.LocationCity, "nav_village_info"),
}

@Composable
fun AmarGramApp() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
    } else {
        val uid = user.uid
        val context = LocalContext.current
        val scope = rememberCoroutineScope()
        val credentialManager = remember(context) { CredentialManager.create(context) }

        val notificationPermLauncher = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.RequestPermission(),
        ) { /* Handled gracefully; notifications fire whenever OS permission is enabled */ }

        LaunchedEffect(uid) {
            NoticeNotificationHelper.createNotificationChannel(context)
            NoticeCheckWorker.schedule(context)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                !NoticeNotificationHelper.hasNotificationPermission(context)
            ) {
                notificationPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }

        key(uid) {
            val vm: AmarGramViewModel = viewModel(
                key = uid,
                factory = viewModelFactory {
                    initializer {
                        AmarGramViewModel(context.applicationContext as Application, uid)
                    }
                }
            )
            AmarGramMainContent(
                viewModel = vm,
                onSignOut = {
                    NoticeCheckWorker.cancel(context)
                    performSignOut(credentialManager, scope) {
                        currentUser = null
                    }
                },
            )
        }
    }
}

@Composable
private fun AmarGramMainContent(
    viewModel: AmarGramViewModel,
    onSignOut: () -> Unit,
) {
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: ROUTE_HOME

    val emergencyState by viewModel.emergencyState.collectAsStateWithLifecycle()
    val marketplaceState by viewModel.marketplaceState.collectAsStateWithLifecycle()
    val villageInfoState by viewModel.villageInfoState.collectAsStateWithLifecycle()
    val courierState by viewModel.courierState.collectAsStateWithLifecycle()
    val socialState by viewModel.socialState.collectAsStateWithLifecycle()
    val isAdminMode by viewModel.isAdminMode.collectAsStateWithLifecycle()
    val isSeeding by viewModel.isSeeding.collectAsStateWithLifecycle()

    var pendingMarketProductId by remember { mutableStateOf<String?>(null) }
    var pendingSocialTab by remember { mutableIntStateOf(0) }

    LaunchedEffect(Unit) {
        viewModel.snackbarMessage.collect { msg -> snackbarHostState.showSnackbar(msg) }
    }

    val navigateTo: (String) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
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
                if (!useNavigationRail && currentRoute != ROUTE_SOCIAL && currentRoute != ROUTE_ADMIN) {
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
                                icon = { Icon(if (selected) dest.selectedIcon else dest.unselectedIcon, contentDescription = stringResource(dest.labelRes)) },
                                label = { Text(stringResource(dest.labelRes), style = MaterialTheme.typography.labelSmall, maxLines = 1) },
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
            Row(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                if (useNavigationRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                        modifier = Modifier.fillMaxHeight().windowInsetsPadding(WindowInsets.statusBars),
                    ) {
                        AmarGramDestination.entries.forEach { dest ->
                            val selected = currentRoute == dest.route
                            val isEmergency = dest == AmarGramDestination.EMERGENCY
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTo(dest.route) },
                                icon = { Icon(if (selected) dest.selectedIcon else dest.unselectedIcon, contentDescription = stringResource(dest.labelRes)) },
                                label = { Text(stringResource(dest.labelRes), style = MaterialTheme.typography.labelSmall, maxLines = 1) },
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

                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                    NavHost(navController = navController, startDestination = ROUTE_HOME, modifier = Modifier.fillMaxSize()) {
                        composable(ROUTE_HOME) {
                            HomeScreen(
                                villageState = villageInfoState,
                                featuredProducts = marketplaceState.allListings,
                                isAdminMode = isAdminMode,
                                onOpenEmergency = { category ->
                                    viewModel.selectEmergencyCategory(category ?: EmergencyCategory.ALL)
                                    navigateTo(ROUTE_EMERGENCY)
                                },
                                onOpenMarketplace = { productId ->
                                    pendingMarketProductId = productId
                                    navigateTo(ROUTE_MARKETPLACE)
                                },
                                onOpenCourier = { navigateTo(ROUTE_COURIER) },
                                onOpenVillageInfo = { navigateTo(ROUTE_VILLAGE_INFO) },
                                onOpenSocial = { tab ->
                                    pendingSocialTab = tab
                                    navController.navigate(ROUTE_SOCIAL) { launchSingleTop = true }
                                },
                                onOpenAdmin = {
                                    navController.navigate(ROUTE_ADMIN) { launchSingleTop = true }
                                },
                                onSaveNotice = viewModel::saveNotice,
                                onDeleteNotice = viewModel::deleteNotice,
                                onShowMessage = viewModel::showMessage,
                            )
                        }
                        composable(ROUTE_EMERGENCY) {
                            EmergencyScreen(
                                uiState = emergencyState,
                                isAdminMode = isAdminMode,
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
                                courierFeeInside = courierState.profile.insideUnionFee,
                                initialSelectedProductId = pendingMarketProductId,
                                onClearInitialSelected = { pendingMarketProductId = null },
                                onSelectCategory = viewModel::selectMarketCategory,
                                onSelectShopCategory = viewModel::selectShopCategory,
                                onQueryChange = viewModel::updateMarketQuery,
                                onToggleHideSold = viewModel::toggleHideSold,
                                onSaveShop = viewModel::saveShop,
                                onDeleteShop = viewModel::deleteShop,
                                onPostProduct = viewModel::postProduct,
                                onToggleProductSold = viewModel::toggleProductSold,
                                onDeleteProduct = viewModel::deleteProduct,
                                onPlaceOrder = viewModel::placeOrder,
                                onDeleteOrder = viewModel::deleteOrder,
                                onShowMessage = viewModel::showMessage,
                            )
                        }
                        composable(ROUTE_COURIER) {
                            CourierScreen(
                                uiState = courierState,
                                isAdminMode = isAdminMode,
                                onSaveProfile = viewModel::saveCourierProfile,
                                onSaveRate = viewModel::saveCourierRate,
                                onDeleteRate = viewModel::deleteCourierRate,
                                onBookParcel = viewModel::bookCourierParcel,
                                onAdvanceStatus = viewModel::advanceBookingStatus,
                                onDeleteBooking = viewModel::deleteCourierBooking,
                                onShowMessage = viewModel::showMessage,
                            )
                        }
                        composable(ROUTE_VILLAGE_INFO) {
                            VillageInfoScreen(
                                uiState = villageInfoState,
                                isAdminMode = isAdminMode,
                                onSelectCategory = viewModel::selectVillageCategory,
                                onQueryChange = viewModel::updateVillageQuery,
                                onVillagePopQueryChange = viewModel::updateVillagePopQuery,
                                onSaveProfile = viewModel::saveUnionProfile,
                                onSavePlace = viewModel::savePlace,
                                onDeletePlace = viewModel::deletePlace,
                                onSaveVillagePop = viewModel::saveVillagePopulation,
                                onDeleteVillagePop = viewModel::deleteVillagePopulation,
                                onShowMessage = viewModel::showMessage,
                            )
                        }
                        composable(ROUTE_SOCIAL) {
                            SocialScreen(
                                uiState = socialState,
                                isAdminMode = isAdminMode,
                                unionContacts = emergencyState.contacts.filter { it.category == EmergencyCategory.REPRESENTATIVE },
                                initialTab = pendingSocialTab,
                                onNavigateBack = { navController.popBackStack() },
                                onSaveProfile = viewModel::saveSocialProfile,
                                onAddPost = viewModel::addSocialPost,
                                onToggleLike = viewModel::toggleLikeSocialPost,
                                onOpenPostComments = viewModel::openPostComments,
                                onAddComment = viewModel::addCommentToSocialPost,
                                onDeletePost = viewModel::deleteSocialPost,
                                onOpenChatWith = viewModel::openChatWith,
                                onSendChatMessage = viewModel::sendChatMessage,
                                onSignOut = onSignOut,
                                onShowMessage = viewModel::showMessage,
                            )
                        }
                        composable(ROUTE_ADMIN) {
                            AdminPanelScreen(
                                isAdminMode = isAdminMode,
                                currentUserEmail = viewModel.currentUserEmail,
                                isSeeding = isSeeding,
                                noticesCount = villageInfoState.notices.size,
                                emergencyCount = emergencyState.totalCount,
                                villagesCount = villageInfoState.villagePopulations.size,
                                placesCount = villageInfoState.allPlaces.size,
                                shopsCount = marketplaceState.allShops.size,
                                productsCount = marketplaceState.totalCount,
                                bookingsCount = courierState.bookings.size,
                                postsCount = socialState.posts.size,
                                onSeedDefaults = viewModel::seedDefaultsToCloud,
                                onSignOut = onSignOut,
                                onOpenHomeNotices = { navigateTo(ROUTE_HOME) },
                                onOpenEmergency = { navigateTo(ROUTE_EMERGENCY) },
                                onOpenVillageInfo = { navigateTo(ROUTE_VILLAGE_INFO) },
                                onOpenCourier = { navigateTo(ROUTE_COURIER) },
                                onOpenMarketplace = { navigateTo(ROUTE_MARKETPLACE) },
                                onOpenSocial = {
                                    pendingSocialTab = 0
                                    navController.navigate(ROUTE_SOCIAL) { launchSingleTop = true }
                                },
                                onBack = { navController.popBackStack() },
                            )
                        }
                    }
                }
            }
        }
    }
}
