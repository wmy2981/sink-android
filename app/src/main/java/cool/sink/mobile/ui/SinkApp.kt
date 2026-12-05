package cool.sink.mobile.ui

import android.net.Uri
import androidx.annotation.StringRes
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.FactCheck
import androidx.compose.material.icons.automirrored.rounded.FactCheck
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailDefaults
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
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
    const val MAIN = "main"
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
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
)

private val TopLevelDestinations = listOf(
    TopLevelDestination(Routes.LINKS, R.string.nav_links, Icons.Rounded.Link, Icons.Outlined.Link),
    TopLevelDestination(Routes.ANALYTICS, R.string.nav_analytics, Icons.Rounded.Analytics, Icons.Outlined.Analytics),
    TopLevelDestination(Routes.REALTIME, R.string.nav_realtime, Icons.Rounded.Bolt, Icons.Outlined.Bolt),
    TopLevelDestination(
        Routes.CHECK,
        R.string.nav_check,
        Icons.AutoMirrored.Rounded.FactCheck,
        Icons.AutoMirrored.Outlined.FactCheck,
    ),
    TopLevelDestination(Routes.MIGRATE, R.string.nav_migrate, Icons.Rounded.Storage, Icons.Outlined.Storage),
)

private val M3StandardEasing = CubicBezierEasing(0.2f, 0f, 0f, 1f)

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
                val rootNavController = rememberNavController()
                val startDestination = remember {
                    if (current.isConnected) Routes.MAIN else Routes.CONNECT
                }

                NavHost(
                    navController = rootNavController,
                    startDestination = startDestination,
                    modifier = Modifier
                        .fillMaxSize()
                        .clipToBounds(),
                    enterTransition = {
                        slideInHorizontally(animationSpec = tween(280, easing = M3StandardEasing)) { fullWidth -> fullWidth } +
                            fadeIn(animationSpec = tween(200, easing = M3StandardEasing))
                    },
                    exitTransition = {
                        slideOutHorizontally(animationSpec = tween(280, easing = M3StandardEasing)) { fullWidth -> -fullWidth / 4 } +
                            fadeOut(animationSpec = tween(180, easing = M3StandardEasing))
                    },
                    popEnterTransition = {
                        slideInHorizontally(animationSpec = tween(280, easing = M3StandardEasing)) { fullWidth -> -fullWidth / 4 } +
                            fadeIn(animationSpec = tween(200, easing = M3StandardEasing))
                    },
                    popExitTransition = {
                        slideOutHorizontally(animationSpec = tween(280, easing = M3StandardEasing)) { fullWidth -> fullWidth } +
                            fadeOut(animationSpec = tween(180, easing = M3StandardEasing))
                    },
                ) {
                    composable(Routes.CONNECT) {
                        ConnectScreen(
                            repository = container.repository,
                            onConnected = {
                                rootNavController.navigate(Routes.MAIN) {
                                    popUpTo(Routes.CONNECT) { inclusive = true }
                                    launchSingleTop = true
                                }
                            },
                        )
                    }

                    composable(Routes.MAIN) { mainEntry ->
                        val refreshSignal by mainEntry.savedStateHandle
                            .getStateFlow("links_refresh", false)
                            .collectAsStateWithLifecycle()
                        MainShell(
                            container = container,
                            refreshSignal = refreshSignal,
                            onRefreshHandled = { mainEntry.savedStateHandle["links_refresh"] = false },
                            onCreate = { rootNavController.navigate("edit") },
                            onEdit = { slug ->
                                rootNavController.navigate("edit?slug=${Uri.encode(slug)}")
                            },
                            onAnalytics = { slug ->
                                rootNavController.navigate("analytics/link?slug=${Uri.encode(slug)}")
                            },
                            onSettings = { rootNavController.navigate(Routes.SETTINGS) },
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
                            onBack = { rootNavController.popBackStack() },
                            onEditLink = { targetSlug ->
                                rootNavController.navigate("edit?slug=${Uri.encode(targetSlug)}")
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
                            onBack = { rootNavController.popBackStack() },
                            onSaved = {
                                rootNavController.previousBackStackEntry
                                    ?.savedStateHandle
                                    ?.set("links_refresh", true)
                                rootNavController.popBackStack()
                            },
                        )
                    }

                    composable(Routes.SETTINGS) {
                        SettingsScreen(
                            repository = container.repository,
                            settingsStore = container.settingsStore,
                            onBack = { rootNavController.popBackStack() },
                            onDisconnected = {
                                rootNavController.navigate(Routes.CONNECT) {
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

@Composable
private fun MainShell(
    container: AppContainer,
    refreshSignal: Boolean,
    onRefreshHandled: () -> Unit,
    onCreate: () -> Unit,
    onEdit: (String) -> Unit,
    onAnalytics: (String) -> Unit,
    onSettings: () -> Unit,
) {
    val widthClass = LocalAppWidthClass.current
    val haptics = rememberAppHaptics()
    val topLevelNavController = rememberNavController()
    val backStackEntry by topLevelNavController.currentBackStackEntryAsState()

    val tabContent: @Composable (Modifier) -> Unit = { modifier ->
        NavHost(
            navController = topLevelNavController,
            startDestination = Routes.LINKS,
            modifier = modifier.clipToBounds(),
            enterTransition = {
                fadeIn(animationSpec = tween(200, easing = M3StandardEasing)) +
                    scaleIn(initialScale = 0.98f, animationSpec = tween(200, easing = M3StandardEasing))
            },
            exitTransition = { fadeOut(animationSpec = tween(140, easing = M3StandardEasing)) },
            popEnterTransition = {
                fadeIn(animationSpec = tween(200, easing = M3StandardEasing)) +
                    scaleIn(initialScale = 0.98f, animationSpec = tween(200, easing = M3StandardEasing))
            },
            popExitTransition = { fadeOut(animationSpec = tween(140, easing = M3StandardEasing)) },
        ) {
            composable(Routes.LINKS) {
                LinksScreen(
                    repository = container.repository,
                    refreshSignal = refreshSignal,
                    onRefreshHandled = onRefreshHandled,
                    onCreate = onCreate,
                    onEdit = onEdit,
                    onAnalytics = onAnalytics,
                    onSettings = onSettings,
                )
            }

            composable(Routes.ANALYTICS) {
                AnalyticsScreen(
                    repository = container.repository,
                    onSettings = onSettings,
                    onOpenLinkAnalytics = onAnalytics,
                )
            }

            composable(Routes.REALTIME) {
                RealtimeScreen(
                    repository = container.repository,
                    onSettings = onSettings,
                    onOpenLinkAnalytics = onAnalytics,
                )
            }

            composable(Routes.CHECK) {
                LinkCheckScreen(
                    repository = container.repository,
                    onSettings = onSettings,
                    onEditLink = onEdit,
                    onAnalyticsLink = onAnalytics,
                )
            }

            composable(Routes.MIGRATE) {
                MigrateScreen(
                    repository = container.repository,
                    onSettings = onSettings,
                )
            }
        }
    }

    if (widthClass.isWide) {
        Row(modifier = Modifier.fillMaxSize()) {
            NavigationRail(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                windowInsets = NavigationRailDefaults.windowInsets
                    .union(WindowInsets.displayCutout.only(WindowInsetsSides.Start)),
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    TopLevelDestinations.forEach { destination ->
                        val selected = backStackEntry?.destination?.hierarchy?.any {
                            it.route == destination.route
                        } == true
                        NavigationRailItem(
                            selected = selected,
                            onClick = {
                                if (!selected) haptics.tick()
                                topLevelNavController.navigateTopLevel(destination.route)
                            },
                            icon = {
                                Crossfade(
                                    targetState = selected,
                                    animationSpec = tween(150),
                                    label = "rail-icon-${destination.route}",
                                ) { isSelected ->
                                    Icon(
                                        imageVector = if (isSelected) destination.selectedIcon else destination.unselectedIcon,
                                        contentDescription = null,
                                    )
                                }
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
            VerticalDivider(
                modifier = Modifier.fillMaxHeight(),
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .consumeWindowInsets(WindowInsets.safeDrawing.only(WindowInsetsSides.Start)),
            ) {
                tabContent(Modifier.fillMaxSize())
            }
        }
    } else {
        Scaffold(
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            bottomBar = {
                NavigationBar {
                    TopLevelDestinations.forEach { destination ->
                        val selected = backStackEntry?.destination?.hierarchy?.any {
                            it.route == destination.route
                        } == true
                        NavigationBarItem(
                            selected = selected,
                            onClick = {
                                if (!selected) haptics.tick()
                                topLevelNavController.navigateTopLevel(destination.route)
                            },
                            icon = {
                                Crossfade(
                                    targetState = selected,
                                    animationSpec = tween(150),
                                    label = "bar-icon-${destination.route}",
                                ) { isSelected ->
                                    Icon(
                                        imageVector = if (isSelected) destination.selectedIcon else destination.unselectedIcon,
                                        contentDescription = null,
                                    )
                                }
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
            },
        ) { innerPadding ->
            tabContent(
                Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .consumeWindowInsets(innerPadding),
            )
        }
    }
}
