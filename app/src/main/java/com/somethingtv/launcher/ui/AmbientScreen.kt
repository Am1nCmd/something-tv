package com.somethingtv.launcher.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import com.somethingtv.launcher.LauncherState
import com.somethingtv.launcher.nextPrayer
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

// Artboard 19 (Ambient clock), shown as the TV screensaver.
@Composable
fun AmbientScreen(state: LauncherState) {
    val c = LocalColors.current
    val now = rememberNow()
    DesignCanvas {
        Box(Modifier.fillMaxSize().background(c.ink)) {
            DText("SOMETHING (TV)", 80, 81, 28, c.muted, font = Doto)
            DText(now.format(DateTimeFormatter.ofPattern(if (state.use24h) "HH:mm" else "h:mm")), 160, 472, 195, c.paper, font = Doto)
            DText(now.format(DateTimeFormatter.ofPattern("EEEE / d MMMM", Locale.ENGLISH)).uppercase(), 171, 589, 37, c.muted, font = Doto)
            state.city?.let { city ->
                val cityNow = now.atZone(ZoneId.systemDefault()).withZoneSameInstant(ZoneOffset.ofHours(city.utcOffset)).toLocalDateTime()
                val next = nextPrayer(city, state.method, cityNow)
                Box(Modifier.at(172, 671, 624, 86).clip(CircleShape).background(c.surface))
                Box(Modifier.at(213, 708, 12, 12).clip(CircleShape).background(c.signal))
                DText("Next prayer  /  ${next.name} ${next.time.label(state.use24h)}", 252, 724, 28, c.paper)
            }
            AnalogClock(now, x = 1145, y = 225, size = 490)
            DText("Press any button to return", 80, 1000, 24, c.muted)
            DText("CLOCK / AMBIENT", 1500, 1000, 24, c.muted, font = Doto)
        }
    }
}
