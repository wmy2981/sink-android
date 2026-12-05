package cool.sink.mobile.ui.screens

import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FileOpen
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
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
import androidx.compose.runtime.rememberCoroutineScope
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
import cool.sink.mobile.R
import cool.sink.mobile.data.SinkRepository
import cool.sink.mobile.ui.asString
import cool.sink.mobile.ui.rememberAppHaptics
import cool.sink.mobile.ui.components.ConfirmDialog
import cool.sink.mobile.ui.components.DateRangeSelector
import cool.sink.mobile.ui.components.ErrorBannerCard
import cool.sink.mobile.ui.components.InfoRow
import cool.sink.mobile.ui.components.SlugFilterRow
import cool.sink.mobile.ui.layout.CenteredContentBox
import cool.sink.mobile.ui.layout.LocalAppWidthClass
import cool.sink.mobile.ui.vm.ExportStatus
import cool.sink.mobile.ui.vm.MigrateViewModel
import cool.sink.mobile.ui.vm.PendingSaveFile
import cool.sink.mobile.util.formatIsoDateTime
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MigrateScreen(
    repository: SinkRepository,
    onSettings: () -> Unit,
    viewModel: MigrateViewModel = viewModel(factory = MigrateViewModel.factory(repository)),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior(rememberTopAppBarState())
    val widthClass = LocalAppWidthClass.current
    val haptics = rememberAppHaptics()

    var pendingSaveFile by remember { mutableStateOf<PendingSaveFile?>(null) }
    var showForceMigrationDialog by remember { mutableStateOf(false) }

    val saveJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json"),
    ) { uri: Uri? ->
        val file = pendingSaveFile ?: return@rememberLauncherForActivityResult
        pendingSaveFile = null
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val saved = withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openOutputStream(uri)?.use { stream ->
                        stream.write(file.content.toByteArray(Charsets.UTF_8))
                    } != null
                }.getOrDefault(false)
            }
            val msgRes = if (saved) R.string.migrate_file_saved else R.string.migrate_file_save_failed
            snackbarHostState.showSnackbar(context.getString(msgRes))
        }
    }

    val saveCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv"),
    ) { uri: Uri? ->
        val file = pendingSaveFile ?: return@rememberLauncherForActivityResult
        pendingSaveFile = null
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val saved = withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openOutputStream(uri)?.use { stream ->
                        stream.write(file.content.toByteArray(Charsets.UTF_8))
                    } != null
                }.getOrDefault(false)
            }
            val msgRes = if (saved) R.string.migrate_file_saved else R.string.migrate_file_save_failed
            snackbarHostState.showSnackbar(context.getString(msgRes))
        }
    }

    val openJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val (fileName, content) = withContext(Dispatchers.IO) {
                val name = context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                    ?.use { cursor ->
                        if (cursor.moveToFirst()) cursor.getString(0) else null
                    } ?: "import.json"
                val text = runCatching {
                    context.contentResolver.openInputStream(uri)?.use { stream ->
                        stream.bufferedReader(Charsets.UTF_8).readText()
                    }
                }.getOrNull()
                name to text
            }
            viewModel.onImportFileLoaded(fileName, content)
        }
    }

    LaunchedEffect(Unit) {
        viewModel.messages.collect { snackbarHostState.showSnackbar(it.resolve(context)) }
    }
    LaunchedEffect(Unit) {
        viewModel.saveRequests.collect { file ->
            pendingSaveFile = file
            if (file.mimeType == "text/csv") {
                saveCsvLauncher.launch(file.filename)
            } else {
                saveJsonLauncher.launch(file.filename)
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.migrate_title)) },
                actions = {
                    IconButton(onClick = onSettings) {
                        Icon(Icons.Rounded.Settings, contentDescription = stringResource(R.string.cd_settings))
                    }
                },
                scrollBehavior = scrollBehavior,
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        CenteredContentBox(
            maxWidth = 840.dp,
            modifier = Modifier.padding(innerPadding),
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .nestedScroll(scrollBehavior.nestedScrollConnection),
                contentPadding = PaddingValues(
                    start = widthClass.horizontalPadding,
                    end = widthClass.horizontalPadding,
                    top = 6.dp,
                    bottom = 24.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
            item(key = "export-links") {
                MigrateSectionCard(
                    icon = Icons.Rounded.Download,
                    title = stringResource(R.string.migrate_export_title),
                    description = stringResource(R.string.migrate_export_desc),
                ) {
                    val busy = state.exportingStatus != null
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        ExportButton(
                            label = stringResource(R.string.migrate_export_all),
                            loading = state.exportingStatus == ExportStatus.ALL,
                            exportedCount = state.exportedCount,
                            enabled = !busy,
                            isPrimary = true,
                            onClick = { haptics.confirm(); viewModel.exportLinks(ExportStatus.ALL) },
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ExportButton(
                                label = stringResource(R.string.migrate_export_active),
                                loading = state.exportingStatus == ExportStatus.ACTIVE,
                                exportedCount = state.exportedCount,
                                enabled = !busy,
                                isPrimary = false,
                                modifier = Modifier.weight(1f),
                                onClick = { haptics.tap(); viewModel.exportLinks(ExportStatus.ACTIVE) },
                            )
                            ExportButton(
                                label = stringResource(R.string.migrate_export_expired),
                                loading = state.exportingStatus == ExportStatus.EXPIRED,
                                exportedCount = state.exportedCount,
                                enabled = !busy,
                                isPrimary = false,
                                modifier = Modifier.weight(1f),
                                onClick = { haptics.tap(); viewModel.exportLinks(ExportStatus.EXPIRED) },
                            )
                        }
                        state.pendingLinksJson?.let { file ->
                            TextButton(
                                onClick = viewModel::savePendingLinksJson,
                                modifier = Modifier.align(Alignment.End),
                            ) {
                                Text(stringResource(R.string.migrate_save_again, file.filename))
                            }
                        }
                    }
                }
            }

            item(key = "import-links") {
                MigrateSectionCard(
                    icon = Icons.Rounded.UploadFile,
                    title = stringResource(R.string.migrate_import_title),
                    description = stringResource(R.string.migrate_import_desc),
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { openJsonLauncher.launch(arrayOf("*/*")) },
                            enabled = !state.importing,
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Rounded.FileOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(R.string.migrate_import_pick_file))
                        }
                        if (state.selectedFileName != null && !state.importing) {
                            TextButton(onClick = viewModel::clearImport) {
                                Text(stringResource(R.string.action_clear))
                            }
                        }
                    }

                    state.selectedFileName?.let { fileName ->
                        Text(
                            text = stringResource(R.string.migrate_import_selected_file, fileName, state.parsedImportLinks.size),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    state.importParseError?.let { err ->
                        Text(
                            text = err.asString(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                    if (state.importValidationErrors.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            state.importValidationErrors.forEach { msg ->
                                Text(
                                    text = "• $msg",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.error,
                                )
                            }
                        }
                    }

                    if (state.parsedImportLinks.isNotEmpty()) {
                        if (state.importing) {
                            LinearProgressIndicator(
                                progress = { state.importProgress },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(3.dp)),
                            )
                        }
                        Button(
                            onClick = { haptics.confirm(); viewModel.startImport() },
                            enabled = !state.importing,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            if (state.importing) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                Spacer(Modifier.width(8.dp))
                            }
                            Text(
                                stringResource(
                                    if (state.importing) R.string.migrate_importing else R.string.migrate_import_start,
                                ),
                            )
                        }
                    }

                    state.importResult?.let { result ->
                        HorizontalDivider()
                        InfoRow(stringResource(R.string.migrate_import_success_count), result.success.toString())
                        InfoRow(stringResource(R.string.migrate_import_skipped_count), result.skipped.toString())
                        InfoRow(stringResource(R.string.migrate_import_failed_count), result.failed.toString())
                        if (result.failedItems.isNotEmpty()) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                result.failedItems.take(5).forEach { failed ->
                                    Text(
                                        text = "${failed.slug}: ${failed.reason ?: "-"}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.error,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                OutlinedButton(
                                    onClick = viewModel::exportFailedImportItems,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text(stringResource(R.string.migrate_import_export_failed))
                                }
                            }
                        }
                    }
                }
            }

            item(key = "access-export") {
                MigrateSectionCard(
                    icon = Icons.Rounded.TableChart,
                    title = stringResource(R.string.migrate_access_title),
                    description = stringResource(R.string.migrate_access_desc),
                ) {
                    DateRangeSelector(
                        preset = state.accessPreset,
                        startAt = state.accessStartAt,
                        endAt = state.accessEndAt,
                        onSelectPreset = viewModel::selectAccessPreset,
                        onSelectCustomRange = viewModel::selectAccessCustomRange,
                    )
                    SlugFilterRow(
                        repository = repository,
                        selectedSlugs = state.accessSelectedSlugs,
                        onSlugsChange = viewModel::onAccessSlugsChange,
                    )
                    Button(
                        onClick = { haptics.confirm(); viewModel.exportAccessLogs() },
                        enabled = !state.exportingAccess,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        if (state.exportingAccess) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                            Spacer(Modifier.width(8.dp))
                        } else {
                            Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                        }
                        Text(stringResource(R.string.migrate_access_button))
                    }
                    state.pendingAccessCsv?.let { file ->
                        TextButton(
                            onClick = viewModel::savePendingAccessCsv,
                            modifier = Modifier.align(Alignment.End),
                        ) {
                            Text(stringResource(R.string.migrate_save_again, file.filename))
                        }
                    }
                }
            }

            item(key = "r2-backup") {
                MigrateSectionCard(
                    icon = Icons.Rounded.CloudUpload,
                    title = stringResource(R.string.migrate_backup_title),
                    description = stringResource(R.string.migrate_backup_desc),
                ) {
                    state.backupMessage?.let { msg ->
                        if (state.backupIsError) {
                            ErrorBannerCard(message = msg.asString())
                        } else {
                            Surface(
                                shape = MaterialTheme.shapes.medium,
                                color = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Text(text = msg.asString(), style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                    Button(
                        onClick = { haptics.confirm(); viewModel.runBackup() },
                        enabled = !state.backingUp,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        if (state.backingUp) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                            Spacer(Modifier.width(8.dp))
                        } else {
                            Icon(Icons.Rounded.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                        }
                        Text(
                            stringResource(
                                if (state.backingUp) R.string.migrate_backing_up else R.string.migrate_backup_button,
                            ),
                        )
                    }
                }
            }

            item(key = "d1-migration") {
                MigrateSectionCard(
                    icon = Icons.Rounded.Storage,
                    title = stringResource(R.string.migrate_d1_title),
                    description = stringResource(R.string.migrate_d1_desc),
                    trailingAction = {
                        IconButton(
                            onClick = viewModel::refreshMigrationStatus,
                            enabled = !state.migrationLoading && !state.migrationRunning,
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = stringResource(R.string.action_retry))
                        }
                    },
                ) {
                    val statusColor = when {
                        state.migrationCompleted -> MaterialTheme.colorScheme.primaryContainer
                        state.migrationRunning -> MaterialTheme.colorScheme.secondaryContainer
                        else -> MaterialTheme.colorScheme.surfaceContainerHigh
                    }
                    val statusContentColor = when {
                        state.migrationCompleted -> MaterialTheme.colorScheme.onPrimaryContainer
                        state.migrationRunning -> MaterialTheme.colorScheme.onSecondaryContainer
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    }
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = statusColor,
                        contentColor = statusContentColor,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = if (state.migrationCompleted) Icons.Rounded.CheckCircle else Icons.Rounded.Sync,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = stringResource(R.string.migrate_d1_status_label) + ": " + when {
                                    state.migrationLoading -> stringResource(R.string.edit_loading_title)
                                    state.migrationCompleted -> stringResource(R.string.migrate_d1_status_done)
                                    else -> stringResource(R.string.migrate_d1_status_pending)
                                },
                                style = MaterialTheme.typography.labelLarge,
                            )
                        }
                    }
                    state.migrationMarker?.let { marker ->
                        formatIsoDateTime(marker.completedAt)?.let { completedTime ->
                            InfoRow(stringResource(R.string.migrate_d1_completed_at), completedTime)
                        }
                        InfoRow(stringResource(R.string.migrate_d1_scanned), marker.scanned.toString())
                        InfoRow(stringResource(R.string.migrate_d1_inserted), marker.inserted.toString())
                        InfoRow(stringResource(R.string.migrate_d1_skipped), marker.skipped.toString())
                        InfoRow(stringResource(R.string.migrate_d1_expired), marker.expired.toString())
                    }
                    if (state.migrationRunning || state.migrationScanned > 0) {
                        HorizontalDivider()
                        Text(
                            text = stringResource(
                                R.string.migrate_d1_run_progress,
                                state.migrationScanned,
                                state.migrationInserted,
                                state.migrationSkipped,
                                state.migrationExpired,
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    state.migrationError?.let { err ->
                        ErrorBannerCard(
                            message = err.asString(),
                            onRetry = viewModel::refreshMigrationStatus,
                        )
                    }
                    state.migrationFailedItems.take(5).forEach { failed ->
                        Text(
                            text = "${failed.key}: ${failed.reason}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { haptics.confirm(); viewModel.runMigration(force = false) },
                            enabled = !state.migrationLoading && !state.migrationRunning && !state.migrationCompleted,
                            modifier = Modifier.weight(1f),
                        ) {
                            Text(
                                stringResource(
                                    if (state.migrationRunning) R.string.migrate_d1_running else R.string.migrate_d1_start,
                                ),
                            )
                        }
                        OutlinedButton(
                            onClick = { haptics.reject(); showForceMigrationDialog = true },
                            enabled = !state.migrationLoading && !state.migrationRunning,
                            modifier = Modifier.weight(1f),
                        ) {
                            Text(stringResource(R.string.migrate_d1_force_rescan))
                        }
                    }
                }
            }
            }
        }
    }

    if (showForceMigrationDialog) {
        ConfirmDialog(
            title = stringResource(R.string.migrate_d1_force_title),
            message = stringResource(R.string.migrate_d1_force_message),
            confirmLabel = stringResource(R.string.migrate_d1_force_rescan),
            onConfirm = {
                showForceMigrationDialog = false
                viewModel.runMigration(force = true)
            },
            onDismiss = { showForceMigrationDialog = false },
        )
    }
}

@Composable
private fun MigrateSectionCard(
    icon: ImageVector,
    title: String,
    description: String,
    trailingAction: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        shape = MaterialTheme.shapes.extraLarge,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(title, style = MaterialTheme.typography.titleMedium)
                    Text(description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                trailingAction?.invoke()
            }
            content()
        }
    }
}

@Composable
private fun ExportButton(
    label: String,
    loading: Boolean,
    exportedCount: Int,
    enabled: Boolean,
    isPrimary: Boolean,
    modifier: Modifier = Modifier.fillMaxWidth(),
    onClick: () -> Unit,
) {
    val content: @Composable () -> Unit = {
        if (loading) {
            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
            Spacer(Modifier.width(8.dp))
            Text(if (exportedCount > 0) "$exportedCount…" else label)
        } else {
            Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
    if (isPrimary) {
        Button(onClick = onClick, enabled = enabled, modifier = modifier) { content() }
    } else {
        FilledTonalButton(onClick = onClick, enabled = enabled, modifier = modifier) { content() }
    }
}
