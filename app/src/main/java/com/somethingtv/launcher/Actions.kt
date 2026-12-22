package com.somethingtv.launcher

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.Uri
import android.provider.Settings

/**
 * Hand-offs to the TV's own screens. Each tries TCL (BeyondTV2, Android TV 9)
 * first, then Xiaomi (MiTV-MOSR4, Google TV 11); a missing app just falls through.
 */
object TvActions {
    fun liveTv(c: Context) = launchApp(c, "com.tcl.tv") || launchApp(c, "com.mitv.livetv")
    fun media(c: Context) = launchApp(c, "com.tcl.ui_mediaCenter") || launchApp(c, "com.xiaomi.mitv.mediaexplorer")

    // Both source menus answer the standard Android TV "view inputs" action.
    fun inputs(c: Context) = startSafely(c, Intent("com.android.tv.action.VIEW_INPUTS"))

    fun settings(c: Context) = startSafely(c, Intent(Settings.ACTION_SETTINGS))

    fun network(c: Context) = startSafely(c, Intent(Settings.ACTION_WIFI_SETTINGS)) || settings(c)

    // Picture and sleep timer: TCL's own menu, or the picture page in Xiaomi's settings.
    fun tvMenu(c: Context) =
        startSafely(c, Intent().setComponent(ComponentName("com.tcl.settings", "com.tcl.settings.MainActivity"))) ||
            startSafely(c, Intent(Settings.ACTION_DISPLAY_SETTINGS)) ||
            settings(c)

    fun appInfo(c: Context, pkg: String) =
        startSafely(c, Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$pkg")))

    fun screensaver(c: Context) = startSafely(c, Intent(Settings.ACTION_DREAM_SETTINGS)) || settings(c)

    /** Starts the chosen screensaver now (SystemUI's "Start now" shortcut). */
    fun dreamNow(c: Context) =
        startSafely(c, Intent().setComponent(ComponentName("com.android.systemui", "com.android.systemui.Somnambulator")))

    /** A settings page by its Settings action, falling back to the main settings screen. */
    fun page(c: Context, action: String) = startSafely(c, Intent(action)) || settings(c)

    /**
     * Xiaomi's system TvService (uid system) exposes a binder call that writes Global settings.
     * It sets power_sleep_timer (milliseconds), and the TV's power service counts down in
     * REMIND_TIME (seconds), turning the TV off at zero. Same value Xiaomi's SleepTimerFragment sets.
     */
    fun setSleepTimer(c: Context, minutes: Int): Boolean {
        val app = c.applicationContext
        val intent = Intent().setComponent(ComponentName("mitv.service", "mitv.service.TvServer"))
        val connection = object : android.content.ServiceConnection {
            override fun onServiceConnected(name: ComponentName?, service: android.os.IBinder?) {
                if (service == null) {
                    runCatching { app.unbindService(this) }
                    return
                }
                var data: android.os.Parcel? = null
                var reply: android.os.Parcel? = null
                try {
                    data = android.os.Parcel.obtain()
                    reply = android.os.Parcel.obtain()
                    data.writeInterfaceToken("mitv.internal.ITvService")
                    data.writeString("power_sleep_timer")
                    data.writeInt(minutes * 60_000)
                    service.transact(6, data, reply, 0)
                    reply.readException()
                    val ok = reply.readInt() != 0
                    android.util.Log.i("SomethingTV", "setSleepTimer($minutes) -> $ok")
                } catch (t: Throwable) {
                    android.util.Log.w("SomethingTV", "setSleepTimer($minutes) failed", t)
                } finally {
                    reply?.recycle()
                    data?.recycle()
                    runCatching { app.unbindService(this) }
                }
            }

            override fun onServiceDisconnected(name: ComponentName?) {}
        }
        return runCatching { app.bindService(intent, connection, Context.BIND_AUTO_CREATE) }.getOrDefault(false)
    }

    /** Seconds left on the TV's running sleep timer, kept current by its power service. */
    fun sleepTimerRemaining(c: Context): Int = runCatching {
        Settings.Global.getInt(c.contentResolver, "REMIND_TIME", 0)
    }.getOrDefault(0)
}

fun sleepTimerText(seconds: Int): String =
    if (seconds > 0) String.format(java.util.Locale.US, "%d:%02d", seconds / 60, seconds % 60) else "Off"

fun isOnline(context: Context): Boolean {
    val cm = context.getSystemService(ConnectivityManager::class.java)
    @Suppress("DEPRECATION")
    return cm.activeNetworkInfo?.isConnected == true
}
