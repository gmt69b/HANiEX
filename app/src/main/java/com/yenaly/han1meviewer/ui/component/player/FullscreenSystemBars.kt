package com.yenaly.han1meviewer.ui.component.player

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.os.Build
import android.view.ViewGroup
import android.view.ViewTreeObserver
import android.view.Window
import android.view.WindowManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat

private tailrec fun Context.hostActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.hostActivity()
    else -> null
}

/**
 * Hides the status and navigation bars while a fullscreen player is shown.
 *
 * Most sites show fullscreen inside a Compose Dialog, which has its own window, so hiding the bars
 * on the Activity window alone has no effect there.
 */
@Composable
fun FullscreenSystemBars(active: Boolean) {
    val view = LocalView.current
    DisposableEffect(view, active) {
        val dialogWindow = (view.parent as? DialogWindowProvider)?.window
        val window: Window? = dialogWindow ?: view.context.hostActivity()?.window
        if (!active || window == null) return@DisposableEffect onDispose {}

        dialogWindow?.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
        val oldCutoutMode =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) window.attributes.layoutInDisplayCutoutMode else 0
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            window.attributes = window.attributes.apply {
                layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }
        dialogWindow?.let { WindowCompat.setDecorFitsSystemWindows(it, false) }

        fun hide() {
            WindowCompat.getInsetsController(window, view).apply {
                systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                hide(WindowInsetsCompat.Type.systemBars())
            }
        }
        hide()
        val again = Runnable { hide() }
        view.post(again)
        // Bars come back after a menu, the file picker or switching apps; hide them again.
        val onFocus = ViewTreeObserver.OnWindowFocusChangeListener { focused -> if (focused) hide() }
        view.viewTreeObserver.addOnWindowFocusChangeListener(onFocus)

        onDispose {
            view.removeCallbacks(again)
            view.viewTreeObserver.removeOnWindowFocusChangeListener(onFocus)
            // A dialog window just goes away; the Activity window has to be put back.
            if (dialogWindow == null) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    window.attributes = window.attributes.apply { layoutInDisplayCutoutMode = oldCutoutMode }
                }
                WindowCompat.getInsetsController(window, view).show(WindowInsetsCompat.Type.systemBars())
            }
        }
    }
}
