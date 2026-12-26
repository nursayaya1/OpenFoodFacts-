package kz.sukaloriya.ui

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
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
import androidx.compose.ui.unit.dp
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
import kz.sukaloriya.water.WaterScreen

/** Қосымшаның үш негізгі бөлімі. */
enum class Tab(val route: String, @StringRes val titleRes: Int, @DrawableRes val iconRes: Int) {
    HOME("home", R.string.tab_home, R.drawable.ic_home),
    FOOD("food", R.string.tab_food, R.drawable.ic_food),
    WATER("water", R.string.tab_water, R.drawable.ic_water),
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
    Scaffold(
        bottomBar = {
            AppBottomBar(
                currentRoute = currentEntry?.destination?.route,
                onSelect = { navController.openTab(it) },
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
            }
        }
    }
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
