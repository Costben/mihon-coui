package eu.kanade.presentation.reader.appbars

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import eu.kanade.presentation.reader.components.AutoScrollControls
import eu.kanade.presentation.reader.components.ChapterNavigator
import eu.kanade.presentation.reader.components.ChapterNavigatorType
import eu.kanade.tachiyomi.ui.reader.setting.ReaderOrientation
import eu.kanade.tachiyomi.ui.reader.setting.ReadingMode
import io.github.suqi8.coui.kmp.basic.Text
import io.github.suqi8.coui.kmp.blur.LocalBackdrop
import io.github.suqi8.coui.kmp.theme.COUITheme
import mihon.presentation.core.util.isTabletUi
import tachiyomi.presentation.core.components.material.padding
import kotlin.math.roundToInt

private val readerBarsSlideAnimationSpec = tween<IntOffset>(240)
private val readerBarsFadeAnimationSpec = tween<Float>(180)

@Composable
fun ReaderAppBars(
    visible: Boolean,

    mangaTitle: String?,
    chapterTitle: String?,
    navigateUp: () -> Unit,
    onClickTopAppBar: () -> Unit,
    bookmarked: Boolean,
    onToggleBookmarked: () -> Unit,
    onOpenInWebView: (() -> Unit)?,
    onOpenInBrowser: (() -> Unit)?,
    onShare: (() -> Unit)?,

    chapterNavigatorType: ChapterNavigatorType,
    verticalNavigatorHeight: Float,
    onNextChapter: () -> Unit,
    enabledNext: Boolean,
    onPreviousChapter: () -> Unit,
    enabledPrevious: Boolean,
    currentPage: Int,
    totalPages: Int,
    onPageIndexChange: (Int) -> Unit,
    onPageIndexChangeFinished: () -> Unit,

    showAutoScrollControls: Boolean,
    onAutoScrollFaster: () -> Unit,
    onStartAutoScroll: () -> Unit,
    onAutoScrollSlower: () -> Unit,

    readingMode: ReadingMode,
    onClickReadingMode: () -> Unit,
    orientation: ReaderOrientation,
    onClickOrientation: () -> Unit,
    cropEnabled: Boolean,
    onClickCropBorder: () -> Unit,
    onClickSettings: () -> Unit,
    statusPillMessage: String? = null,
) {
    val isDark = isSystemInDarkTheme()
    val pillBackgroundColor = COUITheme.colorScheme
        .surfaceContainerHigh
        .copy(alpha = if (isDark) 0.90f else 0.95f)
    val rimColor = if (isDark) {
        Color.White.copy(alpha = 0.14f)
    } else {
        Color.Black.copy(alpha = 0.08f)
    }
    val navigatorInsets = WindowInsets.navigationBars.union(WindowInsets.displayCutout)
    val density = LocalDensity.current

    // Slide bars strictly without fadeIn/fadeOut OR destroying platform AndroidViews (`BottomBarMaterialView`)
    // across Filter tab transitions so ColorOS OplusViewBackgroundRenderEffect never drops on dialog close.
    val barSlide by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = tween(durationMillis = 240),
        label = "couiReaderBarsSlide",
    )
    val barsShown = barSlide > 0.001f
    var topBarHeightPx by remember { mutableIntStateOf(0) }
    var bottomDockHeightPx by remember { mutableIntStateOf(0) }

    val activeBackdrop = LocalBackdrop.current.takeIf { barsShown }
    CompositionLocalProvider(LocalBackdrop provides activeBackdrop) {
        Box(modifier = Modifier.fillMaxSize()) {
            val topBarHeightDp = with(density) { topBarHeightPx.toDp() }
            val bottomDockHeightDp = with(density) { bottomDockHeightPx.toDp() }

            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .onSizeChanged { topBarHeightPx = it.height }
                    .offset {
                        IntOffset(0, -(((1f - barSlide) * topBarHeightPx).roundToInt()))
                    }
                    .drawWithContent {
                        if (barsShown) drawContent()
                    }
                    .then(
                        if (!barsShown) {
                            Modifier.clearAndSetSemantics {}
                        } else {
                            Modifier
                        },
                    )
                    .background(
                        Brush.verticalGradient(
                            0.0f to Color.Black.copy(alpha = 0.34f),
                            0.74f to Color.Black.copy(alpha = 0.18f),
                            1.0f to Color.Transparent,
                        ),
                    ),
            ) {
                ReaderTopBar(
                    modifier = Modifier.clickable(enabled = barsShown, onClick = onClickTopAppBar),
                    mangaTitle = mangaTitle,
                    chapterTitle = chapterTitle,
                    navigateUp = navigateUp,
                    bookmarked = bookmarked,
                    onToggleBookmarked = onToggleBookmarked,
                    onOpenInWebView = onOpenInWebView,
                    onOpenInBrowser = onOpenInBrowser,
                    onShare = onShare,
                )
            }

            if (!chapterNavigatorType.isHorizontal()) {
                val sliderOnLeft = chapterNavigatorType == ChapterNavigatorType.VERTICAL_LEFT
                CompositionLocalProvider(
                    LocalLayoutDirection provides if (sliderOnLeft) LayoutDirection.Ltr else LayoutDirection.Rtl,
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(top = topBarHeightDp, bottom = bottomDockHeightDp)
                            .windowInsetsPadding(navigatorInsets.only(WindowInsetsSides.Horizontal)),
                    ) {
                        AnimatedVisibility(
                            visible = visible,
                            enter = slideInHorizontally(readerBarsSlideAnimationSpec) { if (sliderOnLeft) -it else it },
                            exit = slideOutHorizontally(readerBarsSlideAnimationSpec) { if (sliderOnLeft) -it else it },
                        ) {
                            Row {
                                Spacer(modifier = Modifier.width(MaterialTheme.padding.small))
                                Box(
                                    modifier = Modifier.fillMaxHeight(),
                                    contentAlignment = Alignment.BottomCenter,
                                ) {
                                    ChapterNavigator(
                                        modifier = Modifier.fillMaxHeight(verticalNavigatorHeight),
                                        type = chapterNavigatorType,
                                        onNextChapter = onNextChapter,
                                        enabledNext = enabledNext,
                                        onPreviousChapter = onPreviousChapter,
                                        enabledPrevious = enabledPrevious,
                                        currentPage = currentPage,
                                        totalPages = totalPages,
                                        onPageIndexChange = onPageIndexChange,
                                        onPageIndexChangeFinished = onPageIndexChangeFinished,
                                    )
                                }
                            }
                        }
                        AnimatedVisibility(
                            visible = visible && showAutoScrollControls,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                            enter = slideInVertically(readerBarsSlideAnimationSpec) { it } +
                                fadeIn(readerBarsFadeAnimationSpec),
                            exit = slideOutVertically(readerBarsSlideAnimationSpec) { it } +
                                fadeOut(readerBarsFadeAnimationSpec),
                        ) {
                            Box(contentAlignment = Alignment.BottomEnd) {
                                AutoScrollControls(
                                    onFaster = onAutoScrollFaster,
                                    onStart = onStartAutoScroll,
                                    onSlower = onAutoScrollSlower,
                                    modifier = Modifier.padding(bottom = if (isTabletUi()) 24.dp else 8.dp),
                                )
                            }
                        }
                    }
                }
            }

            if (!statusPillMessage.isNullOrBlank()) {
                val pillBottomOffset = if (barsShown) {
                    with(density) { (barSlide * bottomDockHeightPx).toDp() } + 8.dp
                } else {
                    16.dp
                }
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .then(
                            if (!barsShown) {
                                Modifier.navigationBarsPadding()
                            } else {
                                Modifier
                            },
                        )
                        .padding(bottom = pillBottomOffset),
                    contentAlignment = Alignment.Center,
                ) {
                    ReaderStatusPill(
                        message = statusPillMessage,
                        backgroundColor = pillBackgroundColor,
                        rimColor = rimColor,
                    )
                }
            }

            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .onSizeChanged { bottomDockHeightPx = it.height }
                    .offset {
                        IntOffset(0, ((1f - barSlide) * bottomDockHeightPx).roundToInt())
                    }
                    .drawWithContent {
                        if (barsShown) drawContent()
                    }
                    .then(
                        if (!barsShown) {
                            Modifier.clearAndSetSemantics {}
                        } else {
                            Modifier
                        },
                    ),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(MaterialTheme.padding.small),
            ) {
                if (showAutoScrollControls && chapterNavigatorType.isHorizontal()) {
                    AutoScrollControls(
                        onFaster = onAutoScrollFaster,
                        onStart = onStartAutoScroll,
                        onSlower = onAutoScrollSlower,
                        modifier = Modifier
                            .align(AbsoluteAlignment.Right)
                            .windowInsetsPadding(navigatorInsets.only(WindowInsetsSides.Right)),
                    )
                }
                if (chapterNavigatorType.isHorizontal()) {
                    ChapterNavigator(
                        modifier = Modifier.windowInsetsPadding(navigatorInsets.only(WindowInsetsSides.Horizontal)),
                        type = chapterNavigatorType,
                        onNextChapter = onNextChapter,
                        enabledNext = enabledNext,
                        onPreviousChapter = onPreviousChapter,
                        enabledPrevious = enabledPrevious,
                        currentPage = currentPage,
                        totalPages = totalPages,
                        onPageIndexChange = onPageIndexChange,
                        onPageIndexChangeFinished = onPageIndexChangeFinished,
                    )
                }
                ReaderBottomBar(
                    modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars.only(WindowInsetsSides.Bottom)),
                    readingMode = readingMode,
                    onClickReadingMode = onClickReadingMode,
                    orientation = orientation,
                    onClickOrientation = onClickOrientation,
                    cropEnabled = cropEnabled,
                    onClickCropBorder = onClickCropBorder,
                    onClickSettings = onClickSettings,
                )
            }
        }
    }
}

@Composable
private fun ReaderStatusPill(
    message: String,
    backgroundColor: Color,
    rimColor: Color,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .shadow(elevation = 10.dp, shape = CircleShape, ambientColor = Color.Black.copy(alpha = 0.32f))
            .clip(CircleShape)
            .background(backgroundColor, CircleShape)
            .border(1.dp, rimColor, CircleShape)
            .padding(horizontal = 16.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(COUITheme.colorScheme.primary),
        )
        Text(
            text = message,
            color = COUITheme.colorScheme.onSurface,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
        )
    }
}
