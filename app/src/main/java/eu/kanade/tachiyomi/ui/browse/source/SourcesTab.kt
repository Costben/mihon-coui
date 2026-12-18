package eu.kanade.tachiyomi.ui.browse.source

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.zacsweers.metrox.viewmodel.assistedMetroViewModel
import dev.zacsweers.metrox.viewmodel.metroViewModel
import eu.kanade.presentation.browse.GlobalSearchContent
import eu.kanade.presentation.browse.SourceOptionsDialog
import eu.kanade.presentation.browse.SourceUiModel
import eu.kanade.presentation.browse.SourcesScreen
import eu.kanade.presentation.components.AppBar
import eu.kanade.presentation.components.TabContent
import eu.kanade.tachiyomi.ui.browse.source.globalsearch.GlobalSearchViewModel
import eu.kanade.tachiyomi.ui.browse.source.globalsearch.SourceFilter
import io.github.suqi8.coui.kmp.basic.Card
import io.github.suqi8.coui.kmp.basic.CardDefaults
import io.github.suqi8.coui.kmp.basic.cardListPositionOf
import io.github.suqi8.coui.kmp.preference.ArrowPreference
import io.github.suqi8.coui.kmp.theme.COUITheme
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import mihon.core.navigation.BrowseSourceRoute
import mihon.core.navigation.LocalNavigator
import mihon.core.navigation.MangaRoute
import mihon.core.navigation.SourcesFilterRoute
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.rounded.DoneAll
import mihon.icons.materialsymbols.rounded.FilterList
import mihon.icons.materialsymbols.rounded.Keep
import mihon.icons.materialsymbols.rounded.Search
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.components.material.padding
import tachiyomi.presentation.core.i18n.stringResource

@Composable
fun sourcesTab(
    searchQuery: String?,
    onChangeSearchQuery: (String?) -> Unit,
): TabContent {
    val navigator = LocalNavigator.current
    val viewModel = metroViewModel<SourcesViewModel>()
    val state by viewModel.state.collectAsStateWithLifecycle()

    val globalSearchViewModel =
        assistedMetroViewModel<GlobalSearchViewModel, GlobalSearchViewModel.Factory> {
            create(initialQuery = "", initialExtensionFilter = null)
        }
    val globalSearchState by globalSearchViewModel.state.collectAsState()
    var submittedGlobalQuery by rememberSaveable { mutableStateOf<String?>(null) }

    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current

    LaunchedEffect(searchQuery) {
        if (searchQuery.isNullOrBlank()) {
            submittedGlobalQuery = null
        } else if (submittedGlobalQuery != null && searchQuery != submittedGlobalQuery) {
            submittedGlobalQuery = null
        }
    }

    val runInlineGlobalSearch: (String) -> Unit = { query ->
        val trimmed = query.trim()
        if (trimmed.isNotEmpty()) {
            submittedGlobalQuery = trimmed
            globalSearchViewModel.updateSearchQuery(trimmed)
            globalSearchViewModel.search()
            focusManager.clearFocus()
            keyboardController?.hide()
        }
    }

    return TabContent(
        titleRes = MR.strings.label_sources,
        searchEnabled = true,
        searchQuery = searchQuery,
        onChangeSearchQuery = onChangeSearchQuery,
        onSearch = runInlineGlobalSearch,
        placeholderText = stringResource(MR.strings.action_global_search_hint),
        actions = listOf(
            AppBar.Action(
                title = stringResource(MR.strings.action_filter),
                icon = MaterialSymbols.Rounded.FilterList,
                onClick = { navigator.push(SourcesFilterRoute) },
            ),
        ),
        content = { contentPadding, snackbarHostState ->
            val activeGlobalQuery = submittedGlobalQuery
            if (!activeGlobalQuery.isNullOrBlank()) {
                Column(modifier = Modifier.fillMaxSize()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = contentPadding.calculateTopPadding()),
                    ) {
                        if (globalSearchState.progress in 1..<globalSearchState.total) {
                            LinearProgressIndicator(
                                progress = { globalSearchState.progress / globalSearchState.total.toFloat() },
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }

                        Row(
                            modifier = Modifier
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 16.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(MaterialTheme.padding.small),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            FilterChip(
                                selected = globalSearchState.sourceFilter == SourceFilter.PinnedOnly,
                                onClick = { globalSearchViewModel.setSourceFilter(SourceFilter.PinnedOnly) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = MaterialSymbols.Rounded.Keep,
                                        contentDescription = null,
                                        modifier = Modifier.size(FilterChipDefaults.IconSize),
                                    )
                                },
                                label = { Text(text = stringResource(MR.strings.pinned_sources)) },
                            )
                            FilterChip(
                                selected = globalSearchState.sourceFilter == SourceFilter.All,
                                onClick = { globalSearchViewModel.setSourceFilter(SourceFilter.All) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = MaterialSymbols.Rounded.DoneAll,
                                        contentDescription = null,
                                        modifier = Modifier.size(FilterChipDefaults.IconSize),
                                    )
                                },
                                label = { Text(text = stringResource(MR.strings.all)) },
                            )

                            VerticalDivider(modifier = Modifier.height(FilterChipDefaults.Height))

                            FilterChip(
                                selected = globalSearchState.onlyShowHasResults,
                                onClick = { globalSearchViewModel.toggleFilterResults() },
                                leadingIcon = {
                                    Icon(
                                        imageVector = MaterialSymbols.Rounded.FilterList,
                                        contentDescription = null,
                                        modifier = Modifier.size(FilterChipDefaults.IconSize),
                                    )
                                },
                                label = { Text(text = stringResource(MR.strings.has_results)) },
                            )
                        }
                    }

                    GlobalSearchContent(
                        items = globalSearchState.filteredItems,
                        contentPadding = PaddingValues(bottom = contentPadding.calculateBottomPadding()),
                        getManga = { globalSearchViewModel.getManga(it) },
                        onClickSource = {
                            navigator.push(BrowseSourceRoute(it.id, activeGlobalQuery))
                        },
                        onClickItem = { navigator.push(MangaRoute(it.id, true)) },
                        onLongClickItem = { navigator.push(MangaRoute(it.id, true)) },
                    )
                }
            } else {
                val query = searchQuery?.trim().orEmpty()
                val displayState = remember(state, query) {
                    if (query.isEmpty()) {
                        state
                    } else {
                        state.copy(items = filterSourceItems(state.items, query))
                    }
                }

                SourcesScreen(
                    state = displayState,
                    contentPadding = contentPadding,
                    onClickItem = { source, listing ->
                        navigator.push(BrowseSourceRoute(source.id, listing.query))
                    },
                    onClickPin = viewModel::togglePin,
                    onLongClickItem = viewModel::showSourceDialog,
                    searchBanner = if (query.isNotEmpty()) {
                        {
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 6.dp),
                                cornerRadius = CardDefaults.GroupCornerRadius,
                                weight = CardDefaults.GroupWeight,
                                insideMargin = PaddingValues(0.dp),
                            ) {
                                ArrowPreference(
                                    title = stringResource(MR.strings.action_global_search_query, query),
                                    startAction = {
                                        Icon(
                                            imageVector = MaterialSymbols.Rounded.Search,
                                            contentDescription = null,
                                            tint = COUITheme.colorScheme.primary,
                                            modifier = Modifier.size(22.dp),
                                        )
                                    },
                                    cardListPosition = cardListPositionOf(0, 1),
                                    onClick = { runInlineGlobalSearch(query) },
                                )
                            }
                        }
                    } else {
                        null
                    },
                )
            }

            state.dialog?.let { dialog ->
                val source = dialog.source
                SourceOptionsDialog(
                    source = source,
                    onClickPin = {
                        viewModel.togglePin(source)
                        viewModel.closeDialog()
                    },
                    onClickDisable = {
                        viewModel.toggleSource(source)
                        viewModel.closeDialog()
                    },
                    onDismiss = viewModel::closeDialog,
                )
            }

            val internalErrString = stringResource(MR.strings.internal_error)
            LaunchedEffect(Unit) {
                viewModel.events.collectLatest { event ->
                    when (event) {
                        SourcesViewModel.Event.FailedFetchingSources -> {
                            launch { snackbarHostState.showSnackbar(internalErrString) }
                        }
                    }
                }
            }
        },
    )
}

private fun filterSourceItems(
    items: List<SourceUiModel>,
    query: String,
): List<SourceUiModel> {
    val result = mutableListOf<SourceUiModel>()
    var pendingHeader: SourceUiModel.Header? = null
    for (item in items) {
        when (item) {
            is SourceUiModel.Header -> {
                pendingHeader = item
            }
            is SourceUiModel.Item -> {
                if (
                    item.source.name.contains(query, ignoreCase = true) ||
                    item.source.lang.contains(query, ignoreCase = true)
                ) {
                    pendingHeader?.let {
                        result.add(it)
                        pendingHeader = null
                    }
                    result.add(item)
                }
            }
        }
    }
    return result
}
