package com.atelier.court.ui.components

import android.graphics.Outline
import android.net.Uri
import android.view.View
import android.view.ViewOutlineProvider
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.currentStateAsState
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import com.atelier.court.R
import com.atelier.court.data.local.DemoPhase
import com.atelier.court.data.local.DemoPhaseSegment
import com.atelier.court.data.local.VideoChapter
import com.atelier.court.domain.VideoPhaseParser
import com.atelier.court.ui.theme.AtelierTheme
import java.math.BigDecimal
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.PlayerConstants
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.YouTubePlayer
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.listeners.AbstractYouTubePlayerListener
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.options.IFramePlayerOptions
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.views.YouTubePlayerView
import kotlinx.coroutines.delay

@Composable
internal fun YouTubeChapterDemo(
    videoId: String?, chapters: List<VideoChapter>, phases: List<DemoPhaseSegment>,
    initialChapter: Int?, title: String,
) {
    val markers = remember(chapters, phases) {
        val timedPhases = runCatching { VideoPhaseParser().phases(phases) }.getOrNull().orEmpty()
            .mapNotNull { entry ->
                entry.video?.let { YouTubeMarker(entry.phase.phase.label, it.startMs, it.endMs, entry.phase.cue) }
            }
        timedPhases.ifEmpty { chapters.map { YouTubeMarker(it.title, it.startSeconds * 1_000L, it.endSeconds?.times(1_000L)) } }
    }
    var loaded by remember(videoId) { mutableStateOf(false) }
    var failure by remember(videoId) { mutableStateOf(false) }
    var selected by rememberSaveable(videoId, initialChapter, markers) { mutableStateOf(initialChapter) }
    var request by remember(videoId) { mutableIntStateOf(0) }
    val chapter = selected?.let(markers::getOrNull)
    val owner = LocalLifecycleOwner.current
    DemoViewport {
        if (loaded && videoId != null && !failure) {
            key(videoId, owner) {
                YouTubeViewport(
                    videoId, chapter, request,
                    onFailure = {
                        failure = true
                        loaded = false
                    },
                )
            }
        } else {
            Column(
                Modifier.padding(horizontal = 12.dp), horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Icon(AtelierIcons.Play, null, tint = AtelierTheme.colors.ochre)
                Text(
                    if (failure) stringResource(R.string.gallery_youtube_error) else title,
                    style = AtelierTheme.typography.body, textAlign = TextAlign.Center,
                )
                AtelierPrimaryButton(
                    onClick = {
                        failure = false
                        request = 0
                        loaded = true
                    },
                    enabled = videoId != null,
                ) { Text(stringResource(if (failure) R.string.launch_retry else R.string.gallery_load_youtube)) }
            }
        }
    }
    markers.forEachIndexed { index, entry ->
        DemoChoice("${BigDecimal.valueOf(entry.startMs, 3).stripTrailingZeros().toPlainString()}s · ${entry.title}", index == selected, {
            selected = index
            if (loaded) request++
        }, Modifier.fillMaxWidth())
    }
    chapter?.cue?.takeIf(String::isNotBlank)?.let { Text(it, style = AtelierTheme.typography.body) }
    if (loaded && chapter != null) {
        TextButton({
            selected = null
            request++
        }) { Text("播放全片", color = AtelierTheme.colors.ink) }
    }
}

private data class YouTubeMarker(val title: String, val startMs: Long, val endMs: Long?, val cue: String = "") {
    val startSeconds: Float get() = startMs / 1_000f
}

@Composable
private fun YouTubeViewport(videoId: String, chapter: YouTubeMarker?, request: Int, onFailure: () -> Unit) {
    val context = LocalContext.current
    val owner = LocalLifecycleOwner.current
    val lifecycle by owner.lifecycle.currentStateAsState()
    val view = remember(context, videoId) {
        YouTubePlayerView(context).apply {
            enableAutomaticInitialization = false
            clipToMediaViewport()
        }
    }
    var player by remember(view) { mutableStateOf<YouTubePlayer?>(null) }
    var handledRequest by remember(view) { mutableIntStateOf(0) }
    val currentChapter by rememberUpdatedState(chapter)
    val fail by rememberUpdatedState(onFailure)
    AndroidView(factory = { view }, modifier = Modifier.fillMaxSize())
    DisposableEffect(view, owner) {
        var disposed = false
        fun release() {
            if (!disposed) {
                disposed = true
                view.release()
            }
        }
        val observer = LifecycleEventObserver { source, event ->
            if (event == Lifecycle.Event.ON_DESTROY) release()
            else if (!disposed) view.onStateChanged(source, event)
        }
        val listener = object : AbstractYouTubePlayerListener() {
            override fun onReady(youTubePlayer: YouTubePlayer) {
                if (!disposed) {
                    youTubePlayer.cueVideo(videoId, currentChapter?.startSeconds ?: 0f)
                    player = youTubePlayer
                }
            }

            override fun onCurrentSecond(youTubePlayer: YouTubePlayer, second: Float) {
                val segment = currentChapter ?: return
                val end = segment.endMs ?: return
                if (!disposed && end > segment.startMs && second >= end / 1_000f) {
                    youTubePlayer.seekTo(segment.startSeconds)
                }
            }

            override fun onStateChange(youTubePlayer: YouTubePlayer, state: PlayerConstants.PlayerState) {
                val segment = currentChapter ?: return
                if (!disposed && state == PlayerConstants.PlayerState.ENDED &&
                    owner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)
                ) {
                    youTubePlayer.loadVideo(videoId, segment.startSeconds)
                }
            }

            override fun onError(youTubePlayer: YouTubePlayer, error: PlayerConstants.PlayerError) {
                if (!disposed) fail()
            }
        }
        owner.lifecycle.addObserver(observer)
        try {
            view.initialize(listener, false, IFramePlayerOptions.Builder().controls(1).fullscreen(0).build())
        } catch (_: RuntimeException) {
            fail()
        }
        onDispose {
            owner.lifecycle.removeObserver(observer)
            release()
        }
    }
    LaunchedEffect(player) {
        if (player == null) {
            delay(12_000)
            fail()
        }
    }
    LaunchedEffect(player, request, lifecycle) {
        val readyPlayer = player
        if (readyPlayer != null && request != handledRequest && lifecycle.isAtLeast(Lifecycle.State.RESUMED)) {
            readyPlayer.loadVideo(videoId, currentChapter?.startSeconds ?: 0f)
            handledRequest = request
        }
    }
    if (player == null) {
        Box(Modifier.fillMaxSize().background(AtelierTheme.colors.stone), contentAlignment = Alignment.Center) {
            Text(stringResource(R.string.gallery_youtube_loading), style = AtelierTheme.typography.label)
        }
    }
}

@androidx.annotation.OptIn(UnstableApi::class)
@Composable
internal fun LocalVideoDemo(
    uri: Uri?,
    phases: List<DemoPhaseSegment>,
    onSelectVideo: (() -> Unit)?,
) {
    if (uri == null) {
        DemoViewport { Text("选择本地视频开始播放", style = AtelierTheme.typography.label) }
        if (onSelectVideo != null) {
            AtelierSecondaryButton(onSelectVideo) { Text(stringResource(R.string.gallery_open_video)) }
        }
        return
    }

    val colors = AtelierTheme.colors
    val context = LocalContext.current
    val owner = LocalLifecycleOwner.current
    val lifecycle by owner.lifecycle.currentStateAsState()
    val resumed = lifecycle.isAtLeast(Lifecycle.State.RESUMED)
    val player = remember(context, uri) { ExoPlayer.Builder(context).build() }
    var speed by rememberSaveable(uri.toString()) { mutableStateOf(PlaybackSpeed.NORMAL) }
    var playing by rememberSaveable(uri.toString()) { mutableStateOf(false) }
    var locked by rememberSaveable(uri.toString()) { mutableStateOf<DemoPhase?>(null) }
    var failure by remember(player) { mutableStateOf(false) }
    var attempt by remember(player) { mutableStateOf(0) }
    val parsed = remember(phases) { runCatching { VideoPhaseParser().phases(phases) } }
    val segments = parsed.getOrNull().orEmpty().filter { it.video != null }
    val slice = segments.firstOrNull { it.phase.phase == locked }?.video

    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_ENDED) playing = false
            }

            override fun onPlayerError(error: PlaybackException) {
                failure = true
                playing = false
            }
        }
        player.addListener(listener)
        onDispose {
            player.removeListener(listener)
            player.release()
        }
    }
    LaunchedEffect(player, slice, attempt) {
        failure = false
        val builder = MediaItem.Builder().setUri(uri)
        if (slice != null) {
            val range = MediaItem.ClippingConfiguration.Builder().setStartPositionMs(slice.startMs)
            slice.endMs?.let { range.setEndPositionMs(it) }
            builder.setClippingConfiguration(range.build())
        }
        player.repeatMode = if (slice?.canLoop == true) Player.REPEAT_MODE_ONE else Player.REPEAT_MODE_OFF
        player.setMediaItem(builder.build())
        player.prepare()
    }
    LaunchedEffect(player, speed) { player.setPlaybackSpeed(speed.multiplier) }
    LaunchedEffect(player, playing, resumed) { player.playWhenReady = playing && resumed }
    DemoViewport {
        key(player) {
            AndroidView(
                factory = { ctx ->
                    PlayerView(ctx).apply {
                        useController = false
                        setShutterBackgroundColor(colors.stone.toArgb())
                        clipToMediaViewport()
                        this.player = player
                    }
                },
                modifier = Modifier.fillMaxSize(),
                onRelease = { it.player = null },
                update = {},
            )
        }
        if (failure) {
            Column(
                Modifier.fillMaxSize().background(colors.stone).padding(12.dp),
                verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(stringResource(R.string.gallery_video_error), style = AtelierTheme.typography.body, textAlign = TextAlign.Center)
                TextButton({
                    attempt++
                    playing = true
                }) { Text(stringResource(R.string.launch_retry), color = colors.ink) }
            }
        }
    }
    if (segments.isNotEmpty()) {
        DemoPhaseTimeline(locked, locked, segments.map { it.phase.phase }) {
            locked = if (locked == it) null else it
            playing = true
        }
        Text(
            when {
                slice == null -> "全片 · 点选阶段进入 A–B 循环"
                slice.endMs != null -> "A–B 循环 · ${slice.startMs}–${slice.endMs} ms"
                else -> "从 ${slice.startMs} ms 播放至片尾"
            }, color = colors.secondaryInk, style = AtelierTheme.typography.label,
        )
        segments.firstOrNull { it.phase.phase == locked }?.phase?.cue?.takeIf(String::isNotBlank)?.let {
            Text(it, style = AtelierTheme.typography.body, color = colors.secondaryInk)
        }
    } else if (parsed.isFailure) {
        Text("阶段时间点无效，可播放全片。", color = colors.secondaryInk, style = AtelierTheme.typography.label)
    } else {
        Text("全片播放", color = colors.secondaryInk, style = AtelierTheme.typography.label)
    }
    PlaybackControls(playing, {
        if (!playing && player.playbackState == Player.STATE_ENDED) player.seekToDefaultPosition()
        playing = !playing
    }, speed) { speed = it }
    if (onSelectVideo != null) {
        AtelierSecondaryButton(onSelectVideo) { Text(stringResource(R.string.gallery_open_video)) }
    }
}

private fun View.clipToMediaViewport() {
    val radius = 12 * resources.displayMetrics.density
    outlineProvider = object : ViewOutlineProvider() {
        override fun getOutline(view: View, outline: Outline) {
            outline.setRoundRect(0, 0, view.width, view.height, radius)
        }
    }
    clipToOutline = true
}
