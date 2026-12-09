package com.foxses.quran

import android.app.Activity
import android.graphics.Color
import android.os.Build
import android.view.View
import android.view.WindowInsets
import android.view.WindowInsetsController
import kotlin.math.max

/**
 * Edge-to-edge drawing. Apps targeting Android 15+ (API 35, required by Google Play)
 * always draw behind the status and navigation bars, so the screen's root view is
 * padded by those bars, any display cutout, and the keyboard when it is open.
 *
 * Android 8–10 keep the classic layout (bars outside the app, adjustResize for the
 * keyboard), which already works, so nothing changes there.
 */
object Edge {
    fun apply(activity: Activity, root: View) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return
        val window = activity.window
        // Reading decorView creates the window's views if setContentView has not run yet;
        // without them insetsController throws (seen on a TECNO KN3, Android 15).
        window.decorView
        window.setDecorFitsSystemWindows(false)
        @Suppress("DEPRECATION")
        window.statusBarColor = Color.TRANSPARENT
        @Suppress("DEPRECATION")
        window.navigationBarColor = Color.TRANSPARENT
        // Dark icons on the paper-coloured bars.
        window.insetsController?.setSystemBarsAppearance(
            WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS or WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS,
            WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS or WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS,
        )
        // The root's own padding stays; the bars are added on top of it.
        val l = root.paddingLeft; val t = root.paddingTop; val r = root.paddingRight; val b = root.paddingBottom
        root.setOnApplyWindowInsetsListener { v, insets ->
            val bars = insets.getInsets(WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout())
            val ime = insets.getInsets(WindowInsets.Type.ime())
            v.setPadding(l + bars.left, t + bars.top, r + bars.right, b + max(bars.bottom, ime.bottom))
            insets
        }
        root.requestApplyInsets()
    }
}
