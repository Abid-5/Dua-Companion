package com.abid.duacompanion

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.abid.duacompanion.di.AppContainer
import com.abid.duacompanion.navigation.ActivityCollectionRoute
import com.abid.duacompanion.navigation.CustomizeRoute
import com.abid.duacompanion.navigation.DetailRoute
import com.abid.duacompanion.navigation.EditRoute
import com.abid.duacompanion.navigation.HomeRoute
import com.abid.duacompanion.navigation.LibraryRoute
import com.abid.duacompanion.navigation.SettingsRoute
import com.abid.duacompanion.navigation.SlotCollectionRoute
import com.abid.duacompanion.ui.components.AppTab
import com.abid.duacompanion.ui.components.NoorBottomBar
import com.abid.duacompanion.ui.screens.ActivityCollectionScreen
import com.abid.duacompanion.ui.screens.AddEditDuaScreen
import com.abid.duacompanion.ui.screens.AllDuasScreen
import com.abid.duacompanion.ui.screens.CustomizeCardsScreen
import com.abid.duacompanion.ui.screens.DuaDetailScreen
import com.abid.duacompanion.ui.screens.HomeScreen
import com.abid.duacompanion.ui.screens.SettingsScreen
import com.abid.duacompanion.ui.theme.NoorTheme

@Composable
@Preview
fun App(
    startTab: AppTab = AppTab.Home,
    nativeTabBar: Boolean = false,
    onTabRootChanged: (Boolean) -> Unit = {},
) {
    LaunchedEffect(Unit) {
        AppContainer.ensureInitialized()
    }

    val snapshot by AppContainer.repository.snapshot.collectAsState()
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDest = backStackEntry?.destination

    val currentTab: AppTab? = when {
        currentDest == null -> startTab
        currentDest.hasRoute<HomeRoute>() -> AppTab.Home
        currentDest.hasRoute<LibraryRoute>() -> AppTab.Library
        currentDest.hasRoute<SettingsRoute>() -> AppTab.Settings
        else -> null
    }

    val isTabRoot = currentTab != null
    LaunchedEffect(isTabRoot) {
        if (nativeTabBar) {
            onTabRootChanged(isTabRoot)
        }
    }

    val startDestination: Any = when (startTab) {
        AppTab.Home -> HomeRoute
        AppTab.Library -> LibraryRoute
        AppTab.Settings -> SettingsRoute
    }

    NoorTheme(
        arabicFontSize = snapshot.settings.arabicFontSize,
        translationFontSize = snapshot.settings.translationFontSize,
    ) {
        val navHostContent: @Composable () -> Unit = {
            NavHost(
                navController = navController,
                startDestination = startDestination,
                enterTransition = { fadeIn(animationSpec = tween(240)) },
                exitTransition = { fadeOut(animationSpec = tween(180)) },
            ) {
                composable<HomeRoute> {
                    HomeScreen(
                        onOpenCustomize = { navController.navigate(CustomizeRoute) },
                        onOpenDua = { id -> navController.navigate(DetailRoute(id)) },
                        onAddDua = { navController.navigate(EditRoute()) },
                        onOpenActivity = { actId -> navController.navigate(ActivityCollectionRoute(actId)) },
                        onOpenSlot = { slot -> navController.navigate(SlotCollectionRoute(slot.name)) },
                    )
                }
                composable<LibraryRoute> {
                    AllDuasScreen(
                        onOpenDua = { id -> navController.navigate(DetailRoute(id)) },
                    )
                }
                composable<SettingsRoute> {
                    SettingsScreen()
                }
                composable<DetailRoute> { entry ->
                    val route = entry.toRoute<DetailRoute>()
                    DuaDetailScreen(
                        duaId = route.id,
                        onBack = { navController.popBackStack() },
                        onEdit = { id -> navController.navigate(EditRoute(id = id)) },
                        onOpenActivity = { actId -> navController.navigate(ActivityCollectionRoute(actId)) },
                    )
                }
                composable<EditRoute> { entry ->
                    val route = entry.toRoute<EditRoute>()
                    AddEditDuaScreen(
                        duaId = route.id,
                        prefillActivityId = route.activityId,
                        onClose = { navController.popBackStack() },
                        onSaved = { savedId ->
                            if (route.id > 0L) {
                                navController.popBackStack()
                            } else {
                                navController.navigate(DetailRoute(savedId)) {
                                    popUpTo<EditRoute> { inclusive = true }
                                }
                            }
                        },
                        onDeleted = {
                            val poppedToDetail = navController.popBackStack(
                                route = DetailRoute(route.id),
                                inclusive = true,
                            )
                            if (!poppedToDetail) {
                                navController.popBackStack()
                            }
                        },
                    )
                }
                composable<ActivityCollectionRoute> { entry ->
                    val route = entry.toRoute<ActivityCollectionRoute>()
                    ActivityCollectionScreen(
                        activityId = route.activityId,
                        slotKey = null,
                        onBack = { navController.popBackStack() },
                        onOpenDua = { id -> navController.navigate(DetailRoute(id)) },
                        onAddNewDua = { actId -> navController.navigate(EditRoute(activityId = actId)) },
                    )
                }
                composable<SlotCollectionRoute> { entry ->
                    val route = entry.toRoute<SlotCollectionRoute>()
                    ActivityCollectionScreen(
                        activityId = null,
                        slotKey = route.slot,
                        onBack = { navController.popBackStack() },
                        onOpenDua = { id -> navController.navigate(DetailRoute(id)) },
                        onAddNewDua = { _ -> navController.navigate(EditRoute()) },
                    )
                }
                composable<CustomizeRoute> {
                    CustomizeCardsScreen(
                        onBack = { navController.popBackStack() },
                    )
                }
            }
        }

        if (nativeTabBar) {
            Box(modifier = Modifier.fillMaxSize()) {
                navHostContent()
            }
        } else {
            Scaffold(
                bottomBar = {
                    if (currentTab != null) {
                        NoorBottomBar(
                            selectedTab = currentTab,
                            onSelectTab = { target ->
                                val targetRoute: Any = when (target) {
                                    AppTab.Home -> HomeRoute
                                    AppTab.Library -> LibraryRoute
                                    AppTab.Settings -> SettingsRoute
                                }
                                navController.navigate(targetRoute) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                        )
                    }
                },
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(bottom = innerPadding.calculateBottomPadding()),
                ) {
                    navHostContent()
                }
            }
        }
    }
}
