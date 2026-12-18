package eu.kanade.presentation.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Text
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults.rememberTooltipPositionProvider
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.suqi8.coui.kmp.basic.AppBarBlurOverlay
import io.github.suqi8.coui.kmp.basic.AppBarBlurOverlayDefaults
import io.github.suqi8.coui.kmp.basic.DropdownImpl
import io.github.suqi8.coui.kmp.basic.DropdownItem
import io.github.suqi8.coui.kmp.basic.HighlightedIconButton
import io.github.suqi8.coui.kmp.basic.ListPopupColumn
import io.github.suqi8.coui.kmp.basic.PopupPositionProvider
import io.github.suqi8.coui.kmp.basic.TopAppBarDefaults as CouiTopAppBarDefaults
import io.github.suqi8.coui.kmp.basic.TopAppBarSearchBar
import io.github.suqi8.coui.kmp.basic.couiTopAppBarActionItem
import io.github.suqi8.coui.kmp.blur.LocalBackdrop
import io.github.suqi8.coui.kmp.overlay.OverlayListPopup
import io.github.suqi8.coui.kmp.theme.COUITheme
import io.github.suqi8.coui.kmp.utils.rememberGalleryDensity
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.automirroredrounded.ArrowBack
import mihon.icons.materialsymbols.rounded.Close
import mihon.icons.materialsymbols.rounded.MoreVert
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.components.couiPopupPositionProvider
import tachiyomi.presentation.core.i18n.stringResource

@Composable
fun AppBar(
    title: String?,

    modifier: Modifier = Modifier,
    backgroundColor: Color? = null,
    // Text
    subtitle: String? = null,
    // Up button
    navigateUp: (() -> Unit)? = null,
    navigationIcon: ImageVector? = null,
    // Menu
    actions: @Composable RowScope.() -> Unit = {},
    // Action mode
    actionModeCounter: Int = 0,
    onCancelActionMode: () -> Unit = {},
    actionModeActions: @Composable RowScope.() -> Unit = {},

    scrollBehavior: TopAppBarScrollBehavior? = null,
    scrollFractionProvider: (() -> Float)? = null,
    bottomContent: (@Composable () -> Unit)? = null,
) {
    val isActionMode by remember(actionModeCounter) {
        derivedStateOf { actionModeCounter > 0 }
    }

    AppBar(
        modifier = modifier,
        backgroundColor = backgroundColor,
        titleContent = {
            if (isActionMode) {
                AppBarTitle(actionModeCounter.toString(), isPrimary = false)
            } else {
                AppBarTitle(title, subtitle = subtitle, isPrimary = navigateUp == null)
            }
        },
        navigateUp = navigateUp,
        navigationIcon = navigationIcon,
        actions = {
            if (isActionMode) {
                actionModeActions()
            } else {
                actions()
            }
        },
        isActionMode = isActionMode,
        onCancelActionMode = onCancelActionMode,
        scrollBehavior = scrollBehavior,
        scrollFractionProvider = scrollFractionProvider,
        bottomContent = bottomContent,
    )
}

@Composable
fun AppBar(
    // Title
    titleContent: @Composable () -> Unit,

    modifier: Modifier = Modifier,
    backgroundColor: Color? = null,
    // Up button
    navigateUp: (() -> Unit)? = null,
    navigationIcon: ImageVector? = null,
    // Menu
    actions: @Composable RowScope.() -> Unit = {},
    // Action mode
    isActionMode: Boolean = false,
    onCancelActionMode: () -> Unit = {},

    scrollBehavior: TopAppBarScrollBehavior? = null,
    scrollFractionProvider: (() -> Float)? = null,
    bottomContent: (@Composable () -> Unit)? = null,
) {
    val backdrop = LocalBackdrop.current
    val density = LocalDensity.current
    val isPrimaryPage = navigateUp == null && !isActionMode
    val extraHeight: Dp = if (bottomContent != null) {
        AppBarBlurOverlayDefaults.TwoRowExtraHeight
    } else {
        AppBarBlurOverlayDefaults.ExtraHeight
    }

    val barRow: @Composable () -> Unit = {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(
                    WindowInsets.statusBars
                        .union(WindowInsets.displayCutout)
                        .only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal),
                ),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(CouiAppBarHeight)
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (isActionMode) {
                    HighlightedIconButton(
                        onClick = onCancelActionMode,
                        modifier = Modifier
                            .padding(end = 12.dp)
                            .couiTopAppBarActionItem(),
                    ) {
                        Icon(
                            imageVector = MaterialSymbols.Rounded.Close,
                            contentDescription = stringResource(MR.strings.action_cancel),
                            tint = COUITheme.colorScheme.onSurface,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                } else if (navigateUp != null) {
                    HighlightedIconButton(
                        onClick = navigateUp,
                        modifier = Modifier
                            .padding(end = 12.dp)
                            .couiTopAppBarActionItem(),
                    ) {
                        UpIcon(navigationIcon = navigationIcon)
                    }
                }

                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    CompositionLocalProvider(
                        LocalContentColor provides COUITheme.colorScheme.onSurface,
                    ) {
                        titleContent()
                    }
                }

                val actionDensity = if (isPrimaryPage) rememberGalleryDensity() else density
                CompositionLocalProvider(
                    LocalContentColor provides COUITheme.colorScheme.onSurface,
                    LocalDensity provides actionDensity,
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(
                            CouiTopAppBarDefaults.ActionMenuItemSpacing,
                            Alignment.End,
                        ),
                        verticalAlignment = Alignment.CenterVertically,
                        content = actions,
                    )
                }
            }

            bottomContent?.invoke()
        }
    }

    val useGlass = backgroundColor == null
    if (useGlass) {
        val resolvedScrollFraction: () -> Float = scrollFractionProvider ?: {
            if (scrollBehavior != null) {
                val scrolledPx = (-scrollBehavior.state.contentOffset).coerceAtLeast(0f)
                AppBarBlurOverlayDefaults.scrollAlpha(scrolledPx, density)
            } else {
                0f
            }
        }
        val overlayColor = if (COUITheme.colorScheme.surface == Color.Black) {
            Color.Black
        } else {
            AppBarBlurOverlayDefaults.containerColor()
        }
        AppBarBlurOverlay(
            scrollFraction = resolvedScrollFraction,
            modifier = modifier.fillMaxWidth(),
            containerColor = overlayColor,
            backdrop = backdrop,
            extraHeight = extraHeight,
        ) {
            barRow()
        }
    } else {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .background(backgroundColor),
        ) {
            barRow()
        }
    }
}

@Composable
fun AppBarTitle(
    title: String?,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    isPrimary: Boolean = false,
) {
    val density = LocalDensity.current
    val titleFontSize = with(density) { (if (isPrimary && subtitle == null) 24.dp else 18.dp).toSp() }
    val titleWeight = if (isPrimary && subtitle == null) FontWeight.SemiBold else FontWeight(550)
    Column(modifier = modifier) {
        title?.let {
            Text(
                text = it,
                style = COUITheme.textStyles.title3.copy(
                    fontWeight = titleWeight,
                    fontSize = titleFontSize,
                ),
                color = COUITheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        subtitle?.let {
            Text(
                text = it,
                style = COUITheme.textStyles.footnote1,
                color = COUITheme.colorScheme.onSurfaceVariantSummary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.basicMarquee(
                    repeatDelayMillis = 2_000,
                ),
            )
        }
    }
}

@Composable
fun AppBarActions(
    actions: List<AppBar.AppBarAction>,
) {
    var showMenu by remember { mutableStateOf(false) }

    actions.filterIsInstance<AppBar.Action>().forEach { action ->
        TooltipBox(
            positionProvider = rememberTooltipPositionProvider(TooltipAnchorPosition.Above),
            tooltip = {
                PlainTooltip {
                    Text(action.title)
                }
            },
            state = rememberTooltipState(),
            focusable = false,
        ) {
            HighlightedIconButton(
                onClick = action.onClick,
                enabled = action.enabled,
                modifier = Modifier.couiTopAppBarActionItem(),
            ) {
                Icon(
                    imageVector = action.icon,
                    tint = action.iconTint ?: COUITheme.colorScheme.onSurface,
                    contentDescription = action.title,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
    }

    val overflowActions = actions.filterIsInstance<AppBar.OverflowAction>()
    if (overflowActions.isNotEmpty()) {
        Box {
            TooltipBox(
                positionProvider = rememberTooltipPositionProvider(TooltipAnchorPosition.Above),
                tooltip = {
                    PlainTooltip {
                        Text(stringResource(MR.strings.action_menu_overflow_description))
                    }
                },
                state = rememberTooltipState(),
                focusable = false,
            ) {
                HighlightedIconButton(
                    onClick = { showMenu = !showMenu },
                    modifier = Modifier.couiTopAppBarActionItem(),
                ) {
                    Icon(
                        imageVector = MaterialSymbols.Rounded.MoreVert,
                        tint = COUITheme.colorScheme.onSurface,
                        contentDescription = stringResource(MR.strings.action_menu_overflow_description),
                        modifier = Modifier.size(22.dp),
                    )
                }
            }

            OverlayListPopup(
                show = showMenu,
                popupPositionProvider = couiPopupPositionProvider(PopupPositionProvider.Align.End),
                alignment = PopupPositionProvider.Align.End,
                onDismissRequest = { showMenu = false },
            ) {
                ListPopupColumn {
                    overflowActions.forEachIndexed { index, action ->
                        DropdownImpl(
                            item = DropdownItem(text = action.title),
                            optionSize = overflowActions.size,
                            isSelected = false,
                            index = index,
                            groupKey = "overflow",
                            role = Role.Button,
                            onSelectedIndexChange = {
                                showMenu = false
                                action.onClick()
                            },
                        )
                    }
                }
            }
        }
    }
}

/**
 * @param searchEnabled Set to false if you don't want to show search action.
 * @param searchQuery If null, use normal toolbar.
 * @param placeholderText If null, [MR.strings.action_search_hint] is used.
 */
@Composable
fun SearchToolbar(
    searchQuery: String?,
    onChangeSearchQuery: (String?) -> Unit,
    modifier: Modifier = Modifier,
    titleContent: @Composable () -> Unit = {},
    navigateUp: (() -> Unit)? = null,
    searchEnabled: Boolean = true,
    placeholderText: String? = null,
    onSearch: (String) -> Unit = {},
    onClickCloseSearch: () -> Unit = { onChangeSearchQuery(null) },
    actions: (@Composable RowScope.() -> Unit)? = null,
    scrollBehavior: TopAppBarScrollBehavior? = null,
    @Suppress("UNUSED_PARAMETER")
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
    bottomContent: (@Composable () -> Unit)? = null,
) {
    val backdrop = LocalBackdrop.current
    val density = LocalDensity.current
    val extraHeight: Dp = if (bottomContent != null) {
        AppBarBlurOverlayDefaults.TwoRowExtraHeight
    } else {
        AppBarBlurOverlayDefaults.ExtraHeight
    }
    val scrollFractionProvider: () -> Float = {
        if (scrollBehavior != null) {
            val scrolledPx = (-scrollBehavior.state.contentOffset).coerceAtLeast(0f)
            AppBarBlurOverlayDefaults.scrollAlpha(scrolledPx, density)
        } else {
            0f
        }
    }

    val overlayColor = if (COUITheme.colorScheme.surface == Color.Black) {
        Color.Black
    } else {
        AppBarBlurOverlayDefaults.containerColor()
    }
    AppBarBlurOverlay(
        scrollFraction = scrollFractionProvider,
        modifier = modifier.fillMaxWidth(),
        containerColor = overlayColor,
        backdrop = backdrop,
        extraHeight = extraHeight,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(
                    WindowInsets.statusBars
                        .union(WindowInsets.displayCutout)
                        .only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal),
                ),
        ) {
            CompositionLocalProvider(
                LocalContentColor provides COUITheme.colorScheme.onSurface,
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(CouiAppBarHeight),
                    contentAlignment = Alignment.Center,
                ) {
                    TopAppBarSearchBar(
                        query = searchQuery.orEmpty(),
                        onQueryChange = { onChangeSearchQuery(it) },
                        expanded = searchQuery != null,
                        onExpandedChange = { active ->
                            if (active) {
                                onChangeSearchQuery("")
                            } else {
                                onClickCloseSearch()
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = placeholderText ?: stringResource(MR.strings.action_search_hint),
                        cancelText = stringResource(MR.strings.action_cancel),
                        onSearch = { query ->
                            if (query.isNotBlank()) {
                                onSearch(query)
                            }
                        },
                        onCancel = onClickCloseSearch,
                        showSearchButton = searchEnabled,
                        searchButtonContentDescription = stringResource(MR.strings.action_search),
                        backdrop = backdrop,
                        gradientColor = Color.Transparent,
                        titleContent = {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                if (navigateUp != null) {
                                    HighlightedIconButton(
                                        onClick = navigateUp,
                                        modifier = Modifier
                                            .padding(end = 12.dp)
                                            .couiTopAppBarActionItem(),
                                    ) {
                                        UpIcon()
                                    }
                                }
                                Box(
                                    modifier = Modifier.weight(1f),
                                    contentAlignment = Alignment.CenterStart,
                                ) {
                                    titleContent()
                                }
                            }
                        },
                        extraActions = actions,
                        trailingIcon = {
                            if (!searchQuery.isNullOrEmpty()) {
                                SearchClearButton(onClick = { onChangeSearchQuery("") })
                            }
                        },
                    )
                }
            }

            bottomContent?.invoke()
        }
    }
}

@Composable
private fun SearchClearButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val isDark = COUITheme.colorScheme.background.luminance() < 0.5f
    val discColor = if (isDark) Color(0xFF696969) else Color(0x42000000)

    Box(
        modifier = modifier
            .padding(horizontal = 4.dp)
            .size(36.dp)
            .clip(CircleShape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(18.dp)
                .clip(CircleShape)
                .background(discColor)
                .graphicsLayer {
                    alpha = if (isPressed) 0.65f else 1f
                },
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.size(8.dp)) {
                val strokeWidth = 1.6.dp.toPx()
                val cap = StrokeCap.Square
                drawLine(
                    color = Color.White,
                    start = Offset(0f, 0f),
                    end = Offset(size.width, size.height),
                    strokeWidth = strokeWidth,
                    cap = cap,
                )
                drawLine(
                    color = Color.White,
                    start = Offset(size.width, 0f),
                    end = Offset(0f, size.height),
                    strokeWidth = strokeWidth,
                    cap = cap,
                )
            }
        }
    }
}

@Composable
fun UpIcon(
    modifier: Modifier = Modifier,
    navigationIcon: ImageVector? = null,
) {
    val icon = navigationIcon
        ?: MaterialSymbols.AutoMirroredRounded.ArrowBack
    Icon(
        imageVector = icon,
        tint = COUITheme.colorScheme.onSurface,
        contentDescription = stringResource(MR.strings.action_bar_up_description),
        modifier = modifier.size(22.dp),
    )
}

private val CouiAppBarHeight = 56.dp

sealed interface AppBar {
    sealed interface AppBarAction

    data class Action(
        val title: String,
        val icon: ImageVector,
        val iconTint: Color? = null,
        val onClick: () -> Unit,
        val enabled: Boolean = true,
    ) : AppBarAction

    data class OverflowAction(
        val title: String,
        val onClick: () -> Unit,
    ) : AppBarAction
}
