package com.rollinkxx.chatgptglass

import android.content.ActivityNotFoundException
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.webkit.WebView
import android.widget.FrameLayout
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import androidx.activity.ComponentActivity
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import com.rollinkxx.chatgptglass.ui.NativeDestination
import com.rollinkxx.chatgptglass.web.ChatEntryPoint
import com.rollinkxx.chatgptglass.web.ChatWebViewCallbacks
import com.rollinkxx.chatgptglass.web.ChatWebViewFactory
import com.rollinkxx.chatgptglass.web.NavigationDecision
import com.rollinkxx.chatgptglass.web.WebErrorState
import com.rollinkxx.chatgptglass.web.WebNavigationPolicy

class MainActivity : ComponentActivity() {
    private lateinit var contentHost: FrameLayout
    private lateinit var secondaryHost: FrameLayout
    private lateinit var topTitle: TextView
    private lateinit var refreshButton: ImageButton
    private lateinit var progressBar: ProgressBar
    private lateinit var errorPanel: View
    private lateinit var bottomNavigation: View

    internal lateinit var webViewForTesting: WebView
        private set

    internal var currentDestinationForTesting: NativeDestination = NativeDestination.CHAT
        private set

    private var webErrorState = WebErrorState.READY
    private val cyan by lazy { ContextCompat.getColor(this, R.color.cyan) }
    private val muted by lazy { ContextCompat.getColor(this, R.color.text_muted) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        window.statusBarColor = ContextCompat.getColor(this, R.color.obsidian)
        window.navigationBarColor = ContextCompat.getColor(this, R.color.obsidian)

        contentHost = findViewById(R.id.content_host)
        secondaryHost = findViewById(R.id.secondary_host)
        topTitle = findViewById(R.id.top_title)
        refreshButton = findViewById(R.id.btn_refresh)
        progressBar = findViewById(R.id.chat_progress)
        errorPanel = findViewById(R.id.error_panel)
        bottomNavigation = findViewById(R.id.bottom_navigation)

        webViewForTesting = createChatWebView()
        attachWebView(webViewForTesting)

        refreshButton.setOnClickListener { webViewForTesting.reload() }
        findViewById<View>(R.id.btn_retry).setOnClickListener { retryChat() }
        findViewById<View>(R.id.nav_chat).setOnClickListener { showDestination(NativeDestination.CHAT) }
        findViewById<View>(R.id.nav_settings).setOnClickListener { showDestination(NativeDestination.SETTINGS) }
        findViewById<View>(R.id.nav_about).setOnClickListener { showDestination(NativeDestination.ABOUT) }

        val restoredDestination = savedInstanceState
            ?.getString(STATE_DESTINATION)
            ?.let { runCatching { NativeDestination.valueOf(it) }.getOrNull() }
            ?: NativeDestination.CHAT

        val restored = savedInstanceState?.let { webViewForTesting.restoreState(it) != null } ?: false
        if (!restored) {
            webViewForTesting.loadUrl(ChatEntryPoint.NEW_CHAT_URL)
        }

        showDestination(restoredDestination)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        webViewForTesting.saveState(outState)
        outState.putString(STATE_DESTINATION, currentDestinationForTesting.name)
        super.onSaveInstanceState(outState)
    }

    override fun onPause() {
        webViewForTesting.onPause()
        super.onPause()
    }

    override fun onResume() {
        super.onResume()
        if (::webViewForTesting.isInitialized) webViewForTesting.onResume()
    }

    internal fun showDestinationForTesting(destination: NativeDestination) {
        showDestination(destination)
    }

    private fun createChatWebView(): WebView {
        return ChatWebViewFactory.create(this, object : ChatWebViewCallbacks {
            override fun onPageStarted(url: String?) {
                webErrorState = WebErrorState.LOADING
                if (currentDestinationForTesting == NativeDestination.CHAT) {
                    errorPanel.isVisible = false
                    progressBar.isVisible = true
                    progressBar.progress = 0
                }
            }

            override fun onPageFinished(url: String?) {
                webErrorState = WebErrorState.READY
                if (currentDestinationForTesting == NativeDestination.CHAT) {
                    progressBar.isVisible = false
                    errorPanel.isVisible = false
                }
            }

            override fun onProgressChanged(progress: Int) {
                if (currentDestinationForTesting == NativeDestination.CHAT) {
                    progressBar.progress = progress
                    progressBar.isVisible = progress in 1..99
                }
            }

            override fun onMainFrameNetworkError() {
                showWebError(WebErrorState.NETWORK_ERROR)
            }

            override fun onSslError() {
                showWebError(WebErrorState.SSL_ERROR)
            }

            override fun openExternalUrl(url: String) {
                if (WebNavigationPolicy.classify(url) != NavigationDecision.EXTERNAL) return
                try {
                    startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                } catch (_: ActivityNotFoundException) {
                    showWebError(WebErrorState.NETWORK_ERROR)
                }
            }

            override fun onRendererGone(view: WebView): Boolean {
                recoverFromRendererExit(view)
                return true
            }
        })
    }

    private fun attachWebView(view: WebView) {
        view.setBackgroundColor(Color.TRANSPARENT)
        contentHost.addView(
            view,
            0,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        )
    }

    private fun recoverFromRendererExit(failedView: WebView) {
        if (failedView !== webViewForTesting) return
        contentHost.removeView(failedView)
        failedView.destroy()
        webViewForTesting = createChatWebView()
        attachWebView(webViewForTesting)
        webViewForTesting.loadUrl(ChatEntryPoint.NEW_CHAT_URL)
    }

    private fun showWebError(state: WebErrorState) {
        webErrorState = state
        if (currentDestinationForTesting != NativeDestination.CHAT) return

        val title = findViewById<TextView>(R.id.error_title)
        val message = findViewById<TextView>(R.id.error_message)
        when (state) {
            WebErrorState.NETWORK_ERROR -> {
                title.setText(R.string.network_error_title)
                message.setText(R.string.network_error_message)
            }
            WebErrorState.SSL_ERROR -> {
                title.text = "Koneksi aman tidak dapat diverifikasi"
                message.text = "Android memblokir halaman karena sertifikat TLS tidak dapat dipercaya. Tidak ada opsi untuk melewati pemeriksaan ini."
            }
            else -> return
        }
        progressBar.isVisible = false
        errorPanel.isVisible = true
    }

    private fun retryChat() {
        errorPanel.isVisible = false
        webViewForTesting.visibility = View.VISIBLE
        if (webViewForTesting.url.isNullOrBlank()) {
            webViewForTesting.loadUrl(ChatEntryPoint.NEW_CHAT_URL)
        } else {
            webViewForTesting.reload()
        }
    }

    private fun showDestination(destination: NativeDestination) {
        currentDestinationForTesting = destination
        val isChat = destination == NativeDestination.CHAT

        webViewForTesting.visibility = if (isChat) View.VISIBLE else View.GONE
        secondaryHost.visibility = if (isChat) View.GONE else View.VISIBLE
        refreshButton.visibility = if (isChat) View.VISIBLE else View.GONE
        progressBar.visibility = if (isChat && webErrorState == WebErrorState.LOADING) View.VISIBLE else View.GONE
        errorPanel.visibility = if (isChat && webErrorState.canRetry) View.VISIBLE else View.GONE

        if (isChat) {
            topTitle.text = getString(R.string.app_name)
        } else {
            secondaryHost.removeAllViews()
            secondaryHost.addView(
                createSecondaryScreen(destination),
                FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT,
                    FrameLayout.LayoutParams.MATCH_PARENT
                )
            )
            topTitle.text = if (destination == NativeDestination.SETTINGS) {
                getString(R.string.nav_settings)
            } else {
                getString(R.string.nav_about)
            }
        }

        updateNavigationSelection(destination)
    }

    private fun updateNavigationSelection(selected: NativeDestination) {
        val items = listOf(
            Triple(R.id.nav_chat, R.id.nav_chat_icon, R.id.nav_chat_label) to NativeDestination.CHAT,
            Triple(R.id.nav_settings, R.id.nav_settings_icon, R.id.nav_settings_label) to NativeDestination.SETTINGS,
            Triple(R.id.nav_about, R.id.nav_about_icon, R.id.nav_about_label) to NativeDestination.ABOUT
        )

        items.forEach { (ids, destination) ->
            val isCurrent = destination == selected
            findViewById<View>(ids.first).setBackgroundResource(
                if (isCurrent) R.drawable.bg_nav_selected else android.R.color.transparent
            )
            findViewById<android.widget.ImageView>(ids.second).setColorFilter(if (isCurrent) cyan else muted)
            findViewById<TextView>(ids.third).apply {
                setTextColor(if (isCurrent) cyan else muted)
                isSelected = isCurrent
            }
        }
    }

    private fun createSecondaryScreen(destination: NativeDestination): View {
        val scroll = android.widget.ScrollView(this).apply {
            isFillViewport = true
            setBackgroundColor(ContextCompat.getColor(this@MainActivity, R.color.obsidian))
        }
        val column = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(22), dp(24), dp(22), dp(32))
        }
        scroll.addView(column)

        val heading = if (destination == NativeDestination.SETTINGS) "Pengaturan aplikasi" else "Tentang ChatGPT Glass"
        val description = if (destination == NativeDestination.SETTINGS) {
            "Pengaturan native aplikasi. Tampilan, akun, riwayat, dan preferensi percakapan tetap dikelola oleh situs resmi ChatGPT."
        } else {
            "ChatGPT Glass adalah aplikasi Android independen yang menampilkan situs ChatGPT di dalam WebView dengan navigasi native bergaya Futuristic Glass."
        }

        column.addView(textView(heading, 22, true, textPrimary()))
        column.addView(textView(description, 13, false, textMuted(), dp(9)))

        if (destination == NativeDestination.SETTINGS) {
            column.addView(glassCard(
                "Tampilan",
                "Obsidian • Cyan • Violet",
                "Tema gelap dan elemen kaca menjadi gaya visual utama aplikasi."
            ))
            column.addView(glassCard(
                "Sesi dan privasi",
                "Sesi login dikelola oleh WebView",
                "Aplikasi tidak menyimpan kata sandi, token, atau salinan cookie akun. Riwayat percakapan tetap berada di ChatGPT."
            ))
            column.addView(glassCard(
                "Percakapan baru",
                "Saat aplikasi dimulai",
                "Peluncuran baru membuka halaman awal ChatGPT. Rotasi layar memulihkan halaman yang sedang dibuka."
            ))
        } else {
            column.addView(glassCard(
                "Versi aplikasi",
                BuildConfig.VERSION_NAME,
                "Aplikasi shell native untuk chatgpt.com."
            ))
            column.addView(glassCard(
                "Keterbatasan",
                "Antarmuka ChatGPT tetap resmi",
                "Area percakapan, komposer pesan, sidebar riwayat, dan pencarian menggunakan UI yang disediakan oleh chatgpt.com."
            ))
            column.addView(glassCard(
                "Keterangan",
                "Bukan aplikasi resmi OpenAI",
                "ChatGPT dan OpenAI merupakan merek dagang pemiliknya. Aplikasi ini tidak berafiliasi dengan atau didukung oleh OpenAI."
            ))
        }
        return scroll
    }

    private fun glassCard(title: String, value: String, detail: String): View {
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = ContextCompat.getDrawable(this@MainActivity, R.drawable.bg_glass_surface)
            setPadding(dp(17), dp(16), dp(17), dp(16))
        }
        card.addView(textView(title, 12, true, cyan))
        card.addView(textView(value, 16, true, textPrimary(), dp(7)))
        card.addView(textView(detail, 12, false, textMuted(), dp(6)))
        return card.also {
            it.layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(15) }
        }
    }

    private fun textView(
        text: String,
        sizeSp: Int,
        bold: Boolean,
        color: Int,
        topMargin: Int = 0
    ): TextView = TextView(this).apply {
        this.text = text
        textSize = sizeSp.toFloat()
        setTextColor(color)
        if (bold) setTypeface(typeface, android.graphics.Typeface.BOLD)
        layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply {
            if (topMargin > 0) this.topMargin = topMargin
        }
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()
    private fun textPrimary(): Int = ContextCompat.getColor(this, R.color.text_primary)
    private fun textMuted(): Int = muted

    companion object {
        private const val STATE_DESTINATION = "chatgpt_glass.destination"
    }
}
