package cool.sink.mobile.ui.screens

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings as AndroidSettings
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import cool.sink.mobile.BuildConfig
import cool.sink.mobile.R
import cool.sink.mobile.data.SUPPORTED_PAGE_SIZES
import cool.sink.mobile.data.SUPPORTED_REALTIME_INTERVALS
import cool.sink.mobile.data.SettingsStore
import cool.sink.mobile.data.SinkRepository
import cool.sink.mobile.data.ThemeMode
import cool.sink.mobile.ui.components.ConfirmDialog
import cool.sink.mobile.ui.components.SinkLogo
import cool.sink.mobile.ui.layout.CenteredScrollableColumn
import cool.sink.mobile.ui.layout.LocalAppWidthClass
import cool.sink.mobile.ui.rememberAppHaptics
import cool.sink.mobile.ui.rememberOpenUrl
import cool.sink.mobile.ui.theme.ThemePalette
import cool.sink.mobile.ui.vm.SettingsViewModel

@Composable
fun SettingsScreen(
    repository: SinkRepository,
    settingsStore: SettingsStore,
    onBack: () -> Unit,
    onDisconnected: () -> Unit,
    viewModel: SettingsViewModel = viewModel(factory = SettingsViewModel.factory(repository, settingsStore)),
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val verifying by viewModel.verifying.collectAsStateWithLifecycle()
    val disconnected by viewModel.disconnected.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    val openUrl = rememberOpenUrl()
    val haptics = rememberAppHaptics()
    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior(rememberTopAppBarState())
    val widthClass = LocalAppWidthClass.current
    var showDisconnectDialog by remember { mutableStateOf(false) }
    val notConnected = stringResource(R.string.settings_not_connected)
    val notVerified = stringResource(R.string.settings_not_verified)
    val dynamicActive = settings.dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val darkTheme = when (settings.themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    LaunchedEffect(Unit) {
        viewModel.messages.collect { snackbarHostState.showSnackbar(it.resolve(context)) }
    }
    LaunchedEffect(disconnected) {
        if (disconnected) onDisconnected()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.settings_title)) },
                navigationIcon = {
                    IconButton(onClick = { haptics.tap(); onBack() }) {
                        Icon(
                            Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.action_back),
                        )
                    }
                },
                scrollBehavior = scrollBehavior,
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        CenteredScrollableColumn(
            maxWidth = 720.dp,
            modifier = Modifier
                .padding(innerPadding)
                .nestedScroll(scrollBehavior.nestedScrollConnection),
            contentPadding = PaddingValues(horizontal = widthClass.horizontalPadding, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                shape = MaterialTheme.shapes.extraLarge,
            ) {
                Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        SinkLogo(size = 44.dp)
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = settings.baseUrl.ifBlank { notConnected },
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = settings.email.ifBlank { notVerified },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    HorizontalDivider(Modifier.padding(vertical = 2.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Rounded.VerifiedUser,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = authMethodLabel(settings.authMethod),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                    if (settings.baseUrl.isNotBlank()) {
                        LinkRow(
                            icon = Icons.Rounded.Dashboard,
                            label = stringResource(R.string.settings_open_web_dashboard),
                            onClick = { openUrl(settings.baseUrl.trimEnd('/') + "/dashboard") },
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { haptics.confirm(); viewModel.verify() },
                            enabled = !verifying,
                            modifier = Modifier.weight(1f),
                        ) {
                            if (verifying) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                            } else {
                                Text(stringResource(R.string.action_reverify))
                            }
                        }
                        TextButton(
                            onClick = { haptics.reject(); showDisconnectDialog = true },
                            modifier = Modifier.weight(1f),
                        ) {
                            Text(stringResource(R.string.action_disconnect), color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }

            SettingsCard(icon = Icons.Rounded.Palette, title = stringResource(R.string.section_appearance)) {
                Text(
                    text = stringResource(R.string.label_theme_mode),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    ThemeMode.entries.forEachIndexed { index, mode ->
                        SegmentedButton(
                            selected = settings.themeMode == mode,
                            onClick = { if (settings.themeMode != mode) haptics.tick(); viewModel.setThemeMode(mode) },
                            shape = SegmentedButtonDefaults.itemShape(index = index, count = ThemeMode.entries.size),
                            label = {
                                Text(
                                    text = themeLabel(mode),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            },
                        )
                    }
                }
                SwitchRow(
                    icon = Icons.Rounded.DarkMode,
                    title = stringResource(R.string.label_dynamic_color),
                    subtitle = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        stringResource(R.string.dynamic_color_hint)
                    } else {
                        stringResource(R.string.dynamic_color_unsupported)
                    },
                    checked = dynamicActive,
                    enabled = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S,
                    onCheckedChange = viewModel::setDynamicColor,
                )
                HorizontalDivider()
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(R.string.label_material_palette),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (dynamicActive) {
                        Text(
                            text = stringResource(R.string.material_palette_dynamic_override),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        ThemePalette.entries.forEach { palette ->
                            val selected = !dynamicActive && settings.themePalette == palette
                            PaletteSwatch(
                                palette = palette,
                                darkTheme = darkTheme,
                                selected = selected,
                                onClick = { haptics.tick(); viewModel.setThemePalette(palette) },
                            )
                        }
                    }
                }
            }

            SettingsCard(icon = Icons.Rounded.Tune, title = stringResource(R.string.section_preferences)) {
                SwitchRow(
                    icon = Icons.Rounded.OpenInBrowser,
                    title = stringResource(R.string.pref_in_app_browser),
                    subtitle = stringResource(R.string.pref_in_app_browser_hint),
                    checked = settings.openLinksInAppBrowser,
                    onCheckedChange = viewModel::setOpenLinksInAppBrowser,
                )
                HorizontalDivider()
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = stringResource(R.string.pref_links_page_size),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = stringResource(R.string.pref_links_page_size_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        SUPPORTED_PAGE_SIZES.forEach { size ->
                            FilterChip(
                                selected = settings.linksPageSize == size,
                                onClick = { if (settings.linksPageSize != size) haptics.tick(); viewModel.setLinksPageSize(size) },
                                label = { Text(stringResource(R.string.pref_page_size_item, size)) },
                            )
                        }
                    }
                }
                HorizontalDivider()
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Rounded.Bolt,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = stringResource(R.string.pref_realtime_interval),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        SUPPORTED_REALTIME_INTERVALS.forEach { seconds ->
                            FilterChip(
                                selected = settings.realtimeRefreshSeconds == seconds,
                                onClick = { if (settings.realtimeRefreshSeconds != seconds) haptics.tick(); viewModel.setRealtimeRefreshSeconds(seconds) },
                                label = { Text(stringResource(R.string.pref_seconds_value, seconds)) },
                            )
                        }
                    }
                }
                HorizontalDivider()
                SwitchRow(
                    icon = Icons.Rounded.Image,
                    title = stringResource(R.string.pref_show_favicons),
                    subtitle = stringResource(R.string.pref_show_favicons_hint),
                    checked = settings.showFavicons,
                    onCheckedChange = viewModel::setShowFavicons,
                )
                LinkRow(
                    icon = Icons.Rounded.CleaningServices,
                    label = stringResource(R.string.pref_clear_favicon_cache),
                    trailingIcon = null,
                    onClick = { haptics.confirm(); viewModel.clearFavicons() },
                )
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    LinkRow(
                        icon = Icons.Rounded.Language,
                        label = stringResource(R.string.pref_app_language),
                        onClick = {
                            runCatching {
                                context.startActivity(
                                    Intent(
                                        AndroidSettings.ACTION_APP_LOCALE_SETTINGS,
                                        Uri.fromParts("package", context.packageName, null),
                                    ),
                                )
                            }
                        },
                    )
                }
            }

            SettingsCard(icon = Icons.Rounded.Info, title = stringResource(R.string.section_about)) {
                InfoLine(
                    stringResource(R.string.label_version),
                    "v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
                )
                InfoLine(
                    stringResource(R.string.label_tech_stack),
                    "Jetpack Compose · Material 3",
                )
                HorizontalDivider()
                LinkRow(
                    icon = Icons.Rounded.Code,
                    label = stringResource(R.string.link_android_project),
                    onClick = { openUrl("https://github.com/wmy2981/sink-android") },
                )
                LinkRow(
                    icon = Icons.Rounded.Link,
                    label = stringResource(R.string.link_sink_project),
                    onClick = { openUrl("https://github.com/ccbikai/Sink") },
                )
                LinkRow(
                    icon = Icons.AutoMirrored.Rounded.OpenInNew,
                    label = stringResource(R.string.link_sink_docs),
                    onClick = { openUrl("https://sink.cool") },
                )
                Text(
                    text = stringResource(R.string.about_blurb),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Text(
                text = stringResource(R.string.credentials_note),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.outline,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp),
            )
        }
    }

    if (showDisconnectDialog) {
        ConfirmDialog(
            title = stringResource(R.string.dialog_disconnect_title),
            message = stringResource(R.string.dialog_disconnect_message),
            confirmLabel = stringResource(R.string.action_disconnect),
            onConfirm = {
                showDisconnectDialog = false
                viewModel.disconnect()
            },
            onDismiss = { showDisconnectDialog = false },
        )
    }
}

@Composable
private fun SettingsCard(
    icon: ImageVector,
    title: String,
    content: @Composable () -> Unit,
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        shape = MaterialTheme.shapes.extraLarge,
    ) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(Modifier.width(10.dp))
                Text(title, style = MaterialTheme.typography.titleMedium)
            }
            content()
        }
    }
}

@Composable
private fun SwitchRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    enabled: Boolean = true,
    onCheckedChange: (Boolean) -> Unit,
) {
    val haptics = rememberAppHaptics()
    val toggle: (Boolean) -> Unit = { next ->
        haptics.toggle(next)
        onCheckedChange(next)
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(enabled = enabled) { toggle(!checked) }
            .padding(horizontal = 6.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp),
        )
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.width(8.dp))
        Switch(
            checked = checked,
            onCheckedChange = toggle,
            enabled = enabled,
            thumbContent = if (checked) {
                {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        modifier = Modifier.size(SwitchDefaults.IconSize),
                    )
                }
            } else {
                null
            },
        )
    }
}

@Composable
private fun PaletteSwatch(
    palette: ThemePalette,
    darkTheme: Boolean,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val swatchColor = if (darkTheme) palette.seedDark else palette.seedLight
    val borderWidth by animateDpAsState(
        targetValue = if (selected) 3.dp else 1.dp,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "palette-border-width",
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.outlineVariant,
        label = "palette-border-color",
    )
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 4.dp),
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(swatchColor)
                .border(borderWidth, borderColor, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            if (selected) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    tint = if (darkTheme) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
        Text(
            text = stringResource(palette.labelRes),
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
        )
    }
}

@Composable
private fun InfoLine(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun LinkRow(
    icon: ImageVector,
    label: String,
    trailingIcon: ImageVector? = Icons.AutoMirrored.Rounded.OpenInNew,
    onClick: () -> Unit,
) {
    val haptics = rememberAppHaptics()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable {
                haptics.tap()
                onClick()
            }
            .padding(horizontal = 8.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(10.dp))
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        if (trailingIcon != null) {
            Icon(
                trailingIcon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.outline,
                modifier = Modifier.size(16.dp),
            )
        }
    }
}

@Composable
private fun themeLabel(mode: ThemeMode): String = stringResource(
    when (mode) {
        ThemeMode.SYSTEM -> R.string.theme_system
        ThemeMode.LIGHT -> R.string.theme_light
        ThemeMode.DARK -> R.string.theme_dark
    },
)

@Composable
private fun authMethodLabel(method: String): String = when (method) {
    "site-token" -> stringResource(R.string.auth_site_token)
    "access-user" -> stringResource(R.string.auth_access_user)
    "access-service" -> stringResource(R.string.auth_access_service)
    "" -> stringResource(R.string.auth_unverified)
    else -> method
}
