package com.example.player

import android.annotation.SuppressLint
import android.os.Handler
import android.os.Looper
import android.view.View
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.util.AppLogger
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Invisible 2dp x 2dp (alpha 0.01f) Official YouTube IFrame Player API audio bridge.
 * Lazily mounts its WebView ONLY when YouTube fallback playback is actually requested,
 * avoiding unnecessary Chromium GPU/rendernode initialization and RAM usage on startup.
 */
class HiddenYoutubeAudioBridge {

    interface Listener {
        fun onYoutubeStateChanged(isPlaying: Boolean, isBuffering: Boolean, isEnded: Boolean)
        fun onYoutubeProgress(positionMs: Long, durationMs: Long)
        fun onYoutubeError(errorCode: Int)
    }

    private val mainHandler = Handler(Looper.getMainLooper())
    private var webView: WebView? = null
    private var isPlayerReady = false
    private val pendingScripts = mutableListOf<String>()
    private var listener: Listener? = null

    private val _isActivated = MutableStateFlow(false)
    val isActivated: StateFlow<Boolean> = _isActivated.asStateFlow()

    fun setListener(l: Listener?) {
        listener = l
    }

    internal fun attachWebView(view: WebView) {
        webView = view
        isPlayerReady = false
    }

    internal fun detachWebView(view: WebView) {
        if (webView === view) {
            runCatching { view.evaluateJavascript("window.trubbleDispose && window.trubbleDispose();", null) }
            mainHandler.removeCallbacksAndMessages(null)
            webView = null
            isPlayerReady = false
            pendingScripts.clear()
        }
    }

    private fun runJs(script: String, replacePendingLoad: Boolean = false) {
        mainHandler.post {
            val wv = webView
            if (wv == null || !isPlayerReady) {
                if (!_isActivated.value) return@post
                if (replacePendingLoad) {
                    pendingScripts.removeAll { it.startsWith("window.trubbleLoad(") || it.startsWith("window.trubbleStop(") }
                }
                pendingScripts.add(script)
            } else {
                runCatching { wv.evaluateJavascript(script, null) }
            }
        }
    }

    fun loadAndPlay(videoId: String, startSeconds: Double = 0.0, speed: Float = 1.0f) {
        val safeId = videoId.replace(Regex("[^A-Za-z0-9_-]"), "")
        if (safeId.isBlank()) return
        _isActivated.value = true
        runJs("window.trubbleLoad('$safeId', $startSeconds, $speed);", replacePendingLoad = true)
    }

    fun play() = runJs("window.trubblePlay();")
    fun pause() = runJs("window.trubblePause();")
    fun stop() {
        if (!_isActivated.value) return
        runJs("window.trubbleStop();", replacePendingLoad = true)
    }
    fun seekTo(positionMs: Long) = runJs("window.trubbleSeek(${positionMs / 1000.0});")
    fun setPlaybackRate(speed: Float) = runJs("window.trubbleRate($speed);")
    fun setVolume(volume0to100: Int) = runJs("window.trubbleVolume(${volume0to100.coerceIn(0, 100)});")

    internal inner class JsBridge {
        @JavascriptInterface
        fun onReady() {
            mainHandler.post {
                isPlayerReady = true
                val wv = webView ?: return@post
                if (pendingScripts.isNotEmpty()) {
                    val toRun = pendingScripts.toList()
                    pendingScripts.clear()
                    toRun.forEach { script -> runCatching { wv.evaluateJavascript(script, null) } }
                }
            }
        }

        @JavascriptInterface
        fun onState(stateCode: Int) {
            // YT.PlayerState: -1 unstarted, 0 ended, 1 playing, 2 paused, 3 buffering, 5 cued
            mainHandler.post {
                listener?.onYoutubeStateChanged(
                    isPlaying = stateCode == 1,
                    isBuffering = stateCode == 3 || stateCode == -1,
                    isEnded = stateCode == 0
                )
            }
        }

        @JavascriptInterface
        fun onProgress(currentSec: Double, durationSec: Double) {
            mainHandler.post {
                val posMs = (currentSec * 1000.0).toLong().coerceAtLeast(0L)
                val durMs = (durationSec * 1000.0).toLong().coerceAtLeast(0L)
                listener?.onYoutubeProgress(posMs, durMs)
            }
        }

        @JavascriptInterface
        fun onError(code: Int) {
            AppLogger.w("HiddenYoutubeBridge", "YouTube IFrame player error code=$code")
            mainHandler.post {
                listener?.onYoutubeError(code)
            }
        }
    }

    internal fun buildHtml(): String = """
        <!DOCTYPE html>
        <html>
        <head>
          <meta name="viewport" content="width=device-width, initial-scale=1.0">
          <style>html,body,#player{margin:0;padding:0;width:2px;height:2px;overflow:hidden;background:transparent;}</style>
        </head>
        <body>
          <div id="player"></div>
          <script src="https://www.youtube.com/iframe_api"></script>
          <script>
            var player = null;
            var timer = null;
            function onYouTubeIframeAPIReady() {
              player = new YT.Player('player', {
                height: '2',
                width: '2',
                playerVars: {
                  autoplay: 1,
                  controls: 0,
                  playsinline: 1,
                  rel: 0,
                  modestbranding: 1,
                  enablejsapi: 1,
                  origin: 'https://www.youtube.com'
                },
                events: {
                  onReady: function() {
                    if (window.TrubbleBridge) TrubbleBridge.onReady();
                    if (!timer) {
                      timer = setInterval(function() {
                        if (player && typeof player.getCurrentTime === 'function') {
                          try {
                            var c = player.getCurrentTime() || 0;
                            var d = player.getDuration() || 0;
                            if (window.TrubbleBridge) TrubbleBridge.onProgress(c, d);
                          } catch(e) {}
                        }
                      }, 350);
                    }
                  },
                  onStateChange: function(e) {
                    if (window.TrubbleBridge) TrubbleBridge.onState(e.data);
                  },
                  onError: function(e) {
                    if (window.TrubbleBridge) TrubbleBridge.onError(e.data);
                  }
                }
              });
            }
            window.trubbleLoad = function(vid, startSec, rate) {
              if (!player) return;
              try {
                player.unMute();
                player.setVolume(100);
                var safeRate = (rate && rate >= 0.5 && rate <= 2.0) ? rate : 1.0;
                player.loadVideoById({ videoId: vid, startSeconds: startSec || 0 });
                if (typeof player.setPlaybackRate === 'function') {
                  player.setPlaybackRate(safeRate);
                  setTimeout(function(){ try { player.setPlaybackRate(safeRate); } catch(e){} }, 350);
                }
                player.playVideo();
              } catch(e) {}
            };
            window.trubblePlay = function() { if (player) try { player.unMute(); player.playVideo(); } catch(e){} };
            window.trubblePause = function() { if (player) try { player.pauseVideo(); } catch(e){} };
            window.trubbleStop = function() { if (player) try { player.stopVideo(); } catch(e){} };
            window.trubbleSeek = function(sec) { if (player) try { player.seekTo(sec, true); } catch(e){} };
            window.trubbleRate = function(rate) { if (player) try { player.setPlaybackRate(rate); } catch(e){} };
            window.trubbleVolume = function(v) { if (player) try { player.setVolume(v); } catch(e){} };
            window.trubbleDispose = function() {
              try {
                if (timer) { clearInterval(timer); timer = null; }
                if (player) { player.stopVideo(); }
              } catch(e) {}
            };
          </script>
        </body>
        </html>
    """.trimIndent()
}

/**
 * Completely invisible 2dp x 2dp (alpha 0.01f) container hosting the Official YouTube IFrame Player API.
 * Only mounted once YouTube fallback playback is actually requested so the app never initializes
 * Chromium GPU/rendernode resources during launch or standard ExoPlayer streaming.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun HiddenYoutubeAudioHost(
    bridge: HiddenYoutubeAudioBridge,
    modifier: Modifier = Modifier
) {
    val isActivated by bridge.isActivated.collectAsStateWithLifecycle()
    if (!isActivated) return

    AndroidView(
        factory = { ctx ->
            try {
                WebView(ctx).apply {
                    setLayerType(View.LAYER_TYPE_SOFTWARE, null)
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    settings.mediaPlaybackRequiresUserGesture = false
                    settings.cacheMode = WebSettings.LOAD_DEFAULT
                    settings.allowContentAccess = true
                    settings.mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
                    settings.userAgentString =
                        "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Mobile Safari/537.36"
                    webChromeClient = WebChromeClient()
                    webViewClient = WebViewClient()
                    addJavascriptInterface(bridge.JsBridge(), "TrubbleBridge")
                    bridge.attachWebView(this)
                    loadDataWithBaseURL(
                        "https://www.youtube.com",
                        bridge.buildHtml(),
                        "text/html",
                        "UTF-8",
                        null
                    )
                }
            } catch (t: Throwable) {
                AppLogger.e("HiddenYoutubeBridge", "WebView unavailable on this device: ${t.message}", t)
                View(ctx)
            }
        },
        onRelease = { view ->
            if (view is WebView) {
                bridge.detachWebView(view)
                runCatching { view.destroy() }
            }
        },
        modifier = modifier
            .size(2.dp)
            .alpha(0.01f)
    )
}
