package tachiyomi.presentation.core.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.suqi8.coui.kmp.basic.ScrollBarDefaults
import io.github.suqi8.coui.kmp.basic.VerticalScrollBar
import io.github.suqi8.coui.kmp.basic.rememberScrollBarAdapter
import io.github.suqi8.coui.kmp.interfaces.ExperimentalScrollBarApi

/**
 * Draws the ColorOS 17 COUI vertical scrollbar ([VerticalScrollBar]) over a lazy list.
 */
@OptIn(ExperimentalScrollBarApi::class)
@Composable
fun VerticalFastScroller(
    listState: LazyListState,
    modifier: Modifier = Modifier,
    thumbAllowed: () -> Boolean = { true },
    thumbColor: Color = Color.Unspecified,
    topContentPadding: Dp = Dp.Hairline,
    bottomContentPadding: Dp = Dp.Hairline,
    endContentPadding: Dp = Dp.Hairline,
    content: @Composable () -> Unit,
) {
    val adapter = rememberScrollBarAdapter(listState)
    Box(
        modifier = modifier,
        propagateMinConstraints = true,
    ) {
        content()
        if (thumbAllowed()) {
            VerticalScrollBar(
                adapter = adapter,
                modifier = Modifier.matchParentSize(),
                trackPadding = PaddingValues(
                    top = topContentPadding.coerceAtLeast(0.dp),
                    bottom = bottomContentPadding.coerceAtLeast(0.dp),
                ),
                colors = ScrollBarDefaults.scrollBarColors(thumbColor = thumbColor),
                endPadding = ScrollBarDefaults.EndPadding + endContentPadding.coerceAtLeast(0.dp),
            )
        }
    }
}

/**
 * Draws the ColorOS 17 COUI vertical scrollbar ([VerticalScrollBar]) over a lazy grid.
 */
@OptIn(ExperimentalScrollBarApi::class)
@Composable
fun VerticalGridFastScroller(
    state: LazyGridState,
    modifier: Modifier = Modifier,
    thumbAllowed: () -> Boolean = { true },
    thumbColor: Color = Color.Unspecified,
    topContentPadding: Dp = Dp.Hairline,
    bottomContentPadding: Dp = Dp.Hairline,
    endContentPadding: Dp = Dp.Hairline,
    content: @Composable () -> Unit,
) {
    val adapter = rememberScrollBarAdapter(state)
    Box(
        modifier = modifier,
        propagateMinConstraints = true,
    ) {
        content()
        if (thumbAllowed()) {
            VerticalScrollBar(
                adapter = adapter,
                modifier = Modifier.matchParentSize(),
                trackPadding = PaddingValues(
                    top = topContentPadding.coerceAtLeast(0.dp),
                    bottom = bottomContentPadding.coerceAtLeast(0.dp),
                ),
                colors = ScrollBarDefaults.scrollBarColors(thumbColor = thumbColor),
                endPadding = ScrollBarDefaults.EndPadding + endContentPadding.coerceAtLeast(0.dp),
            )
        }
    }
}

object Scroller {
    const val STICKY_HEADER_KEY_PREFIX = "sticky:"
}
