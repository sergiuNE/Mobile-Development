package be.ap.nowaste.ui.navigation

import androidx.activity.compose.LocalActivity
import androidx.annotation.StringRes
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import be.ap.nowaste.MainActivity
import be.ap.nowaste.R
import be.ap.nowaste.data.auth.UserRole
import be.ap.nowaste.ui.auth.LoginScreen
import be.ap.nowaste.ui.auth.RegisterScreen
import be.ap.nowaste.ui.bagdetail.BagDetailScreen
import be.ap.nowaste.ui.discover.DiscoverScreen
import be.ap.nowaste.ui.discover.DiscoverViewModel
import be.ap.nowaste.ui.discover.MapScreen
import be.ap.nowaste.ui.favorites.FavoritesScreen
import be.ap.nowaste.ui.merchant.MerchantHomeScreen
import be.ap.nowaste.ui.orders.OrdersScreen
import be.ap.nowaste.ui.orders.OrdersViewModel
import be.ap.nowaste.ui.profile.ProfileScreen

private data class TopLevelDestination(
    val route: Any,
    @StringRes val label: Int,
    val icon: ImageVector,
)

private val customerDestinations = listOf(
    TopLevelDestination(Discover, R.string.nav_discover, Icons.Filled.Search),
    TopLevelDestination(BagsMap, R.string.nav_map, Icons.Filled.Place),
    TopLevelDestination(Orders, R.string.nav_orders, Icons.AutoMirrored.Filled.List),
    TopLevelDestination(Favorites, R.string.nav_favorites, Icons.Filled.Favorite),
)

private fun UserRole.homeRoute(): Any = when (this) {
    UserRole.CUSTOMER -> CustomerHome
    UserRole.MERCHANT -> MerchantHome
}

@Composable
fun NoWasteApp(appViewModel: AppViewModel = viewModel()) {
    val state by appViewModel.uiState.collectAsStateWithLifecycle()

    when (val current = state) {
        AppUiState.Loading -> LoadingScreen()
        is AppUiState.Error -> ErrorScreen(current.message, onRetry = appViewModel::loadSession)
        AppUiState.LoggedOut -> AppNavHost(startDestination = Login, onLogout = appViewModel::logout)
        is AppUiState.LoggedIn -> AppNavHost(startDestination = current.role.homeRoute(), onLogout = appViewModel::logout)
    }
}

@Composable
private fun AppNavHost(startDestination: Any, onLogout: () -> Unit) {
    val navController = rememberNavController()

    fun goHome(role: UserRole) = navController.navigate(role.homeRoute()) {
        // Login and register must not stay on the back stack
        popUpTo(navController.graph.id) { inclusive = true }
    }

    fun logout() {
        onLogout()
        navController.navigate(Login) {
            popUpTo(navController.graph.id) { inclusive = true }
        }
    }

    NavHost(
        navController = navController,
        startDestination = startDestination,
        enterTransition = { fadeIn(tween(SCREEN_FADE_MS)) },
        exitTransition = { fadeOut(tween(SCREEN_FADE_MS)) },
    ) {
        composable<Login> {
            LoginScreen(
                onLoggedIn = ::goHome,
                onRegisterClick = { navController.navigate(Register) { launchSingleTop = true } },
            )
        }
        composable<Register> {
            RegisterScreen(
                onRegistered = ::goHome,
                onLoginClick = { navController.popBackStack() },
            )
        }
        val openProfile = { navController.navigate(Profile) { launchSingleTop = true } }
        composable<CustomerHome> { CustomerHome(onProfile = openProfile) }
        composable<MerchantHome> { MerchantHomeScreen(onProfile = openProfile) }
        composable<Profile> { ProfileScreen(onBack = { navController.popBackStack() }, onLogout = ::logout) }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CustomerHome(onProfile: () -> Unit) {
    val navController = rememberNavController()
    // Created here, not per tab: list and map share the location, the bags and the filters
    val discoverViewModel: DiscoverViewModel = viewModel()
    // Also created here: the reservations stay in sync on every tab, so the pickup reminders are right without opening Orders
    val ordersViewModel: OrdersViewModel = viewModel()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination
    val isBagDetail = currentDestination?.hasRoute(BagDetail::class) == true
    val openBag = { bagId: String -> navController.navigate(BagDetail(bagId)) }

    fun openTab(route: Any) = navController.navigate(route) {
        popUpTo(navController.graph.findStartDestination().id) {
            saveState = true
        }
        launchSingleTop = true
        restoreState = true
    }

    // Opened from a pickup reminder. The extra is removed, so a rotation does not go to Orders again
    val intent = LocalActivity.current?.intent
    LaunchedEffect(intent) {
        if (intent?.getBooleanExtra(MainActivity.EXTRA_OPEN_ORDERS, false) == true) {
            intent.removeExtra(MainActivity.EXTRA_OPEN_ORDERS)
            openTab(Orders)
        }
    }

    // The detail gets the whole screen; back returns to the list or the map
    val tabs = if (isBagDetail) emptyList() else customerDestinations.map { destination ->
        NavigationTab(
            label = destination.label,
            icon = destination.icon,
            selected = currentDestination?.hasRoute(destination.route::class) == true,
            onClick = { openTab(destination.route) },
        )
    }

    NavigationScaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text(stringResource(R.string.app_name), color = MaterialTheme.colorScheme.primary) },
                navigationIcon = {
                    if (isBagDetail) {
                        IconButton(onClick = { navController.popBackStack() }) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                        }
                    }
                },
                actions = { ProfileButton(onProfile) },
            )
        },
        tabs = tabs,
    ) {
        NavHost(
            navController = navController,
            startDestination = Discover,
            enterTransition = { fadeIn(tween(SCREEN_FADE_MS)) },
            exitTransition = { fadeOut(tween(SCREEN_FADE_MS)) },
        ) {
            composable<Discover> { DiscoverScreen(discoverViewModel, onBagClick = openBag) }
            composable<BagsMap> { MapScreen(discoverViewModel, onBagClick = openBag) }
            composable<Orders> { OrdersScreen(ordersViewModel) }
            composable<Favorites> { FavoritesScreen(discoverViewModel, onBagClick = openBag) }
            composable<BagDetail> { BagDetailScreen(onDone = { navController.popBackStack() }) }
        }
    }
}

/** Opens the profile; logging out happens there. */
@Composable
fun ProfileButton(onClick: () -> Unit) {
    IconButton(onClick = onClick) {
        Icon(Icons.Filled.AccountCircle, contentDescription = stringResource(R.string.profile_title))
    }
}

@Composable
private fun LoadingScreen() {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator()
    }
}

@Composable
private fun ErrorScreen(@StringRes message: Int, onRetry: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(stringResource(message), textAlign = TextAlign.Center)
        Button(onClick = onRetry) { Text(stringResource(R.string.retry)) }
    }
}
