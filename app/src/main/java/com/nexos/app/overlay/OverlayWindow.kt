package com.nexos.app.overlay

import android.content.Context
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy

/**
 * OverlayWindow — hosts the Compose overlay UI inside a FrameLayout
 * that is added to WindowManager by OverlayService.
 */
class OverlayWindow private constructor(context: Context) : FrameLayout(context) {

    private val composeView = ComposeView(context).apply {
        // Dispose composition when the view is detached from the window
        setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
        layoutParams = LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT)
    }

    init {
        layoutParams = LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT)
        addView(composeView)
    }

    /**
     * Set the Compose content to display in the overlay.
     */
    fun setContent(content: @androidx.compose.runtime.Composable () -> Unit) {
        composeView.setContent {
            content()
        }
    }

    companion object {
        fun create(context: Context): OverlayWindow {
            return OverlayWindow(context)
        }
    }
}

/**
 * OverlayViewFactory — creates an OverlayWindow for use in AndroidView.
 */
class OverlayViewFactory(private val context: Context) : android.view.ViewFactory {
    override fun createView(): View {
        return OverlayWindow.create(context)
    }
}
