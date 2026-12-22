package com.somethingtv.launcher.ui

import android.bluetooth.BluetoothAdapter
import android.content.Context
import android.media.AudioManager
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import com.somethingtv.launcher.R
import com.somethingtv.launcher.TvActions
import com.somethingtv.launcher.isOnline
import com.somethingtv.launcher.sleepTimerText
import kotlinx.coroutines.delay

private class TileInfo(val icon: Int, val title: String, val value: String, val onClick: () -> Unit)

private fun bluetoothOn(): Boolean =
    runCatching { @Suppress("DEPRECATION") BluetoothAdapter.getDefaultAdapter()?.isEnabled == true }.getOrDefault(false)

private fun castReady(context: Context): Boolean =
    runCatching { context.packageManager.getApplicationInfo("com.google.android.apps.mediashell", 0).enabled }.getOrDefault(false)

// Artboard 06 (Quick settings): 420 x 202 tiles on a 448 / 234 grid, then volume and "All settings".
@Composable
fun QuickSettingsScreen(onSleepTimer: () -> Unit) {
    val context = LocalContext.current
    val audio = remember { context.getSystemService(AudioManager::class.java) }
    val max = remember { audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1) }
    var volume by remember { mutableIntStateOf(audio.getStreamVolume(AudioManager.STREAM_MUSIC)) }
    var online by remember { mutableStateOf(isOnline(context)) }
    var bluetooth by remember { mutableStateOf(bluetoothOn()) }
    var sleepLeft by remember { mutableIntStateOf(TvActions.sleepTimerRemaining(context)) }
    // The remote's own volume keys change the level too, so keep re-reading it.
    LaunchedEffect(Unit) {
        while (true) {
            delay(1_000)
            volume = audio.getStreamVolume(AudioManager.STREAM_MUSIC)
            online = isOnline(context)
            bluetooth = bluetoothOn()
            sleepLeft = TvActions.sleepTimerRemaining(context)
        }
    }
    val first = remember { FocusRequester() }
    LaunchedEffect(Unit) { first.focusAfterLayout() }

    val tiles = listOf(
        TileInfo(R.drawable.ic_wifi, "Wi-Fi", if (online) "Connected" else "Offline") { TvActions.network(context) },
        // Opens settings rather than toggling: turning Bluetooth off would drop the TCL remote.
        TileInfo(R.drawable.ic_bluetooth, "Bluetooth", if (bluetooth) "On" else "Off") { TvActions.page(context, Settings.ACTION_BLUETOOTH_SETTINGS) },
        TileInfo(R.drawable.ic_input, "Input", "HDMI / TV / AV") { TvActions.inputs(context) },
        TileInfo(R.drawable.ic_cast, "Cast", if (castReady(context)) "Ready" else "Off") { TvActions.page(context, "android.settings.CAST_SETTINGS") },
        TileInfo(R.drawable.ic_image, "Picture", "TV menu") { TvActions.tvMenu(context) },
        TileInfo(R.drawable.ic_volume, "Sound", "Settings") { TvActions.page(context, Settings.ACTION_SOUND_SETTINGS) },
        TileInfo(R.drawable.ic_moon, "Sleep timer", if (sleepLeft > 0) sleepTimerText(sleepLeft) else "Off") { onSleepTimer() },
    )

    ScreenFrame("QUICK SETTINGS", "The controls you reach for most.") {
        for ((i, tile) in tiles.withIndex()) {
            Tile(80 + 448 * (i % 4), 298 + 234 * (i / 4), tile, if (i == 0) Modifier.focusRequester(first) else Modifier)
        }
        VolumeCard(volume, max) { v ->
            audio.setStreamVolume(AudioManager.STREAM_MUSIC, v, 0)
            volume = audio.getStreamVolume(AudioManager.STREAM_MUSIC)
        }
        AllSettingsPill { TvActions.settings(context) }
    }
}

@Composable
private fun Tile(x: Int, y: Int, tile: TileInfo, modifier: Modifier) {
    val c = LocalColors.current
    val d = LocalDesign.current
    Focusable(modifier.at(x, y, 420, 202), onClick = tile.onClick) { focused ->
        Box(Modifier.fillMaxSize().focusRing(focused, cornerU = 40).clip(RoundedCornerShape(d.dp(40))).background(if (focused) c.paper else c.surface))
        DIcon(tile.icon, 57, 52, 60, if (focused) c.ink else c.paper)
        DText(tile.title, 28, 130, 30, if (focused) c.ink else c.paper, weight = FontWeight.Medium)
        DText(tile.value, 28, 171, 24, if (focused) c.onPaperMuted else c.muted)
    }
}

/** OK starts adjusting; LEFT / RIGHT change the level by 2; OK or BACK stops. */
@Composable
private fun VolumeCard(volume: Int, max: Int, onSet: (Int) -> Unit) {
    val c = LocalColors.current
    val d = LocalDesign.current
    var adjusting by remember { mutableStateOf(false) }
    var swallowUp by remember { mutableStateOf(false) }
    val step = (max / 50).coerceAtLeast(1)
    Focusable(
        Modifier
            .at(80, 797, 1100, 122)
            .onPreviewKeyEvent {
                if (it.type == KeyEventType.KeyUp && swallowUp) {
                    swallowUp = false
                    return@onPreviewKeyEvent true
                }
                if (!adjusting || it.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                when (it.key) {
                    Key.DirectionLeft -> onSet((volume - step).coerceAtLeast(0))
                    Key.DirectionRight -> onSet((volume + step).coerceAtMost(max))
                    Key.DirectionCenter, Key.Enter, Key.Back -> {
                        adjusting = false
                        swallowUp = true
                    }
                    // UP / DOWN still leave the card.
                    else -> return@onPreviewKeyEvent false
                }
                true
            },
        onClick = { adjusting = true },
    ) { focused ->
        if (!focused && adjusting) LaunchedEffect(Unit) { adjusting = false }
        Box(Modifier.fillMaxSize().focusRing(focused, cornerU = 40, dot = !adjusting).clip(RoundedCornerShape(d.dp(40))).background(c.surface))
        DIcon(R.drawable.ic_volume, 55, 59, 60, c.paper)
        DText(if (adjusting) "Volume  /  LEFT RIGHT to change, OK to finish" else "Volume", 100, 42, 24, if (adjusting) c.signal else c.muted)
        val track = 797
        val filled = track * volume / max
        Box(Modifier.at(100, 74, track, 6).clip(CircleShape).background(c.pill))
        Box(Modifier.at(100, 74, filled, 6).clip(CircleShape).background(c.paper))
        val knob = if (adjusting) 28 else 20
        Box(Modifier.at(100 + filled - knob / 2, 77 - knob / 2, knob, knob).clip(CircleShape).background(c.signal))
        DText("$volume", 963, 68, 40, c.paper, font = Doto)
    }
}

@Composable
private fun AllSettingsPill(onClick: () -> Unit) {
    val c = LocalColors.current
    Focusable(Modifier.at(1250, 820, 590, 72), onClick = onClick) { focused ->
        val fg = if (focused) c.ink else c.paper
        Box(Modifier.fillMaxSize().focusRing(focused).clip(CircleShape).background(if (focused) c.paper else c.pill))
        DIcon(R.drawable.ic_settings, 39, 36, 46, fg)
        DText("All settings", 310, 45, 26, fg, weight = FontWeight.Medium, anchor = Anchor.Center)
    }
}
