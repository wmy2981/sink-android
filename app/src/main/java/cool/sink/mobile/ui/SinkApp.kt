package cool.sink.mobile.ui

import android.net.Uri
import androidx.annotation.StringRes
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.FactCheck
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import cool.sink.mobile.AppContainer
import cool.sink.mobile.R
import cool.sink.mobile.data.Settings
import cool.sink.mobile.ui.layout.LocalAppWidthClass
import cool.sink.mobile.ui.layout.rememberAppWidthClass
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

private data class TopLevelDestination(
    val route: String,
    @StringRes val labelRes: Int,
    val icon: ImageVector,
)

private val TopLevelDestinations = listOf(
    TopLevelDestination(Routes.LINKS, R.string.nav_links, Icons.Rounded.Link),
    TopLevelDestination(Routes.ANALYTICS, R.string.nav_analytics, Icons.Rounded.Analytics),
    TopLevelDestination(Routes.REALTIME, R.string.nav_realtime, Icons.Rounded.Bolt),
    TopLevelDestination(Routes.CHECK, R.string.nav_check, Icons.AutoMirrored.Rounded.FactCheck),
    TopLevelDestination(Routes.MIGRATE, R.string.nav_migrate, Icons.Rounded.Storage),
)

private val TopLevelRoutes = TopLevelDestinations.mapTo(HashSet()) { it.route }

val LocalSettings = compositionLocalOf { Settings() }

private fun NavHostController.navigateTopLevel(route: String) {
    navigate(route) {
        popUpTo(graph.findStartDestination().id) {
            saveState = true
        }
        launchSingleTop = true
        restoreState = true
    }
}

@Composable
fun SinkApp(container: AppContainer) {
    val settings by container.settingsStore.settings.collectAsStateWithLifecycle(initialValue = null)

    val current = settings
    if (current == null) {
        val placeholderBg = if (isSystemInDarkTheme()) Color(0xFF101410) else Color(0xFFF6FBF3)
        Box(Modifier.fillMaxSize().background(placeholderBg))
        return
    }

    val widthClass = rememberAppWidthClass()

    SinkTheme(
        themeMode = current.themeMode,
        dynamicColor = current.dynamicColor,
        themePalette = current.themePalette,
    ) {
        CompositionLocalProvider(
            LocalSettings provides current,
            LocalAppWidthClass provides widthClass,
        ) {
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
                val showTopLevelNav = currentRoute in TopLevelRoutes
                val useNavigationRail = widthClass.isWide && showTopLevelNav

                Scaffold(
                    contentWindowInsets = WindowInsets(0, 0, 0, 0),
                    bottomBar = {
                        if (showTopLevelNav && !widthClass.isWide) {
                            NavigationBar {
                                TopLevelDestinations.forEach { destination ->
                                    val selected = backStackEntry?.destination?.hierarchy?.any {
                                        it.route == destination.route
                                    } == true
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { navController.navigateTopLevel(destination.route) },
                                        icon = {
                                            Icon(
                                                imageVector = destination.icon,
                                                contentDescription = null,
                                            )
                                        },
                                        label = {
                                            Text(
                                                text = stringResource(destination.labelRes),
                                                maxLines = 1,
                                                softWrap = false,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        },
                                    )
                                }
                            }
                        }
                    },
                ) { innerPadding ->
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                            .consumeWindowInsets(innerPadding),
                    ) {
                        if (useNavigationRail) {
                            NavigationRail(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                            ) {
                                TopLevelDestinations.forEach { destination ->
                                    val selected = backStackEntry?.destination?.hierarchy?.any {
                                        it.route == destination.route
                                    } == true
                                    NavigationRailItem(
                                        selected = selected,
                                        onClick = { navController.navigateTopLevel(destination.route) },
                                        icon = {
                                            Icon(
                                                imageVector = destination.icon,
                                                contentDescription = null,
                                            )
                                        },
                                        label = {
                                            Text(
                                                text = stringResource(destination.labelRes),
                                                maxLines = 1,
                                                softWrap = false,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        },
                                    )
                                }
                                Spacer(Modifier.weight(1f))
                                NavigationRailItem(
                                    selected = currentRoute == Routes.SETTINGS,
                                    onClick = { navController.navigate(Routes.SETTINGS) },
                                    icon = {
                                        Icon(
                                            imageVector = Icons.Rounded.Settings,
                                            contentDescription = stringResource(R.string.cd_settings),
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = stringResource(R.string.settings_title),
                                            maxLines = 1,
                                            softWrap = false,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    },
                                )
                            }
                            VerticalDivider(
                                modifier = Modifier.fillMaxHeight(),
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                            )
                        }

                        NavHost(
                            navController = navController,
                            startDestination = startDestination,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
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
}
