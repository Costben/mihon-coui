package eu.kanade.presentation.reader.components

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.SliderState
import androidx.compose.material3.VerticalSlider
import androidx.compose.material3.rememberSliderState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import eu.kanade.presentation.theme.TachiyomiPreviewTheme
import io.github.suqi8.coui.kmp.basic.BottomFloatingAccessoryBall
import io.github.suqi8.coui.kmp.basic.BottomFloatingAccessoryNavigationBarDefaults
import io.github.suqi8.coui.kmp.basic.BottomFloatingCapsule
import io.github.suqi8.coui.kmp.basic.Slider
import io.github.suqi8.coui.kmp.basic.SliderDefaults
import io.github.suqi8.coui.kmp.basic.Text
import io.github.suqi8.coui.kmp.theme.COUITheme
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.rounded.SkipNext
import mihon.icons.materialsymbols.rounded.SkipPrevious
import mihon.presentation.core.util.isTabletUi
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.i18n.stringResource
import kotlin.math.roundToInt

enum class ChapterNavigatorType {
    HORIZONTAL_LTR,
    HORIZONTAL_RTL,
    VERTICAL_LEFT,
    VERTICAL_RIGHT,
    ;

    fun isHorizontal() = this in setOf(HORIZONTAL_LTR, HORIZONTAL_RTL)
}

@Composable
fun ChapterNavigator(
    type: ChapterNavigatorType,
    onNextChapter: () -> Unit,
    enabledNext: Boolean,
    onPreviousChapter: () -> Unit,
    enabledPrevious: Boolean,
    currentPage: Int,
    totalPages: Int,
    onPageIndexChange: (Int) -> Unit,
    onPageIndexChangeFinished: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isTabletUi = isTabletUi()
    val mainAxisPadding = if (isTabletUi) 24.dp else 16.dp
    val onPageChange: (Int) -> Unit = { onPageIndexChange(it - 1) }

    if (type.isHorizontal()) {
        HorizontalChapterNavigator(
            isRtl = type == ChapterNavigatorType.HORIZONTAL_RTL,
            onNextChapter = onNextChapter,
            enabledNext = enabledNext,
            onPreviousChapter = onPreviousChapter,
            enabledPrevious = enabledPrevious,
            currentPage = currentPage,
            totalPages = totalPages,
            onPageChange = onPageChange,
            onPageChangeFinished = onPageIndexChangeFinished,
            mainAxisPadding = mainAxisPadding,
            modifier = modifier,
        )
    } else {
        val haptic = LocalHapticFeedback.current
        val verticalState = if (totalPages > 1) {
            key(totalPages) {
                rememberSliderState(
                    value = currentPage.toFloat(),
                    steps = totalPages - 2,
                    trackRange = 1f..totalPages.toFloat(),
                )
            }.also { it.value = currentPage.toFloat() }
        } else {
            null
        }
        val interactionSource = remember { MutableInteractionSource() }
        val sliderDragged by interactionSource.collectIsDraggedAsState()
        LaunchedEffect(currentPage) {
            if (sliderDragged) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            }
        }
        VerticalChapterNavigator(
            state = verticalState,
            onNextChapter = onNextChapter,
            enabledNext = enabledNext,
            onPreviousChapter = onPreviousChapter,
            enabledPrevious = enabledPrevious,
            currentPage = currentPage,
            totalPages = totalPages,
            onPageChange = onPageChange,
            onPageChangeFinished = onPageIndexChangeFinished,
            interactionSource = interactionSource,
            mainAxisPadding = if (isTabletUi) 24.dp else 8.dp,
            modifier = modifier,
        )
    }
}

@Composable
private fun CouiChapterCircleButton(
    enabled: Boolean,
    onClick: () -> Unit,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    iconModifier: Modifier = Modifier,
) {
    BottomFloatingAccessoryBall(
        onClick = onClick,
        enabled = enabled,
        contentDescription = contentDescription,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (enabled) {
                COUITheme.colorScheme.onSurface
            } else {
                COUITheme.colorScheme.onSurface.copy(alpha = 0.45f)
            },
            modifier = iconModifier.size(22.dp),
        )
    }
}

@Composable
fun HorizontalChapterNavigator(
    isRtl: Boolean,
    onNextChapter: () -> Unit,
    enabledNext: Boolean,
    onPreviousChapter: () -> Unit,
    enabledPrevious: Boolean,
    currentPage: Int,
    totalPages: Int,
    onPageChange: (Int) -> Unit,
    onPageChangeFinished: () -> Unit,
    mainAxisPadding: Dp,
    modifier: Modifier = Modifier,
) {
    val layoutDirection = if (isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
    val safeTotal = totalPages.coerceAtLeast(1)
    val safeCurrent = currentPage.coerceIn(1, safeTotal)
    val pillHeight = BottomFloatingAccessoryNavigationBarDefaults.AccessorySize

    // We explicitly handle direction based on the reader viewer rather than the system direction
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Row(
            modifier = modifier
                .fillMaxWidth()
                .padding(horizontal = mainAxisPadding),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            CouiChapterCircleButton(
                enabled = if (isRtl) enabledNext else enabledPrevious,
                onClick = if (isRtl) onNextChapter else onPreviousChapter,
                icon = MaterialSymbols.Rounded.SkipPrevious,
                contentDescription = stringResource(
                    if (isRtl) MR.strings.action_next_chapter else MR.strings.action_previous_chapter,
                ),
            )

            if (totalPages > 1) {
                CompositionLocalProvider(LocalLayoutDirection provides layoutDirection) {
                    BottomFloatingCapsule(
                        modifier = Modifier
                            .weight(1f)
                            .height(pillHeight),
                        cornerRadius = pillHeight / 2,
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Box(contentAlignment = Alignment.CenterEnd) {
                                Text(
                                    text = safeCurrent.toString(),
                                    color = COUITheme.colorScheme.onSurface,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                )
                                // Reserve max digits width so slider never shifts as page changes
                                Text(
                                    text = totalPages.toString(),
                                    color = Color.Transparent,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                )
                            }

                            Slider(
                                value = safeCurrent.toFloat(),
                                onValueChange = { next ->
                                    val target = next.roundToInt().coerceIn(1, safeTotal)
                                    if (target != safeCurrent) {
                                        onPageChange(target)
                                    }
                                },
                                modifier = Modifier.weight(1f),
                                valueRange = 1f..safeTotal.toFloat(),
                                steps = 0,
                                onValueChangeFinished = onPageChangeFinished,
                                hapticEffect = SliderDefaults.SliderHapticEffect.Edge,
                                showKeyPoints = false,
                            )

                            Text(
                                text = totalPages.toString(),
                                color = COUITheme.colorScheme.onSurfaceVariantSummary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                            )
                        }
                    }
                }
            } else {
                Spacer(Modifier.weight(1f))
            }

            CouiChapterCircleButton(
                enabled = if (isRtl) enabledPrevious else enabledNext,
                onClick = if (isRtl) onPreviousChapter else onNextChapter,
                icon = MaterialSymbols.Rounded.SkipNext,
                contentDescription = stringResource(
                    if (isRtl) MR.strings.action_previous_chapter else MR.strings.action_next_chapter,
                ),
            )
        }
    }
}

@Composable
fun VerticalChapterNavigator(
    state: SliderState?,
    onNextChapter: () -> Unit,
    enabledNext: Boolean,
    onPreviousChapter: () -> Unit,
    enabledPrevious: Boolean,
    currentPage: Int,
    totalPages: Int,
    onPageChange: (Int) -> Unit,
    onPageChangeFinished: () -> Unit,
    interactionSource: MutableInteractionSource,
    mainAxisPadding: Dp,
    modifier: Modifier = Modifier,
) {
    val pillWidth = BottomFloatingAccessoryNavigationBarDefaults.AccessorySize

    Column(
        modifier = modifier
            .fillMaxHeight()
            .padding(vertical = mainAxisPadding),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        CouiChapterCircleButton(
            enabled = enabledPrevious,
            onClick = onPreviousChapter,
            icon = MaterialSymbols.Rounded.SkipPrevious,
            contentDescription = stringResource(MR.strings.action_previous_chapter),
            iconModifier = Modifier.rotate(90f),
        )

        if (state != null) {
            BottomFloatingCapsule(
                modifier = Modifier
                    .weight(1f)
                    .width(pillWidth),
                cornerRadius = pillWidth / 2,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxHeight()
                        .padding(vertical = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = currentPage.toString(),
                        color = COUITheme.colorScheme.onSurface,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                    )

                    VerticalSlider(
                        state = state,
                        modifier = Modifier
                            .weight(1f)
                            .padding(vertical = 8.dp),
                        onValueChange = { onPageChange(it.roundToInt()) },
                        onValueChangeFinished = onPageChangeFinished,
                        interactionSource = interactionSource,
                    )

                    Text(
                        text = totalPages.toString(),
                        color = COUITheme.colorScheme.onSurfaceVariantSummary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                    )
                }
            }
        } else {
            Spacer(Modifier.weight(1f))
        }

        CouiChapterCircleButton(
            enabled = enabledNext,
            onClick = onNextChapter,
            icon = MaterialSymbols.Rounded.SkipNext,
            contentDescription = stringResource(MR.strings.action_next_chapter),
            iconModifier = Modifier.rotate(90f),
        )
    }
}

@Preview
@Composable
private fun ChapterNavigatorPreview() {
    var currentPage by remember { mutableIntStateOf(1) }
    TachiyomiPreviewTheme {
        ChapterNavigator(
            type = ChapterNavigatorType.HORIZONTAL_LTR,
            onNextChapter = {},
            enabledNext = true,
            onPreviousChapter = {},
            enabledPrevious = true,
            currentPage = currentPage,
            totalPages = 10,
            onPageIndexChange = { currentPage = (it + 1) },
            onPageIndexChangeFinished = {},
        )
    }
}
