package eu.kanade.tachiyomi.ui.browse.source.local

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import dev.zacsweers.metrox.viewmodel.metroViewModel
import eu.kanade.presentation.category.components.ChangeCategoryDialog
import eu.kanade.presentation.components.AppBar
import eu.kanade.presentation.components.CouiMenuAction
import eu.kanade.presentation.components.CouiOverlayMenu
import eu.kanade.presentation.components.TabContent
import eu.kanade.tachiyomi.ui.reader.ReaderActivity
import io.github.suqi8.coui.kmp.basic.BreadcrumbBar
import io.github.suqi8.coui.kmp.basic.BreadcrumbBarDefaults
import io.github.suqi8.coui.kmp.basic.BreadcrumbItem
import io.github.suqi8.coui.kmp.basic.Button
import io.github.suqi8.coui.kmp.basic.ButtonDefaults
import io.github.suqi8.coui.kmp.basic.Card
import io.github.suqi8.coui.kmp.basic.CardDefaults
import io.github.suqi8.coui.kmp.basic.CircularProgressIndicator
import io.github.suqi8.coui.kmp.basic.EmptyState
import io.github.suqi8.coui.kmp.basic.EmptyStateDefaults
import io.github.suqi8.coui.kmp.basic.PopupPositionProvider
import io.github.suqi8.coui.kmp.basic.TagView
import io.github.suqi8.coui.kmp.basic.TagViewDefaults
import io.github.suqi8.coui.kmp.basic.Text
import io.github.suqi8.coui.kmp.squircle.SquircleShape
import io.github.suqi8.coui.kmp.theme.COUITheme
import mihon.core.navigation.CategoryRoute
import mihon.core.navigation.LocalBrowserSettingsRoute
import mihon.core.navigation.LocalNavigator
import mihon.core.navigation.MangaRoute
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.rounded.ArrowUpward
import mihon.icons.materialsymbols.rounded.Favorite
import mihon.icons.materialsymbols.rounded.Folder
import mihon.icons.materialsymbols.rounded.Image
import mihon.icons.materialsymbols.rounded.KeyboardArrowDown
import mihon.icons.materialsymbols.rounded.LocalLibrary
import mihon.icons.materialsymbols.rounded.MoreVert
import mihon.icons.materialsymbols.rounded.Refresh
import mihon.icons.materialsymbols.rounded.Settings
import tachiyomi.core.common.preference.mapAsCheckboxState
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.util.collectAsState
import tachiyomi.source.local.io.RemoteComicProtocol
import java.io.File

@Composable
fun filesTab(
    active: Boolean,
    searchQuery: String?,
    onChangeSearchQuery: (String?) -> Unit,
): TabContent {
    val navigator = LocalNavigator.current
    val viewModel = metroViewModel<LocalBrowserViewModel>()
    return TabContent(
        titleRes = MR.strings.local_browser_files,
        searchEnabled = true,
        searchQuery = searchQuery,
        onChangeSearchQuery = onChangeSearchQuery,
        placeholderText = stringResource(MR.strings.local_browser_search),
        actions = listOf(
            AppBar.Action(
                title = stringResource(MR.strings.local_browser_refresh),
                icon = MaterialSymbols.Rounded.Refresh,
                onClick = viewModel::refresh,
            ),
            AppBar.Action(
                title = stringResource(MR.strings.local_browser_settings),
                icon = MaterialSymbols.Rounded.Settings,
                onClick = { navigator.push(LocalBrowserSettingsRoute) },
            ),
        ),
        content = { padding, snackbar ->
            LocalBrowserContent(
                viewModel = viewModel,
                padding = padding,
                snackbar = snackbar,
                active = active,
                searchQuery = searchQuery,
                onClearSearch = {
                    if (!searchQuery.isNullOrEmpty()) {
                        onChangeSearchQuery("")
                    }
                },
            )
        },
    )
}

@Composable
private fun LocalBrowserContent(
    viewModel: LocalBrowserViewModel,
    padding: PaddingValues,
    snackbar: SnackbarHostState,
    active: Boolean,
    searchQuery: String?,
    onClearSearch: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val thumbnails by viewModel.preferences.localBrowserThumbnails.collectAsState()
    val columns by viewModel.preferences.localBrowserColumns.collectAsState()
    val sort by viewModel.preferences.localBrowserSort.collectAsState()
    val navigator = LocalNavigator.current
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val query = searchQuery.orEmpty()
    var showingFavorites by rememberSaveable { mutableStateOf(false) }
    var showSourceMenu by remember { mutableStateOf(false) }
    var hasLanPermission by remember { mutableStateOf(context.hasLocalNetworkPermission()) }
    var lastLocation by remember { mutableStateOf(state.rootKey to state.path) }
    val scrollStates = rememberSaveableStateHolder()

    val lanPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        hasLanPermission = granted || context.hasLocalNetworkPermission()
        if (hasLanPermission) {
            viewModel.refresh()
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val nowGranted = context.hasLocalNetworkPermission()
                if (nowGranted && !hasLanPermission) {
                    viewModel.refresh()
                }
                hasLanPermission = nowGranted
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val entries = remember(state.entries, query, sort) {
        val matching = state.entries.filter { it.name.contains(query, ignoreCase = true) }
        if (sort == 1) matching.sortedWith(compareBy({ !it.directory }, { -it.modified })) else matching
    }
    val imageIndexByKey = remember(entries) {
        var idx = 0
        entries.mapNotNull { entry ->
            if (entry.image) entry.key to idx++ else null
        }.toMap()
    }
    val images = state.entries.count { it.image }
    val openError = stringResource(MR.strings.local_browser_open_error)
    val directoryError = state.error?.let { error ->
        stringResource(
            when {
                error == LocalBrowserViewModel.DirectoryError.Timeout -> MR.strings.local_browser_directory_timeout
                state.protocol == null -> MR.strings.local_browser_directory_error
                else -> MR.strings.local_browser_remote_directory_error
            },
        )
    }
    val inLibrary = stringResource(MR.strings.in_library)

    LaunchedEffect(state.rootKey, state.path) {
        val next = state.rootKey to state.path
        if (next != lastLocation) {
            lastLocation = next
            onClearSearch()
        }
    }

    LaunchedEffect(viewModel, active) {
        if (!active) return@LaunchedEffect
        viewModel.events.collect { event ->
            when (event) {
                is LocalBrowserViewModel.Event.Read -> context.startActivity(
                    ReaderActivity.newIntent(context, event.mangaId, event.chapterId, event.pageIndex),
                )
                is LocalBrowserViewModel.Event.Details -> navigator.push(MangaRoute(event.mangaId, true))
                LocalBrowserViewModel.Event.OpenError -> snackbar.showSnackbar(openError)
                LocalBrowserViewModel.Event.AddedToLibrary -> snackbar.showSnackbar(inLibrary)
            }
        }
    }

    if (active) {
        state.categoryPicker?.let { picker ->
            ChangeCategoryDialog(
                initialSelection = picker.categories.mapAsCheckboxState { it.id in picker.selected },
                onDismissRequest = viewModel::dismissCategoryPicker,
                onEditCategories = { navigator.push(CategoryRoute) },
                onConfirm = { ids, _ -> viewModel.confirmCategories(picker.mangaId, ids) },
            )
        }
    }

    BackHandler(enabled = active && (showingFavorites || state.path.isNotEmpty())) {
        if (showingFavorites) showingFavorites = false else viewModel.up()
    }

    val favoritesLabel = stringResource(MR.strings.local_browser_favorite_folders)
    val deviceLabel = stringResource(MR.strings.local_browser_device)
    val parentLabel = stringResource(MR.strings.local_browser_parent)
    val connectLabel = stringResource(MR.strings.local_browser_connect_server)
    val currentSourceLabel = when {
        showingFavorites -> favoritesLabel
        state.protocol != null -> state.protocol!!.label
        else -> deviceLabel
    }
    val showImageControls = !showingFavorites && images > 0 && !state.loading && directoryError == null

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = padding.calculateTopPadding()),
        ) {
            // Unified single path row: [Source ▾] + transparent COUI BreadcrumbBar + optional inline count & favorite
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box {
                    val anchorShape = SquircleShape(18.dp, weight = CardDefaults.GroupWeight)
                    Row(
                        modifier = Modifier
                            .height(34.dp)
                            .clip(anchorShape)
                            .background(COUITheme.colorScheme.surfaceContainerHighest)
                            .clickable { showSourceMenu = true }
                            .padding(start = 12.dp, end = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        if (!showingFavorites && state.protocol != null) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (hasLanPermission) Color(0xFF30D158) else COUITheme.colorScheme.error,
                                    ),
                            )
                        }
                        Text(
                            text = currentSourceLabel,
                            color = COUITheme.colorScheme.onSurface,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                        )
                        Icon(
                            imageVector = MaterialSymbols.Rounded.KeyboardArrowDown,
                            contentDescription = null,
                            tint = COUITheme.colorScheme.onSurfaceVariantSummary,
                            modifier = Modifier.size(16.dp),
                        )
                    }

                    val sourceMenuActions = buildList {
                        if (!showingFavorites && state.path.isNotEmpty()) {
                            add(
                                CouiMenuAction(
                                    title = parentLabel,
                                    groupKey = "nav",
                                    onClick = viewModel::up,
                                ),
                            )
                        }
                        add(
                            CouiMenuAction(
                                title = favoritesLabel,
                                selected = showingFavorites,
                                groupKey = "sources",
                                onClick = { showingFavorites = true },
                            ),
                        )
                        add(
                            CouiMenuAction(
                                title = deviceLabel,
                                selected = !showingFavorites && state.protocol == null,
                                groupKey = "sources",
                                onClick = {
                                    showingFavorites = false
                                    viewModel.selectRoot(null)
                                },
                            ),
                        )
                        state.connections.forEach { protocol ->
                            add(
                                CouiMenuAction(
                                    title = protocol.label,
                                    selected = !showingFavorites && state.protocol == protocol,
                                    groupKey = "sources",
                                    onClick = {
                                        showingFavorites = false
                                        viewModel.selectRoot(protocol)
                                    },
                                ),
                            )
                        }
                        add(
                            CouiMenuAction(
                                title = connectLabel,
                                groupKey = "manage",
                                onClick = { navigator.push(LocalBrowserSettingsRoute) },
                            ),
                        )
                    }

                    CouiOverlayMenu(
                        expanded = showSourceMenu,
                        onDismissRequest = { showSourceMenu = false },
                        actions = sourceMenuActions,
                        alignment = PopupPositionProvider.Align.Start,
                    )
                }

                if (!showingFavorites && state.path.isNotEmpty()) {
                    val breadcrumbItems = remember(state.path) {
                        state.path.map { BreadcrumbItem(path = it) }
                    }
                    BreadcrumbBar(
                        items = breadcrumbItems,
                        onItemClick = { index -> viewModel.goTo(index + 1) },
                        modifier = Modifier.weight(1f),
                        colors = BreadcrumbBarDefaults.breadcrumbBarColors(
                            color = COUITheme.colorScheme.onSurfaceVariantSummary,
                            highlightColor = COUITheme.colorScheme.onSurface,
                            separatorColor = COUITheme.colorScheme.onSurfaceVariantActions,
                            backgroundColor = Color.Transparent,
                            highlightBackgroundColor = Color.Transparent,
                        ),
                        insideMargin = PaddingValues(horizontal = 2.dp, vertical = 0.dp),
                    )
                } else if (!showingFavorites) {
                    Text(
                        text = if (state.protocol != null) {
                            stringResource(MR.strings.local_browser_root)
                        } else {
                            state.rootName.ifBlank { stringResource(MR.strings.local_browser_root) }
                        },
                        color = COUITheme.colorScheme.onSurfaceVariantSummary,
                        fontSize = 13.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                } else {
                    Spacer(Modifier.weight(1f))
                }

                if (showImageControls) {
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(COUITheme.colorScheme.surfaceContainerHigh)
                            .padding(horizontal = 9.dp, vertical = 5.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = stringResource(MR.strings.local_browser_image_count, images),
                            color = COUITheme.colorScheme.onSurfaceVariantSummary,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(COUITheme.colorScheme.surfaceContainerHigh)
                            .clickable(enabled = !state.opening) { viewModel.addToLibrary() },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = MaterialSymbols.Rounded.Favorite,
                            contentDescription = stringResource(MR.strings.add_to_library),
                            tint = COUITheme.colorScheme.onSurface,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }

            if (showingFavorites) {
                FavoriteFolders(
                    folders = state.folders,
                    columns = columns,
                    bottomPadding = padding.calculateBottomPadding(),
                    showThumbnails = active && thumbnails,
                    loadThumbnail = viewModel::loadFavoriteThumbnail,
                    onOpen = {
                        viewModel.openFavorite(it)
                        showingFavorites = false
                    },
                    onRemove = viewModel::removeFolderFavorite,
                    onEmptyAction = { showingFavorites = false },
                )
                return@Column
            }

            if (state.protocol != null && !hasLanPermission) {
                LocalNetworkPermissionBanner(
                    onGrant = { lanPermissionLauncher.launch(PERMISSION_ACCESS_LOCAL_NETWORK) },
                    onOpenSettings = context::openAppPermissionSettings,
                )
            }

            if (state.opening || (state.loading && state.entries.isNotEmpty())) {
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth(),
                    color = COUITheme.colorScheme.primary,
                )
            }

            if (directoryError != null && state.entries.isNotEmpty()) {
                Text(
                    text = directoryError,
                    color = COUITheme.colorScheme.error,
                    fontSize = 13.sp,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                )
            }

            BoxWithConstraints(Modifier.fillMaxSize()) {
                val gridColumns = fileGridColumns(columns, maxWidth)
                when {
                    state.loading && state.entries.isEmpty() -> {
                        CircularProgressIndicator(
                            modifier = Modifier
                                .align(Alignment.Center)
                                .padding(bottom = padding.calculateBottomPadding()),
                            size = 32.dp,
                        )
                    }
                    directoryError != null && state.entries.isEmpty() -> {
                        EmptyState(
                            title = directoryError,
                            actionText = if (state.protocol != null && !hasLanPermission) {
                                stringResource(MR.strings.local_browser_local_network_grant)
                            } else {
                                stringResource(MR.strings.action_retry)
                            },
                            onActionClick = {
                                if (state.protocol != null && !hasLanPermission) {
                                    lanPermissionLauncher.launch(PERMISSION_ACCESS_LOCAL_NETWORK)
                                } else {
                                    viewModel.refresh()
                                }
                            },
                            colors = EmptyStateDefaults.emptyStateColors(
                                actionColor = COUITheme.colorScheme.primary,
                            ),
                            illustration = {
                                Icon(
                                    imageVector = MaterialSymbols.Rounded.Folder,
                                    contentDescription = null,
                                    tint = COUITheme.colorScheme.primary,
                                    modifier = Modifier.size(44.dp),
                                )
                            },
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 24.dp)
                                .padding(bottom = padding.calculateBottomPadding()),
                        )
                    }
                    entries.isEmpty() -> {
                        EmptyState(
                            title = stringResource(
                                if (query.isBlank()) {
                                    MR.strings.local_browser_empty
                                } else {
                                    MR.strings.local_browser_no_results
                                },
                            ),
                            subtitle = if (query.isBlank()) {
                                stringResource(MR.strings.local_browser_formats)
                            } else {
                                null
                            },
                            actionText = if (query.isBlank()) {
                                stringResource(MR.strings.local_browser_settings)
                            } else {
                                stringResource(MR.strings.local_browser_refresh)
                            },
                            onActionClick = {
                                if (query.isBlank()) {
                                    navigator.push(LocalBrowserSettingsRoute)
                                } else {
                                    onClearSearch()
                                }
                            },
                            colors = EmptyStateDefaults.emptyStateColors(
                                actionColor = COUITheme.colorScheme.primary,
                            ),
                            illustration = {
                                Icon(
                                    imageVector = MaterialSymbols.Rounded.Folder,
                                    contentDescription = null,
                                    tint = COUITheme.colorScheme.primary,
                                    modifier = Modifier.size(44.dp),
                                )
                            },
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 24.dp)
                                .padding(bottom = padding.calculateBottomPadding()),
                        )
                    }
                    else -> {
                        scrollStates.SaveableStateProvider(state.rootKey + "/" + state.path.joinToString("/")) {
                            LazyVerticalGrid(
                                columns = GridCells.Fixed(gridColumns),
                                state = rememberLazyGridState(),
                                contentPadding = PaddingValues(
                                    start = 16.dp,
                                    top = 8.dp,
                                    end = 16.dp,
                                    bottom = 16.dp + padding.calculateBottomPadding(),
                                ),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalArrangement = Arrangement.spacedBy(16.dp),
                            ) {
                                if (state.path.isNotEmpty() && images == 0) {
                                    item(key = "parent") {
                                        LocalTile(
                                            name = stringResource(MR.strings.local_browser_parent),
                                            kind = stringResource(MR.strings.local_browser_parent_hint),
                                            badge = null,
                                            icon = {
                                                Icon(
                                                    imageVector = MaterialSymbols.Rounded.ArrowUpward,
                                                    contentDescription = null,
                                                    tint = COUITheme.colorScheme.onSurfaceVariantSummary,
                                                    modifier = Modifier.size(40.dp),
                                                )
                                            },
                                            onClick = viewModel::up,
                                        )
                                    }
                                }
                                items(entries, key = { it.key }) { entry ->
                                    var showMenu by remember { mutableStateOf(false) }
                                    val kind = when {
                                        entry.directory -> stringResource(MR.strings.local_browser_folder)
                                        entry.image -> null
                                        else -> entry.name.substringAfterLast('.').uppercase()
                                    }
                                    val badge = when {
                                        entry.directory -> stringResource(MR.strings.local_browser_folder)
                                        entry.image -> "P${(imageIndexByKey[entry.key] ?: 0) + 1}"
                                        else -> entry.name.substringAfterLast('.').uppercase()
                                    }
                                    val menuActions = if (entry.directory) {
                                        val saved = state.folderFavorite(entry.name) != null
                                        val label = stringResource(
                                            if (saved) {
                                                MR.strings.local_browser_unfavorite_folder
                                            } else {
                                                MR.strings.local_browser_favorite_folder
                                            },
                                        )
                                        listOf(
                                            CouiMenuAction(
                                                title = label,
                                                onClick = { viewModel.toggleFolder(entry) },
                                            ),
                                        )
                                    } else {
                                        listOf(
                                            CouiMenuAction(
                                                title = stringResource(MR.strings.add_to_library),
                                                onClick = { viewModel.addToLibrary(entry) },
                                            ),
                                            CouiMenuAction(
                                                title = stringResource(MR.strings.local_browser_details),
                                                onClick = { viewModel.open(entry, details = true) },
                                            ),
                                        )
                                    }
                                    LocalTile(
                                        name = entry.name,
                                        kind = kind,
                                        badge = badge,
                                        icon = {
                                            Icon(
                                                imageVector = when {
                                                    entry.directory -> MaterialSymbols.Rounded.Folder
                                                    entry.image -> MaterialSymbols.Rounded.Image
                                                    else -> MaterialSymbols.Rounded.LocalLibrary
                                                },
                                                contentDescription = null,
                                                tint = COUITheme.colorScheme.onSurfaceVariantSummary,
                                                modifier = Modifier.size(40.dp),
                                            )
                                        },
                                        thumbnail = {
                                            if (active && thumbnails && entry.hasThumbnail) {
                                                LocalThumbnail(entry.key, entry.modified) { viewModel.loadThumbnail(entry) }
                                            }
                                        },
                                        onClick = {
                                            if (entry.directory) viewModel.enter(entry) else viewModel.open(entry)
                                        },
                                        onLongClick = { showMenu = true },
                                        onMoreClick = { showMenu = true },
                                        menu = {
                                            CouiOverlayMenu(
                                                expanded = showMenu,
                                                onDismissRequest = { showMenu = false },
                                                actions = menuActions,
                                            )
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
}

@Composable
private fun LocalNetworkPermissionBanner(
    onGrant: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        insideMargin = PaddingValues(14.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(MR.strings.local_browser_local_network_title),
                    color = COUITheme.colorScheme.onSurface,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                TagView(
                    text = "Android 17",
                    colors = TagViewDefaults.tagViewColors(
                        containerColor = COUITheme.colorScheme.primary.copy(alpha = 0.16f),
                        contentColor = COUITheme.colorScheme.primary,
                        strokeColor = Color.Transparent,
                    ),
                    strokeWidth = 0.dp,
                )
            }
            Text(
                text = stringResource(MR.strings.local_browser_local_network_summary),
                color = COUITheme.colorScheme.onSurfaceVariantSummary,
                fontSize = 12.5.sp,
                lineHeight = 17.sp,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColorsPrimary(),
                    onClick = onGrant,
                ) {
                    Text(
                        text = stringResource(MR.strings.local_browser_local_network_grant),
                        color = COUITheme.colorScheme.onPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                Button(
                    colors = ButtonDefaults.buttonColors(),
                    onClick = onOpenSettings,
                ) {
                    Text(
                        text = stringResource(MR.strings.local_browser_open_settings),
                        color = COUITheme.colorScheme.onSurface,
                        fontSize = 13.sp,
                    )
                }
            }
        }
    }
}

@Composable
private fun FavoriteFolders(
    folders: List<LocalBrowserViewModel.FavoriteFolder>,
    columns: Int,
    bottomPadding: Dp,
    showThumbnails: Boolean,
    loadThumbnail: suspend (LocalBrowserViewModel.FavoriteFolder) -> File?,
    onOpen: (LocalBrowserViewModel.FavoriteFolder) -> Unit,
    onRemove: (LocalBrowserViewModel.FavoriteFolder) -> Unit,
    onEmptyAction: () -> Unit,
) {
    if (folders.isEmpty()) {
        EmptyState(
            title = stringResource(MR.strings.local_browser_favorites_empty),
            actionText = stringResource(MR.strings.local_browser_device),
            onActionClick = onEmptyAction,
            colors = EmptyStateDefaults.emptyStateColors(
                actionColor = COUITheme.colorScheme.primary,
            ),
            illustration = {
                Icon(
                    imageVector = MaterialSymbols.Rounded.Folder,
                    contentDescription = null,
                    tint = COUITheme.colorScheme.primary,
                    modifier = Modifier.size(44.dp),
                )
            },
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp)
                .padding(bottom = bottomPadding),
        )
        return
    }
    val duplicateNames = remember(folders) {
        folders.groupingBy { it.name.lowercase() }.eachCount().filterValues { it > 1 }.keys
    }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        LazyVerticalGrid(
            columns = GridCells.Fixed(fileGridColumns(columns, maxWidth)),
            contentPadding = PaddingValues(
                start = 16.dp,
                top = 8.dp,
                end = 16.dp,
                bottom = 16.dp + bottomPadding,
            ),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            items(folders, key = { it.key }) { folder ->
                var showMenu by remember { mutableStateOf(false) }
                val showSource = folder.name.lowercase() in duplicateNames || !folder.available
                val source = folder.protocol?.label ?: stringResource(MR.strings.local_browser_device)
                val details = if (showSource) {
                    val location = (listOf(source) + folder.path.dropLast(1)).joinToString(" / ")
                    if (folder.available) {
                        location
                    } else {
                        stringResource(MR.strings.local_browser_favorite_unavailable, location)
                    }
                } else {
                    null
                }
                val removeLabel = stringResource(MR.strings.local_browser_unfavorite_folder)
                LocalTile(
                    name = folder.name,
                    kind = details,
                    badge = source,
                    wrapKind = true,
                    icon = {
                        Icon(
                            imageVector = MaterialSymbols.Rounded.Folder,
                            contentDescription = null,
                            tint = COUITheme.colorScheme.onSurfaceVariantSummary,
                            modifier = Modifier.size(40.dp),
                        )
                    },
                    thumbnail = {
                        if (showThumbnails && folder.available) {
                            LocalThumbnail(folder.key) { loadThumbnail(folder) }
                        }
                    },
                    onClick = {
                        if (folder.available) onOpen(folder) else showMenu = true
                    },
                    onLongClick = { showMenu = true },
                    onMoreClick = { showMenu = true },
                    menu = {
                        CouiOverlayMenu(
                            expanded = showMenu,
                            onDismissRequest = { showMenu = false },
                            actions = listOf(
                                CouiMenuAction(
                                    title = removeLabel,
                                    onClick = { onRemove(folder) },
                                ),
                            ),
                        )
                    },
                )
            }
        }
    }
}

private fun fileGridColumns(columns: Int, width: Dp): Int =
    if (columns == 0) maxOf(3, (width / 180.dp).toInt()) else columns.coerceIn(2, 6)

@Composable
private fun LocalThumbnail(key: String, modified: Long = 0, load: suspend () -> File?) {
    val thumbnail by produceState<File?>(null, key, modified) {
        value = load()
    }
    thumbnail?.let {
        AsyncImage(
            model = it,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
    }
}

@Composable
private fun LocalTile(
    name: String,
    kind: String?,
    badge: String?,
    icon: @Composable () -> Unit,
    onClick: () -> Unit,
    thumbnail: @Composable () -> Unit = {},
    onLongClick: (() -> Unit)? = null,
    onMoreClick: (() -> Unit)? = null,
    menu: @Composable () -> Unit = {},
    wrapKind: Boolean = false,
) {
    val shape = SquircleShape(16.dp)
    Box {
        Column(
            modifier = Modifier
                .clip(shape)
                .combinedClickable(
                    onClick = onClick,
                    onLongClick = onLongClick,
                ),
            verticalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(0.75f)
                    .clip(shape)
                    .background(COUITheme.colorScheme.surfaceContainer),
                contentAlignment = Alignment.Center,
            ) {
                icon()
                thumbnail()
                if (!badge.isNullOrBlank()) {
                    TagView(
                        text = badge,
                        cornerRadius = 6.dp,
                        strokeWidth = 0.dp,
                        colors = TagViewDefaults.tagViewColors(
                            containerColor = Color.Black.copy(alpha = 0.62f),
                            contentColor = Color.White,
                            strokeColor = Color.Transparent,
                        ),
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(8.dp),
                    )
                }
                if (onMoreClick != null) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp)
                            .size(24.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.56f))
                            .clickable(onClick = onMoreClick),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = MaterialSymbols.Rounded.MoreVert,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(15.dp),
                        )
                    }
                }
            }
            Text(
                text = name,
                fontSize = 13.sp,
                lineHeight = 17.sp,
                color = COUITheme.colorScheme.onSurface,
                fontWeight = FontWeight.Medium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 2.dp),
            )
            if (kind != null) {
                Text(
                    text = kind,
                    style = MaterialTheme.typography.labelSmall,
                    color = COUITheme.colorScheme.onSurfaceVariantSummary,
                    maxLines = if (wrapKind) Int.MAX_VALUE else 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 2.dp),
                )
            }
        }
        menu()
    }
}
