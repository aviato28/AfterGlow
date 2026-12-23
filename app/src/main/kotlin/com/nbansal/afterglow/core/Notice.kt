package com.nbansal.afterglow.core

import android.content.Context
import android.graphics.PixelFormat
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.Gravity
import android.view.WindowManager
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.nbansal.afterglow.panel.PanelOwner
import com.nbansal.afterglow.ui.Ag
import com.nbansal.afterglow.ui.NightSync
import com.nbansal.afterglow.ui.densityOf

/** A short on-screen message for a failure the owner should know about. Overlay (also over other apps) when allowed, else a toast. */
object Notice {
    private const val ShowMs = 6_000L
    private const val RepeatGapMs = 60_000L

    private val main by lazy { Handler(Looper.getMainLooper()) }
    private var view: ComposeView? = null
    private var owner: PanelOwner? = null
    private var lastText = ""
    private var lastAt = 0L
    private val remove = Runnable { hide() }

    /** Safe from any thread; the same text is not repeated within a minute. */
    fun show(context: Context, text: String) {
        val app = context.applicationContext
        runCatching { main.post { present(app, text) } }
    }

    private fun present(context: Context, text: String) {
        val now = System.currentTimeMillis()
        if (text == lastText && now - lastAt < RepeatGapMs) return
        lastText = text
        lastAt = now
        hide()
        if (!Settings.canDrawOverlays(context)) {
            runCatching { Toast.makeText(context, text, Toast.LENGTH_LONG).show() }
            return
        }
        try {
            val o = PanelOwner().also { it.start() }
            val v = ComposeView(context).apply {
                setViewTreeLifecycleOwner(o)
                setViewTreeSavedStateRegistryOwner(o)
                setViewTreeViewModelStoreOwner(o)
                setContent {
                    NightSync()
                    CompositionLocalProvider(densityOf(LocalContext.current)) {
                        val shape = RoundedCornerShape(36.dp)
                        Text(
                            text,
                            style = Ag.Label,
                            maxLines = 3,
                            modifier = Modifier.widthIn(max = 1100.dp).background(Color(0xF01C1614), shape).padding(horizontal = 40.dp, vertical = 24.dp),
                        )
                    }
                }
            }
            val params = WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE,
                PixelFormat.TRANSLUCENT,
            ).apply { gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL; y = 80 }
            context.getSystemService(WindowManager::class.java).addView(v, params)
            view = v
            owner = o
            main.postDelayed(remove, ShowMs)
        } catch (e: Exception) {
            CrashGuard.record(context, e)
            runCatching { Toast.makeText(context, text, Toast.LENGTH_LONG).show() }
        }
    }

    private fun hide() {
        main.removeCallbacks(remove)
        val v = view ?: return
        view = null
        runCatching { v.context.getSystemService(WindowManager::class.java).removeViewImmediate(v) }
        owner?.stop()
        owner = null
    }
}
