package pl.dart.licznik

import android.Manifest
import android.annotation.SuppressLint
import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.view.WindowManager
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import org.json.JSONObject

class MainActivity : Activity() {

    private lateinit var web: WebView
    private var recognizer: SpeechRecognizer? = null
    private var wantListening = false
    private val handler = Handler(Looper.getMainLooper())

    companion object {
        private const val REQ_MIC = 42
    }

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Ekran nie gaśnie w trakcie gry
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        web = WebView(this)
        setContentView(web)
        web.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            databaseEnabled = true
            allowFileAccess = true
            textZoom = 100
        }
        web.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean =
                handleExternalUrl(request.url)
        }
        web.webChromeClient = WebChromeClient()
        web.addJavascriptInterface(Bridge(), "AndroidBridge")

        if (savedInstanceState != null) web.restoreState(savedInstanceState)
        else web.loadUrl("file:///android_asset/index.html")
    }

    /** Linki tel: i sms: otwierają telefon / wiadomości zamiast WebView. */
    private fun handleExternalUrl(uri: Uri): Boolean {
        val scheme = uri.scheme ?: return false
        if (scheme == "file") return false
        try {
            when (scheme) {
                "tel" -> startActivity(Intent(Intent.ACTION_DIAL, uri))
                "sms", "smsto" -> {
                    val ssp = uri.schemeSpecificPart ?: ""
                    val number = ssp.substringBefore("?")
                    val body = if (ssp.contains("body=")) ssp.substringAfter("body=") else ""
                    val i = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:$number"))
                    if (body.isNotEmpty()) i.putExtra("sms_body", body)
                    startActivity(i)
                }
                else -> startActivity(Intent(Intent.ACTION_VIEW, uri))
            }
        } catch (e: ActivityNotFoundException) {
        }
        return true
    }

    inner class Bridge {
        @JavascriptInterface
        fun voiceAvailable(): Boolean = SpeechRecognizer.isRecognitionAvailable(this@MainActivity)

        @JavascriptInterface
        fun startVoice() {
            runOnUiThread { requestAndListen() }
        }

        @JavascriptInterface
        fun stopVoice() {
            runOnUiThread { stopListening() }
        }

        @JavascriptInterface
        fun share(text: String) {
            runOnUiThread {
                val i = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, text)
                }
                startActivity(Intent.createChooser(i, "Udostępnij wynik"))
            }
        }
    }

    // ---------- rozpoznawanie mowy ----------

    private fun requestAndListen() {
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            sendState("starting", null)
            requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO), REQ_MIC)
            return
        }
        wantListening = true
        listen()
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode != REQ_MIC) return
        if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            wantListening = true
            listen()
        } else {
            sendState("idle", "not_granted")
        }
    }

    private fun recognizerIntent(): Intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
        putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
        putExtra(RecognizerIntent.EXTRA_LANGUAGE, "pl-PL")
        putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
        putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
        putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, packageName)
    }

    private fun listen() {
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            wantListening = false
            sendState("idle", "unavailable")
            return
        }
        val r = recognizer ?: SpeechRecognizer.createSpeechRecognizer(this).also {
            it.setRecognitionListener(listener)
            recognizer = it
        }
        try {
            r.cancel()
            r.startListening(recognizerIntent())
            sendState("listening", null)
        } catch (e: Exception) {
            wantListening = false
            sendState("idle", "error")
        }
    }

    private fun restartSoon() {
        handler.postDelayed({ if (wantListening) listen() }, 250)
    }

    private fun stopListening() {
        wantListening = false
        handler.removeCallbacksAndMessages(null)
        try {
            recognizer?.cancel()
        } catch (e: Exception) {
        }
        sendState("idle", null)
    }

    private val listener = object : RecognitionListener {
        override fun onReadyForSpeech(params: Bundle?) {}
        override fun onBeginningOfSpeech() {}
        override fun onRmsChanged(rmsdB: Float) {}
        override fun onBufferReceived(buffer: ByteArray?) {}
        override fun onEndOfSpeech() {}
        override fun onEvent(eventType: Int, params: Bundle?) {}

        override fun onPartialResults(partialResults: Bundle?) {
            val t = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
            if (!t.isNullOrBlank()) sendText(t, false)
        }

        override fun onResults(results: Bundle?) {
            val t = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
            if (!t.isNullOrBlank()) sendText(t, true)
            if (wantListening) restartSoon() else sendState("idle", null)
        }

        override fun onError(error: Int) {
            if (!wantListening) {
                sendState("idle", null)
                return
            }
            when (error) {
                SpeechRecognizer.ERROR_NO_MATCH,
                SpeechRecognizer.ERROR_SPEECH_TIMEOUT,
                SpeechRecognizer.ERROR_RECOGNIZER_BUSY,
                SpeechRecognizer.ERROR_CLIENT -> restartSoon()
                SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> {
                    wantListening = false
                    sendState("idle", "not_granted")
                }
                else -> {
                    wantListening = false
                    sendState("idle", "error")
                }
            }
        }
    }

    private fun sendText(text: String, isFinal: Boolean) {
        web.evaluateJavascript(
            "window.onAndroidSpeech&&window.onAndroidSpeech(${JSONObject.quote(text)},$isFinal)", null
        )
    }

    private fun sendState(state: String, reason: String?) {
        val r = if (reason == null) "null" else JSONObject.quote(reason)
        web.evaluateJavascript(
            "window.onAndroidVoiceState&&window.onAndroidVoiceState(${JSONObject.quote(state)},$r)", null
        )
    }

    // ---------- cykl życia ----------

    @Deprecated("Obsługa przycisku Wstecz dla starszych wersji API")
    override fun onBackPressed() {
        web.evaluateJavascript("(window.androidBack&&window.androidBack())?'1':'0'") { result ->
            if (result != "\"1\"") finish()
        }
    }

    override fun onPause() {
        super.onPause()
        if (wantListening) stopListening()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        web.saveState(outState)
    }

    override fun onDestroy() {
        recognizer?.destroy()
        recognizer = null
        web.destroy()
        super.onDestroy()
    }
}
