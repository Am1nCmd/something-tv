package com.somethingtv.launcher.ui

import android.content.Context
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import com.somethingtv.launcher.LauncherState
import com.somethingtv.launcher.R
import com.somethingtv.launcher.TvActions
import com.somethingtv.launcher.TvApp
import com.somethingtv.launcher.launchApp

/** A search hit: an installed app, or one of the TV's own menus. */
private sealed interface Hit {
    val label: String

    data class App(val app: TvApp) : Hit {
        override val label get() = app.label
    }

    data class Menu(override val label: String, val icon: Int, val open: (Context) -> Unit) : Hit
}

private val MENUS = listOf(
    Hit.Menu("Wi-Fi & network", R.drawable.ic_wifi) { TvActions.network(it) },
    Hit.Menu("Bluetooth & remotes", R.drawable.ic_bluetooth) { TvActions.page(it, Settings.ACTION_BLUETOOTH_SETTINGS) },
    Hit.Menu("Inputs / HDMI", R.drawable.ic_input) { TvActions.inputs(it) },
    Hit.Menu("Picture", R.drawable.ic_image) { TvActions.tvMenu(it) },
    Hit.Menu("Sound", R.drawable.ic_volume) { TvActions.page(it, Settings.ACTION_SOUND_SETTINGS) },
    Hit.Menu("Sleep timer", R.drawable.ic_moon) { TvActions.tvMenu(it) },
    Hit.Menu("Screen saver", R.drawable.ic_clock) { TvActions.screensaver(it) },
    Hit.Menu("Date & time", R.drawable.ic_clock) { TvActions.page(it, Settings.ACTION_DATE_SETTINGS) },
    Hit.Menu("Apps", R.drawable.ic_apps) { TvActions.page(it, Settings.ACTION_APPLICATION_SETTINGS) },
    Hit.Menu("Storage", R.drawable.ic_storage) { TvActions.page(it, Settings.ACTION_INTERNAL_STORAGE_SETTINGS) },
    Hit.Menu("About this TV", R.drawable.ic_info) { TvActions.page(it, Settings.ACTION_DEVICE_INFO_SETTINGS) },
    Hit.Menu("All settings", R.drawable.ic_settings) { TvActions.settings(it) },
)

private val KEYS = "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789.-_@".toList()

// Artboard 04 (Search).
@Composable
fun SearchScreen(state: LauncherState) {
    val c = LocalColors.current
    val context = LocalContext.current
    var query by rememberSaveable { mutableStateOf("") }
    val q = query.trim().lowercase()
    val hits: List<Hit> = if (q.isEmpty()) emptyList() else
        state.apps.filter { q in it.label.lowercase() }.map { Hit.App(it) } + MENUS.filter { q in it.label.lowercase() }
    val open = { hit: Hit ->
        when (hit) {
            is Hit.App -> launchApp(context, hit.app.packageName)
            is Hit.Menu -> hit.open(context)
        }
    }
    val firstKey = remember { FocusRequester() }
    LaunchedEffect(Unit) { firstKey.focusAfterLayout() }

    ScreenFrame("SEARCH", "Find an installed app, input or TV setting.") {
        val d = LocalDesign.current
        Box(Modifier.at(80, 282, 1760, 100).clip(CircleShape).background(c.surface))
        DIcon(R.drawable.ic_search, 133, 332, 46, c.paper)
        DText(query.lowercase(), 185, 345, 44, c.paper)
        // The red caret from the artboard, just after the text.
        Caret(query.lowercase())
        // Voice search needs Google Assistant, which the debloat turned off.
        Box(Modifier.at(1740, 297, 70, 70).clip(CircleShape).background(c.pill))
        DIcon(R.drawable.ic_mic, 1775, 332, 46, c.muted)

        DText("RESULTS", 80, 447, 24, c.muted, weight = FontWeight.Medium)
        if (q.isNotEmpty() && hits.isEmpty()) DText("Nothing matches \"$query\".", 80, 560, 26, c.muted)
        LazyRow(
            Modifier.at(72, 471, 904, 220),
            contentPadding = PaddingValues(d.dp(8)),
            horizontalArrangement = Arrangement.spacedBy(d.dp(28)),
        ) {
            items(hits, key = { it.label + (it as? Hit.App)?.app?.packageName }) { hit ->
                Focusable(Modifier.size(d.dp(380), d.dp(204)), onClick = { open(hit) }) { focused ->
                    Box(Modifier.fillMaxSize().focusRing(focused, cornerU = 40).clip(RoundedCornerShape(d.dp(40))).background(c.surface))
                    Box(Modifier.at(143, 25, 94, 94).clip(CircleShape).background(c.paper))
                    when (hit) {
                        is Hit.App -> AppGlyph(hit.app, 190, 72, 94, c.ink, state.originalIcons)
                        is Hit.Menu -> DIcon(hit.icon, 190, 72, 52, c.ink)
                    }
                    DText(hit.label, 190, 163, 24, c.paper, weight = FontWeight.Medium, anchor = Anchor.Center)
                }
            }
        }

        DText("Voice search is off", 1056, 456, 30, c.paper, weight = FontWeight.Medium)
        DText("Google Assistant was disabled to free memory.", 1056, 500, 25, c.muted)
        DText("Search scope: installed apps and device menus.", 1056, 541, 23, c.muted)

        for ((i, k) in KEYS.withIndex()) {
            Key(80 + 111 * (i % 10), 730 + 60 * (i / 10), k.toString(), if (i == 0) Modifier.focusRequester(firstKey) else Modifier) {
                if (query.length < 40) query += k
            }
        }
        WidePill(1250, 737, 240, "Space", null) { if (query.isNotEmpty() && !query.endsWith(' ')) query += ' ' }
        WidePill(1518, 737, 320, "Delete", R.drawable.ic_back) { query = query.dropLast(1) }
        WidePill(1250, 835, 588, "Done", R.drawable.ic_check) { hits.firstOrNull()?.let(open) }
    }
}

@Composable
private fun Caret(text: String) {
    val c = LocalColors.current
    val d = LocalDesign.current
    val measurer = rememberTextMeasurer()
    val widthPx = measurer.measure(text, TextStyle(fontFamily = Grotesk, fontSize = d.sp(44))).size.width
    val end = widthPx / d.px(1)
    Box(Modifier.at(185 + end + 4, 310, 3, 48).background(c.signal))
}

@Composable
private fun Key(x: Int, y: Int, label: String, modifier: Modifier, onClick: () -> Unit) {
    val c = LocalColors.current
    val d = LocalDesign.current
    Focusable(modifier.at(x, y, 96, 48), onClick = onClick) { focused ->
        Box(Modifier.fillMaxSize().clip(RoundedCornerShape(d.dp(12))).background(if (focused) c.paper else c.pill))
        DText(label, 48, 34, 26, if (focused) c.ink else c.paper, weight = FontWeight.Medium, anchor = Anchor.Center)
    }
}

@Composable
private fun WidePill(x: Int, y: Int, w: Int, label: String, icon: Int?, onClick: () -> Unit) {
    val c = LocalColors.current
    Focusable(Modifier.at(x, y, w, 72), onClick = onClick) { focused ->
        val fg = if (focused) c.ink else c.paper
        Box(Modifier.fillMaxSize().focusRing(focused).clip(CircleShape).background(if (focused) c.paper else c.pill))
        if (icon != null) DIcon(icon, 39, 36, 46, fg)
        DText(label, if (icon != null) w / 2 + 15 else w / 2, 45, 26, fg, weight = FontWeight.Medium, anchor = Anchor.Center)
    }
}
