package br.com.solskedelabs.baixols.feature.settings

import android.annotation.SuppressLint
import android.os.Bundle
import android.view.WindowManager
import android.webkit.*
import android.widget.*
import androidx.activity.ComponentActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import br.com.solskedelabs.baixols.BaiXolsApp

/** Official website, no JavaScript bridge, no form interception, no external cookie import. */
class InstagramLoginActivity : ComponentActivity() {
    private lateinit var web: WebView

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        val session = (application as BaiXolsApp).container.instagramSession
        val english = intent.getBooleanExtra("english", false)
        val layout = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        ViewCompat.setOnApplyWindowInsetsListener(layout) { view, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.ime())
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }
        layout.addView(TextView(this).apply {
            text = if (english) "Instagram • Official website. Optional local session. Your account may be limited."
                else "Instagram • Site oficial. Sessão local opcional. Sua conta pode sofrer limitações."
        })
        val address = TextView(this)
        layout.addView(address)
        layout.addView(Button(this).apply {
            text = if (english) "Save session and return" else "Salvar sessão e voltar"
            setOnClickListener {
                if (session.syncFromSystemCookieManager()) finish()
                else Toast.makeText(this@InstagramLoginActivity,
                    if (english) "Complete sign-in on Instagram first" else "Conclua o login no Instagram primeiro", Toast.LENGTH_LONG).show()
            }
        })
        layout.addView(Button(this).apply {
            text = if (english) "Cancel and delete session" else "Cancelar e apagar sessão"
            setOnClickListener { session.clearSession(); finish() }
        })
        web = WebView(this).apply {
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.allowFileAccess = false
            settings.allowContentAccess = false
            settings.mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
            settings.javaScriptCanOpenWindowsAutomatically = false
            settings.setSupportMultipleWindows(false)
            CookieManager.getInstance().setAcceptThirdPartyCookies(this, false)
            webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean =
                    !session.isAllowedLoginNavigationUrl(request.url.toString())
                override fun onPageStarted(view: WebView, url: String?, favicon: android.graphics.Bitmap?) {
                    if (!session.isAllowedLoginNavigationUrl(url)) { view.stopLoading(); return }
                    address.text = android.net.Uri.parse(url).host
                }
                override fun onReceivedSslError(view: WebView, handler: SslErrorHandler, error: android.net.http.SslError) {
                    handler.cancel()
                }
            }
        }
        layout.addView(web, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(layout)
        web.loadUrl("https://www.instagram.com/accounts/login/")
    }

    override fun onDestroy() {
        if (::web.isInitialized) {
            web.stopLoading()
            web.clearHistory()
            web.clearCache(true)
            (web.parent as? android.view.ViewGroup)?.removeView(web)
            web.destroy()
        }
        super.onDestroy()
    }
}
