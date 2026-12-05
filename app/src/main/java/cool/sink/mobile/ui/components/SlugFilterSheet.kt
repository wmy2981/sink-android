package cool.sink.mobile.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FilterAlt
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import cool.sink.mobile.R
import cool.sink.mobile.data.SearchItem
import cool.sink.mobile.data.SinkException
import cool.sink.mobile.data.SinkRepository
import cool.sink.mobile.ui.asString
import cool.sink.mobile.ui.rememberAppHaptics
import cool.sink.mobile.util.UiText
import cool.sink.mobile.util.decodeUrlForDisplay
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun SlugFilterRow(
    repository: SinkRepository,
    selectedSlugs: List<String>,
    onSlugsChange: (List<String>) -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = rememberAppHaptics()
    var showSheet by remember { mutableStateOf(false) }

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            FilterChip(
                selected = selectedSlugs.isNotEmpty(),
                onClick = {
                    haptics.tap()
                    showSheet = true
                },
                leadingIcon = {
                    Icon(Icons.Rounded.FilterAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                },
                label = {
                    Text(
                        if (selectedSlugs.isEmpty()) {
                            stringResource(R.string.slug_filter_button)
                        } else {
                            stringResource(R.string.slug_filter_count, selectedSlugs.size)
                        },
                    )
                },
            )
            selectedSlugs.forEach { slug ->
                InputChip(
                    selected = true,
                    onClick = {
                        haptics.tick()
                        onSlugsChange(selectedSlugs - slug)
                    },
                    label = { Text(slug, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    trailingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.action_remove),
                            modifier = Modifier.size(16.dp),
                        )
                    },
                )
            }
            if (selectedSlugs.size >= 2) {
                TextButton(
                    onClick = {
                        haptics.tap()
                        onSlugsChange(emptyList())
                    },
                ) {
                    Text(stringResource(R.string.action_clear))
                }
            }
        }
    }

    if (showSheet) {
        SlugPickerSheet(
            repository = repository,
            initialSelected = selectedSlugs,
            onApply = {
                showSheet = false
                onSlugsChange(it)
            },
            onDismiss = { showSheet = false },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SlugPickerSheet(
    repository: SinkRepository,
    initialSelected: List<String>,
    onApply: (List<String>) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    val haptics = rememberAppHaptics()
    var query by remember { mutableStateOf("") }
    var selected by remember(initialSelected) { mutableStateOf(initialSelected) }
    var results by remember { mutableStateOf<List<SearchItem>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<UiText?>(null) }

    LaunchedEffect(query) {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) {
            loading = false
            error = null
            results = emptyList()
            return@LaunchedEffect
        }
        loading = true
        error = null
        delay(300)
        try {
            results = repository.searchLinks(trimmed)
            loading = false
        } catch (e: SinkException) {
            loading = false
            error = e.text
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(stringResource(R.string.slug_filter_sheet_title), style = MaterialTheme.typography.titleMedium)
                if (selected.isNotEmpty()) {
                    TextButton(
                        onClick = {
                            haptics.tap()
                            selected = emptyList()
                        },
                    ) {
                        Text(stringResource(R.string.action_clear))
                    }
                }
            }

            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text(stringResource(R.string.slug_filter_search_placeholder)) },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) {
                            Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.cd_clear_search))
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(28.dp),
                colors = sinkTextFieldColors(),
            )

            val trimmed = query.trim()
            if (trimmed.isNotEmpty() && trimmed !in selected && results.none { it.slug == trimmed }) {
                TextButton(
                    onClick = {
                        haptics.tick()
                        selected = (selected + trimmed).distinct()
                    },
                    modifier = Modifier.align(Alignment.Start),
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.slug_filter_add_exact, trimmed))
                }
            }

            if (selected.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    selected.forEach { slug ->
                        InputChip(
                            selected = true,
                            onClick = {
                                haptics.tick()
                                selected = selected - slug
                            },
                            label = { Text(slug) },
                            trailingIcon = {
                                Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                            },
                        )
                    }
                }
            }

            HorizontalDivider()

            when {
                loading -> Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 28.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    SinkLoadingIndicator(modifier = Modifier.size(36.dp))
                }

                error != null -> Text(
                    text = error?.asString().orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )

                trimmed.isEmpty() -> Text(
                    text = stringResource(R.string.slug_filter_search_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 12.dp),
                )

                results.isEmpty() -> Text(
                    text = stringResource(R.string.state_no_results),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 12.dp),
                )

                else -> LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 300.dp),
                    contentPadding = PaddingValues(vertical = 4.dp),
                ) {
                    items(results, key = { it.slug }) { item ->
                        val checked = item.slug in selected
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    val nextChecked = !checked
                                    haptics.toggle(nextChecked)
                                    selected = if (checked) selected - item.slug else selected + item.slug
                                }
                                .padding(horizontal = 6.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Checkbox(
                                checked = checked,
                                onCheckedChange = { isChecked ->
                                    haptics.toggle(isChecked)
                                    selected = if (isChecked) selected + item.slug else selected - item.slug
                                },
                            )
                            Spacer(Modifier.width(8.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    text = item.slug,
                                    style = MaterialTheme.typography.bodyMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = decodeUrlForDisplay(item.url),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }

            Button(
                onClick = {
                    haptics.confirm()
                    val result = selected
                    scope.launch {
                        try {
                            sheetState.hide()
                        } finally {
                            onApply(result)
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(stringResource(R.string.action_confirm))
            }
        }
    }
}
