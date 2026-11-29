package cool.sink.mobile.ui.vm

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import cool.sink.mobile.R
import cool.sink.mobile.data.ImportLinksPayload
import cool.sink.mobile.data.ImportResult
import cool.sink.mobile.data.ImportResultItem
import cool.sink.mobile.data.Link
import cool.sink.mobile.data.LinkMigrationFailedItem
import cool.sink.mobile.data.LinkMigrationMarker
import cool.sink.mobile.data.SinkException
import cool.sink.mobile.data.SinkRepository
import cool.sink.mobile.util.DateRangePreset
import cool.sink.mobile.util.ImportParseResult
import cool.sink.mobile.util.UiText
import cool.sink.mobile.util.computeDateRange
import cool.sink.mobile.util.createExportFilename
import cool.sink.mobile.util.mergeImportResults
import cool.sink.mobile.util.parseAndValidateImportJson
import cool.sink.mobile.util.sanitizeLinksForImport
import cool.sink.mobile.util.serializeFailedImportLinks
import cool.sink.mobile.util.serializeLinksExport
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class ExportStatus(val apiValue: String) {
    ALL("all"),
    ACTIVE("active"),
    EXPIRED("expired"),
}

data class PendingSaveFile(
    val filename: String,
    val mimeType: String,
    val content: String,
)

class MigrateViewModel(private val repository: SinkRepository) : ViewModel() {

    data class UiState(
        val exportingStatus: ExportStatus? = null,
        val exportedCount: Int = 0,
        val pendingLinksJson: PendingSaveFile? = null,
        val selectedFileName: String? = null,
        val parsedImportLinks: List<Link> = emptyList(),
        val importVersion: String = "1.0",
        val importParseError: UiText? = null,
        val importValidationErrors: List<String> = emptyList(),
        val importing: Boolean = false,
        val importProgress: Float = 0f,
        val importResult: ImportResult? = null,
        val accessPreset: DateRangePreset? = DateRangePreset.LAST_7D,
        val accessStartAt: Long = 0L,
        val accessEndAt: Long = 0L,
        val accessSelectedSlugs: List<String> = emptyList(),
        val exportingAccess: Boolean = false,
        val pendingAccessCsv: PendingSaveFile? = null,
        val backingUp: Boolean = false,
        val backupMessage: UiText? = null,
        val backupIsError: Boolean = false,
        val migrationLoading: Boolean = true,
        val migrationRunning: Boolean = false,
        val migrationCompleted: Boolean = false,
        val migrationMarker: LinkMigrationMarker? = null,
        val migrationScanned: Int = 0,
        val migrationInserted: Int = 0,
        val migrationSkipped: Int = 0,
        val migrationExpired: Int = 0,
        val migrationFailed: Int = 0,
        val migrationFailedItems: List<LinkMigrationFailedItem> = emptyList(),
        val migrationError: UiText? = null,
    )

    private val _state = MutableStateFlow(
        computeDateRange(DateRangePreset.LAST_7D).let { (start, end) ->
            UiState(accessStartAt = start, accessEndAt = end)
        },
    )
    val state: StateFlow<UiState> = _state.asStateFlow()

    private val _saveRequests = Channel<PendingSaveFile>(Channel.BUFFERED)
    val saveRequests = _saveRequests.receiveAsFlow()

    private val _messages = Channel<UiText>(Channel.BUFFERED)
    val messages = _messages.receiveAsFlow()

    init {
        refreshMigrationStatus()
    }

    fun exportLinks(status: ExportStatus) {
        if (_state.value.exportingStatus != null) return
        viewModelScope.launch {
            _state.update { it.copy(exportingStatus = status, exportedCount = 0) }
            try {
                val allLinks = mutableListOf<Link>()
                var cursor: String? = null
                var complete = false
                while (!complete) {
                    val page = repository.exportLinks(cursor = cursor, status = status.apiValue)
                    allLinks += page.links
                    _state.update { it.copy(exportedCount = allLinks.size) }
                    complete = page.listComplete
                    cursor = page.cursor
                    if (!complete) {
                        if (cursor.isNullOrBlank()) break
                        delay(500)
                    }
                }
                val file = PendingSaveFile(
                    filename = createExportFilename("sink-links", "json"),
                    mimeType = "application/json",
                    content = serializeLinksExport(allLinks),
                )
                _state.update { it.copy(exportingStatus = null, pendingLinksJson = file) }
                _saveRequests.send(file)
            } catch (error: SinkException) {
                _state.update { it.copy(exportingStatus = null) }
                _messages.send(error.text)
            }
        }
    }

    fun savePendingLinksJson() {
        val file = _state.value.pendingLinksJson ?: return
        viewModelScope.launch { _saveRequests.send(file) }
    }

    fun onImportFileLoaded(fileName: String, rawContent: String?) {
        if (rawContent == null) {
            _state.update {
                it.copy(
                    selectedFileName = fileName,
                    parsedImportLinks = emptyList(),
                    importParseError = UiText(R.string.migrate_import_read_failed),
                    importValidationErrors = emptyList(),
                    importResult = null,
                )
            }
            return
        }
        when (val parsed = parseAndValidateImportJson(rawContent)) {
            is ImportParseResult.Valid -> _state.update {
                it.copy(
                    selectedFileName = fileName,
                    parsedImportLinks = parsed.data.links,
                    importVersion = parsed.data.version,
                    importParseError = null,
                    importValidationErrors = emptyList(),
                    importResult = null,
                    importProgress = 0f,
                )
            }
            ImportParseResult.InvalidJson -> _state.update {
                it.copy(
                    selectedFileName = fileName,
                    parsedImportLinks = emptyList(),
                    importParseError = UiText(R.string.migrate_import_invalid_json),
                    importValidationErrors = emptyList(),
                    importResult = null,
                )
            }
            ImportParseResult.MissingLinks -> _state.update {
                it.copy(
                    selectedFileName = fileName,
                    parsedImportLinks = emptyList(),
                    importParseError = UiText(R.string.migrate_import_empty_links),
                    importValidationErrors = emptyList(),
                    importResult = null,
                )
            }
            is ImportParseResult.ValidationFailed -> _state.update {
                it.copy(
                    selectedFileName = fileName,
                    parsedImportLinks = emptyList(),
                    importParseError = UiText(R.string.migrate_import_invalid_format),
                    importValidationErrors = parsed.errors,
                    importResult = null,
                )
            }
        }
    }

    fun startImport() {
        val snapshot = _state.value
        if (snapshot.importing || snapshot.parsedImportLinks.isEmpty()) return
        viewModelScope.launch {
            _state.update { it.copy(importing = true, importProgress = 0f, importResult = null) }
            val links = sanitizeLinksForImport(snapshot.parsedImportLinks)
            val batchSize = 25
            val chunks = links.chunked(batchSize)
            val batchResults = mutableListOf<Pair<Int, ImportResult>>()

            chunks.forEachIndexed { batchIndex, chunk ->
                val offset = batchIndex * batchSize
                try {
                    val result = repository.importLinks(
                        ImportLinksPayload(version = snapshot.importVersion, links = chunk),
                    )
                    batchResults += offset to result
                } catch (error: SinkException) {
                    val failedItems = chunk.mapIndexed { idx, link ->
                        ImportResultItem(
                            index = idx,
                            slug = link.slug,
                            url = link.url,
                            reason = "HTTP ${error.code ?: 0}",
                        )
                    }
                    batchResults += offset to ImportResult(
                        failed = chunk.size,
                        failedItems = failedItems,
                    )
                }
                _state.update {
                    it.copy(importProgress = (batchIndex + 1).toFloat() / chunks.size.toFloat())
                }
                if (batchIndex < chunks.lastIndex) delay(600)
            }

            val merged = mergeImportResults(batchResults)
            _state.update { it.copy(importing = false, importResult = merged) }
            if (merged.success > 0) {
                _messages.send(UiText(R.string.migrate_import_done_summary, listOf(merged.success)))
            }
        }
    }

    fun exportFailedImportItems() {
        val snapshot = _state.value
        val failed = snapshot.importResult?.failedItems.orEmpty()
        if (failed.isEmpty()) return
        val content = serializeFailedImportLinks(failed, snapshot.parsedImportLinks)
        val file = PendingSaveFile(
            filename = createExportFilename("sink-import-failed", "json"),
            mimeType = "application/json",
            content = content,
        )
        viewModelScope.launch { _saveRequests.send(file) }
    }

    fun clearImport() {
        if (_state.value.importing) return
        _state.update {
            it.copy(
                selectedFileName = null,
                parsedImportLinks = emptyList(),
                importParseError = null,
                importValidationErrors = emptyList(),
                importProgress = 0f,
                importResult = null,
            )
        }
    }

    fun selectAccessPreset(preset: DateRangePreset) {
        val (start, end) = computeDateRange(preset)
        _state.update { it.copy(accessPreset = preset, accessStartAt = start, accessEndAt = end) }
    }

    fun selectAccessCustomRange(startAt: Long, endAt: Long) {
        _state.update { it.copy(accessPreset = null, accessStartAt = startAt, accessEndAt = endAt) }
    }

    fun onAccessSlugsChange(slugs: List<String>) {
        _state.update {
            it.copy(accessSelectedSlugs = slugs.map { s -> s.trim() }.filter { s -> s.isNotEmpty() }.distinct())
        }
    }

    fun exportAccessLogs() {
        val snapshot = _state.value
        if (snapshot.exportingAccess) return
        viewModelScope.launch {
            _state.update { it.copy(exportingAccess = true) }
            try {
                val csv = repository.exportAccessStats(
                    startAt = snapshot.accessStartAt,
                    endAt = snapshot.accessEndAt,
                    slug = snapshot.accessSelectedSlugs.takeIf { it.isNotEmpty() }?.joinToString(","),
                )
                val file = PendingSaveFile(
                    filename = createExportFilename("sink-access", "csv"),
                    mimeType = "text/csv",
                    content = csv,
                )
                _state.update { it.copy(exportingAccess = false, pendingAccessCsv = file) }
                _saveRequests.send(file)
            } catch (error: SinkException) {
                _state.update { it.copy(exportingAccess = false) }
                _messages.send(error.text)
            }
        }
    }

    fun savePendingAccessCsv() {
        val file = _state.value.pendingAccessCsv ?: return
        viewModelScope.launch { _saveRequests.send(file) }
    }

    fun runBackup() {
        if (_state.value.backingUp) return
        viewModelScope.launch {
            _state.update { it.copy(backingUp = true, backupMessage = null, backupIsError = false) }
            try {
                repository.backup()
                _state.update {
                    it.copy(
                        backingUp = false,
                        backupMessage = UiText(R.string.migrate_backup_success),
                        backupIsError = false,
                    )
                }
            } catch (error: SinkException) {
                _state.update {
                    it.copy(
                        backingUp = false,
                        backupMessage = error.text,
                        backupIsError = true,
                    )
                }
            }
        }
    }

    fun refreshMigrationStatus() {
        if (_state.value.migrationRunning) return
        viewModelScope.launch {
            _state.update { it.copy(migrationLoading = true, migrationError = null) }
            try {
                val status = repository.migrationStatus()
                _state.update {
                    it.copy(
                        migrationLoading = false,
                        migrationCompleted = status.completed,
                        migrationMarker = status.marker,
                        migrationError = null,
                    )
                }
            } catch (error: SinkException) {
                _state.update { it.copy(migrationLoading = false, migrationError = error.text) }
            }
        }
    }

    fun runMigration(force: Boolean) {
        if (_state.value.migrationRunning) return
        viewModelScope.launch {
            _state.update {
                it.copy(
                    migrationRunning = true,
                    migrationScanned = 0,
                    migrationInserted = 0,
                    migrationSkipped = 0,
                    migrationExpired = 0,
                    migrationFailed = 0,
                    migrationFailedItems = emptyList(),
                    migrationError = null,
                )
            }
            try {
                var cursor: String? = null
                while (true) {
                    val page = repository.runMigration(cursor = cursor, force = force)
                    _state.update { current ->
                        current.copy(
                            migrationScanned = current.migrationScanned + page.scanned,
                            migrationInserted = current.migrationInserted + page.inserted,
                            migrationSkipped = current.migrationSkipped + page.skipped,
                            migrationExpired = current.migrationExpired + page.expired,
                            migrationFailed = current.migrationFailed + page.failed,
                            migrationFailedItems = current.migrationFailedItems + page.failedItems,
                        )
                    }
                    if (page.failed > 0) {
                        _state.update {
                            it.copy(
                                migrationRunning = false,
                                migrationError = UiText(R.string.migrate_d1_failed_items, listOf(page.failed)),
                            )
                        }
                        return@launch
                    }
                    if (page.completed || page.listComplete) {
                        val status = runCatching { repository.migrationStatus() }.getOrNull()
                        _state.update {
                            it.copy(
                                migrationRunning = false,
                                migrationCompleted = page.completed || status?.completed == true,
                                migrationMarker = status?.marker ?: it.migrationMarker,
                            )
                        }
                        _messages.send(UiText(R.string.migrate_d1_completed))
                        return@launch
                    }
                    val nextCursor = page.cursor
                    if (nextCursor.isNullOrBlank()) {
                        _state.update {
                            it.copy(
                                migrationRunning = false,
                                migrationError = UiText(R.string.check_error_missing_cursor),
                            )
                        }
                        return@launch
                    }
                    cursor = nextCursor
                }
            } catch (error: SinkException) {
                _state.update { it.copy(migrationRunning = false, migrationError = error.text) }
            }
        }
    }

    companion object {
        fun factory(repository: SinkRepository): ViewModelProvider.Factory = viewModelFactory {
            initializer { MigrateViewModel(repository) }
        }
    }
}
