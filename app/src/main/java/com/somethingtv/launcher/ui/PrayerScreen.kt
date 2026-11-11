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
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.font.FontWeight
import com.somethingtv.launcher.CITIES
import com.somethingtv.launcher.LauncherState
import com.somethingtv.launcher.Method
import com.somethingtv.launcher.R
import com.somethingtv.launcher.Widget
import com.somethingtv.launcher.nextPrayer
import java.time.ZoneId
import java.time.ZoneOffset

// Artboard 15 (Prayer widget setup).
@Composable
fun PrayerScreen(state: LauncherState, onCity: () -> Unit, onMethod: () -> Unit) {
    val c = LocalColors.current
    val d0 = remember { FocusRequester() }
    LaunchedEffect(Unit) { d0.focusAfterLayout() }
    val now = rememberNow()
    val city = state.city

    ScreenFrame("PRAYER TIMES", "Choose your location and calculation settings.") {
        val d = LocalDesign.current
        Box(Modifier.at(80, 292, 660, 600).clip(RoundedCornerShape(d.dp(40))).background(c.surface))
        DText("NEXT PRAYER", 120, 356, 27, c.muted, font = Doto)
        if (city != null) {
            val cityNow = now.atZone(ZoneId.systemDefault()).withZoneSameInstant(ZoneOffset.ofHours(city.utcOffset)).toLocalDateTime()
            val next = nextPrayer(city, state.method, cityNow)
            DText(next.name.uppercase(), 120, 451, 58, c.paper, font = Doto)
            DText(next.time.label(state.use24h), 118, 586, 112, c.paper, font = Doto)
            DText(if (next.tomorrow) "Tomorrow" else "Today", 122, 659, 26, c.muted)
        } else {
            DText("----", 120, 451, 58, c.paper, font = Doto)
            DText("--:--", 118, 586, 112, c.paper, font = Doto)
            DText("No city yet", 122, 659, 26, c.muted)
        }
        Box(Modifier.at(120, 763, 294, 42).clip(CircleShape).background(c.pill))
        DText((city?.name ?: "SET CITY").uppercase(), 267, 790, 20, c.paper, weight = FontWeight.Medium, anchor = Anchor.Center)

        SettingRow(800, 292, 1040, R.drawable.ic_globe, "Location", value = city?.name ?: "Set city", modifier = Modifier.focusRequester(d0), onClick = onCity)
        SettingRow(800, 401, 1040, R.drawable.ic_sliders, "Calculation method", value = state.method.label, onClick = onMethod)
        SettingRow(800, 510, 1040, R.drawable.ic_clock, "Time format", value = if (state.use24h) "24-hour" else "12-hour") { state.toggle24h() }
        SettingRow(800, 619, 1040, R.drawable.ic_home, "Show on Home", toggle = state.widget(Widget.PRAYER)) { state.toggle(Widget.PRAYER) }
        DText("Times are calculated on the TV for your city. Check them against your local mosque.", 800, 775, 23, c.muted)
    }
}

// City picker: 4 columns of pills, the chosen city in red.
@Composable
fun CityPickerScreen(state: LauncherState, onDone: () -> Unit) {
    val c = LocalColors.current
    val first = remember { FocusRequester() }
    val start = CITIES.indexOf(state.city).coerceAtLeast(0)
    LaunchedEffect(Unit) { first.focusAfterLayout() }

    ScreenFrame("LOCATION", "Pick the city closest to you.") {
        val d = LocalDesign.current
        LazyVerticalGrid(
            columns = GridCells.Fixed(4),
            modifier = Modifier.at(72, 284, 1776, 680),
            contentPadding = PaddingValues(d.dp(8)),
            horizontalArrangement = Arrangement.spacedBy(d.dp(24)),
            verticalArrangement = Arrangement.spacedBy(d.dp(20)),
        ) {
            items(CITIES, key = { it.name }) { city ->
                val selected = city == state.city
                Focusable(
                    Modifier.height(d.dp(72)).then(if (city == CITIES[start]) Modifier.focusRequester(first) else Modifier),
                    onClick = {
                        state.chooseCity(city)
                        onDone()
                    },
                ) { focused ->
                    Box(
                        Modifier.fillMaxSize().focusRing(focused).clip(CircleShape)
                            .background(if (focused) c.paper else if (selected) c.signal else c.surface)
                    )
                    DText(city.name, 211, 45, 26, if (focused) c.ink else c.paper, weight = FontWeight.Medium, anchor = Anchor.Center)
                }
            }
        }
    }
}

@Composable
fun MethodPickerScreen(state: LauncherState, onDone: () -> Unit) {
    val first = remember { FocusRequester() }
    LaunchedEffect(Unit) { first.focusAfterLayout() }
    ScreenFrame("METHOD", "Twilight angles used for Fajr and Isha.") {
        for ((i, m) in Method.entries.withIndex()) {
            val detail = if (m.ishaMinutes != null) "Fajr ${m.fajr}° / Isha +${m.ishaMinutes} min" else "Fajr ${m.fajr}° / Isha ${m.isha}°"
            SettingRow(
                80, 292 + 109 * i, 1760, if (m == state.method) R.drawable.ic_check else R.drawable.ic_clock, m.label,
                value = detail,
                modifier = if (m == state.method) Modifier.focusRequester(first) else Modifier,
            ) {
                state.chooseMethod(m)
                onDone()
            }
        }
    }
}
