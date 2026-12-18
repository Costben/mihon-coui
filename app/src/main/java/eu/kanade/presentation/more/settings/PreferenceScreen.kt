package eu.kanade.presentation.more.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastForEachIndexed
import eu.kanade.presentation.more.settings.screen.SearchableSettings
import eu.kanade.presentation.more.settings.widget.PreferenceGroupHeader
import io.github.suqi8.coui.kmp.basic.Card
import io.github.suqi8.coui.kmp.basic.CardDefaults
import io.github.suqi8.coui.kmp.basic.CardListPosition
import io.github.suqi8.coui.kmp.basic.DividerDefaults
import io.github.suqi8.coui.kmp.basic.HorizontalDivider
import io.github.suqi8.coui.kmp.basic.cardListPositionOf
import io.github.suqi8.coui.kmp.squircle.SquircleShape
import io.github.suqi8.coui.kmp.squircle.isSquircleEnabled
import kotlinx.coroutines.delay
import tachiyomi.presentation.core.components.ScrollbarLazyColumn
import kotlin.time.Duration.Companion.seconds

private sealed interface PreferenceBlock {
    data class Group(val group: Preference.PreferenceGroup) : PreferenceBlock
    data class StandaloneCard(val items: List<Preference.PreferenceItem<*, *>>) : PreferenceBlock
    data class Info(val item: Preference.PreferenceItem.InfoPreference) : PreferenceBlock
}

/**
 * Preference Screen composable styled with ColorOS 17 COUI group cards (24dp Lp-2.5)
 * and native BasicComponent cardListPosition dividers aligned to title text.
 */
@Composable
fun PreferenceScreen(
    items: List<Preference>,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(0.dp),
) {
    val state = rememberLazyListState()
    val blocks = remember(items) { groupPreferencesIntoBlocks(items) }
    val highlightKey = SearchableSettings.highlightKey
    if (highlightKey != null) {
        LaunchedEffect(Unit) {
            val i = blocks.findHighlightedBlockIndex(highlightKey)
            if (i >= 0) {
                delay(0.5.seconds)
                state.animateScrollToItem(i)
            }
            SearchableSettings.highlightKey = null
        }
    }

    ScrollbarLazyColumn(
        modifier = modifier,
        state = state,
        contentPadding = contentPadding,
    ) {
        item { Spacer(modifier = Modifier.height(8.dp)) }

        blocks.fastForEachIndexed { blockIndex, block ->
            when (block) {
                is PreferenceBlock.Group -> {
                    val preference = block.group
                    if (!preference.visible) return@fastForEachIndexed
                    val visibleItems = preference.preferenceItems.filter { it.visible }
                    if (visibleItems.isEmpty()) return@fastForEachIndexed

                    item {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            PreferenceGroupHeader(
                                title = preference.title,
                                highlighted = preference.title == highlightKey,
                            )
                            PreferenceGroupCard(
                                visibleItems = visibleItems,
                                highlightKey = highlightKey,
                            )
                            if (blockIndex < blocks.lastIndex) {
                                Spacer(modifier = Modifier.height(16.dp))
                            }
                        }
                    }
                }

                is PreferenceBlock.StandaloneCard -> {
                    val visibleItems = block.items.filter { it.visible }
                    if (visibleItems.isEmpty()) return@fastForEachIndexed

                    item {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            PreferenceGroupCard(
                                visibleItems = visibleItems,
                                highlightKey = highlightKey,
                            )
                            if (blockIndex < blocks.lastIndex) {
                                Spacer(modifier = Modifier.height(16.dp))
                            }
                        }
                    }
                }

                is PreferenceBlock.Info -> {
                    item {
                        CompositionLocalProvider(
                            LocalPreferenceCardListPosition provides CardListPosition.None,
                        ) {
                            PreferenceItem(
                                item = block.item,
                                highlightKey = highlightKey,
                            )
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

@Composable
private fun PreferenceGroupCard(
    visibleItems: List<Preference.PreferenceItem<*, *>>,
    highlightKey: String?,
) {
    // Match Card's squircle fill contour so child press/hold-down overlays never spill past corners.
    val squircleEnabled = isSquircleEnabled()
    val groupShape = remember(squircleEnabled) {
        SquircleShape(
            cornerRadius = CardDefaults.GroupCornerRadius,
            squircleEnabled = squircleEnabled,
            weight = CardDefaults.GroupWeight,
        )
    }
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        cornerRadius = CardDefaults.GroupCornerRadius,
        weight = CardDefaults.GroupWeight,
        insideMargin = PaddingValues(0.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(groupShape),
        ) {
            visibleItems.fastForEachIndexed { idx, prefItem ->
                val position = cardListPositionOf(idx, visibleItems.size)
                CompositionLocalProvider(
                    LocalPreferenceCardListPosition provides position,
                ) {
                    PreferenceItem(
                        item = prefItem,
                        highlightKey = highlightKey,
                    )
                }
                // SliderPreference renders BaseSliderItem directly instead of BasicComponent, so keep a hairline between it and the next row.
                if (prefItem is Preference.PreferenceItem.SliderPreference && idx < visibleItems.lastIndex) {
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = DividerDefaults.CardInset),
                    )
                }
            }
        }
    }
}

private fun groupPreferencesIntoBlocks(items: List<Preference>): List<PreferenceBlock> {
    val result = mutableListOf<PreferenceBlock>()
    val pending = mutableListOf<Preference.PreferenceItem<*, *>>()

    fun flushPending() {
        if (pending.isNotEmpty()) {
            result.add(PreferenceBlock.StandaloneCard(pending.toList()))
            pending.clear()
        }
    }

    for (pref in items) {
        when (pref) {
            is Preference.PreferenceGroup -> {
                flushPending()
                result.add(PreferenceBlock.Group(pref))
            }
            is Preference.PreferenceItem.InfoPreference -> {
                flushPending()
                result.add(PreferenceBlock.Info(pref))
            }
            is Preference.PreferenceItem<*, *> -> {
                pending.add(pref)
            }
        }
    }
    flushPending()
    return result
}

private fun List<PreferenceBlock>.findHighlightedBlockIndex(highlightKey: String): Int {
    val blockIdx = indexOfFirst { block ->
        when (block) {
            is PreferenceBlock.Group ->
                block.group.title == highlightKey ||
                    block.group.preferenceItems.any { it.title == highlightKey }
            is PreferenceBlock.StandaloneCard ->
                block.items.any { it.title == highlightKey }
            is PreferenceBlock.Info ->
                block.item.title == highlightKey
        }
    }
    // +1 accounts for the leading spacer item
    return if (blockIdx >= 0) blockIdx + 1 else -1
}
