package com.pebblentn.app.ui

import android.os.Build
import android.view.View
import android.view.Window
import androidx.core.view.WindowCompat

/**
 * How the app draws under the system bars (#153).
 *
 * - **Android 15 and later:** edge-to-edge, which the system enforces at targetSdk 35+. Every
 *   screen insets its content by `WindowInsets.safeDrawing`, and only the bar icons' light or dark
 *   appearance is set here, through the non-deprecated insets controller.
 * - **Android 12 to 14:** the system's own opaque bars, coloured by the theme (`colorPrimaryDark`,
 *   from the system's dynamic neutral palette, see `values/themes.xml`). `enableEdgeToEdge()` is
 *   deliberately not called. On these versions it needs `Window.setStatusBarColor`,
 *   `setNavigationBarColor` and the display-cutout mode, which Android 15 deprecated, and Play
 *   Console flags any reference to them ("uses deprecated APIs or parameters for edge-to-edge").
 *   Without the call, R8 drops `androidx.activity`'s `EdgeToEdge*` classes from the release.
 */
object SystemBars {

    /** True where the app draws behind the system bars. */
    fun drawsEdgeToEdge(sdk: Int = Build.VERSION.SDK_INT): Boolean = sdk >= Build.VERSION_CODES.VANILLA_ICE_CREAM

    /**
     * Dark bar icons on a light app, light ones on a dark app. On Android 12 to 14 the navigation
     * bar stays the theme's black, so only the status bar icons follow the theme there.
     */
    fun applyAppearance(window: Window, view: View, darkTheme: Boolean, sdk: Int = Build.VERSION.SDK_INT) {
        val controller = WindowCompat.getInsetsController(window, view)
        controller.isAppearanceLightStatusBars = !darkTheme
        if (drawsEdgeToEdge(sdk)) controller.isAppearanceLightNavigationBars = !darkTheme
    }
}
