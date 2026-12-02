package com.speedrunmobile.core.ui.video

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import android.graphics.Color as AndroidColor
import android.os.Handler
import android.os.Looper
import android.view.View
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.speedrunmobile.core.common.YouTubeVideo
import com.speedrunmobile.core.ui.R

/** Why the embedded player could not play a video (IFrame API error codes). */
enum class PlayerProblem { NOT_EMBEDDABLE, UNAVAILABLE, OFFLINE, OTHER }

internal fun problemFor(code: Int): PlayerProblem = when (code) {
    101, 150 -> PlayerProblem.NOT_EMBEDDABLE // owner does not allow embedded playback
    100 -> PlayerProblem.UNAVAILABLE // removed or private
    else -> PlayerProblem.OTHER // 2 invalid parameter, 5 HTML5 player error
}

/**
 * HTML page hosting the official YouTube IFrame Player.
 *
 * YouTube requires embedded players in apps to identify the client through the HTTP Referer
 * (developers.google.com/youtube/terms/required-minimum-functionality): the page is loaded with
 * [android.webkit.WebView.loadDataWithBaseURL] using `https://<applicationId>` as base URL, which
 * becomes the Referer, and the same value is passed as `origin` / `widget_referrer`.
 * Nothing is drawn over the player; playback starts because the user tapped "play".
 */
internal fun playerHtml(video: YouTubeVideo, origin: String): String {
    require(Regex("^[A-Za-z0-9_-]{11}$").matches(video.id)) { "Invalid video id" }
    return """
<!doctype html><html><head><meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1, maximum-scale=1">
<style>html,body{margin:0;padding:0;height:100%;background:#000;overflow:hidden}#player{position:absolute;top:0;left:0;width:100%;height:100%}</style>
</head><body><div id="player"></div>
<script src="https://www.youtube.com/iframe_api"></script>
<script>
function onYouTubeIframeAPIReady() {
  new YT.Player('player', {
    width: '100%', height: '100%', videoId: '${video.id}',
    playerVars: { autoplay: 1, playsinline: 1, rel: 0, start: ${video.startSeconds.coerceAtLeast(0)}, enablejsapi: 1,
                  origin: '$origin', widget_referrer: '$origin' },
    events: {
      onReady: function () { SrPlayer.onReady(); },
      onError: function (e) { SrPlayer.onError(e.data); }
    }
  });
}
</script></body></html>
""".trimIndent()
}

private fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

/**
 * Official YouTube player embedded in a 16:9 WebView. [onOpenExternal] opens the original link
 * (used for links tapped inside the player and when embedding is not allowed).
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun YouTubePlayer(video: YouTubeVideo, onOpenExternal: () -> Unit, modifier: Modifier = Modifier, square: Boolean = false) {
    val context = LocalContext.current
    val origin = "https://${context.packageName}"
    var problem by remember(video) { mutableStateOf<PlayerProblem?>(null) }
    var fullscreen by remember { mutableStateOf<Pair<View, WebChromeClient.CustomViewCallback>?>(null) }
    val main = remember { Handler(Looper.getMainLooper()) }
    val lifecycle = LocalLifecycleOwner.current.lifecycle

    val webView = remember(video) {
        WebView(context).apply {
            setBackgroundColor(AndroidColor.BLACK)
            settings.javaScriptEnabled = true // required by the IFrame Player API
            settings.domStorageEnabled = true
            settings.mediaPlaybackRequiresUserGesture = false // the user already tapped play
            settings.allowFileAccess = false
            settings.allowContentAccess = false
            settings.setSupportMultipleWindows(false)
            addJavascriptInterface(
                object {
                    @JavascriptInterface fun onReady() = Unit
                    @JavascriptInterface fun onError(code: Int) { main.post { problem = problemFor(code) } }
                },
                "SrPlayer",
            )
            webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                    if (!request.isForMainFrame) return false
                    // "Watch on YouTube", channel links... leave the app's page: open them outside.
                    main.post { onOpenExternal() }
                    return true
                }

                override fun onReceivedError(view: WebView, request: WebResourceRequest, error: WebResourceError) {
                    if (request.url.toString().contains("youtube.com/iframe_api")) main.post { problem = PlayerProblem.OFFLINE }
                }
            }
            webChromeClient = object : WebChromeClient() {
                override fun onShowCustomView(view: View, callback: CustomViewCallback) { fullscreen = view to callback }
                override fun onHideCustomView() { fullscreen = null }
            }
            loadDataWithBaseURL("$origin/", playerHtml(video, origin), "text/html", "utf-8", null)
        }
    }

    DisposableEffect(webView, lifecycle) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE -> webView.onPause()
                Lifecycle.Event.ON_RESUME -> webView.onResume()
                else -> Unit
            }
        }
        lifecycle.addObserver(observer)
        onDispose {
            lifecycle.removeObserver(observer)
            webView.stopLoading()
            webView.loadUrl("about:blank")
            webView.removeJavascriptInterface("SrPlayer")
            webView.destroy()
        }
    }

    Box(modifier.fillMaxWidth().aspectRatio(16f / 9f).then(if (square) Modifier else Modifier.clip(MaterialTheme.shapes.large)).background(Color.Black)) {
        val p = problem
        if (p == null) {
            AndroidView(factory = { webView }, modifier = Modifier.fillMaxSize())
        } else {
            PlayerProblemMessage(p, Modifier.fillMaxSize())
        }
    }

    fullscreen?.let { (view, callback) ->
        FullscreenVideo(view, onExit = { callback.onCustomViewHidden(); fullscreen = null })
    }
}

@Composable
private fun PlayerProblemMessage(problem: PlayerProblem, modifier: Modifier) {
    Column(modifier.padding(20.dp), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            stringResource(
                when (problem) {
                    PlayerProblem.NOT_EMBEDDABLE -> R.string.ui_video_error_embed
                    PlayerProblem.UNAVAILABLE -> R.string.ui_video_error_unavailable
                    PlayerProblem.OFFLINE -> R.string.ui_video_error_offline
                    PlayerProblem.OTHER -> R.string.ui_video_error_generic
                },
            ),
            color = Color.White, style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center,
        )
        Text(stringResource(R.string.ui_video_error_hint), color = Color.White.copy(alpha = 0.7f), style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 6.dp))
    }
}

/** The player's own fullscreen view, shown edge to edge in landscape with system bars hidden. */
@Composable
private fun FullscreenVideo(view: View, onExit: () -> Unit) {
    val activity = LocalContext.current.findActivity()
    DisposableEffect(activity) {
        val previous = activity?.requestedOrientation
        activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        onDispose { if (previous != null) activity.requestedOrientation = previous }
    }
    Dialog(onDismissRequest = onExit, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        val window = (LocalView.current.parent as? DialogWindowProvider)?.window
        DisposableEffect(window) {
            window?.let {
                WindowCompat.setDecorFitsSystemWindows(it, false)
                WindowInsetsControllerCompat(it, it.decorView).apply {
                    hide(WindowInsetsCompat.Type.systemBars())
                    systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                }
            }
            onDispose { }
        }
        AndroidView(factory = { view.also { (it.parent as? android.view.ViewGroup)?.removeView(it) } }, modifier = Modifier.fillMaxSize().background(Color.Black))
    }
}
