package mihon.core.navigation

import androidx.activity.compose.BackHandler
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.CompositingStrategy
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavEntryDecorator
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.contains
import androidx.navigation3.runtime.rememberDecoratedNavEntries
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigationevent.NavigationEventDispatcher
import androidx.navigationevent.NavigationEventDispatcherOwner
import androidx.navigationevent.compose.LocalNavigationEventDispatcherOwner
import io.github.suqi8.coui.kmp.squircle.SquircleShape
import io.github.suqi8.coui.kmp.squircle.isSquircleEnabled
import io.github.suqi8.coui.kmp.theme.COUITheme
import io.github.suqi8.coui.kmp.utils.CardExpandBackdropStyle
import io.github.suqi8.coui.kmp.utils.CardExpandTransitionDefaults
import io.github.suqi8.coui.kmp.utils.PredictiveBackMotionDefaults
import io.github.suqi8.coui.kmp.utils.isPredictiveBackBlurSupported
import io.github.suqi8.coui.kmp.utils.predictiveBackBackgroundScrim
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

// Matches ColorOS 17 / Cobo COUI / BiliCO / c001apk page slide rhythm.
private const val ROUTE_SLIDE_MILLIS = 320
private const val MIN_EXIT_MILLIS = 90
private const val ROUTE_PARALLAX_DIVISOR = 4f
private const val CARD_EXPAND_FADE_MILLIS = 380
private const val CARD_COLLAPSE_FADE_MILLIS = 280
private const val CARD_DRAG_FOLLOW_FACTOR = 0.14f

private val CouiExpandEasing = CubicBezierEasing(0.3f, 0f, 0.1f, 1f)
private val CouiCancelSpringSpec: SpringSpec<Float> = spring(
    dampingRatio = 0.88f,
    stiffness = 280f,
    visibilityThreshold = 0.001f,
)
private val CouiOffsetSettleSpec: SpringSpec<Offset> = spring(
    dampingRatio = Spring.DampingRatioNoBouncy,
    stiffness = 700f,
    visibilityThreshold = Offset(0.5f, 0.5f),
)

@Stable
private class AnimatedPageState(
    var entry: NavEntry<NavKey>,
    initialProgress: Float,
    var pendingEnterAnim: Boolean = false,
    val expandOrigin: ExpandOrigin? = null,
) {
    val contentKey: Any = entry.contentKey
    val isOverlay: Boolean = entry.metadata.contains(OverlaySheetScene.OverlaySheetKey)
    val progress = Animatable(initialProgress)
    val fade = Animatable(initialProgress)
    val backdropProgress = Animatable(initialProgress)
    val dragOffset = Animatable(Offset.Zero, Offset.VectorConverter)
    var exiting by mutableStateOf(false)
    var previewing by mutableStateOf(false)
    var transitionJob: Job? = null

    val isCardExpand: Boolean
        get() = expandOrigin != null && expandOrigin.hasBounds
}

@Composable
private fun rememberLayerDispatcherOwner(
    enabled: Boolean,
    parent: NavigationEventDispatcherOwner?,
): NavigationEventDispatcherOwner? {
    if (parent == null) return null
    val dispatcher = remember(parent) {
        NavigationEventDispatcher(parent = parent.navigationEventDispatcher).also {
            it.isEnabled = enabled
        }
    }
    SideEffect {
        dispatcher.isEnabled = enabled
    }
    DisposableEffect(dispatcher) {
        onDispose {
            dispatcher.isEnabled = false
        }
    }
    return remember(dispatcher) {
        object : NavigationEventDispatcherOwner {
            override val navigationEventDispatcher: NavigationEventDispatcher = dispatcher
        }
    }
}

/**
 * ColorOS 17 page stack host driven directly by [PredictiveBackHandler] + [Animatable],
 * matching Cobo COUI, BiliCO, and c001apk in motion curve, duration, corner clipping,
 * parallax, scrim, seamless cover container-expand ("一镜到底"), and instant post-release
 * touch responsiveness.
 */
@Composable
fun CouiNavigatorDisplay(
    navigator: Navigator,
    predictiveBack: Boolean,
    modifier: Modifier = Modifier,
    entryDecorators: List<NavEntryDecorator<NavKey>> = listOf(rememberSaveableStateHolderNavEntryDecorator()),
    entryProvider: (NavKey) -> NavEntry<NavKey>,
) {
    val scope = rememberCoroutineScope()
    val routes = navigator.backStack.toList()
    val rawNavEntries = remember(routes) {
        val counts = mutableMapOf<Any, Int>()
        routes.map { route ->
            val entry = entryProvider(route)
            val count = (counts[entry.contentKey] ?: 0) + 1
            counts[entry.contentKey] = count
            if (count == 1) {
                route to entry
            } else {
                route to NavEntry(route, contentKey = "${entry.contentKey}#$count", metadata = entry.metadata) { entry.Content() }
            }
        }
    }

    val pages = remember { mutableStateListOf<AnimatedPageState>() }
    val expandCoordinator = remember(pages) {
        ExpandOriginCoordinator(
            isOriginReferenced = { origin ->
                pages.any { it.expandOrigin === origin }
            },
            isOriginHidden = { origin ->
                pages.any { page ->
                    page.expandOrigin === origin &&
                        origin.hasDrawableLayer() &&
                        (!page.exiting || page.progress.value > 0.02f)
                }
            },
        )
    }

    // Synchronize the visual page stack with navigator.backStack while keeping leaving pages
    // alive until their exit slide or collapse completes.
    if (pages.isEmpty()) {
        rawNavEntries.forEach { (_, entry) ->
            pages.add(AnimatedPageState(entry = entry, initialProgress = 1f))
        }
    } else {
        val activeKeys = rawNavEntries.map { it.second.contentKey }.toSet()
        val prevActive = pages.filter { !it.exiting }
        val prevTopKey = prevActive.lastOrNull()?.contentKey
        val newTopKey = rawNavEntries.lastOrNull()?.second?.contentKey
        val pushed = newTopKey != null && prevActive.none { it.contentKey == newTopKey }
        val popped = prevTopKey != null && prevTopKey !in activeKeys

        if (pushed) {
            val staleExiting = pages.filter { it.exiting }
            staleExiting.forEach { stale ->
                stale.transitionJob?.cancel()
                stale.transitionJob = null
                pages.remove(stale)
            }
        }

        val dropped = pages.filter { !it.exiting && it.contentKey !in activeKeys }
        dropped.forEach { page ->
            if (popped && page.contentKey == prevTopKey && !page.isOverlay) {
                page.exiting = true
                page.previewing = false
                page.pendingEnterAnim = false
                page.transitionJob?.cancel()
                page.transitionJob = null
            } else {
                page.transitionJob?.cancel()
                page.transitionJob = null
                pages.remove(page)
            }
        }

        pages.removeAll { page ->
            if (page.exiting && page.contentKey in activeKeys) {
                page.transitionJob?.cancel()
                page.transitionJob = null
                true
            } else {
                false
            }
        }

        val exitingTail = pages.filter { it.exiting }
        val existingByKey = pages.filter { !it.exiting }.associateBy { it.contentKey }
        val updatedActive = rawNavEntries.map { (route, entry) ->
            val existing = existingByKey[entry.contentKey]
            if (existing != null) {
                existing.entry = entry
                existing
            } else {
                val isNewTop = entry.contentKey == newTopKey && pushed && !entry.metadata.contains(OverlaySheetScene.OverlaySheetKey)
                val origin = if (isNewTop && route is MangaRoute) {
                    expandCoordinator.consumePending()
                } else {
                    null
                }
                AnimatedPageState(
                    entry = entry,
                    initialProgress = if (isNewTop) 0f else 1f,
                    pendingEnterAnim = isNewTop,
                    expandOrigin = origin,
                )
            }
        }
        val desired = updatedActive + exitingTail
        if (pages.size != desired.size || pages.indices.any { pages[it] !== desired[it] }) {
            pages.clear()
            pages.addAll(desired)
        }
    }

    val decoratedEntries = rememberDecoratedNavEntries(
        entries = pages.map { it.entry },
        entryDecorators = entryDecorators,
    )
    val decoratedByKey = remember(decoratedEntries) {
        decoratedEntries.associateBy { it.contentKey }
    }

    val activePages = pages.filter { !it.exiting }
    val canPop = activePages.size > 1
    val topActive = activePages.lastOrNull()
    val topIsOverlay = topActive?.isOverlay == true

    // Non-predictive back (toggle off, or overlay sheet on top)
    BackHandler(enabled = canPop && (!predictiveBack || topIsOverlay)) {
        navigator.pop()
    }

    // ColorOS 17 predictive back gesture (handles both horizontal slide and cover container collapse)
    PredictiveBackHandler(enabled = predictiveBack && canPop && !topIsOverlay) { events ->
        val top = pages.lastOrNull { !it.exiting && !it.isOverlay }
        if (top == null || pages.count { !it.exiting } <= 1) {
            events.collect { }
            return@PredictiveBackHandler
        }
        top.transitionJob?.cancel()
        top.transitionJob = null
        top.previewing = true
        var lastProgress = top.progress.value.coerceIn(0f, 1f)
        var moved = false
        var startTouchX = Float.NaN
        var startTouchY = Float.NaN
        try {
            events.collect { event ->
                if (startTouchX.isNaN()) {
                    startTouchX = event.touchX
                    startTouchY = event.touchY
                }
                val value = (1f - event.progress).coerceIn(0f, 1f)
                // System often emits a synthetic progress=1.0 terminal event right before commit;
                // ignore <= 0.02f so the exit animation smoothly finishes the remaining distance.
                if (value > 0.02f) {
                    if (value < 0.98f) moved = true
                    lastProgress = value
                    top.progress.snapTo(value)
                    top.fade.snapTo(value)
                    if (top.isCardExpand) {
                        top.backdropProgress.snapTo(value)
                        val dx = (event.touchX - startTouchX) * CARD_DRAG_FOLLOW_FACTOR
                        val dy = (event.touchY - startTouchY) * CARD_DRAG_FOLLOW_FACTOR
                        top.dragOffset.snapTo(Offset(dx, dy))
                    }
                }
            }
            top.previewing = false
            top.exiting = true
            val remaining = lastProgress.coerceIn(0f, 1f)
            if (remaining <= 0.02f && moved) {
                pages.remove(top)
                navigator.pop()
            } else if (top.isCardExpand) {
                val fadeDurationMs = (CARD_COLLAPSE_FADE_MILLIS * remaining).roundToInt().coerceIn(80, CARD_COLLAPSE_FADE_MILLIS)
                top.transitionJob = scope.launch {
                    try {
                        coroutineScope {
                            launch {
                                top.backdropProgress.animateTo(
                                    targetValue = 0f,
                                    animationSpec = CardExpandTransitionDefaults.backdropCloseSpringSpec(),
                                )
                            }
                            launch {
                                top.fade.animateTo(
                                    targetValue = 0f,
                                    animationSpec = tween(durationMillis = fadeDurationMs, easing = LinearEasing),
                                )
                            }
                            launch {
                                if (top.dragOffset.value != Offset.Zero) {
                                    top.dragOffset.animateTo(
                                        targetValue = Offset.Zero,
                                        animationSpec = CouiOffsetSettleSpec,
                                    )
                                }
                            }
                            top.progress.animateTo(
                                targetValue = 0f,
                                animationSpec = CardExpandTransitionDefaults.closeSpringSpec(),
                            )
                        }
                    } finally {
                        pages.remove(top)
                    }
                }
                navigator.pop()
            } else {
                val durationMs = (ROUTE_SLIDE_MILLIS * remaining).roundToInt().coerceIn(MIN_EXIT_MILLIS, ROUTE_SLIDE_MILLIS)
                top.transitionJob = scope.launch {
                    try {
                        top.progress.animateTo(
                            targetValue = 0f,
                            animationSpec = tween(durationMillis = durationMs, easing = CouiExpandEasing),
                        )
                    } finally {
                        pages.remove(top)
                    }
                }
                navigator.pop()
            }
        } catch (cancelled: CancellationException) {
            withContext(NonCancellable) {
                top.transitionJob = scope.launch {
                    try {
                        coroutineScope {
                            if (top.isCardExpand) {
                                launch { top.backdropProgress.animateTo(1f, CouiCancelSpringSpec) }
                                launch { top.fade.animateTo(1f, CouiCancelSpringSpec) }
                                launch {
                                    if (top.dragOffset.value != Offset.Zero) {
                                        top.dragOffset.animateTo(Offset.Zero, CouiOffsetSettleSpec)
                                    }
                                }
                            }
                            top.progress.animateTo(1f, CouiCancelSpringSpec)
                        }
                    } finally {
                        top.previewing = false
                    }
                }
            }
            throw cancelled
        }
    }

    val screenCornerRadius = rememberDisplayCornerRadius()
    val squircle = isSquircleEnabled()
    val slideShape = remember(screenCornerRadius, squircle) {
        SquircleShape(screenCornerRadius, squircleEnabled = squircle)
    }
    val parentDispatcherOwner = LocalNavigationEventDispatcherOwner.current
    var hostWidthPx by remember { mutableFloatStateOf(0f) }

    // Determine the driver layer (exiting or animating/previewing top non-overlay page)
    // and the underlying page revealed beneath it.
    val nonOverlayPages = pages.filter { !it.isOverlay }
    val driver = nonOverlayPages.lastOrNull { it.exiting }
        ?: nonOverlayPages.lastOrNull()
    val driverIndex = if (driver != null) nonOverlayPages.indexOf(driver) else -1
    val belowDriver = if (driverIndex > 0) nonOverlayPages[driverIndex - 1] else null

    CompositionLocalProvider(LocalExpandOriginCoordinator provides expandCoordinator) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .onSizeChanged { hostWidthPx = it.width.toFloat() },
        ) {
            pages.forEachIndexed { index, page ->
                val decorated = decoratedByKey[page.contentKey]
                if (decorated != null) {
                    key(page.contentKey) {
                        LaunchedEffect(page) {
                            if (page.pendingEnterAnim && !page.exiting && !page.previewing) {
                                page.pendingEnterAnim = false
                                withFrameNanos { }
                                if (!page.exiting && !page.previewing) {
                                    if (page.isCardExpand) {
                                        coroutineScope {
                                            launch {
                                                page.backdropProgress.animateTo(
                                                    targetValue = 1f,
                                                    animationSpec = CardExpandTransitionDefaults.backdropOpenSpringSpec(),
                                                )
                                            }
                                            launch {
                                                page.fade.animateTo(
                                                    targetValue = 1f,
                                                    animationSpec = tween(
                                                        durationMillis = CARD_EXPAND_FADE_MILLIS,
                                                        easing = LinearEasing,
                                                    ),
                                                )
                                            }
                                            page.progress.animateTo(
                                                targetValue = 1f,
                                                animationSpec = CardExpandTransitionDefaults.openSpringSpec(),
                                            )
                                        }
                                    } else {
                                        page.progress.animateTo(
                                            targetValue = 1f,
                                            animationSpec = tween(durationMillis = ROUTE_SLIDE_MILLIS, easing = CouiExpandEasing),
                                        )
                                        page.fade.snapTo(1f)
                                        page.backdropProgress.snapTo(1f)
                                    }
                                }
                            }
                        }
                        LaunchedEffect(page, page.exiting) {
                            if (page.exiting && page.transitionJob == null) {
                                val remaining = page.progress.value.coerceIn(0f, 1f)
                                try {
                                    if (page.isCardExpand) {
                                        val fadeDurationMs = (CARD_COLLAPSE_FADE_MILLIS * remaining)
                                            .roundToInt()
                                            .coerceIn(80, CARD_COLLAPSE_FADE_MILLIS)
                                        coroutineScope {
                                            launch {
                                                page.backdropProgress.animateTo(
                                                    targetValue = 0f,
                                                    animationSpec = CardExpandTransitionDefaults.backdropCloseSpringSpec(),
                                                )
                                            }
                                            launch {
                                                page.fade.animateTo(
                                                    targetValue = 0f,
                                                    animationSpec = tween(durationMillis = fadeDurationMs, easing = LinearEasing),
                                                )
                                            }
                                            page.progress.animateTo(
                                                targetValue = 0f,
                                                animationSpec = CardExpandTransitionDefaults.closeSpringSpec(),
                                            )
                                        }
                                    } else {
                                        val durationMs = (ROUTE_SLIDE_MILLIS * remaining)
                                            .roundToInt()
                                            .coerceIn(MIN_EXIT_MILLIS, ROUTE_SLIDE_MILLIS)
                                        page.progress.animateTo(
                                            targetValue = 0f,
                                            animationSpec = tween(durationMillis = durationMs, easing = CouiExpandEasing),
                                        )
                                    }
                                } finally {
                                    pages.remove(page)
                                }
                            }
                        }
                        val isTopActive = page === topActive
                        val isDriver = page === driver && nonOverlayPages.size > 1
                        val isBelowDriver = page === belowDriver
                        val isFullyBehind = !page.isOverlay &&
                            driverIndex >= 0 &&
                            nonOverlayPages.indexOf(page) < driverIndex - 1

                        val layerDispatcherOwner = rememberLayerDispatcherOwner(
                            enabled = isTopActive,
                            parent = parentDispatcherOwner,
                        )

                        val driverIsCardExpand = driver?.isCardExpand == true
                        val backdropSurfaceColor = COUITheme.colorScheme.background
                        val isCoveredByDriver by remember(isBelowDriver, driver) {
                            derivedStateOf {
                                isBelowDriver && driver != null &&
                                    driver.progress.value >= 0.999f &&
                                    (!driver.isCardExpand || driver.backdropProgress.value >= 0.999f)
                            }
                        }

                        val layerModifier = Modifier
                            .fillMaxSize()
                            .zIndex(index.toFloat())
                            .then(
                                if (isTopActive && !page.isOverlay) {
                                    Modifier.pointerInput(page.contentKey) {
                                        detectTapGestures { }
                                    }
                                } else {
                                    Modifier
                                },
                            )
                            .graphicsLayer {
                                val widthPx = if (hostWidthPx > 0f) hostWidthPx else size.width
                                when {
                                    page.isOverlay -> {
                                        translationX = 0f
                                        clip = false
                                    }
                                    isDriver && page.isCardExpand -> {
                                        translationX = 0f
                                        clip = false
                                    }
                                    isDriver -> {
                                        val p = page.progress.value
                                        translationX = (1f - p) * widthPx
                                        if (p < 0.999f && screenCornerRadius > 0.dp) {
                                            shape = slideShape
                                            clip = true
                                        } else {
                                            clip = false
                                        }
                                    }
                                    isBelowDriver && driver != null && !driverIsCardExpand -> {
                                        val topP = driver.progress.value
                                        translationX = if (topP < 0.999f) {
                                            -topP * widthPx / ROUTE_PARALLAX_DIVISOR
                                        } else {
                                            0f
                                        }
                                        clip = false
                                    }
                                    else -> {
                                        translationX = 0f
                                        clip = false
                                    }
                                }
                            }
                            .drawWithContent {
                                val covered = when {
                                    page.isOverlay -> false
                                    isFullyBehind -> true
                                    isBelowDriver && driver != null -> {
                                        driver.progress.value >= 0.999f &&
                                            (!driver.isCardExpand || driver.backdropProgress.value >= 0.999f)
                                    }
                                    else -> false
                                }
                                if (!covered) {
                                    drawContent()
                                }
                            }
                            .then(
                                if (isBelowDriver && driver != null) {
                                    if (driverIsCardExpand) {
                                        Modifier.featheredCardExpandBackdrop(
                                            active = {
                                                driver.progress.value < 0.999f || driver.backdropProgress.value < 0.999f
                                            },
                                            progress = { driver.backdropProgress.value },
                                            surfaceColor = backdropSurfaceColor,
                                            covered = isCoveredByDriver,
                                        )
                                    } else {
                                        Modifier.predictiveBackBackgroundScrim(
                                            active = { driver.progress.value < 0.999f },
                                            backProgress = { (1f - driver.progress.value).coerceIn(0f, 1f) },
                                            maxAlpha = PredictiveBackMotionDefaults.BACK_SCRIM_MAX_ALPHA,
                                            color = Color.Black,
                                        )
                                    }
                                } else {
                                    Modifier
                                },
                            )

                        Box(modifier = layerModifier) {
                            val pageBody: @Composable () -> Unit = {
                                if (layerDispatcherOwner != null) {
                                    CompositionLocalProvider(LocalNavigationEventDispatcherOwner provides layerDispatcherOwner) {
                                        decorated.Content()
                                    }
                                } else {
                                    decorated.Content()
                                }
                            }
                            if (page.expandOrigin != null) {
                                ExpandFrame(
                                    origin = page.expandOrigin,
                                    progress = { page.progress.value },
                                    fade = { page.fade.value },
                                    offset = { page.dragOffset.value },
                                    exiting = { page.exiting || page.previewing },
                                    content = pageBody,
                                )
                            } else {
                                pageBody()
                            }
                        }
                    }
                }
            }
        }
    }
}

private class BlurTierBuffer {
    var width: Int = 0
    var height: Int = 0

    fun reset(layer: GraphicsLayer) {
        width = 0
        height = 0
        if (!layer.isReleased) {
            layer.compositingStrategy = CompositingStrategy.Auto
            layer.renderEffect = null
        }
    }
}

private class FastBackdropCaptureState {
    var captured: Boolean = false
    val mid = BlurTierBuffer()
    val heavy = BlurTierBuffer()
    private var featherSize: Size = Size.Zero
    private var featherSurface: Color = Color.Unspecified
    private var featherEdgeX: Float = 0f
    private var featherEdgeY: Float = 0f
    private var topBrush: Brush? = null
    private var bottomBrush: Brush? = null
    private var leftBrush: Brush? = null
    private var rightBrush: Brush? = null

    fun reset(midLayer: GraphicsLayer, heavyLayer: GraphicsLayer) {
        captured = false
        mid.reset(midLayer)
        heavy.reset(heavyLayer)
    }

    fun drawEdgeFeathers(
        scope: DrawScope,
        drawSize: Size,
        surface: Color,
        edgeX: Float,
        edgeY: Float,
        alpha: Float,
    ) {
        if (alpha <= 0.005f || (edgeX <= 0f && edgeY <= 0f)) return
        if (topBrush == null ||
            featherSize != drawSize ||
            featherSurface != surface ||
            featherEdgeX != edgeX ||
            featherEdgeY != edgeY
        ) {
            featherSize = drawSize
            featherSurface = surface
            featherEdgeX = edgeX
            featherEdgeY = edgeY
            val pad = 2f
            topBrush = if (edgeY > 0f) {
                Brush.verticalGradient(
                    0.0f to surface,
                    0.35f to surface.copy(alpha = surface.alpha * 0.65f),
                    0.70f to surface.copy(alpha = surface.alpha * 0.22f),
                    1.0f to Color.Transparent,
                    startY = pad.coerceAtMost(edgeY * 0.5f),
                    endY = edgeY,
                )
            } else {
                null
            }
            bottomBrush = if (edgeY > 0f) {
                val startY = (drawSize.height - edgeY).coerceAtLeast(0f)
                val endY = (drawSize.height - pad).coerceAtLeast(startY + 1f)
                Brush.verticalGradient(
                    0.0f to Color.Transparent,
                    0.30f to surface.copy(alpha = surface.alpha * 0.22f),
                    0.65f to surface.copy(alpha = surface.alpha * 0.65f),
                    1.0f to surface,
                    startY = startY,
                    endY = endY,
                )
            } else {
                null
            }
            leftBrush = if (edgeX > 0f) {
                Brush.horizontalGradient(
                    0.0f to surface,
                    0.35f to surface.copy(alpha = surface.alpha * 0.65f),
                    0.70f to surface.copy(alpha = surface.alpha * 0.22f),
                    1.0f to Color.Transparent,
                    startX = pad.coerceAtMost(edgeX * 0.5f),
                    endX = edgeX,
                )
            } else {
                null
            }
            rightBrush = if (edgeX > 0f) {
                val startX = (drawSize.width - edgeX).coerceAtLeast(0f)
                val endX = (drawSize.width - pad).coerceAtLeast(startX + 1f)
                Brush.horizontalGradient(
                    0.0f to Color.Transparent,
                    0.30f to surface.copy(alpha = surface.alpha * 0.22f),
                    0.65f to surface.copy(alpha = surface.alpha * 0.65f),
                    1.0f to surface,
                    startX = startX,
                    endX = endX,
                )
            } else {
                null
            }
        }
        val bleed = 8f
        topBrush?.let {
            scope.drawRect(
                brush = it,
                topLeft = Offset(-bleed, -bleed),
                size = Size(drawSize.width + bleed * 2f, edgeY + bleed),
                alpha = alpha,
            )
        }
        bottomBrush?.let {
            val y = (drawSize.height - edgeY).coerceAtLeast(0f)
            scope.drawRect(
                brush = it,
                topLeft = Offset(-bleed, y),
                size = Size(drawSize.width + bleed * 2f, drawSize.height - y + bleed),
                alpha = alpha,
            )
        }
        leftBrush?.let {
            scope.drawRect(
                brush = it,
                topLeft = Offset(-bleed, -bleed),
                size = Size(edgeX + bleed, drawSize.height + bleed * 2f),
                alpha = alpha,
            )
        }
        rightBrush?.let {
            val x = (drawSize.width - edgeX).coerceAtLeast(0f)
            scope.drawRect(
                brush = it,
                topLeft = Offset(x, -bleed),
                size = Size(drawSize.width - x + bleed, drawSize.height + bleed * 2f),
                alpha = alpha,
            )
        }
    }
}

private fun ContentDrawScope.recordBlurTier(
    layer: GraphicsLayer,
    buffer: BlurTierBuffer,
    downscale: Float,
    effect: BlurEffect,
) {
    val scaledW = (size.width * downscale).roundToInt().coerceAtLeast(1)
    val scaledH = (size.height * downscale).roundToInt().coerceAtLeast(1)
    val sx = scaledW / size.width
    val sy = scaledH / size.height
    layer.setRectOutline(Offset.Zero, Size(scaledW.toFloat(), scaledH.toFloat()))
    layer.clip = true
    layer.compositingStrategy = CompositingStrategy.Offscreen
    layer.renderEffect = effect
    layer.record(size = IntSize(scaledW, scaledH)) {
        withTransform({ scale(scaleX = sx, scaleY = sy, pivot = Offset.Zero) }) {
            this@recordBlurTier.drawContent()
        }
    }
    buffer.width = scaledW
    buffer.height = scaledH
}

private fun DrawScope.drawBlurTier(
    layer: GraphicsLayer,
    buffer: BlurTierBuffer,
    alpha: Float,
) {
    if (buffer.width > 0 && buffer.height > 0 && !layer.isReleased) {
        layer.alpha = alpha
        val invX = size.width / buffer.width
        val invY = size.height / buffer.height
        withTransform({ scale(scaleX = invX, scaleY = invY, pivot = Offset.Zero) }) {
            drawLayer(layer)
        }
    }
}

/**
 * Matches Cobo COUI / BiliCO two-tier downscaled offscreen backdrop blur with 4-edge gradient
 * feathering so scaling the underlying page inward during card expand/collapse never reveals
 * hard rectangular edges or sharp 90° corners.
 */
@Composable
private fun Modifier.featheredCardExpandBackdrop(
    active: () -> Boolean,
    progress: () -> Float,
    surfaceColor: Color,
    covered: Boolean,
    style: CardExpandBackdropStyle = CardExpandTransitionDefaults.DefaultBackdropStyle,
): Modifier {
    val density = LocalDensity.current
    val maxBlurRadiusPx = with(density) { style.maxBlurRadius.toPx() }
    val useBlur = style.blurEnabled && isPredictiveBackBlurSupported() && maxBlurRadiusPx > 0f
    val midLayer = rememberGraphicsLayer()
    val heavyLayer = rememberGraphicsLayer()
    val midDownscale = 0.3f
    val heavyDownscale = 0.2f
    val midBlurRadiusPx = with(density) { 10.dp.toPx() }.coerceAtMost(maxBlurRadiusPx * 0.45f)
    val featherEdgeXPx = with(density) { 28.dp.toPx() }
    val featherEdgeYPx = with(density) { 38.dp.toPx() }
    val midEffect = remember(midBlurRadiusPx, useBlur) {
        if (useBlur && midBlurRadiusPx > 0f) {
            val r = (midBlurRadiusPx * midDownscale).coerceAtLeast(1f)
            BlurEffect(r, r, TileMode.Clamp)
        } else {
            null
        }
    }
    val heavyEffect = remember(maxBlurRadiusPx, useBlur) {
        if (useBlur) {
            val r = (maxBlurRadiusPx * heavyDownscale).coerceAtLeast(1f)
            BlurEffect(r, r, TileMode.Clamp)
        } else {
            null
        }
    }
    val captureState = remember { FastBackdropCaptureState() }
    SideEffect {
        if (covered && captureState.captured) {
            captureState.reset(midLayer, heavyLayer)
        }
    }

    return drawWithContent {
        if (!active()) {
            if (captureState.captured) {
                captureState.reset(midLayer, heavyLayer)
            }
            drawContent()
            return@drawWithContent
        }
        val p = progress().coerceIn(0f, 1f)
        if (!useBlur) {
            drawContent()
            val scrimAlpha = (style.fallbackScrimMaxAlpha * p).coerceIn(0f, 1f)
            if (scrimAlpha > 0.001f) {
                drawRect(style.fallbackScrimColor, alpha = style.fallbackScrimColor.alpha * scrimAlpha)
            }
            return@drawWithContent
        }

        val minScale = style.minScale.coerceIn(0.5f, 1f)
        val scale = 1f - (1f - minScale) * p
        val edgeX = minOf(featherEdgeXPx, size.width * 0.12f)
        val edgeY = minOf(featherEdgeYPx, size.height * 0.10f)
        val infiniteBackdropScale = minScale < 0.999f
        val layerReady = !midLayer.isReleased && !heavyLayer.isReleased &&
            size.width >= 4f && size.height >= 4f && heavyEffect != null
        val canBlur = p > 0.01f && layerReady

        if (canBlur) {
            val targetHeavyW = (size.width * heavyDownscale).roundToInt().coerceAtLeast(1)
            val targetHeavyH = (size.height * heavyDownscale).roundToInt().coerceAtLeast(1)
            if (!captureState.captured ||
                captureState.heavy.width != targetHeavyW ||
                captureState.heavy.height != targetHeavyH
            ) {
                if (midEffect != null) {
                    recordBlurTier(midLayer, captureState.mid, midDownscale, midEffect)
                } else {
                    captureState.mid.reset(midLayer)
                }
                recordBlurTier(heavyLayer, captureState.heavy, heavyDownscale, heavyEffect)
                captureState.captured = true
            }
        }

        if (infiniteBackdropScale && scale < 0.999f) {
            drawRect(surfaceColor)
        }

        withTransform({
            if (scale != 1f) scale(scaleX = scale, scaleY = scale, pivot = center)
        }) {
            if (!canBlur || !captureState.captured) {
                this@drawWithContent.drawContent()
            } else {
                val hasMidTier = captureState.mid.width > 0 && !midLayer.isReleased
                val midPivot = 0.25f
                if (hasMidTier) {
                    if (p < midPivot) {
                        this@drawWithContent.drawContent()
                        val midAlpha = (p / midPivot).coerceIn(0f, 1f)
                        if (midAlpha > 0.005f) {
                            drawBlurTier(midLayer, captureState.mid, midAlpha)
                        }
                    } else {
                        val heavyAlpha = ((p - midPivot) / (1f - midPivot)).coerceIn(0f, 1f)
                        if (heavyAlpha < 0.99f) {
                            drawBlurTier(midLayer, captureState.mid, 1f)
                        }
                        if (heavyAlpha > 0.005f) {
                            drawBlurTier(heavyLayer, captureState.heavy, heavyAlpha)
                        }
                    }
                } else {
                    if (p < 0.99f) this@drawWithContent.drawContent()
                    drawBlurTier(heavyLayer, captureState.heavy, p)
                }
            }
            if (infiniteBackdropScale && scale < 0.999f) {
                captureState.drawEdgeFeathers(
                    scope = this,
                    drawSize = size,
                    surface = surfaceColor,
                    edgeX = edgeX,
                    edgeY = edgeY,
                    alpha = (p / 0.12f).coerceIn(0f, 1f),
                )
            }
        }

        val scrimAlpha = (style.blurScrimMaxAlpha * p).coerceIn(0f, 1f)
        if (scrimAlpha > 0.001f) {
            drawRect(style.blurScrimColor, alpha = style.blurScrimColor.alpha * scrimAlpha)
        }
    }
}
