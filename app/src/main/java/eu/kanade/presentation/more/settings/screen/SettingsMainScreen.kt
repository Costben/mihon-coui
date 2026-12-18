package eu.kanade.presentation.more.settings.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Icon
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.unit.dp
import androidx.navigation3.runtime.NavKey
import dev.icerock.moko.resources.StringResource
import eu.kanade.presentation.components.AppBarTitle
import eu.kanade.presentation.components.SearchToolbar
import eu.kanade.presentation.more.settings.screen.about.getVersionName
import io.github.suqi8.coui.kmp.basic.BasicComponent
import io.github.suqi8.coui.kmp.basic.Card
import io.github.suqi8.coui.kmp.basic.CardDefaults
import io.github.suqi8.coui.kmp.basic.cardListPositionOf
import io.github.suqi8.coui.kmp.preference.ArrowPreference
import io.github.suqi8.coui.kmp.squircle.SquircleShape
import io.github.suqi8.coui.kmp.theme.COUITheme
import kotlinx.serialization.Serializable
import mihon.core.navigation.AboutRoute
import mihon.core.navigation.LocalNavigator
import mihon.core.navigation.Navigator
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.automirroredrounded.ChromeReaderMode
import mihon.icons.materialsymbols.rounded.Code
import mihon.icons.materialsymbols.rounded.CollectionsBookmark
import mihon.icons.materialsymbols.rounded.Download
import mihon.icons.materialsymbols.rounded.Explore
import mihon.icons.materialsymbols.rounded.Info
import mihon.icons.materialsymbols.rounded.Palette
import mihon.icons.materialsymbols.rounded.Security
import mihon.icons.materialsymbols.rounded.Storage
import mihon.icons.materialsymbols.rounded.Sync
import mihon.presentation.core.util.isTabletUi
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.components.material.Scaffold
import tachiyomi.presentation.core.i18n.stringResource

@Serializable
data object SettingsMainScreen : NavKey {

    private enum class IconRole {
        Blue,
        Orange,
        Yellow,
        Green,
        Neutral,
    }

    @Composable
    private fun IconRole.toColor(): Color {
        val dark = isSystemInDarkTheme()
        return when (this) {
            IconRole.Blue -> if (dark) Color(0xFF1A8CFF) else Color(0xFF0080FF)
            IconRole.Orange -> if (dark) Color(0xFFF08222) else Color(0xFFFF7700)
            IconRole.Yellow -> if (dark) Color(0xFFE5A100) else Color(0xFFFFB200)
            IconRole.Green -> if (dark) Color(0xFF24B232) else Color(0xFF00BD13)
            IconRole.Neutral -> if (dark) Color(0xFF9EA4AD) else Color(0xFF5C6066)
        }
    }

    @Composable
    fun Content() {
        val navigator = LocalNavigator.current
        val twoPane = isTabletUi()
        val containerColor = COUITheme.colorScheme.surface
        val topBarState = rememberTopAppBarState()
        val focusManager = LocalFocusManager.current
        var searchQuery by rememberSaveable { mutableStateOf<String?>(null) }
        val searchListState = rememberLazyListState()

        LaunchedEffect(searchListState.isScrollInProgress) {
            if (searchListState.isScrollInProgress) {
                focusManager.clearFocus()
            }
        }

        Scaffold(
            topBarScrollBehavior = TopAppBarDefaults.pinnedScrollBehavior(topBarState),
            topBar = { scrollBehavior ->
                SearchToolbar(
                    titleContent = {
                        AppBarTitle(
                            title = stringResource(MR.strings.label_settings),
                            isPrimary = false,
                        )
                    },
                    searchQuery = searchQuery,
                    onChangeSearchQuery = { searchQuery = it },
                    placeholderText = stringResource(MR.strings.action_search_settings),
                    navigateUp = {
                        navigator.popTo { it == SettingsMainScreen }
                        navigator.pop()
                    },
                    scrollBehavior = scrollBehavior,
                )
            },
            containerColor = containerColor,
            content = { contentPadding ->
                if (!searchQuery.isNullOrBlank()) {
                    SettingsSearchResults(
                        searchKey = { searchQuery.orEmpty() },
                        listState = searchListState,
                        contentPadding = contentPadding,
                    ) { result ->
                        SearchableSettings.highlightKey = result.highlightKey
                        navigator.navigate(result.route, twoPane)
                    }
                    return@Scaffold
                }

                val state = rememberLazyListState()
                val detailScreen = if (twoPane) {
                    navigator.routes.takeLastWhile { it != SettingsMainScreen }.firstOrNull()
                } else {
                    null
                }
                if (twoPane && detailScreen != null) {
                    val selectedGroupIndex = groupedItems.indexOfFirst { group ->
                        group.any { it.screen == detailScreen }
                    }
                    if (selectedGroupIndex > 0) {
                        LaunchedEffect(detailScreen) {
                            state.animateScrollToItem(selectedGroupIndex)
                            topBarState.contentOffset = topBarState.heightOffsetLimit
                        }
                    }
                }

                LazyColumn(
                    state = state,
                    contentPadding = contentPadding,
                ) {
                    item { Spacer(modifier = Modifier.height(8.dp)) }

                    groupedItems.forEachIndexed { groupIdx, group ->
                        item(key = "settings-group-$groupIdx") {
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp),
                                cornerRadius = CardDefaults.GroupCornerRadius,
                                weight = CardDefaults.GroupWeight,
                                insideMargin = PaddingValues(0.dp),
                            ) {
                                group.forEachIndexed { idx, item ->
                                    val position = cardListPositionOf(idx, group.size)
                                    val selected = twoPane && item.screen == detailScreen
                                    val rowModifier = if (twoPane && selected) {
                                        Modifier
                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                            .clip(SquircleShape(14.dp))
                                            .background(COUITheme.colorScheme.primaryContainer.copy(alpha = 0.25f))
                                    } else {
                                        Modifier
                                    }
                                    val iconColor = item.iconRole.toColor()
                                    val startIcon: @Composable () -> Unit = {
                                        Icon(
                                            imageVector = item.icon,
                                            contentDescription = null,
                                            tint = iconColor,
                                            modifier = Modifier.size(24.dp),
                                        )
                                    }
                                    if (!twoPane) {
                                        ArrowPreference(
                                            modifier = rowModifier,
                                            title = stringResource(item.titleRes),
                                            summary = item.formatSubtitle(),
                                            startAction = startIcon,
                                            cardListPosition = position,
                                            onClick = { navigator.navigate(item.screen, twoPane) },
                                        )
                                    } else {
                                        BasicComponent(
                                            modifier = rowModifier,
                                            title = stringResource(item.titleRes),
                                            summary = item.formatSubtitle(),
                                            startAction = startIcon,
                                            cardListPosition = position,
                                            onClick = { navigator.navigate(item.screen, twoPane) },
                                        )
                                    }
                                }
                            }
                            if (groupIdx < groupedItems.lastIndex) {
                                Spacer(modifier = Modifier.height(16.dp))
                            }
                        }
                    }

                    item { Spacer(modifier = Modifier.height(16.dp)) }
                }
            },
        )
    }

    private fun Navigator.navigate(screen: NavKey, twoPane: Boolean) {
        if (twoPane) popTo { it == SettingsMainScreen }
        push(screen)
    }

    private data class Item(
        val titleRes: StringResource,
        val subtitleRes: StringResource? = null,
        val formatSubtitle: @Composable () -> String? = { subtitleRes?.let { stringResource(it) } },
        val icon: ImageVector,
        val iconRole: IconRole,
        val screen: NavKey,
    )

    private val groupedItems: List<List<Item>> = listOf(
        listOf(
            Item(
                titleRes = MR.strings.pref_category_appearance,
                subtitleRes = MR.strings.pref_appearance_summary,
                icon = MaterialSymbols.Rounded.Palette,
                iconRole = IconRole.Orange,
                screen = SettingsAppearanceScreen,
            ),
            Item(
                titleRes = MR.strings.pref_category_library,
                subtitleRes = MR.strings.pref_library_summary,
                icon = MaterialSymbols.Rounded.CollectionsBookmark,
                iconRole = IconRole.Yellow,
                screen = SettingsLibraryScreen,
            ),
            Item(
                titleRes = MR.strings.pref_category_reader,
                subtitleRes = MR.strings.pref_reader_summary,
                icon = MaterialSymbols.AutoMirroredRounded.ChromeReaderMode,
                iconRole = IconRole.Orange,
                screen = SettingsReaderScreen,
            ),
        ),
        listOf(
            Item(
                titleRes = MR.strings.pref_category_downloads,
                subtitleRes = MR.strings.pref_downloads_summary,
                icon = MaterialSymbols.Rounded.Download,
                iconRole = IconRole.Green,
                screen = SettingsDownloadScreen,
            ),
            Item(
                titleRes = MR.strings.pref_category_tracking,
                subtitleRes = MR.strings.pref_tracking_summary,
                icon = MaterialSymbols.Rounded.Sync,
                iconRole = IconRole.Blue,
                screen = SettingsTrackingScreen,
            ),
            Item(
                titleRes = MR.strings.browse,
                subtitleRes = MR.strings.pref_browse_summary,
                icon = MaterialSymbols.Rounded.Explore,
                iconRole = IconRole.Yellow,
                screen = SettingsBrowseScreen,
            ),
            Item(
                titleRes = MR.strings.label_data_storage,
                subtitleRes = MR.strings.pref_backup_summary,
                icon = MaterialSymbols.Rounded.Storage,
                iconRole = IconRole.Green,
                screen = SettingsDataScreen,
            ),
        ),
        listOf(
            Item(
                titleRes = MR.strings.pref_category_security,
                subtitleRes = MR.strings.pref_security_summary,
                icon = MaterialSymbols.Rounded.Security,
                iconRole = IconRole.Blue,
                screen = SettingsSecurityScreen,
            ),
            Item(
                titleRes = MR.strings.pref_category_advanced,
                subtitleRes = MR.strings.pref_advanced_summary,
                icon = MaterialSymbols.Rounded.Code,
                iconRole = IconRole.Neutral,
                screen = SettingsAdvancedScreen,
            ),
            Item(
                titleRes = MR.strings.pref_category_about,
                formatSubtitle = {
                    "${stringResource(MR.strings.app_name)} ${getVersionName(buildTime = null)}"
                },
                icon = MaterialSymbols.Rounded.Info,
                iconRole = IconRole.Neutral,
                screen = AboutRoute,
            ),
        ),
    )
}

/**
 * Opens settings at [screen], or at the main screen if null. In two panes, reuses open settings as the list pane and
 * shows Appearance when no [screen] is given.
 */
fun Navigator.openSettings(screen: NavKey? = null, twoPane: Boolean) {
    if (!twoPane) {
        push(screen ?: SettingsMainScreen)
        return
    }
    if (!popTo { it == SettingsMainScreen }) push(SettingsMainScreen)
    push(screen ?: SettingsAppearanceScreen)
}
