package eu.kanade.tachiyomi.ui.home

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.graphics.res.animatedVectorResource
import androidx.compose.animation.graphics.res.rememberAnimatedVectorPainter
import androidx.compose.animation.graphics.vector.AnimatedImageVector
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.fastForEachIndexed
import kotlin.math.roundToInt
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.result.LocalResultEventBus
import androidx.navigation3.runtime.result.ResultEffect
import eu.kanade.presentation.util.rememberAnimatedVectorPainter
import eu.kanade.tachiyomi.R
import eu.kanade.tachiyomi.ui.browse.BrowseShowExtensionsEvent
import eu.kanade.tachiyomi.ui.browse.BrowseTab
import eu.kanade.tachiyomi.ui.history.HistoryTab
import eu.kanade.tachiyomi.ui.library.LibrarySearchEvent
import eu.kanade.tachiyomi.ui.library.LibraryTab
import eu.kanade.tachiyomi.ui.more.MoreTab
import eu.kanade.tachiyomi.ui.updates.UpdatesTab
import io.github.suqi8.coui.kmp.basic.BottomFloatingNavigationBar
import io.github.suqi8.coui.kmp.basic.BottomFloatingNavigationBarDefaults
import io.github.suqi8.coui.kmp.basic.BottomFloatingNavigationBarItem
import io.github.suqi8.coui.kmp.basic.BottomFloatingRedDot
import io.github.suqi8.coui.kmp.basic.NavigationRail
import io.github.suqi8.coui.kmp.blur.LocalBackdrop
import io.github.suqi8.coui.kmp.blur.LocalBlurEnabled
import io.github.suqi8.coui.kmp.blur.layerBackdrop
import io.github.suqi8.coui.kmp.blur.rememberLayerBackdrop
import io.github.suqi8.coui.kmp.theme.COUITheme
import io.github.suqi8.coui.kmp.utils.rememberGalleryDensity
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import mihon.app.di.appGraph
import mihon.core.navigation.DownloadQueueRoute
import mihon.core.navigation.HomeRoute
import mihon.core.navigation.LocalNavigator
import mihon.core.navigation.MangaRoute
import mihon.presentation.core.util.isTabletUi
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.i18n.pluralStringResource
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.theme.LocalHomeBottomBarPadding

@Serializable
sealed interface TopLevelRoute : NavKey {

    val reselectEventKey: String
        get() = "TabReselectEvent:$this"

    @Composable
    fun options(isSelected: Boolean): TabOptions

    @Serializable
    data object Library : TopLevelRoute {
        @Composable
        override fun options(isSelected: Boolean): TabOptions {
            val image = AnimatedImageVector.animatedVectorResource(R.drawable.animated_library)
            return TabOptions(
                title = stringResource(MR.strings.label_library),
                icon = rememberAnimatedVectorPainter(image, isSelected),
            )
        }
    }

    @Serializable
    data object Updates : TopLevelRoute {
        @Composable
        override fun options(isSelected: Boolean): TabOptions {
            val image = AnimatedImageVector.animatedVectorResource(R.drawable.animated_updates)
            return TabOptions(
                title = stringResource(MR.strings.label_recent_updates),
                icon = rememberAnimatedVectorPainter(image, isSelected),
            )
        }
    }

    @Serializable
    data object History : TopLevelRoute {
        @Composable
        override fun options(isSelected: Boolean): TabOptions {
            val image = AnimatedImageVector.animatedVectorResource(R.drawable.animated_history)
            return TabOptions(
                title = stringResource(MR.strings.label_recent_manga),
                icon = rememberAnimatedVectorPainter(image, isSelected),
            )
        }
    }

    @Serializable
    data object Browse : TopLevelRoute {
        @Composable
        override fun options(isSelected: Boolean): TabOptions {
            val enter = AnimatedImageVector.animatedVectorResource(R.drawable.animated_browse_enter)
            val exit = AnimatedImageVector.animatedVectorResource(R.drawable.animated_browse_exit)
            return TabOptions(
                title = stringResource(MR.strings.browse),
                icon = rememberAnimatedVectorPainter(enter, exit, isSelected),
            )
        }
    }

    @Serializable
    data object More : TopLevelRoute {
        @Composable
        override fun options(isSelected: Boolean): TabOptions {
            val enter = AnimatedImageVector.animatedVectorResource(R.drawable.animated_more_enter)
            val exit = AnimatedImageVector.animatedVectorResource(R.drawable.animated_more_exit)
            return TabOptions(
                title = stringResource(MR.strings.label_more),
                icon = rememberAnimatedVectorPainter(enter, exit, isSelected),
            )
        }
    }
}

@Composable
fun HomeScreen() {
    val navigator = LocalNavigator.current
    val resultEventBus = LocalResultEventBus.current
    val tabletUi = isTabletUi()
    var bottomNavVisible by remember { mutableStateOf(true) }
    val pagerState = rememberPagerState(initialPage = 0) { TABS.size }
    val scope = rememberCoroutineScope()

    ResultEffect<ShowBottomNavEvent> {
        bottomNavVisible = tabletUi || it.visible
    }

    // Only intercept back when HomeRoute is the active top route, so background HomeScreen
    // never steals predictive back events when popping Settings / Manga / BrowseSource.
    val isHomeTop = navigator.current == HomeRoute
    BackHandler(enabled = isHomeTop && pagerState.currentPage != 0) {
        scope.launch {
            pagerState.animateScrollToPage(0)
        }
    }

    val tabContent: @Composable () -> Unit = {
        HorizontalPager(
            state = pagerState,
            beyondViewportPageCount = 1,
            modifier = Modifier.fillMaxSize(),
        ) { page ->
            when (TABS[page]) {
                TopLevelRoute.Library -> LibraryTab()
                TopLevelRoute.Updates -> UpdatesTab()
                TopLevelRoute.History -> HistoryTab()
                TopLevelRoute.Browse -> BrowseTab()
                TopLevelRoute.More -> MoreTab()
            }
        }
    }

    if (tabletUi) {
        Row(modifier = Modifier.fillMaxSize()) {
            NavigationRail {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    TABS.fastForEachIndexed { index, tab ->
                        CouiRailTabItem(
                            tab = tab,
                            selected = pagerState.targetPage == index,
                            onSelect = {
                                scope.launch { pagerState.animateScrollToPage(index) }
                            },
                        )
                    }
                }
            }
            Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                CompositionLocalProvider(LocalHomeBottomBarPadding provides 0.dp) {
                    tabContent()
                }
            }
        }
    } else {
        val useBlur = LocalBlurEnabled.current
        val surfaceBg = COUITheme.colorScheme.surface
        val homeBackdrop = rememberLayerBackdrop(backgroundColor = surfaceBg)
        val activeBackdrop = homeBackdrop.takeIf { useBlur }
        val navBarBottomPadding = BottomFloatingNavigationBarDefaults.navigationBarPadding()
        val navBarBottomPaddingPx = with(LocalDensity.current) { navBarBottomPadding.roundToPx() }
        val imeVisible = WindowInsets.ime.getBottom(LocalDensity.current) > 0
        val showBottomNav = bottomNavVisible && !imeVisible
        val bottomClearance by animateDpAsState(
            targetValue = if (showBottomNav) 88.dp + navBarBottomPadding else 0.dp,
            label = "couiHomeBottomClearance",
        )
        // Slide strictly without fadeIn/fadeOut so platform OplusViewBackgroundRenderEffect never
        // drops its blur or rim material across an offscreen alpha graphicsLayer during transitions.
        val barSlide by animateFloatAsState(
            targetValue = if (showBottomNav) 0f else 1f,
            animationSpec = tween(durationMillis = 260),
            label = "couiHomeBottomSlide",
        )
        var barHeightPx by remember { mutableIntStateOf(0) }

        Box(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .then(if (useBlur) Modifier.layerBackdrop(homeBackdrop) else Modifier),
            ) {
                CompositionLocalProvider(LocalHomeBottomBarPadding provides bottomClearance) {
                    tabContent()
                }
            }

            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(bottom = navBarBottomPadding)
                    .onSizeChanged { barHeightPx = it.height }
                    .offset {
                        IntOffset(0, (barSlide * (barHeightPx + navBarBottomPaddingPx)).roundToInt())
                    }
                    .drawWithContent {
                        if (barSlide < 0.999f) drawContent()
                    }
                    .then(
                        if (barSlide >= 0.999f) {
                            Modifier.clearAndSetSemantics {}
                        } else {
                            Modifier
                        },
                    ),
            ) {
                CompositionLocalProvider(
                    LocalBackdrop provides activeBackdrop.takeIf { barSlide < 0.999f },
                    LocalDensity provides rememberGalleryDensity(),
                ) {
                    BottomFloatingNavigationBar {
                        TABS.fastForEachIndexed { index, tab ->
                            val selected = pagerState.targetPage == index
                            val options = tab.options(selected)
                            val count = rememberTabBadgeCount(tab)
                            val redDot = if (count > 0) BottomFloatingRedDot.Count(count) else null
                            val colorScheme = COUITheme.colorScheme
                            val unselectedTint = colorScheme.labelPrimaryVariant
                            val selectedTint = colorScheme.onSurface

                            BottomFloatingNavigationBarItem(
                                selected = selected,
                                onClick = {
                                    if (!selected) {
                                        scope.launch { pagerState.animateScrollToPage(index) }
                                    } else {
                                        resultEventBus.sendResult(
                                            resultKey = tab.reselectEventKey,
                                            result = Unit,
                                        )
                                    }
                                },
                                label = options.title,
                                redDot = redDot,
                            ) { _, selectedAlpha, _ ->
                                Icon(
                                    painter = options.icon,
                                    contentDescription = options.title,
                                    modifier = Modifier.size(BottomFloatingNavigationBarDefaults.IconSize),
                                    tint = lerp(unselectedTint, selectedTint, selectedAlpha),
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    ResultEffect<TabEvent> {
        val route = when (it) {
            is TabEvent.Library -> {
                if (it.query != null) resultEventBus.sendResult(LibrarySearchEvent(it.query))
                TopLevelRoute.Library
            }
            TabEvent.Updates -> TopLevelRoute.Updates
            TabEvent.History -> TopLevelRoute.History
            is TabEvent.Browse -> {
                if (it.toExtensions) resultEventBus.sendResult(BrowseShowExtensionsEvent)
                TopLevelRoute.Browse
            }
            is TabEvent.More -> TopLevelRoute.More
        }
        val targetIndex = TABS.indexOf(route).coerceAtLeast(0)
        pagerState.scrollToPage(targetIndex)

        if (it is TabEvent.Library && it.mangaIdToOpen != null) {
            navigator.push(MangaRoute(it.mangaIdToOpen))
        }
        if (it is TabEvent.More && it.toDownloads) {
            navigator.push(DownloadQueueRoute)
        }
    }
}

@Composable
private fun CouiRailTabItem(
    tab: TopLevelRoute,
    selected: Boolean,
    onSelect: () -> Unit,
) {
    val resultEventBus = LocalResultEventBus.current
    val options = tab.options(selected)
    val count = rememberTabBadgeCount(tab)
    val tint = if (selected) {
        COUITheme.colorScheme.primary
    } else {
        COUITheme.colorScheme.onSurfaceVariantSummary
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .selectable(
                selected = selected,
                role = Role.Tab,
                onClick = {
                    if (!selected) {
                        onSelect()
                    } else {
                        resultEventBus.sendResult(
                            resultKey = tab.reselectEventKey,
                            result = Unit,
                        )
                    }
                },
            )
            .padding(vertical = 12.dp, horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        BadgedBox(
            badge = {
                if (count > 0) {
                    val desc = tabBadgeDescription(tab, count)
                    Badge(
                        containerColor = COUITheme.colorScheme.error,
                        contentColor = COUITheme.colorScheme.onError,
                    ) {
                        Text(
                            text = count.toString(),
                            modifier = Modifier.semantics {
                                if (desc != null) contentDescription = desc
                            },
                        )
                    }
                }
            },
        ) {
            Icon(
                painter = options.icon,
                contentDescription = options.title,
                tint = tint,
                modifier = Modifier.size(24.dp),
            )
        }
        Text(
            text = options.title,
            color = tint,
            fontSize = 11.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun rememberTabBadgeCount(tab: TopLevelRoute): Int {
    val context = LocalContext.current
    val count by produceState(initialValue = 0, tab) {
        val graph = context.appGraph
        when (tab) {
            is TopLevelRoute.Updates -> {
                combine(
                    graph.libraryPreferences.newShowUpdatesCount.changes(),
                    graph.libraryPreferences.newUpdatesCount.changes(),
                ) { show, count ->
                    if (show) count else 0
                }
                    .collectLatest { value = it }
            }

            is TopLevelRoute.Browse -> {
                graph.sourcePreferences.extensionUpdatesCount.changes()
                    .collectLatest { value = it }
            }

            else -> value = 0
        }
    }
    return count
}

@Composable
private fun tabBadgeDescription(tab: TopLevelRoute, count: Int): String? = when (tab) {
    is TopLevelRoute.Updates -> pluralStringResource(
        MR.plurals.notification_chapters_generic,
        count = count,
        count,
    )

    is TopLevelRoute.Browse -> pluralStringResource(
        MR.plurals.update_check_notification_ext_updates,
        count = count,
        count,
    )

    else -> null
}

sealed interface TabEvent {
    data class Library(val mangaIdToOpen: Long? = null, val query: String? = null) : TabEvent
    data object Updates : TabEvent
    data object History : TabEvent
    data class Browse(val toExtensions: Boolean = false) : TabEvent
    data class More(val toDownloads: Boolean) : TabEvent
}

data class ShowBottomNavEvent(val visible: Boolean)

data class TabOptions(
    val title: String,
    val icon: Painter,
)

private val TABS: List<TopLevelRoute> = listOf(
    TopLevelRoute.Library,
    TopLevelRoute.Updates,
    TopLevelRoute.History,
    TopLevelRoute.Browse,
    TopLevelRoute.More,
)
