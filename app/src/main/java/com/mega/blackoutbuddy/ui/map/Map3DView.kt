package com.mega.blackoutbuddy.ui.map

import android.annotation.SuppressLint
import android.graphics.Color as AndroidColor
import android.os.Handler
import android.os.Looper
import android.webkit.JavascriptInterface
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import androidx.webkit.WebViewAssetLoader
import com.mega.blackoutbuddy.data.Trust
import com.mega.blackoutbuddy.ui.UiState
import org.json.JSONArray
import org.json.JSONObject

/**
 * The 3D map (assets/map3d, three.js, all local) in a transparent WebView.
 * State goes in with window.bb.setState(json); taps come back through the "Android" bridge.
 * [onFail] fires if WebGL or the page fails, so the caller can show the 2D map instead.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun Map3DView(
    stateJson: String,
    recenterTick: Int,
    coverPercent: Int,
    onSelect: (String) -> Unit,
    onZone: (String) -> Unit,
    onFail: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val select by rememberUpdatedState(onSelect)
    val zone by rememberUpdatedState(onZone)
    val failed by rememberUpdatedState(onFail)
    var ready by remember { mutableStateOf(false) }
    var view by remember { mutableStateOf<WebView?>(null) }

    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            val main = Handler(Looper.getMainLooper())
            val loader = WebViewAssetLoader.Builder()
                .addPathHandler("/assets/", WebViewAssetLoader.AssetsPathHandler(ctx))
                .build()
            WebView(ctx).apply {
                setBackgroundColor(AndroidColor.BLACK)
                settings.javaScriptEnabled = true
                settings.allowFileAccess = false
                settings.allowContentAccess = false
                webViewClient = object : WebViewClient() {
                    override fun shouldInterceptRequest(v: WebView, r: WebResourceRequest): WebResourceResponse? =
                        loader.shouldInterceptRequest(r.url)

                    override fun onReceivedError(v: WebView, r: WebResourceRequest, e: WebResourceError) {
                        if (r.isForMainFrame) failed("page error ${e.errorCode}")
                    }

                    // Stay on the local page: never navigate anywhere else.
                    override fun shouldOverrideUrlLoading(v: WebView, r: WebResourceRequest) = true
                }
                webChromeClient = object : android.webkit.WebChromeClient() {
                    override fun onConsoleMessage(m: android.webkit.ConsoleMessage): Boolean {
                        android.util.Log.d("Map3D", "${m.messageLevel()} ${m.message()} @${m.sourceId()}:${m.lineNumber()}")
                        return true
                    }
                }
                addJavascriptInterface(object {
                    @JavascriptInterface fun onSelect(id: String) { main.post { select(id) } }
                    @JavascriptInterface fun onZone(id: String) { main.post { zone(id) } }
                    @JavascriptInterface fun onFail(why: String) { main.post { failed(why) } }
                    @JavascriptInterface fun onReady() { main.post { ready = true } }
                }, "Android")
                loadUrl("https://appassets.androidplatform.net/assets/map3d/index.html")
                view = this
            }
        },
    )

    LaunchedEffect(ready, stateJson) {
        if (ready) view?.evaluateJavascript("window.bb.setState(${JSONObject.quote(stateJson)})", null)
    }
    LaunchedEffect(ready, coverPercent) {
        if (ready) view?.evaluateJavascript("window.bb.cover($coverPercent)", null)
    }
    LaunchedEffect(recenterTick) {
        if (ready && recenterTick > 0) view?.evaluateJavascript("window.bb.recenter()", null)
    }
    DisposableEffect(Unit) { onDispose { view?.destroy() } }
}

internal enum class MapStatus(val label: String) {
    CRITICAL("Life-critical"), HELPER("Confirmed helper"), LEAD("Lead · not promised"),
    UNCLEAR("Unclear offer"), PENDING("Eva must confirm"), NEED("Needs help"), NONE("")
}

internal fun UiState.mapStatus(id: String): MapStatus {
    val requests = cards.filter { it.need.householdId == id }
    val offers = cards.filter { it.resource?.householdId == id }
    return when {
        requests.any { it.lifeCritical && !it.evaConfirmed } -> MapStatus.CRITICAL
        offers.any { !it.needsEva } -> MapStatus.HELPER
        offers.any { it.resource?.confirmed == false } -> MapStatus.LEAD
        offers.any { it.match.trust == Trust.UNCLEAR } -> MapStatus.UNCLEAR
        offers.isNotEmpty() -> MapStatus.PENDING
        requests.isNotEmpty() -> MapStatus.NEED
        else -> MapStatus.NONE
    }
}

/** Read-only view of the board for the map: zone power and a status per household. */
fun map3dState(state: UiState, reducedMotion: Boolean): String {
    val zones = JSONArray()
    state.ds.zones.forEach { z ->
        zones.put(JSONObject().put("zone", z.zone).put("streets", z.streets).put("on", z.hasPower))
    }
    val hs = JSONArray()
    state.ds.households.forEach { h ->
        val status = state.mapStatus(h.householdId).name.lowercase()
        hs.put(JSONObject().put("id", h.householdId).put("address", h.address).put("zone", h.zone).put("status", status))
    }
    return JSONObject().put("zones", zones).put("households", hs).put("reducedMotion", reducedMotion).toString()
}
