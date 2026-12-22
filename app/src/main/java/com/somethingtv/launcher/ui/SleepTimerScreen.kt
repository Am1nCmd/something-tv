package com.somethingtv.launcher.ui

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import com.somethingtv.launcher.R
import com.somethingtv.launcher.TvActions
import com.somethingtv.launcher.sleepTimerText
import kotlinx.coroutines.delay

// Same choices as Xiaomi's own SleepTimerFragment (MiSleepTimerUtil.SLEEP_TIMER_ITEM_LIST).
private val SLEEP_OPTIONS = listOf(0, 10, 20, 30, 40, 50, 60, 90, 120)

@Composable
fun SleepTimerScreen(onDone: () -> Unit) {
    val c = LocalColors.current
    val context = LocalContext.current
    var remaining by remember { mutableIntStateOf(TvActions.sleepTimerRemaining(context)) }
    LaunchedEffect(Unit) {
        while (true) {
            remaining = TvActions.sleepTimerRemaining(context)
            delay(1_000)
        }
    }
    val selectedIndex = if (remaining <= 0) 0 else
        SLEEP_OPTIONS.indexOfFirst { it > 0 && it * 60 >= remaining }
            .let { if (it < 0) SLEEP_OPTIONS.lastIndex else it }
    val first = remember { FocusRequester() }
    LaunchedEffect(Unit) { first.focusAfterLayout() }

    ScreenFrame("SLEEP TIMER", "The TV turns off by itself when the timer runs out.") {
        val d = LocalDesign.current
        DText(
            if (remaining > 0) "Active: ${sleepTimerText(remaining)} left" else "No timer set",
            1840, 243, 26, if (remaining > 0) c.signal else c.muted,
            weight = FontWeight.Medium, anchor = Anchor.End,
        )
        for ((i, minutes) in SLEEP_OPTIONS.withIndex()) {
            val selected = i == selectedIndex
            Focusable(
                Modifier
                    .at(80 + 600 * (i % 3), 310 + 196 * (i / 3), 560, 170)
                    .then(if (selected) Modifier.focusRequester(first) else Modifier),
                onClick = {
                    if (TvActions.setSleepTimer(context, minutes)) onDone()
                    else Toast.makeText(context, "Could not reach TV sleep timer service", Toast.LENGTH_LONG).show()
                },
            ) { focused ->
                val fg = if (focused) c.ink else c.paper
                Box(
                    Modifier.fillMaxSize().focusRing(focused, cornerU = 40)
                        .clip(RoundedCornerShape(d.dp(40)))
                        .background(if (focused) c.paper else if (selected) c.signal else c.surface)
                )
                DText(if (minutes == 0) "Off" else minutes.toString(), 52, 110, 74, fg, font = Doto)
                DText(
                    if (minutes == 0) "No timer" else "MINUTES",
                    56, 143, 20, if (focused) c.onPaperMuted else c.muted, weight = FontWeight.Medium,
                )
                DIcon(R.drawable.ic_moon, 496, 86, 46, if (focused) c.ink else if (selected) c.paper else c.muted)
                if (selected) {
                    DText(
                        "ACTIVE", 508, 143, 18, if (focused) c.signal else c.paper,
                        weight = FontWeight.Medium, anchor = Anchor.End,
                    )
                }
            }
        }
    }
}
