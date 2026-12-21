package com.naukrikit.core

import android.annotation.SuppressLint
import android.os.Handler
import android.os.Looper
import android.webkit.JavascriptInterface
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.webkit.WebViewAssetLoader
import java.util.concurrent.ConcurrentHashMap
import org.json.JSONObject

// Formulas in \( \), \[ \], $ $ or $$ $$. The same pattern as in formula-viewer.html.
private val MATH = Regex("\\\\\\[[\\s\\S]+?\\\\\\]|\\\\\\([\\s\\S]+?\\\\\\)|\\$\\$[\\s\\S]+?\\$\\$|\\$[^$\\n]+?\\$")

fun hasMath(text: String): Boolean = MATH.containsMatchIn(text)

/** Question, option and solution text. Plain text uses a normal Text; only text with a formula uses a web view. */
@Composable
fun RichText(text: String, modifier: Modifier = Modifier, size: Float = 17f, weight: Int = 400, color: Color = LocalNk.current.text) {
    if (hasMath(text)) RichWeb(text, "text", modifier, size, weight, color)
    else Text(text, modifier, color = color, fontSize = size.sp, lineHeight = (size * 1.6f).sp, fontWeight = FontWeight(weight))
}

/** A piece of a chapter note: Markdown with tables and formulas. */
@Composable
fun NoteMarkdown(md: String, modifier: Modifier = Modifier, size: Float = 16f, onMeasured: () -> Unit = {}) =
    RichWeb(md, "markdown", modifier, size, 400, LocalNk.current.text, onMeasured)

/** Heights already measured, so lists do not jump while scrolling back. */
private val heights = ConcurrentHashMap<String, Int>()

private fun css(c: Color): String {
    val v = c.toArgb()
    return "rgba(${(v shr 16) and 255},${(v shr 8) and 255},${v and 255},${c.alpha})"
}

private class HeightBridge(private val onHeight: (Int) -> Unit) {
    private val main = Handler(Looper.getMainLooper())
    @JavascriptInterface
    fun height(h: Int) { main.post { onHeight(h) } }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun RichWeb(content: String, mode: String, modifier: Modifier, size: Float, weight: Int, color: Color, onMeasured: () -> Unit = {}) {
    val nk = LocalNk.current
    val px = with(LocalDensity.current) { size.sp.toDp().value }
    val key = "$mode|$px|$weight|$content"
    var heightDp by remember(key) { mutableIntStateOf(heights[key] ?: 48) }
    var ready by remember { mutableStateOf(false) }
    val onHeight by rememberUpdatedState { h: Int -> if (h > 0) { heights[key] = h; heightDp = h; onMeasured() } }
    LaunchedEffect(key) { if (heights[key] != null) onMeasured() }
    val look = JSONObject()
        .put("text", css(color)).put("muted", css(nk.muted)).put("link", css(nk.mark)).put("line", css(nk.line)).put("soft", css(nk.inner))
        .put("size", "${px}px").put("weight", weight.toString())
    val script = "nkRender(${JSONObject.quote(content)},'$mode',$look)"

    Box(modifier.fillMaxWidth().height(heightDp.dp)) {
        AndroidView(
            modifier = Modifier.matchParentSize(),
            factory = { ctx ->
                val assets = WebViewAssetLoader.Builder().addPathHandler("/assets/", WebViewAssetLoader.AssetsPathHandler(ctx)).build()
                WebView(ctx).apply {
                    setBackgroundColor(android.graphics.Color.TRANSPARENT)
                    isVerticalScrollBarEnabled = false
                    isHorizontalScrollBarEnabled = false
                    settings.javaScriptEnabled = true
                    settings.allowFileAccess = false
                    settings.allowContentAccess = false
                    settings.textZoom = 100 // the size already follows the phone's font setting
                    addJavascriptInterface(HeightBridge { onHeight(it) }, "NkBridge")
                    webViewClient = object : WebViewClient() {
                        override fun shouldInterceptRequest(view: WebView, request: WebResourceRequest): WebResourceResponse? =
                            assets.shouldInterceptRequest(request.url)
                        override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean = true // no links out
                        override fun onPageFinished(view: WebView, url: String) { ready = true }
                    }
                    loadUrl("https://appassets.androidplatform.net/assets/formula-viewer.html")
                }
            },
            update = { web ->
                if (ready && web.tag != script) { web.tag = script; web.evaluateJavascript(script, null) }
            },
            onRelease = { it.destroy() },
        )
        // Keeps touches away from the web view, so the list scrolls and the answer option below it can be tapped.
        Box(Modifier.matchParentSize().pointerInput(Unit) {})
    }
}
