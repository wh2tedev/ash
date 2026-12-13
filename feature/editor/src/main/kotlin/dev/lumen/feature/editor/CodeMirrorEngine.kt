package dev.lumen.feature.editor

import android.annotation.SuppressLint
import android.content.Context
import android.net.Uri
import android.view.ViewGroup
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.webkit.WebViewAssetLoader
import androidx.webkit.WebMessageCompat
import androidx.webkit.WebMessagePortCompat
import androidx.webkit.WebViewCompat
import androidx.webkit.WebViewFeature
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONObject
import java.io.ByteArrayInputStream
import java.util.concurrent.atomic.AtomicInteger

private const val EDITOR_ORIGIN = "https://appassets.androidplatform.net"
private const val EDITOR_URL = "$EDITOR_ORIGIN/assets/editor/index.html"

/** One local WebView host. Document text and protocol messages only cross a WebMessagePort. */
class CodeMirrorEngine(context: Context) : EditorEngine {
    private val appContext = context.applicationContext
    private val mutableState = MutableStateFlow(EditorEngineState())
    override val state: StateFlow<EditorEngineState> = mutableState.asStateFlow()
    override val kind = EditorEngineKind.CODE_MIRROR

    private val mutableGeneration = MutableStateFlow(0)
    val generation: StateFlow<Int> = mutableGeneration.asStateFlow()
    private val documents = linkedMapOf<String, OpenDocument>()
    private val loadedRevision = mutableMapOf<String, Int>()
    private val pendingMessages = ArrayDeque<String>()
    private val textRequests = mutableMapOf<String, CompletableDeferred<String>>()
    private val requestCounter = AtomicInteger()
    private var webView: WebView? = null
    private var nativePort: WebMessagePortCompat? = null
    private var channelReady = false
    private var pageReady = false
    private var boundId: String? = null
    private var onTextChanged: ((OpenDocument, String) -> Unit)? = null
    private var hostError: ((String) -> Unit)? = null

    @Composable
    override fun Surface(
        viewModel: EditorViewModel,
        document: OpenDocument,
        settings: EditorSettings,
        darkTheme: Boolean,
        modifier: Modifier,
    ) {
        val context = LocalContext.current
        val generation by generation.collectAsState()
        val colors = androidx.compose.material3.MaterialTheme.colorScheme
        val background = colors.surface.toArgb()
        val foreground = colors.onSurface.toArgb()
        val caret = colors.primary.toArgb()

        SideEffect {
            onTextChanged = { document, text -> viewModel.synchronizeText(document, text, EditorEngineKind.CODE_MIRROR) }
            hostError = { viewModel.message = it }
            bind(document, settings, background, foreground, caret, darkTheme)
            applyTheme(background, foreground, caret, darkTheme)
            applySettings(settings)
        }

        key(generation) {
            AndroidView(
                factory = { createOrReuseView(context, background) },
                update = { view -> view.setBackgroundColor(background) },
                modifier = modifier,
            )
        }
    }

    override suspend fun text(document: OpenDocument): String {
        if (!documents.containsKey(document.editorId) || !channelReady) return document.text
        val request = requestCounter.incrementAndGet().toString()
        val response = CompletableDeferred<String>()
        textRequests[request] = response
        send("getText", document.editorId, JSONObject().put("request", request))
        return try {
            withTimeoutOrNull(2_000) { response.await() } ?: document.text
        } finally {
            textRequests.remove(request)
        }
    }

    override fun undo() = send("undo", boundId)
    override fun redo() = send("redo", boundId)
    override fun insert(text: String) = send("insert", boundId, JSONObject().put("text", text))
    override fun indent() = send("indent", boundId)
    override fun move(direction: String) = send("move", boundId, JSONObject().put("direction", direction))

    override fun search(options: EditorSearch) {
        send(
            "find",
            boundId,
            JSONObject()
                .put("query", options.query)
                .put("replacement", options.replacement)
                .put("regex", options.regex)
                .put("matchCase", options.matchCase),
        )
    }

    override fun findNext() = send("findNext", boundId)
    override fun findPrevious() = send("findPrevious", boundId)
    override fun replaceCurrent() = send("replaceCurrent", boundId)
    override fun replaceAll() = send("replaceAll", boundId)

    override fun close(document: OpenDocument) {
        documents.remove(document.editorId)
        loadedRevision.remove(document.editorId)
        if (boundId == document.editorId) { boundId = null }
        send("close", document.editorId)
    }

    fun closeAll() {
        documents.keys.toList().forEach { id -> send("close", id) }
        documents.clear()
        loadedRevision.clear()
        boundId = null
    }

    private fun bind(
        document: OpenDocument,
        settings: EditorSettings,
        background: Int,
        foreground: Int,
        caret: Int,
        dark: Boolean,
    ) {
        documents[document.editorId] = document
        val knownRevision = loadedRevision[document.editorId]
        val reset = knownRevision == null ||
            (document.lastEditedBy == EditorEngineKind.SORA && knownRevision != document.revision)
        if (boundId != document.editorId || reset) {
            boundId = document.editorId
            val density = appContext.resources.displayMetrics.scaledDensity
            send(
                "theme",
                document.editorId,
                JSONObject()
                    .put("background", background.toCssColor())
                    .put("foreground", foreground.toCssColor())
                    .put("caret", caret.toCssColor())
                    .put("dark", dark),
            )
            send(
                "settings",
                document.editorId,
                JSONObject()
                    .put("fontSize", settings.fontSize * density)
                    .put("tabWidth", settings.tabWidth)
                    .put("wordWrap", settings.wordWrap)
                    .put("lineNumbers", settings.lineNumbers),
            )
            send(
                "open",
                document.editorId,
                JSONObject()
                    .put("text", document.text)
                    .put("line", document.line)
                    .put("column", document.column)
                    .put("language", document.language.extension)
                    .put("reset", reset)
                    .put("fontSize", settings.fontSize * density)
                    .put("tabWidth", settings.tabWidth)
                    .put("wordWrap", settings.wordWrap)
                    .put("lineNumbers", settings.lineNumbers),
            )
            loadedRevision[document.editorId] = document.revision
        }
    }

    private fun applySettings(settings: EditorSettings) {
        val id = boundId ?: return
        val density = appContext.resources.displayMetrics.scaledDensity
        val payload = JSONObject()
            .put("fontSize", settings.fontSize * density)
            .put("tabWidth", settings.tabWidth)
            .put("wordWrap", settings.wordWrap)
            .put("lineNumbers", settings.lineNumbers)
        send("settings", id, payload)
    }

    private fun applyTheme(background: Int, foreground: Int, caret: Int, dark: Boolean) {
        val id = boundId
        val payload = JSONObject()
            .put("background", background.toCssColor())
            .put("foreground", foreground.toCssColor())
            .put("caret", caret.toCssColor())
            .put("dark", dark)
        send("theme", id, payload)
        webView?.setBackgroundColor(background)
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun createOrReuseView(context: Context, background: Int): WebView {
        webView?.let { existing ->
            (existing.parent as? ViewGroup)?.removeView(existing)
            return existing
        }
        if (!WebViewFeature.isFeatureSupported(WebViewFeature.WEB_MESSAGE_LISTENER) ||
            !WebViewFeature.isFeatureSupported(WebViewFeature.CREATE_WEB_MESSAGE_CHANNEL) ||
            !WebViewFeature.isFeatureSupported(WebViewFeature.POST_WEB_MESSAGE)
        ) {
            hostError?.invoke("This Android System WebView does not support the secure editor bridge.")
            return WebView(context).apply { setBackgroundColor(background); alpha = 1f }
        }
        val assetLoader = WebViewAssetLoader.Builder()
            .addPathHandler("/assets/", WebViewAssetLoader.AssetsPathHandler(appContext))
            .build()
        val view = WebView(context).apply {
            setBackgroundColor(background)
            // Keep the WebView visible while its local page initializes. A transparent
            // WebView still receives touches, but its compositor surface may not repaint
            // correctly after being promoted from alpha 0 to alpha 1.
            alpha = 1f
            isFocusable = true
            isFocusableInTouchMode = true
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = false
            settings.allowFileAccess = false
            settings.allowContentAccess = false
            settings.allowFileAccessFromFileURLs = false
            settings.allowUniversalAccessFromFileURLs = false
            settings.blockNetworkLoads = true
            settings.javaScriptCanOpenWindowsAutomatically = false
            settings.setSupportMultipleWindows(false)
        }

        WebViewCompat.addWebMessageListener(view, "LumenBridge", setOf(EDITOR_ORIGIN)) { _, message, sourceOrigin, isMainFrame, _ ->
            if (isMainFrame && sourceOrigin.toString() == EDITOR_ORIGIN) receive(message.data ?: "")
        }

        view.webViewClient = object : WebViewClient() {
            override fun shouldInterceptRequest(view: WebView, request: WebResourceRequest): WebResourceResponse? {
                val uri = request.url
                if (uri.scheme != "https" || uri.host != "appassets.androidplatform.net") return blockedResponse()
                return assetLoader.shouldInterceptRequest(uri) ?: notFoundResponse()
            }

            override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                val uri = request.url
                return uri.scheme != "https" || uri.host != "appassets.androidplatform.net" || uri.path != "/assets/editor/index.html"
            }

            override fun onPageFinished(view: WebView, url: String) {
                if (url != EDITOR_URL) return
                pageReady = false
                attachMessagePort(view)
                view.postDelayed({
                    if (webView === view && !pageReady) {
                        fail(view, "CodeMirror did not finish initializing. Check the Android System WebView and retry.")
                    }
                }, 5_000)
            }

            override fun onReceivedError(view: WebView, request: WebResourceRequest, error: android.webkit.WebResourceError) {
                if (request.isForMainFrame) fail(view, "Could not load the local CodeMirror page: ${error.description}")
            }

            override fun onReceivedHttpError(view: WebView, request: WebResourceRequest, response: WebResourceResponse) {
                if (request.isForMainFrame) fail(view, "Could not load the local CodeMirror page (HTTP ${response.statusCode}).")
            }

            override fun onRenderProcessGone(view: WebView, detail: android.webkit.RenderProcessGoneDetail): Boolean {
                channelReady = false
                pageReady = false
                nativePort = null
                webView = null
                boundId = null
                view.post {
                    (view.parent as? ViewGroup)?.removeView(view)
                    view.destroy()
                    mutableGeneration.value += 1
                }
                return true
            }
        }
        webView = view
        view.loadUrl(EDITOR_URL)
        return view
    }

    private fun attachMessagePort(view: WebView) {
        runCatching {
            val ports = WebViewCompat.createWebMessageChannel(view)
            nativePort = ports[0]
            ports[0].setWebMessageCallback(object : WebMessagePortCompat.WebMessageCallbackCompat() {
                override fun onMessage(port: WebMessagePortCompat, message: WebMessageCompat?) {
                    receive(message?.data ?: "")
                }
            })
            WebViewCompat.postWebMessage(view, WebMessageCompat("connect", arrayOf(ports[1])), Uri.parse(EDITOR_ORIGIN))
            channelReady = true
            while (pendingMessages.isNotEmpty()) ports[0].postMessage(WebMessageCompat(pendingMessages.removeFirst()))
        }.onFailure { hostError?.invoke("Could not connect to CodeMirror: ${it.message}") }
    }

    private fun send(type: String, id: String?, payload: JSONObject = JSONObject()) {
        if (id == null) return
        val message = JSONObject()
            .put("version", 1)
            .put("id", id)
            .put("type", type)
            .put("payload", payload)
            .toString()
        val port = nativePort
        if (channelReady && port != null) {
            runCatching { port.postMessage(WebMessageCompat(message)) }
                .onFailure { pendingMessages.addLast(message) }
        } else {
            pendingMessages.addLast(message)
        }
    }

    private fun receive(raw: String) {
        runCatching {
            val message = JSONObject(raw)
            if (message.optInt("version") != 1) return
            val id = message.optString("id")
            val payload = message.optJSONObject("payload") ?: JSONObject()
            when (message.optString("type")) {
                "ready" -> {
                    webView ?: return
                    pageReady = true
                }
                "error" -> {
                    val detail = payload.optString("message", "Unknown editor script error")
                    hostError?.invoke("CodeMirror failed to start: $detail")
                }
                "changed" -> {
                    val document = documents[id] ?: return
                    val text = payload.optString("text")
                    onTextChanged?.invoke(document, text)
                    loadedRevision[id] = document.revision
                }
                "selection" -> {
                    val line = payload.optInt("line")
                    val column = payload.optInt("column")
                    mutableState.value = EditorEngineState(
                        line = line,
                        column = column,
                        canUndo = payload.optBoolean("canUndo"),
                        canRedo = payload.optBoolean("canRedo"),
                        revision = payload.optLong("revision"),
                    )
                    documents[id]?.apply { this.line = line; this.column = column }
                }
                "text" -> {
                    val request = payload.optString("request")
                    textRequests.remove(request)?.complete(payload.optString("text"))
                }
            }
        }.onFailure { hostError?.invoke("CodeMirror bridge message rejected: ${it.message}") }
    }

    private fun fail(view: WebView, message: String) {
        if (webView !== view) return
        hostError?.invoke(message)
    }

    private fun blockedResponse() = WebResourceResponse("text/plain", "UTF-8", 403, "Blocked", emptyMap(), ByteArrayInputStream(byteArrayOf()))
    private fun notFoundResponse() = WebResourceResponse("text/plain", "UTF-8", 404, "Not Found", emptyMap(), ByteArrayInputStream(byteArrayOf()))
}

private fun Int.toCssColor(): String = String.format("#%06X", 0xFFFFFF and this)
