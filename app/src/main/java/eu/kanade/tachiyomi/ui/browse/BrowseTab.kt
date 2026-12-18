package eu.kanade.tachiyomi.ui.browse

import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.result.ResultEffect
import dev.zacsweers.metrox.viewmodel.metroViewModel
import eu.kanade.presentation.components.TabbedScreen
import eu.kanade.tachiyomi.ui.browse.extension.ExtensionsViewModel
import eu.kanade.tachiyomi.ui.browse.extension.extensionsTab
import eu.kanade.tachiyomi.ui.browse.migration.sources.migrateSourceTab
import eu.kanade.tachiyomi.ui.browse.source.local.filesTab
import eu.kanade.tachiyomi.ui.browse.source.sourcesTab
import eu.kanade.tachiyomi.ui.home.TopLevelRoute
import eu.kanade.tachiyomi.ui.main.MainActivity
import tachiyomi.i18n.MR

@Composable
fun BrowseTab() {
    val context = LocalContext.current

    // Hoisted for sources, files & extensions tabs' inline search bars
    var sourcesSearchQuery by rememberSaveable { mutableStateOf<String?>(null) }
    var filesSearchQuery by rememberSaveable { mutableStateOf<String?>(null) }
    val extensionsViewModel = metroViewModel<ExtensionsViewModel>()
    val extensionsSearchQuery by extensionsViewModel.searchQuery.collectAsStateWithLifecycle()

    val pagerState = rememberPagerState { 4 }

    val tabs = listOf(
        sourcesTab(
            searchQuery = sourcesSearchQuery,
            onChangeSearchQuery = { sourcesSearchQuery = it },
        ),
        filesTab(
            active = pagerState.settledPage == 1,
            searchQuery = filesSearchQuery,
            onChangeSearchQuery = { filesSearchQuery = it },
        ),
        extensionsTab(extensionsViewModel),
        migrateSourceTab(),
    )

    TabbedScreen(
        titleRes = MR.strings.browse,
        tabs = tabs,
        state = pagerState,
        searchQuery = extensionsSearchQuery,
        onChangeSearchQuery = extensionsViewModel::search,
    )

    LaunchedEffect(Unit) {
        (context as? MainActivity)?.ready = true
    }

    ResultEffect<BrowseShowExtensionsEvent> {
        pagerState.scrollToPage(2)
    }

    ResultEffect<Unit>(resultKey = TopLevelRoute.Browse.reselectEventKey) {
        pagerState.scrollToPage(0)
        sourcesSearchQuery = ""
    }
}

data object BrowseShowExtensionsEvent
