package com.somethingtv.launcher

import android.accessibilityservice.AccessibilityService
import android.content.ComponentName
import android.content.Intent
import android.os.SystemClock
import android.util.Log
import android.view.KeyEvent
import android.view.accessibility.AccessibilityEvent

/**
 * Sends the HOME button, and any return to the stock home screen, to Something TV.
 * Needed on Google TV, where the stock launcher must stay enabled (it shows Google
 * Assistant's voice results), and it is also the no-computer way to switch Home on
 * Android TV. Does nothing until the user turns it on in Accessibility settings.
 */
class HomeButtonService : AccessibilityService() {
    private var lastLaunch = 0L

    override fun onKeyEvent(event: KeyEvent): Boolean {
        // Xiaomi remote's YouTube button sends KEYCODE_BUTTON_3 (scanCode 425 on the remote);
        // previously handled by the disabled Google TV launcherx receiver. Map it to SmartTube.
        if (event.keyCode == KeyEvent.KEYCODE_BUTTON_3) {
            if (event.action == KeyEvent.ACTION_UP) {
                val opened = launchApp(this, "org.smarttube.stable")
                Log.i("SomethingTVKeys", "YouTube remote button -> SmartTube opened=$opened")
            }
            return true
        }
        if (event.keyCode == KeyEvent.KEYCODE_HOME) {
            if (event.action == KeyEvent.ACTION_UP) openSomethingHome()
            return true
        }
        return false
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent) {
        // Boot, BACK out of an app, or anything else landing on a stock home screen.
        if (event.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return
        val homeClass = STOCK_HOMES[event.packageName?.toString()] ?: return
        if (event.className?.toString() == homeClass) openSomethingHome()
    }

    override fun onInterrupt() = Unit

    private fun openSomethingHome() {
        val now = SystemClock.elapsedRealtime()
        if (now - lastLaunch < 800) return // one launch per press, never a loop
        lastLaunch = now
        startSafely(
            this,
            Intent(Intent.ACTION_MAIN)
                .addCategory(Intent.CATEGORY_HOME)
                .setComponent(ComponentName(this, MainActivity::class.java))
                .addFlags(Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED),
        )
    }

    companion object {
        /** Stock launcher package to its home screen activity. Keep in sync with home_button_service.xml. */
        val STOCK_HOMES = mapOf(
            "com.google.android.apps.tv.launcherx" to "com.google.android.apps.tv.launcherx.home.HomeActivity", // Google TV
            "com.google.android.tvlauncher" to "com.google.android.tvlauncher.MainActivity", // Android TV 8-12
            "com.google.android.leanbacklauncher" to "com.google.android.leanbacklauncher.MainActivity", // older Android TV
        )
    }
}
