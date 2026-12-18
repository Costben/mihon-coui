package eu.kanade.presentation.manga.components

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withLink
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.mikepenz.markdown.model.markdownAnnotator
import com.mikepenz.markdown.model.markdownAnnotatorConfig
import com.mikepenz.markdown.utils.getUnescapedTextInNode
import eu.kanade.tachiyomi.source.Source
import eu.kanade.tachiyomi.util.system.copyToClipboard
import io.github.suqi8.coui.kmp.basic.Card
import io.github.suqi8.coui.kmp.basic.CardDefaults
import io.github.suqi8.coui.kmp.basic.DropdownImpl
import io.github.suqi8.coui.kmp.basic.DropdownItem
import io.github.suqi8.coui.kmp.basic.ListPopupColumn
import io.github.suqi8.coui.kmp.basic.PopupPositionProvider
import io.github.suqi8.coui.kmp.basic.SmallTitle
import io.github.suqi8.coui.kmp.overlay.OverlayListPopup
import io.github.suqi8.coui.kmp.squircle.SquircleShape
import io.github.suqi8.coui.kmp.theme.COUITheme
import kotlinx.datetime.TimeZone
import kotlinx.datetime.daysUntil
import mihon.app.di.appGraph
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.rounded.AttachMoney
import mihon.icons.materialsymbols.rounded.Block
import mihon.icons.materialsymbols.rounded.Check
import mihon.icons.materialsymbols.rounded.Close
import mihon.icons.materialsymbols.rounded.DoneAll
import mihon.icons.materialsymbols.rounded.Favorite
import mihon.icons.materialsymbols.rounded.HourglassEmpty
import mihon.icons.materialsymbols.rounded.KeyboardArrowDown
import mihon.icons.materialsymbols.rounded.KeyboardArrowUp
import mihon.icons.materialsymbols.rounded.Person
import mihon.icons.materialsymbols.rounded.Public
import mihon.icons.materialsymbols.rounded.Schedule
import mihon.icons.materialsymbols.rounded.Sync
import mihon.icons.materialsymbols.rounded.UpdateDisabled
import mihon.icons.materialsymbols.roundedfilled.Brush
import mihon.icons.materialsymbols.roundedfilled.Favorite
import mihon.icons.materialsymbols.roundedfilled.Pause
import mihon.icons.materialsymbols.roundedfilled.Warning
import org.intellij.markdown.MarkdownElementTypes
import org.intellij.markdown.MarkdownTokenTypes
import org.intellij.markdown.ast.findChildOfType
import tachiyomi.domain.manga.model.Manga
import tachiyomi.domain.manga.model.MangaStatus
import tachiyomi.domain.source.model.legacyLang
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.components.material.padding
import tachiyomi.presentation.core.i18n.pluralStringResource
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.util.clickableNoIndication
import tachiyomi.presentation.core.util.secondaryItemAlpha
import kotlin.time.Clock
import kotlin.time.Instant

@Composable
fun MangaCoverBackdrop(
    manga: Manga,
    modifier: Modifier = Modifier,
) {
    val surfaceBg = COUITheme.colorScheme.surface
    val backdropGradientColors = listOf(
        Color.Transparent,
        surfaceBg,
    )
    AsyncImage(
        model = ImageRequest.Builder(LocalContext.current)
            .data(manga)
            .crossfade(true)
            .build(),
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = modifier
            .drawWithContent {
                drawContent()
                drawRect(
                    brush = Brush.verticalGradient(colors = backdropGradientColors),
                )
            }
            .blur(12.dp)
            .alpha(0.24f),
    )
}

@Composable
fun MangaInfoBox(
    isTabletUi: Boolean,
    appBarPadding: Dp,
    manga: Manga,
    source: Source,
    sourceName: String,
    isStubSource: Boolean,
    onCoverClick: () -> Unit,
    doSearch: (query: String, global: Boolean) -> Unit,
    modifier: Modifier = Modifier,
    showBackdrop: Boolean = true,
) {
    Box(modifier = modifier) {
        if (showBackdrop) {
            MangaCoverBackdrop(
                manga = manga,
                modifier = Modifier.matchParentSize(),
            )
        }

        CompositionLocalProvider(LocalContentColor provides COUITheme.colorScheme.onSurface) {
            if (!isTabletUi) {
                MangaAndSourceTitlesSmall(
                    appBarPadding = appBarPadding,
                    manga = manga,
                    source = source,
                    sourceName = sourceName,
                    isStubSource = isStubSource,
                    onCoverClick = onCoverClick,
                    doSearch = doSearch,
                )
            } else {
                MangaAndSourceTitlesLarge(
                    appBarPadding = appBarPadding,
                    manga = manga,
                    source = source,
                    sourceName = sourceName,
                    isStubSource = isStubSource,
                    onCoverClick = onCoverClick,
                    doSearch = doSearch,
                )
            }
        }
    }
}

/**
 * Pure COUI 17 Edition-1 Split Capsule Dock:
 * Left primary highlight capsule (在书架中 / 调整分类) + right 24dp 3-item circular icon-well card
 * (更新周期 / 进度记录 / WebView) matching height seamlessly.
 */
@Composable
fun MangaActionRow(
    favorite: Boolean,
    trackingCount: Int,
    nextUpdate: Instant?,
    isUserIntervalMode: Boolean,
    onAddToLibraryClicked: () -> Unit,
    onWebViewClicked: (() -> Unit)?,
    onWebViewLongClicked: (() -> Unit)?,
    onTrackingClicked: () -> Unit,
    onEditIntervalClicked: (() -> Unit)?,
    onEditCategory: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val primaryColor = COUITheme.colorScheme.primary
    val normalColor = COUITheme.colorScheme.onSurface
    val subColor = COUITheme.colorScheme.onSurfaceVariantSummary
    val containerColor = COUITheme.colorScheme.surfaceContainer
    val wellColor = COUITheme.colorScheme.surfaceContainerHigh
    val dividerColor = COUITheme.colorScheme.dividerLine

    val nextUpdateDays = remember(nextUpdate) {
        if (nextUpdate != null) {
            val now = Clock.System.now()
            now.daysUntil(nextUpdate, TimeZone.currentSystemDefault()).coerceAtLeast(0)
        } else {
            null
        }
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 14.dp, top = 14.dp, end = 14.dp, bottom = 12.dp)
            .height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val pillShape = SquircleShape(22.dp, weight = CardDefaults.GroupWeight)
        val favForeground = if (primaryColor.luminance() > 0.55f) COUITheme.colorScheme.onPrimary else Color.White
        val favWellBg = favForeground.copy(alpha = 0.20f)
        val pillModifier = Modifier
            .weight(1.24f)
            .fillMaxHeight()
            .then(
                if (favorite) {
                    Modifier.shadow(
                        elevation = 8.dp,
                        shape = pillShape,
                        ambientColor = primaryColor.copy(alpha = 0.34f),
                        spotColor = primaryColor.copy(alpha = 0.34f),
                    )
                } else {
                    Modifier
                },
            )
            .clip(pillShape)
            .background(if (favorite) primaryColor else containerColor)
            .then(
                if (!favorite) {
                    Modifier.border(0.8.dp, dividerColor, pillShape)
                } else {
                    Modifier
                },
            )
            .combinedClickable(
                onClick = onAddToLibraryClicked,
                onLongClick = onEditCategory,
            )
            .padding(start = 8.dp, end = 5.dp, top = 10.dp, bottom = 10.dp)

        Row(
            modifier = pillModifier,
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(if (favorite) favWellBg else wellColor),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (favorite) MaterialSymbols.RoundedFilled.Favorite else MaterialSymbols.Rounded.Favorite,
                    contentDescription = null,
                    tint = if (favorite) favForeground else normalColor,
                    modifier = Modifier.size(14.dp),
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(if (favorite) MR.strings.in_library else MR.strings.add_to_library),
                    color = if (favorite) favForeground else normalColor,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = if (favorite) "分类 ▾" else "点击收藏",
                    color = if (favorite) favForeground.copy(alpha = 0.86f) else subColor,
                    fontSize = 10.sp,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .padding(top = 1.dp)
                        .then(
                            if (favorite && onEditCategory != null) {
                                Modifier
                                    .clip(CircleShape)
                                    .clickable { onEditCategory() }
                            } else {
                                Modifier
                            },
                        ),
                )
            }
        }

        Card(
            modifier = Modifier
                .weight(2.16f)
                .fillMaxHeight(),
            cornerRadius = 22.dp,
            weight = CardDefaults.GroupWeight,
            insideMargin = PaddingValues(horizontal = 2.dp, vertical = 6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val intervalLabel = when (nextUpdateDays) {
                    null -> stringResource(MR.strings.manga_interval_expected_update_soon)
                    0 -> stringResource(MR.strings.manga_interval_expected_update_soon)
                    else -> pluralStringResource(
                        MR.plurals.day,
                        count = nextUpdateDays,
                        nextUpdateDays,
                    )
                }
                val intervalActive = isUserIntervalMode || (nextUpdateDays != null && nextUpdateDays <= 7)
                CouiTrioActionButton(
                    title = intervalLabel,
                    icon = MaterialSymbols.Rounded.Schedule,
                    active = intervalActive,
                    primaryColor = primaryColor,
                    normalColor = normalColor,
                    wellColor = wellColor,
                    onClick = { onEditIntervalClicked?.invoke() },
                )

                Box(
                    modifier = Modifier
                        .width(0.5.dp)
                        .height(26.dp)
                        .background(dividerColor),
                )

                CouiTrioActionButton(
                    title = stringResource(MR.strings.manga_tracking_tab),
                    icon = if (trackingCount == 0) MaterialSymbols.Rounded.Sync else MaterialSymbols.Rounded.Check,
                    active = trackingCount > 0,
                    badgeCount = trackingCount.takeIf { it > 0 },
                    primaryColor = primaryColor,
                    normalColor = normalColor,
                    wellColor = wellColor,
                    onClick = onTrackingClicked,
                )

                if (onWebViewClicked != null) {
                    Box(
                        modifier = Modifier
                            .width(0.5.dp)
                            .height(26.dp)
                            .background(dividerColor),
                    )

                    CouiTrioActionButton(
                        title = stringResource(MR.strings.action_web_view),
                        icon = MaterialSymbols.Rounded.Public,
                        active = false,
                        primaryColor = primaryColor,
                        normalColor = normalColor,
                        wellColor = wellColor,
                        onClick = onWebViewClicked,
                        onLongClick = onWebViewLongClicked,
                    )
                }
            }
        }
    }
}

@Composable
private fun RowScope.CouiTrioActionButton(
    title: String,
    icon: ImageVector,
    active: Boolean,
    primaryColor: Color,
    normalColor: Color,
    wellColor: Color,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    badgeCount: Int? = null,
) {
    val activeWell = if (active) primaryColor.copy(alpha = 0.18f) else wellColor
    val iconTint = if (active) primaryColor else normalColor

    Column(
        modifier = Modifier
            .weight(1f)
            .fillMaxHeight()
            .clip(SquircleShape(16.dp))
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick,
            )
            .padding(horizontal = 1.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(contentAlignment = Alignment.Center) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(activeWell),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(15.dp),
                )
            }
            if (badgeCount != null) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = 5.dp, y = (-3).dp)
                        .background(primaryColor, CircleShape)
                        .padding(horizontal = 4.dp, vertical = 0.5.dp),
                ) {
                    Text(
                        text = badgeCount.toString(),
                        color = Color.White,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        lineHeight = 11.sp,
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = title,
            color = if (active) primaryColor else normalColor,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
    }
}

/**
 * Pure COUI 17 unified 24dp Synopsis + Tags card.
 */
@Composable
fun ExpandableMangaDescription(
    defaultExpandState: Boolean,
    description: String?,
    tagsProvider: () -> List<String>?,
    notes: String,
    onTagSearch: (String) -> Unit,
    onCopyTagToClipboard: (tag: String) -> Unit,
    onEditNotes: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tags = tagsProvider().orEmpty()
    val (expanded, onExpanded) = rememberSaveable {
        mutableStateOf(defaultExpandState)
    }
    val desc = description.takeIf { !it.isNullOrBlank() } ?: stringResource(MR.strings.description_placeholder)

    Column(modifier = modifier.fillMaxWidth()) {
        SmallTitle(
            text = if (tags.isNotEmpty()) "简介与标签" else "简介",
            insideMargin = PaddingValues(horizontal = 24.dp, vertical = 6.dp),
        )

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, bottom = 14.dp),
            cornerRadius = CardDefaults.GroupCornerRadius,
            weight = CardDefaults.GroupWeight,
            insideMargin = PaddingValues(0.dp),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .animateContentSize(animationSpec = spring(stiffness = Spring.StiffnessMediumLow)),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickableNoIndication { onExpanded(!expanded) }
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                ) {
                    MangaSummary(
                        description = desc,
                        expanded = expanded,
                        notes = notes,
                        onEditNotesClicked = onEditNotes,
                    )

                    Row(
                        modifier = Modifier
                            .padding(top = 8.dp)
                            .clip(CircleShape)
                            .clickable { onExpanded(!expanded) }
                            .padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = stringResource(
                                if (expanded) MR.strings.manga_info_collapse else MR.strings.manga_info_expand,
                            ),
                            color = COUITheme.colorScheme.primary,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Icon(
                            imageVector = if (expanded) {
                                MaterialSymbols.Rounded.KeyboardArrowUp
                            } else {
                                MaterialSymbols.Rounded.KeyboardArrowDown
                            },
                            contentDescription = null,
                            tint = COUITheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }

                if (tags.isNotEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .height(0.33.dp)
                            .background(COUITheme.colorScheme.dividerLine),
                    )

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                    ) {
                        var showMenu by remember { mutableStateOf(false) }
                        var tagSelected by remember { mutableStateOf("") }

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            tags.forEach { tag ->
                                TagsChip(
                                    text = tag,
                                    onClick = {
                                        tagSelected = tag
                                        showMenu = true
                                    },
                                )
                            }
                        }

                        val tagActions = listOf(
                            stringResource(MR.strings.action_search) to { onTagSearch(tagSelected) },
                            stringResource(MR.strings.action_copy_to_clipboard) to { onCopyTagToClipboard(tagSelected) },
                        )
                        OverlayListPopup(
                            show = showMenu,
                            alignment = PopupPositionProvider.Align.Start,
                            onDismissRequest = { showMenu = false },
                        ) {
                            ListPopupColumn {
                                tagActions.forEachIndexed { index, (label, callback) ->
                                    DropdownImpl(
                                        item = DropdownItem(text = label),
                                        optionSize = tagActions.size,
                                        isSelected = false,
                                        index = index,
                                        groupKey = "tag",
                                        role = Role.Button,
                                        onSelectedIndexChange = {
                                            showMenu = false
                                            callback()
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
private fun MangaAndSourceTitlesLarge(
    appBarPadding: Dp,
    manga: Manga,
    source: Source,
    sourceName: String,
    isStubSource: Boolean,
    onCoverClick: () -> Unit,
    doSearch: (query: String, global: Boolean) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, top = appBarPadding + 16.dp, end = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        MangaCover.Book(
            modifier = Modifier.fillMaxWidth(0.65f),
            data = ImageRequest.Builder(LocalContext.current)
                .data(manga)
                .crossfade(true)
                .build(),
            contentDescription = stringResource(MR.strings.manga_cover),
            onClick = onCoverClick,
        )
        Spacer(modifier = Modifier.height(16.dp))
        MangaContentInfo(
            title = manga.title,
            author = manga.author,
            artist = manga.artist,
            status = manga.status,
            source = source,
            sourceName = sourceName,
            isStubSource = isStubSource,
            doSearch = doSearch,
            textAlign = TextAlign.Center,
            centered = true,
        )
    }
}

@Composable
private fun MangaAndSourceTitlesSmall(
    appBarPadding: Dp,
    manga: Manga,
    source: Source,
    sourceName: String,
    isStubSource: Boolean,
    onCoverClick: () -> Unit,
    doSearch: (query: String, global: Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, top = appBarPadding + 16.dp, end = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        MangaCover.Book(
            modifier = Modifier
                .sizeIn(maxWidth = 100.dp)
                .align(Alignment.Top),
            data = ImageRequest.Builder(LocalContext.current)
                .data(manga)
                .crossfade(true)
                .build(),
            contentDescription = stringResource(MR.strings.manga_cover),
            onClick = onCoverClick,
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(bottom = 2.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            MangaContentInfo(
                title = manga.title,
                author = manga.author,
                artist = manga.artist,
                status = manga.status,
                source = source,
                sourceName = sourceName,
                isStubSource = isStubSource,
                doSearch = doSearch,
            )
        }
    }
}

@Composable
private fun ColumnScope.MangaContentInfo(
    title: String,
    author: String?,
    artist: String?,
    status: MangaStatus,
    source: Source,
    sourceName: String,
    isStubSource: Boolean,
    doSearch: (query: String, global: Boolean) -> Unit,
    textAlign: TextAlign? = LocalTextStyle.current.textAlign,
    centered: Boolean = false,
) {
    val context = LocalContext.current
    val isDark = COUITheme.colorScheme.surface.luminance() < 0.5f

    Text(
        text = title.ifBlank { stringResource(MR.strings.unknown_title) },
        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
        color = COUITheme.colorScheme.onSurface,
        modifier = Modifier.clickableNoIndication(
            onLongClick = {
                if (title.isNotBlank()) {
                    context.copyToClipboard(title, title)
                }
            },
            onClick = { if (title.isNotBlank()) doSearch(title, true) },
        ),
        textAlign = textAlign,
    )

    Row(
        modifier = Modifier.secondaryItemAlpha(),
        horizontalArrangement = Arrangement.spacedBy(MaterialTheme.padding.extraSmall),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = MaterialSymbols.Rounded.Person,
            contentDescription = null,
            modifier = Modifier.size(15.dp),
        )
        Text(
            text = author?.takeIf { it.isNotBlank() }
                ?: stringResource(MR.strings.unknown_author),
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.clickableNoIndication(
                onLongClick = {
                    if (!author.isNullOrBlank()) {
                        context.copyToClipboard(author, author)
                    }
                },
                onClick = { if (!author.isNullOrBlank()) doSearch(author, true) },
            ),
            textAlign = textAlign,
        )
    }

    if (!artist.isNullOrBlank() && author != artist) {
        Row(
            modifier = Modifier.secondaryItemAlpha(),
            horizontalArrangement = Arrangement.spacedBy(MaterialTheme.padding.extraSmall),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = MaterialSymbols.RoundedFilled.Brush,
                contentDescription = null,
                modifier = Modifier.size(15.dp),
            )
            Text(
                text = artist,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.clickableNoIndication(
                    onLongClick = { context.copyToClipboard(artist, artist) },
                    onClick = { doSearch(artist, true) },
                ),
                textAlign = textAlign,
            )
        }
    }

    val isOngoing = status == MangaStatus.Ongoing
    val statusPillBg = if (isOngoing) {
        Color(0xFF24B232).copy(alpha = if (isDark) 0.20f else 0.14f)
    } else {
        COUITheme.colorScheme.surfaceContainer
    }
    val statusPillTint = if (isOngoing) {
        if (isDark) Color(0xFF3CD14E) else Color(0xFF009C10)
    } else {
        COUITheme.colorScheme.onSurfaceVariantSummary
    }

    FlowRow(
        modifier = Modifier.padding(top = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(
            6.dp,
            if (centered) Alignment.CenterHorizontally else Alignment.Start,
        ),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(
            modifier = Modifier
                .clip(CircleShape)
                .background(statusPillBg)
                .padding(horizontal = 9.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(
                imageVector = when (status) {
                    MangaStatus.Ongoing -> MaterialSymbols.Rounded.Schedule
                    MangaStatus.Completed -> MaterialSymbols.Rounded.DoneAll
                    MangaStatus.Licensed -> MaterialSymbols.Rounded.AttachMoney
                    MangaStatus.PublishingFinished -> MaterialSymbols.Rounded.Check
                    MangaStatus.Cancelled -> MaterialSymbols.Rounded.Close
                    MangaStatus.OnHiatus -> MaterialSymbols.RoundedFilled.Pause
                    MangaStatus.Dropped -> MaterialSymbols.Rounded.UpdateDisabled
                    MangaStatus.Upcoming -> MaterialSymbols.Rounded.HourglassEmpty
                    else -> MaterialSymbols.Rounded.Block
                },
                contentDescription = null,
                tint = statusPillTint,
                modifier = Modifier.size(13.dp),
            )
            Text(
                text = when (status) {
                    MangaStatus.Ongoing -> stringResource(MR.strings.ongoing)
                    MangaStatus.Completed -> stringResource(MR.strings.completed)
                    MangaStatus.Licensed -> stringResource(MR.strings.licensed)
                    MangaStatus.PublishingFinished -> stringResource(MR.strings.publishing_finished)
                    MangaStatus.Cancelled -> stringResource(MR.strings.cancelled)
                    MangaStatus.OnHiatus -> stringResource(MR.strings.on_hiatus)
                    MangaStatus.Dropped -> stringResource(MR.strings.dropped)
                    MangaStatus.Upcoming -> stringResource(MR.strings.upcoming)
                    else -> stringResource(MR.strings.unknown)
                },
                color = statusPillTint,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        Row(
            modifier = Modifier
                .clip(CircleShape)
                .background(COUITheme.colorScheme.surfaceContainer)
                .clickable { doSearch(source.query(), false) }
                .padding(horizontal = 9.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            if (isStubSource) {
                Icon(
                    imageVector = MaterialSymbols.RoundedFilled.Warning,
                    contentDescription = null,
                    modifier = Modifier.size(13.dp),
                    tint = MaterialTheme.colorScheme.error,
                )
            }
            Text(
                text = sourceName,
                color = COUITheme.colorScheme.onSurfaceVariantSummary,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

private fun Source.query(): String = """src:"$name" lang:$legacyLang""".takeIf { name.isNotBlank() } ?: "srcid:$id"

@Composable
private fun descriptionAnnotator(loadImages: Boolean, linkStyle: SpanStyle) = remember(loadImages, linkStyle) {
    markdownAnnotator(
        annotate = { content, child ->
            if (!loadImages && child.type == MarkdownElementTypes.IMAGE) {
                val inlineLink = child.findChildOfType(MarkdownElementTypes.INLINE_LINK)

                val url = inlineLink?.findChildOfType(MarkdownElementTypes.LINK_DESTINATION)
                    ?.getUnescapedTextInNode(content)
                    ?: inlineLink?.findChildOfType(MarkdownElementTypes.AUTOLINK)
                        ?.findChildOfType(MarkdownTokenTypes.AUTOLINK)
                        ?.getUnescapedTextInNode(content)
                    ?: return@markdownAnnotator false

                val textNode = inlineLink?.findChildOfType(MarkdownElementTypes.LINK_TITLE)
                    ?: inlineLink?.findChildOfType(MarkdownElementTypes.LINK_TEXT)
                val altText = textNode?.findChildOfType(MarkdownTokenTypes.TEXT)
                    ?.getUnescapedTextInNode(content).orEmpty()

                withLink(LinkAnnotation.Url(url = url)) {
                    pushStyle(linkStyle)
                    appendInlineContent(MARKDOWN_INLINE_IMAGE_TAG)
                    append(altText)
                    pop()
                }

                return@markdownAnnotator true
            }

            if (child.type in DISALLOWED_MARKDOWN_TYPES) {
                append(content.substring(child.startOffset, child.endOffset))
                return@markdownAnnotator true
            }

            false
        },
        config = markdownAnnotatorConfig(
            eolAsNewLine = true,
        ),
    )
}

@Composable
private fun MangaSummary(
    description: String,
    notes: String,
    expanded: Boolean,
    onEditNotesClicked: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val preferences = remember { context.appGraph.uiPreferences }
    val loadImages = remember { preferences.imagesInDescription.get() }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clipToBounds(),
    ) {
        MangaNotesSection(
            content = notes,
            expanded = expanded,
            onEditNotes = onEditNotesClicked,
        )
        if (expanded) {
            SelectionContainer {
                MarkdownRender(
                    content = description,
                    modifier = Modifier.secondaryItemAlpha(),
                    annotator = descriptionAnnotator(
                        loadImages = loadImages,
                        linkStyle = getMarkdownLinkStyle().toSpanStyle(),
                    ),
                    loadImages = loadImages,
                )
            }
        } else {
            Text(
                text = description.replace('\n', ' ').trim(),
                style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 22.sp),
                color = COUITheme.colorScheme.onSurface.copy(alpha = 0.84f),
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun TagsChip(
    text: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Box(
        modifier = modifier
            .clip(CircleShape)
            .background(COUITheme.colorScheme.surfaceContainerHigh)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp),
    ) {
        Text(
            text = text,
            color = COUITheme.colorScheme.onSurface,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
