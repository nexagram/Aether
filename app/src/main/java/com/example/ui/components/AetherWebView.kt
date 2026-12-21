package com.example.ui.components

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.net.Uri
import android.os.Build
import android.view.ViewGroup
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.FileProvider
import com.example.data.model.BrowserSettings
import com.example.data.model.BrowserTab
import com.example.data.model.ExtensionScript
import com.example.engine.PrivacyShield
import com.example.engine.UserscriptEngine
import com.example.ui.viewmodel.AetherViewModel
import java.io.File
import java.io.FileOutputStream

private const val DESKTOP_UA =
    "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/128.0.0.0 Safari/537.36 Aether/1.0"

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun AetherWebViewPane(
    tab: BrowserTab,
    settings: BrowserSettings,
    extensions: List<ExtensionScript>,
    modifier: Modifier = Modifier,
    command: Pair<Long, AetherViewModel.WebCommand>? = null,
    onCommandHandled: () -> Unit = {},
    onPageStarted: (String) -> Unit,
    onPageFinished: (url: String, title: String, canGoBack: Boolean, canGoForward: Boolean) -> Unit,
    onProgressChanged: (Int) -> Unit,
    onRequestBlocked: (PrivacyShield.BlockResult) -> Unit,
    onReaderExtracted: (String) -> Unit,
    onAiExtracted: (mode: String, customPrompt: String?, json: String) -> Unit,
    onScreenshotShared: (String) -> Unit,
) {
    val webViewRef = remember(tab.id) { arrayOfNulls<WebView>(1) }

    LaunchedEffect(command?.first) {
        val cmd = command?.second ?: return@LaunchedEffect
        val wv = webViewRef[0] ?: return@LaunchedEffect
        when (cmd) {
            AetherViewModel.WebCommand.GoBack -> if (wv.canGoBack()) wv.goBack()
            AetherViewModel.WebCommand.GoForward -> if (wv.canGoForward()) wv.goForward()
            AetherViewModel.WebCommand.Reload -> wv.reload()
            AetherViewModel.WebCommand.ExtractForReader -> {
                wv.evaluateJavascript(UserscriptEngine.extractPageTextScript) { raw ->
                    onReaderExtracted(raw ?: "{}")
                }
            }
            is AetherViewModel.WebCommand.ExtractForAi -> {
                wv.evaluateJavascript(UserscriptEngine.extractPageTextScript) { raw ->
                    onAiExtracted(cmd.mode, cmd.userPrompt, raw ?: "{}")
                }
            }
            AetherViewModel.WebCommand.CaptureScreenshot -> {
                shareWebViewScreenshot(wv, onScreenshotShared)
            }
        }
        onCommandHandled()
    }

    DisposableEffect(tab.id, settings.energySaver) {
        val wv = webViewRef[0]
        if (settings.energySaver) {
            wv?.pauseTimers()
        } else {
            wv?.resumeTimers()
        }
        onDispose {
            // Keep WebView cleanup controlled when pane leaves composition
        }
    }

    AndroidView(
        modifier = modifier,
        factory = { context ->
            WebView(context).apply {
                layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT,
                )
                webViewRef[0] = this
                applyAetherSettings(this, tab, settings)
                webChromeClient = object : WebChromeClient() {
                    override fun onProgressChanged(view: WebView?, newProgress: Int) {
                        onProgressChanged(newProgress)
                    }
                }
                webViewClient = object : WebViewClient() {
                    override fun shouldInterceptRequest(
                        view: WebView?,
                        request: WebResourceRequest?,
                    ): WebResourceResponse? {
                        val reqUrl = request?.url?.toString() ?: return null
                        val result = PrivacyShield.evaluateRequest(reqUrl, settings.adBlockEnabled)
                        if (result != PrivacyShield.BlockResult.ALLOW) {
                            view?.post { onRequestBlocked(result) }
                            return PrivacyShield.emptyBlockedResponse()
                        }
                        return super.shouldInterceptRequest(view, request)
                    }

                    override fun shouldOverrideUrlLoading(
                        view: WebView?,
                        request: WebResourceRequest?,
                    ): Boolean {
                        val uri = request?.url ?: return false
                        val scheme = uri.scheme?.lowercase().orEmpty()
                        if (scheme == "http" || scheme == "https") {
                            if (scheme == "http" && settings.httpsOnly) {
                                val (upgraded, didUpgrade) = PrivacyShield.upgradeUrl(uri.toString(), true)
                                if (didUpgrade) {
                                    view?.loadUrl(upgraded)
                                    return true
                                }
                            }
                            return false
                        }
                        if (scheme == "mailto" || scheme == "tel") {
                            runCatching {
                                context.startActivity(Intent(Intent.ACTION_VIEW, uri))
                            }
                            return true
                        }
                        return true
                    }

                    override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                        if (!url.isNullOrBlank()) {
                            onPageStarted(url)
                            if (settings.fingerprintShield) {
                                view?.evaluateJavascript(PrivacyShield.antiFingerprintScript, null)
                            }
                        }
                    }

                    override fun onPageFinished(view: WebView?, url: String?) {
                        val safeUrl = url.orEmpty()
                        val pageTitle = view?.title.orEmpty()
                        onPageFinished(
                            safeUrl,
                            pageTitle,
                            view?.canGoBack() == true,
                            view?.canGoForward() == true,
                        )
                        if (settings.fingerprintShield) {
                            view?.evaluateJavascript(PrivacyShield.antiFingerprintScript, null)
                        }
                        extensions.filter { it.enabled && UserscriptEngine.matchesHost(it.matchHost, safeUrl) }
                            .forEach { ext ->
                                view?.evaluateJavascript(ext.code, null)
                            }
                    }
                }
                if (tab.url.isNotBlank()) {
                    loadUrl(tab.url)
                }
            }
        },
        update = { wv ->
            webViewRef[0] = wv
            applyAetherSettings(wv, tab, settings)
            if (tab.url.isNotBlank() && wv.url != tab.url && !tab.loading) {
                wv.loadUrl(tab.url)
            } else if (tab.url.isNotBlank() && wv.url == null) {
                wv.loadUrl(tab.url)
            }
        },
        onRelease = { wv ->
            wv.stopLoading()
            wv.destroy()
            webViewRef[0] = null
        },
    )
}

@SuppressLint("SetJavaScriptEnabled")
private fun applyAetherSettings(webView: WebView, tab: BrowserTab, settings: BrowserSettings) {
    webView.settings.apply {
        javaScriptEnabled = true
        domStorageEnabled = !tab.privateTab
        databaseEnabled = false
        allowFileAccess = false
        allowContentAccess = false
        setSupportZoom(true)
        builtInZoomControls = true
        displayZoomControls = false
        loadWithOverviewMode = true
        useWideViewPort = true
        mediaPlaybackRequiresUserGesture = settings.energySaver
        mixedContentMode = if (settings.httpsOnly) {
            WebSettings.MIXED_CONTENT_NEVER_ALLOW
        } else {
            WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            safeBrowsingEnabled = true
        }
        cacheMode = if (tab.privateTab) WebSettings.LOAD_NO_CACHE else WebSettings.LOAD_DEFAULT
        userAgentString = if (tab.desktopMode) DESKTOP_UA else null
    }
    webView.setBackgroundColor(android.graphics.Color.parseColor("#070B14"))
}

private fun shareWebViewScreenshot(webView: WebView, onResult: (String) -> Unit) {
    runCatching {
        val w = webView.width.coerceAtLeast(1)
        val h = webView.height.coerceAtLeast(1)
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        webView.draw(canvas)
        val ctx: Context = webView.context
        val dir = File(ctx.cacheDir, "screenshots").apply { mkdirs() }
        val file = File(dir, "aether_${System.currentTimeMillis()}.png")
        FileOutputStream(file).use { out ->
            bmp.compress(Bitmap.CompressFormat.PNG, 95, out)
        }
        val uri: Uri = FileProvider.getUriForFile(ctx, "${ctx.packageName}.fileprovider", file)
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        ctx.startActivity(Intent.createChooser(shareIntent, "Поделиться скриншотом"))
        onResult("Скриншот готов к отправке")
    }.onFailure {
        onResult("Не удалось сделать скриншот")
    }
}
