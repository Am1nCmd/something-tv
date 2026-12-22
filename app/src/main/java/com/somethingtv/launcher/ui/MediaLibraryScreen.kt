package com.somethingtv.launcher.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.core.content.ContextCompat
import com.somethingtv.launcher.LauncherState
import com.somethingtv.launcher.MediaItem
import com.somethingtv.launcher.MediaKind
import com.somethingtv.launcher.R
import com.somethingtv.launcher.TvActions
import com.somethingtv.launcher.loadMedia
import com.somethingtv.launcher.thumbnail
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private val FILTERS = listOf<Pair<String, MediaKind?>>("All media" to null, "Videos" to MediaKind.VIDEO, "Photos" to MediaKind.PHOTO, "Music" to MediaKind.MUSIC)

/** The artboard's placeholder art: a moon over two hills. Used for music and missing previews. */
@Composable
fun MountainArt(modifier: Modifier) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        drawRect(Color(0xFF353A35))
        drawCircle(Color(0xFFC9C8BC), h * 0.14f, Offset(w * 0.73f, h * 0.32f))
        drawPath(Path().apply { moveTo(0f, h * 0.75f); lineTo(w * 0.24f, h * 0.4f); lineTo(w * 0.58f, h * 0.9f); lineTo(0f, h); close() }, Color(0xFF677065))
        drawPath(Path().apply { moveTo(w * 0.5f, h); lineTo(w * 0.8f, h * 0.53f); lineTo(w, h * 0.68f); lineTo(w, h); close() }, Color(0xFF677065))
        drawPath(Path().apply { moveTo(0f, h); lineTo(0f, h * 0.9f); lineTo(w * 0.42f, h * 0.65f); lineTo(w * 0.72f, h * 0.94f); lineTo(w, h * 0.78f); lineTo(w, h); close() }, Color(0xFF8A9080))
    }
}

// Artboard 12 (Media library): 562 x 300 cards on a 598 pitch, then two action rows.
@Composable
fun MediaLibraryScreen(state: LauncherState, onOpen: (List<MediaItem>, Int) -> Unit) {
    val c = LocalColors.current
    val context = LocalContext.current
    val needsMedia = Build.VERSION.SDK_INT >= 33
    val perms = if (needsMedia) arrayOf(
        Manifest.permission.READ_MEDIA_VIDEO,
        Manifest.permission.READ_MEDIA_AUDIO,
        Manifest.permission.READ_MEDIA_IMAGES,
    ) else arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
    fun granted(): Boolean =
        perms.all { ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED }
    var allowed by remember { mutableStateOf(granted()) }
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
        allowed = perms.all { result[it] == true }
    }
    LaunchedEffect(Unit) { if (!allowed) ask.launch(perms) }
    val media by produceState<List<MediaItem>?>(null, allowed) {
        value = if (allowed) withContext(Dispatchers.IO) { loadMedia(context) } else emptyList()
    }
    var filter by rememberSaveable { mutableIntStateOf(0) }
    val items = media.orEmpty().filter { FILTERS[filter].second.let { k -> k == null || it.kind == k } }
    val usb = media.orEmpty().any { it.removable }
    val first = remember { FocusRequester() }
    LaunchedEffect(media != null) { if (media != null) first.focusAfterLayout() }

    ScreenFrame("MEDIA LIBRARY", "Your files, on the big screen.") {
        val d = LocalDesign.current
        val chips = listOf(80 to 235, 339 to 160, 523 to 160, 707 to 160)
        for ((i, f) in FILTERS.withIndex()) {
            val (x, w) = chips[i]
            Focusable(Modifier.at(x, 280, w, 42), onClick = { filter = i }) { focused ->
                val on = filter == i || focused
                Box(Modifier.fillMaxSize().focusRing(focused, dot = false).clip(CircleShape).background(if (on) c.paper else c.pill))
                DText(f.first, w / 2, 27, 20, if (on) c.ink else c.paper, weight = FontWeight.Medium, anchor = Anchor.Center)
            }
        }
        DText("${items.size} ${if (items.size == 1) "item" else "items"}  /${if (usb) "USB connected" else "This TV, no USB drive"}", 1768, 312, 22, c.muted, anchor = Anchor.End)

        when {
            !allowed -> {
                DText("Allow access to your files to see videos, photos and music.", 80, 470, 30, c.paper, weight = FontWeight.Medium)
                SettingRow(80, 520, 850, R.drawable.ic_lock, "Allow access", modifier = Modifier.focusRequester(first)) {
                    ask.launch(perms)
                }
            }
            media != null && items.isEmpty() -> {
                DText("Nothing here yet.", 80, 470, 30, c.paper, weight = FontWeight.Medium)
                DText("Plug in a USB drive with videos, photos or music; it shows up here.", 80, 515, 26, c.muted)
            }
            else -> LazyRow(
                Modifier.at(72, 376, 1776, 450),
                contentPadding = PaddingValues(d.dp(8)),
                horizontalArrangement = Arrangement.spacedBy(d.dp(36)),
            ) {
                itemsIndexed(items, key = { _, it -> it.uri.toString() }) { i, item ->
                    MediaCard(item, if (i == 0) Modifier.focusRequester(first) else Modifier) {
                        // Next / autoplay stay within the same kind: video to video, photo to photo.
                        val sameKind = items.filter { it.kind == item.kind }
                        onOpen(sameKind, sameKind.indexOf(item))
                    }
                }
            }
        }

        SettingRow(80, 850, 850, R.drawable.ic_folder, "Browse folders", value = "TCL Media Center") { TvActions.media(context) }
        SettingRow(990, 850, 850, R.drawable.ic_usb, "Safely eject drive", value = if (usb) "Storage settings" else "No drive") {
            TvActions.page(context, Settings.ACTION_INTERNAL_STORAGE_SETTINGS)
        }
    }
}

@Composable
private fun MediaCard(item: MediaItem, modifier: Modifier, onClick: () -> Unit) {
    val c = LocalColors.current
    val d = LocalDesign.current
    val thumb by produceState<ImageBitmap?>(null, item.uri) {
        value = withContext(Dispatchers.IO) { thumbnail(item)?.asImageBitmap() }
    }
    Box(Modifier.size(d.dp(562), d.dp(434))) {
        Focusable(modifier.at(0, 0, 562, 300), onClick = onClick) { focused ->
            Box(Modifier.fillMaxSize().focusRing(focused, cornerU = 28).clip(RoundedCornerShape(d.dp(28)))) {
                val t = thumb
                if (t != null) Image(t, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                else MountainArt(Modifier.fillMaxSize())
            }
            Box(Modifier.at(237, 105, 88, 88).clip(CircleShape).background(c.paper))
            val glyph = when (item.kind) {
                MediaKind.PHOTO -> R.drawable.ic_image
                MediaKind.MUSIC -> R.drawable.ic_music
                MediaKind.VIDEO -> R.drawable.ic_play
            }
            DIcon(glyph, 281, 149, 46, c.ink)
        }
        DText(item.title.let { if (it.length > 24) it.take(23) + "…" else it }, 0, 368, 37, c.paper, weight = FontWeight.Medium)
        DText(item.meta, 0, 412, 24, c.muted)
    }
}
