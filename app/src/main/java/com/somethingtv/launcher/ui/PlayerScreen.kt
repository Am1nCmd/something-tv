package com.somethingtv.launcher.ui

import android.media.AudioManager
import android.media.MediaPlayer
import android.widget.VideoView
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.viewinterop.AndroidView
import com.somethingtv.launcher.MediaItem
import com.somethingtv.launcher.MediaKind
import com.somethingtv.launcher.R
import com.somethingtv.launcher.TvActions
import com.somethingtv.launcher.decodeSampled
import com.somethingtv.launcher.resolution
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

private fun clock(ms: Long): String {
    val s = (ms / 1000).coerceAtLeast(0)
    return if (s >= 3600) "%d:%02d:%02d".format(s / 3600, s / 60 % 60, s % 60) else "%02d:%02d".format(s / 60, s % 60)
}

private const val SEEK_MS = 10_000

/**
 * Artboard 13 (Media player). Video and music play in a VideoView; photos show as a
 * slideshow with the same controls. Controls fade after 5 s; any key brings them back.
 */
@Composable
fun PlayerScreen(items: List<MediaItem>, startIndex: Int) {
    val c = LocalColors.current
    val context = LocalContext.current
    var index by remember { mutableIntStateOf(startIndex.coerceIn(0, (items.size - 1).coerceAtLeast(0))) }
    val item = items.getOrNull(index) ?: return
    val video = remember { mutableStateOf<VideoView?>(null) }
    var player by remember(item.uri) { mutableStateOf<MediaPlayer?>(null) }
    var playing by remember(item.uri) { mutableStateOf(true) }
    var position by remember(item.uri) { mutableLongStateOf(0L) }
    var duration by remember(item.uri) { mutableLongStateOf(item.durationMs) }
    var subtitle by remember(item.uri) { mutableStateOf<Int?>(null) }
    var visible by remember { mutableStateOf(true) }
    var touched by remember { mutableLongStateOf(System.currentTimeMillis()) }
    val audio = remember { context.getSystemService(AudioManager::class.java) }
    var volume by remember { mutableIntStateOf(audio.getStreamVolume(AudioManager.STREAM_MUSIC)) }
    val playButton = remember { FocusRequester() }

    fun step(delta: Int) {
        if (items.isEmpty()) return
        index = (index + delta).mod(items.size)
    }
    fun togglePlay() {
        val v = video.value
        if (item.kind == MediaKind.PHOTO) playing = !playing
        else if (v != null) {
            if (v.isPlaying) v.pause() else v.start()
            playing = v.isPlaying
        }
    }
    fun seek(delta: Int) {
        val v = video.value ?: return
        v.seekTo((v.currentPosition + delta).coerceIn(0, v.duration.coerceAtLeast(0)))
        position = v.currentPosition.toLong()
    }
    val subtitleTracks = player?.let { mp ->
        runCatching { mp.trackInfo.indices.filter { mp.trackInfo[it].trackType == MediaPlayer.TrackInfo.MEDIA_TRACK_TYPE_SUBTITLE } }.getOrNull()
    }.orEmpty()

    LaunchedEffect(item.uri) {
        while (true) {
            video.value?.let { v ->
                if (item.kind != MediaKind.PHOTO) {
                    position = v.currentPosition.toLong()
                    if (v.duration > 0) duration = v.duration.toLong()
                }
            }
            volume = audio.getStreamVolume(AudioManager.STREAM_MUSIC)
            delay(500)
        }
    }
    LaunchedEffect(touched, playing) {
        delay(5_000)
        if (playing) visible = false
    }
    // Slideshow: a new photo every 6 s while "playing".
    if (item.kind == MediaKind.PHOTO) LaunchedEffect(item.uri, playing) {
        if (!playing) return@LaunchedEffect
        delay(6_000)
        step(+1)
    }
    LaunchedEffect(Unit) { playButton.focusAfterLayout() }

    DesignCanvas {
        Box(
            Modifier
                .fillMaxSize()
                .background(c.ink)
                .onPreviewKeyEvent {
                    if (it.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                    touched = System.currentTimeMillis()
                    when {
                        it.key == Key.MediaPlayPause || it.key == Key.MediaPlay || it.key == Key.MediaPause -> { togglePlay(); true }
                        it.key == Key.MediaFastForward -> { seek(+SEEK_MS); true }
                        it.key == Key.MediaRewind -> { seek(-SEEK_MS); true }
                        it.key == Key.MediaNext -> { step(+1); true }
                        it.key == Key.MediaPrevious -> { step(-1); true }
                        it.key == Key.Back -> false
                        // The first press only wakes the controls.
                        !visible -> { visible = true; true }
                        else -> false
                    }
                }
        ) {
            if (item.kind == MediaKind.PHOTO) {
                val photo by produceState<ImageBitmap?>(null, item.uri) {
                    value = withContext(Dispatchers.IO) { runCatching { decodeSampled(item.path, 1920)?.asImageBitmap() }.getOrNull() }
                }
                photo?.let { Image(it, null, Modifier.fillMaxSize(), contentScale = ContentScale.Fit) }
            } else {
                if (item.kind == MediaKind.MUSIC) MountainArt(Modifier.fillMaxSize())
                AndroidView(
                    factory = { ctx -> VideoView(ctx).apply { keepScreenOn = true; video.value = this } },
                    modifier = Modifier.fillMaxSize().alpha(if (item.kind == MediaKind.MUSIC) 0f else 1f),
                    update = { v ->
                        if (v.tag != item.uri) {
                            v.tag = item.uri
                            v.setOnPreparedListener { mp ->
                                player = mp
                                duration = mp.duration.toLong()
                                v.start()
                                playing = true
                            }
                            v.setOnCompletionListener { if (items.size > 1) step(+1) else { playing = false; visible = true } }
                            v.setOnErrorListener { _, _, _ -> playing = false; visible = true; true }
                            v.setVideoURI(item.uri)
                        }
                    },
                    onRelease = { it.stopPlayback() },
                )
            }

            Box(Modifier.fillMaxSize().alpha(if (visible) 1f else 0f)) {
                Box(Modifier.at(80, 57, 250, 42).clip(CircleShape).background(c.surface))
                DText("LOCAL MEDIA", 205, 84, 20, c.paper, weight = FontWeight.Medium, anchor = Anchor.Center)

                Box(Modifier.at(0, 708, 1920, 372).background(c.ink))
                DText(item.title.let { if (it.length > 40) it.take(39) + "…" else it }, 80, 791, 56, c.paper, font = Doto)
                val meta = when (item.kind) {
                    MediaKind.PHOTO -> "Photo  /  ${index + 1} of ${items.size}"
                    else -> listOfNotNull(resolution(item.height), item.kind.label, if (subtitleTracks.isNotEmpty()) "Subtitles" else null).joinToString("  /  ")
                }
                DText(meta, 80, 837, 24, c.muted)

                if (item.kind != MediaKind.PHOTO) {
                    DText(clock(position), 80, 894, 26, c.paper, font = Doto)
                    DText(clock(duration), 1815, 894, 26, c.paper, font = Doto, anchor = Anchor.End)
                    SeekBar(position, duration) { seek(it) }
                }

                DIcon(R.drawable.ic_volume, 101, 980, 46, c.paper)
                DText("$volume", 144, 987, 27, c.paper, font = Doto)

                RoundButton(829, 980, 72, R.drawable.ic_back) { if (item.kind == MediaKind.PHOTO) step(-1) else seek(-SEEK_MS) }
                Focusable(Modifier.at(910, 930, 100, 100).focusRequester(playButton), onClick = { togglePlay() }) { focused ->
                    Box(Modifier.fillMaxSize().focusRing(focused).clip(CircleShape).background(c.paper))
                    DIcon(if (playing) R.drawable.ic_pause else R.drawable.ic_play, 50, 50, 56, c.ink)
                }
                RoundButton(1094, 980, 72, R.drawable.ic_next) { step(+1) }

                if (item.kind != MediaKind.PHOTO) {
                    val label = when {
                        subtitleTracks.isEmpty() -> "No subtitles"
                        subtitle == null -> "Subtitles off"
                        else -> "Subtitles ${subtitleTracks.indexOf(subtitle) + 1}"
                    }
                    Focusable(Modifier.at(1470, 945, 240, 70), onClick = {
                        val mp = player ?: return@Focusable
                        if (subtitleTracks.isEmpty()) return@Focusable
                        // Cycle: off -> track 1 -> track 2 ... -> off.
                        val next = subtitle?.let { subtitleTracks.getOrNull(subtitleTracks.indexOf(it) + 1) } ?: if (subtitle == null) subtitleTracks.first() else null
                        runCatching {
                            subtitle?.let { mp.deselectTrack(it) }
                            next?.let { mp.selectTrack(it) }
                        }
                        subtitle = next
                    }) { focused ->
                        Box(Modifier.fillMaxSize().clip(CircleShape).background(if (focused) c.paper else c.ink))
                        DIcon(R.drawable.ic_subtitles, 35, 35, 46, if (focused) c.ink else c.paper)
                        DText(label, 78, 43, 24, if (focused) c.ink else if (subtitleTracks.isEmpty()) c.muted else c.paper)
                    }
                }
                RoundButton(1805, 980, 72, R.drawable.ic_settings) { TvActions.tvMenu(context) }
            }
        }
    }
}

@Composable
private fun RoundButton(cx: Int, cy: Int, size: Int, icon: Int, onClick: () -> Unit) {
    val c = LocalColors.current
    Focusable(Modifier.at(cx - size / 2, cy - size / 2, size, size), onClick = onClick) { focused ->
        Box(Modifier.fillMaxSize().clip(CircleShape).background(if (focused) c.paper else c.ink))
        DIcon(icon, size / 2, size / 2, 46, if (focused) c.ink else c.paper)
    }
}

/** Focus the bar, then LEFT / RIGHT seek 10 s. */
@Composable
private fun SeekBar(position: Long, duration: Long, onSeek: (Int) -> Unit) {
    val c = LocalColors.current
    Focusable(
        Modifier.at(205, 866, 1505, 46).onPreviewKeyEvent {
            if (it.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
            when (it.key) {
                Key.DirectionLeft -> { onSeek(-SEEK_MS); true }
                Key.DirectionRight -> { onSeek(+SEEK_MS); true }
                else -> false
            }
        },
        onClick = {},
    ) { focused ->
        val w = 1505
        val filled = if (duration > 0) (w * position / duration).toInt().coerceIn(0, w) else 0
        Box(Modifier.at(0, 20, w, 6).clip(CircleShape).background(c.pill))
        Box(Modifier.at(0, 20, filled, 6).clip(CircleShape).background(c.paper))
        val knob = if (focused) 32 else 24
        Box(Modifier.at(filled - knob / 2, 23 - knob / 2, knob, knob).clip(CircleShape).background(c.signal))
    }
}
