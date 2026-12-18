package mihon.core.navigation

import android.os.Build
import android.os.SystemClock
import android.view.RoundedCorner
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.statusBars
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import io.github.suqi8.coui.kmp.squircle.SquircleShape
import io.github.suqi8.coui.kmp.squircle.isSquircleEnabled
import io.github.suqi8.coui.kmp.theme.COUITheme
import io.github.suqi8.coui.kmp.utils.calculateCardExpandCornerBlend
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private const val MAX_SNAPSHOT_DIMENSION_PX = 4096
private const val PENDING_ORIGIN_MAX_AGE_MS = 650L

// Cross-fade windows aligned with ColorOS 17 / c001apk seamless container expand.
private const val PAGE_FADE_LENGTH = 0.25f
private const val CARD_FADE_START = 0.10f
private const val CARD_FADE_END = 0.35f
private const val EXIT_CARD_START = 0.40f
private const val EXIT_CARD_END = 0.08f
private const val EXIT_HANDOVER_PROGRESS = 0.02f

/**
 * Live geometry and recorded hardware [GraphicsLayer] of a manga cover that a detail page expands
 * out of and collapses back into ("一镜到底").
 */
@Stable
class ExpandOrigin internal constructor(internal val layer: GraphicsLayer) {
    internal var cornerRadius: Dp = 10.dp
    internal var coordinates: LayoutCoordinates? = null
    internal var lastBounds: Rect? = null
    internal var armed by mutableStateOf(false)

    internal val isAvailable: Boolean
        get() = coordinates?.isAttached == true && !layer.isReleased

    internal val hasBounds: Boolean
        get() = isAvailable || lastBounds != null

    internal fun hasDrawableLayer(): Boolean {
        if (!isAvailable) return false
        val size = layer.size
        return size.width in 1..MAX_SNAPSHOT_DIMENSION_PX &&
            size.height in 1..MAX_SNAPSHOT_DIMENSION_PX
    }
}

@Stable
internal class ExpandOriginCoordinator(
    private val isOriginReferenced: (ExpandOrigin) -> Boolean,
    private val isOriginHidden: (ExpandOrigin) -> Boolean,
) {
    private var pendingOrigin: ExpandOrigin? = null
    private var pendingAtMs: Long = 0L

    fun armPending(origin: ExpandOrigin) {
        origin.armed = true
        pendingOrigin = origin
        pendingAtMs = SystemClock.uptimeMillis()
    }

    fun consumePending(): ExpandOrigin? {
        val candidate = pendingOrigin ?: return null
        pendingOrigin = null
        val age = SystemClock.uptimeMillis() - pendingAtMs
        if (age > PENDING_ORIGIN_MAX_AGE_MS || !candidate.hasBounds) return null
        return candidate
    }

    fun isReferenced(origin: ExpandOrigin): Boolean = isOriginReferenced(origin)

    fun isHidden(origin: ExpandOrigin): Boolean = isOriginHidden(origin)
}

internal val LocalExpandOriginCoordinator = staticCompositionLocalOf<ExpandOriginCoordinator?> { null }

/** Creates an [ExpandOrigin] whose corner radius matches the cover's clipped shape. */
@Composable
fun rememberExpandOrigin(cornerRadius: Dp = 10.dp): ExpandOrigin {
    val layer = rememberGraphicsLayer()
    val origin = remember(layer) {
        ExpandOrigin(layer).apply {
            this.cornerRadius = cornerRadius
        }
    }
    SideEffect {
        origin.cornerRadius = cornerRadius
    }
    return origin
}

/**
 * Tracks a cover composable's live layout bounds and records its [GraphicsLayer] on demand while
 * pressed or while a detail page is expanding from / collapsing back into it.
 */
@Composable
fun Modifier.expandOrigin(origin: ExpandOrigin): Modifier {
    val coordinator = LocalExpandOriginCoordinator.current
    val scope = rememberCoroutineScope()
    val disarmJob = remember(origin) { mutableStateOf<Job?>(null) }

    DisposableEffect(origin) {
        onDispose {
            disarmJob.value?.cancel()
            disarmJob.value = null
            origin.armed = false
            origin.coordinates = null
        }
    }

    return onPlaced {
        origin.coordinates = it
    }
        .pointerInput(origin, coordinator) {
            awaitEachGesture {
                awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                disarmJob.value?.cancel()
                coordinator?.armPending(origin) ?: run { origin.armed = true }
                try {
                    waitForUpOrCancellation(pass = PointerEventPass.Initial)
                } finally {
                    disarmJob.value = scope.launch {
                        delay(350)
                        origin.armed = false
                    }
                }
            }
        }
        .drawWithContent {
            val hasSize = size.width > 0f && size.height > 0f
            val referenced = origin.armed || coordinator?.isReferenced(origin) == true
            if (referenced && hasSize) {
                origin.layer.record { this@drawWithContent.drawContent() }
            }
            if (coordinator?.isHidden(origin) != true) {
                if (referenced && hasSize) drawLayer(origin.layer) else drawContent()
            }
        }
}

/**
 * Arms [origin] when an enclosing card or row (such as a title below a cover) receives a press,
 * ensuring the cover's live layer is recorded before the click navigates to the manga detail page.
 */
@Composable
fun Modifier.armExpandOrigin(origin: ExpandOrigin): Modifier {
    val coordinator = LocalExpandOriginCoordinator.current
    val scope = rememberCoroutineScope()
    val disarmJob = remember(origin) { mutableStateOf<Job?>(null) }

    DisposableEffect(origin) {
        onDispose {
            disarmJob.value?.cancel()
            disarmJob.value = null
        }
    }

    return pointerInput(origin, coordinator) {
        awaitEachGesture {
            awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            disarmJob.value?.cancel()
            coordinator?.armPending(origin) ?: run { origin.armed = true }
            try {
                waitForUpOrCancellation(pass = PointerEventPass.Initial)
            } finally {
                disarmJob.value = scope.launch {
                    delay(350)
                    origin.armed = false
                }
            }
        }
    }
}

internal fun canDrawCoverOverlay(
    widthPx: Float,
    heightPx: Float,
    hostWidthPx: Float,
): Boolean {
    if (!widthPx.isFinite() || !heightPx.isFinite() || !hostWidthPx.isFinite()) return false
    if (widthPx <= 0f || heightPx <= 0f || hostWidthPx <= 0f) return false
    val k = hostWidthPx / widthPx
    return k.isFinite() && k > 0f &&
        widthPx.roundToInt() > 0 && heightPx.roundToInt() > 0 &&
        (widthPx * k) <= MAX_SNAPSHOT_DIMENSION_PX &&
        (heightPx * k) <= MAX_SNAPSHOT_DIMENSION_PX
}

@Composable
internal fun rememberDisplayCornerRadius(): Dp {
    val context = LocalContext.current
    val density = LocalDensity.current
    return remember(context, density) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            runCatching {
                val radius = context.display
                    .getRoundedCorner(RoundedCorner.POSITION_TOP_LEFT)
                    ?.radius ?: 0
                with(density) { radius.toDp() }
            }.getOrDefault(0.dp)
        } else {
            0.dp
        }
    }
}

/**
 * Container-transform host ("一镜到底") that expands a fullscreen destination out of [origin]'s
 * cover bounds and shrinks it smoothly back into those live bounds on return / predictive back.
 */
@Composable
internal fun ExpandFrame(
    origin: ExpandOrigin?,
    progress: () -> Float,
    fade: () -> Float,
    offset: () -> Offset = { Offset.Zero },
    exiting: () -> Boolean = { false },
    content: @Composable () -> Unit,
) {
    val pageColor = COUITheme.colorScheme.surface
    val squircle = isSquircleEnabled()
    val statusBars = WindowInsets.statusBars
    val frame = remember { ExpandGeometry() }
    val screenCornerRadius = rememberDisplayCornerRadius()

    fun active(): ExpandOrigin? = origin?.takeIf { progress() < 0.999f && it.hasBounds }

    fun exitCardAlpha(source: ExpandOrigin, bounds: Rect, hostWidth: Float): Float? {
        val drawable = source.hasDrawableLayer() && canDrawCoverOverlay(bounds.width, bounds.height, hostWidth)
        return if (drawable) {
            ((EXIT_CARD_START - progress().coerceIn(0f, 1f)) / (EXIT_CARD_START - EXIT_CARD_END)).coerceIn(0f, 1f)
        } else {
            null
        }
    }

    fun computeCardAlpha(
        source: ExpandOrigin,
        bounds: Rect,
        hostWidth: Float,
        p: Float,
        f: Float,
        isExiting: Boolean,
    ): Float {
        val exitCard = if (isExiting) exitCardAlpha(source, bounds, hostWidth) else null
        val handover = if (isExiting && exitCard == null) {
            (p / EXIT_HANDOVER_PROGRESS).coerceIn(0f, 1f)
        } else {
            1f
        }
        return when {
            exitCard != null -> exitCard
            isExiting -> 1f - handover
            else -> 1f - ((f - CARD_FADE_START) / (CARD_FADE_END - CARD_FADE_START)).coerceIn(0f, 1f)
        }
    }

    fun computeContentAlpha(
        source: ExpandOrigin,
        bounds: Rect?,
        hostWidth: Float,
        p: Float,
        f: Float,
        isExiting: Boolean,
    ): Float {
        val exitCard = if (isExiting && bounds != null) {
            exitCardAlpha(source, bounds, hostWidth)
        } else {
            null
        }
        return when {
            exitCard != null -> 1f - exitCard
            isExiting -> (p / EXIT_HANDOVER_PROGRESS).coerceIn(0f, 1f)
            else -> (f / PAGE_FADE_LENGTH).coerceIn(0f, 1f)
        }
    }

    Box(
        Modifier
            .fillMaxSize()
            .onPlaced { frame.host = it }
            .graphicsLayer {
                val source = active()
                val bounds = source?.let { frame.bounds(it, freeze = !exiting()) }
                if (source == null || bounds == null) {
                    translationX = 0f
                    translationY = 0f
                    scaleX = 1f
                    scaleY = 1f
                    shape = RectangleShape
                    clip = false
                    return@graphicsLayer
                }
                val p = progress().coerceIn(0f, 1f)
                val dragOffset = offset()
                val left = lerp(bounds.left, 0f, p) + dragOffset.x
                val top = lerp(bounds.top, 0f, p) + dragOffset.y
                val width = lerp(bounds.width, size.width, p)
                val height = lerp(bounds.height, size.height, p)
                val scale = if (size.width > 0f) width / size.width else 0f
                if (!scale.isFinite() || scale <= 0f || !height.isFinite() || height <= 0f) {
                    translationX = 0f
                    translationY = 0f
                    scaleX = 1f
                    scaleY = 1f
                    shape = RectangleShape
                    clip = false
                    return@graphicsLayer
                }
                val radius = lerp(
                    source.cornerRadius.toPx(),
                    screenCornerRadius.toPx(),
                    calculateCardExpandCornerBlend(p),
                ) / scale
                val unscaledHeight = height / scale
                if (!radius.isFinite() || !unscaledHeight.isFinite() || unscaledHeight <= 0f) {
                    translationX = 0f
                    translationY = 0f
                    scaleX = 1f
                    scaleY = 1f
                    shape = RectangleShape
                    clip = false
                    return@graphicsLayer
                }
                transformOrigin = TransformOrigin(0f, 0f)
                translationX = left
                translationY = top
                scaleX = scale
                scaleY = scale
                shape = ExpandFrameShape(unscaledHeight, (radius / density).dp, squircle)
                clip = true
            }
            .drawWithContent {
                val source = active()
                val bounds = source?.let { frame.bounds(it, freeze = !exiting()) }
                if (source == null || bounds == null) {
                    drawContent()
                    return@drawWithContent
                }
                val p = progress().coerceIn(0f, 1f)
                val f = fade().coerceIn(0f, 1f)
                val isExiting = exiting()
                val exitCard = if (isExiting) exitCardAlpha(source, bounds, size.width) else null
                val hasCardVisual = source.hasDrawableLayer() && canDrawCoverOverlay(bounds.width, bounds.height, size.width)
                val contentAlpha = computeContentAlpha(source, bounds, size.width, p, f, isExiting)
                val handover = when {
                    isExiting && exitCard == null -> (p / EXIT_HANDOVER_PROGRESS).coerceIn(0f, 1f)
                    !isExiting && !hasCardVisual && contentAlpha <= 0f -> 0f
                    else -> 1f
                }
                if (handover > 0f) {
                    drawRect(color = pageColor, alpha = handover)
                }
                drawContent()
            },
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val source = active()
                    if (source == null) {
                        alpha = 1f
                        translationY = 0f
                    } else {
                        val bounds = frame.bounds(source, freeze = !exiting())
                        val p = progress().coerceIn(0f, 1f)
                        val f = fade().coerceIn(0f, 1f)
                        alpha = computeContentAlpha(source, bounds, size.width, p, f, exiting())
                        translationY = -statusBars.getTop(this) * (1f - p)
                    }
                },
        ) { content() }

        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val source = active()
                    val bounds = source?.let { frame.bounds(it, freeze = !exiting()) }
                    if (source == null || bounds == null) {
                        alpha = 0f
                        compositingStrategy = CompositingStrategy.Auto
                        return@graphicsLayer
                    }
                    val p = progress().coerceIn(0f, 1f)
                    val f = fade().coerceIn(0f, 1f)
                    val cardAlpha = computeCardAlpha(source, bounds, size.width, p, f, exiting())
                    val canDraw = cardAlpha > 0f && canDrawCoverOverlay(bounds.width, bounds.height, size.width)
                    alpha = if (canDraw) cardAlpha else 0f
                    compositingStrategy = if (alpha in 0.001f..0.999f) {
                        CompositingStrategy.Offscreen
                    } else {
                        CompositingStrategy.Auto
                    }
                }
                .drawWithContent {
                    val source = active() ?: return@drawWithContent
                    val bounds = frame.bounds(source, freeze = !exiting()) ?: return@drawWithContent
                    val p = progress().coerceIn(0f, 1f)
                    val f = fade().coerceIn(0f, 1f)
                    val cardAlpha = computeCardAlpha(source, bounds, size.width, p, f, exiting())
                    if (cardAlpha > 0f && source.hasDrawableLayer() && canDrawCoverOverlay(bounds.width, bounds.height, size.width)) {
                        val k = size.width / bounds.width
                        withTransform({ scale(k, k, pivot = Offset.Zero) }) {
                            drawLayer(source.layer)
                        }
                    }
                },
        )
    }
}

private class ExpandGeometry {
    var host: LayoutCoordinates? = null
    private var enterBounds: Rect? = null
    private var enterOrigin: ExpandOrigin? = null

    fun bounds(source: ExpandOrigin, freeze: Boolean): Rect? {
        if (freeze) {
            enterBounds?.takeIf { enterOrigin === source }?.let { return it }
        }
        val fallback = source.lastBounds
        val host = host?.takeIf { it.isAttached } ?: return fallback
        val element = source.coordinates?.takeIf { it.isAttached } ?: return fallback
        val rect = runCatching { host.localBoundingBoxOf(element, clipBounds = false) }
            .getOrNull()
            ?.takeIf { it.width.isFinite() && it.height.isFinite() && it.width > 0f && it.height > 0f }
            ?: return fallback
        source.lastBounds = rect
        if (freeze) {
            enterBounds = rect
            enterOrigin = source
        }
        return rect
    }
}

private class ExpandFrameShape(
    private val height: Float,
    private val cornerRadius: Dp,
    private val squircle: Boolean,
) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline =
        SquircleShape(cornerRadius, squircleEnabled = squircle)
            .createOutline(Size(size.width, height.coerceAtMost(size.height)), layoutDirection, density)
}
