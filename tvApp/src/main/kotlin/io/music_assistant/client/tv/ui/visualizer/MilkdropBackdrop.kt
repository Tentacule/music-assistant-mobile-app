package io.music_assistant.client.tv.ui.visualizer

import android.annotation.SuppressLint
import android.os.Handler
import android.os.Looper
import android.view.View
import android.view.ViewGroup
import android.webkit.JavascriptInterface
import android.webkit.WebView
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import co.touchlab.kermit.Logger
import io.music_assistant.client.tv.audio.VisualizerTap
import android.graphics.Color as AndroidColor

/**
 * The MilkDrop visualization: butterchurn (assets/milkdrop) in a WebView, fed with the samples
 * heard now. [next] changes the preset; the presets also change on their own every 30 s.
 */
@Stable
class MilkdropController {
    /** The preset the remote moved to last, to show its name; null before the first press. */
    var presetName by mutableStateOf<String?>(null)
        internal set

    /** No WebView, or one without WebGL 2: the screen says so instead of a black screen. */
    var unsupported by mutableStateOf(false)
        internal set

    internal var webView: WebView? = null

    fun next() {
        webView?.evaluateJavascript("window.milkdrop && window.milkdrop.next()", null)
    }
}

/**
 * The full-screen MilkDrop layer. The tap must be active while it shows (see
 * [rememberAudioFrames]); the page asks for the samples once per drawn frame.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun MilkdropBackdrop(tap: VisualizerTap, controller: MilkdropController, modifier: Modifier = Modifier) {
    val bridge = remember(tap, controller) { MilkdropBridge(tap, controller) }
    AndroidView(
        modifier = modifier,
        factory = { context ->
            runCatching {
                WebView(context).apply {
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT,
                    )
                    // The remote stays with Now playing, which never gives the focus away.
                    isFocusable = false
                    isFocusableInTouchMode = false
                    importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
                    setBackgroundColor(AndroidColor.BLACK)
                    settings.javaScriptEnabled = true
                    settings.mediaPlaybackRequiresUserGesture = true
                    settings.allowContentAccess = false
                    addJavascriptInterface(bridge, BRIDGE_NAME)
                    loadUrl(PAGE_URL)
                    controller.webView = this
                }
            }.getOrElse { error ->
                // A TV without a WebView (or with a broken one) throws on construction.
                Logger.withTag("Milkdrop").w(error) { "No WebView" }
                controller.unsupported = true
                View(context)
            }
        },
        onRelease = { view ->
            (view as? WebView)?.let {
                if (controller.webView === it) {
                    controller.webView = null
                    // A new page starts on a preset of its own.
                    controller.presetName = null
                }
                it.removeJavascriptInterface(BRIDGE_NAME)
                it.destroy()
            }
        },
    )
}

/** What the page calls; [audio] runs on the WebView's bridge thread, once per drawn frame. */
private class MilkdropBridge(private val tap: VisualizerTap, private val controller: MilkdropController) {
    private val samples = FloatArray(SAMPLES)
    private val chars = CharArray(SAMPLES)
    private val main = Handler(Looper.getMainLooper())

    /** The samples heard now as byte codes, 128 being silence, as butterchurn's time-domain data. */
    @JavascriptInterface
    fun audio(): String {
        if (!tap.snapshot(samples)) samples.fill(0f)
        for (i in 0 until SAMPLES) {
            chars[i] = (samples[i] * BYTE_HALF + BYTE_HALF).toInt().coerceIn(0, BYTE_MAX).toChar()
        }
        return String(chars)
    }

    @JavascriptInterface
    fun onPreset(name: String) {
        main.post { controller.presetName = name }
    }

    @JavascriptInterface
    fun onUnsupported() {
        main.post { controller.unsupported = true }
    }

    private companion object {
        const val SAMPLES = 1024
        const val BYTE_HALF = 128f
        const val BYTE_MAX = 255
    }
}

private const val BRIDGE_NAME = "MilkdropBridge"
private const val PAGE_URL = "file:///android_asset/milkdrop/index.html"
