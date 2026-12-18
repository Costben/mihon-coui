package eu.kanade.presentation.components

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.icerock.moko.resources.StringResource
import io.github.suqi8.coui.kmp.basic.TabRowDefaults
import io.github.suqi8.coui.kmp.basic.TabRowWithContour
import io.github.suqi8.coui.kmp.blur.LocalBackdrop
import io.github.suqi8.coui.kmp.blur.isBlurEnabled
import io.github.suqi8.coui.kmp.theme.COUITheme
import kotlinx.coroutines.launch
import tachiyomi.presentation.core.components.material.CouiSnackbarHost
import tachiyomi.presentation.core.components.material.Scaffold
import tachiyomi.presentation.core.components.material.TabText
import tachiyomi.presentation.core.i18n.stringResource

@Composable
fun TabbedScreen(
    titleRes: StringResource,
    tabs: List<TabContent>,
    state: PagerState = rememberPagerState { tabs.size },
    searchQuery: String? = null,
    onChangeSearchQuery: (String?) -> Unit = {},
) {
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    Scaffold(
        topBar = { scrollBehavior ->
            val tab = tabs[state.currentPage]
            val searchEnabled = tab.searchEnabled
            val tabLabels = tabs.map { stringResource(it.titleRes) }
            val effectiveSearchQuery = if (tab.onChangeSearchQuery != null) tab.searchQuery else searchQuery
            val effectiveOnChangeSearchQuery = tab.onChangeSearchQuery ?: onChangeSearchQuery
            val effectiveOnSearch = tab.onSearch ?: {}

            SearchToolbar(
                titleContent = { AppBarTitle(stringResource(titleRes), isPrimary = true) },
                searchEnabled = searchEnabled,
                searchQuery = if (searchEnabled) effectiveSearchQuery else null,
                onChangeSearchQuery = effectiveOnChangeSearchQuery,
                placeholderText = tab.placeholderText,
                onSearch = effectiveOnSearch,
                actions = if (tab.actions.isNotEmpty()) {
                    { AppBarActions(tab.actions) }
                } else {
                    null
                },
                scrollBehavior = scrollBehavior,
                bottomContent = {
                    val activeBackdrop = if (isBlurEnabled()) LocalBackdrop.current else null
                    val glass = activeBackdrop != null
                    val onSurface = COUITheme.colorScheme.onSurface
                    TabRowWithContour(
                        tabs = tabLabels,
                        selectedTabIndex = state.currentPage,
                        onTabSelected = { index ->
                            scope.launch { state.animateScrollToPage(index) }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 16.dp, top = 2.dp, bottom = 8.dp),
                        colors = if (glass) {
                            TabRowDefaults.tabRowColors(
                                contentColor = onSurface,
                                selectedContentColor = onSurface,
                            )
                        } else {
                            TabRowDefaults.opaqueTabRowColors(
                                contentColor = onSurface,
                                selectedContentColor = onSurface,
                            )
                        },
                        minWidth = TabRowDefaults.TabRowWithContourMinWidth,
                        maxWidth = Dp.Infinity,
                        height = TabRowDefaults.TabRowWithContourHeight,
                        cornerRadius = TabRowDefaults.TabRowWithContourCornerRadius,
                        contourPadding = TabRowDefaults.TabRowWithContourPadding,
                        backdrop = activeBackdrop,
                        dragSelectionEnabled = true,
                        commitOnRelease = true,
                        touchMotionEnabled = true,
                        tabContent = { index, label, _ ->
                            TabText(
                                text = label,
                                badgeCount = tabs[index].badgeNumber,
                            )
                        },
                    )
                },
            )
        },
        snackbarHost = { CouiSnackbarHost(hostState = snackbarHostState) },
    ) { contentPadding ->
        HorizontalPager(
            modifier = Modifier.fillMaxSize(),
            state = state,
            verticalAlignment = Alignment.Top,
        ) { page ->
            tabs[page].content(
                contentPadding,
                snackbarHostState,
            )
        }
    }
}

data class TabContent(
    val titleRes: StringResource,
    val badgeNumber: Int? = null,
    val searchEnabled: Boolean = false,
    val searchQuery: String? = null,
    val onChangeSearchQuery: ((String?) -> Unit)? = null,
    val onSearch: ((String) -> Unit)? = null,
    val placeholderText: String? = null,
    val actions: List<AppBar.AppBarAction> = listOf(),
    val content: @Composable (contentPadding: PaddingValues, snackbarHostState: SnackbarHostState) -> Unit,
)
