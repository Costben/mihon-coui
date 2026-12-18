package eu.kanade.presentation.components

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp
import io.github.suqi8.coui.kmp.basic.HighlightedIconButton
import io.github.suqi8.coui.kmp.basic.PopupPositionProvider
import io.github.suqi8.coui.kmp.basic.TabRowDefaults
import io.github.suqi8.coui.kmp.basic.TabRowWithContour
import io.github.suqi8.coui.kmp.basic.couiTopAppBarActionItem
import io.github.suqi8.coui.kmp.theme.COUITheme
import kotlinx.coroutines.launch
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.rounded.MoreVert
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.i18n.stringResource

object TabbedDialogPaddings {
    val Horizontal = 24.dp
    val Vertical = 8.dp
}

@Composable
fun TabbedDialog(
    onDismissRequest: () -> Unit,
    tabTitles: List<String>,
    modifier: Modifier = Modifier,
    enableWindowDim: Boolean = true,
    tabOverflowActions: List<CouiMenuAction> = emptyList(),
    pagerState: PagerState = rememberPagerState { tabTitles.size },
    content: @Composable (Int) -> Unit,
) {
    AdaptiveSheet(
        modifier = modifier,
        enableWindowDim = enableWindowDim,
        onDismissRequest = onDismissRequest,
    ) {
        val scope = rememberCoroutineScope()

        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
            ) {
                val isDark = COUITheme.colorScheme.background.luminance() < 0.5f
                TabRowWithContour(
                    tabs = tabTitles,
                    selectedTabIndex = pagerState.currentPage,
                    onTabSelected = { index ->
                        scope.launch { pagerState.animateScrollToPage(index) }
                    },
                    colors = TabRowDefaults.opaqueTabRowColors(
                        selectedBackgroundColor = if (isDark) Color(0xFF5D5D5D) else Color(0xFFF6F7F7),
                    ),
                    height = TabRowDefaults.TabRowWithContourHeight,
                    cornerRadius = TabRowDefaults.TabRowWithContourCornerRadius,
                    contourPadding = TabRowDefaults.TabRowWithContourPadding,
                    backdrop = null,
                    containerMaterial = TabRowDefaults.containerStroke(isDark),
                    indicatorMaterial = TabRowDefaults.indicatorStroke(isDark),
                    modifier = Modifier
                        .align(Alignment.Center)
                        .then(
                            if (tabOverflowActions.isNotEmpty()) {
                                Modifier.padding(horizontal = 48.dp)
                            } else {
                                Modifier
                            },
                        ),
                )

                if (tabOverflowActions.isNotEmpty()) {
                    CouiSheetMoreMenu(
                        actions = tabOverflowActions,
                        modifier = Modifier.align(Alignment.CenterEnd),
                    )
                }
            }

            HorizontalPager(
                modifier = Modifier.animateContentSize(),
                state = pagerState,
                verticalAlignment = Alignment.Top,
                pageContent = { page -> content(page) },
            )
        }
    }
}

/**
 * TopAppBar-style circular COUI overflow menu button for bottom sheet headers.
 */
@Composable
fun CouiSheetMoreMenu(
    actions: List<CouiMenuAction>,
    modifier: Modifier = Modifier,
) {
    var expanded by remember { mutableStateOf(false) }
    Box(modifier = modifier) {
        HighlightedIconButton(
            onClick = { expanded = true },
            modifier = Modifier.couiTopAppBarActionItem(),
        ) {
            Icon(
                imageVector = MaterialSymbols.Rounded.MoreVert,
                contentDescription = stringResource(MR.strings.label_more),
                tint = COUITheme.colorScheme.onSurface,
                modifier = Modifier.size(22.dp),
            )
        }
        CouiOverlayMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            actions = actions,
            alignment = PopupPositionProvider.Align.End,
        )
    }
}
