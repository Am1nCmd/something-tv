package com.somethingtv.launcher.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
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
import androidx.compose.ui.text.font.FontWeight
import com.somethingtv.launcher.AppKind
import com.somethingtv.launcher.LauncherState
import com.somethingtv.launcher.launchApp

private val FILTERS = listOf<Pair<String, AppKind?>>("All" to null, "Video" to AppKind.VIDEO, "Music" to AppKind.MUSIC, "Utilities" to AppKind.UTILITY)

// Artboard 02 (All apps): 270 x 172 tiles, 6 per row, 28u / 23u gaps.
@Composable
fun AllAppsScreen(state: LauncherState, onOptions: (String) -> Unit) {
    val c = LocalColors.current
    val context = LocalContext.current
    var filter by rememberSaveable { mutableStateOf(0) }
    val apps = FILTERS[filter].second.let { kind -> if (kind == null) state.apps else state.apps.filter { it.kind == kind } }
    val first = remember { FocusRequester() }
    LaunchedEffect(state.appsLoaded) { if (state.apps.isNotEmpty()) first.focusAfterLayout() }

    ScreenFrame("ALL APPS", "Everything you watch, listen to and open.") {
        val chipX = listOf(80 to 120, 220 to 140, 380 to 140, 540 to 160)
        for ((i, f) in FILTERS.withIndex()) {
            val (x, w) = chipX[i]
            val selected = filter == i
            Focusable(Modifier.at(x, 280, w, 42), onClick = { filter = i }) { focused ->
                Box(Modifier.fillMaxSize().focusRing(focused, dot = false).clip(CircleShape).background(if (selected || focused) c.paper else c.pill))
                DText(f.first, w / 2, 27, 20, if (selected || focused) c.ink else c.paper, weight = FontWeight.Medium, anchor = Anchor.Center)
            }
        }
        DText("${apps.size} apps  /  Hold OK for options", 1727, 312, 22, c.muted, anchor = Anchor.End)
        AppGrid(apps.map { it.packageName }, state, first, onOpen = { launchApp(context, it) }, onOptions = onOptions)
    }
}

@Composable
private fun AppGrid(
    packages: List<String>,
    state: LauncherState,
    first: FocusRequester,
    onOpen: (String) -> Unit,
    onOptions: (String) -> Unit,
) {
    val c = LocalColors.current
    val d = LocalDesign.current
    // The grid is 8u larger on every side so focus rings are not clipped.
    LazyVerticalGrid(
        columns = GridCells.Fixed(6),
        modifier = Modifier.at(72, 357, 1776, 586),
        contentPadding = PaddingValues(d.dp(8)),
        horizontalArrangement = Arrangement.spacedBy(d.dp(28)),
        verticalArrangement = Arrangement.spacedBy(d.dp(23)),
    ) {
        items(packages, key = { it }) { pkg ->
            val app = state.app(pkg) ?: return@items
            Focusable(
                Modifier
                    .height(d.dp(172))
                    .then(if (pkg == packages.first()) Modifier.focusRequester(first) else Modifier),
                onClick = { onOpen(pkg) },
                onLongClick = { onOptions(pkg) },
            ) { focused ->
                Box(Modifier.fillMaxSize().focusRing(focused, cornerU = 28).clip(RoundedCornerShape(d.dp(28))).background(c.surface))
                Box(Modifier.at(88, 25, 94, 94).clip(CircleShape).background(c.paper))
                AppGlyph(app, 135, 72, 94, c.ink, state.originalIcons)
                DText(app.label, 135, 163, 24, c.paper, weight = FontWeight.Medium, anchor = Anchor.Center)
            }
        }
    }
}
