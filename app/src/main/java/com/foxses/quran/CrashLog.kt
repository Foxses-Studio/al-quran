package com.foxses.quran

import android.app.Activity
import android.app.Application
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import java.io.PrintWriter
import java.io.StringWriter

/**
 * The app's Application: keeps the last crash on the phone, so the next launch can
 * show it and the tester can copy it to us (testers have no adb or logcat).
 */
class App : Application() {
    override fun onCreate() {
        super.onCreate()
        CrashLog.install(this)
    }
}

object CrashLog {
    private const val PREFS = "crash"

    fun install(context: Context) {
        val app = context.applicationContext
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, error ->
            try {
                val sw = StringWriter()
                error.printStackTrace(PrintWriter(sw))
                val info = "Al Quran ${versionName(app)} · Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT}) · ${Build.MANUFACTURER} ${Build.MODEL}\n\n"
                // commit(), not apply(): the process is about to die.
                app.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
                    .putString("trace", (info + sw).take(12000)).commit()
            } catch (_: Throwable) {
            }
            previous?.uncaughtException(thread, error)
        }
    }

    private fun versionName(context: Context): String = try {
        context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "?"
    } catch (_: Throwable) { "?" }

    /** The saved crash, if the last run ended in one. */
    fun pending(context: Context): String? =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString("trace", null)

    private fun clear(context: Context) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().remove("trace").commit()

    /** A plain screen with the error, a copy button and a button to carry on. */
    fun show(activity: Activity, trace: String) {
        val dp = activity.resources.displayMetrics.density
        val pad = (20 * dp).toInt()
        val root = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(pad, pad * 2, pad, pad)
        }
        root.addView(TextView(activity).apply {
            text = "App বন্ধ হয়ে গিয়েছিল / The app closed unexpectedly"
            textSize = 18f
            setTextColor(Theme.FRAME_LINE)
        })
        root.addView(TextView(activity).apply {
            text = "নিচের লেখাটা কপি করে নির্মাতাকে পাঠান।\nCopy the text below and send it to the developer."
            textSize = 14f
            setPadding(0, pad / 2, 0, pad / 2)
        })
        val buttons = LinearLayout(activity).apply { gravity = Gravity.START }
        buttons.addView(Button(activity).apply {
            text = "Copy"
            setOnClickListener {
                val cm = activity.getSystemService(ClipboardManager::class.java)
                cm.setPrimaryClip(ClipData.newPlainText("Al Quran crash", trace))
                text = "Copied ✓"
            }
        })
        buttons.addView(Button(activity).apply {
            text = "Continue"
            setOnClickListener { clear(activity); activity.recreate() }
        })
        root.addView(buttons)
        root.addView(ScrollView(activity).apply {
            addView(TextView(activity).apply {
                text = trace
                textSize = 11f
                setTextIsSelectable(true)
                typeface = android.graphics.Typeface.MONOSPACE
            })
        }, LinearLayout.LayoutParams(-1, 0, 1f))
        activity.setContentView(root)
    }
}
