package cool.sink.mobile.ui

import android.net.Uri
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.FactCheck
import androidx.compose.material.icons.automirrored.outlined.FactCheck
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import cool.sink.mobile.AppContainer
import cool.sink.mobile.R
import cool.sink.mobile.data.Settings
import cool.sink.mobile.ui.screens.AnalyticsScreen
import cool.sink.mobile.ui.screens.ConnectScreen
import cool.sink.mobile.ui.screens.LinkCheckScreen
import cool.sink.mobile.ui.screens.LinkEditScreen
import cool.sink.mobile.ui.screens.LinksScreen
import cool.sink.mobile.ui.screens.MigrateScreen
import cool.sink.mobile.ui.screens.RealtimeScreen
import cool.sink.mobile.ui.screens.SettingsScreen
import cool.sink.mobile.ui.theme.SinkTheme

private object Routes {
    const val CONNECT = "connect"
    const val LINKS = "links"
    const val ANALYTICS = "analytics"
    const val REALTIME = "realtime"
    const val CHECK = "check"
    const val MIGRATE = "migrate"
    const val LINK_ANALYTICS = "analytics/link?slug={slug}"
    const val EDIT = "edit?slug={slug}"
    const val SETTINGS = "settings"
}

private val TopLevelRoutes = setOf(
    Routes.LINKS,
    Routes.ANALYTICS,
    Routes.REALTIME,
    Routes.CHECK,
    Routes.MIGRATE,
)

val LocalSettings = compositionLocalOf { Settings() }

@Composable
fun SinkApp(container: AppContainer) {
    val settings by container.settingsStore.settings.collectAsStateWithLifecycle(initialValue = null)

    val current = settings
    if (current == null) {
        val placeholderBg = if (isSystemInDarkTheme()) Color(0xFF101410) else Color(0xFFF6FBF3)
        Box(Modifier.fillMaxSize().background(placeholderBg))
        return
    }

    SinkTheme(
        themeMode = current.themeMode,
        dynamicColor = current.dynamicColor,
        themePalette = current.themePalette,
    ) {
        CompositionLocalProvider(LocalSettings provides current) {
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = MaterialTheme.colorScheme.background,
            ) {
                val navController = rememberNavController()
                val startDestination = remember {
                    if (current.isConnected) Routes.LINKS else Routes.CONNECT
                }
                val backStackEntry by navController.currentBackStackEntryAsState()
                val currentRoute = backStackEntry?.destination?.route
                val showBottomBar = currentRoute in TopLevelRoutes

            Scaffold(
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                bottomBar = {
                    if (showBottomBar) {
                        NavigationBar {
                            val linkSelected = backStackEntry?.destination?.hierarchy?.any { it.route == Routes.LINKS } == true
                            val analyticsSelected = backStackEntry?.destination?.hierarchy?.any { it.route == Routes.ANALYTICS } == true
                            val realtimeSelected = backStackEntry?.destination?.hierarchy?.any { it.route == Routes.REALTIME } == true
                            val checkSelected = backStackEntry?.destination?.hierarchy?.any { it.route == Routes.CHECK } == true
                            val migrateSelected = backStackEntry?.destination?.hierarchy?.any { it.route == Routes.MIGRATE } == true

                            NavigationBarItem(
                                selected = linkSelected,
                                onClick = {
                                    navController.navigate(Routes.LINKS) {
                                        popUpTo(navController.graph.findStartDestination().id) {
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (linkSelected) Icons.Filled.Link else Icons.Outlined.Link,
                                        contentDescription = null,
                                    )
                                },
                                label = {
                                    Text(
                                        text = stringResource(R.string.nav_links),
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                },
                            )
                            NavigationBarItem(
                                selected = analyticsSelected,
                                onClick = {
                                    navController.navigate(Routes.ANALYTICS) {
                                        popUpTo(navController.graph.findStartDestination().id) {
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (analyticsSelected) Icons.Filled.Analytics else Icons.Outlined.Analytics,
                                        contentDescription = null,
                                    )
                                },
                                label = {
                                    Text(
                                        text = stringResource(R.string.nav_analytics),
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                },
                            )
                            NavigationBarItem(
                                selected = realtimeSelected,
                                onClick = {
                                    navController.navigate(Routes.REALTIME) {
                                        popUpTo(navController.graph.findStartDestination().id) {
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (realtimeSelected) Icons.Filled.Bolt else Icons.Outlined.Bolt,
                                        contentDescription = null,
                                    )
                                },
                                label = {
                                    Text(
                                        text = stringResource(R.string.nav_realtime),
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                },
                            )
                            NavigationBarItem(
                                selected = checkSelected,
                                onClick = {
                                    navController.navigate(Routes.CHECK) {
                                        popUpTo(navController.graph.findStartDestination().id) {
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (checkSelected) Icons.AutoMirrored.Filled.FactCheck else Icons.AutoMirrored.Outlined.FactCheck,
                                        contentDescription = null,
                                    )
                                },
                                label = {
                                    Text(
                                        text = stringResource(R.string.nav_check),
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                },
                            )
                            NavigationBarItem(
                                selected = migrateSelected,
                                onClick = {
                                    navController.navigate(Routes.MIGRATE) {
                                        popUpTo(navController.graph.findStartDestination().id) {
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (migrateSelected) Icons.Filled.Storage else Icons.Outlined.Storage,
                                        contentDescription = null,
                                    )
                                },
                                label = {
                                    Text(
                                        text = stringResource(R.string.nav_migrate),
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                },
                            )
                        }
                    }
                },
            ) { innerPadding ->
                NavHost(
                    navController = navController,
                    startDestination = startDestination,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .consumeWindowInsets(innerPadding),
                    enterTransition = {
                        if (targetState.destination.route in TopLevelRoutes && initialState.destination.route in TopLevelRoutes) {
                            fadeIn(animationSpec = tween(180))
                        } else {
                            slideInHorizontally(animationSpec = tween(240)) { fullWidth -> fullWidth }
                        }
                    },
                    exitTransition = {
                        if (targetState.destination.route in TopLevelRoutes && initialState.destination.route in TopLevelRoutes) {
                            fadeOut(animationSpec = tween(150))
                        } else {
                            slideOutHorizontally(animationSpec = tween(240)) { fullWidth -> -fullWidth / 4 } +
                                fadeOut(animationSpec = tween(180))
                        }
                    },
                    popEnterTransition = {
                        if (targetState.destination.route in TopLevelRoutes && initialState.destination.route in TopLevelRoutes) {
                            fadeIn(animationSpec = tween(180))
                        } else {
                            slideInHorizontally(animationSpec = tween(240)) { fullWidth -> -fullWidth / 4 } +
                                fadeIn(animationSpec = tween(180))
                        }
                    },
                    popExitTransition = {
                        if (targetState.destination.route in TopLevelRoutes && initialState.destination.route in TopLevelRoutes) {
                            fadeOut(animationSpec = tween(150))
                        } else {
                            slideOutHorizontally(animationSpec = tween(240)) { fullWidth -> fullWidth }
                        }
                    },
                ) {
                    composable(Routes.CONNECT) {
                        ConnectScreen(
                            repository = container.repository,
                            onConnected = {
                                navController.navigate(Routes.LINKS) {
                                    popUpTo(Routes.CONNECT) { inclusive = true }
                                    launchSingleTop = true
                                }
                            },
                        )
                    }

                    composable(Routes.LINKS) { entry ->
                        val refreshSignal by entry.savedStateHandle
                            .getStateFlow("links_refresh", false)
                            .collectAsStateWithLifecycle()
                        LinksScreen(
                            repository = container.repository,
                            refreshSignal = refreshSignal,
                            onRefreshHandled = { entry.savedStateHandle["links_refresh"] = false },
                            onCreate = { navController.navigate("edit") },
                            onEdit = { slug ->
                                navController.navigate("edit?slug=${Uri.encode(slug)}")
                            },
                            onAnalytics = { slug ->
                                navController.navigate("analytics/link?slug=${Uri.encode(slug)}")
                            },
                            onSettings = { navController.navigate(Routes.SETTINGS) },
                        )
                    }

                    composable(Routes.ANALYTICS) {
                        AnalyticsScreen(
                            repository = container.repository,
                            onSettings = { navController.navigate(Routes.SETTINGS) },
                            onOpenLinkAnalytics = { slug ->
                                navController.navigate("analytics/link?slug=${Uri.encode(slug)}")
                            },
                        )
                    }

                    composable(Routes.REALTIME) {
                        RealtimeScreen(
                            repository = container.repository,
                            onSettings = { navController.navigate(Routes.SETTINGS) },
                            onOpenLinkAnalytics = { slug ->
                                navController.navigate("analytics/link?slug=${Uri.encode(slug)}")
                            },
                        )
                    }

                    composable(Routes.CHECK) {
                        LinkCheckScreen(
                            repository = container.repository,
                            onSettings = { navController.navigate(Routes.SETTINGS) },
                            onEditLink = { slug ->
                                navController.navigate("edit?slug=${Uri.encode(slug)}")
                            },
                            onAnalyticsLink = { slug ->
                                navController.navigate("analytics/link?slug=${Uri.encode(slug)}")
                            },
                        )
                    }

                    composable(Routes.MIGRATE) {
                        MigrateScreen(
                            repository = container.repository,
                            onSettings = { navController.navigate(Routes.SETTINGS) },
                        )
                    }

                    composable(
                        route = Routes.LINK_ANALYTICS,
                        arguments = listOf(
                            navArgument("slug") {
                                type = NavType.StringType
                                nullable = false
                            },
                        ),
                    ) { entry ->
                        val slug = entry.arguments?.getString("slug").orEmpty()
                        val refreshSignal by entry.savedStateHandle
                            .getStateFlow("links_refresh", false)
                            .collectAsStateWithLifecycle()
                        AnalyticsScreen(
                            repository = container.repository,
                            slug = slug,
                            refreshSignal = refreshSignal,
                            onRefreshHandled = { entry.savedStateHandle["links_refresh"] = false },
                            onBack = { navController.popBackStack() },
                            onEditLink = { targetSlug ->
                                navController.navigate("edit?slug=${Uri.encode(targetSlug)}")
                            },
                        )
                    }

                    composable(
                        route = Routes.EDIT,
                        arguments = listOf(
                            navArgument("slug") {
                                type = NavType.StringType
                                nullable = true
                                defaultValue = null
                            },
                        ),
                    ) { entry ->
                        val slug = entry.arguments?.getString("slug")
                        LinkEditScreen(
                            repository = container.repository,
                            slug = slug,
                            onBack = { navController.popBackStack() },
                            onSaved = {
                                navController.previousBackStackEntry
                                    ?.savedStateHandle
                                    ?.set("links_refresh", true)
                                navController.popBackStack()
                            },
                        )
                    }

                    composable(Routes.SETTINGS) {
                        SettingsScreen(
                            repository = container.repository,
                            settingsStore = container.settingsStore,
                            onBack = { navController.popBackStack() },
                            onDisconnected = {
                                navController.navigate(Routes.CONNECT) {
                                    popUpTo(0) { inclusive = true }
                                    launchSingleTop = true
                                }
                            },
                        )
                    }
                }
            }
        }
        }
    }
}
