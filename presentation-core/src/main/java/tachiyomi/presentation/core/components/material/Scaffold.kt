package tachiyomi.presentation.core.components.material

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.material3.FabPosition
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import io.github.suqi8.coui.kmp.basic.FabPosition as CouiFabPosition
import io.github.suqi8.coui.kmp.basic.Scaffold as CouiScaffold
import io.github.suqi8.coui.kmp.blur.LocalBackdrop
import io.github.suqi8.coui.kmp.blur.LocalBlurEnabled
import io.github.suqi8.coui.kmp.blur.layerBackdrop
import io.github.suqi8.coui.kmp.blur.rememberLayerBackdrop
import io.github.suqi8.coui.kmp.utils.COUIPopupUtils.Companion.COUIPopupHost
import tachiyomi.presentation.core.theme.LocalHomeBottomBarPadding

@Composable
fun Scaffold(
    modifier: Modifier = Modifier,
    topBarScrollBehavior: TopAppBarScrollBehavior = TopAppBarDefaults.pinnedScrollBehavior(
        rememberTopAppBarState(),
    ),
    topBar: @Composable (TopAppBarScrollBehavior) -> Unit = {},
    bottomBar: @Composable () -> Unit = {},
    snackbarHost: @Composable () -> Unit = {},
    floatingActionButton: @Composable () -> Unit = {},
    floatingActionButtonPosition: FabPosition = FabPosition.End,
    containerColor: Color = MaterialTheme.colorScheme.background,
    @Suppress("UNUSED_PARAMETER")
    contentColor: Color = MaterialTheme.colorScheme.onBackground,
    contentWindowInsets: WindowInsets = WindowInsets.systemBars.union(WindowInsets.displayCutout),
    content: @Composable (PaddingValues) -> Unit,
) {
    var fabHeight by remember { mutableIntStateOf(0) }
    val density = LocalDensity.current
    val homeBottomBarPadding = LocalHomeBottomBarPadding.current
    val useBlur = LocalBlurEnabled.current
    val pageBackdrop = rememberLayerBackdrop(backgroundColor = containerColor)
    val activeBackdrop = pageBackdrop.takeIf { useBlur }

    val couiFabPosition = when (floatingActionButtonPosition) {
        FabPosition.Start -> CouiFabPosition.Start
        FabPosition.Center -> CouiFabPosition.Center
        else -> CouiFabPosition.End
    }

    CouiScaffold(
        modifier = modifier
            .fillMaxSize()
            .nestedScroll(topBarScrollBehavior.nestedScrollConnection),
        topBar = {
            CompositionLocalProvider(LocalBackdrop provides activeBackdrop) {
                topBar(topBarScrollBehavior)
            }
        },
        bottomBar = {
            CompositionLocalProvider(LocalBackdrop provides activeBackdrop) {
                bottomBar()
            }
        },
        snackbarHost = {
            Box(
                modifier = Modifier.padding(
                    bottom = if (homeBottomBarPadding > 0.dp) homeBottomBarPadding else 0.dp,
                ),
            ) {
                CompositionLocalProvider(LocalBackdrop provides activeBackdrop) {
                    snackbarHost()
                }
            }
        },
        popupHost = {
            CompositionLocalProvider(LocalBackdrop provides activeBackdrop) {
                COUIPopupHost()
            }
        },
        floatingActionButton = {
            Box(Modifier.onSizeChanged { fabHeight = it.height }) {
                CompositionLocalProvider(LocalBackdrop provides activeBackdrop) {
                    floatingActionButton()
                }
            }
        },
        floatingActionButtonPosition = couiFabPosition,
        containerColor = containerColor,
        contentWindowInsets = contentWindowInsets,
        edgeToEdge = true,
    ) { contentPadding ->
        val paddingValues = remember(contentPadding, homeBottomBarPadding) {
            FabAwarePaddingValues(contentPadding) {
                val fabExtra = if (fabHeight == 0) 0.dp else with(density) { fabHeight.toDp() } + FabSpacing
                fabExtra + homeBottomBarPadding
            }
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(if (useBlur) Modifier.layerBackdrop(pageBackdrop) else Modifier),
        ) {
            CompositionLocalProvider(LocalHomeBottomBarPadding provides 0.dp) {
                content(paddingValues)
            }
        }
    }
}

private class FabAwarePaddingValues(
    private val base: PaddingValues,
    private val extraBottom: () -> Dp,
) : PaddingValues {
    override fun calculateLeftPadding(layoutDirection: LayoutDirection): Dp =
        base.calculateLeftPadding(layoutDirection)

    override fun calculateTopPadding(): Dp = base.calculateTopPadding()

    override fun calculateRightPadding(layoutDirection: LayoutDirection): Dp =
        base.calculateRightPadding(layoutDirection)

    override fun calculateBottomPadding(): Dp = base.calculateBottomPadding() + extraBottom()
}
private val FabSpacing = 16.dp
