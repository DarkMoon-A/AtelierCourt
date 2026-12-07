package com.atelier.court.ui.components.atlas

import android.animation.ValueAnimator
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.currentStateAsState
import com.atelier.court.ui.components.AnatomicalView
import com.atelier.court.ui.components.AtlasVectorFigure
import com.atelier.court.ui.components.MuscleHighlightSpec
import com.atelier.court.ui.theme.AtelierTheme

enum class AtlasStageMode { COMPACT, SHEET, FULL }

private var atlasStore: MuscleAtlasBitmapStore? = null

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MuscleAtlasStage(
    highlights: MuscleHighlightSpec,
    view: AtlasView,
    mode: AtlasStageMode,
    modifier: Modifier = Modifier,
    onOpen: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    val store = remember(context) {
        synchronized(MuscleAtlasBitmapStore::class.java) {
            atlasStore ?: run {
                val assets = runCatching { context.applicationContext?.assets }.getOrNull()
                MuscleAtlasBitmapStore(assets).also { if (assets != null) atlasStore = it }
            }
        }
    }
    val lifecycle by LocalLifecycleOwner.current.lifecycle.currentStateAsState()
    val showGlow = remember(lifecycle) { runCatching { ValueAnimator.areAnimatorsEnabled() }.getOrDefault(false) } &&
        lifecycle.isAtLeast(Lifecycle.State.RESUMED) && mode != AtlasStageMode.COMPACT && highlights.primary.isNotEmpty()
    val pulse = if (showGlow) {
        val transition = rememberInfiniteTransition(label = "肌群微光")
        transition.animateFloat(0.045f, 0.10f, infiniteRepeatable(tween(1_800), RepeatMode.Reverse), label = "微光强度")
    } else null

    var zoom by rememberSaveable(view, mode) { mutableFloatStateOf(1f) }
    var pan by remember(view, mode) { mutableStateOf(Offset.Zero) }
    var viewport by remember { mutableStateOf(IntSize.Zero) }
    val interactive = mode != AtlasStageMode.COMPACT && onOpen == null
    val transform = rememberTransformableState { scale, translation, _ ->
        val newZoom = (zoom * scale).coerceIn(1f, 1.8f)
        val maxX = viewport.width * (newZoom - 1f) / 2
        val maxY = viewport.height * (newZoom - 1f) / 2
        pan = Offset(
            (pan.x + translation.x).coerceIn(-maxX, maxX),
            (pan.y + translation.y).coerceIn(-maxY, maxY),
        )
        zoom = newZoom
    }
    val gesture = when {
        onOpen != null -> Modifier.clickable(role = Role.Button, onClickLabel = "打开肌群图谱", onClick = onOpen)
        interactive -> Modifier
            .transformable(transform, canPan = { zoom > 1f }, lockRotationOnZoomPan = true)
            .clickable(role = Role.Button, onClickLabel = if (zoom > 1f) "恢复原图" else "放大肌群图") {
                zoom = if (zoom > 1f) 1f else 1.8f
                pan = Offset.Zero
            }
        else -> Modifier
    }
    val height = when (mode) {
        AtlasStageMode.COMPACT -> 116.dp
        AtlasStageMode.SHEET -> 226.dp
        AtlasStageMode.FULL -> 322.dp
    }
    Box(
        modifier.fillMaxWidth().height(height).clip(AtelierTheme.shapes.card)
            .background(Brush.verticalGradient(listOf(Color(0xFF15161A), Color(0xFF090A0D))))
            .onSizeChanged { newSize ->
                viewport = newSize
                val maxX = newSize.width * (zoom - 1f) / 2
                val maxY = newSize.height * (zoom - 1f) / 2
                pan = Offset(pan.x.coerceIn(-maxX, maxX), pan.y.coerceIn(-maxY, maxY))
            }.then(gesture),
    ) {
        Row(
            Modifier.fillMaxSize().graphicsLayer {
                scaleX = zoom
                scaleY = zoom
                translationX = pan.x
                translationY = pan.y
            }.padding(horizontal = 10.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.Center,
        ) {
            for (side in view.sides) {
                key(side) {
                    AtlasPanel(store, side, highlights, mode == AtlasStageMode.FULL && zoom > 1.05f, pulse,
                        Modifier.weight(1f).fillMaxHeight())
                }
            }
        }
        if (interactive) {
            Text(if (zoom > 1f) "${"%.1f".format(java.util.Locale.ROOT, zoom)}×" else "1×",
                Modifier.align(Alignment.BottomEnd).padding(10.dp), color = Color.White,
                style = AtelierTheme.typography.label)
        }
    }
}

@Composable
private fun AtlasPanel(
    store: MuscleAtlasBitmapStore,
    side: AnatomicalView,
    highlights: MuscleHighlightSpec,
    highResolution: Boolean,
    pulse: State<Float>?,
    modifier: Modifier,
) {
    var frame by remember(store, side) { mutableStateOf<ImageBitmap?>(null) }
    var rendered by remember(store, side) { mutableStateOf<MuscleHighlightSpec?>(null) }
    val glow by produceState<ImageBitmap?>(null, store, side, highlights.primary, pulse != null) {
        value = null
        if (pulse != null) value = store.glow(side, highlights)
    }
    LaunchedEffect(store, side, highlights, highResolution) {
        val loaded = store.frame(side, highlights, highResolution)
        if (loaded != null || rendered != highlights) frame = loaded
        rendered = highlights
    }
    val opacity by animateFloatAsState(
        targetValue = if (rendered == null || rendered == highlights) 1f else 0.70f,
        animationSpec = tween(220), label = "肌群切换",
    )
    val title = if (side == AnatomicalView.ANTERIOR) "人体正面肌群" else "人体背面肌群"
    Box(modifier, contentAlignment = Alignment.Center) {
        val bitmap = frame
        if (bitmap != null) {
            if (highResolution) {
                Image(bitmap, title, Modifier.fillMaxSize().graphicsLayer { alpha = opacity },
                    contentScale = ContentScale.Fit)
            } else {
                Crossfade(bitmap, Modifier.fillMaxSize().graphicsLayer { alpha = opacity },
                    animationSpec = tween(220), label = title) { image ->
                    Image(image, title, Modifier.fillMaxSize(), contentScale = ContentScale.Fit)
                }
            }
            if (rendered == highlights && pulse != null) {
                glow?.let { mask ->
                    Image(mask, null, Modifier.fillMaxSize().graphicsLayer { alpha = pulse.value },
                        contentScale = ContentScale.Fit, colorFilter = ColorFilter.tint(Color(0xFFFF545B)))
                }
            }
        } else {
            BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                val width = minOf(maxWidth, maxHeight / 2)
                AtlasVectorFigure(side, highlights, Modifier.size(width, width * 2))
            }
        }
    }
}
