package com.somethingtv.launcher.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import com.somethingtv.launcher.Channel
import com.somethingtv.launcher.ChannelActions
import com.somethingtv.launcher.LauncherState
import com.somethingtv.launcher.Programme
import com.somethingtv.launcher.TvActions
import com.somethingtv.launcher.loadChannels
import com.somethingtv.launcher.loadProgrammes
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

// Timeline from artboard 11: 90 minutes across x 406..1840, so 1434 / 90 units per minute.
private const val GRID_X = 406
private const val GRID_W = 1434
private const val WINDOW_MIN = 90
private const val ROW_H = 104
private const val ROW_PITCH = 126

private fun xFor(ms: Long, startMs: Long): Float =
    GRID_X + (ms - startMs) / 60_000f * GRID_W / WINDOW_MIN

// Artboard 11 (Live TV guide).
@Composable
fun LiveTvScreen(state: LauncherState) {
    val c = LocalColors.current
    val context = LocalContext.current
    val now = rememberNow()
    var favoritesOnly by rememberSaveable { mutableStateOf(false) }
    // The window starts at the half hour before now and is fixed while the screen is open.
    val windowStart = remember {
        val t = LocalDateTime.now().withSecond(0).withNano(0)
        t.withMinute(if (t.minute >= 30) 30 else 0).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
    }
    val windowEnd = windowStart + WINDOW_MIN * 60_000L
    val guide by produceState<List<Pair<Channel, List<Programme>>>?>(null) {
        value = withContext(Dispatchers.IO) {
            loadChannels(context).map { it to loadProgrammes(context, it.id, windowStart, windowEnd) }
        }
    }
    val rows = guide.orEmpty().filter { !favoritesOnly || it.first.id in state.favoriteChannels }
    val first = remember { FocusRequester() }
    LaunchedEffect(guide != null) { if (guide != null) first.focusAfterLayout() }

    val subtitle = now.format(DateTimeFormatter.ofPattern("EEEE, d MMMM", Locale.ENGLISH)) + "  /  Programme guide"
    ScreenFrame("LIVE TV", subtitle) {
        val d = LocalDesign.current
        Chip(80, 240, "All channels", selected = !favoritesOnly, modifier = Modifier.focusRequester(first)) { favoritesOnly = false }
        Chip(344, 220, "Favorites", selected = favoritesOnly) { favoritesOnly = true }
        Chip(1555, 285, "Scan channels", selected = false) { ChannelActions.scan(context) }

        if (guide == null) return@ScreenFrame
        if (guide!!.isEmpty()) {
            EmptyGuide()
            return@ScreenFrame
        }

        for (i in 0 until 3) {
            val t = Instant.ofEpochMilli(windowStart + i * 30 * 60_000L).atZone(ZoneId.systemDefault())
            DText(t.format(DateTimeFormatter.ofPattern("HH:mm")), 424 + 474 * i, 379, 24, c.muted, font = Doto)
        }

        if (rows.isEmpty()) {
            DText("No favorite channels yet. Hold OK on a channel to add it.", 80, 470, 26, c.muted)
        }
        LazyColumn(
            Modifier.at(72, 408, 1776, 506),
            contentPadding = PaddingValues(d.dp(8)),
            verticalArrangement = Arrangement.spacedBy(d.dp(ROW_PITCH - ROW_H)),
        ) {
            items(rows, key = { it.first.id }) { (channel, programmes) ->
                GuideRow(state, channel, programmes, windowStart, windowEnd)
            }
        }

        // The NOW marker over the grid.
        val nowMs = System.currentTimeMillis()
        if (nowMs in windowStart until windowEnd) {
            val x = xFor(nowMs, windowStart)
            Box(Modifier.at(x - 1.5f, 390, 3, 515).background(c.signal))
            Box(Modifier.at(x - 45, 344, 90, 42).clip(CircleShape).background(c.signal))
            DText("NOW", x, 371, 20, c.paper, weight = FontWeight.Medium, anchor = Anchor.Center)
        }
        DText("Hold OK on a channel to add it to Favorites.", 80, 952, 20, c.muted)
    }
}

@Composable
private fun GuideRow(state: LauncherState, channel: Channel, programmes: List<Programme>, startMs: Long, endMs: Long) {
    val c = LocalColors.current
    val d = LocalDesign.current
    val context = LocalContext.current
    val favorite = channel.id in state.favoriteChannels
    // Rows start at artboard x 80 (the list sits at 72 with 8u padding for focus rings).
    Box(Modifier.fillMaxWidth().height(d.dp(ROW_H))) {
        Focusable(
            Modifier.at(0, 0, 302, ROW_H),
            onClick = { ChannelActions.watch(context, channel.id) },
            onLongClick = { state.toggleFavorite(channel.id) },
        ) { focused ->
            Box(Modifier.fillMaxSize().focusRing(focused, cornerU = 28).clip(RoundedCornerShape(d.dp(28))).background(if (focused) c.paper else c.surface))
            val fg = if (focused) c.ink else c.paper
            DText(channel.number.padStart(2, '0'), 24, 58, 27, fg, font = Doto)
            DText(channel.name.uppercase().take(9), 89, 58, 27, fg, font = Doto)
            if (favorite) Box(Modifier.at(274, 16, 12, 12).clip(CircleShape).background(c.signal))
        }
        // Programmes are clipped to the window; a channel without guide data gets one "live" block.
        val blocks = programmes.ifEmpty { listOf(Programme(channel.name.ifEmpty { "Live" }, startMs, endMs)) }
        for (p in blocks) {
            val x0 = maxOf(xFor(p.startMs, startMs), GRID_X.toFloat())
            val x1 = minOf(xFor(p.endMs, startMs), (GRID_X + GRID_W).toFloat()) - 24
            if (x1 - x0 < 60) continue
            val time = listOf(p.startMs, p.endMs).joinToString(" - ") {
                Instant.ofEpochMilli(it).atZone(ZoneId.systemDefault()).format(DateTimeFormatter.ofPattern("HH:mm"))
            }
            Focusable(Modifier.at(x0 - 80, 0, x1 - x0, ROW_H), onClick = { ChannelActions.watch(context, channel.id) }) { focused ->
                Box(Modifier.fillMaxSize().focusRing(focused, cornerU = 28).clip(RoundedCornerShape(d.dp(28))).background(if (focused) c.paper else c.surface))
                DText(p.title, 28, 53, 29, if (focused) c.ink else c.paper)
                if (programmes.isNotEmpty()) DText(time, 28, 86, 21, if (focused) c.onPaperMuted else c.muted, weight = FontWeight.Medium)
            }
        }
    }
}

@Composable
private fun EmptyGuide() {
    val c = LocalColors.current
    val d = LocalDesign.current
    val context = LocalContext.current
    Box(Modifier.at(80, 380, 1760, 520).clip(RoundedCornerShape(d.dp(40))).background(c.surface))
    DIcon(com.somethingtv.launcher.R.drawable.ic_tv, 160, 470, 80, c.paper)
    DText("NO CHANNELS YET", 120, 590, 58, c.paper, font = Doto)
    DText("This TV has no scanned channels in its guide. Scan for antenna channels,", 122, 650, 26, c.muted)
    DText("or open the TV app to watch antenna channels and inputs.", 122, 690, 26, c.muted)
    Chip(120, 300, "Scan channels", selected = false, y = 770, h = 72) { ChannelActions.scan(context) }
    Chip(444, 300, "Open TV app", selected = false, y = 770, h = 72) { TvActions.liveTv(context) }
}

@Composable
private fun Chip(x: Int, w: Int, label: String, selected: Boolean, modifier: Modifier = Modifier, y: Int = 282, h: Int = 42, onClick: () -> Unit) {
    val c = LocalColors.current
    Focusable(modifier.at(x, y, w, h), onClick = onClick) { focused ->
        Box(Modifier.fillMaxSize().focusRing(focused, dot = false).clip(CircleShape).background(if (selected || focused) c.paper else c.pill))
        DText(label, w / 2, h / 2 + if (h > 50) 9 else 7, if (h > 50) 26 else 20, if (selected || focused) c.ink else c.paper, weight = FontWeight.Medium, anchor = Anchor.Center)
    }
}
