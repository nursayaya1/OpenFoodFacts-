package kz.sukaloriya.ui

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import kotlinx.coroutines.launch
import kz.sukaloriya.R
import kz.sukaloriya.core.AppViewModelFactory
import kz.sukaloriya.diary.data.Meal
import kz.sukaloriya.food.FoodScreen
import kz.sukaloriya.home.HomeScreen
import kz.sukaloriya.profile.ProfileScreen
import kz.sukaloriya.profile.ProfileViewModel
import kz.sukaloriya.report.ReportScreen
import kz.sukaloriya.water.WaterScreen

private const val PROFILE_ROUTE = "profile"

/** Қосымшаның негізгі бөлімдері. */
enum class Tab(val route: String, @StringRes val titleRes: Int, @DrawableRes val iconRes: Int) {
    HOME("home", R.string.tab_home, R.drawable.ic_home),
    FOOD("food", R.string.tab_food, R.drawable.ic_food),
    WATER("water", R.string.tab_water, R.drawable.ic_water),
    REPORT("report", R.string.tab_report, R.drawable.ic_report),
}

@Composable
fun AppNavigation() {
    val navController = rememberNavController()
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val showMessage: (Int) -> Unit = { messageRes ->
        scope.launch { snackbar.showSnackbar(context.getString(messageRes)) }
    }
    // Home бетінде «+» басылған тамақ уақыты. Food беті оны ашып, null-ға қайтарады.
    var mealToAdd by rememberSaveable { mutableStateOf<Meal?>(null) }

    val currentEntry by navController.currentBackStackEntryAsState()
    val currentRoute = currentEntry?.destination?.route
    // Белгіше мен профиль беті бір ViewModel-ді қолданады.
    val profileViewModel: ProfileViewModel = viewModel(factory = AppViewModelFactory)
    val profileState by profileViewModel.state.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            AppTopBar(
                currentRoute = currentRoute,
                userName = profileState.profile.name,
                onProfileClick = { navController.navigate(PROFILE_ROUTE) { launchSingleTop = true } },
                onBack = { navController.popBackStack() },
            )
        },
        bottomBar = {
            AppBottomBar(
                currentRoute = currentRoute,
                onSelect = { tab ->
                    // Профиль бөлімнің күйімен бірге сақталып қалмауы үшін алдымен жабылады.
                    if (currentRoute == PROFILE_ROUTE) navController.popBackStack()
                    navController.openTab(tab)
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        // Планшетте мазмұн тым созылмауы үшін ені шектеледі.
        Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.TopCenter) {
            NavHost(
                navController = navController,
                startDestination = Tab.HOME.route,
                modifier = Modifier.widthIn(max = 640.dp),
            ) {
                composable(Tab.HOME.route) {
                    HomeScreen(
                        viewModel = viewModel(factory = AppViewModelFactory),
                        onAddFood = { meal ->
                            mealToAdd = meal
                            navController.openTab(Tab.FOOD)
                        },
                    )
                }
                composable(Tab.FOOD.route) {
                    FoodScreen(
                        mealToAdd = mealToAdd,
                        onMealOpened = { mealToAdd = null },
                        showMessage = showMessage,
                    )
                }
                composable(Tab.WATER.route) { WaterScreen(viewModel(factory = AppViewModelFactory), showMessage) }
                composable(Tab.REPORT.route) { ReportScreen(viewModel(factory = AppViewModelFactory)) }
                composable(PROFILE_ROUTE) { ProfileScreen(profileViewModel) }
            }
        }
    }
}

/** Әр бөлімнің үстінде атауы мен аккаунт белгішесі тұрады. Профильде оның орнына «артқа». */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AppTopBar(currentRoute: String?, userName: String, onProfileClick: () -> Unit, onBack: () -> Unit) {
    val isProfile = currentRoute == PROFILE_ROUTE
    val titleRes = if (isProfile) {
        R.string.profile_title
    } else {
        Tab.entries.find { it.route == currentRoute }?.titleRes ?: R.string.app_name
    }
    TopAppBar(
        title = { Text(stringResource(titleRes)) },
        navigationIcon = {
            if (isProfile) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.action_back))
                }
            }
        },
        actions = {
            if (!isProfile) {
                val description = stringResource(R.string.profile_title)
                IconButton(onClick = onProfileClick, Modifier.semantics { contentDescription = description }) {
                    Avatar(userName, size = 36.dp)
                }
            }
        },
    )
}

@Composable
private fun AppBottomBar(currentRoute: String?, onSelect: (Tab) -> Unit) {
    NavigationBar {
        Tab.entries.forEach { tab ->
            NavigationBarItem(
                selected = currentRoute == tab.route,
                onClick = { onSelect(tab) },
                icon = { Icon(painterResource(tab.iconRes), contentDescription = null) },
                label = { Text(stringResource(tab.titleRes)) },
            )
        }
    }
}

/** Бет ауысқанда ескі беттің күйі сақталады, ал «артқа» басты бетке қайтарады. */
private fun NavHostController.openTab(tab: Tab) {
    navigate(tab.route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}
